package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

object OnboardingFormatters {

    private val rubFormatter: DecimalFormat by lazy {
        val symbols = DecimalFormatSymbols(Locale("ru", "RU")).apply {
            groupingSeparator = ' '
        }
        DecimalFormat("#,###", symbols)
    }

    fun formatRub(amount: Double?): String {
        if (amount == null || amount.isNaN() || amount.isInfinite()) return "0 ₽"
        return "${rubFormatter.format(amount.roundToLong())} ₽"
    }

    fun formatPercent(value: Double?): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "—"
        return if (value % 1.0 == 0.0) {
            "${value.toInt()}%"
        } else {
            String.format(Locale("ru", "RU"), "%.1f%%", value)
        }
    }

    fun calculateAgeFromIso(isoDate: String): Int? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year < 1900 || month !in 1..12 || day !in 1..31) return null

        val now = Calendar.getInstance()
        val currentYear = now.get(Calendar.YEAR)
        val currentMonth = now.get(Calendar.MONTH) + 1
        val currentDay = now.get(Calendar.DAY_OF_MONTH)

        var age = currentYear - year
        if (currentMonth < month || (currentMonth == month && currentDay < day)) {
            age--
        }
        return age.coerceIn(0, 120)
    }

    fun isoFromAge(age: Int): String {
        val clamped = age.coerceIn(18, 95)
        val now = Calendar.getInstance()
        val birthYear = now.get(Calendar.YEAR) - clamped
        val month = now.get(Calendar.MONTH) + 1
        val day = now.get(Calendar.DAY_OF_MONTH).coerceAtMost(28)
        return String.format(Locale.US, "%04d-%02d-%02d", birthYear, month, day)
    }

    fun isoToDisplayDate(isoDate: String): String {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return isoDate
        return "${parts[2]}.${parts[1]}.${parts[0]}"
    }

    fun parseDisplayOrIsoToIso(input: String): String? {
        val trimmed = input.trim()
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) {
            return if (calculateAgeFromIso(trimmed) != null) trimmed else null
        }
        val dotMatch = Regex("^(\\d{2})\\.(\\d{2})\\.(\\d{4})$").matchEntire(trimmed)
        if (dotMatch != null) {
            val day = dotMatch.groupValues[1].toIntOrNull() ?: return null
            val month = dotMatch.groupValues[2].toIntOrNull() ?: return null
            val year = dotMatch.groupValues[3].toIntOrNull() ?: return null
            if (day !in 1..31 || month !in 1..12 || year !in 1920..2026) return null
            return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        }
        val compactMatch = Regex("^(\\d{2})(\\d{2})(\\d{4})$").matchEntire(trimmed)
        if (compactMatch != null) {
            val day = compactMatch.groupValues[1].toIntOrNull() ?: return null
            val month = compactMatch.groupValues[2].toIntOrNull() ?: return null
            val year = compactMatch.groupValues[3].toIntOrNull() ?: return null
            if (day !in 1..31 || month !in 1..12 || year !in 1920..2026) return null
            return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        }
        return null
    }
}
