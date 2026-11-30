package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object IndianCurrencyFormatter {

    fun formatInr(amount: Double, includeSymbol: Boolean = true): String {
        val safeAmount = if (amount.isNaN() || amount.isInfinite() || amount < 0) 0L else amount.roundToLong()
        val formatted = formatIndianNumber(safeAmount)
        return if (includeSymbol) "₹ $formatted" else formatted
    }

    fun formatIndianNumber(value: Long): String {
        val negative = value < 0
        val digits = kotlin.math.abs(value).toString()
        if (digits.length <= 3) {
            return if (negative) "-$digits" else digits
        }
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        val result = "$groupedRest,$lastThree"
        return if (negative) "-$result" else result
    }

    fun parseAmount(raw: String): Double {
        val cleaned = raw.replace(",", "").replace("₹", "").trim()
        return cleaned.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }

    fun isValidIndianMobile(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> digits.first() in '6'..'9'
            digits.length == 12 && digits.startsWith("91") -> digits[2] in '6'..'9'
            else -> false
        }
    }

    fun normalizeIndianMobile(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length == 12 && digits.startsWith("91")) digits.drop(2) else digits.takeLast(10)
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale("en", "IN"))
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("en", "IN"))
        return sdf.format(Date(millis))
    }

    fun formatPercent(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        return DecimalFormat("0.##", symbols).format(value) + "%"
    }
}
