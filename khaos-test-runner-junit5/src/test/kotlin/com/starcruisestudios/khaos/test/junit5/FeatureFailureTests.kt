/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5

import com.starcruisestudios.khaos.test.api.Feature
import com.starcruisestudios.khaos.test.api.KhaosSpecification
import com.starcruisestudios.khaos.test.exceptions.TestException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.platform.engine.TestExecutionResult

class FeatureFailureTests {
    @Test
    fun `Every scenario is reported when the set up of its feature fails`() {
        // Given
        // * A specification with a feature that cannot be set up, and another
        class TestSpecification : KhaosSpecification() {
            val `Broken Feature` = Feature {
                SetUpFeature { throw TestException("No database") }
                Scenario("The first") { Then("It passes") }
                Scenario("The second") { Then("It passes") }
            }
            val `Other Feature` = Feature {
                Scenario("The third") { Then("It passes") }
            }
        }

        // When
        val results = executeSpecifications(TestSpecification::class.java)

        // Then
        val skipped = results.testEvents().skipped()
        assertEquals(listOf("The first", "The second"), skipped.names())
        assertTrue(skipped.list().all { "No database" in it.getRequiredPayload(String::class.java) })
        assertEquals(listOf("The third"), results.testEvents().succeeded().names())
        assertEquals(listOf("Broken Feature"), results.containerEvents().failed().names())
    }

    @Test
    fun `Only the feature that repeats the name of a scenario fails`() {
        // Given
        // * A specification that would lose a scenario, and others that are correct
        class RepeatingSpecification : KhaosSpecification() {
            val `Repeating Feature` = Feature {
                Scenario("The same name") { Then("It fails") { throw TestException() } }
                Scenario("The same name") { Then("It passes") }
            }
            val `Correct Feature` = Feature {
                Scenario("The first") { Then("It passes") }
            }
        }

        class CorrectSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                Scenario("The second") { Then("It passes") }
            }
        }

        // When
        val results = executeSpecifications(RepeatingSpecification::class.java, CorrectSpecification::class.java)

        // Then
        assertEquals(setOf("The first", "The second"), results.testEvents().succeeded().names().toSet())
        val failed = results.containerEvents().failed()
        assertEquals(listOf("Repeating Feature"), failed.names())
        assertEquals(
            "The feature already has a scenario named 'The same name'.",
            failed.list().single().getRequiredPayload(TestExecutionResult::class.java).throwable.get().message
        )
    }

    @Test
    fun `A feature that repeats a name is reported whatever the tag filter`() {
        // Given
        // * A specification that has no feature that could be filtered
        class TestSpecification : KhaosSpecification() {
            fun `Repeating Feature`() = Feature {
                Scenario("The same name") { }
                Scenario("The same name") { }
            }
        }

        // When
        val results = executeSpecifications(
            TestSpecification::class.java,
            parameters = mapOf("junit.jupiter.tags" to "fast")
        )

        // Then
        assertEquals(listOf("Repeating Feature"), results.containerEvents().failed().names())
    }
}
