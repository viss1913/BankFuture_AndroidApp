package com.example

import com.example.ui.onboarding.ClientKnowledgeStatus
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaScripts
import com.example.ui.onboarding.screens.maritalOptionsForGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AthenaOnboardingTest {

    @Test
    fun maritalOptionsForGender_usesInclusiveGenderNeutralLabels() {
        val expected = listOf(
            "married" to "В браке",
            "single" to "Не в браке",
            "civil_union" to "Гражданский брак",
            "divorced" to "В разводе"
        )
        assertEquals(expected, maritalOptionsForGender("male"))
        assertEquals(expected, maritalOptionsForGender("female"))
        assertEquals(expected, maritalOptionsForGender(null))
    }

    @Test
    fun athenaScripts_producesTailoredPromptsForAllFiveIntakeSteps() {
        val step1Unknown = AthenaScripts.messageForStep(OnboardingFormState(step = 1))
        assertTrue(step1Unknown.contains("Афина"))
        assertTrue(step1Unknown.contains("как к вам обращаться"))

        val step1KnownName = AthenaScripts.messageForStep(
            OnboardingFormState(
                step = 1,
                firstName = "Максим",
                knowledgeStatus = ClientKnowledgeStatus(
                    hasName = true,
                    hasContacts = true,
                    hasGender = false,
                    hasBirthDate = false,
                    hasFamily = false,
                    hasIncome = false,
                    hasAnyPfp = false,
                    knownLabels = listOf("ФИО", "Контакты"),
                    missingLabels = listOf("Пол", "Дата рождения")
                )
            )
        )
        assertTrue(step1KnownName.contains("Максим"))
        assertTrue(step1KnownName.contains("Имя уже в профиле"))
        assertFalse(step1KnownName.contains("как к вам обращаться"))

        val step2 = AthenaScripts.messageForStep(
            OnboardingFormState(step = 2, firstName = "Максим", gender = "male")
        )
        assertTrue(step2.contains("Максим"))
        assertTrue(step2.contains("семье"))

        val step3WithSpouse = AthenaScripts.messageForStep(
            OnboardingFormState(
                step = 3,
                firstName = "Максим",
                gender = "male",
                maritalStatus = "married"
            )
        )
        assertTrue(step3WithSpouse.contains("супруги"))
        assertTrue(step3WithSpouse.contains("семейного бюджета"))

        val step3Single = AthenaScripts.messageForStep(
            OnboardingFormState(
                step = 3,
                firstName = "Максим",
                gender = "male",
                maritalStatus = "single"
            )
        )
        assertTrue(step3Single.contains("комфортных накоплений"))
        assertFalse(step3Single.contains("супруги"))

        assertEquals("Доход супруги", com.example.ui.onboarding.screens.partnerIncomeCardTitle("male"))
        assertEquals("Доход супруга", com.example.ui.onboarding.screens.partnerIncomeCardTitle("female"))
        assertEquals("Доход супруга или супруги", com.example.ui.onboarding.screens.partnerIncomeCardTitle(null))

        val step4 = AthenaScripts.messageForStep(OnboardingFormState(step = 4))
        assertTrue(step4.contains("расход", ignoreCase = true))

        val step5 = AthenaScripts.messageForStep(OnboardingFormState(step = 5))
        assertTrue(step5.contains("кредит", ignoreCase = true))

        val step6 = AthenaScripts.messageForStep(OnboardingFormState(step = 6))
        assertTrue(step6.contains("недвижимост", ignoreCase = true))
    }

    @Test
    fun householdCashflow_combinesSpouseIncomeAndCategorizedExpenses() {
        val state = OnboardingFormState(
            gender = "male",
            maritalStatus = "married",
            avgMonthlyIncomeText = "300000",
            spouseIncomeText = "150000",
            expenseCreditsText = "30000",
            expenseMortgageText = "70000",
            expenseRentText = "0",
            expenseAlimonyText = "20000",
            expenseChildrenEducationText = "40000",
            expenseParentsSupportText = "20000",
            expenseOtherText = "80000"
        )
        assertEquals(450000.0, state.householdMonthlyIncome, 0.001)
        assertEquals(260000.0, state.totalMonthlyExpenses, 0.001)
        assertEquals(190000.0, state.freeMonthlyCashflow, 0.001)
        assertEquals(1_560_000.0, state.recommendedReserve, 0.001)
    }

    @Test
    fun syncMortgageAssetsFromCredits_addsHouseOrApartmentAsPledgedOnce() {
        var nextId = 500L
        val synced = mutableSetOf<Long>()
        val credits = listOf(
            com.example.ui.onboarding.DraftCredit(id = 10L, type = "MORTGAGE", name = "Ипотека на дом"),
            com.example.ui.onboarding.DraftCredit(id = 11L, type = "MORTGAGE", name = "Ипотека на квартиру"),
            com.example.ui.onboarding.DraftCredit(id = 12L, type = "AUTO_LOAN", name = "Автокредит")
        )

        val firstPass = com.example.ui.onboarding.OnboardingViewModel.syncMortgageAssetsFromCredits(
            credits = credits,
            existingAssets = emptyList(),
            syncedCreditIds = synced,
            allocateId = { nextId++ }
        )
        assertEquals(2, firstPass.size)
        assertEquals("Дом", firstPass[0].name)
        assertEquals("PLEDGED", firstPass[0].ownershipType)
        assertEquals(10L, firstPass[0].linkedCreditId)
        assertEquals("Квартира", firstPass[1].name)
        assertEquals("PLEDGED", firstPass[1].ownershipType)
        assertEquals(11L, firstPass[1].linkedCreditId)

        // Second pass does not duplicate already synced mortgage credits
        val secondPass = com.example.ui.onboarding.OnboardingViewModel.syncMortgageAssetsFromCredits(
            credits = credits,
            existingAssets = firstPass,
            syncedCreditIds = synced,
            allocateId = { nextId++ }
        )
        assertEquals(2, secondPass.size)
    }
}
