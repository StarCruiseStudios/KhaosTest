/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5

import com.starcruisestudios.khaos.test.api.Feature
import com.starcruisestudios.khaos.test.api.KhaosSpecification
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TagFilterTests {
    private fun executedScenarios(tags: String): Set<String> {
        // Given
        // * A specification whose features have scenarios with and without tags
        class TestSpecification : KhaosSpecification() {
            val `Mixed Feature` = Feature {
                Tagged("fast").Scenario("Fast") { Then("It passes") }
                Tagged("slow").Scenario("Slow") { Then("It passes") }
                Tagged("fast", "slow").Scenario("Both") { Then("It passes") }
                Scenario("Untagged") { Then("It passes") }
            }
            val `Fast Feature` = Feature("fast") {
                Scenario("Of the fast feature") { Then("It passes") }
                Tagged("slow").Scenario("Slow one of the fast feature") { Then("It passes") }
            }
            val `Slow Feature` = Feature("slow") {
                SetUpFeature { error("It should not be set up when it is left out") }
                Scenario("Of the slow feature") { Then("It passes") }
            }
        }

        // When
        val results = executeSpecifications(
            TestSpecification::class.java,
            parameters = mapOf("junit.jupiter.tags" to tags)
        )
        return results.testEvents().succeeded().names().toSet()
    }

    @Test
    fun `A tag selects only the scenarios that have it`() {
        assertEquals(
            setOf("Fast", "Both", "Of the fast feature", "Slow one of the fast feature"),
            executedScenarios("fast")
        )
    }

    @Test
    fun `An excluded tag leaves out only the scenarios that have it`() {
        assertEquals(setOf("Fast", "Untagged", "Of the fast feature"), executedScenarios("-slow"))
    }

    @Test
    fun `An excluded tag wins over an included one`() {
        assertEquals(setOf("Fast", "Of the fast feature"), executedScenarios("fast, -slow"))
    }

    @Test
    fun `A tag that nothing has selects nothing`() {
        assertEquals(emptySet<String>(), executedScenarios("unknown"))
    }

    @Test
    fun `A scenario that is left out is reported as skipped`() {
        // Given
        // * A specification with a scenario of each kind
        class TestSpecification : KhaosSpecification() {
            val `Test Feature` = Feature {
                Tagged("fast").Scenario("Fast") { Then("It passes") }
                Tagged("slow").Scenario("Slow") { Then("It passes") }
            }
        }

        // When
        val results = executeSpecifications(
            TestSpecification::class.java,
            parameters = mapOf("junit.jupiter.tags" to "fast")
        )

        // Then
        assertEquals(listOf("Slow"), results.testEvents().skipped().names())
    }
}
