/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5

import com.starcruisestudios.khaos.test.api.KhaosLogAdapter
import com.starcruisestudios.khaos.test.junit5.engine.KhaosTestEngine
import org.junit.platform.engine.discovery.DiscoverySelectors
import org.junit.platform.testkit.engine.EngineExecutionResults
import org.junit.platform.testkit.engine.EngineTestKit
import org.junit.platform.testkit.engine.Events
import java.util.Collections

/** Keeps the lines that specifications log. */
internal class TestLog : KhaosLogAdapter {
    private val messages = Collections.synchronizedList(mutableListOf<String>())
    val lines: List<String> get() = synchronized(messages) { messages.toList() }

    override fun info(message: String) {
        messages.add(message)
    }

    override fun warn(message: String) = info(message)

    override fun error(message: String) = info(message)
}

/** Executes the [specifications] with the given configuration [parameters]. */
internal fun executeSpecifications(
    vararg specifications: Class<*>,
    parameters: Map<String, String> = emptyMap()
): EngineExecutionResults = EngineTestKit.engine(KhaosTestEngine())
    .selectors(*specifications.map { DiscoverySelectors.selectClass(it) }.toTypedArray())
    .configurationParameters(parameters)
    .execute()

/** The names of what these events are about. */
internal fun Events.names(): List<String> = list().map { it.testDescriptor.displayName }
