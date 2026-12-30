/*
 * Copyright (c) 2026 StarCruiseStudios, LLC. All rights reserved.
 * Licensed under the MIT license.
 * See LICENSE file in the project root for details.
 */

package com.starcruisestudios.khaos.test.validate

/** Texts up to this length are easy to compare without help. */
private const val SHORT_TEXT_LENGTH = 40

/** Lists up to this size are easy to compare without help. */
private const val SHORT_LIST_SIZE = 5

private const val EXCERPT_LENGTH_BEFORE = 20
private const val EXCERPT_LENGTH_AFTER = 40

/**
 * Describes why the [actual] value, which is not equal to the [expected] one,
 * should have been.
 */
internal fun describeInequality(actual: Any?, expected: Any?): String {
    val difference = when {
        actual is String && expected is String -> describeTextDifference(actual, expected)
        actual is List<*> && expected is List<*> -> describeListDifference(actual, expected)
        else -> null
    }
    if (difference != null) {
        return "The value '$actual' should match value '$expected'.\n$difference"
    }

    val (actualText, expectedText) = describeBoth(actual, expected)
    return "The value $actualText should match value $expectedText."
}

private fun describeTextDifference(actual: String, expected: String): String? {
    if (listOf(actual, expected).all { it.length <= SHORT_TEXT_LENGTH && '\n' !in it }) {
        return null
    }

    val index = actual.commonPrefixWith(expected).length
    val before = actual.take(index)
    val line = before.count { it == '\n' } + 1
    val column = index - before.lastIndexOf('\n')
    return """
        |The texts differ at index $index (line $line, column $column):
        |  actual:   ${actual.excerptAt(index)}
        |  expected: ${expected.excerptAt(index)}
    """.trimMargin()
}

private fun String.excerptAt(index: Int): String {
    val start = (index - EXCERPT_LENGTH_BEFORE).coerceAtLeast(0)
    val end = (index + EXCERPT_LENGTH_AFTER).coerceAtMost(length)
    val excerpt = substring(start, end)
        .replace("\r", "\\r")
        .replace("\n", "\\n")
        .replace("\t", "\\t")
    return (if (start > 0) "..." else "") + excerpt + (if (end < length) "..." else "")
}

private fun describeListDifference(actual: List<*>, expected: List<*>): String? {
    val isShort = actual.size <= SHORT_LIST_SIZE && expected.size <= SHORT_LIST_SIZE
    if (isShort && actual.toString() != expected.toString()) {
        return null
    }

    val index = actual.zip(expected).indexOfFirst { (a, b) -> a != b }
    if (index >= 0) {
        val (actualText, expectedText) = describeBoth(actual[index], expected[index])
        return "The lists differ at index $index: actual $actualText, expected $expectedText."
    }
    if (actual.size != expected.size) {
        val common = minOf(actual.size, expected.size)
        return "The lists differ at index $common: actual has ${actual.size} elements, expected has ${expected.size}."
    }
    return null
}

/** Quotes both values, with their types if they look the same without them. */
private fun describeBoth(actual: Any?, expected: Any?): Pair<String, String> {
    val sameLook = actual.toString() == expected.toString()
    if (!sameLook || actual?.javaClass == expected?.javaClass) {
        return "'$actual'" to "'$expected'"
    }

    val simpleNames = actual.simpleTypeName() to expected.simpleTypeName()
    val (actualType, expectedType) = if (simpleNames.first != simpleNames.second) {
        simpleNames
    } else {
        actual?.javaClass?.name to expected?.javaClass?.name
    }
    return "'$actual' of type $actualType" to "'$expected' of type $expectedType"
}

private fun Any?.simpleTypeName(): String? = this?.let { it::class.simpleName ?: it.javaClass.name }
