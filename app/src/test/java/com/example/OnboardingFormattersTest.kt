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

    @Test
    fun formatAgeYears_appliesCorrectRussianDeclension() {
        assertEquals("21 год", OnboardingFormatters.formatAgeYears(21))
        assertEquals("22 года", OnboardingFormatters.formatAgeYears(22))
        assertEquals("24 года", OnboardingFormatters.formatAgeYears(24))
        assertEquals("25 лет", OnboardingFormatters.formatAgeYears(25))
        assertEquals("18 лет", OnboardingFormatters.formatAgeYears(18))
        assertEquals("31 год", OnboardingFormatters.formatAgeYears(31))
        assertEquals("38 лет", OnboardingFormatters.formatAgeYears(38))
    }

    @Test
    fun validateClientBirthDate_handlesEmptyIncompleteValidAndErrors() {
        assertEquals(
            com.example.util.BirthDateValidation.Empty,
            OnboardingFormatters.validateClientBirthDate("")
        )
        assertEquals(
            com.example.util.BirthDateValidation.Incomplete,
            OnboardingFormatters.validateClientBirthDate("1405")
        )
        val valid = OnboardingFormatters.validateClientBirthDate("14051988")
        assertTrue(valid is com.example.util.BirthDateValidation.Valid)
        assertEquals("1988-05-14", (valid as com.example.util.BirthDateValidation.Valid).isoDate)

        val invalidCalendar = OnboardingFormatters.validateClientBirthDate("32131990")
        assertTrue(invalidCalendar is com.example.util.BirthDateValidation.Error)
        assertEquals(
            OnboardingFormatters.BIRTHDATE_ERROR_TYPO,
            (invalidCalendar as com.example.util.BirthDateValidation.Error).message
        )

        val feb31 = OnboardingFormatters.validateClientBirthDate("31021990")
        assertTrue(feb31 is com.example.util.BirthDateValidation.Error)

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val underAge = OnboardingFormatters.validateClientBirthDate("1005${currentYear - 12}")
        assertTrue(underAge is com.example.util.BirthDateValidation.Error)
        assertEquals(
            OnboardingFormatters.BIRTHDATE_ERROR_UNDER_18,
            (underAge as com.example.util.BirthDateValidation.Error).message
        )
    }

    @Test
    fun clientNameResolver_neverGreetsBySwappedSurnameAndCapitalizesFirstName() {
        // Swapped surname in firstName + real first name in lastName
        assertEquals(
            "Иван",
            com.example.util.ClientNameResolver.extractFirstName(
                firstName = "тестов",
                lastName = "иван"
            )
        )
        assertEquals(
            "Тест",
            com.example.util.ClientNameResolver.extractFirstName(
                firstName = "тестов",
                lastName = "тест"
            )
        )
        // Only a Russian surname without a first name -> null so Athena uses neutral greeting
        assertNull(
            com.example.util.ClientNameResolver.extractFirstName(
                firstName = "тестов",
                lastName = ""
            )
        )
        // Normal lowercase first name gets capitalized
        assertEquals(
            "Алексей",
            com.example.util.ClientNameResolver.extractFirstName(
                firstName = "алексей",
                lastName = "тестов"
            )
        )
        // Real Russian first name ending in -ов is preserved
        assertEquals(
            "Яков",
            com.example.util.ClientNameResolver.extractFirstName(
                firstName = "яков",
                lastName = "петров"
            )
        )
        // Normalized pair swaps back to (firstName, lastName)
        assertEquals(
            "Иван" to "Тестов",
            com.example.util.ClientNameResolver.normalizeNamePair("тестов", "иван")
        )
    }

    @Test
    fun validateChildBirthDate_acceptsZeroToSixtyAndRejectsFutureOrInvalid() {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        assertEquals(
            com.example.util.BirthDateValidation.Empty,
            OnboardingFormatters.validateChildBirthDate("")
        )
        assertEquals(
            com.example.util.BirthDateValidation.Incomplete,
            OnboardingFormatters.validateChildBirthDate("1209")
        )

        val validChild = OnboardingFormatters.validateChildBirthDate("1209${currentYear - 7}")
        assertTrue(validChild is com.example.util.BirthDateValidation.Valid)

        val futureChild = OnboardingFormatters.validateChildBirthDate("0101${currentYear + 2}")
        assertTrue(futureChild is com.example.util.BirthDateValidation.Error)

        val invalidDate = OnboardingFormatters.validateChildBirthDate("31022019")
        assertTrue(invalidDate is com.example.util.BirthDateValidation.Error)
    }

    @Test
    fun childAthenaReaction_coversAllFourAgeBrackets() {
        assertEquals("до 1 года", OnboardingFormatters.formatChildAgeBadge(0))
        assertEquals("7 лет", OnboardingFormatters.formatChildAgeBadge(7))

        val toddler = OnboardingFormatters.childAthenaReaction(4)
        assertTrue(toddler.startsWith("4 года"))
        assertTrue(toddler.contains("семейные выплаты"))

        val school = OnboardingFormatters.childAthenaReaction(10)
        assertTrue(school.startsWith("10 лет"))
        assertTrue(school.contains("кружки"))

        val teen = OnboardingFormatters.childAthenaReaction(16)
        assertTrue(teen.startsWith("16 лет"))
        assertTrue(teen.contains("обучение"))

        val adultChild = OnboardingFormatters.childAthenaReaction(20)
        assertTrue(adultChild.startsWith("20 лет"))
        assertTrue(adultChild.contains("совместные цели"))
    }
}
