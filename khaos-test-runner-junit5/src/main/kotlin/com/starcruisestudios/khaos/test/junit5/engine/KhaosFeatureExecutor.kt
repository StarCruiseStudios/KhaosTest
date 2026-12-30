/*
 * Copyright (c) 2022 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5.engine

import com.starcruisestudios.khaos.test.api.ScenarioResult
import com.starcruisestudios.khaos.test.junit5.descriptors.KhaosLogContext
import com.starcruisestudios.khaos.test.junit5.descriptors.KhaosFeatureTestDescriptor
import com.starcruisestudios.khaos.test.junit5.engine.execution.KhaosFeatureExecution
import org.junit.platform.engine.ExecutionRequest

/**
 * [KhaosExecutor] implementation that will execute tests described by an
 * [KhaosFeatureTestDescriptor].
 */
internal object KhaosFeatureExecutor : KhaosExecutor<KhaosFeatureTestDescriptor> {
    private val emptyContainerMessage:  (KhaosFeatureTestDescriptor) -> String = {
        "Feature ${it.displayName} did not contain any scenarios."
    }

    override suspend fun executeDescriptor(
        request: ExecutionRequest,
        testDescriptor: KhaosFeatureTestDescriptor,
        executor: KhaosExecutorCollection,
        logContext: KhaosLogContext
    ) {
        KhaosTestExecutor.executeContainer(request, testDescriptor, emptyContainerMessage) {
            val specificationInstance = testDescriptor
                .specTestDescriptor
                .specificationInstance
            val writer = specificationInstance.formatProvider.buildWriter(logContext)
            logContext.printHeading(level = 2) {
                writer.printFeatureBanner(testDescriptor.displayName, testDescriptor.tags.map { it.name })
            }

            testDescriptor.discoveryFailure?.let { failure ->
                writer.printStepMessage("Feature could not be built: $failure")
                logContext.flush()
                return@executeContainer ScenarioResult.ERROR(failure)
            }

            var isSetUp = false
            val result = KhaosFeatureExecution().execute(
                writer,
                testDescriptor.setUpFeatureSteps,
                testDescriptor.cleanUpFeatureSteps
            ) {
                isSetUp = true
                testDescriptor.children.forEach { childDescriptor ->
                    executor.execute(request, childDescriptor, logContext)
                }
            }

            if (!isSetUp) {
                testDescriptor.children.forEach { childDescriptor ->
                    request.engineExecutionListener.executionSkipped(
                        childDescriptor,
                        "The set up of the feature did not complete: ${result.describeCause()}"
                    )
                }
            }

            logContext.flush()
            return@executeContainer result
        }
    }

    private fun ScenarioResult.describeCause(): String = when (this) {
        is ScenarioResult.PASSED -> toString()
        is ScenarioResult.PENDING -> exception.toString()
        is ScenarioResult.ERROR -> exception.toString()
        is ScenarioResult.FAILED -> exception.toString()
    }
}
