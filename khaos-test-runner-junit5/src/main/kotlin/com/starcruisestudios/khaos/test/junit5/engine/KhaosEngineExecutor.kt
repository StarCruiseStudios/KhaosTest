/*
 * Copyright (c) 2022 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5.engine

import com.starcruisestudios.khaos.test.api.ScenarioResult
import com.starcruisestudios.khaos.test.junit5.descriptors.KhaosLogContext
import com.starcruisestudios.khaos.test.junit5.descriptors.KhaosSpecTestDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.junit.platform.engine.ExecutionRequest
import org.junit.platform.engine.support.descriptor.EngineDescriptor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * [KhaosExecutor] implementation that will execute tests described by an
 * [EngineDescriptor].
 */
internal object KhaosEngineExecutor : KhaosExecutor<EngineDescriptor> {

    override suspend fun executeDescriptor(
        request: ExecutionRequest,
        testDescriptor: EngineDescriptor,
        executor: KhaosExecutorCollection,
        logContext: KhaosLogContext
    ) {
        KhaosTestExecutor.executeContainer(request, testDescriptor, { "No test specifications found." }) {
            if (request.configurationParameters.khaosParameters().parallel) {
                runParallel(request, testDescriptor, executor, logContext)
            } else {
                runSequential(request, testDescriptor, executor, logContext)
            }

            logContext.flush()
            return@executeContainer ScenarioResult.PASSED
        }
    }

    /**
     * Runs each specification on a thread of its own pool, so that those that
     * block do not keep the threads of [Dispatchers] from the code under test.
     */
    private suspend fun runParallel(
        request: ExecutionRequest,
        testDescriptor: EngineDescriptor,
        executor: KhaosExecutorCollection,
        logContext: KhaosLogContext
    ) {
        val specifications = testDescriptor.children.filterIsInstance<KhaosSpecTestDescriptor>()
        val threadCount = specifications.size.coerceIn(1, Runtime.getRuntime().availableProcessors())
        val threadNumber = AtomicInteger()
        val classLoader = Thread.currentThread().contextClassLoader
        val threads = Executors.newFixedThreadPool(threadCount) { runnable ->
            Thread(runnable, "KhaosTest-${threadNumber.incrementAndGet()}").apply {
                isDaemon = true
                contextClassLoader = classLoader
            }
        }
        threads.asCoroutineDispatcher().use { dispatcher ->
            coroutineScope {
                specifications.forEach { specification ->
                    launch(dispatcher) {
                        val childLogContext = logContext.getChild(specification.specificationInstance.logAdapter)
                        executor.execute(request, specification, childLogContext)
                    }
                }
            }
        }
    }

    private suspend inline fun runSequential(
        request: ExecutionRequest,
        testDescriptor: EngineDescriptor,
        executor: KhaosExecutorCollection,
        logContext: KhaosLogContext
    ) {
        testDescriptor.children
            .filterIsInstance<KhaosSpecTestDescriptor>()
            .forEach { childDescriptor ->
                val childLogContext = logContext.getChild(childDescriptor.specificationInstance.logAdapter)
                executor.execute(request, childDescriptor, childLogContext)
                childLogContext.flush()
            }
    }
}
