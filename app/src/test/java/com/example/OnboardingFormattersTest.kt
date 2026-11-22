package com.example

import com.example.util.OnboardingFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class OnboardingFormattersTest {

    @Test
    fun formatRub_formatsWholeNumberWithSpacesAndRubleSymbol() {
        assertEquals("0 ₽", OnboardingFormatters.formatRub(null))
        assertEquals("0 ₽", OnboardingFormatters.formatRub(Double.NaN))
        assertEquals("1 250 000 ₽", OnboardingFormatters.formatRub(1_250_000.4))
    }

    @Test
    fun formatPercent_handlesWholeAndFractionalValues() {
        assertEquals("—", OnboardingFormatters.formatPercent(null))
        assertEquals("16%", OnboardingFormatters.formatPercent(16.0))
        assertTrue(OnboardingFormatters.formatPercent(14.5).startsWith("14"))
    }

    @Test
    fun isoFromAge_and_calculateAgeFromIso_roundTripAccurately() {
        val iso = OnboardingFormatters.isoFromAge(36)
        val age = OnboardingFormatters.calculateAgeFromIso(iso)
        assertEquals(36, age)
    }

    @Test
    fun isoToDisplayDate_and_parseDisplayOrIsoToIso_convertFormats() {
        assertEquals("15.05.1990", OnboardingFormatters.isoToDisplayDate("1990-05-15"))
        assertEquals("1990-05-15", OnboardingFormatters.parseDisplayOrIsoToIso("15.05.1990"))
        assertEquals("1990-05-15", OnboardingFormatters.parseDisplayOrIsoToIso("15051990"))
        assertEquals("1990-05-15", OnboardingFormatters.parseDisplayOrIsoToIso("1990-05-15"))
        assertNull(OnboardingFormatters.parseDisplayOrIsoToIso("99.99.9999"))
        assertNull(OnboardingFormatters.parseDisplayOrIsoToIso("not-a-date"))
    }

    @Test
    fun calculateAgeFromIso_rejectsInvalidYearOrMonth() {
        assertNull(OnboardingFormatters.calculateAgeFromIso("1800-01-01"))
        assertNull(OnboardingFormatters.calculateAgeFromIso("1990-13-01"))
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val validIso = "${currentYear - 25}-01-01"
        assertNotNull(OnboardingFormatters.calculateAgeFromIso(validIso))
    }
}
