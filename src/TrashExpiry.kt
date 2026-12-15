package com.gal.util

import java.util.Date
import kotlin.math.ceil
import kotlin.math.max

private const val DAY_MS = 24L * 60 * 60 * 1000

/** Whole days left before [expiresAt] (rounded up, never negative); null if there is no expiry. */
fun daysUntilExpiry(expiresAt: Date?, now: Date = Date()): Int? =
    expiresAt?.let { max(0, ceil((it.time - now.time).toDouble() / DAY_MS).toInt()) }
