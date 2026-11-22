package com.example.util

import java.net.URI

object AuthValidators {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isValidOtp(code: String): Boolean = code.trim().length == 6 && code.trim().all { it.isDigit() }

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun normalizeBaseUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        return try {
            val uri = URI(trimmed)
            if (uri.host.isNullOrBlank()) return null
            if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        } catch (_: Exception) {
            null
        }
    }

    fun extractHostDisplay(baseUrl: String): String {
        return try {
            val uri = URI(baseUrl)
            uri.host ?: baseUrl
        } catch (_: Exception) {
            baseUrl
        }
    }

    /**
     * Extracts the `token` query parameter if the user pastes a full activation magic-link URL,
     * otherwise returns the trimmed token directly.
     */
    fun extractInviteToken(input: String): String {
        val trimmed = input.trim()
        if (trimmed.contains("token=")) {
            val match = Regex("[?&]token=([^&#\\s]+)").find(trimmed)
            if (match != null) {
                return match.groupValues[1]
            }
        }
        return trimmed
    }
}
