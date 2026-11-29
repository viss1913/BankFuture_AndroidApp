package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

sealed interface BirthDateValidation {
    data object Empty : BirthDateValidation
    data object Incomplete : BirthDateValidation
    data class Valid(val isoDate: String, val age: Int) : BirthDateValidation
    data class Error(val message: String, val isUnderAge: Boolean = false) : BirthDateValidation
}

object OnboardingFormatters {

    const val BIRTHDATE_ERROR_TYPO = "Проверьте, пожалуйста, дату рождения — кажется, в ней опечатка"
    const val BIRTHDATE_ERROR_UNDER_18 = "Сервис доступен пользователям старше 18 лет"
    const val CHILD_BIRTHDATE_ERROR_REQUIRED = "Укажите дату рождения или удалите запись"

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

    /**
     * Automatically capitalizes the first non-whitespace letter (e.g., child name "ваня" -> "Ваня").
     */
    fun capitalizeFirstLetter(raw: String): String {
        if (raw.isEmpty()) return raw
        val firstIdx = raw.indexOfFirst { !it.isWhitespace() }
        if (firstIdx < 0) return raw
        val ch = raw[firstIdx]
        val upper = ch.uppercaseChar()
        return if (upper == ch) raw else raw.substring(0, firstIdx) + upper + raw.substring(firstIdx + 1)
    }

    /**
     * Dynamic annual education benchmark for a 5-year university program:
     * "~{round(amount / 5)} ₽ в год за 5 лет обучения".
     */
    fun formatEducationPerYearHint(totalAmount: Double?): String? {
        if (totalAmount == null || totalAmount <= 0.0 || totalAmount.isNaN() || totalAmount.isInfinite()) {
            return null
        }
        val perYear = (totalAmount / 5.0).roundToLong()
        return "~${rubFormatter.format(perYear)} ₽ в год за 5 лет обучения"
    }

    fun formatPercent(value: Double?): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "—"
        return if (value % 1.0 == 0.0) {
            "${value.toInt()}%"
        } else {
            String.format(Locale("ru", "RU"), "%.1f%%", value)
        }
    }

    /**
     * Formats age in Russian with proper declension: "21 год", "22 года", "25 лет".
     */
    fun formatAgeYears(age: Int): String {
        val absAge = kotlin.math.abs(age)
        val mod100 = absAge % 100
        val mod10 = absAge % 10
        val suffix = when {
            mod100 in 11..14 -> "лет"
            mod10 == 1 -> "год"
            mod10 in 2..4 -> "года"
            else -> "лет"
        }
        return "$age $suffix"
    }

    /**
     * Compact age label for child mini-card headers ("до 1 года", "1 год", "7 лет").
     */
    fun formatChildAgeBadge(age: Int): String {
        return if (age <= 0) "до 1 года" else formatAgeYears(age)
    }

    /**
     * Dynamic Athena insight tailored to a child's age bracket.
     */
    fun childAthenaReaction(age: Int): String {
        val safeAge = age.coerceAtLeast(0)
        return when {
            safeAge <= 6 -> {
                val ageLead = if (safeAge == 0) "До 1 года" else formatAgeYears(safeAge)
                "$ageLead — учтём семейные выплаты, защиту и старт накоплений на будущее"
            }
            safeAge <= 13 -> {
                "${formatAgeYears(safeAge)} — заложим расходы на развитие, кружки и горизонт накоплений на вуз"
            }
            safeAge <= 17 -> {
                "${formatAgeYears(safeAge)} — учтём ближайшие цели на обучение и финансовый старт"
            }
            else -> {
                "${formatAgeYears(safeAge)} — проверим, как учесть поддержку и совместные цели семьи"
            }
        }
    }

    fun isValidCalendarDate(year: Int, month: Int, day: Int): Boolean {
        if (year < 1900 || month !in 1..12 || day !in 1..31) return false
        return try {
            val cal = Calendar.getInstance().apply {
                isLenient = false
                clear()
                set(year, month - 1, day)
            }
            cal.get(Calendar.YEAR) == year &&
                cal.get(Calendar.MONTH) == month - 1 &&
                cal.get(Calendar.DAY_OF_MONTH) == day
        } catch (_: Exception) {
            false
        }
    }

    fun calculateAgeFromIso(isoDate: String): Int? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (!isValidCalendarDate(year, month, day)) return null

        val now = Calendar.getInstance()
        val currentYear = now.get(Calendar.YEAR)
        val currentMonth = now.get(Calendar.MONTH) + 1
        val currentDay = now.get(Calendar.DAY_OF_MONTH)

        var age = currentYear - year
        if (currentMonth < month || (currentMonth == month && currentDay < day)) {
            age--
        }
        if (age < 0) return null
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

    fun isoToUtcMillis(isoDate: String): Long? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (!isValidCalendarDate(year, month, day)) return null
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day)
        }.timeInMillis
    }

    fun utcMillisToDisplayDigits(utcMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "%02d%02d%04d", day, month, year)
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
            if (!isValidCalendarDate(year, month, day)) return null
            val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            return if (calculateAgeFromIso(iso) != null) iso else null
        }
        val compactMatch = Regex("^(\\d{2})(\\d{2})(\\d{4})$").matchEntire(trimmed)
        if (compactMatch != null) {
            val day = compactMatch.groupValues[1].toIntOrNull() ?: return null
            val month = compactMatch.groupValues[2].toIntOrNull() ?: return null
            val year = compactMatch.groupValues[3].toIntOrNull() ?: return null
            if (!isValidCalendarDate(year, month, day)) return null
            val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            return if (calculateAgeFromIso(iso) != null) iso else null
        }
        return null
    }

    /**
     * Validates an adult client's birth date input (empty, typing prefix, valid 18..100, or error).
     */
    fun validateClientBirthDate(input: String): BirthDateValidation {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return BirthDateValidation.Empty

        // Support ISO format directly (e.g. from prefilled profile)
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) {
            val age = calculateAgeFromIso(trimmed)
                ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            return when {
                age < 18 -> BirthDateValidation.Error(BIRTHDATE_ERROR_UNDER_18, isUnderAge = true)
                age > 100 -> BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
                else -> BirthDateValidation.Valid(trimmed, age)
            }
        }

        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return BirthDateValidation.Empty

        if (digits.length >= 2) {
            val day = digits.substring(0, 2).toIntOrNull() ?: 0
            if (day !in 1..31) {
                return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            }
        }
        if (digits.length >= 4) {
            val month = digits.substring(2, 4).toIntOrNull() ?: 0
            if (month !in 1..12) {
                return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            }
        }
        if (digits.length < 8) {
            return BirthDateValidation.Incomplete
        }

        val day = digits.substring(0, 2).toIntOrNull() ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
        val month = digits.substring(2, 4).toIntOrNull() ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
        val year = digits.substring(4, 8).toIntOrNull() ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)

        if (!isValidCalendarDate(year, month, day)) {
            return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
        }
        val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        val age = calculateAgeFromIso(iso)
            ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)

        return when {
            age < 18 -> BirthDateValidation.Error(BIRTHDATE_ERROR_UNDER_18, isUnderAge = true)
            age > 100 -> BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            else -> BirthDateValidation.Valid(iso, age)
        }
    }

    /**
     * Validates a child's birth date input (empty, typing prefix, valid 0..60 and not in future, or error).
     */
    fun validateChildBirthDate(input: String): BirthDateValidation {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return BirthDateValidation.Empty

        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) {
            val age = calculateAgeFromIso(trimmed)
                ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            return if (age in 0..60) {
                BirthDateValidation.Valid(trimmed, age)
            } else {
                BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            }
        }

        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return BirthDateValidation.Empty

        if (digits.length >= 2) {
            val day = digits.substring(0, 2).toIntOrNull() ?: 0
            if (day !in 1..31) {
                return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            }
        }
        if (digits.length >= 4) {
            val month = digits.substring(2, 4).toIntOrNull() ?: 0
            if (month !in 1..12) {
                return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
            }
        }
        if (digits.length < 8) {
            return BirthDateValidation.Incomplete
        }

        val day = digits.substring(0, 2).toIntOrNull() ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
        val month = digits.substring(2, 4).toIntOrNull() ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
        val year = digits.substring(4, 8).toIntOrNull() ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)

        if (!isValidCalendarDate(year, month, day)) {
            return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
        }
        val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        val age = calculateAgeFromIso(iso)
            ?: return BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)

        return if (age in 0..60) {
            BirthDateValidation.Valid(iso, age)
        } else {
            BirthDateValidation.Error(BIRTHDATE_ERROR_TYPO)
        }
    }
}
