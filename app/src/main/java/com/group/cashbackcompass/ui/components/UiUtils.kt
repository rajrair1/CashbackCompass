package com.group.cashbackcompass.ui.components

import java.util.Locale
import kotlin.math.roundToInt

fun formatMiles(miles: Double?): String {
    if (miles == null) return "Distance unavailable"
    val rounded = (miles * 10.0).roundToInt() / 10.0
    return String.format(Locale.US, "%.1f mi", rounded)
}

fun formatPercent(percent: Double): String = String.format(Locale.US, "%.1f%%", percent)
