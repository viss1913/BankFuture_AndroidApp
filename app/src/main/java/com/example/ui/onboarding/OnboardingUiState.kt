package com.example.ui.onboarding

import com.example.data.model.AgentClientRow
import com.example.data.model.AuthMeResponse
import com.example.data.model.FirstRunResponse
import com.example.data.model.PortfolioClassDto
import com.example.data.model.RiskProfileExplanationDto
import com.example.data.model.RiskProfileResultDto
import com.example.data.model.RiskQuestionnaireV2
import com.example.data.repository.PfpRepository
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.GoalDetails
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.onboarding.goals.GoalPriority
import com.example.ui.onboarding.goals.GoalSuggestion
import com.example.util.BirthDateValidation
import com.example.util.ClientNameResolver
import com.example.util.OnboardingFormatters

sealed interface WorkspaceLoadState {
    data object Idle : WorkspaceLoadState
    data object Loading : WorkspaceLoadState
    data class Error(val message: String) : WorkspaceLoadState
    data object NeedsOnboarding : WorkspaceLoadState
    data class Ready(val clients: List<AgentClientRow>) : WorkspaceLoadState
}

data class ClientKnowledgeStatus(
    val hasName: Boolean,
    val hasContacts: Boolean,
    val hasGender: Boolean,
    val hasBirthDate: Boolean,
    val hasFamily: Boolean,
    val hasIncome: Boolean,
    val hasAnyPfp: Boolean,
    val knownLabels: List<String>,
    val missingLabels: List<String>
) {
    val knowsAnythingMeaningful: Boolean get() = knownLabels.isNotEmpty()
}

data class DraftChild(
    val id: Long,
    val name: String = "",
    val birthDateInput: String = "",
    val birthDateIso: String? = null,
    val age: Int? = null,
    val isFullTimeStudent: Boolean = false,
    val showBirthDateError: Boolean = false
)

data class DraftAsset(
    val id: Long,
    val type: String = "REAL_ESTATE",
    val name: String = "Квартира",
    val amountText: String = "",
    val yieldPercentText: String = "8",
    val ownershipType: String = "OWNED",
    val linkedCreditId: Long? = null
) {
    val amount: Double get() = amountText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val yieldPercent: Double? get() = yieldPercentText.replace(",", ".").toDoubleOrNull()
}

data class DraftCredit(
    val id: Long,
    val type: String = "MORTGAGE",
    val name: String = "Ипотека",
    val balanceText: String = "",
    val monthlyPaymentText: String = "",
    val rateText: String = "14",
    val sourceExpenseKey: String? = null
) {
    val balance: Double get() = balanceText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val monthlyPayment: Double get() = monthlyPaymentText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val rate: Double get() = rateText.replace(",", ".").toDoubleOrNull() ?: 0.0
}

data class DraftGoal(
    val id: Long,
    val goalCategory: GoalCategoryType = GoalCategoryType.CAPITAL,
    val goalTypeId: Int = 3,
    val name: String = "Крупный капитал",
    val targetAmountText: String = "1000000",
    val termYearsText: String = "3",
    val initialCapitalText: String = "0",
    val monthlyReplenishmentText: String = "",
    val priority: GoalPriority = GoalPriority.MEDIUM,
    val source: String = "catalog",
    val suggestionRule: String? = null,
    val comment: String = "",
    val details: GoalDetails = GoalDetails()
) {
    val targetAmount: Double get() = targetAmountText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val termMonths: Int get() = ((termYearsText.toIntOrNull() ?: 1).coerceIn(1, 60)) * 12
    val initialCapital: Double get() = initialCapitalText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val monthlyReplenishment: Double? get() = monthlyReplenishmentText.replace(" ", "").toDoubleOrNull()
}

data class OnboardingFormState(
    val step: Int = 1,
    val totalSteps: Int = 11,
    val isVoluntaryLaunch: Boolean = false,
    val knowledgeStatus: ClientKnowledgeStatus? = null,

    // Под-этап 1: Имя, пол, возраст и контакты
    val gender: String? = null,
    val age: Int? = null,
    val birthDateIso: String? = null,
    val birthDateInput: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val middleName: String = "",
    val phone: String = "",
    val email: String = "",

    // Под-этап 2: Семейное положение и дети
    val maritalStatus: String? = null,
    val spouseEmploymentStatus: String = "employed",
    val children: List<DraftChild> = emptyList(),
    val enableChildrenTaxDeduction: Boolean = true,

    // Под-этап 3-4: Доходы семьи и расходы семьи по категориям
    val employmentType: String? = null,
    val avgMonthlyIncomeText: String = "",
    val spouseIncomeText: String = "",
    val showStep3IncomeError: Boolean = false,
    val expenseCreditsText: String = "",
    val expenseMortgageText: String = "",
    val expenseRentText: String = "",
    val expenseAlimonyText: String = "",
    val expenseChildrenEducationText: String = "",
    val expenseParentsSupportText: String = "",
    val expenseOtherText: String = "",

    // Под-этап 4 (кредиты) и Под-этап 5 (недвижимость и активы)
    val credits: List<DraftCredit> = emptyList(),
    val assets: List<DraftAsset> = emptyList(),

    // Этап 7: Умный выбор целей
    val portfolioClasses: List<PortfolioClassDto> = PfpRepository.defaultPortfolioClasses(),
    val goals: List<DraftGoal> = emptyList(),
    val goalFlowSubStep: GoalFlowSubStep = GoalFlowSubStep.AI_SUGGESTIONS,
    val goalSuggestions: List<GoalSuggestion> = emptyList(),
    val currentSuggestionIndex: Int = 0,
    val declinedSuggestions: List<GoalSuggestion> = emptyList(),
    val isEditingSuggestionInline: Boolean = false,
    val editingSuggestionBackup: DraftGoal? = null,
    val editingSuggestionChildGoalsBackup: List<DraftGoal> = emptyList(),
    val editingGoalId: Long? = null,
    val previousGoalSubStep: GoalFlowSubStep = GoalFlowSubStep.SUMMARY,
    val freeTextGoalQuery: String = "",

    // Этап 8: Денежный капитал (3 корзины)
    val capitalCashText: String = "",
    val capitalDepositsText: String = "",
    val capitalInvestmentsText: String = "",

    // Этап 9: Ликвидный финансовый резерв
    val reserveAmountText: String = "",
    val reserveComment: String = "",
    val reserveDeclined: Boolean = false,
    val reserveManuallyEdited: Boolean = false,

    // Этап 10: Защита жизни и здоровья
    val lifeProtectionAmountText: String = "",
    val lifeProtectionTermYearsText: String = "15",
    val lifeProtectionDeclined: Boolean = false,
    val lifeProtectionManuallyEdited: Boolean = false,

    // Этап 11: Риск-профиль
    val questionnaire: RiskQuestionnaireV2? = null,
    val isLoadingQuestionnaire: Boolean = false,
    val questionnaireAnswers: Map<String, String> = emptyMap(),
    val currentRiskQuestionIndex: Int = 0,
    val showRiskQuestionReview: Boolean = true,
    val isEvaluatingRisk: Boolean = false,
    val evaluatedRiskResult: RiskProfileResultDto? = null,
    val evaluatedRiskExplanation: RiskProfileExplanationDto? = null,
    val riskEvaluationError: String? = null,
    val selectedRiskProfile: String = "BALANCED",
    val selectedRiskExtended: String = "BALANCED",

    // Submit & result
    val isSubmitting: Boolean = false,
    val submittingDurationMs: Long = 5000L,
    val errorMessage: String? = null,
    val firstRunResult: FirstRunResponse? = null,
    val currentAgentProfile: AuthMeResponse? = null
) {
    val greetingFirstName: String?
        get() = ClientNameResolver.extractFirstName(
            firstName = firstName,
            lastName = lastName,
            displayName = if (!isVoluntaryLaunch) currentAgentProfile?.displayName else null
        )

    val birthDateValidation: BirthDateValidation
        get() = OnboardingFormatters.validateClientBirthDate(
            birthDateInput.ifBlank { birthDateIso.orEmpty() }
        )

    val isStep1Ready: Boolean
        get() {
            val hasNames = firstName.isNotBlank() && lastName.isNotBlank()
            val hasGender = gender == "male" || gender == "female"
            val hasValidBirthDate = birthDateValidation is BirthDateValidation.Valid
            return hasNames && hasGender && hasValidBirthDate
        }

    val isStep2Ready: Boolean
        get() = !maritalStatus.isNullOrBlank()

    val isStep3Ready: Boolean
        get() = avgMonthlyIncome > 0.0

    val hasSpouse: Boolean get() = maritalStatus == "married" || maritalStatus == "civil_union"
    val avgMonthlyIncome: Double get() = avgMonthlyIncomeText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val spouseMonthlyIncome: Double get() = spouseIncomeText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val householdMonthlyIncome: Double
        get() = avgMonthlyIncome + if (hasSpouse) spouseMonthlyIncome else 0.0

    val expenseCredits: Double get() = expenseCreditsText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val expenseMortgage: Double get() = expenseMortgageText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val expenseRent: Double get() = expenseRentText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val expenseAlimony: Double get() = expenseAlimonyText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val expenseChildrenEducation: Double
        get() = expenseChildrenEducationText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val expenseParentsSupport: Double
        get() = expenseParentsSupportText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val expenseOther: Double get() = expenseOtherText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val creditMonthlyTotal: Double get() = credits.sumOf { it.monthlyPayment }

    val expenseCategoriesTotal: Double
        get() = expenseCredits + expenseMortgage + expenseRent + expenseAlimony +
            expenseChildrenEducation + expenseParentsSupport + expenseOther

    val totalMonthlyExpenses: Double
        get() = expenseCategoriesTotal + if (expenseCredits == 0.0 && expenseMortgage == 0.0) {
            creditMonthlyTotal
        } else {
            0.0
        }

    val freeMonthlyCashflow: Double get() = householdMonthlyIncome - totalMonthlyExpenses

    val savingsRatePercent: Double
        get() = if (householdMonthlyIncome > 0.0) {
            ((freeMonthlyCashflow / householdMonthlyIncome) * 100.0).coerceIn(-100.0, 100.0)
        } else {
            0.0
        }

    val recommendedReserve: Double
        get() = if (totalMonthlyExpenses > 0.0) totalMonthlyExpenses * 6.0 else 0.0

    val hasCapitalPreserveGoal: Boolean
        get() = goals.any { it.goalCategory == GoalCategoryType.CAPITAL_PRESERVE }
    val capitalPreserveInitialCapital: Double
        get() = goals.firstOrNull { it.goalCategory == GoalCategoryType.CAPITAL_PRESERVE }?.initialCapital ?: 0.0

    val capitalCash: Double get() = capitalCashText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val capitalDeposits: Double get() = capitalDepositsText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val capitalInvestments: Double get() = capitalInvestmentsText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val monetaryCapitalTotal: Double
        get() = if (hasCapitalPreserveGoal) {
            capitalPreserveInitialCapital
        } else {
            capitalCash + capitalDeposits + capitalInvestments
        }
    val liquidCapitalTotal: Double
        get() = if (hasCapitalPreserveGoal) {
            capitalPreserveInitialCapital
        } else {
            capitalCash + capitalDeposits
        }
    val reserveAmount: Double get() = reserveAmountText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val lifeProtectionAmount: Double
        get() = lifeProtectionAmountText.replace(" ", "").toDoubleOrNull() ?: 0.0
    val lifeProtectionTermYears: Int
        get() = (lifeProtectionTermYearsText.toIntOrNull() ?: 15).coerceIn(1, 50)

    val realEstateTotal: Double get() = assets.sumOf { it.amount }
    val assetsTotal: Double get() = realEstateTotal + monetaryCapitalTotal
    val creditsTotal: Double get() = credits.sumOf { it.balance }
    val netWorth: Double get() = assetsTotal - creditsTotal
}
