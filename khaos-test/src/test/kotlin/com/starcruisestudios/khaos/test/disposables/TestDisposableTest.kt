/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.disposables

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TestDisposableTest {
    @Test
    fun startsInTheGivenState() {
        assertTrue(TestDisposable(true).isDisposed)
        assertFalse(TestDisposable(false).isDisposed)
    }

    @Test
    fun isDisposedAfterDispose() {
        val disposable = TestDisposable(false)
        disposable.dispose()
        assertTrue(disposable.isDisposed)
        disposable.dispose()
        assertTrue(disposable.isDisposed)
    }

    @Test
    fun isDisposedAfterUse() {
        val disposable = TestDisposable(false)
        disposable.use { assertFalse(it.isDisposed) }
        assertTrue(disposable.isDisposed)
    }

    @Test
    fun showsItsState() {
        assertEquals("TestDisposable(isDisposed=true)", TestDisposable(true).toString())
    }
}
