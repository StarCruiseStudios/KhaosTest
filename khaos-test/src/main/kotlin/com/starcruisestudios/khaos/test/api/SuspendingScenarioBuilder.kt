/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

// The names match those of the steps that do not suspend.
@file:Suppress("FunctionName")

package com.starcruisestudios.khaos.test.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking

/**
 * [KhaosTestDsl] interface used to define the DSL scope for the steps of a
 * scenario whose actions can suspend.
 *
 * Each step means the same as the step of the same name in [ScenarioBuilder].
 */
@KhaosTestDsl
interface SuspendingScenarioBuilder : TestStepBuilder {
    /** Defines a state or condition that is part of the initial context. */
    fun Given(description: String)

    /** Defines a value that is part of the initial scenario context. */
    suspend fun <T> Given(description: String, value: suspend StepBlock.() -> T): T

    /** Defines an event that occurs as part of a scenario. */
    fun When(description: String)

    /** Defines an event that occurs as part of a scenario. */
    suspend fun <T> When(description: String, action: suspend StepBlock.() -> T): T

    /** Defines an event that will be executed at another time. */
    fun <T> DeferredWhen(description: String, action: suspend StepBlock.() -> T): suspend () -> T

    /** Defines an expected outcome of a scenario. */
    fun Then(description: String)

    /** Defines an expected outcome of a scenario. */
    suspend fun <T> Then(description: String, assertion: suspend StepBlock.() -> T): T

    /** Defines an expected outcome of a scenario and logs the [expectedValue]. */
    suspend fun <T, TEXPECTED> Then(
        description: String,
        expectedValue: TEXPECTED,
        assertion: suspend StepBlock.(TEXPECTED) -> T
    ): T

    /** Indicates that this scenario's implementation is pending completion. */
    fun Pending(reason: String)

    /**
     * Registers an [action] that is executed after the scenario. It runs after
     * the coroutine of the scenario has ended, so it cannot suspend.
     */
    fun CleanUpAfter(description: String, action: StepBlock.() -> Unit)
}

/**
 * Defines a scenario whose steps can suspend. The steps are executed with
 * [runBlocking], and the [definition] receives the scope of that coroutine so
 * that it can launch others.
 *
 * Use [ScenarioBuilder.SuspendingSteps] to execute the steps in another kind of
 * coroutine.
 */
fun ScenarioDefinitionBuilder.SuspendingScenario(
    scenarioName: String,
    definition: suspend SuspendingScenarioBuilder.(CoroutineScope) -> Unit
): ScenarioCleanUpBuilder {
    return Scenario(scenarioName) {
        runBlocking {
            val scope = this
            SuspendingSteps { definition(scope) }
        }
    }
}
