/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5

import com.starcruisestudios.khaos.test.api.Feature
import com.starcruisestudios.khaos.test.api.KhaosSpecification
import com.starcruisestudios.khaos.test.api.SuspendingScenario
import com.starcruisestudios.khaos.test.exceptions.TestException
import com.starcruisestudios.khaos.test.junit5.engine.KhaosTestEngine
import com.starcruisestudios.khaos.test.validate.doesNotThrow
import com.starcruisestudios.khaos.test.validate.doesThrow
import com.starcruisestudios.khaos.test.validate.isEqualTo
import com.starcruisestudios.khaos.test.verification.Verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.platform.engine.TestExecutionResult
import org.junit.platform.engine.discovery.DiscoverySelectors
import org.junit.platform.testkit.engine.EngineTestKit
import org.junit.platform.testkit.engine.Events

/** What the clean up actions of a specification did, which it cannot capture. */
private val cleaned = mutableListOf<String>()

class SuspendingExecutionTests {
    @Test
    fun `Steps can suspend`() {
        // Given
        // * A specification whose steps wait for another coroutine
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                SuspendingScenario("A test Scenario") { scope ->
                    val answer = Given("An answer that comes later") { CompletableDeferred<Int>() }
                    scope.launch { answer.complete(10) }
                    val result = When("It is awaited") { answer.await() }
                    val failing = DeferredWhen("It fails after suspending") { yield(); throw TestException() }
                    val passing = DeferredWhen("It passes after suspending") { yield(); 5 }
                    Then("It arrives", 10) { expected -> yield(); Verify.that(result isEqualTo expected) }
                    Then("The failure is caught") { Verify.that(failing.doesThrow<TestException>()) }
                    Then("The value is returned", 5) { Verify.that(Verify.that(passing.doesNotThrow()) isEqualTo it) }
                }
            }
        }

        // When
        val testResults = executeTests(TestSpecification::class.java)

        // Then
        testResults.assertStatistics { it.started(1).succeeded(1) }
    }

    @Test
    fun `A failing step that suspends results in failure`() {
        // Given
        // * A specification whose assertion fails after it was suspended
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                SuspendingScenario("A test Scenario") {
                    Then("It fails") { yield(); throw TestException() }
                }
            }
        }

        // When
        val testResults = executeTests(TestSpecification::class.java)

        // Then
        testResults.assertStatistics { it.started(1).failed(1) }
    }

    @Test
    fun `A failed assertion does not stop the scenarios after it`() {
        // Given
        // * A specification that throws an error rather than an exception
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                Scenario("Fails in a step") { Then("It fails") { throw AssertionError("Wrong") } }
                Scenario("Fails outside of a step") { throw AssertionError("Wrong") }
                Scenario("Passes") { Then("It passes") }
            }
        }

        // When
        val testResults = executeTests(TestSpecification::class.java)

        // Then
        testResults.assertStatistics { it.started(3).failed(2).succeeded(1) }
    }

    @Test
    fun `Clean up actions run in reverse order, whatever fails`() {
        // Given
        // * A specification that fails in a scenario and in its clean up
        cleaned.clear()
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                CleanUpEachScenario { Then("Each") { cleaned += "each" } }
                Scenario("A test Scenario") {
                    CleanUpAfter("First") { cleaned += "first" }
                    CleanUpAfter("Second") { cleaned += "second"; throw TestException("clean up") }
                    When("It fails") { throw TestException("scenario") }
                }
            }
        }

        // When
        val testResults = executeTests(TestSpecification::class.java)

        // Then
        assertEquals(listOf("second", "first", "each"), cleaned)
        val failure = testResults.finished().list().single()
            .getRequiredPayload(TestExecutionResult::class.java).throwable.get()
        assertEquals("scenario", failure.message)
        assertEquals(listOf("clean up"), failure.suppressed.map { it.message })
    }

    @Test
    fun `A failing clean up action results in an error`() {
        // Given
        // * A specification that only fails in its clean up
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                SuspendingScenario("A test Scenario") {
                    CleanUpAfter("It fails") { throw TestException() }
                    Then("It passes")
                }
            }
        }

        // When
        val testResults = executeTests(TestSpecification::class.java)

        // Then
        testResults.assertStatistics { it.started(1).failed(1) }
    }

    @Test
    fun `Two scenarios of a feature cannot have the same name`() {
        // Given
        // * A specification that would lose its first scenario
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                Scenario("A test Scenario") { Then("It fails") { throw TestException() } }
                Scenario("A test Scenario") { Then("It passes") }
            }
        }

        // When
        val results = EngineTestKit.engine(KhaosTestEngine())
            .selectors(DiscoverySelectors.selectClass(TestSpecification::class.java))

        // Then
        assertThrows<Exception> { results.execute() }
    }

    private fun executeTests(testClass: Class<*>): Events {
        return EngineTestKit.engine(KhaosTestEngine())
            .selectors(DiscoverySelectors.selectClass(testClass))
            .execute()
            .testEvents()
    }
}
