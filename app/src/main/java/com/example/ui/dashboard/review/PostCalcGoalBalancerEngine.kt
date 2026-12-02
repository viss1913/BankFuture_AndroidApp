package com.example.ui.dashboard.review

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationGoalPayload
import com.example.data.model.CalculationRequest
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientRawGoalDto
import com.example.data.model.MyPlanClientData
import com.example.ui.dashboard.GoalEditHelper
import com.example.ui.dashboard.GoalEditSubmission
import com.example.ui.dashboard.PortfolioAnalytics
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class PostCalcBalancerScenario {
    OVERLOAD,
    SURPLUS,
    IN_CORRIDOR,
    UNAVAILABLE
}

enum class PostCalcBalancerStage {
    NONE,
    DECISION,
    TUNING
}

enum class TunableGoalKind {
    PENSION,
    PASSIVE_INCOME,
    CHILD_EDUCATION,
    INVESTMENT_GROWTH,
    OTHER
}

data class TunableGoalItem(
    val goalIndex: Int,
    val goalId: Int?,
    val goalTypeId: Int,
    val goalName: String,
    val kind: TunableGoalKind,
    val isTermFixed: Boolean,
    val monthlyReplenishment: Double,
    val initialMonthlyReplenishment: Double,
    val amountValue: Long,
    val amountInputText: String,
    val initialAmountValue: Long,
    val lastRecalculatedAmountValue: Long,
    val termYears: Int,
    val termInputText: String,
    val initialTermYears: Int,
    val lastRecalculatedTermYears: Int,
    val originalTermMonths: Int,
    val basePayload: CalculationGoalPayload
) {
    val isIncomeKind: Boolean
        get() = kind == TunableGoalKind.PENSION || kind == TunableGoalKind.PASSIVE_INCOME

    val isModifiedFromInitial: Boolean
        get() = amountValue != initialAmountValue || (!isTermFixed && termYears != initialTermYears)

    val isModifiedSinceRecalc: Boolean
        get() = amountValue != lastRecalculatedAmountValue ||
            (!isTermFixed && termYears != lastRecalculatedTermYears)

    val effectiveTermMonths: Int
        get() = if (isTermFixed || termYears == initialTermYears) {
            originalTermMonths
        } else {
            (termYears.coerceIn(PostCalcGoalBalancerEngine.MIN_TERM_YEARS, PostCalcGoalBalancerEngine.MAX_TERM_YEARS)) * 12
        }
}

data class PostCalcGoalBalancerState(
    val stage: PostCalcBalancerStage = PostCalcBalancerStage.NONE,
    val entryScenario: PostCalcBalancerScenario = PostCalcBalancerScenario.IN_CORRIDOR,
    val clientFirstName: String? = null,
    val freeBeforePlan: Double = 0.0,
    val totalMonthlyPayment: Double = 0.0,
    val initialTotalMonthlyPayment: Double = totalMonthlyPayment,
    val excludedFixedMonthly: Double = 0.0,
    val hasExcludedReserveOrLife: Boolean = false,
    val loadOfFreeCashflowPct: Int = 0,
    val items: List<TunableGoalItem> = emptyList(),
    val isRecalculating: Boolean = false,
    val isCommitting: Boolean = false,
    val recalcCount: Int = 0,
    val errorMessage: String? = null
) {
    val isActive: Boolean
        get() = stage != PostCalcBalancerStage.NONE

    val hasPendingRecalc: Boolean
        get() = items.any { it.isModifiedSinceRecalc }

    val hasAnyEditsFromInitial: Boolean
        get() = items.any { it.isModifiedFromInitial }

    val currentScenario: PostCalcBalancerScenario
        get() = PostCalcGoalBalancerEngine.classifyLoadScenario(
            freeBeforePlan = freeBeforePlan,
            totalMonthlyPayment = totalMonthlyPayment
        )
}

/**
 * Pure deterministic engine for the interactive post-calculation Goal Balancing & Tuning flow.
 *
 * Strict guarantees:
 * 1. Corridor 80%–100% skips balancing completely (stage = NONE).
 * 2. > 100% triggers OVERLOAD decision; < 80% triggers SURPLUS decision.
 * 3. Финансовый резерв and Защита жизни (НСЖ) are NEVER included as editable cards,
 *    while their monthly contributions remain included in total load %.
 * 4. Each child's education goal is preserved as its own separate card with fixed term.
 * 5. Пенсия (Достойная пенсия) has fixed term; Пассивный доход & Прочие цели have editable terms.
 * 6. Cards are sorted descending by monthly contribution (heaviest burden at the top).
 * 7. Amount stepper steps: 10 000 ₽ for pension/passive income/investment replenishment,
 *    50 000 ₽ for lump-sum goals below 1 000 000 ₽, 100 000 ₽ from 1 000 000 ₽ and above.
 */
object PostCalcGoalBalancerEngine {

    const val CORRIDOR_MIN_PCT = 80
    const val CORRIDOR_MAX_PCT = 100
    const val MIN_TERM_YEARS = 1
    const val MAX_TERM_YEARS = 30
    const val STEP_INCOME_RUB = 10_000L
    const val STEP_INCOME_MEDIUM_RUB = 25_000L
    const val STEP_INCOME_HIGH_RUB = 50_000L
    const val INCOME_MEDIUM_THRESHOLD_RUB = 200_000L
    const val INCOME_HIGH_THRESHOLD_RUB = 500_000L

    const val STEP_SMALL_GOAL_RUB = 50_000L
    const val STEP_LARGE_GOAL_RUB = 100_000L
    const val STEP_MID_HIGH_GOAL_RUB = 250_000L
    const val STEP_VERY_LARGE_GOAL_RUB = 500_000L
    const val STEP_MEGA_GOAL_RUB = 1_000_000L

    const val LARGE_GOAL_THRESHOLD_RUB = 1_000_000L
    const val MID_HIGH_GOAL_THRESHOLD_RUB = 3_000_000L
    const val VERY_LARGE_GOAL_THRESHOLD_RUB = 5_000_000L
    const val MEGA_GOAL_THRESHOLD_RUB = 15_000_000L

    const val MIN_INCOME_AMOUNT_RUB = 10_000L
    const val MIN_LUMP_SUM_AMOUNT_RUB = 50_000L
    const val MAX_GOAL_AMOUNT_RUB = 500_000_000L

    fun classifyLoadScenario(
        freeBeforePlan: Double?,
        totalMonthlyPayment: Double
    ): PostCalcBalancerScenario {
        if (freeBeforePlan == null) return PostCalcBalancerScenario.UNAVAILABLE
        if (freeBeforePlan <= 0.0) {
            return if (totalMonthlyPayment > 0.0) {
                PostCalcBalancerScenario.OVERLOAD
            } else {
                PostCalcBalancerScenario.UNAVAILABLE
            }
        }
        val loadPct = computeLoadPct(freeBeforePlan, totalMonthlyPayment)
        return when {
            totalMonthlyPayment > freeBeforePlan + 1.0 || loadPct > CORRIDOR_MAX_PCT ->
                PostCalcBalancerScenario.OVERLOAD
            loadPct < CORRIDOR_MIN_PCT ->
                PostCalcBalancerScenario.SURPLUS
            else ->
                PostCalcBalancerScenario.IN_CORRIDOR
        }
    }

    fun computeLoadPct(freeBeforePlan: Double, totalMonthlyPayment: Double): Int {
        if (freeBeforePlan <= 0.0) {
            return if (totalMonthlyPayment > 0.0) 999 else 0
        }
        return ((totalMonthlyPayment / freeBeforePlan) * 100.0).roundToInt().coerceIn(0, 999)
    }

    fun buildInitialState(
        dashboard: ClientDashboardData,
        calculation: CalculationResponse?,
        overview: PlanMonthlyOverview
    ): PostCalcGoalBalancerState {
        val goals = calculation?.goals.orEmpty()
        if (goals.isEmpty()) return PostCalcGoalBalancerState(stage = PostCalcBalancerStage.NONE)

        val freeBeforePlan = overview.freeBeforePlan
        val totalMonthly = overview.totalMonthlyPayment.coerceAtLeast(0.0)
        val scenario = classifyLoadScenario(freeBeforePlan, totalMonthly)

        if (scenario != PostCalcBalancerScenario.OVERLOAD &&
            scenario != PostCalcBalancerScenario.SURPLUS
        ) {
            return PostCalcGoalBalancerState(
                stage = PostCalcBalancerStage.NONE,
                entryScenario = scenario
            )
        }

        val rawGoals = dashboard.rawGoals
        var excludedFixedMonthly = 0.0
        var hasExcludedReserveOrLife = false

        val tunableItems = buildList {
            goals.forEachIndexed { idx, goal ->
                val raw = matchingRawGoal(goal, idx, rawGoals)
                val typeId = GoalEditHelper.resolveGoalTypeId(goal, raw)
                val isReserve = GoalEditHelper.isReserveGoal(typeId, goal.goalType)
                val isLife = GoalEditHelper.isLifeGoal(typeId, goal.goalType)
                val monthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal).coerceAtLeast(0.0)

                if (isReserve || isLife) {
                    excludedFixedMonthly += monthly
                    hasExcludedReserveOrLife = true
                    return@forEachIndexed
                }

                val basePayload = GoalEditHelper.buildPayloadFromExistingGoal(goal, raw, dashboard)
                val isPension = PortfolioAnalytics.isPensionGoal(goal) || typeId == 1
                val isPassive = !isPension && (PortfolioAnalytics.isPassiveIncomeGoal(goal) || typeId == 2)
                val isInvest = !isPension && !isPassive && GoalEditHelper.isInvestmentGrowthGoal(typeId, goal.goalType)
                val isEducation = !isPension && !isPassive && !isInvest && PortfolioAnalytics.isEducationGoal(goal)

                val kind = when {
                    isPension -> TunableGoalKind.PENSION
                    isPassive -> TunableGoalKind.PASSIVE_INCOME
                    isEducation -> TunableGoalKind.CHILD_EDUCATION
                    isInvest -> TunableGoalKind.INVESTMENT_GROWTH
                    else -> TunableGoalKind.OTHER
                }

                val isTermFixed = kind == TunableGoalKind.PENSION || kind == TunableGoalKind.CHILD_EDUCATION

                val rawAmount = when (kind) {
                    TunableGoalKind.PENSION,
                    TunableGoalKind.PASSIVE_INCOME -> basePayload.desiredMonthlyIncome
                        ?: basePayload.targetAmount
                        ?: PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(goal)
                        ?: 50_000.0
                    TunableGoalKind.INVESTMENT_GROWTH -> monthly.takeIf { it > 0.0 }
                        ?: basePayload.monthlyReplenishment
                        ?: 10_000.0
                    TunableGoalKind.CHILD_EDUCATION,
                    TunableGoalKind.OTHER -> basePayload.targetAmount
                        ?: PortfolioAnalytics.effectiveGoalCostInitial(goal)
                        ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal).takeIf { it > 0.0 }
                        ?: 500_000.0
                }
                val minAmount = minAmountFor(kind)
                val roundedAmount = rawAmount.roundToLong().coerceIn(minAmount, MAX_GOAL_AMOUNT_RUB)

                val originalMonths = basePayload.termMonths.coerceIn(12, MAX_TERM_YEARS * 12)
                val years = (originalMonths / 12.0).roundToInt().coerceIn(MIN_TERM_YEARS, MAX_TERM_YEARS)
                val goalName = goal.goalName?.takeIf { it.isNotBlank() } ?: raw?.name ?: basePayload.name

                add(
                    TunableGoalItem(
                        goalIndex = idx,
                        goalId = goal.goalId ?: raw?.id,
                        goalTypeId = typeId,
                        goalName = goalName,
                        kind = kind,
                        isTermFixed = isTermFixed,
                        monthlyReplenishment = monthly,
                        initialMonthlyReplenishment = monthly,
                        amountValue = roundedAmount,
                        amountInputText = roundedAmount.toString(),
                        initialAmountValue = roundedAmount,
                        lastRecalculatedAmountValue = roundedAmount,
                        termYears = years,
                        termInputText = years.toString(),
                        initialTermYears = years,
                        lastRecalculatedTermYears = years,
                        originalTermMonths = originalMonths,
                        basePayload = basePayload
                    )
                )
            }
        }.sortedWith(
            compareByDescending<TunableGoalItem> { it.monthlyReplenishment }
                .thenBy { it.goalIndex }
        )

        if (tunableItems.isEmpty()) {
            return PostCalcGoalBalancerState(
                stage = PostCalcBalancerStage.NONE,
                entryScenario = scenario
            )
        }

        val effectiveFree = freeBeforePlan ?: 0.0
        val effectiveTotal = (tunableItems.sumOf { it.monthlyReplenishment } + excludedFixedMonthly)
            .takeIf { it > 0.0 } ?: totalMonthly
        val loadPct = computeLoadPct(effectiveFree, effectiveTotal)

        return PostCalcGoalBalancerState(
            stage = PostCalcBalancerStage.TUNING,
            entryScenario = scenario,
            clientFirstName = dashboard.greetingFirstName,
            freeBeforePlan = effectiveFree,
            totalMonthlyPayment = effectiveTotal,
            initialTotalMonthlyPayment = effectiveTotal,
            excludedFixedMonthly = excludedFixedMonthly,
            hasExcludedReserveOrLife = hasExcludedReserveOrLife,
            loadOfFreeCashflowPct = loadPct,
            items = tunableItems
        )
    }

    fun minAmountFor(kind: TunableGoalKind): Long = when (kind) {
        TunableGoalKind.PENSION,
        TunableGoalKind.PASSIVE_INCOME,
        TunableGoalKind.INVESTMENT_GROWTH -> MIN_INCOME_AMOUNT_RUB
        TunableGoalKind.CHILD_EDUCATION,
        TunableGoalKind.OTHER -> MIN_LUMP_SUM_AMOUNT_RUB
    }

    /**
     * Dynamic scale-aware step sizing:
     * - Monthly income / replenishment:
     *   - < 200 000 ₽: 10 000 ₽
     *   - 200 000 .. < 500 000 ₽: 25 000 ₽
     *   - >= 500 000 ₽: 50 000 ₽
     * - Lump-sum goals:
     *   - < 1 000 000 ₽: 50 000 ₽
     *   - 1 000 000 .. < 3 000 000 ₽: 100 000 ₽
     *   - 3 000 000 .. < 5 000 000 ₽: 250 000 ₽
     *   - 5 000 000 .. < 15 000 000 ₽: 500 000 ₽
     *   - >= 15 000 000 ₽: 1 000 000 ₽
     * At exact tier boundaries, decrement uses the lower tier step so `+` and `-` stay symmetric.
     */
    fun amountStepFor(kind: TunableGoalKind, currentAmount: Long, isIncrement: Boolean): Long {
        fun below(threshold: Long): Boolean = if (isIncrement) currentAmount < threshold else currentAmount <= threshold
        return when (kind) {
            TunableGoalKind.PENSION,
            TunableGoalKind.PASSIVE_INCOME,
            TunableGoalKind.INVESTMENT_GROWTH -> when {
                below(INCOME_MEDIUM_THRESHOLD_RUB) -> STEP_INCOME_RUB
                below(INCOME_HIGH_THRESHOLD_RUB) -> STEP_INCOME_MEDIUM_RUB
                else -> STEP_INCOME_HIGH_RUB
            }
            TunableGoalKind.CHILD_EDUCATION,
            TunableGoalKind.OTHER -> when {
                below(LARGE_GOAL_THRESHOLD_RUB) -> STEP_SMALL_GOAL_RUB
                below(MID_HIGH_GOAL_THRESHOLD_RUB) -> STEP_LARGE_GOAL_RUB
                below(VERY_LARGE_GOAL_THRESHOLD_RUB) -> STEP_MID_HIGH_GOAL_RUB
                below(MEGA_GOAL_THRESHOLD_RUB) -> STEP_VERY_LARGE_GOAL_RUB
                else -> STEP_MEGA_GOAL_RUB
            }
        }
    }

    fun stepAmount(item: TunableGoalItem, direction: Int): TunableGoalItem {
        if (direction == 0) return item
        val isIncrement = direction > 0
        val step = amountStepFor(item.kind, item.amountValue, isIncrement)
        val minVal = minAmountFor(item.kind)
        val next = if (isIncrement) {
            (item.amountValue + step).coerceAtMost(MAX_GOAL_AMOUNT_RUB)
        } else {
            (item.amountValue - step).coerceAtLeast(minVal)
        }
        return item.copy(
            amountValue = next,
            amountInputText = next.toString()
        )
    }

    fun updateAmountInput(item: TunableGoalItem, rawInput: String): TunableGoalItem {
        val digits = rawInput.filter { it.isDigit() }.take(9)
        val parsed = digits.toLongOrNull()
        val effectiveAmount = when {
            parsed == null -> minAmountFor(item.kind)
            else -> parsed.coerceIn(minAmountFor(item.kind), MAX_GOAL_AMOUNT_RUB)
        }
        return item.copy(
            amountValue = effectiveAmount,
            amountInputText = digits
        )
    }

    fun stepTermYears(item: TunableGoalItem, deltaYears: Int): TunableGoalItem {
        if (item.isTermFixed || deltaYears == 0) return item
        val next = (item.termYears + deltaYears).coerceIn(MIN_TERM_YEARS, MAX_TERM_YEARS)
        return item.copy(
            termYears = next,
            termInputText = next.toString()
        )
    }

    fun updateTermInput(item: TunableGoalItem, rawInput: String): TunableGoalItem {
        if (item.isTermFixed) return item
        val digits = rawInput.filter { it.isDigit() }.take(2)
        val parsed = digits.toIntOrNull()
        val effectiveYears = parsed?.coerceIn(MIN_TERM_YEARS, MAX_TERM_YEARS) ?: item.termYears
        return item.copy(
            termYears = effectiveYears,
            termInputText = digits
        )
    }

    fun buildUpdatedPayloadForItem(item: TunableGoalItem): CalculationGoalPayload {
        val termMonths = item.effectiveTermMonths
        val amountDouble = item.amountValue.toDouble()
        return when (item.kind) {
            TunableGoalKind.PENSION,
            TunableGoalKind.PASSIVE_INCOME -> item.basePayload.copy(
                termMonths = termMonths,
                desiredMonthlyIncome = amountDouble,
                targetAmount = amountDouble,
                monthlyReplenishment = null
            )
            TunableGoalKind.INVESTMENT_GROWTH -> item.basePayload.copy(
                termMonths = termMonths,
                monthlyReplenishment = amountDouble
            )
            TunableGoalKind.CHILD_EDUCATION,
            TunableGoalKind.OTHER -> item.basePayload.copy(
                termMonths = termMonths,
                targetAmount = amountDouble,
                monthlyReplenishment = null
            )
        }
    }

    fun buildGoalEditSubmission(item: TunableGoalItem): GoalEditSubmission {
        val payload = buildUpdatedPayloadForItem(item)
        return GoalEditSubmission(
            goalIndex = item.goalIndex,
            goalId = item.goalId,
            goalTypeId = item.goalTypeId,
            name = payload.name,
            initialCapital = payload.initialCapital,
            targetAmount = payload.targetAmount,
            desiredMonthlyIncome = payload.desiredMonthlyIncome,
            termMonths = payload.termMonths,
            monthlyReplenishment = payload.monthlyReplenishment,
            monthlyReplenishmentManuallyEdited = item.kind == TunableGoalKind.INVESTMENT_GROWTH,
            riskProfile = payload.riskProfile,
            riskProfileExtended = payload.riskProfileExtended
        )
    }

    /**
     * Builds stateless preview request WITHOUT LIFE/НСЖ goals (matching server contract).
     * Returns pair of (ordered goalIndex list matching request.goals, CalculationRequest).
     */
    fun buildStatelessRecalcRequest(
        dashboard: ClientDashboardData,
        calculation: CalculationResponse,
        items: List<TunableGoalItem>
    ): Pair<List<Int>, CalculationRequest> {
        val itemByIndex = items.associateBy { it.goalIndex }
        val rawGoals = dashboard.rawGoals
        val includedIndices = mutableListOf<Int>()
        val payloads = mutableListOf<CalculationGoalPayload>()

        calculation.goals.forEachIndexed { idx, goal ->
            val raw = matchingRawGoal(goal, idx, rawGoals)
            val typeId = GoalEditHelper.resolveGoalTypeId(goal, raw)
            if (GoalEditHelper.isLifeGoal(typeId, goal.goalType)) {
                return@forEachIndexed
            }
            val item = itemByIndex[idx]
            val payload = if (item != null) {
                buildUpdatedPayloadForItem(item)
            } else {
                GoalEditHelper.buildPayloadFromExistingGoal(goal, raw, dashboard)
            }
            includedIndices.add(idx)
            payloads.add(payload)
        }

        val totalInitialSum = payloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        val clientData = MyPlanClientData(
            birthDate = dashboard.birthDate,
            sex = dashboard.gender,
            fio = null,
            phone = null,
            email = null,
            avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
            totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 } ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
        )

        return includedIndices to CalculationRequest(goals = payloads, client = clientData)
    }

    /**
     * Builds full calculation request including all goals (Reserve + Life + Tuned goals) for final commit fallback.
     */
    fun buildFullCommitRequest(
        dashboard: ClientDashboardData,
        calculation: CalculationResponse,
        items: List<TunableGoalItem>
    ): CalculationRequest {
        val itemByIndex = items.associateBy { it.goalIndex }
        val rawGoals = dashboard.rawGoals
        val payloads = calculation.goals.mapIndexed { idx, goal ->
            val raw = matchingRawGoal(goal, idx, rawGoals)
            val item = itemByIndex[idx]
            if (item != null) {
                buildUpdatedPayloadForItem(item)
            } else {
                GoalEditHelper.buildPayloadFromExistingGoal(goal, raw, dashboard)
            }
        }
        val totalInitialSum = payloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        val clientData = MyPlanClientData(
            birthDate = dashboard.birthDate,
            sex = dashboard.gender,
            fio = null,
            phone = null,
            email = null,
            avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
            totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 } ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
        )
        return CalculationRequest(goals = payloads, client = clientData)
    }

    /**
     * Applies server (or local preview) recalculated response back onto [PostCalcGoalBalancerState],
     * refreshing each tunable card's monthly contribution, total load %, and descending order.
     */
    fun applyRecalculatedResponse(
        state: PostCalcGoalBalancerState,
        requestGoalIndices: List<Int>,
        recalculatedResponse: CalculationResponse,
        excludedLifeMonthlyOnly: Double? = null
    ): PostCalcGoalBalancerState {
        val respGoals = recalculatedResponse.goals
        if (respGoals.isEmpty()) {
            return state.copy(
                isRecalculating = false,
                errorMessage = "Не удалось получить пересчитанные суммы по целям"
            )
        }

        val dtoByOriginalGoalIndex = mutableMapOf<Int, CalculatedGoalResultDto>()
        if (requestGoalIndices.size == respGoals.size) {
            requestGoalIndices.forEachIndexed { reqPos, origIdx ->
                dtoByOriginalGoalIndex[origIdx] = respGoals[reqPos]
            }
        } else {
            val used = mutableSetOf<Int>()
            state.items.forEach { item ->
                val matchIdx = respGoals.indices.firstOrNull { sIdx ->
                    sIdx !in used &&
                        GoalEditHelper.resolveGoalTypeId(respGoals[sIdx]) == item.goalTypeId &&
                        respGoals[sIdx].goalName.equals(item.goalName, ignoreCase = true)
                } ?: respGoals.indices.firstOrNull { sIdx ->
                    sIdx !in used && GoalEditHelper.resolveGoalTypeId(respGoals[sIdx]) == item.goalTypeId
                }
                if (matchIdx != null) {
                    used.add(matchIdx)
                    dtoByOriginalGoalIndex[item.goalIndex] = respGoals[matchIdx]
                }
            }
        }

        val updatedItems = state.items.map { item ->
            val dto = dtoByOriginalGoalIndex[item.goalIndex]
            val nextMonthly = dto?.let { PortfolioAnalytics.effectiveMonthlyReplenishment(it).coerceAtLeast(0.0) }
                ?: item.monthlyReplenishment
            item.copy(
                monthlyReplenishment = nextMonthly,
                amountInputText = item.amountInputText.ifBlank { item.amountValue.toString() },
                termInputText = item.termInputText.ifBlank { item.termYears.toString() },
                lastRecalculatedAmountValue = item.amountValue,
                lastRecalculatedTermYears = item.termYears
            )
        }.sortedWith(
            compareByDescending<TunableGoalItem> { it.initialMonthlyReplenishment }
                .thenBy { it.goalIndex }
        )

        val fixedExtra = if (excludedLifeMonthlyOnly != null) {
            // Stateless response contains Reserve + Tunable goals, so sum all non-life goals + excluded LIFE
            val respSum = respGoals.sumOf { PortfolioAnalytics.effectiveMonthlyReplenishment(it).coerceAtLeast(0.0) }
            respSum + excludedLifeMonthlyOnly
        } else {
            updatedItems.sumOf { it.monthlyReplenishment } + state.excludedFixedMonthly
        }

        val nextTotal = fixedExtra.roundToLong().toDouble()
        val nextLoadPct = computeLoadPct(state.freeBeforePlan, nextTotal)

        return state.copy(
            items = updatedItems,
            totalMonthlyPayment = nextTotal,
            loadOfFreeCashflowPct = nextLoadPct,
            isRecalculating = false,
            recalcCount = state.recalcCount + 1,
            errorMessage = null
        )
    }

    private fun matchingRawGoal(
        goal: CalculatedGoalResultDto,
        index: Int,
        rawGoals: List<ClientRawGoalDto>
    ): ClientRawGoalDto? =
        rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
            ?: rawGoals.getOrNull(index)
}
