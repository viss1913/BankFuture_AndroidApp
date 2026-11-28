package com.example

import com.example.data.model.AgentClientRow
import com.example.data.model.AuthMeResponse
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.OnboardingViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingKnowledgeTest {

    @Test
    fun onboardingFormState_startsWithoutFabricatedDefaults() {
        val state = OnboardingFormState()
        assertNull(state.gender)
        assertNull(state.age)
        assertNull(state.birthDateIso)
        assertEquals("", state.birthDateInput)
        assertNull(state.maritalStatus)
        assertNull(state.employmentType)
        assertEquals("", state.avgMonthlyIncomeText)
        assertEquals(0.0, state.totalMonthlyExpenses, 0.001)
        assertEquals(0.0, state.recommendedReserve, 0.001)
    }

    @Test
    fun buildClientKnowledgeStatus_emptyProfile_knowsNothing() {
        val status = OnboardingViewModel.buildClientKnowledgeStatus(
            profile = null,
            draftClient = null
        )
        assertFalse(status.knowsAnythingMeaningful)
        assertTrue(status.knownLabels.isEmpty())
        assertEquals(
            listOf(
                "Пол",
                "Дата рождения",
                "ФИО",
                "Семья и дети",
                "Доходы и расходы",
                "Цели и риск-профиль"
            ),
            status.missingLabels
        )
    }

    @Test
    fun buildClientKnowledgeStatus_minimalAgent_knowsOnlyContacts() {
        val profile = AuthMeResponse(
            id = 10,
            email = "newagent@example.com",
            role = "agent",
            agentId = 42
        )
        val status = OnboardingViewModel.buildClientKnowledgeStatus(
            profile = profile,
            draftClient = null
        )

        assertTrue(status.hasContacts)
        assertFalse(status.hasName)
        assertFalse(status.hasGender)
        assertFalse(status.hasBirthDate)
        assertFalse(status.hasFamily)
        assertFalse(status.hasIncome)
        assertFalse(status.hasAnyPfp)
        assertEquals(listOf("Контакты"), status.knownLabels)
        assertTrue(status.missingLabels.contains("Пол"))
        assertTrue(status.missingLabels.contains("Дата рождения"))
        assertTrue(status.missingLabels.contains("ФИО"))
        assertTrue(status.missingLabels.contains("Семья и дети"))
        assertTrue(status.missingLabels.contains("Доходы и расходы"))
        assertTrue(status.missingLabels.contains("Цели и риск-профиль"))
    }

    @Test
    fun buildClientKnowledgeStatus_familyOfficeAgent_knowsNameContactsGenderOnly() {
        val profile = AuthMeResponse(
            id = 11,
            email = "fo@example.com",
            role = "agent",
            agentId = 55,
            firstName = "Алексей",
            lastName = "Смирнов",
            phone = "+79990001122",
            gender = "male",
            birthDate = null
        )
        val status = OnboardingViewModel.buildClientKnowledgeStatus(
            profile = profile,
            draftClient = null
        )

        assertTrue(status.hasName)
        assertTrue(status.hasContacts)
        assertTrue(status.hasGender)
        assertFalse(status.hasBirthDate)
        assertFalse(status.hasFamily)
        assertFalse(status.hasIncome)
        assertEquals(listOf("ФИО", "Контакты", "Пол"), status.knownLabels)
        assertEquals(
            listOf("Дата рождения", "Семья и дети", "Доходы и расходы", "Цели и риск-профиль"),
            status.missingLabels
        )
    }

    @Test
    fun buildClientKnowledgeStatus_draftClientCard_mergesBirthFamilyAndIncome() {
        val profile = AuthMeResponse(
            id = 12,
            email = "client-agent@example.com",
            role = "agent",
            agentId = 77
        )
        val draft = AgentClientRow(
            id = 501,
            firstName = "Елена",
            lastName = "Петрова",
            email = "client-agent@example.com",
            gender = "female",
            birthDate = "1991-04-20",
            avgMonthlyIncome = 280000.0,
            hasPlan = false,
            maritalStatus = "married"
        )
        val status = OnboardingViewModel.buildClientKnowledgeStatus(
            profile = profile,
            draftClient = draft
        )

        assertTrue(status.hasName)
        assertTrue(status.hasContacts)
        assertTrue(status.hasGender)
        assertTrue(status.hasBirthDate)
        assertTrue(status.hasFamily)
        assertTrue(status.hasIncome)
        assertFalse(status.hasAnyPfp)
        assertEquals(
            listOf("ФИО", "Контакты", "Пол", "Возраст", "Семья", "Доход"),
            status.knownLabels
        )
        assertEquals(listOf("Цели и риск-профиль"), status.missingLabels)
    }

    @Test
    fun syncCreditsFromExpenses_autoAddsUpdatesAndRespectsDismissals() {
        var nextId = 10L
        val dismissed = mutableMapOf<String, Double>()

        // Initial sync from mortgage 100k + credits 30k
        val firstPass = OnboardingViewModel.syncCreditsFromExpenses(
            expenseMortgage = 100_000.0,
            expenseCredits = 30_000.0,
            existingCredits = emptyList(),
            dismissedExpenseAmounts = dismissed,
            allocateId = { nextId++ }
        )
        assertEquals(2, firstPass.size)
        val mortgage = firstPass.first { it.type == "MORTGAGE" }
        val consumer = firstPass.first { it.type == "CONSUMER_LOAN" }
        assertEquals("Ипотека", mortgage.name)
        assertEquals("100000", mortgage.monthlyPaymentText)
        assertEquals("Кредит", consumer.name)
        assertEquals("30000", consumer.monthlyPaymentText)

        // User deletes consumer credit -> dismiss recorded at 30k; mortgage changed to 120k
        dismissed[OnboardingViewModel.EXPENSE_SOURCE_CREDITS] = 30_000.0
        val secondPass = OnboardingViewModel.syncCreditsFromExpenses(
            expenseMortgage = 120_000.0,
            expenseCredits = 30_000.0,
            existingCredits = listOf(mortgage),
            dismissedExpenseAmounts = dismissed,
            allocateId = { nextId++ }
        )
        assertEquals(1, secondPass.size)
        assertEquals("120000", secondPass.first().monthlyPaymentText)

        // User clears mortgage to 0 while balance is empty -> untouched auto-draft is removed
        val thirdPass = OnboardingViewModel.syncCreditsFromExpenses(
            expenseMortgage = 0.0,
            expenseCredits = 45_000.0,
            existingCredits = secondPass,
            dismissedExpenseAmounts = dismissed,
            allocateId = { nextId++ }
        )
        assertEquals(1, thirdPass.size)
        assertEquals("CONSUMER_LOAN", thirdPass.first().type)
        assertEquals("45000", thirdPass.first().monthlyPaymentText)
    }

    @Test
    fun randomCalculationDuration_alwaysWithin4To6Seconds_andPhasesPersonalizeCopy() {
        val rng = kotlin.random.Random(42)
        repeat(50) {
            val ms = OnboardingViewModel.randomCalculationMinimumDurationMs(rng)
            assertTrue("Expected $ms in 4000..6000", ms in 4_000L..6_000L)
        }

        val phases = com.example.ui.onboarding.components.AthenaPlanCalculationPhases.buildPhases(
            firstName = "Алексей",
            goalsCount = 3,
            hasReserve = true,
            hasLifeProtection = true
        )
        assertEquals(4, phases.size)
        assertTrue(phases.first().narration.contains("Алексей"))
        assertTrue(phases.first().narration.contains("3"))
    }
}
