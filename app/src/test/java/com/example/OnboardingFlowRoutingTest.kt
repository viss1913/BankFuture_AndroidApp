package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AgentClientRow
import com.example.data.model.AuthMeResponse
import com.example.ui.onboarding.OnboardingViewModel
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.GoalFlowSubStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingFlowRoutingTest {

    private fun createPreviewViewModel(): OnboardingViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        return OnboardingViewModel(app).apply {
            onAuthenticated(
                profile = AuthMeResponse(id = 1, role = "client", firstName = "Тест"),
                isLocalPreview = true
            )
        }
    }

    private fun seedCompletedStep6(
        vm: OnboardingViewModel,
        gender: String,
        birthDateInput: String
    ) {
        vm.updateForm {
            it.copy(
                step = 6,
                firstName = "Мария",
                lastName = "Иванова",
                gender = gender,
                maritalStatus = "single",
                avgMonthlyIncomeText = "400000",
                expenseOtherText = "120000"
            )
        }
        vm.onBirthDateInputChanged(birthDateInput)
    }

    @Test
    fun nonElderly_savingPrimaryCatalogGoal_jumpsDirectlyToCapital_thenReserve() {
        val vm = createPreviewViewModel()
        seedCompletedStep6(vm, gender = "male", birthDateInput = "15.05.1990")

        // Step 6 -> Step 7 (AI suggestion: Passive Income for age ~36)
        vm.goToNextStep()
        assertEquals(7, vm.formState.value.step)
        assertEquals(GoalFlowSubStep.AI_SUGGESTIONS, vm.formState.value.goalFlowSubStep)
        assertEquals(
            GoalCategoryType.PASSIVE_INCOME,
            vm.formState.value.goalSuggestions.first().type
        )

        // Move past AI suggestion to Catalog
        vm.declineCurrentSuggestion()
        assertEquals(GoalFlowSubStep.CATALOG, vm.formState.value.goalFlowSubStep)

        // Pick a primary goal from catalog (Apartment) and save in editor -> jumps directly to Step 8 (Capital)
        vm.addGoalFromCatalog(GoalCategoryType.APARTMENT, openEditor = true)
        assertEquals(GoalFlowSubStep.EDIT_GOAL, vm.formState.value.goalFlowSubStep)
        val editingId = vm.formState.value.editingGoalId!!
        vm.updateGoal(editingId) {
            it.copy(targetAmountText = "12000000", termYearsText = "5")
        }
        vm.finishGoalEditor()

        assertEquals(8, vm.formState.value.step)

        // Enter capital on Step 8 and move next -> Step 9 (Financial Reserve)
        vm.updateForm { it.copy(capitalDepositsText = "4000000") }
        vm.goToNextStep()

        assertEquals(9, vm.formState.value.step)
        assertEquals("360000", vm.formState.value.reserveAmountText)
    }

    @Test
    fun elderlyFemale52_acceptingCapitalPreserve_dynamicallyOffersLegacy_andSkipsReserveAndLifeProtection() {
        val vm = createPreviewViewModel()
        // Age ~52 (elderly female > 50)
        seedCompletedStep6(vm, gender = "female", birthDateInput = "10.01.1974")

        vm.goToNextStep()
        assertEquals(7, vm.formState.value.step)
        assertEquals(GoalFlowSubStep.AI_SUGGESTIONS, vm.formState.value.goalFlowSubStep)
        assertEquals(1, vm.formState.value.goalSuggestions.size)
        assertEquals(
            GoalCategoryType.CAPITAL_PRESERVE,
            vm.formState.value.goalSuggestions.first().type
        )

        // Accept Capital Preserve -> opens editor since initialCapital is empty
        vm.acceptCurrentSuggestion()
        assertEquals(GoalFlowSubStep.EDIT_GOAL, vm.formState.value.goalFlowSubStep)
        val preserveId = vm.formState.value.editingGoalId!!
        vm.updateGoal(preserveId) {
            it.copy(initialCapitalText = "10000000", termYearsText = "10")
        }
        vm.finishGoalEditor()

        // Should dynamically insert & switch to Legacy suggestion
        assertEquals(GoalFlowSubStep.AI_SUGGESTIONS, vm.formState.value.goalFlowSubStep)
        val currentSuggestion = vm.formState.value.goalSuggestions[vm.formState.value.currentSuggestionIndex]
        assertEquals(GoalCategoryType.LEGACY, currentSuggestion.type)
        assertEquals("3000000", currentSuggestion.previewGoal.targetAmountText)

        // Accept Legacy -> moves to Catalog
        vm.acceptCurrentSuggestion()
        assertEquals(GoalFlowSubStep.CATALOG, vm.formState.value.goalFlowSubStep)

        // From Catalog press Далее -> skips Step 8 (hasCapitalPreserveGoal), Step 9 (Reserve), Step 10 (Life Protection) -> Step 11
        vm.goToNextStep()
        assertEquals(11, vm.formState.value.step)

        // Back from Step 11 returns to Step 7 (not Step 9 or 10)
        vm.goToPreviousStep()
        assertEquals(7, vm.formState.value.step)
    }

    @Test
    fun elderlyMale58_decliningCapitalPreserve_doesNotOfferLegacy_andSkipsReserveAndLifeProtection() {
        val vm = createPreviewViewModel()
        seedCompletedStep6(vm, gender = "male", birthDateInput = "10.01.1968")

        vm.goToNextStep()
        assertEquals(7, vm.formState.value.step)
        assertEquals(
            GoalCategoryType.CAPITAL_PRESERVE,
            vm.formState.value.goalSuggestions.first().type
        )

        // Decline Capital Preserve -> goes straight to Catalog without offering Legacy
        vm.declineCurrentSuggestion()
        assertEquals(GoalFlowSubStep.CATALOG, vm.formState.value.goalFlowSubStep)
        assertFalse(vm.formState.value.goalSuggestions.any { it.type == GoalCategoryType.LEGACY })

        // Pick another goal from Главные цели -> advances directly to Step 8 (no Capital Preserve)
        vm.addGoalFromCatalog(GoalCategoryType.TRAVEL, openEditor = true)
        val travelId = vm.formState.value.editingGoalId!!
        vm.updateGoal(travelId) { it.copy(targetAmountText = "600000", termYearsText = "2") }
        vm.finishGoalEditor()

        assertEquals(8, vm.formState.value.step)

        // From Step 8 -> skips Step 9 & 10 -> Step 11
        vm.goToNextStep()
        assertEquals(11, vm.formState.value.step)

        // Back from Step 11 -> Step 8 (skips 9 and 10)
        vm.goToPreviousStep()
        assertEquals(8, vm.formState.value.step)
        assertTrue(vm.formState.value.goals.none { it.goalCategory == GoalCategoryType.LEGACY })
    }

    @Test
    fun nonElderly_zeroAssets_picksMortgageDownPayment_advancesToNextStep_skipsReserveAndLifeProtection_andIncludesGoalInPlan() {
        val vm = createPreviewViewModel()
        seedCompletedStep6(vm, gender = "male", birthDateInput = "15.05.1990")

        // Step 6 -> Step 7 -> decline suggestion to reach Главные цели (CATALOG)
        vm.goToNextStep()
        vm.declineCurrentSuggestion()
        assertEquals(GoalFlowSubStep.CATALOG, vm.formState.value.goalFlowSubStep)

        // Select "Первый взнос на ипотеку", fill parameters, finish -> immediately advances to Step 8
        vm.addGoalFromCatalog(GoalCategoryType.MORTGAGE_DOWN_PAYMENT, openEditor = true)
        assertEquals(GoalFlowSubStep.EDIT_GOAL, vm.formState.value.goalFlowSubStep)
        val mortgageId = vm.formState.value.editingGoalId!!
        vm.updateGoal(mortgageId) {
            it.copy(targetAmountText = "3000000", termYearsText = "3")
        }
        vm.finishGoalEditor()
        assertEquals(8, vm.formState.value.step)

        // Capital = 0, total assets < 500,000 -> Step 8 Next skips BOTH Step 9 (Reserve) and Step 10 (Life Protection)
        vm.goToNextStep()
        assertEquals(11, vm.formState.value.step)

        // Back from Step 11 returns to Step 8 (never Step 9 or 10)
        vm.goToPreviousStep()
        assertEquals(8, vm.formState.value.step)
        vm.goToNextStep()
        assertEquals(11, vm.formState.value.step)

        // Answer risk profile questionnaire and calculate PFP
        val answers = com.example.ui.onboarding.risk.RiskProfileAdvisor
            .orderedQuestions(vm.formState.value.questionnaire)
            .associate { it.code to "a2" }
        answers.forEach { (code, ans) -> vm.selectQuestionnaireOption(code, ans) }
        vm.submitFirstRun()

        val calcGoals = vm.formState.value.firstRunResult?.calculation?.goals.orEmpty()
        assertEquals(1, calcGoals.size)
        assertEquals("Первый взнос на ипотеку", calcGoals.first().goalName)
        assertTrue(calcGoals.none { it.goalTypeId == 7 || it.goalTypeId == 5 })
    }

    @Test
    fun step4Expenses_autoCreatesPrefilledCreditsOnStep5_andRespectsEditsAndDeletion() {
        val vm = createPreviewViewModel()
        vm.updateForm {
            it.copy(
                step = 4,
                firstName = "Иван",
                lastName = "Петров",
                gender = "male",
                maritalStatus = "single",
                avgMonthlyIncomeText = "550000",
                expenseMortgageText = "100000",
                expenseCreditsText = "30000",
                expenseOtherText = "150000"
            )
        }

        // Step 4 -> Step 5 auto-creates both Mortgage and Credit with monthly payments prefilled
        vm.goToNextStep()
        assertEquals(5, vm.formState.value.step)
        assertEquals(2, vm.formState.value.credits.size)

        val mortgage = vm.formState.value.credits.first { it.type == "MORTGAGE" }
        val consumer = vm.formState.value.credits.first { it.type == "CONSUMER_LOAN" }
        assertEquals("Ипотека", mortgage.name)
        assertEquals("100000", mortgage.monthlyPaymentText)
        assertEquals("Кредит", consumer.name)
        assertEquals("30000", consumer.monthlyPaymentText)

        // Delete consumer credit, go back to Step 4, change mortgage to 120000, go next again
        vm.removeCredit(consumer.id)
        vm.goToPreviousStep()
        assertEquals(4, vm.formState.value.step)
        vm.updateForm { it.copy(expenseMortgageText = "120000") }
        vm.goToNextStep()

        assertEquals(5, vm.formState.value.step)
        assertEquals(1, vm.formState.value.credits.size)
        assertEquals("MORTGAGE", vm.formState.value.credits.first().type)
        assertEquals("120000", vm.formState.value.credits.first().monthlyPaymentText)

        // Go back to Step 4, clear both mortgage and credits -> jumps straight to Step 6 and clears stale credits
        vm.goToPreviousStep()
        assertEquals(4, vm.formState.value.step)
        vm.updateForm { it.copy(expenseMortgageText = "", expenseCreditsText = "") }
        vm.goToNextStep()
        assertEquals(6, vm.formState.value.step)
        assertTrue(vm.formState.value.credits.isEmpty())
    }

    @Test
    fun step4Expenses_withoutCreditOrMortgagePayments_skipsStep5DirectlyToRealEstate_andBackToExpenses() {
        val vm = createPreviewViewModel()
        vm.updateForm {
            it.copy(
                step = 4,
                firstName = "Ольга",
                lastName = "Смирнова",
                gender = "female",
                maritalStatus = "single",
                avgMonthlyIncomeText = "350000",
                expenseCreditsText = "",
                expenseMortgageText = "",
                expenseRentText = "75000",
                expenseOtherText = "100000"
            )
        }

        // No credit/mortgage payments -> Step 4 jumps directly to Step 6 (Real Estate)
        vm.goToNextStep()
        assertEquals(6, vm.formState.value.step)
        assertTrue(vm.formState.value.credits.isEmpty())

        // Back from Step 6 jumps directly back to Step 4 (Expenses)
        vm.goToPreviousStep()
        assertEquals(4, vm.formState.value.step)

        // Entering only consumer credit payment -> Step 4 routes to Step 5 (Credits)
        vm.updateForm { it.copy(expenseCreditsText = "25000") }
        vm.goToNextStep()
        assertEquals(5, vm.formState.value.step)
        assertEquals(1, vm.formState.value.credits.size)
        assertEquals("25000", vm.formState.value.credits.first().monthlyPaymentText)
    }

    @Test
    fun selectLatestPlanClient_picksMostRecentPlanAndIgnoresDraftsWithoutPfp() {
        val olderPlan = AgentClientRow(
            id = 10,
            firstName = "Иван",
            hasPlan = true,
            createdAt = "2026-11-10T09:00:00Z"
        )
        val updatedEarlierCreatedPlan = AgentClientRow(
            id = 11,
            firstName = "Анна",
            hasPlan = true,
            createdAt = "2026-11-05T09:00:00Z",
            updatedAt = "2026-11-28 18:30:00"
        )
        val rebalancedPlan = AgentClientRow(
            id = 12,
            firstName = "Сергей",
            hasPlan = true,
            createdAt = "2026-11-01T09:00:00Z",
            lastRebalanceAt = "2026-11-29T08:15:00Z"
        )
        val newerDraftWithoutPlan = AgentClientRow(
            id = 99,
            firstName = "Черновик",
            hasPlan = false,
            createdAt = "2026-11-30T23:59:59Z"
        )

        val picked = OnboardingViewModel.selectLatestPlanClient(
            listOf(olderPlan, updatedEarlierCreatedPlan, rebalancedPlan, newerDraftWithoutPlan)
        )
        assertEquals(12, picked?.id)

        // When timestamps are missing, highest id with an active PFP wins
        val noTimestampA = AgentClientRow(id = 1001, hasPlan = true)
        val noTimestampB = AgentClientRow(id = 1005, hasPlan = true)
        val noTimestampDraft = AgentClientRow(id = 1099, hasPlan = false)
        assertEquals(
            1005,
            OnboardingViewModel.selectLatestPlanClient(listOf(noTimestampA, noTimestampB, noTimestampDraft))?.id
        )

        // Returns null when no client has a PFP
        assertNull(OnboardingViewModel.selectLatestPlanClient(listOf(newerDraftWithoutPlan)))
    }

    @Test
    fun returningAccountWithExistingPlans_autoOpensDashboardWithLatestPlanDirectly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val agentProfile = AuthMeResponse(id = 42, agentId = 42, role = "agent", firstName = "Алексей")
        val vm = OnboardingViewModel(app).apply {
            onAuthenticated(profile = agentProfile, isLocalPreview = true)
        }

        // Create two financial plans sequentially in the same account
        fun completeQuickPlan(firstName: String, goalAmount: String): Int {
            vm.updateForm {
                it.copy(
                    step = 6,
                    firstName = firstName,
                    lastName = "Тестов",
                    gender = "male",
                    maritalStatus = "single",
                    avgMonthlyIncomeText = "400000",
                    expenseOtherText = "120000"
                )
            }
            vm.onBirthDateInputChanged("15.05.1990")
            vm.goToNextStep()
            vm.declineCurrentSuggestion()
            vm.addGoalFromCatalog(GoalCategoryType.APARTMENT, openEditor = true)
            val editingId = vm.formState.value.editingGoalId!!
            vm.updateGoal(editingId) { it.copy(targetAmountText = goalAmount, termYearsText = "5") }
            vm.finishGoalEditor()
            vm.goToNextStep()
            val answers = com.example.ui.onboarding.risk.RiskProfileAdvisor
                .orderedQuestions(vm.formState.value.questionnaire)
                .associate { it.code to "a2" }
            answers.forEach { (code, ans) -> vm.selectQuestionnaireOption(code, ans) }
            vm.submitFirstRun()
            return vm.dashboardState.value.clientId!!
        }

        val firstPlanId = completeQuickPlan(firstName = "Первый", goalAmount = "5000000")
        vm.startNewClientOnboarding(voluntary = true)
        val secondPlanId = completeQuickPlan(firstName = "Второй", goalAmount = "9000000")
        assertTrue(secondPlanId > firstPlanId)

        // Close dashboard -> explicit back leaves dashboard closed
        vm.closeDashboard()
        assertFalse(vm.dashboardState.value.isOpen)

        // Manual workspace refresh stays on workspace list without bouncing back
        vm.refreshWorkspace(autoOpenLatestPlan = false)
        assertFalse(vm.dashboardState.value.isOpen)

        // Re-entering account (refresh with autoOpenLatestPlan = true or cancelling voluntary onboarding)
        // opens Dashboard directly with the latest plan and without review wizard overlay
        vm.startNewClientOnboarding(voluntary = true)
        vm.cancelVoluntaryOnboarding()
        assertTrue(vm.dashboardState.value.isOpen)
        assertEquals(secondPlanId, vm.dashboardState.value.clientId)
        assertFalse(vm.dashboardState.value.reviewWizard.isActive)
    }

    @Test
    fun addingConfiguredCatalogGoal_jumpsImmediatelyToCapitalStep8() {
        val vm = createPreviewViewModel()
        seedCompletedStep6(vm, gender = "male", birthDateInput = "15.05.1992")

        // Step 6 -> Step 7 -> move past AI suggestions to Catalog
        vm.goToNextStep()
        assertEquals(7, vm.formState.value.step)
        vm.declineCurrentSuggestion()
        assertEquals(GoalFlowSubStep.CATALOG, vm.formState.value.goalFlowSubStep)

        // Adding a configured primary goal via bottom sheet must immediately transition to Step 8 (Capital)
        val draftHouse = com.example.ui.onboarding.DraftGoal(
            id = 505L,
            goalCategory = GoalCategoryType.COUNTRY_HOUSE,
            name = "Загородный дом",
            targetAmountText = "15000000",
            termYearsText = "7"
        )
        vm.addConfiguredGoal(draftHouse)

        assertEquals(8, vm.formState.value.step)
        assertTrue(vm.formState.value.goals.any { it.goalCategory == GoalCategoryType.COUNTRY_HOUSE })
    }

    @Test
    fun selectLatestPlanClient_respectsLocallyRecalculatedPlanAndNewerServerPlan() {
        val planA = AgentClientRow(
            id = 10,
            firstName = "Первый",
            hasPlan = true,
            createdAt = "2026-11-20T10:00:00Z",
            updatedAt = "2026-11-20T10:00:00Z"
        )
        val planB = AgentClientRow(
            id = 11,
            firstName = "Второй",
            hasPlan = true,
            createdAt = "2026-11-25T10:00:00Z",
            updatedAt = "2026-11-25T10:00:00Z"
        )

        // Without local recalc, newer planB wins
        assertEquals(11, OnboardingViewModel.selectLatestPlanClient(listOf(planA, planB))?.id)

        // After recalculating planA at a later timestamp, planA must win
        assertEquals(
            10,
            OnboardingViewModel.selectLatestPlanClient(
                clients = listOf(planA, planB),
                preferredLatestClientId = 10,
                preferredSavedAtIso = "2026-11-29T12:00:00.000Z"
            )?.id
        )

        // If a newer planC is created on server after the local recalc, planC wins
        val planC = AgentClientRow(
            id = 12,
            firstName = "Третий",
            hasPlan = true,
            createdAt = "2026-11-30T09:00:00Z",
            updatedAt = "2026-11-30T09:00:00Z"
        )
        assertEquals(
            12,
            OnboardingViewModel.selectLatestPlanClient(
                clients = listOf(planA, planB, planC),
                preferredLatestClientId = 10,
                preferredSavedAtIso = "2026-11-29T12:00:00.000Z"
            )?.id
        )

        // Timestamp comparison across formats
        assertTrue(OnboardingViewModel.isTimestampNewer("2026-11-29T12:00:00.000Z", "2026-11-29 11:59:59"))
        assertFalse(OnboardingViewModel.isTimestampNewer("2026-11-29T11:00:00.000Z", "2026-11-29T12:00:00Z"))
        assertTrue(OnboardingViewModel.isTimestampNewer("2026-11-29T12:00:00.000Z", null))
    }
}


