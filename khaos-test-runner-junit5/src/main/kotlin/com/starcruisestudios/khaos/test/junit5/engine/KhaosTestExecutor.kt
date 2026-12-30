/*
 * Copyright (c) 2022 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5.engine

import com.starcruisestudios.khaos.test.api.ScenarioResult
import com.starcruisestudios.khaos.test.junit5.descriptors.KhaosFeatureTestDescriptor
import com.starcruisestudios.khaos.test.junit5.engine.KhaosTestParameters.TagFilter
import org.junit.platform.engine.ExecutionRequest
import org.junit.platform.engine.TestDescriptor
import org.junit.platform.engine.TestExecutionResult

/**
 * Contains the generalized logic for executing and reporting a test or
 * container.
 */
internal object KhaosTestExecutor {
    /**
     * Runs a container [execution] defined by the given [request] and
     * [testDescriptor] and reports the result to the test framework, skipping
     * execution if the container is empty providing the given [emptyMessage].
     */
    inline fun <T : TestDescriptor> executeContainer(
        request: ExecutionRequest,
        testDescriptor: T,
        emptyMessage: (T) -> String,
        execution: () -> ScenarioResult
    ) {
        if (testDescriptor.children.isEmpty() && !testDescriptor.mayRegisterTests()) {
            val reason = emptyMessage(testDescriptor)
            request.engineExecutionListener.executionSkipped(testDescriptor, reason)
            return
        }

        val tagFilters = request.configurationParameters.khaosParameters().tags
        if (!isSelected(testDescriptor, tagFilters)) {
            request.engineExecutionListener.executionSkipped(testDescriptor, describeTagFilters(tagFilters))
            return
        }

        executeTest(request, testDescriptor, execution)
    }

    /**
     * Indicates whether the [tagFilters] select the [testDescriptor]. They
     * select scenarios one by one, by the tags of the scenario and its feature.
     * A container is selected if anything in it is.
     */
    fun isSelected(testDescriptor: TestDescriptor, tagFilters: Set<TagFilter>): Boolean {
        if (tagFilters.isEmpty()) {
            return true
        }
        if (testDescriptor.isContainer) {
            // The tags of the scenarios are not known if their feature failed.
            val isFailed = (testDescriptor as? KhaosFeatureTestDescriptor)?.discoveryFailure != null
            return isFailed || testDescriptor.children.any { isSelected(it, tagFilters) }
        }

        val tags = testDescriptor.tags.map { it.name }
        val (included, excluded) = tagFilters.partition { it.include }
        return (included.isEmpty() || included.any { it.tag in tags }) && excluded.none { it.tag in tags }
    }

    /** Describes the [tagFilters] as the reason why a test is skipped. */
    fun describeTagFilters(tagFilters: Set<TagFilter>): String {
        val filters = tagFilters.joinToString(",") { if (it.include) it.tag else "-${it.tag}" }
        return "Test not selected by tag filter: $filters"
    }

    /**
     * Runs a test [execution] defined by the given [request] and
     * [testDescriptor] and reports the result to the test framework.
     */
    inline fun <T : TestDescriptor> executeTest(
        request: ExecutionRequest,
        testDescriptor: T,
        execution: () -> ScenarioResult
    ) {
        request.engineExecutionListener.executionStarted(testDescriptor)
        val testExecutionResult = handleResult(request, execution())
        request.engineExecutionListener.executionFinished(testDescriptor, testExecutionResult)
    }

    /**
     * Handles the [result] of executing the given [request] and converts it to the correct
     * [TestExecutionResult] for reporting.
     */
    fun handleResult(request: ExecutionRequest, result: ScenarioResult): TestExecutionResult {
        return when (result) {
            is ScenarioResult.PASSED -> TestExecutionResult.successful()
            is ScenarioResult.PENDING -> {
                val config = request.configurationParameters.khaosParameters()
                if (config.failOnPending) {
                    TestExecutionResult.failed(result.exception)
                } else {
                    // Build tools and IDEs show it as skipped.
                    TestExecutionResult.aborted(result.exception)
                }
            }
            is ScenarioResult.ERROR -> TestExecutionResult.failed(result.exception)
            is ScenarioResult.FAILED -> TestExecutionResult.failed(result.exception)
        }
    }
}
