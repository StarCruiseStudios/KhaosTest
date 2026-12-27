/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5

import com.starcruisestudios.khaos.test.api.Feature
import com.starcruisestudios.khaos.test.api.KhaosSpecification
import com.starcruisestudios.khaos.test.junit5.engine.KhaosTestEngine
import org.junit.jupiter.api.Test
import org.junit.platform.engine.discovery.DiscoverySelectors
import org.junit.platform.testkit.engine.EngineTestKit
import org.junit.platform.testkit.engine.Events

class PendingExecutionTests {
    private fun execute(failOnPending: Boolean?): Events {
        // It is local so that the tests of discovery do not find it.
        class TestSpecification : KhaosSpecification() {
            fun `Test Feature`() = Feature {
                Scenario("A test Scenario") { Pending("It needs a tool") }
            }
        }

        return EngineTestKit.engine(KhaosTestEngine.ID)
            .selectors(DiscoverySelectors.selectClass(TestSpecification::class.java))
            .configurationParameters(
                listOfNotNull(failOnPending?.let { "com.starcruisestudios.khaos.test.failOnPending" to "$it" }).toMap()
            )
            .execute().testEvents()
    }

    @Test
    fun `A pending scenario fails by default`() {
        execute(failOnPending = null).assertStatistics { it.started(1).failed(1) }
    }

    @Test
    fun `A pending scenario is skipped if that is allowed`() {
        execute(failOnPending = false).assertStatistics { it.started(1).aborted(1) }
    }
}
