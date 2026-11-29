package com.example.util

import java.util.Locale

/**
 * Single source of truth for resolving a user's greeting first name (Имя)
 * from structured profile fields or a combined Russian ФИО / displayName string.
 * Prevents Athena from addressing the user by surname (Фамилия) and always
 * capitalizes the first letter properly.
 */
object ClientNameResolver {

    private val russianLocale = Locale("ru", "RU")

    private val knownFirstNameExceptions = setOf(
        "яков", "вова", "сева", "лёва", "лева", "любава", "слава", "савва"
    )

    private val strongSurnameSuffixes = listOf(
        "ский", "ская", "цкий", "цкая",
        "ович", "евич",
        "енко", "чук",
        "ых", "их"
    )

    private val commonSurnameSuffixes = listOf(
        "ова", "ева", "ёва",
        "ов", "ев", "ёв"
    )

    private fun isValidToken(token: String): Boolean {
        val clean = token.trim()
        if (clean.length < 2) return false
        if (clean.contains("@")) return false
        if (clean.startsWith("Клиент", ignoreCase = true)) return false
        if (clean.equals("Новый", ignoreCase = true)) return false
        if (clean.equals("Агент", ignoreCase = true)) return false
        if (clean.all { it.isDigit() || it == '#' }) return false
        return true
    }

    fun looksLikeSurname(token: String): Boolean {
        val lower = token.trim().lowercase(russianLocale)
        if (lower.length < 4) return false
        if (lower in knownFirstNameExceptions) return false
        if (strongSurnameSuffixes.any { lower.endsWith(it) }) return true
        if (lower.length >= 5 && commonSurnameSuffixes.any { lower.endsWith(it) }) return true
        return false
    }

    fun capitalizeName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed.split("-").joinToString("-") { segment ->
            val clean = segment.trim()
            if (clean.isEmpty()) {
                ""
            } else {
                val isAllUpper = clean.length >= 2 && clean.all { !it.isLetter() || it.isUpperCase() }
                val base = if (isAllUpper) clean.lowercase(russianLocale) else clean
                base.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(russianLocale) else ch.toString()
                }
            }
        }
    }

    /**
     * Heals swapped (firstName, lastName) pairs coming from backend profiles or legacy forms
     * where a Russian surname (e.g. "тестов", "Иванов") ended up in first_name while the
     * actual first name is in last_name. Also capitalizes both values cleanly.
     */
    fun normalizeNamePair(firstName: String?, lastName: String?): Pair<String, String> {
        val rawFirst = firstName?.trim().orEmpty()
        val rawLast = lastName?.trim().orEmpty()
        if (rawFirst.isNotEmpty() && rawLast.isNotEmpty()) {
            val firstTokens = rawFirst.split(Regex("\\s+")).filter { it.isNotBlank() }
            val lastTokens = rawLast.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (firstTokens.size == 1 && lastTokens.size == 1) {
                val firstLooksSurname = looksLikeSurname(firstTokens[0])
                val lastLooksSurname = looksLikeSurname(lastTokens[0])
                if (firstLooksSurname && !lastLooksSurname && isValidToken(lastTokens[0])) {
                    return capitalizeName(lastTokens[0]) to capitalizeName(firstTokens[0])
                }
            }
        }
        return capitalizeName(rawFirst) to capitalizeName(rawLast)
    }

    /**
     * Extracts the user's capitalized first name for personal greetings ("Алексей, ...").
     * Prefers explicit [firstName] when available, detects swapped (firstName, lastName) pairs,
     * avoids addressing the user by an obvious Russian surname, and parses [displayName]
     * respecting standard Russian "Фамилия Имя Отчество" / "Фамилия Имя" order.
     */
    fun extractFirstName(
        firstName: String? = null,
        lastName: String? = null,
        displayName: String? = null
    ): String? {
        val explicitFirst = firstName?.trim().orEmpty()
        val explicitLast = lastName?.trim().orEmpty()

        if (explicitFirst.isNotEmpty()) {
            val tokens = explicitFirst.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (tokens.size == 1 && isValidToken(tokens[0])) {
                val firstToken = tokens[0]
                if (looksLikeSurname(firstToken)) {
                    val lastTokens = explicitLast.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val candidateFromLast = lastTokens.firstOrNull {
                        isValidToken(it) && !looksLikeSurname(it)
                    }
                    if (candidateFromLast != null) {
                        return capitalizeName(candidateFromLast)
                    }
                    val fromDisplay = extractFromDisplayName(displayName, excludedSurname = firstToken)
                    if (fromDisplay != null) {
                        return capitalizeName(fromDisplay)
                    }
                    return null
                }
                return capitalizeName(firstToken)
            }
            if (tokens.size >= 2) {
                val picked = pickFromTokens(tokens, knownLastName = explicitLast)
                if (picked != null && !looksLikeSurname(picked)) {
                    return capitalizeName(picked)
                }
            }
        }

        val fromDisplay = extractFromDisplayName(displayName, excludedSurname = explicitLast.takeIf { it.isNotBlank() })
        return fromDisplay?.let(::capitalizeName)
    }

    private fun extractFromDisplayName(displayName: String?, excludedSurname: String?): String? {
        val raw = displayName?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val parts = raw.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        val picked = pickFromTokens(parts, knownLastName = excludedSurname)
        if (picked != null && looksLikeSurname(picked)) return null
        return picked
    }

    private fun pickFromTokens(parts: List<String>, knownLastName: String? = null): String? {
        val cleanLast = knownLastName?.trim()?.takeIf { it.isNotBlank() }
        if (cleanLast != null && parts.size >= 2) {
            val nonLast = parts.firstOrNull { !it.equals(cleanLast, ignoreCase = true) && isValidToken(it) }
            if (nonLast != null) return nonLast
        }

        val candidate = when {
            parts.size == 1 -> parts[0]
            parts.size >= 3 -> parts[1] // Standard "Фамилия Имя Отчество"
            else -> {
                val first = parts[0]
                val second = parts[1]
                val firstIsSurname = looksLikeSurname(first)
                val secondIsSurname = looksLikeSurname(second)
                when {
                    firstIsSurname && !secondIsSurname -> second
                    secondIsSurname && !firstIsSurname -> first
                    else -> second // Default app convention: displayName = "$lastName $firstName"
                }
            }
        }
        return candidate.takeIf(::isValidToken)
    }
}
