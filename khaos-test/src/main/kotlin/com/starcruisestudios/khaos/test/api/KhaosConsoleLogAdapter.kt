/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.api

/**
 * [KhaosLogAdapter] implementation that writes messages to the standard output,
 * for projects that do not have a logging backend.
 */
class KhaosConsoleLogAdapter : KhaosLogAdapter {
    override fun info(message: String) = println(message)

    override fun warn(message: String) = println(message)

    override fun error(message: String) = println(message)
}
