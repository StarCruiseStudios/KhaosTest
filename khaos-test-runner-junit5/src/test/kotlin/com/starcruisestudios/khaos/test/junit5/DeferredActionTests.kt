/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5

import com.starcruisestudios.khaos.test.api.Feature
import com.starcruisestudios.khaos.test.api.KhaosLogAdapter
import com.starcruisestudios.khaos.test.api.KhaosSpecification
import com.starcruisestudios.khaos.test.api.SuspendingScenario
import com.starcruisestudios.khaos.test.exceptions.TestException
import com.starcruisestudios.khaos.test.validate.doesThrow
import com.starcruisestudios.khaos.test.verification.Verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.platform.engine.TestExecutionResult

private val log = TestLog()

class DeferredActionTests {
    @Test
    fun `A scenario whose deferred action never runs fails with the name of the action`() {
        // Given
        // * A specification that never executes some of its deferred actions
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                Scenario("A test Scenario") {
                    val executed = DeferredWhen("This one runs") { }
                    DeferredWhen("The first is forgotten") { }
                    DeferredWhen("The second is forgotten") { }
                    Then("One of them runs") { executed() }
                }
                SuspendingScenario("A suspending Scenario") {
                    DeferredWhen("The third is forgotten") { }
                    Then("Nothing is executed")
                }
            }
        }

        // When
        val testResults = executeSpecifications(TestSpecification::class.java).testEvents()

        // Then
        testResults.assertStatistics { it.started(2).failed(2) }
        assertEquals(
            listOf(
                "The scenario has deferred actions that were not executed: " +
                    "'The first is forgotten', 'The second is forgotten'.",
                "The scenario has deferred actions that were not executed: 'The third is forgotten'."
            ),
            testResults.finished().list().map {
                it.getRequiredPayload(TestExecutionResult::class.java).throwable.get().message
            }
        )
    }

    @Test
    fun `The failure of a scenario is reported instead of its deferred action`() {
        // Given
        // * A specification that fails before it executes its deferred action
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                Scenario("A test Scenario") {
                    DeferredWhen("It never gets there") { }
                    When("An exception is thrown") { throw TestException("The real reason") }
                }
            }
        }

        // When
        val testResults = executeSpecifications(TestSpecification::class.java).testEvents()

        // Then
        val result = testResults.finished().list().single().getRequiredPayload(TestExecutionResult::class.java)
        assertEquals("The real reason", result.throwable.get().message)
    }

    @Test
    fun `A deferred action can run while the scenario is cleaned up`() {
        // Given
        // * A specification that executes its deferred action last
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                Scenario("A test Scenario") {
                    val action = DeferredWhen("It runs late") { }
                    CleanUpAfter("The action is executed") { action() }
                }
            }
        }

        // When
        val testResults = executeSpecifications(TestSpecification::class.java).testEvents()

        // Then
        testResults.assertStatistics { it.started(1).succeeded(1) }
    }

    @Test
    fun `The log shows where a deferred action runs`() {
        // Given
        // * A specification that executes its deferred action in its second assertion
        class TestSpecification : KhaosSpecification() {
            override val logAdapter: KhaosLogAdapter = log
            val `Test Feature` = Feature {
                Scenario("A test Scenario") {
                    val action = DeferredWhen("It fails") { throw TestException() }
                    Then("Nothing happened yet")
                    Then("The failure is caught") { Verify.that(action.doesThrow<TestException>()) }
                }
            }
        }

        // When
        executeSpecifications(TestSpecification::class.java)

        // Then
        val steps = log.lines.filter { it.startsWith("* ") }.map { it.substringBefore(" -> ").substringBefore(" : ") }
        assertEquals(
            listOf(
                "* It fails",
                "* Nothing happened yet",
                "* A deferred action is executed: `It fails`",
                "* The failure is caught"
            ),
            steps
        )
        assertTrue(log.lines.any { it.startsWith("* A deferred action is executed: `It fails` -> **PASSED**") })
    }
}
