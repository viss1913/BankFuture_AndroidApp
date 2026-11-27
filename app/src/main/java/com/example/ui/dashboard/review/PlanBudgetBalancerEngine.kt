package com.example.ui.dashboard.review

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationGoalPayload
import com.example.data.model.CalculationRequest
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientRawGoalDto
import com.example.data.model.MyPlanClientData
import com.example.ui.dashboard.GoalEditHelper
import com.example.ui.dashboard.PortfolioAnalytics
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class BudgetBalanceMode {
    DEFICIT,
    OPTIMAL,
    SURPLUS,
    NO_FREE_CASHFLOW,
    UNAVAILABLE
}

enum class BudgetBalancerScenarioKind {
    EXTEND_TERM,
    REDUCE_COST,
    BALANCED,
    BOOST_RESERVE,
    SHORTEN_TERM,
    INCREASE_GOALS
}

data class BudgetBalanceAssessment(
    val mode: BudgetBalanceMode,
    val householdIncome: Double,
    val fixedExpensesAndCredits: Double,
    val freeBeforePlan: Double,
    val currentTotalMonthly: Double,
    val targetTotalMonthly: Double,
    val currentBalanceAfterPlan: Double,
    val loadOfFreeCashflowPct: Int,
    val hasLifeGoalsExcluded: Boolean,
    val excludedLifeMonthly: Double,
    val hasReserveGoal: Boolean,
    val reserveCoverageMonths: Double?
) {
    val canOfferBalancer: Boolean
        get() = mode == BudgetBalanceMode.DEFICIT || mode == BudgetBalanceMode.SURPLUS

    val surplusToTarget: Double
        get() = (targetTotalMonthly - currentTotalMonthly).coerceAtLeast(0.0)

    val deficitAmount: Double
        get() = (currentTotalMonthly - freeBeforePlan).coerceAtLeast(0.0)
}

data class GoalAdjustmentDiff(
    val goalIndex: Int?,
    val goalId: Int?,
    val goalTypeId: Int,
    val goalName: String,
    val isNewGoal: Boolean,
    val isIncomeGoal: Boolean,
    val isReserveGoal: Boolean,
    val isInvestmentGrowthGoal: Boolean,
    val beforeTermMonths: Int,
    val afterTermMonths: Int,
    val beforeTargetAmount: Double?,
    val afterTargetAmount: Double?,
    val beforeMonthly: Double,
    val afterMonthly: Double,
    val beforeProjectedCapital: Double,
    val afterProjectedCapital: Double,
    val updatedPayload: CalculationGoalPayload
) {
    val termChanged: Boolean
        get() = !isNewGoal && beforeTermMonths != afterTermMonths

    val targetChanged: Boolean
        get() = !isNewGoal && beforeTargetAmount != null && afterTargetAmount != null &&
            abs(beforeTargetAmount - afterTargetAmount) >= 500.0

    val monthlyDelta: Double
        get() = afterMonthly - beforeMonthly
}

data class BudgetBalancerScenario(
    val id: String,
    val kind: BudgetBalancerScenarioKind,
    val title: String,
    val subtitle: String,
    val recommended: Boolean,
    val beforeTotalMonthly: Double,
    val afterTotalMonthly: Double,
    val beforeBalance: Double,
    val afterBalance: Double,
    val afterLoadPct: Int,
    val diffs: List<GoalAdjustmentDiff>,
    val excludedLifeMonthly: Double,
    val fullRequestWithLife: CalculationRequest
) {
    val monthlyDelta: Double
        get() = afterTotalMonthly - beforeTotalMonthly

    val closesDeficit: Boolean
        get() = afterBalance >= -500.0
}

data class BudgetBalancerUiState(
    val isOpen: Boolean = false,
    val assessment: BudgetBalanceAssessment? = null,
    val isLoading: Boolean = false,
    val isApplying: Boolean = false,
    val applyingScenarioId: String? = null,
    val errorMessage: String? = null,
    val scenarios: List<BudgetBalancerScenario> = emptyList()
)

internal data class GoalBalanceMeta(
    val goalIndex: Int,
    val goalId: Int?,
    val goalTypeId: Int,
    val goalName: String,
    val goal: CalculatedGoalResultDto,
    val rawGoal: ClientRawGoalDto?,
    val basePayload: CalculationGoalPayload,
    val currentMonthly: Double,
    val currentInitial: Double,
    val currentProjectedCapital: Double,
    val currentTermMonths: Int,
    val currentTargetOrIncome: Double?,
    val annualYieldPercent: Double,
    val inflationPercent: Double,
    val isLife: Boolean,
    val isReserve: Boolean,
    val isPension: Boolean,
    val isPassiveIncome: Boolean,
    val isInvestmentGrowth: Boolean,
    val isEducation: Boolean,
    val canChangeTerm: Boolean,
    val canChangeAmount: Boolean
)

internal data class ScenarioGoalEntry(
    val originalMeta: GoalBalanceMeta?,
    val payload: CalculationGoalPayload,
    val isModified: Boolean,
    val isNewGoal: Boolean
)

internal data class ScenarioProposal(
    val id: String,
    val kind: BudgetBalancerScenarioKind,
    val title: String,
    val subtitle: String,
    val recommended: Boolean,
    val entries: List<ScenarioGoalEntry>,
    val statelessRequestWithoutLife: CalculationRequest,
    val fullRequestWithLife: CalculationRequest,
    val excludedLifeMonthly: Double
)

/**
 * Pure deterministic engine for the server-backed Plan Budget Balancer.
 *
 * Design guarantees:
 * 1. NEVER sends LIFE / НСЖ goals (goalTypeId == 5) in stateless preview requests.
 * 2. NEVER alters Pension term_months (tied to retirement age) or Education term_months by default.
 * 3. NEVER shrinks Financial Reserve (goalTypeId == 7) in deficit mode.
 * 4. Every "Before -> After" scenario metric is assembled strictly from a server [CalculationResponse].
 */
object PlanBudgetBalancerEngine {

    const val SURPLUS_TRIGGER_LOAD_PCT = 80
    const val SURPLUS_TARGET_RATIO = 0.80
    const val MIN_SURPLUS_BOOST_RUB = 5_000.0
    const val MAX_TERM_MONTHS = 360
    const val MIN_TERM_MONTHS = 12
    const val MIN_TARGET_RATIO = 0.40

    fun assess(
        overview: PlanMonthlyOverview,
        dashboard: ClientDashboardData,
        calculation: CalculationResponse?
    ): BudgetBalanceAssessment {
        val income = overview.householdIncome
        val freeBeforePlan = overview.freeBeforePlan
        val currentTotalMonthly = overview.totalMonthlyPayment
        val goals = calculation?.goals.orEmpty()
        val rawGoals = dashboard.rawGoals

        val lifeGoals = goals.filterIndexed { idx, g ->
            val raw = matchingRawGoal(g, idx, rawGoals)
            val typeId = GoalEditHelper.resolveGoalTypeId(g, raw)
            GoalEditHelper.isLifeGoal(typeId, g.goalType)
        }
        val excludedLifeMonthly = lifeGoals.sumOf { PortfolioAnalytics.effectiveMonthlyReplenishment(it).coerceAtLeast(0.0) }

        if (income == null || freeBeforePlan == null) {
            return BudgetBalanceAssessment(
                mode = BudgetBalanceMode.UNAVAILABLE,
                householdIncome = income ?: 0.0,
                fixedExpensesAndCredits = overview.fixedExpensesAndCredits,
                freeBeforePlan = 0.0,
                currentTotalMonthly = currentTotalMonthly,
                targetTotalMonthly = 0.0,
                currentBalanceAfterPlan = 0.0,
                loadOfFreeCashflowPct = 0,
                hasLifeGoalsExcluded = lifeGoals.isNotEmpty(),
                excludedLifeMonthly = excludedLifeMonthly,
                hasReserveGoal = overview.hasReserveGoal,
                reserveCoverageMonths = overview.reserveCoverageMonths
            )
        }

        if (freeBeforePlan <= 0.0) {
            return BudgetBalanceAssessment(
                mode = BudgetBalanceMode.NO_FREE_CASHFLOW,
                householdIncome = income,
                fixedExpensesAndCredits = overview.fixedExpensesAndCredits,
                freeBeforePlan = freeBeforePlan,
                currentTotalMonthly = currentTotalMonthly,
                targetTotalMonthly = 0.0,
                currentBalanceAfterPlan = freeBeforePlan - currentTotalMonthly,
                loadOfFreeCashflowPct = if (currentTotalMonthly > 0.0) 999 else 0,
                hasLifeGoalsExcluded = lifeGoals.isNotEmpty(),
                excludedLifeMonthly = excludedLifeMonthly,
                hasReserveGoal = overview.hasReserveGoal,
                reserveCoverageMonths = overview.reserveCoverageMonths
            )
        }

        val balanceAfterPlan = freeBeforePlan - currentTotalMonthly
        val loadPct = ((currentTotalMonthly / freeBeforePlan) * 100.0).roundToInt().coerceIn(0, 999)
        val eightyTarget = (freeBeforePlan * SURPLUS_TARGET_RATIO)

        val mode: BudgetBalanceMode
        val targetMonthly: Double

        when {
            balanceAfterPlan < -100.0 -> {
                mode = BudgetBalanceMode.DEFICIT
                targetMonthly = freeBeforePlan
            }
            loadPct < SURPLUS_TRIGGER_LOAD_PCT && (eightyTarget - currentTotalMonthly) >= MIN_SURPLUS_BOOST_RUB -> {
                mode = BudgetBalanceMode.SURPLUS
                targetMonthly = eightyTarget
            }
            else -> {
                mode = BudgetBalanceMode.OPTIMAL
                targetMonthly = currentTotalMonthly
            }
        }

        return BudgetBalanceAssessment(
            mode = mode,
            householdIncome = income,
            fixedExpensesAndCredits = overview.fixedExpensesAndCredits,
            freeBeforePlan = freeBeforePlan,
            currentTotalMonthly = currentTotalMonthly,
            targetTotalMonthly = targetMonthly,
            currentBalanceAfterPlan = balanceAfterPlan,
            loadOfFreeCashflowPct = loadPct,
            hasLifeGoalsExcluded = lifeGoals.isNotEmpty(),
            excludedLifeMonthly = excludedLifeMonthly,
            hasReserveGoal = overview.hasReserveGoal,
            reserveCoverageMonths = overview.reserveCoverageMonths
        )
    }

    internal fun extractGoalMetas(
        dashboard: ClientDashboardData,
        calculation: CalculationResponse
    ): List<GoalBalanceMeta> {
        val rawGoals = dashboard.rawGoals
        return calculation.goals.mapIndexed { idx, goal ->
            val raw = matchingRawGoal(goal, idx, rawGoals)
            val typeId = GoalEditHelper.resolveGoalTypeId(goal, raw)
            val basePayload = GoalEditHelper.buildPayloadFromExistingGoal(goal, raw, dashboard)
            val isLife = GoalEditHelper.isLifeGoal(typeId, goal.goalType)
            val isReserve = GoalEditHelper.isReserveGoal(typeId, goal.goalType)
            val isPension = PortfolioAnalytics.isPensionGoal(goal) || typeId == 1
            val isPassive = !isPension && (PortfolioAnalytics.isPassiveIncomeGoal(goal) || typeId == 2)
            val isInvest = GoalEditHelper.isInvestmentGrowthGoal(typeId, goal.goalType)
            val goalName = goal.goalName?.takeIf { it.isNotBlank() } ?: raw?.name ?: basePayload.name
            val lower = goalName.lowercase()
            val isEducation = !isLife && !isReserve && !isPension && !isPassive &&
                ("образов" in lower || "вуз" in lower || "университ" in lower || "обучен" in lower)

            val canChangeTerm = !isLife && !isReserve && !isPension && !isEducation
            val canChangeAmount = !isLife && !isReserve

            val currentTargetOrIncome = when {
                isPension || isPassive -> basePayload.desiredMonthlyIncome
                    ?: basePayload.targetAmount
                    ?: PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(goal)
                isInvest -> PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
                    .takeIf { it > 0.0 } ?: basePayload.monthlyReplenishment
                else -> basePayload.targetAmount
                    ?: PortfolioAnalytics.effectiveGoalCostInitial(goal)
                    ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal).takeIf { it > 0.0 }
            }

            GoalBalanceMeta(
                goalIndex = idx,
                goalId = goal.goalId ?: raw?.id,
                goalTypeId = typeId,
                goalName = goalName,
                goal = goal,
                rawGoal = raw,
                basePayload = basePayload,
                currentMonthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal).coerceAtLeast(0.0),
                currentInitial = PortfolioAnalytics.effectiveInitialCapital(goal).coerceAtLeast(0.0),
                currentProjectedCapital = PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal).coerceAtLeast(0.0),
                currentTermMonths = basePayload.termMonths.coerceIn(MIN_TERM_MONTHS, MAX_TERM_MONTHS),
                currentTargetOrIncome = currentTargetOrIncome,
                annualYieldPercent = (PortfolioAnalytics.effectiveGoalYieldPercent(goal) ?: 13.5).coerceIn(4.0, 25.0),
                inflationPercent = (goal.summary?.inflationRate ?: goal.financials?.inflationAnnualPercent ?: 5.6)
                    .coerceIn(2.0, 15.0),
                isLife = isLife,
                isReserve = isReserve,
                isPension = isPension,
                isPassiveIncome = isPassive,
                isInvestmentGrowth = isInvest,
                isEducation = isEducation,
                canChangeTerm = canChangeTerm,
                canChangeAmount = canChangeAmount
            )
        }
    }

    internal fun buildCandidateProposals(
        assessment: BudgetBalanceAssessment,
        dashboard: ClientDashboardData,
        calculation: CalculationResponse
    ): List<ScenarioProposal> {
        val metas = extractGoalMetas(dashboard, calculation)
        if (metas.isEmpty()) return emptyList()

        val rawProposals = when (assessment.mode) {
            BudgetBalanceMode.DEFICIT -> buildDeficitProposals(assessment, metas, dashboard)
            BudgetBalanceMode.SURPLUS -> buildSurplusProposals(assessment, metas, dashboard)
            else -> emptyList()
        }

        // Deduplicate proposals with identical modified payloads
        val seenSignatures = mutableSetOf<String>()
        val unique = mutableListOf<ScenarioProposal>()
        for (proposal in rawProposals) {
            val sig = proposalSignature(proposal)
            if (sig.isNotBlank() && seenSignatures.add(sig)) {
                unique.add(proposal)
            }
        }

        // Ensure at least one scenario is marked recommended if non-empty
        if (unique.isNotEmpty() && unique.none { it.recommended }) {
            unique[0] = unique[0].copy(recommended = true)
        }
        return unique.take(3)
    }

    /**
     * Evaluates Pass 1 server response and optionally builds a single refined proposal for Pass 2
     * if the real server result missed the target budget due to yield/inflation/portfolio tier shifts.
     */
    internal fun buildRefinedProposalIfNeeded(
        proposal: ScenarioProposal,
        pass1Response: CalculationResponse,
        assessment: BudgetBalanceAssessment,
        dashboard: ClientDashboardData,
        allMetas: List<GoalBalanceMeta>
    ): ScenarioProposal? {
        val serverGoals = matchServerGoals(proposal.entries, pass1Response.goals)
        val actualNonLifeMonthly = serverGoals.sumOf { (_, dto) ->
            PortfolioAnalytics.effectiveMonthlyReplenishment(dto).coerceAtLeast(0.0)
        }
        val actualTotal = actualNonLifeMonthly + proposal.excludedLifeMonthly
        val targetTotal = assessment.targetTotalMonthly

        val modifiedEntries = proposal.entries.filter { it.isModified }
        if (modifiedEntries.isEmpty()) return null

        val needsRefinement = when (assessment.mode) {
            BudgetBalanceMode.DEFICIT -> {
                // Still in deficit > 1 500 ₽, OR massively overshot reduction on cost-trim scenarios
                actualTotal > targetTotal + 1_500.0 ||
                    (proposal.kind != BudgetBalancerScenarioKind.EXTEND_TERM &&
                        actualTotal < targetTotal * 0.82 &&
                        assessment.currentTotalMonthly - actualTotal > assessment.deficitAmount * 1.35)
            }
            BudgetBalanceMode.SURPLUS -> {
                // Overshot 85% free cashflow (too aggressive), OR barely added anything (< 2 000 ₽)
                val maxSafeSurplus = assessment.freeBeforePlan * 0.86
                actualTotal > maxSafeSurplus ||
                    (proposal.kind != BudgetBalancerScenarioKind.BOOST_RESERVE &&
                        actualTotal < assessment.currentTotalMonthly + 2_000.0)
            }
            else -> false
        }
        if (!needsRefinement) return null

        val refinedMap = mutableMapOf<Int, CalculationGoalPayload>()
        var refinedNewReserve: CalculationGoalPayload? = null
        val diffFromTarget = actualTotal - targetTotal // positive = too high, negative = too low

        when (proposal.kind) {
            BudgetBalancerScenarioKind.EXTEND_TERM -> {
                var remainingDiff = diffFromTarget
                for ((entry, dto) in serverGoals) {
                    val meta = entry.originalMeta ?: continue
                    if (!entry.isModified || !meta.canChangeTerm) continue
                    val currentServerMonthly = PortfolioAnalytics.effectiveMonthlyReplenishment(dto)
                    if (remainingDiff > 1_500.0 && entry.payload.termMonths < MAX_TERM_MONTHS) {
                        val extraYears = if (currentServerMonthly > 0.0) {
                            val ratio = (remainingDiff / currentServerMonthly).coerceIn(0.15, 0.85)
                            (ratio * (entry.payload.termMonths / 12.0) * 1.25).roundToInt().coerceIn(1, 8)
                        } else {
                            2
                        }
                        val nextTerm = (entry.payload.termMonths + extraYears * 12).coerceAtMost(MAX_TERM_MONTHS)
                        if (nextTerm != entry.payload.termMonths) {
                            refinedMap[meta.goalIndex] = entry.payload.copy(termMonths = nextTerm)
                            remainingDiff -= currentServerMonthly * 0.25
                        }
                    }
                }
            }
            BudgetBalancerScenarioKind.REDUCE_COST,
            BudgetBalancerScenarioKind.BALANCED -> {
                val modifiedServerSum = serverGoals
                    .filter { it.first.isModified }
                    .sumOf { PortfolioAnalytics.effectiveMonthlyReplenishment(it.second) }
                if (modifiedServerSum > 1_000.0) {
                    val desiredModifiedSum = (modifiedServerSum - diffFromTarget).coerceAtLeast(modifiedServerSum * 0.35)
                    val scale = (desiredModifiedSum / modifiedServerSum).coerceIn(0.45, 1.35)
                    for ((entry, _) in serverGoals) {
                        val meta = entry.originalMeta ?: continue
                        if (!entry.isModified || !meta.canChangeAmount) continue
                        val adjusted = scalePayloadAmount(
                            payload = entry.payload,
                            meta = meta,
                            factor = scale,
                            minRatioOfOriginal = MIN_TARGET_RATIO,
                            maxRatioOfOriginal = 1.0
                        )
                        if (adjusted != entry.payload) {
                            refinedMap[meta.goalIndex] = adjusted
                        }
                    }
                }
            }
            BudgetBalancerScenarioKind.SHORTEN_TERM -> {
                for ((entry, _) in serverGoals) {
                    val meta = entry.originalMeta ?: continue
                    if (!entry.isModified || !meta.canChangeTerm) continue
                    val nextTerm = if (diffFromTarget > 0.0) {
                        // Too expensive -> give back 1-2 years
                        (entry.payload.termMonths + 12).coerceAtMost(meta.currentTermMonths - 12)
                    } else {
                        // Still room -> shorten 1 more year
                        (entry.payload.termMonths - 12).coerceAtLeast(MIN_TERM_MONTHS)
                    }
                    if (nextTerm != entry.payload.termMonths && nextTerm >= MIN_TERM_MONTHS && nextTerm < meta.currentTermMonths) {
                        refinedMap[meta.goalIndex] = entry.payload.copy(termMonths = nextTerm)
                    }
                }
            }
            BudgetBalancerScenarioKind.INCREASE_GOALS -> {
                val modifiedServerSum = serverGoals
                    .filter { it.first.isModified }
                    .sumOf { PortfolioAnalytics.effectiveMonthlyReplenishment(it.second) }
                if (modifiedServerSum > 1_000.0) {
                    val desiredModifiedSum = (modifiedServerSum - diffFromTarget).coerceAtLeast(modifiedServerSum * 0.70)
                    val scale = (desiredModifiedSum / modifiedServerSum).coerceIn(0.70, 1.45)
                    for ((entry, _) in serverGoals) {
                        val meta = entry.originalMeta ?: continue
                        if (!entry.isModified || !meta.canChangeAmount) continue
                        val adjusted = scalePayloadAmount(
                            payload = entry.payload,
                            meta = meta,
                            factor = scale,
                            minRatioOfOriginal = 1.02,
                            maxRatioOfOriginal = 2.5
                        )
                        if (adjusted != entry.payload) {
                            refinedMap[meta.goalIndex] = adjusted
                        }
                    }
                }
            }
            BudgetBalancerScenarioKind.BOOST_RESERVE -> {
                // If reserve replenishment pushed total above 86% of free cashflow, cap it neatly
                if (diffFromTarget > 1_500.0) {
                    val reserveEntry = proposal.entries.firstOrNull { it.isModified }
                    if (reserveEntry != null) {
                        val curM = reserveEntry.payload.monthlyReplenishment ?: 0.0
                        val nextM = roundToStep((curM - diffFromTarget).coerceAtLeast(3_000.0), 1_000.0)
                        val nextTarget = roundToStep(
                            (reserveEntry.payload.initialCapital + nextM * reserveEntry.payload.termMonths.coerceAtLeast(12)),
                            10_000.0
                        )
                        val updated = reserveEntry.payload.copy(
                            monthlyReplenishment = nextM,
                            targetAmount = nextTarget
                        )
                        if (reserveEntry.isNewGoal) {
                            refinedNewReserve = updated
                        } else {
                            reserveEntry.originalMeta?.let { refinedMap[it.goalIndex] = updated }
                        }
                    }
                }
            }
        }

        if (refinedMap.isEmpty() && refinedNewReserve == null) return null

        val finalOverrideMap = buildMap<Int, CalculationGoalPayload> {
            proposal.entries.forEach { e ->
                val meta = e.originalMeta
                if (meta != null && e.isModified) {
                    put(meta.goalIndex, refinedMap[meta.goalIndex] ?: e.payload)
                }
            }
        }
        val finalNewGoal = refinedNewReserve ?: proposal.entries.firstOrNull { it.isNewGoal }?.payload

        return assembleProposal(
            id = proposal.id,
            kind = proposal.kind,
            title = proposal.title,
            subtitle = proposal.subtitle,
            recommended = proposal.recommended,
            allMetas = allMetas,
            overridesByIndex = finalOverrideMap,
            appendedNewGoal = finalNewGoal,
            dashboard = dashboard
        )
    }

    /**
     * Converts a server-verified [CalculationResponse] into a UI-ready [BudgetBalancerScenario].
     * Strictly uses ONLY server-calculated monthly payments and projected capitals.
     */
    internal fun materializeScenarioFromServer(
        proposal: ScenarioProposal,
        serverResponse: CalculationResponse,
        assessment: BudgetBalanceAssessment
    ): BudgetBalancerScenario? {
        if (serverResponse.goals.isEmpty()) return null
        val matched = matchServerGoals(proposal.entries, serverResponse.goals)
        if (matched.isEmpty()) return null

        val afterNonLifeMonthly = matched.sumOf { (_, dto) ->
            PortfolioAnalytics.effectiveMonthlyReplenishment(dto).coerceAtLeast(0.0)
        }
        val afterTotalMonthly = (afterNonLifeMonthly + proposal.excludedLifeMonthly).roundToLong().toDouble()
        val afterBalance = (assessment.freeBeforePlan - afterTotalMonthly).roundToLong().toDouble()
        val afterLoadPct = if (assessment.freeBeforePlan > 0.0) {
            ((afterTotalMonthly / assessment.freeBeforePlan) * 100.0).roundToInt().coerceIn(0, 999)
        } else {
            999
        }

        val diffs = matched.mapNotNull { (entry, dto) ->
            if (!entry.isModified && !entry.isNewGoal) return@mapNotNull null
            val meta = entry.originalMeta
            val afterMonthly = PortfolioAnalytics.effectiveMonthlyReplenishment(dto).coerceAtLeast(0.0)
            val afterCapital = PortfolioAnalytics.effectiveTargetOrProjectedCapital(dto).coerceAtLeast(0.0)
            val afterTerm = dto.termMonths ?: dto.summary?.targetMonths ?: entry.payload.termMonths
            val typeId = entry.payload.goalTypeId
            val isIncome = GoalEditHelper.isIncomeGoal(typeId, dto.goalType)
            val isReserve = GoalEditHelper.isReserveGoal(typeId, dto.goalType)
            val isInvest = GoalEditHelper.isInvestmentGrowthGoal(typeId, dto.goalType)
            val afterTarget = when {
                isIncome -> entry.payload.desiredMonthlyIncome ?: entry.payload.targetAmount
                isInvest -> afterMonthly
                else -> entry.payload.targetAmount
            }

            GoalAdjustmentDiff(
                goalIndex = meta?.goalIndex,
                goalId = meta?.goalId,
                goalTypeId = typeId,
                goalName = meta?.goalName ?: entry.payload.name,
                isNewGoal = entry.isNewGoal,
                isIncomeGoal = isIncome,
                isReserveGoal = isReserve,
                isInvestmentGrowthGoal = isInvest,
                beforeTermMonths = meta?.currentTermMonths ?: afterTerm,
                afterTermMonths = afterTerm,
                beforeTargetAmount = meta?.currentTargetOrIncome,
                afterTargetAmount = afterTarget,
                beforeMonthly = meta?.currentMonthly ?: 0.0,
                afterMonthly = afterMonthly,
                beforeProjectedCapital = meta?.currentProjectedCapital ?: 0.0,
                afterProjectedCapital = afterCapital,
                updatedPayload = entry.payload
            )
        }

        if (diffs.isEmpty()) return null

        // Sanity filter: in DEFICIT a scenario must actually lower monthly payment; in SURPLUS it must actually strengthen something
        val meaningfulChange = when (assessment.mode) {
            BudgetBalanceMode.DEFICIT -> afterTotalMonthly < assessment.currentTotalMonthly - 300.0
            BudgetBalanceMode.SURPLUS -> afterTotalMonthly > assessment.currentTotalMonthly + 300.0 ||
                diffs.any { it.termChanged || it.targetChanged || it.isNewGoal }
            else -> true
        }
        if (!meaningfulChange) return null

        return BudgetBalancerScenario(
            id = proposal.id,
            kind = proposal.kind,
            title = proposal.title,
            subtitle = proposal.subtitle,
            recommended = proposal.recommended,
            beforeTotalMonthly = assessment.currentTotalMonthly,
            afterTotalMonthly = afterTotalMonthly,
            beforeBalance = assessment.currentBalanceAfterPlan,
            afterBalance = afterBalance,
            afterLoadPct = afterLoadPct,
            diffs = diffs,
            excludedLifeMonthly = proposal.excludedLifeMonthly,
            fullRequestWithLife = proposal.fullRequestWithLife
        )
    }

    /**
     * Picks the better of two server-calculated scenarios (Pass 1 vs Pass 2) for the target budget.
     */
    internal fun pickCloserScenario(
        pass1: BudgetBalancerScenario?,
        pass2: BudgetBalancerScenario?,
        assessment: BudgetBalanceAssessment
    ): BudgetBalancerScenario? {
        if (pass1 == null) return pass2
        if (pass2 == null) return pass1
        val target = assessment.targetTotalMonthly
        return when (assessment.mode) {
            BudgetBalanceMode.DEFICIT -> {
                val p1Closes = pass1.afterTotalMonthly <= target + 500.0
                val p2Closes = pass2.afterTotalMonthly <= target + 500.0
                when {
                    p1Closes && !p2Closes -> pass1
                    p2Closes && !p1Closes -> pass2
                    else -> if (abs(pass2.afterTotalMonthly - target) < abs(pass1.afterTotalMonthly - target)) pass2 else pass1
                }
            }
            BudgetBalanceMode.SURPLUS -> {
                val maxSafe = assessment.freeBeforePlan * 0.88
                val p1Safe = pass1.afterTotalMonthly <= maxSafe
                val p2Safe = pass2.afterTotalMonthly <= maxSafe
                when {
                    p1Safe && !p2Safe -> pass1
                    p2Safe && !p1Safe -> pass2
                    else -> if (abs(pass2.afterTotalMonthly - target) < abs(pass1.afterTotalMonthly - target)) pass2 else pass1
                }
            }
            else -> pass1
        }
    }

    // -------------------------------------------------------------------------
    // DEFICIT proposals
    // -------------------------------------------------------------------------

    private fun buildDeficitProposals(
        assessment: BudgetBalanceAssessment,
        metas: List<GoalBalanceMeta>,
        dashboard: ClientDashboardData
    ): List<ScenarioProposal> = buildList {
        val requiredCut = (assessment.currentTotalMonthly - assessment.targetTotalMonthly).coerceAtLeast(0.0)
        if (requiredCut < 300.0) return@buildList

        val termFlexible = metas
            .filter { it.canChangeTerm && it.currentMonthly > 500.0 && it.currentTermMonths < MAX_TERM_MONTHS }
            .sortedByDescending { it.currentMonthly }

        val amountFlexibleNonPension = metas
            .filter { it.canChangeAmount && !it.isPension && it.currentMonthly > 500.0 }
            .sortedByDescending { it.currentMonthly }

        val pensionGoals = metas
            .filter { it.isPension && it.canChangeAmount && it.currentMonthly > 500.0 }
            .sortedByDescending { it.currentMonthly }

        val amountOrder = amountFlexibleNonPension + pensionGoals

        // 1. BALANCED (recommended when we have term-flexible goals): soft term extension + soft trim if still needed
        if (termFlexible.isNotEmpty()) {
            val balancedOverrides = mutableMapOf<Int, CalculationGoalPayload>()
            var remaining = requiredCut

            for (meta in termFlexible) {
                if (remaining <= 500.0) break
                val maxSoftYears = if (meta.currentTermMonths <= 60) 4 else 5
                val maxSoftTerm = (meta.currentTermMonths + maxSoftYears * 12).coerceAtMost(MAX_TERM_MONTHS)
                val targetGoalMonthly = (meta.currentMonthly - remaining).coerceAtLeast(meta.currentMonthly * 0.45)
                val newTerm = searchExtendedTermMonths(meta, targetGoalMonthly, maxSoftTerm)
                if (newTerm > meta.currentTermMonths) {
                    val estNewMonthly = estimateMonthlyAtTerm(meta, newTerm)
                    val saved = (meta.currentMonthly - estNewMonthly).coerceAtLeast(0.0)
                    if (saved > 300.0) {
                        balancedOverrides[meta.goalIndex] = meta.basePayload.copy(termMonths = newTerm)
                        remaining = (remaining - saved).coerceAtLeast(0.0)
                    }
                }
            }

            if (remaining > 1_000.0) {
                applyAmountReductions(
                    orderedMetas = amountOrder,
                    remainingCut = remaining,
                    overrides = balancedOverrides,
                    minFloorRatio = 0.55
                )
            }

            if (balancedOverrides.isNotEmpty()) {
                val hasAmountChanges = balancedOverrides.any { (idx, p) ->
                    val m = metas[idx]
                    (p.targetAmount != m.basePayload.targetAmount) ||
                        (p.desiredMonthlyIncome != m.basePayload.desiredMonthlyIncome) ||
                        (m.isInvestmentGrowth && p.monthlyReplenishment != m.basePayload.monthlyReplenishment)
                }
                val hasTermChanges = balancedOverrides.any { (idx, p) ->
                    p.termMonths != metas[idx].currentTermMonths
                }
                val resolvedKind = if (hasTermChanges && !hasAmountChanges) {
                    BudgetBalancerScenarioKind.EXTEND_TERM
                } else {
                    BudgetBalancerScenarioKind.BALANCED
                }
                add(
                    assembleProposal(
                        id = if (resolvedKind == BudgetBalancerScenarioKind.EXTEND_TERM) {
                            "deficit_extend_term"
                        } else {
                            "deficit_balanced"
                        },
                        kind = resolvedKind,
                        title = if (resolvedKind == BudgetBalancerScenarioKind.EXTEND_TERM) {
                            "Растянуть сроки, сохранить суммы"
                        } else {
                            "Сбалансированный вариант"
                        },
                        subtitle = if (resolvedKind == BudgetBalancerScenarioKind.EXTEND_TERM) {
                            "Увеличиваем срок гибких целей — желаемые суммы сохраняются полностью"
                        } else {
                            "Немного сдвигаем сроки гибких целей и аккуратно снижаем бюджет, не трогая сроки пенсии"
                        },
                        recommended = true,
                        allMetas = metas,
                        overridesByIndex = balancedOverrides,
                        appendedNewGoal = null,
                        dashboard = dashboard
                    )
                )
            }
        }

        // 2. EXTEND_TERM: preserve amounts completely, extend flexible goal terms up to max
        if (termFlexible.isNotEmpty()) {
            val termOverrides = mutableMapOf<Int, CalculationGoalPayload>()
            var remaining = requiredCut

            for (meta in termFlexible) {
                if (remaining <= 500.0) break
                val maxTerm = (meta.currentTermMonths + 144).coerceAtMost(MAX_TERM_MONTHS)
                val targetGoalMonthly = (meta.currentMonthly - remaining).coerceAtLeast(meta.currentMonthly * 0.25)
                val newTerm = searchExtendedTermMonths(meta, targetGoalMonthly, maxTerm)
                if (newTerm > meta.currentTermMonths) {
                    val estNewMonthly = estimateMonthlyAtTerm(meta, newTerm)
                    val saved = (meta.currentMonthly - estNewMonthly).coerceAtLeast(0.0)
                    if (saved > 300.0) {
                        termOverrides[meta.goalIndex] = meta.basePayload.copy(termMonths = newTerm)
                        remaining = (remaining - saved).coerceAtLeast(0.0)
                    }
                }
            }

            if (termOverrides.isNotEmpty()) {
                add(
                    assembleProposal(
                        id = "deficit_extend_term",
                        kind = BudgetBalancerScenarioKind.EXTEND_TERM,
                        title = "Растянуть сроки, сохранить суммы",
                        subtitle = "Сдвигаем сроки только у гибких целей (пенсию по возрасту и резерв не трогаем)",
                        recommended = false,
                        allMetas = metas,
                        overridesByIndex = termOverrides,
                        appendedNewGoal = null,
                        dashboard = dashboard
                    )
                )
            }
        }

        // 3. REDUCE_COST: keep all dates intact, lower target sums / desired income
        if (amountOrder.isNotEmpty()) {
            val costOverrides = mutableMapOf<Int, CalculationGoalPayload>()
            applyAmountReductions(
                orderedMetas = amountOrder,
                remainingCut = requiredCut,
                overrides = costOverrides,
                minFloorRatio = MIN_TARGET_RATIO
            )
            if (costOverrides.isNotEmpty()) {
                add(
                    assembleProposal(
                        id = "deficit_reduce_cost",
                        kind = BudgetBalancerScenarioKind.REDUCE_COST,
                        title = "Снизить суммы целей, сохранить сроки",
                        subtitle = "Даты всех целей остаются прежними — уменьшаем целевой бюджет до комфортного",
                        recommended = termFlexible.isEmpty(),
                        allMetas = metas,
                        overridesByIndex = costOverrides,
                        appendedNewGoal = null,
                        dashboard = dashboard
                    )
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // SURPLUS proposals (< 80% of free cashflow -> target 80%)
    // -------------------------------------------------------------------------

    private fun buildSurplusProposals(
        assessment: BudgetBalanceAssessment,
        metas: List<GoalBalanceMeta>,
        dashboard: ClientDashboardData
    ): List<ScenarioProposal> = buildList {
        val availableBoost = (assessment.targetTotalMonthly - assessment.currentTotalMonthly).coerceAtLeast(0.0)
        if (availableBoost < MIN_SURPLUS_BOOST_RUB) return@buildList

        val reserveMeta = metas.firstOrNull { it.isReserve }
        val reserveCoverage = assessment.reserveCoverageMonths
        val needsReserveBoost = !assessment.hasReserveGoal || reserveCoverage == null || reserveCoverage < 6.0
        val reserveIsPriority = !assessment.hasReserveGoal || (reserveCoverage != null && reserveCoverage < 3.5)

        // 1. BOOST_RESERVE (if reserve missing or < 6 months of expenses)
        if (needsReserveBoost) {
            val monthlyExpensesBase = assessment.fixedExpensesAndCredits.takeIf { it > 0.0 }
                ?: (assessment.householdIncome * 0.6).coerceAtLeast(40_000.0)
            val targetSixMonths = roundToStep(monthlyExpensesBase * 6.0, 50_000.0)
            val existingReserveInit = reserveMeta?.currentInitial ?: 0.0
            val reserveGap = (targetSixMonths - existingReserveInit).coerceAtLeast(60_000.0)
            val neededMonthlyOverYear = roundToStep(reserveGap / 12.0, 1_000.0).coerceAtLeast(5_000.0)
            val boostMonthly = roundToStep(min(availableBoost, neededMonthlyOverYear), 1_000.0).coerceAtLeast(3_000.0)

            if (reserveMeta != null) {
                val nextMonthly = roundToStep(reserveMeta.currentMonthly + boostMonthly, 1_000.0)
                val nextTerm = reserveMeta.currentTermMonths.coerceAtLeast(12)
                val nextTarget = max(
                    reserveMeta.basePayload.targetAmount ?: 0.0,
                    roundToStep(existingReserveInit + nextMonthly * nextTerm, 10_000.0)
                )
                val updatedReserve = reserveMeta.basePayload.copy(
                    termMonths = nextTerm,
                    targetAmount = nextTarget,
                    monthlyReplenishment = nextMonthly
                )
                add(
                    assembleProposal(
                        id = "surplus_boost_reserve",
                        kind = BudgetBalancerScenarioKind.BOOST_RESERVE,
                        title = "Укрепить финансовый резерв",
                        subtitle = "Направляем часть свободного остатка на подушку безопасности до ориентира 6 мес. расходов",
                        recommended = reserveIsPriority,
                        allMetas = metas,
                        overridesByIndex = mapOf(reserveMeta.goalIndex to updatedReserve),
                        appendedNewGoal = null,
                        dashboard = dashboard
                    )
                )
            } else {
                val newReservePayload = CalculationGoalPayload(
                    goalTypeId = 7,
                    name = "Финансовый резерв",
                    targetAmount = roundToStep(boostMonthly * 12.0, 10_000.0),
                    desiredMonthlyIncome = null,
                    termMonths = 12,
                    riskProfile = "CONSERVATIVE",
                    riskProfileExtended = "CONSERVATIVE",
                    initialCapital = 0.0,
                    inflationRate = null,
                    avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
                    monthlyReplenishment = boostMonthly,
                    paymentVariant = null,
                    program = null
                )
                add(
                    assembleProposal(
                        id = "surplus_add_reserve",
                        kind = BudgetBalancerScenarioKind.BOOST_RESERVE,
                        title = "Создать финансовый резерв",
                        subtitle = "Добавляем ликвидную подушку безопасности за счёт свободного остатка",
                        recommended = true,
                        allMetas = metas,
                        overridesByIndex = emptyMap(),
                        appendedNewGoal = newReservePayload,
                        dashboard = dashboard
                    )
                )
            }
        }

        // 2. SHORTEN_TERM on flexible goals (NEVER Pension / Education / Reserve / Life)
        val shortenable = metas
            .filter { it.canChangeTerm && it.currentTermMonths >= 24 && it.currentMonthly > 500.0 }
            .sortedByDescending { it.currentTermMonths }

        if (shortenable.isNotEmpty()) {
            val shortenOverrides = mutableMapOf<Int, CalculationGoalPayload>()
            var remainingBoost = availableBoost

            for (meta in shortenable) {
                if (remainingBoost < 2_500.0) break
                val maxGoalMonthly = meta.currentMonthly + remainingBoost
                val shorterTerm = searchShortenedTermMonths(meta, maxGoalMonthly)
                if (shorterTerm < meta.currentTermMonths) {
                    val estNewMonthly = estimateMonthlyAtTerm(meta, shorterTerm)
                    val delta = (estNewMonthly - meta.currentMonthly).coerceAtLeast(0.0)
                    if (delta > 500.0 && delta <= remainingBoost * 1.15) {
                        shortenOverrides[meta.goalIndex] = meta.basePayload.copy(termMonths = shorterTerm)
                        remainingBoost = (remainingBoost - delta).coerceAtLeast(0.0)
                    }
                }
            }

            if (shortenOverrides.isNotEmpty()) {
                add(
                    assembleProposal(
                        id = "surplus_shorten_term",
                        kind = BudgetBalancerScenarioKind.SHORTEN_TERM,
                        title = "Достичь целей быстрее",
                        subtitle = "Сокращаем сроки гибких целей, сохраняя 20% свободного запаса в бюджете",
                        recommended = !reserveIsPriority,
                        allMetas = metas,
                        overridesByIndex = shortenOverrides,
                        appendedNewGoal = null,
                        dashboard = dashboard
                    )
                )
            }
        }

        // 3. INCREASE_GOALS: boost Pension / Passive Income or main goal budget
        val boostable = metas
            .filter { it.canChangeAmount && it.currentMonthly > 500.0 }
            .sortedWith(
                compareByDescending<GoalBalanceMeta> { it.isPension || it.isPassiveIncome }
                    .thenByDescending { it.currentMonthly }
            )

        if (boostable.isNotEmpty()) {
            val boostOverrides = mutableMapOf<Int, CalculationGoalPayload>()
            val primary = boostable.first()
            val factor = ((primary.currentMonthly + availableBoost) / primary.currentMonthly)
                .coerceIn(1.08, 2.2)
            val updated = scalePayloadAmount(
                payload = primary.basePayload,
                meta = primary,
                factor = factor,
                minRatioOfOriginal = 1.05,
                maxRatioOfOriginal = 2.2
            )
            if (updated != primary.basePayload) {
                boostOverrides[primary.goalIndex] = updated
            }
            if (boostOverrides.isNotEmpty()) {
                val isIncomeBoost = primary.isPension || primary.isPassiveIncome
                add(
                    assembleProposal(
                        id = "surplus_increase_goals",
                        kind = BudgetBalancerScenarioKind.INCREASE_GOALS,
                        title = if (isIncomeBoost) "Увеличить будущий доход" else "Увеличить масштаб цели",
                        subtitle = if (isIncomeBoost) {
                            "Поднимаем ориентир по «${primary.goalName}» за счёт свободного остатка"
                        } else {
                            "Увеличиваем бюджет цели «${primary.goalName}», сохраняя 20% запаса на жизнь"
                        },
                        recommended = !reserveIsPriority && shortenable.isEmpty(),
                        allMetas = metas,
                        overridesByIndex = boostOverrides,
                        appendedNewGoal = null,
                        dashboard = dashboard
                    )
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Internal payload math helpers (seeds for server requests ONLY)
    // -------------------------------------------------------------------------

    private fun applyAmountReductions(
        orderedMetas: List<GoalBalanceMeta>,
        remainingCut: Double,
        overrides: MutableMap<Int, CalculationGoalPayload>,
        minFloorRatio: Double
    ) {
        var remaining = remainingCut
        for (meta in orderedMetas) {
            if (remaining <= 500.0) break
            val base = overrides[meta.goalIndex] ?: meta.basePayload
            val effectiveCurrentMonthly = if (base.termMonths != meta.currentTermMonths) {
                estimateMonthlyAtTerm(meta, base.termMonths)
            } else {
                meta.currentMonthly
            }
            if (effectiveCurrentMonthly <= 500.0) continue

            val maxCutThisGoal = effectiveCurrentMonthly * (1.0 - minFloorRatio)
            val desiredCut = min(remaining, maxCutThisGoal)
            val ratio = ((effectiveCurrentMonthly - desiredCut) / effectiveCurrentMonthly)
                .coerceIn(minFloorRatio, 0.96)
            val adjusted = scalePayloadAmount(
                payload = base,
                meta = meta,
                factor = ratio,
                minRatioOfOriginal = minFloorRatio,
                maxRatioOfOriginal = 0.98
            )
            if (adjusted != base) {
                overrides[meta.goalIndex] = adjusted
                remaining = (remaining - desiredCut).coerceAtLeast(0.0)
            }
        }
    }

    private fun scalePayloadAmount(
        payload: CalculationGoalPayload,
        meta: GoalBalanceMeta,
        factor: Double,
        minRatioOfOriginal: Double,
        maxRatioOfOriginal: Double
    ): CalculationGoalPayload {
        return when {
            meta.isInvestmentGrowth -> {
                val orig = (meta.basePayload.monthlyReplenishment ?: meta.currentMonthly).coerceAtLeast(5_000.0)
                val cur = (payload.monthlyReplenishment ?: orig).coerceAtLeast(1_000.0)
                val target = (cur * factor).coerceIn(orig * minRatioOfOriginal, orig * maxRatioOfOriginal)
                val rounded = roundToStep(target, 1_000.0).coerceAtLeast(2_000.0)
                payload.copy(monthlyReplenishment = rounded)
            }
            meta.isPension || meta.isPassiveIncome -> {
                val orig = (meta.basePayload.desiredMonthlyIncome ?: meta.basePayload.targetAmount ?: 50_000.0)
                    .coerceAtLeast(15_000.0)
                val cur = (payload.desiredMonthlyIncome ?: payload.targetAmount ?: orig).coerceAtLeast(15_000.0)
                val target = (cur * factor).coerceIn(orig * minRatioOfOriginal, orig * maxRatioOfOriginal)
                val step = if (orig >= 100_000.0) 5_000.0 else 2_500.0
                val rounded = roundToStep(target, step).coerceAtLeast(15_000.0)
                payload.copy(
                    desiredMonthlyIncome = rounded,
                    targetAmount = rounded,
                    monthlyReplenishment = null
                )
            }
            else -> {
                val orig = (meta.basePayload.targetAmount ?: meta.currentTargetOrIncome ?: 500_000.0)
                    .coerceAtLeast(100_000.0)
                val cur = (payload.targetAmount ?: orig).coerceAtLeast(100_000.0)
                val target = (cur * factor).coerceIn(orig * minRatioOfOriginal, orig * maxRatioOfOriginal)
                val step = when {
                    orig >= 5_000_000.0 -> 100_000.0
                    orig >= 1_000_000.0 -> 50_000.0
                    else -> 25_000.0
                }
                val rounded = roundToStep(target, step).coerceAtLeast(100_000.0)
                payload.copy(
                    targetAmount = rounded,
                    monthlyReplenishment = null
                )
            }
        }
    }

    private fun searchExtendedTermMonths(
        meta: GoalBalanceMeta,
        targetMonthly: Double,
        maxTermMonths: Int
    ): Int {
        val startYearMonths = ((meta.currentTermMonths + 11) / 12) * 12
        var bestTerm = meta.currentTermMonths
        var term = startYearMonths + 12
        while (term <= maxTermMonths) {
            val est = estimateMonthlyAtTerm(meta, term)
            bestTerm = term
            if (est <= targetMonthly) {
                return term
            }
            term += 12
        }
        return bestTerm
    }

    private fun searchShortenedTermMonths(
        meta: GoalBalanceMeta,
        maxMonthlyAllowed: Double
    ): Int {
        var bestTerm = meta.currentTermMonths
        val startYearMonths = (meta.currentTermMonths / 12) * 12
        var term = startYearMonths - 12
        while (term >= MIN_TERM_MONTHS) {
            val est = estimateMonthlyAtTerm(meta, term)
            if (est <= maxMonthlyAllowed) {
                bestTerm = term
                term -= 12
            } else {
                break
            }
        }
        return bestTerm
    }

    private fun estimateMonthlyAtTerm(meta: GoalBalanceMeta, newTermMonths: Int): Double {
        if (newTermMonths == meta.currentTermMonths || meta.currentMonthly <= 0.0) return meta.currentMonthly
        val r = (meta.annualYieldPercent / 100.0) / 12.0
        val infl = meta.inflationPercent / 100.0
        val yearsDelta = (newTermMonths - meta.currentTermMonths) / 12.0

        val oldAnnuity = annuityFactor(r, meta.currentTermMonths)
        val newAnnuity = annuityFactor(r, newTermMonths)
        if (oldAnnuity <= 0.0 || newAnnuity <= 0.0) return meta.currentMonthly

        val inflShift = (1.0 + infl).pow(yearsDelta)
        val estimated = meta.currentMonthly * inflShift * (oldAnnuity / newAnnuity)
        return estimated.coerceAtLeast(500.0)
    }

    private fun annuityFactor(monthlyRate: Double, months: Int): Double {
        if (months <= 0) return 0.0
        if (monthlyRate <= 0.0) return months.toDouble()
        return ((1.0 + monthlyRate).pow(months.toDouble()) - 1.0) / monthlyRate
    }

    private fun assembleProposal(
        id: String,
        kind: BudgetBalancerScenarioKind,
        title: String,
        subtitle: String,
        recommended: Boolean,
        allMetas: List<GoalBalanceMeta>,
        overridesByIndex: Map<Int, CalculationGoalPayload>,
        appendedNewGoal: CalculationGoalPayload?,
        dashboard: ClientDashboardData
    ): ScenarioProposal {
        val excludedLifeMonthly = allMetas
            .filter { it.isLife }
            .sumOf { it.currentMonthly }

        // Stateless preview entries: STRICTLY exclude LIFE / НСЖ!
        val previewEntries = buildList {
            allMetas.forEach { meta ->
                if (meta.isLife) return@forEach
                val override = overridesByIndex[meta.goalIndex]
                add(
                    ScenarioGoalEntry(
                        originalMeta = meta,
                        payload = override ?: meta.basePayload,
                        isModified = override != null,
                        isNewGoal = false
                    )
                )
            }
            if (appendedNewGoal != null) {
                add(
                    ScenarioGoalEntry(
                        originalMeta = null,
                        payload = appendedNewGoal,
                        isModified = true,
                        isNewGoal = true
                    )
                )
            }
        }

        val previewPayloads = previewEntries.map { it.payload }
        val previewClientData = buildClientData(dashboard, previewPayloads, includeIdentity = false)

        // Full request (used only when committing on Agent role or fallback)
        val fullPayloads = buildList {
            allMetas.forEach { meta ->
                add(overridesByIndex[meta.goalIndex] ?: meta.basePayload)
            }
            if (appendedNewGoal != null) add(appendedNewGoal)
        }
        val fullClientData = buildClientData(dashboard, fullPayloads, includeIdentity = false)

        return ScenarioProposal(
            id = id,
            kind = kind,
            title = title,
            subtitle = subtitle,
            recommended = recommended,
            entries = previewEntries,
            statelessRequestWithoutLife = CalculationRequest(
                goals = previewPayloads,
                client = previewClientData
            ),
            fullRequestWithLife = CalculationRequest(
                goals = fullPayloads,
                client = fullClientData
            ),
            excludedLifeMonthly = excludedLifeMonthly
        )
    }

    private fun buildClientData(
        dashboard: ClientDashboardData,
        payloads: List<CalculationGoalPayload>,
        includeIdentity: Boolean = false
    ): MyPlanClientData {
        val totalInitialSum = payloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        return MyPlanClientData(
            birthDate = dashboard.birthDate,
            sex = dashboard.gender,
            fio = if (includeIdentity) dashboard.displayName.takeIf { it.isNotBlank() } else null,
            phone = if (includeIdentity) dashboard.phone else null,
            email = if (includeIdentity) dashboard.email else null,
            avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
            totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 } ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
        )
    }

    private fun matchServerGoals(
        entries: List<ScenarioGoalEntry>,
        serverGoals: List<CalculatedGoalResultDto>
    ): List<Pair<ScenarioGoalEntry, CalculatedGoalResultDto>> {
        if (entries.size == serverGoals.size) {
            // Try exact order first if goal types align, otherwise match greedily by name + type
            val positionalMatches = entries.indices.all { idx ->
                val eType = entries[idx].payload.goalTypeId
                val sType = GoalEditHelper.resolveGoalTypeId(serverGoals[idx])
                eType == sType
            }
            if (positionalMatches) {
                return entries.zip(serverGoals)
            }
        }
        val used = mutableSetOf<Int>()
        return entries.mapIndexedNotNull { idx, entry ->
            val matchIdx = serverGoals.indices.firstOrNull { sIdx ->
                if (sIdx in used) return@firstOrNull false
                val dto = serverGoals[sIdx]
                val sType = GoalEditHelper.resolveGoalTypeId(dto)
                sType == entry.payload.goalTypeId &&
                    dto.goalName.equals(entry.payload.name, ignoreCase = true)
            } ?: serverGoals.indices.firstOrNull { sIdx ->
                if (sIdx in used) return@firstOrNull false
                GoalEditHelper.resolveGoalTypeId(serverGoals[sIdx]) == entry.payload.goalTypeId
            } ?: idx.takeIf { it in serverGoals.indices && it !in used }

            if (matchIdx != null) {
                used.add(matchIdx)
                entry to serverGoals[matchIdx]
            } else {
                null
            }
        }
    }

    private fun matchingRawGoal(
        goal: CalculatedGoalResultDto,
        index: Int,
        rawGoals: List<ClientRawGoalDto>
    ): ClientRawGoalDto? =
        rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
            ?: rawGoals.getOrNull(index)

    private fun proposalSignature(proposal: ScenarioProposal): String {
        return proposal.entries
            .filter { it.isModified || it.isNewGoal }
            .joinToString("|") { e ->
                "${e.originalMeta?.goalIndex ?: "new"}:${e.payload.goalTypeId}:${e.payload.termMonths}:${e.payload.targetAmount?.roundToLong()}:${e.payload.desiredMonthlyIncome?.roundToLong()}:${e.payload.monthlyReplenishment?.roundToLong()}"
            }
    }

    private fun roundToStep(value: Double, step: Double): Double {
        if (step <= 0.0) return value.roundToLong().toDouble()
        return (value / step).roundToLong() * step
    }
}
