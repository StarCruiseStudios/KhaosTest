/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5

import com.starcruisestudios.khaos.test.api.Feature
import com.starcruisestudios.khaos.test.api.KhaosLogAdapter
import com.starcruisestudios.khaos.test.api.KhaosSpecification
import com.starcruisestudios.khaos.test.exceptions.TestException
import com.starcruisestudios.khaos.test.validate.isTrue
import com.starcruisestudios.khaos.test.verification.Verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val PARALLEL = "junit.jupiter.execution.parallel.enabled"

private val bothStarted = CountDownLatch(2)
private val running = AtomicInteger()
private val mostRunning = AtomicInteger()
private val log = TestLog()

class ParallelExecutionTests {
    abstract class MeetingSpecification : KhaosSpecification() {
        val `Test Feature` = Feature {
            Scenario("It waits for the other specification") {
                When("It says that it started") { bothStarted.countDown() }
                Then("The other one starts before this one ends") {
                    Verify.that(bothStarted.await(30, TimeUnit.SECONDS).isTrue())
                }
            }
        }
    }

    @Test
    fun `Specifications overlap by default`() {
        // Given
        // * Two specifications that only pass if they run at the same time
        class FirstSpecification : MeetingSpecification()
        class SecondSpecification : MeetingSpecification()

        // When
        val results = executeSpecifications(FirstSpecification::class.java, SecondSpecification::class.java)

        // Then
        results.testEvents().assertStatistics { it.started(2).succeeded(2) }
    }

    abstract class CountingSpecification : KhaosSpecification() {
        val `Test Feature` = Feature {
            Scenario("It counts what runs beside it") {
                When("It takes a moment") {
                    mostRunning.accumulateAndGet(running.incrementAndGet(), ::maxOf)
                    Thread.sleep(50)
                    running.decrementAndGet()
                }
            }
        }
    }

    @Test
    fun `Specifications run one after another if parallel is off`() {
        // Given
        // * Specifications that count how many of them run
        class FirstSpecification : CountingSpecification()
        class SecondSpecification : CountingSpecification()
        class ThirdSpecification : CountingSpecification()

        // When
        val results = executeSpecifications(
            FirstSpecification::class.java,
            SecondSpecification::class.java,
            ThirdSpecification::class.java,
            parameters = mapOf(PARALLEL to "false")
        )

        // Then
        results.testEvents().assertStatistics { it.started(3).succeeded(3) }
        assertEquals(1, mostRunning.get())
    }

    abstract class LoggingSpecification(name: String, fails: Boolean) : KhaosSpecification() {
        override val logAdapter: KhaosLogAdapter = log
        val `Test Feature` = Feature {
            repeat(20) { number ->
                Scenario("$name $number") {
                    Given("$name has a step") { Thread.sleep(1) }
                    Then("$name has a result") { if (fails) throw TestException(name) }
                }
            }
        }
    }

    @Test
    fun `The results and the log of each specification stay separate`() {
        // Given
        // * Specifications that log many steps, one of which fails
        class Alpha : LoggingSpecification("Alpha", fails = false)
        class Beta : LoggingSpecification("Beta", fails = true)
        class Gamma : LoggingSpecification("Gamma", fails = false)

        // When
        val results = executeSpecifications(Alpha::class.java, Beta::class.java, Gamma::class.java)

        // Then
        assertEquals(20, results.testEvents().failed().count())
        assertTrue(results.testEvents().failed().names().all { it.startsWith("Beta ") })

        // * Each scenario is logged in one piece below the heading of its specification
        var specification = ""
        var scenario = ""
        val scenarios = mutableListOf<String>()
        log.lines.forEach { line ->
            when {
                line.startsWith("## SPECIFICATION: ") -> specification = line.substringAfter(": ")
                line.startsWith("#### SCENARIO: ") -> {
                    assertEquals("", scenario)
                    scenario = line.substringAfter(": ").also(scenarios::add)
                    assertEquals(specification, scenario.substringBefore(" "))
                }
                line.startsWith("> Scenario Result: ") -> scenario = ""
                line.startsWith("* ") -> assertTrue(line.startsWith("* ${scenario.substringBefore(" ")} has a "))
            }
        }
        assertEquals(60, scenarios.toSet().size)
        assertEquals(60, scenarios.size)
    }
}
