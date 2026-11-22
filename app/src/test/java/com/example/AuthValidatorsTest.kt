package com.example

import com.example.util.AuthValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorsTest {

    @Test
    fun `isValidEmail validates standard email addresses`() {
        assertTrue(AuthValidators.isValidEmail("agent@pfp.ru"))
        assertTrue(AuthValidators.isValidEmail("  user.name+tag@example.com  "))
        assertFalse(AuthValidators.isValidEmail("invalid-email"))
        assertFalse(AuthValidators.isValidEmail("user@domain"))
        assertFalse(AuthValidators.isValidEmail(""))
    }

    @Test
    fun `isValidOtp requires exactly 6 digits`() {
        assertTrue(AuthValidators.isValidOtp("123456"))
        assertTrue(AuthValidators.isValidOtp(" 009911 "))
        assertFalse(AuthValidators.isValidOtp("12345"))
        assertFalse(AuthValidators.isValidOtp("12345a"))
        assertFalse(AuthValidators.isValidOtp("1234567"))
    }

    @Test
    fun `isValidPassword requires at least 6 characters`() {
        assertTrue(AuthValidators.isValidPassword("123456"))
        assertTrue(AuthValidators.isValidPassword("Secret!23"))
        assertFalse(AuthValidators.isValidPassword("12345"))
        assertFalse(AuthValidators.isValidPassword(""))
    }

    @Test
    fun `normalizeBaseUrl enforces http or https and trailing slash`() {
        assertEquals(
            "https://api.example.com/api/",
            AuthValidators.normalizeBaseUrl("https://api.example.com/api")
        )
        assertEquals(
            "http://10.0.2.2:3000/api/",
            AuthValidators.normalizeBaseUrl("  http://10.0.2.2:3000/api/  ")
        )
        assertNull(AuthValidators.normalizeBaseUrl("api.example.com/api"))
        assertNull(AuthValidators.normalizeBaseUrl("ftp://api.example.com/api"))
        assertNull(AuthValidators.normalizeBaseUrl(""))
    }

    @Test
    fun `extractHostDisplay extracts hostname cleanly`() {
        assertEquals(
            "api.pfp.example.com",
            AuthValidators.extractHostDisplay("https://api.pfp.example.com/api/")
        )
    }

    @Test
    fun `extractInviteToken parses query parameter from magic link or returns raw token`() {
        assertEquals(
            "abc123XYZ",
            AuthValidators.extractInviteToken("https://portal.pfp.ru/activate?token=abc123XYZ&utm=mail")
        )
        assertEquals(
            "raw_token_987",
            AuthValidators.extractInviteToken("  raw_token_987  ")
        )
    }
}
