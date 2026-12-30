/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.disposables

/**
 * An [AutoCloseable] that can be set and used inside test cases, such as those
 * of a type that contains or closes others.
 *
 * It can start in either state, and closing it more than once is allowed.
 *
 * @param isDisposed Whether the object is already disposed.
 */
class TestDisposable(isDisposed: Boolean) : AutoCloseable {
    /**
     * Gets a value indicating whether the object is disposed.
     */
    var isDisposed: Boolean = isDisposed
        private set

    /**
     * Disposes the object. This is the same as [close].
     */
    fun dispose() {
        isDisposed = true
    }

    override fun close() = dispose()

    override fun toString(): String = "TestDisposable(isDisposed=$isDisposed)"
}
