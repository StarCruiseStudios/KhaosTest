/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5.engine.execution

import com.starcruisestudios.khaos.test.api.ScenarioBuilder
import com.starcruisestudios.khaos.test.api.StepBlock
import com.starcruisestudios.khaos.test.api.StepResult
import com.starcruisestudios.khaos.test.api.SuspendingScenarioBuilder

/**
 * Implementation of the [SuspendingScenarioBuilder] interface that adds to the
 * steps of a [scenario].
 */
internal class DelegateSuspendingScenarioBuilder(
    private val scenario: ScenarioBuilder,
    private val steps: StepExecution
) : SuspendingScenarioBuilder {
    override fun Info(message: String) = scenario.Info(message)

    override fun Pending(reason: String) = scenario.Pending(reason)

    override fun CleanUpAfter(description: String, action: StepBlock.() -> Unit) =
        scenario.CleanUpAfter(description, action)

    override fun Given(description: String) = scenario.Given(description)

    override suspend fun <T> Given(description: String, value: suspend StepBlock.() -> T): T {
        return steps.executeStep(description, StepExecution.TestStep::GivenStep, { steps.value() })
    }

    override fun When(description: String) = scenario.When(description)

    override suspend fun <T> When(description: String, action: suspend StepBlock.() -> T): T {
        return steps.executeStep(description, StepExecution.TestStep::WhenStep, { steps.action() })
    }

    override fun <T> DeferredWhen(description: String, action: suspend StepBlock.() -> T): suspend () -> T {
        return steps.executeSuspendingDeferredStep(description, StepExecution.TestStep::WhenStep, action)
    }

    override fun Then(description: String) = scenario.Then(description)

    override suspend fun <T> Then(description: String, assertion: suspend StepBlock.() -> T): T {
        return steps.executeStep(
            description,
            StepExecution.TestStep::ThenStep,
            { steps.assertion() },
            resultOnException = StepResult::FAILED
        )
    }

    override suspend fun <T, TEXPECTED> Then(
        description: String,
        expectedValue: TEXPECTED,
        assertion: suspend StepBlock.(TEXPECTED) -> T
    ): T {
        return steps.executeStep(
            description,
            StepExecution.TestStep::ThenStep,
            { steps.assertion(expectedValue) },
            expected = expectedValue,
            resultOnException = StepResult::FAILED
        )
    }
}
