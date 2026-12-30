/*
 * Copyright (c) 2022 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.junit5.descriptors

import com.starcruisestudios.khaos.test.api.KhaosLogAdapter

/**
 * A [KhaosLogContext] that stores messages in memory until it is flushed, so
 * that they are not mixed with those of a context on another thread.
 *
 * Flushing writes to the log on the calling thread. Build tools assign the
 * output to the test that this thread is executing.
 *
 * @param logAdapter the log adapter messages will be flushed to.
 * @param turn what all contexts that write to the same log have in common.
 */
internal class BufferedLogContext(
    private val logAdapter: KhaosLogAdapter,
    private val turn: Turn = Turn()
) : KhaosLogContext {
    private val headings = mutableListOf<Heading>()
    private var messages = mutableListOf<Message>()

    override fun info(message: String) {
        messages.add { it.info(message) }
    }

    override fun warn(message: String) {
        messages.add { it.warn(message) }
    }

    override fun error(message: String) {
        messages.add { it.error(message) }
    }

    override fun getChild(logAdapter: KhaosLogAdapter): KhaosLogContext = BufferedLogContext(logAdapter, turn)

    override fun printHeading(level: Int, print: () -> Unit) {
        flush()
        print()
        headings.removeAll { it.level >= level }
        headings.add(Heading(level, messages))
        messages = mutableListOf()
    }

    override fun flush() {
        synchronized(turn) {
            if (messages.isEmpty() && headings.all { it.isWritten }) {
                return
            }
            if (turn.lastContext !== this) {
                // Another specification wrote something in between, so say
                // again what the messages belong to.
                headings.forEach { it.isWritten = false }
                turn.lastContext = this
            }
            headings.filter { !it.isWritten }.forEach { heading ->
                heading.messages.forEach { it(logAdapter) }
                heading.isWritten = true
            }
            messages.forEach { it(logAdapter) }
            messages.clear()
        }
    }

    /** Lets one context write at a time, and knows which one was the last. */
    class Turn {
        var lastContext: KhaosLogContext? = null
    }

    private class Heading(val level: Int, val messages: List<Message>) {
        var isWritten = false
    }
}

private typealias Message = (KhaosLogAdapter) -> Unit
