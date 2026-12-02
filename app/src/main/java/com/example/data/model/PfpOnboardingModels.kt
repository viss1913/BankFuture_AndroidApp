package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ==================== CLIENTS LIST & WORKSPACE ====================

@JsonClass(generateAdapter = true)
data class AgentClientsListResponse(
    val data: List<AgentClientRow> = emptyList(),
    val pagination: PaginationMeta? = null
)

@JsonClass(generateAdapter = true)
data class PaginationMeta(
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 50,
    val totalPages: Int = 0
)

@JsonClass(generateAdapter = true)
data class AgentClientRow(
    val id: Int,
    @Json(name = "project_id") val projectId: Int? = null,
    @Json(name = "agent_id") val agentId: Int? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "middle_name") val middleName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    @Json(name = "birth_date") val birthDate: String? = null,
    val gender: String? = null,
    @Json(name = "avg_monthly_income") val avgMonthlyIncome: Double? = null,
    @Json(name = "assets_total") val assetsTotal: Double? = null,
    @Json(name = "liabilities_total") val liabilitiesTotal: Double? = null,
    @Json(name = "net_worth") val netWorth: Double? = null,
    @Json(name = "has_plan") val hasPlan: Boolean? = null,
    @Json(name = "goals_summary") val goalsSummary: Any? = null,
    @Json(name = "last_rebalance_at") val lastRebalanceAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "owner_label") val ownerLabel: String? = null,
    @Json(name = "risk_profile_result") val riskProfileResult: RiskProfileResultDto? = null,
    @Transient val hasPlanSummary: Boolean = false,
    @Transient val hasGoals: Boolean = false,
    @Transient val maritalStatus: String? = null,
    @Transient val parsedSummaryGoalsCount: Int? = null,
    @Transient val parsedSummaryTotalCapital: Double? = null,
    @Transient val planGeneratedAt: String? = null
) {
    val displayName: String
        get() {
            val full = listOfNotNull(lastName, firstName, middleName)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            return full.ifBlank { email ?: "Клиент #$id" }
        }

    val hasAnyPfp: Boolean
        get() {
            val summaryNonEmpty = hasPlanSummary || when (goalsSummary) {
                is Map<*, *> -> goalsSummary.isNotEmpty()
                is Collection<*> -> goalsSummary.isNotEmpty()
                is String -> goalsSummary.isNotBlank() && goalsSummary != "{}" && goalsSummary != "[]"
                else -> goalsSummary != null
            }
            return hasPlan == true || summaryNonEmpty || hasGoals || !lastRebalanceAt.isNullOrBlank()
        }
}

@JsonClass(generateAdapter = true)
data class RiskProfileResultDto(
    @Json(name = "risk_profile") val riskProfile: String? = null,
    @Json(name = "risk_profile_extended") val riskProfileExtended: String? = null,
    @Json(name = "questionnaire_version_id") val questionnaireVersionId: Int? = null,
    @Json(name = "questionnaire_version_code") val questionnaireVersionCode: String? = null,
    @Json(name = "base_score") val baseScore: Double? = null,
    @Json(name = "behavior_score") val behaviorScore: Double? = null,
    @Json(name = "behavior_coefficient") val behaviorCoefficient: Double? = null,
    @Json(name = "final_score") val finalScore: Double? = null,
    @Json(name = "max_final_score_by_capacity") val maxFinalScoreByCapacity: Double? = null,
    val explanation: RiskProfileExplanationDto? = null
)

@JsonClass(generateAdapter = true)
data class RiskProfileExplanationDto(
    val version: String? = null,
    val title: String? = null,
    val summary: String? = null,
    @Json(name = "key_factors") val keyFactors: List<String> = emptyList(),
    val recommendations: List<String> = emptyList(),
    val caution: String? = null,
    @Json(name = "agent_note") val agentNote: String? = null
)

// ==================== PORTFOLIO CLASSES ====================

@JsonClass(generateAdapter = true)
data class PortfolioClassDto(
    val id: Int,
    val code: String? = null,
    val name: String
)

// ==================== RISK PROFILE QUESTIONNAIRE V2 & EVALUATION ====================

@JsonClass(generateAdapter = true)
data class RiskQuestionnaireV2Envelope(
    val questionnaire: RiskQuestionnaireV2? = null
)

@JsonClass(generateAdapter = true)
data class RiskQuestionnaireV2(
    val id: Int? = null,
    val code: String? = null,
    val name: String? = null,
    val description: String? = null,
    val questions: List<RiskQuestionV2> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RiskQuestionV2(
    val code: String,
    val title: String,
    val description: String? = null,
    @Json(name = "help_text") val helpText: String? = null,
    @Json(name = "sort_order") val sortOrder: Int? = null,
    val options: List<RiskOptionV2> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RiskOptionV2(
    val code: String,
    val label: String,
    @Json(name = "sort_order") val sortOrder: Int? = null
)

@JsonClass(generateAdapter = true)
data class EvaluateRiskGoalRef(
    @Json(name = "goal_type_id") val goalTypeId: Int,
    @Json(name = "term_months") val termMonths: Int
)

@JsonClass(generateAdapter = true)
data class EvaluateRiskClientRef(
    @Json(name = "birth_date") val birthDate: String? = null,
    val gender: String? = null
)

@JsonClass(generateAdapter = true)
data class EvaluateRiskProfileRequest(
    @Json(name = "risk_profile_answers") val riskProfileAnswers: Map<String, String>,
    val goal: EvaluateRiskGoalRef? = null,
    val client: EvaluateRiskClientRef? = null
)

@JsonClass(generateAdapter = true)
data class EvaluateRiskProfileResponse(
    @Json(name = "risk_profile_result") val riskProfileResult: RiskProfileResultDto? = null,
    @Json(name = "risk_profile_explanation") val riskProfileExplanation: RiskProfileExplanationDto? = null
)

@JsonClass(generateAdapter = true)
data class SaveRiskProfileAnswersRequest(
    @Json(name = "risk_profile_answers") val riskProfileAnswers: Map<String, String>,
    @Json(name = "risk_questionnaire_version_id") val riskQuestionnaireVersionId: Int = 1
)

@JsonClass(generateAdapter = true)
data class SaveRiskProfileAnswersResponse(
    @Json(name = "risk_profile_answers") val riskProfileAnswers: Map<String, String>? = null,
    @Json(name = "risk_questionnaire_version_id") val riskQuestionnaireVersionId: Int? = null,
    @Json(name = "risk_profile_result") val riskProfileResult: RiskProfileResultDto? = null,
    @Json(name = "risk_profile_explanation") val riskProfileExplanation: RiskProfileExplanationDto? = null
)

// ==================== FIRST RUN REQUEST (/client/first-run) ====================

@JsonClass(generateAdapter = true)
data class FullClientRequest(
    val client: OnboardingClientPayload,
    val assets: List<ClientAssetPayload>? = null,
    val credits: List<ClientCreditPayload>? = null,
    val expenses: List<ClientExpensePayload>? = null,
    val goals: List<ClientGoalPayload>? = null
)

@JsonClass(generateAdapter = true)
data class OnboardingClientPayload(
    @Json(name = "first_name") val firstName: String,
    @Json(name = "last_name") val lastName: String,
    @Json(name = "middle_name") val middleName: String? = null,
    @Json(name = "birth_date") val birthDate: String? = null,
    val gender: String? = null,
    val sex: String? = null,
    val phone: String? = null,
    val email: String? = null,
    @Json(name = "avg_monthly_income") val avgMonthlyIncome: Double? = null,
    @Json(name = "spouse_avg_monthly_income") val spouseAvgMonthlyIncome: Double? = null,
    @Json(name = "total_liquid_capital") val totalLiquidCapital: Double? = null,
    @Json(name = "employment_type") val employmentType: String? = null,
    @Json(name = "tax_mode") val taxMode: String? = null,
    @Json(name = "family_profile") val familyProfile: FamilyProfilePayload? = null,
    @Json(name = "enable_children_tax_deduction") val enableChildrenTaxDeduction: Boolean? = null,
    @Json(name = "tax_children") val taxChildren: List<TaxChildPayload>? = null,
    @Json(name = "risk_profile_answers") val riskProfileAnswers: Map<String, String>? = null,
    @Json(name = "risk_questionnaire_version_id") val riskQuestionnaireVersionId: Int? = null
)

@JsonClass(generateAdapter = true)
data class FamilyProfilePayload(
    @Json(name = "marital_status") val maritalStatus: String? = null,
    val children: List<FamilyChildPayload>? = null,
    val spouse: FamilySpousePayload? = null,
    @Json(name = "family_obligations") val familyObligations: List<FamilyObligationPayload>? = null
)

@JsonClass(generateAdapter = true)
data class FamilyObligationPayload(
    val type: String,
    @Json(name = "amount_monthly") val amountMonthly: Double
)

@JsonClass(generateAdapter = true)
data class FamilyChildPayload(
    @Json(name = "first_name") val firstName: String,
    @Json(name = "birth_date") val birthDate: String
)

@JsonClass(generateAdapter = true)
data class TaxChildPayload(
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "birth_date") val birthDate: String,
    @Json(name = "is_full_time_student") val isFullTimeStudent: Boolean = false,
    @Json(name = "is_disabled") val isDisabled: Boolean = false
)

@JsonClass(generateAdapter = true)
data class FamilySpousePayload(
    @Json(name = "employment_status") val employmentStatus: String? = null,
    @Json(name = "monthly_income") val monthlyIncome: Double? = null
)

@JsonClass(generateAdapter = true)
data class ClientAssetPayload(
    val type: String,
    val name: String,
    @Json(name = "current_value") val currentValue: Double,
    val currency: String = "RUB",
    @Json(name = "yield_percent") val yieldPercent: Double? = null
)

@JsonClass(generateAdapter = true)
data class ClientCreditPayload(
    val type: String,
    val name: String? = null,
    val balance: Double,
    val monthlyPayment: Double,
    val rate: Double
)

@JsonClass(generateAdapter = true)
data class ClientExpensePayload(
    val category: String,
    val name: String? = null,
    val amount: Double,
    val currency: String = "RUB"
)

@JsonClass(generateAdapter = true)
data class ClientGoalPayload(
    @Json(name = "goal_type_id") val goalTypeId: Int,
    val name: String,
    @Json(name = "target_amount") val targetAmount: Double? = null,
    @Json(name = "desired_monthly_income") val desiredMonthlyIncome: Double? = null,
    @Json(name = "term_months") val termMonths: Int,
    @Json(name = "risk_profile") val riskProfile: String,
    @Json(name = "risk_profile_extended") val riskProfileExtended: String? = null,
    @Json(name = "initial_capital") val initialCapital: Double = 0.0,
    @Json(name = "inflation_rate") val inflationRate: Double? = null,
    @Json(name = "avg_monthly_income") val avgMonthlyIncome: Double? = null,
    @Json(name = "monthly_replenishment") val monthlyReplenishment: Double? = null
)

// ==================== CALCULATION REQUEST (/client/calculate, /my/plan/*) ====================

@JsonClass(generateAdapter = true)
data class CalculationGoalPayload(
    @Json(name = "goal_type_id") val goalTypeId: Int,
    val name: String,
    @Json(name = "target_amount") val targetAmount: Double? = null,
    @Json(name = "desired_monthly_income") val desiredMonthlyIncome: Double? = null,
    @Json(name = "term_months") val termMonths: Int,
    @Json(name = "risk_profile") val riskProfile: String,
    @Json(name = "risk_profile_extended") val riskProfileExtended: String? = null,
    @Json(name = "initial_capital") val initialCapital: Double = 0.0,
    @Json(name = "inflation_rate") val inflationRate: Double? = null,
    @Json(name = "avg_monthly_income") val avgMonthlyIncome: Double? = null,
    @Json(name = "start_date") val startDate: String? = null,
    @Json(name = "monthly_replenishment") val monthlyReplenishment: Double? = null,
    @Json(name = "payment_variant") val paymentVariant: Int? = null,
    val program: String? = null
)

@JsonClass(generateAdapter = true)
data class CalculationRequest(
    val goals: List<CalculationGoalPayload>,
    val client: MyPlanClientData? = null
)

@JsonClass(generateAdapter = true)
data class MyPlanClientData(
    @Json(name = "birth_date") val birthDate: String? = null,
    val sex: String? = null,
    val fio: String? = null,
    val phone: String? = null,
    val email: String? = null,
    @Json(name = "avg_monthly_income") val avgMonthlyIncome: Double? = null,
    @Json(name = "total_liquid_capital") val totalLiquidCapital: Double? = null,
    @Json(name = "risk_profile_answers") val riskProfileAnswers: Map<String, String>? = null,
    @Json(name = "risk_questionnaire_version_id") val riskQuestionnaireVersionId: Int? = null,
    @Json(name = "family_profile") val familyProfile: FamilyProfilePayload? = null,
    @Json(name = "enable_children_tax_deduction") val enableChildrenTaxDeduction: Boolean? = null,
    @Json(name = "tax_children") val taxChildren: List<TaxChildPayload>? = null
)

// ==================== FIRST RUN & CALCULATION RESPONSE ====================

@JsonClass(generateAdapter = true)
data class FirstRunResponse(
    @Json(name = "client_id") val clientId: Int? = null,
    val calculation: CalculationResponse? = null,
    @Json(name = "risk_profile_result") val riskProfileResult: RiskProfileResultDto? = null,
    @Json(name = "risk_profile_explanation") val riskProfileExplanation: RiskProfileExplanationDto? = null,
    @Transient val rawDebugExchange: String? = null
)

@JsonClass(generateAdapter = true)
data class CalculationResponse(
    val summary: CalculationSummary? = null,
    val goals: List<CalculatedGoalResultDto> = emptyList(),
    @Json(name = "generated_at") val generatedAt: String? = null,
    @Transient val rawDebugExchange: String? = null
)

@JsonClass(generateAdapter = true)
data class CalculationSummary(
    @Json(name = "goals_count") val goalsCount: Int? = null,
    @Json(name = "total_capital") val totalCapital: Double? = null,
    @Json(name = "total_state_benefit") val totalStateBenefit: Double? = null,
    @Json(name = "total_target_amount_initial") val totalTargetAmountInitial: Double? = null,
    @Json(name = "total_target_amount_future") val totalTargetAmountFuture: Double? = null,
    @Json(name = "investment_expense_growth_annual_percent") val investmentExpenseGrowthAnnualPercent: Double? = null,
    @Json(name = "consolidated_portfolio") val consolidatedPortfolio: ConsolidatedPortfolioDto? = null,
    @Json(name = "tax_benefits_summary") val taxBenefitsSummary: TaxBenefitsSummary? = null
)

@JsonClass(generateAdapter = true)
data class ConsolidatedPortfolioDto(
    @Json(name = "total_initial_capital") val totalInitialCapital: Double? = null,
    @Json(name = "total_monthly_replenishment") val totalMonthlyReplenishment: Double? = null,
    @Json(name = "assets_allocation") val assetsAllocation: List<PortfolioInstrumentLine> = emptyList(),
    @Json(name = "cash_flow_allocation") val cashFlowAllocation: List<PortfolioInstrumentLine> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TaxBenefitsSummary(
    @Json(name = "pds_benefits") val pdsBenefits: PdsBenefitDto? = null,
    @Json(name = "iis_benefits") val iisBenefits: SimpleTaxBenefitDto? = null,
    @Json(name = "children_benefits") val childrenBenefits: SimpleTaxBenefitDto? = null,
    @Json(name = "nsj_benefits") val nsjBenefits: NsjTaxBenefitDto? = null,
    val totals: TaxBenefitTotals? = null
)

@JsonClass(generateAdapter = true)
data class PdsBenefitDto(
    @Json(name = "deduction_2026") val deduction2026: Double? = null,
    @Json(name = "cofinancing_2026") val cofinancing2026: Double? = null,
    @Json(name = "total_deductions") val totalDeductions: Double? = null,
    @Json(name = "total_cofinancing") val totalCofinancing: Double? = null
)

@JsonClass(generateAdapter = true)
data class SimpleTaxBenefitDto(
    @Json(name = "deduction_2026") val deduction2026: Double? = null,
    @Json(name = "total_deductions") val totalDeductions: Double? = null
)

@JsonClass(generateAdapter = true)
data class NsjTaxBenefitDto(
    @Json(name = "annual_premium") val annualPremium: Double? = null,
    @Json(name = "deduction_2026") val deduction2026: Double? = null,
    @Json(name = "total_deductions") val totalDeductions: Double? = null
)

@JsonClass(generateAdapter = true)
data class TaxBenefitTotals(
    @Json(name = "deduction_2026") val deduction2026: Double? = null,
    @Json(name = "cofinancing_2026") val cofinancing2026: Double? = null,
    @Json(name = "total_deductions") val totalDeductions: Double? = null,
    @Json(name = "total_cofinancing") val totalCofinancing: Double? = null,
    @Json(name = "total_state_benefits") val totalStateBenefits: Double? = null
)

@JsonClass(generateAdapter = true)
data class CalculatedGoalResultDto(
    @Json(name = "goal_id") val goalId: Int? = null,
    @Json(name = "goal_name") val goalName: String? = null,
    @Json(name = "goal_type") val goalType: String? = null,
    @Json(name = "goal_type_id") val goalTypeId: Int? = null,
    @Json(name = "term_months") val termMonths: Int? = null,
    @Json(name = "risk_profile") val riskProfile: String? = null,
    @Json(name = "risk_profile_extended") val riskProfileExtended: String? = null,
    val summary: GoalCalculationSummary? = null,
    val details: GoalCalculationDetails? = null,
    val financials: GoalFinancialsDto? = null,
    @Json(name = "pds_cofinancing") val pdsCofinancing: PdsCofinancingDto? = null,
    @Json(name = "passive_income_calculation") val passiveIncomeCalculation: PassiveIncomeDetails? = null,
    @Json(name = "nsj_calculation") val nsjCalculation: NsjCalculationDetails? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class GoalCalculationSummary(
    val status: String? = null,
    @Json(name = "initial_capital") val initialCapital: Double? = null,
    @Json(name = "monthly_replenishment") val monthlyReplenishment: Double? = null,
    @Json(name = "target_months") val targetMonths: Int? = null,
    @Json(name = "target_amount_initial") val targetAmountInitial: Double? = null,
    @Json(name = "target_amount_future") val targetAmountFuture: Double? = null,
    @Json(name = "projected_capital_at_end") val projectedCapitalAtEnd: Double? = null,
    @Json(name = "required_capital_at_end") val requiredCapitalAtEnd: Double? = null,
    @Json(name = "total_capital_at_end") val totalCapitalAtEnd: Double? = null,
    @Json(name = "desired_monthly_income") val desiredMonthlyIncome: Double? = null,
    @Json(name = "projected_monthly_income") val projectedMonthlyIncome: Double? = null,
    @Json(name = "inflation_rate") val inflationRate: Double? = null,
    @Json(name = "total_tax_benefit") val totalTaxBenefit: Double? = null,
    @Json(name = "total_cofinancing") val totalCofinancing: Double? = null,
    @Json(name = "state_benefit") val stateBenefit: Double? = null,
    @Json(name = "accumulation_yield_percent") val accumulationYieldPercent: Double? = null,
    @Json(name = "payout_yield_percent") val payoutYieldPercent: Double? = null,
    @Json(name = "payout_age_at_goal") val payoutAgeAtGoal: Int? = null,
    @Json(name = "portfolio_yield_annual") val portfolioYieldAnnual: Double? = null,
    @Json(name = "annual_premium") val annualPremium: Double? = null,
    @Json(name = "premium_frequency") val premiumFrequency: String? = null,
    @Json(name = "target_coverage") val targetCoverage: Double? = null,
    @Json(name = "expected_cash_value") val expectedCashValue: Double? = null,
    @Json(name = "investment_yield_percent") val investmentYieldPercent: Double? = null,
    @Json(name = "state_pension_monthly_today") val statePensionMonthlyToday: Double? = null,
    @Json(name = "state_pension_monthly_future") val statePensionMonthlyFuture: Double? = null,
    @Json(name = "pension_gap_today") val pensionGapToday: Double? = null,
    @Json(name = "pension_gap_future") val pensionGapFuture: Double? = null
)

@JsonClass(generateAdapter = true)
data class NestedPortfolioDto(
    val id: Int? = null,
    val name: String? = null,
    val instruments: List<PortfolioInstrumentLine> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GoalCalculationDetails(
    @Json(name = "portfolio_id") val portfolioId: Int? = null,
    @Json(name = "portfolio_name") val portfolioName: String? = null,
    val portfolio: NestedPortfolioDto? = null,
    @Json(name = "program_name") val programName: String? = null,
    @Json(name = "company_name") val companyName: String? = null,
    @Json(name = "insurer_name") val insurerName: String? = null,
    @Json(name = "target_amount_initial") val targetAmountInitial: Double? = null,
    @Json(name = "target_capital_required") val targetCapitalRequired: Double? = null,
    @Json(name = "tax_deduction_2026") val taxDeduction2026: Double? = null,
    @Json(name = "total_tax_deductions") val totalTaxDeductions: Double? = null,
    @Json(name = "initial_instruments") val initialInstruments: List<PortfolioInstrumentLine> = emptyList(),
    @Json(name = "monthly_instruments") val monthlyInstruments: List<PortfolioInstrumentLine> = emptyList(),
    val instruments: List<PortfolioInstrumentLine> = emptyList(),
    val risks: List<InsuranceRiskLine> = emptyList(),
    @Json(name = "insurance_risks") val insuranceRisks: List<InsuranceMatrixRiskLine> = emptyList(),
    @Json(name = "yearly_breakdown") val yearlyBreakdown: List<YearlyBreakdownLine> = emptyList(),
    @Json(name = "monthly_schedule") val monthlySchedule: List<MonthlySchedulePoint> = emptyList(),
    @Json(name = "annual_premium") val annualPremium: Double? = null
)

@JsonClass(generateAdapter = true)
data class PortfolioInstrumentLine(
    val name: String? = null,
    val share: Double? = null,
    val yield: Double? = null,
    @Json(name = "short_term_yield") val shortTermYield: Double? = null,
    val amount: Double? = null,
    @Json(name = "product_type") val productType: String? = null,
    @Json(name = "product_id") val productId: Int? = null,
    @Json(name = "resolut_pfp_code") val resolutPfpCode: String? = null,
    @Json(name = "payment_frequency") val paymentFrequency: String? = null
)

@JsonClass(generateAdapter = true)
data class InsuranceRiskLine(
    @Json(name = "risk_name") val riskName: String? = null,
    @Json(name = "limit_amount") val limitAmount: Double? = null
)

@JsonClass(generateAdapter = true)
data class InsuranceMatrixRiskLine(
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "risk_name") val riskName: String? = null,
    @Json(name = "age_from") val ageFrom: Int? = null,
    @Json(name = "age_to") val ageTo: Int? = null,
    @Json(name = "payment_ratio") val paymentRatio: Double? = null,
    @Json(name = "yield_percent") val yieldPercent: Double? = null
)

@JsonClass(generateAdapter = true)
data class YearlyBreakdownLine(
    val year: Int? = null,
    val month: Int? = null,
    @Json(name = "tax_refund_projected") val taxRefundProjected: Double? = null,
    @Json(name = "cofinancing_for_year") val cofinancingForYear: Double? = null,
    val pdsRefund: Double? = null,
    val iisRefund: Double? = null,
    val childrenRefund: Double? = null
)

@JsonClass(generateAdapter = true)
data class MonthlySchedulePoint(
    val date: String? = null,
    val replenishment: Double? = null,
    @Json(name = "total_capital") val totalCapital: Double? = null,
    @Json(name = "tax_deduction") val taxDeduction: Double? = null,
    val cofinancing: Double? = null,
    @Json(name = "schedule_row_kind") val scheduleRowKind: String? = null
)

@JsonClass(generateAdapter = true)
data class PassiveIncomeDetails(
    @Json(name = "desired_monthly_income_initial") val desiredMonthlyIncomeInitial: Double? = null,
    @Json(name = "desired_monthly_income_with_inflation") val desiredMonthlyIncomeWithInflation: Double? = null,
    @Json(name = "required_capital") val requiredCapital: Double? = null,
    @Json(name = "yield_percent") val yieldPercent: Double? = null
)

@JsonClass(generateAdapter = true)
data class GoalFinancialsDto(
    @Json(name = "cost_initial") val costInitial: Double? = null,
    @Json(name = "cost_with_inflation") val costWithInflation: Double? = null,
    @Json(name = "inflation_annual_percent") val inflationAnnualPercent: Double? = null,
    @Json(name = "initial_capital") val initialCapital: Double? = null,
    @Json(name = "capital_gap") val capitalGap: Double? = null,
    @Json(name = "recommended_replenishment") val recommendedReplenishment: Double? = null,
    @Json(name = "monthly_replenishment_without_pds") val monthlyReplenishmentWithoutPds: Double? = null,
    @Json(name = "portfolio_yield_annual_percent") val portfolioYieldAnnualPercent: Double? = null
)

@JsonClass(generateAdapter = true)
data class PdsCofinancingDto(
    @Json(name = "cofinancing_next_year") val cofinancingNextYear: Double? = null,
    @Json(name = "total_cofinancing_nominal") val totalCofinancingNominal: Double? = null,
    @Json(name = "total_cofinancing_with_investment") val totalCofinancingWithInvestment: Double? = null,
    @Json(name = "pds_yield_annual_percent") val pdsYieldAnnualPercent: Double? = null,
    @Json(name = "new_capital_gap") val newCapitalGap: Double? = null
)

@JsonClass(generateAdapter = true)
data class NsjCalculationDetails(
    val success: Boolean? = null,
    @Json(name = "total_premium") val totalPremium: Double? = null,
    @Json(name = "total_limit") val totalLimit: Double? = null,
    @Json(name = "term_years") val termYears: Int? = null
)

// ==================== CLIENT DASHBOARD & REPORTS ====================

data class ClientBalanceItemDto(
    val name: String,
    val type: String,
    val currentValue: Double,
    val yieldPercent: Double? = null
)

data class ClientCreditItemDto(
    val name: String,
    val type: String,
    val balance: Double,
    val monthlyPayment: Double,
    val rate: Double
)

data class ClientExpenseItemDto(
    val name: String,
    val category: String,
    val amount: Double
)

data class ClientRawGoalDto(
    val id: Int?,
    val goalTypeId: Int?,
    val name: String,
    val targetAmount: Double,
    val initialCapital: Double,
    val monthlyReplenishment: Double?,
    val termMonths: Int?,
    val riskProfile: String?
)

data class ClientDashboardData(
    val clientId: Int,
    val displayName: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val middleName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val birthDate: String? = null,
    val gender: String? = null,
    val maritalStatus: String? = null,
    val avgMonthlyIncome: Double? = null,
    val spouseAvgMonthlyIncome: Double? = null,
    val assetsTotal: Double? = null,
    val liabilitiesTotal: Double? = null,
    val netWorth: Double? = null,
    val lastRebalanceAt: String? = null,
    val hasPlan: Boolean = false,
    val riskProfileResult: RiskProfileResultDto? = null,
    val calculation: CalculationResponse? = null,
    val assets: List<ClientBalanceItemDto> = emptyList(),
    val liabilities: List<ClientCreditItemDto> = emptyList(),
    val expenses: List<ClientExpenseItemDto> = emptyList(),
    val rawGoals: List<ClientRawGoalDto> = emptyList(),
    val rawDebugExchange: String? = null
) {
    val greetingFirstName: String?
        get() = com.example.util.ClientNameResolver.extractFirstName(
            firstName = firstName,
            lastName = lastName,
            displayName = displayName
        )
}

@JsonClass(generateAdapter = true)
data class SendReportEmailRequest(
    val includeCover: Boolean = true,
    val includeSummary: Boolean = true,
    val goalTypes: String? = null
)

@JsonClass(generateAdapter = true)
data class SendReportEmailResponse(
    val ok: Boolean = false,
    @Json(name = "message_id") val messageId: String? = null,
    @Json(name = "client_email") val clientEmail: String? = null,
    val filename: String? = null
)

@JsonClass(generateAdapter = true)
data class SendBrokerAccountEmailRequest(
    @Json(name = "open_url") val openUrl: String? = null,
    @Json(name = "short_description") val shortDescription: String? = null
)

@JsonClass(generateAdapter = true)
data class BrokerPromoUrls(
    val bonus: String? = null,
    val transfer: String? = null
)

@JsonClass(generateAdapter = true)
data class SendBrokerAccountEmailResponse(
    val ok: Boolean = false,
    @Json(name = "message_id") val messageId: String? = null,
    @Json(name = "client_email") val clientEmail: String? = null,
    @Json(name = "open_url") val openUrl: String? = null,
    @Json(name = "promo_urls") val promoUrls: BrokerPromoUrls? = null
)

@JsonClass(generateAdapter = true)
data class SendLifeInsuranceEmailRequest(
    @Json(name = "offer_url") val offerUrl: String? = null,
    @Json(name = "short_description") val shortDescription: String? = null
)

@JsonClass(generateAdapter = true)
data class SendLifeInsuranceEmailResponse(
    val ok: Boolean = false,
    @Json(name = "message_id") val messageId: String? = null,
    @Json(name = "client_email") val clientEmail: String? = null,
    @Json(name = "offer_url") val offerUrl: String? = null
)
