/*
 * Copyright (c) 2022 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5.engine.execution

import com.starcruisestudios.khaos.test.api.GivenBuilder
import com.starcruisestudios.khaos.test.api.GivenStepBuilder
import com.starcruisestudios.khaos.test.api.KhaosWriter
import com.starcruisestudios.khaos.test.api.ScenarioBuilder
import com.starcruisestudios.khaos.test.api.ScenarioResult
import com.starcruisestudios.khaos.test.api.StepBlock
import com.starcruisestudios.khaos.test.api.StepResult
import com.starcruisestudios.khaos.test.api.SuspendingScenarioBuilder
import com.starcruisestudios.khaos.test.api.TestStepBuilder
import com.starcruisestudios.khaos.test.api.ThenBuilder
import com.starcruisestudios.khaos.test.api.ThenStepBuilder
import com.starcruisestudios.khaos.test.api.WhenBuilder
import com.starcruisestudios.khaos.test.junit5.engine.PendingScenarioException

/**
 * This class is used to execute scenario steps and aggregate results.
 */
class KhaosScenarioExecution
private constructor(private val steps: StepExecution)
    : ScenarioBuilder,
    StepBlock,
    TestStepBuilder by DelegateTestStepBuilder(steps),
    GivenBuilder by DelegateGivenBuilder(steps),
    WhenBuilder by DelegateWhenBuilder(steps),
    ThenBuilder by DelegateThenBuilder(steps)
{
    constructor() : this(StepExecution())

    private val scenarioCleanUp = ArrayDeque<Pair<String, StepBlock.() -> Unit>>()

    override fun CleanUpAfter(description: String, action: StepBlock.() -> Unit) {
        scenarioCleanUp.addFirst(description to action)
    }

    override suspend fun SuspendingSteps(definition: suspend SuspendingScenarioBuilder.() -> Unit) {
        DelegateSuspendingScenarioBuilder(this, steps).definition()
    }

    override fun Pending(reason: String) {
        steps.executeStep(
            "This test is not yet completely implemented.",
            StepExecution.TestStep::PendingStep,
            { throw PendingScenarioException(reason) },
            resultOnException = StepResult::PENDING
        )
    }

    internal fun execute(
        writer: KhaosWriter,
        setup: List<GivenStepBuilder.() -> Unit>,
        cleanup: List<ThenStepBuilder.() -> Unit>,
        scenarioImplementation: ScenarioBuilder.() -> Unit
    ) : ScenarioResult {
        var result: ScenarioResult = ScenarioResult.PASSED
        try {
            setup.forEach(::apply)
            apply(scenarioImplementation)
        } catch (pe: PendingScenarioException) {
            result = ScenarioResult.PENDING(pe)
        } catch (ex: Throwable) {
            // Failed assertions are errors rather than exceptions, so every
            // throwable has to be handled here.
            result = ScenarioResult.ERROR(ex)
        }

        // Every clean up is executed, even if an earlier one fails. The failure
        // of the scenario itself is reported in preference to one of these.
        val cleanUpActions = scenarioCleanUp.map { (description, action) ->
            {
                steps.executeStep(description, StepExecution.TestStep::CleanUpStep, { action() })
            }
        } + cleanup.map { { it() } }
        cleanUpActions.forEach { cleanUpAction ->
            try {
                cleanUpAction()
            } catch (ex: Throwable) {
                result = result.withCleanUpFailure(ex)
            }
        }

        val unexecuted = if (result == ScenarioResult.PASSED) steps.unexecutedDeferredActions else emptyList()
        if (unexecuted.isNotEmpty()) {
            unexecuted.forEach { Info("Deferred action was not executed: `$it`") }
            val names = unexecuted.joinToString { "'$it'" }
            result = ScenarioResult.FAILED(
                IllegalStateException("The scenario has deferred actions that were not executed: $names.")
            )
        }

        try {
            steps.logSteps(writer)
        } catch (ex: Throwable) {
            result = result.withCleanUpFailure(ex)
        }

        return result
    }

    private fun ScenarioResult.withCleanUpFailure(failure: Throwable): ScenarioResult {
        val original = when (this) {
            is ScenarioResult.PASSED, is ScenarioResult.PENDING -> return ScenarioResult.ERROR(failure)
            is ScenarioResult.ERROR -> exception
            is ScenarioResult.FAILED -> exception
        }
        if (original !== failure) {
            original.addSuppressed(failure)
        }
        return this
    }
}
