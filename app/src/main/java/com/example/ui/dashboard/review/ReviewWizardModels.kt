package com.example.ui.dashboard.review

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PortfolioAnalytics
import kotlin.math.pow
import kotlin.math.roundToLong

enum class ReviewWizardStep(val analyticsKey: String, val shortTitle: String) {
    INTRO("intro", "Обзор"),
    RESERVE("reserve", "Резерв"),
    LIFE("life", "Защита семьи"),
    PENSION("pension", "Пенсия"),
    MAIN_GOAL("main_goal", "Цель"),
    FINAL("final", "Итоги"),
    ACTION_STEPS("action_steps", "Шаги")
}

enum class PartnerProvider(val code: String, val displayName: String) {
    DEPOSIT("deposit", "Вклады и счета"),
    FINAM("finam", "Финам"),
    SBER_LIFE("sber_life", "СберСтрахование жизни"),
    NPF("npf", "НПФ • ПДС")
}

enum class ReserveInstrumentChoice {
    DEPOSIT,
    MONEY_MARKET_FINAM
}

data class PartnerProductOffer(
    val id: String,
    val provider: PartnerProvider,
    val step: ReviewWizardStep,
    val title: String,
    val subtitle: String,
    val highlightBadge: String,
    val amount: Double,
    val isMonthlyAmount: Boolean,
    val secondaryBenefit: String? = null,
    val ctaLabel: String = "Оформить"
)

data class GoalTuningDraft(
    val goalIndex: Int,
    val goalId: Int?,
    val goalTypeId: Int,
    val step: ReviewWizardStep,
    val goalName: String,
    val initialCapital: Double,
    val monthlyReplenishment: Double,
    val termMonths: Int,
    val riskProfile: String,
    val targetAmountInitial: Double,
    val originalInitialCapital: Double,
    val originalMonthlyReplenishment: Double,
    val originalTermMonths: Int,
    val originalRiskProfile: String,
    val baseYieldPercent: Double,
    val baseProjectedCapital: Double,
    val baseInsuranceLimit: Double,
    val baseTaxBenefit: Double,
    val baseCofinancing: Double,
    val hasExplicitInstruments: Boolean = false,
    val hasPdsInstrument: Boolean = false,
    val hasIisInstrument: Boolean = false,
    val hasNsjInstrument: Boolean = false,
    val reserveChoice: ReserveInstrumentChoice = ReserveInstrumentChoice.DEPOSIT,
    val modified: Boolean = false
) {
    val projectedCapital: Double
        get() = ReviewWizardCalculator.computeProjectedCapital(this)

    val effectiveYieldPercent: Double
        get() = ReviewWizardCalculator.effectiveYieldForRisk(this)

    val computedInsuranceLimit: Double
        get() = ReviewWizardCalculator.computeInsuranceLimit(this)

    val computedTaxBenefit: Double
        get() = ReviewWizardCalculator.computeTaxBenefit(this)

    val computedPdsCofinancing: Double
        get() = ReviewWizardCalculator.computePdsCofinancingTotal(this)

    val computedPdsCofinancingAnnual: Double
        get() = ReviewWizardCalculator.computePdsCofinancingAnnual(this)

    val computedIisAnnualDeduction: Double
        get() = ReviewWizardCalculator.computeIisAnnualDeduction(this)
}

data class PresentationGoalStep(
    val id: String,
    val goalIndex: Int,
    val stepKind: ReviewWizardStep,
    val draft: GoalTuningDraft,
    val shortLabel: String,
    val desiredMonthlyIncomeInitial: Double? = null,
    val desiredMonthlyIncomeWithInflation: Double? = null,
    val inflationRatePercent: Double? = null,
    val payoutYieldPercent: Double? = null,
    val statePensionMonthlyToday: Double? = null,
    val statePensionMonthlyFuture: Double? = null,
    val pensionGapToday: Double? = null,
    val pensionGapFuture: Double? = null
)

data class ReviewWizardState(
    val isActive: Boolean = false,
    val currentStep: ReviewWizardStep = ReviewWizardStep.INTRO,
    val activePyramidSteps: List<ReviewWizardStep> = emptyList(),
    val draftsByStep: Map<ReviewWizardStep, GoalTuningDraft> = emptyMap(),
    val presentationGoals: List<PresentationGoalStep> = emptyList(),
    val currentGoalStepIndex: Int = -1,
    val selectedProductIds: Set<String> = emptySet(),
    val isSyncingBackend: Boolean = false,
    val syncNotice: String? = null,
    val checkoutOffer: PartnerProductOffer? = null,
    val submittedCheckoutIds: Set<String> = emptySet(),
    val budgetBalancer: BudgetBalancerUiState = BudgetBalancerUiState(),
    val postCalcBalancer: PostCalcGoalBalancerState = PostCalcGoalBalancerState(),
    val autofollowStrategies: List<ReportHtmlAutofollowStrategy> = emptyList(),
    val isLoadingAutofollowHtml: Boolean = false,
    val autofollowHtmlLoaded: Boolean = false
) {
    val stepIndexInPyramid: Int
        get() = if (presentationGoals.isNotEmpty()) {
            currentGoalStepIndex.takeIf { it in presentationGoals.indices } ?: -1
        } else {
            activePyramidSteps.indexOf(currentStep)
        }

    val currentPresentationGoal: PresentationGoalStep?
        get() = presentationGoals.getOrNull(currentGoalStepIndex)

    val totalGoalSteps: Int
        get() = if (presentationGoals.isNotEmpty()) presentationGoals.size else activePyramidSteps.size

    val currentFlowKey: String
        get() = when (currentStep) {
            ReviewWizardStep.INTRO -> "intro"
            ReviewWizardStep.FINAL -> "final"
            ReviewWizardStep.ACTION_STEPS -> "action_steps"
            else -> currentPresentationGoal?.id ?: currentStep.analyticsKey
        }

    val orderedFlow: List<ReviewWizardStep>
        get() = buildList {
            add(ReviewWizardStep.INTRO)
            addAll(activePyramidSteps)
            add(ReviewWizardStep.FINAL)
            add(ReviewWizardStep.ACTION_STEPS)
        }

    fun nextStepOrNull(): ReviewWizardStep? {
        if (presentationGoals.isNotEmpty()) {
            return when {
                currentStep == ReviewWizardStep.INTRO ->
                    presentationGoals.firstOrNull()?.stepKind ?: ReviewWizardStep.FINAL
                currentStep == ReviewWizardStep.FINAL -> ReviewWizardStep.ACTION_STEPS
                currentStep == ReviewWizardStep.ACTION_STEPS -> null
                currentGoalStepIndex in 0 until presentationGoals.lastIndex ->
                    presentationGoals[currentGoalStepIndex + 1].stepKind
                else -> ReviewWizardStep.FINAL
            }
        }
        val flow = orderedFlow
        val idx = flow.indexOf(currentStep)
        return if (idx in 0 until flow.lastIndex) flow[idx + 1] else null
    }

    fun previousStepOrNull(): ReviewWizardStep? {
        if (presentationGoals.isNotEmpty()) {
            return when {
                currentStep == ReviewWizardStep.INTRO -> null
                currentStep == ReviewWizardStep.ACTION_STEPS -> ReviewWizardStep.FINAL
                currentStep == ReviewWizardStep.FINAL ->
                    presentationGoals.lastOrNull()?.stepKind ?: ReviewWizardStep.INTRO
                currentGoalStepIndex > 0 ->
                    presentationGoals[currentGoalStepIndex - 1].stepKind
                else -> ReviewWizardStep.INTRO
            }
        }
        val flow = orderedFlow
        val idx = flow.indexOf(currentStep)
        return if (idx > 0) flow[idx - 1] else null
    }

    fun nextGoalStepLabel(): String? {
        if (presentationGoals.isNotEmpty()) {
            return when {
                currentStep == ReviewWizardStep.INTRO -> presentationGoals.firstOrNull()?.shortLabel
                currentStep == ReviewWizardStep.FINAL -> "Конкретные шаги"
                currentStep == ReviewWizardStep.ACTION_STEPS -> null
                currentGoalStepIndex in 0 until presentationGoals.lastIndex ->
                    presentationGoals[currentGoalStepIndex + 1].shortLabel
                else -> "Итоговая шпаргалка"
            }
        }
        return when (nextStepOrNull()) {
            ReviewWizardStep.RESERVE -> "Финрезерв"
            ReviewWizardStep.LIFE -> "Защита семьи"
            ReviewWizardStep.PENSION -> "Пенсия и доход"
            ReviewWizardStep.MAIN_GOAL -> draftsByStep[ReviewWizardStep.MAIN_GOAL]?.goalName ?: "Главная цель"
            ReviewWizardStep.FINAL -> "Итоговая шпаргалка"
            ReviewWizardStep.ACTION_STEPS -> "Конкретные шаги"
            else -> null
        }
    }

    fun startPresentation(): ReviewWizardState {
        if (presentationGoals.isEmpty()) {
            val firstStep = activePyramidSteps.firstOrNull() ?: ReviewWizardStep.FINAL
            return copy(isActive = true, currentStep = firstStep, syncNotice = null)
        }
        return copy(
            isActive = true,
            currentStep = presentationGoals.first().stepKind,
            currentGoalStepIndex = 0,
            syncNotice = null
        )
    }

    fun advanceToNext(): ReviewWizardState? {
        if (presentationGoals.isEmpty()) {
            val next = nextStepOrNull() ?: return null
            return copy(currentStep = next)
        }
        return when {
            currentStep == ReviewWizardStep.INTRO -> startPresentation()
            currentStep == ReviewWizardStep.FINAL -> copy(
                currentStep = ReviewWizardStep.ACTION_STEPS,
                currentGoalStepIndex = presentationGoals.size + 1
            )
            currentStep == ReviewWizardStep.ACTION_STEPS -> null
            currentGoalStepIndex in 0 until presentationGoals.lastIndex -> {
                val nextIdx = currentGoalStepIndex + 1
                copy(
                    currentStep = presentationGoals[nextIdx].stepKind,
                    currentGoalStepIndex = nextIdx
                )
            }
            else -> copy(
                currentStep = ReviewWizardStep.FINAL,
                currentGoalStepIndex = presentationGoals.size
            )
        }
    }

    fun stepBack(): ReviewWizardState? {
        if (presentationGoals.isEmpty()) {
            val prev = previousStepOrNull() ?: return null
            return copy(currentStep = prev, syncNotice = null)
        }
        return when {
            currentStep == ReviewWizardStep.INTRO -> null
            currentStep == ReviewWizardStep.ACTION_STEPS -> copy(
                currentStep = ReviewWizardStep.FINAL,
                currentGoalStepIndex = presentationGoals.size,
                syncNotice = null
            )
            currentStep == ReviewWizardStep.FINAL -> {
                val lastIdx = presentationGoals.lastIndex
                if (lastIdx >= 0) {
                    copy(
                        currentStep = presentationGoals[lastIdx].stepKind,
                        currentGoalStepIndex = lastIdx,
                        syncNotice = null
                    )
                } else {
                    copy(
                        currentStep = ReviewWizardStep.INTRO,
                        currentGoalStepIndex = -1,
                        syncNotice = null
                    )
                }
            }
            currentGoalStepIndex > 0 -> {
                val prevIdx = currentGoalStepIndex - 1
                copy(
                    currentStep = presentationGoals[prevIdx].stepKind,
                    currentGoalStepIndex = prevIdx,
                    syncNotice = null
                )
            }
            else -> copy(
                currentStep = ReviewWizardStep.INTRO,
                currentGoalStepIndex = -1,
                syncNotice = null
            )
        }
    }
}

object ReviewWizardCalculator {

    fun buildInitialState(
        dashboard: ClientDashboardData,
        calculation: CalculationResponse?,
        autoOpen: Boolean
    ): ReviewWizardState {
        val goals = calculation?.goals.orEmpty()
        if (goals.isEmpty()) {
            return ReviewWizardState(isActive = false)
        }

        val drafts = linkedMapOf<ReviewWizardStep, GoalTuningDraft>()
        val usedIndices = mutableSetOf<Int>()

        fun pickFirst(predicate: (CalculatedGoalResultDto) -> Boolean): Pair<Int, CalculatedGoalResultDto>? {
            goals.forEachIndexed { idx, g ->
                if (idx !in usedIndices && predicate(g)) {
                    usedIndices.add(idx)
                    return idx to g
                }
            }
            return null
        }

        pickFirst(PortfolioAnalytics::isReserveGoal)?.let { (idx, g) ->
            drafts[ReviewWizardStep.RESERVE] = createDraft(idx, g, ReviewWizardStep.RESERVE)
        }
        pickFirst(PortfolioAnalytics::isLifeGoal)?.let { (idx, g) ->
            drafts[ReviewWizardStep.LIFE] = createDraft(idx, g, ReviewWizardStep.LIFE)
        }
        pickFirst { PortfolioAnalytics.isPensionGoal(it) || PortfolioAnalytics.isPassiveIncomeGoal(it) }
            ?.let { (idx, g) ->
                drafts[ReviewWizardStep.PENSION] = createDraft(idx, g, ReviewWizardStep.PENSION)
            }
        pickFirst { g ->
            !PortfolioAnalytics.isReserveGoal(g) &&
                !PortfolioAnalytics.isLifeGoal(g) &&
                !PortfolioAnalytics.isPensionGoal(g) &&
                !PortfolioAnalytics.isPassiveIncomeGoal(g)
        }?.let { (idx, g) ->
            drafts[ReviewWizardStep.MAIN_GOAL] = createDraft(idx, g, ReviewWizardStep.MAIN_GOAL)
        }

        // Build complete ordered presentation list covering EVERY client goal (never dropping a 2nd goal like "Ремонт")
        val allGoalSteps = buildList {
            val reserveGoals = goals.mapIndexedNotNull { idx, g ->
                if (PortfolioAnalytics.isReserveGoal(g)) idx to g else null
            }
            val lifeGoals = goals.mapIndexedNotNull { idx, g ->
                if (!PortfolioAnalytics.isReserveGoal(g) && PortfolioAnalytics.isLifeGoal(g)) idx to g else null
            }
            val pensionGoals = goals.mapIndexedNotNull { idx, g ->
                if (!PortfolioAnalytics.isReserveGoal(g) &&
                    !PortfolioAnalytics.isLifeGoal(g) &&
                    (PortfolioAnalytics.isPensionGoal(g) || PortfolioAnalytics.isPassiveIncomeGoal(g))
                ) idx to g else null
            }.sortedBy { (_, g) ->
                // Strict order: Пенсия first, then Пассивный доход
                if (PortfolioAnalytics.isPensionGoal(g)) 0 else 1
            }
            val educationGoals = goals.mapIndexedNotNull { idx, g ->
                if (PortfolioAnalytics.isEducationGoal(g)) idx to g else null
            }.sortedBy { (_, g) ->
                g.termMonths ?: g.summary?.targetMonths ?: Int.MAX_VALUE
            }
            val otherGoals = goals.mapIndexedNotNull { idx, g ->
                if (!PortfolioAnalytics.isReserveGoal(g) &&
                    !PortfolioAnalytics.isLifeGoal(g) &&
                    !PortfolioAnalytics.isPensionGoal(g) &&
                    !PortfolioAnalytics.isPassiveIncomeGoal(g) &&
                    !PortfolioAnalytics.isEducationGoal(g)
                ) idx to g else null
            }.sortedBy { (_, g) ->
                // Closest target dates (typically highest monthly burden) presented first
                g.termMonths ?: g.summary?.targetMonths ?: Int.MAX_VALUE
            }

            fun appendStep(idx: Int, g: CalculatedGoalResultDto, kind: ReviewWizardStep) {
                val draft = createDraft(idx, g, kind)
                val shortLabel = buildSmartShortLabel(draft.goalName, kind, g)
                val desiredInit = g.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
                    ?: g.summary?.desiredMonthlyIncome
                    ?: if (kind == ReviewWizardStep.PENSION) PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(g) else null
                val desiredFuture = PortfolioAnalytics.effectiveDesiredMonthlyIncomeFuture(g)
                val inflRate = g.summary?.inflationRate ?: g.financials?.inflationAnnualPercent
                val payoutYield = g.summary?.payoutYieldPercent
                    ?: g.passiveIncomeCalculation?.yieldPercent
                add(
                    PresentationGoalStep(
                        id = "goal_${idx}_${kind.analyticsKey}",
                        goalIndex = idx,
                        stepKind = kind,
                        draft = draft,
                        shortLabel = shortLabel,
                        desiredMonthlyIncomeInitial = desiredInit?.takeIf { it > 0.0 },
                        desiredMonthlyIncomeWithInflation = desiredFuture?.takeIf { it > 0.0 },
                        inflationRatePercent = inflRate?.takeIf { it > 0.0 },
                        payoutYieldPercent = payoutYield?.takeIf { it > 0.0 },
                        statePensionMonthlyToday = g.summary?.statePensionMonthlyToday?.takeIf { it > 0.0 },
                        statePensionMonthlyFuture = g.summary?.statePensionMonthlyFuture?.takeIf { it > 0.0 },
                        pensionGapToday = g.summary?.pensionGapToday?.takeIf { it > 0.0 },
                        pensionGapFuture = g.summary?.pensionGapFuture?.takeIf { it > 0.0 }
                    )
                )
            }

            // Strict presentation order: 1. Резерв, 2. Защита жизни, 3. Пенсия, 4. Образование детей, 5. Прочие цели
            reserveGoals.forEach { (idx, g) -> appendStep(idx, g, ReviewWizardStep.RESERVE) }
            lifeGoals.forEach { (idx, g) -> appendStep(idx, g, ReviewWizardStep.LIFE) }
            pensionGoals.forEach { (idx, g) -> appendStep(idx, g, ReviewWizardStep.PENSION) }
            educationGoals.forEach { (idx, g) -> appendStep(idx, g, ReviewWizardStep.MAIN_GOAL) }
            otherGoals.forEach { (idx, g) -> appendStep(idx, g, ReviewWizardStep.MAIN_GOAL) }
        }

        // If client had only a single passive/pension goal and no other main goal, keep pyramid clean
        val activeSteps = listOf(
            ReviewWizardStep.RESERVE,
            ReviewWizardStep.LIFE,
            ReviewWizardStep.PENSION,
            ReviewWizardStep.MAIN_GOAL
        ).filter { drafts.containsKey(it) }

        val defaultSelectedProducts = buildDefaultSelectedProducts(drafts)

        return ReviewWizardState(
            isActive = autoOpen && (allGoalSteps.isNotEmpty() || activeSteps.isNotEmpty()),
            currentStep = ReviewWizardStep.INTRO,
            activePyramidSteps = activeSteps,
            draftsByStep = drafts,
            presentationGoals = allGoalSteps,
            currentGoalStepIndex = -1,
            selectedProductIds = defaultSelectedProducts
        )
    }

    private fun createDraft(
        index: Int,
        goal: CalculatedGoalResultDto,
        step: ReviewWizardStep
    ): GoalTuningDraft {
        val initCap = PortfolioAnalytics.effectiveInitialCapital(goal)
        val monthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
        val termMonths = (goal.termMonths ?: goal.summary?.targetMonths ?: defaultTermMonths(step))
            .coerceAtLeast(6)
        val risk = normalizeThreeRisk(goal.riskProfile ?: goal.riskProfileExtended)
        val yieldPct = PortfolioAnalytics.effectiveGoalYieldPercent(goal) ?: defaultYieldFor(step, risk)
        val projected = PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
        val targetInitial = goal.financials?.costInitial
            ?: goal.summary?.targetAmountInitial
            ?: goal.details?.targetAmountInitial
            ?: projected.coerceAtLeast(100_000.0)
        val insuranceLimit = goal.summary?.targetCoverage
            ?: goal.nsjCalculation?.totalLimit
            ?: (monthly * termMonths * 1.15).coerceAtLeast(500_000.0)
        val taxBenefit = PortfolioAnalytics.effectiveTaxDeduction(goal)
        val cofin = PortfolioAnalytics.effectivePdsCofinancing(goal)
        val hasExplicitInstruments = PortfolioAnalytics.allGoalInstruments(goal).isNotEmpty()
        val hasPds = PortfolioAnalytics.hasPdsInstrument(goal)
        val hasIis = PortfolioAnalytics.hasIisInstrument(goal)
        val hasNsj = PortfolioAnalytics.hasNsjInstrument(goal)

        val effectiveInit = if (step == ReviewWizardStep.RESERVE && initCap <= 0.0) {
            targetInitial.coerceAtLeast(50_000.0)
        } else {
            initCap
        }
        val effectiveMonthly = if (step == ReviewWizardStep.LIFE && monthly <= 0.0) {
            3_000.0
        } else {
            monthly
        }

        val hasMoneyMarket = PortfolioAnalytics.resolveGoalInitialInstruments(goal).any {
            val n = (it.name ?: it.productType).orEmpty().lowercase()
            "lqdt" in n || "sbmm" in n || "денежн" in n || "money_market" in n
        }

        return GoalTuningDraft(
            goalIndex = index,
            goalId = goal.goalId,
            goalTypeId = goal.goalTypeId ?: defaultTypeId(step),
            step = step,
            goalName = goal.goalName?.takeIf { it.isNotBlank() } ?: defaultGoalName(step),
            initialCapital = effectiveInit,
            monthlyReplenishment = effectiveMonthly,
            termMonths = termMonths,
            riskProfile = risk,
            targetAmountInitial = targetInitial,
            originalInitialCapital = effectiveInit,
            originalMonthlyReplenishment = effectiveMonthly,
            originalTermMonths = termMonths,
            originalRiskProfile = risk,
            baseYieldPercent = yieldPct,
            baseProjectedCapital = projected,
            baseInsuranceLimit = insuranceLimit,
            baseTaxBenefit = taxBenefit,
            baseCofinancing = cofin,
            hasExplicitInstruments = hasExplicitInstruments,
            hasPdsInstrument = hasPds,
            hasIisInstrument = hasIis,
            hasNsjInstrument = hasNsj,
            reserveChoice = if (hasMoneyMarket) ReserveInstrumentChoice.MONEY_MARKET_FINAM else ReserveInstrumentChoice.DEPOSIT,
            modified = false
        )
    }

    private fun buildDefaultSelectedProducts(
        drafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): Set<String> = buildSet {
        drafts[ReviewWizardStep.RESERVE]?.let { d ->
            add(if (d.reserveChoice == ReserveInstrumentChoice.DEPOSIT) PRODUCT_RESERVE_DEPOSIT else PRODUCT_RESERVE_FINAM_MM)
        }
        if (drafts.containsKey(ReviewWizardStep.LIFE)) add(PRODUCT_SBER_LIFE_NSJ)
        drafts[ReviewWizardStep.PENSION]?.let { p ->
            if (supportsPds(p)) add(PRODUCT_NPF_PDS)
            if (supportsIis(p)) add(PRODUCT_FINAM_IIS)
            if (!supportsPds(p) && !supportsIis(p)) add(PRODUCT_FINAM_PORTFOLIO)
        }
        if (drafts.containsKey(ReviewWizardStep.MAIN_GOAL)) add(PRODUCT_FINAM_PORTFOLIO)
    }

    fun effectiveYieldForRisk(draft: GoalTuningDraft): Double {
        return when (draft.step) {
            ReviewWizardStep.RESERVE -> {
                if (!draft.modified && draft.baseYieldPercent > 0.0) {
                    draft.baseYieldPercent
                } else {
                    when (draft.reserveChoice) {
                        ReserveInstrumentChoice.DEPOSIT -> 14.5
                        ReserveInstrumentChoice.MONEY_MARKET_FINAM -> 15.8
                    }
                }
            }
            ReviewWizardStep.LIFE -> draft.baseYieldPercent.takeIf { it > 0.0 } ?: 10.5
            else -> {
                if (!draft.modified && draft.riskProfile == draft.originalRiskProfile && draft.baseYieldPercent > 0.0) {
                    draft.baseYieldPercent
                } else {
                    when (draft.riskProfile.uppercase()) {
                        "CONSERVATIVE" -> 12.5
                        "AGGRESSIVE" -> 18.2
                        else -> 15.2
                    }
                }
            }
        }
    }

    fun computeProjectedCapital(draft: GoalTuningDraft): Double {
        if (!draft.modified && draft.baseProjectedCapital > 0.0) {
            return draft.baseProjectedCapital
        }
        if (draft.step == ReviewWizardStep.LIFE) {
            return computeInsuranceLimit(draft)
        }
        val annualRate = (effectiveYieldForRisk(draft) / 100.0).coerceIn(0.01, 0.35)
        val monthlyRate = annualRate / 12.0
        val months = draft.termMonths.coerceAtLeast(1)
        val growthFactor = (1.0 + monthlyRate).pow(months.toDouble())
        val fvInit = draft.initialCapital.coerceAtLeast(0.0) * growthFactor
        val fvMonthly = if (draft.monthlyReplenishment > 0.0) {
            draft.monthlyReplenishment * ((growthFactor - 1.0) / monthlyRate)
        } else {
            0.0
        }
        val stateExtra = if (draft.step == ReviewWizardStep.PENSION) {
            computePdsCofinancingTotal(draft)
        } else {
            0.0
        }
        return (fvInit + fvMonthly + stateExtra).coerceAtLeast(0.0)
    }

    /**
     * When user changes term on Main Goal, calculates required monthly contribution to hit inflation-adjusted target.
     */
    fun recalculateMonthlyForTerm(draft: GoalTuningDraft, newTermMonths: Int): Double {
        val months = newTermMonths.coerceAtLeast(6)
        val annualRate = (effectiveYieldForRisk(draft) / 100.0).coerceIn(0.02, 0.35)
        val monthlyRate = annualRate / 12.0
        val targetCapital = if (draft.baseProjectedCapital > 0.0 && draft.originalTermMonths > 0) {
            // Adjust inflation-indexed target proportionally for the new horizon (~6.5%/yr)
            val yearsDelta = (months - draft.originalTermMonths) / 12.0
            (draft.baseProjectedCapital * (1.065).pow(yearsDelta)).coerceAtLeast(draft.targetAmountInitial)
        } else {
            draft.targetAmountInitial * (1.065).pow(months / 12.0)
        }
        val growthFactor = (1.0 + monthlyRate).pow(months.toDouble())
        val fvInit = draft.initialCapital.coerceAtLeast(0.0) * growthFactor
        val gap = (targetCapital - fvInit).coerceAtLeast(0.0)
        val annuity = ((growthFactor - 1.0) / monthlyRate).coerceAtLeast(1.0)
        val rawMonthly = gap / annuity
        return ((rawMonthly / 500.0).roundToLong() * 500.0).coerceAtLeast(1_000.0)
    }

    fun computeInsuranceLimit(draft: GoalTuningDraft): Double {
        if (!draft.modified && draft.baseInsuranceLimit > 0.0) {
            return draft.baseInsuranceLimit
        }
        val ratio = if (draft.originalMonthlyReplenishment > 0.0 && draft.baseInsuranceLimit > 0.0) {
            draft.baseInsuranceLimit / (draft.originalMonthlyReplenishment * draft.originalTermMonths.coerceAtLeast(12))
        } else {
            1.6
        }
        return (draft.monthlyReplenishment * draft.termMonths.coerceAtLeast(12) * ratio)
            .roundToLong()
            .toDouble()
            .coerceAtLeast(300_000.0)
    }

    private fun supportsPds(draft: GoalTuningDraft): Boolean {
        if (draft.hasPdsInstrument) return true
        if (draft.hasExplicitInstruments) return false
        return draft.baseCofinancing > 0.0
    }

    private fun supportsIis(draft: GoalTuningDraft): Boolean {
        if (draft.hasIisInstrument) return true
        if (draft.hasExplicitInstruments) return false
        return draft.step == ReviewWizardStep.PENSION && draft.baseTaxBenefit > 0.0
    }

    private fun supportsNsj(draft: GoalTuningDraft): Boolean {
        if (draft.hasNsjInstrument) return true
        if (draft.hasExplicitInstruments) return false
        return draft.step == ReviewWizardStep.LIFE
    }

    fun computeTaxBenefit(draft: GoalTuningDraft): Double {
        if (!draft.modified) {
            return draft.baseTaxBenefit.coerceAtLeast(0.0)
        }
        val years = (draft.termMonths / 12.0).coerceAtLeast(1.0)
        return when (draft.step) {
            ReviewWizardStep.LIFE -> {
                if (!supportsNsj(draft)) return 0.0
                val annualPremium = draft.monthlyReplenishment * 12.0
                val annualTaxBase = annualPremium.coerceAtMost(150_000.0)
                (annualTaxBase * 0.13 * years).roundToLong().toDouble()
            }
            ReviewWizardStep.PENSION -> {
                if (!supportsIis(draft) && !supportsPds(draft)) return 0.0
                val annualContrib = draft.monthlyReplenishment * 12.0
                val annualDeduction = (annualContrib.coerceAtMost(400_000.0) * 0.13)
                (annualDeduction * years).roundToLong().toDouble()
            }
            else -> draft.baseTaxBenefit.coerceAtLeast(0.0)
        }
    }

    fun computePdsCofinancingAnnual(draft: GoalTuningDraft): Double {
        if (!supportsPds(draft)) return 0.0
        val annualContrib = draft.monthlyReplenishment * 12.0
        return (annualContrib * 0.5).coerceIn(0.0, 36_000.0).roundToLong().toDouble()
    }

    fun computePdsCofinancingTotal(draft: GoalTuningDraft): Double {
        if (!draft.modified) {
            return draft.baseCofinancing.coerceAtLeast(0.0)
        }
        if (!supportsPds(draft)) return 0.0
        val cofinYears = (draft.termMonths / 12.0).coerceIn(1.0, 10.0)
        return (computePdsCofinancingAnnual(draft) * cofinYears).roundToLong().toDouble()
    }

    fun computeIisAnnualDeduction(draft: GoalTuningDraft): Double {
        if (!supportsIis(draft)) return 0.0
        val annualContrib = draft.monthlyReplenishment * 12.0
        return (annualContrib.coerceAtMost(400_000.0) * 0.13).roundToLong().toDouble()
    }

    fun computeFreeCashflowMonthly(dashboard: ClientDashboardData): Double {
        val householdIncome = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
            .coerceAtLeast(0.0)
        val fixedExpenses = PortfolioAnalytics.effectiveMonthlyFixedOutflow(dashboard)
        return (householdIncome - fixedExpenses).coerceAtLeast(0.0)
    }

    fun computeFreeCashflowLoadPercent(
        dashboard: ClientDashboardData,
        drafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): Int? {
        val freeCashflow = computeFreeCashflowMonthly(dashboard)
        if (freeCashflow <= 0.0) return null
        val totalMonthly = drafts.values
            .filter { it.step != ReviewWizardStep.RESERVE }
            .sumOf { it.monthlyReplenishment.coerceAtLeast(0.0) }
        if (totalMonthly <= 0.0) return 0
        return ((totalMonthly / freeCashflow) * 100.0).roundToLong().toInt().coerceIn(0, 999)
    }

    fun reserveCoverageMonths(dashboard: ClientDashboardData, reserveCapital: Double): Double? {
        val expenses = PortfolioAnalytics.effectiveMonthlyFixedOutflow(dashboard)
        val baseMonthly = expenses.takeIf { it > 0.0 }
            ?: ((dashboard.avgMonthlyIncome ?: 0.0) * 0.6).takeIf { it > 0.0 }
            ?: return null
        return (reserveCapital / baseMonthly).coerceAtLeast(0.0)
    }

    fun pensionStructureMix(riskProfile: String): Triple<Int, Int, Int> = when (riskProfile.uppercase()) {
        "CONSERVATIVE" -> Triple(15, 70, 15) // Stocks, Bonds, Cash/PDS
        "AGGRESSIVE" -> Triple(65, 25, 10)
        else -> Triple(40, 45, 15)
    }

    /**
     * Generates partner showcase offers synced with the user's tuned goals (used in both Wizard & Dashboard "Продукты" tab).
     */
    fun buildPartnerOffers(
        dashboard: ClientDashboardData,
        drafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): List<PartnerProductOffer> = buildList {
        val reserveDraft = drafts[ReviewWizardStep.RESERVE]
        val reserveAmount = reserveDraft?.initialCapital?.takeIf { it > 0.0 }
            ?: ((dashboard.avgMonthlyIncome ?: 100_000.0) * 3.0)
        add(
            PartnerProductOffer(
                id = PRODUCT_RESERVE_DEPOSIT,
                provider = PartnerProvider.DEPOSIT,
                step = ReviewWizardStep.RESERVE,
                title = "Накопительный счёт / Вклад",
                subtitle = "Высокая ликвидность, страхование АСВ до 1,4 млн ₽",
                highlightBadge = "до 14,5% год.",
                amount = reserveAmount,
                isMonthlyAmount = false,
                secondaryBenefit = "Ежемесячное начисление процентов и быстрый доступ",
                ctaLabel = "Подобрать вклад"
            )
        )
        add(
            PartnerProductOffer(
                id = PRODUCT_RESERVE_FINAM_MM,
                provider = PartnerProvider.FINAM,
                step = ReviewWizardStep.RESERVE,
                title = "Фонд денежного рынка (LQDT / SBMM)",
                subtitle = "Биржевая ликвидность с ежедневным приростом через Финам",
                highlightBadge = "~15,8% год.",
                amount = reserveAmount,
                isMonthlyAmount = false,
                secondaryBenefit = "Вывод на карту за 1 рабочий день без потери процентов",
                ctaLabel = "Открыть в Финам"
            )
        )

        val lifeDraft = drafts[ReviewWizardStep.LIFE]
        if (lifeDraft != null) {
            add(
                PartnerProductOffer(
                    id = PRODUCT_SBER_LIFE_NSJ,
                    provider = PartnerProvider.SBER_LIFE,
                    step = ReviewWizardStep.LIFE,
                    title = "СберСтрахование жизни (НСЖ)",
                    subtitle = "Страховая защита семьи и накопление капитала на ${lifeDraft.termMonths / 12} лет",
                    highlightBadge = "Лимит ${formatCompact(lifeDraft.computedInsuranceLimit)}",
                    amount = lifeDraft.monthlyReplenishment,
                    isMonthlyAmount = true,
                    secondaryBenefit = if (lifeDraft.computedTaxBenefit > 0.0) {
                        "Налоговый вычет +${formatCompact(lifeDraft.computedTaxBenefit)} за весь срок"
                    } else {
                        "Страховой щит действует с первого дня оплаты полиса"
                    },
                    ctaLabel = "Оформить полис"
                )
            )
        }

        val pensionDraft = drafts[ReviewWizardStep.PENSION]
        if (pensionDraft != null) {
            val includePds = supportsPds(pensionDraft)
            val includeIis = supportsIis(pensionDraft)
            if (includePds) {
                add(
                    PartnerProductOffer(
                        id = PRODUCT_NPF_PDS,
                        provider = PartnerProvider.NPF,
                        step = ReviewWizardStep.PENSION,
                        title = "Программа долгосрочных сбережений (ПДС)",
                        subtitle = "Договор в НПФ с государственным софинансированием",
                        highlightBadge = "до +36 000 ₽/год",
                        amount = if (includeIis) {
                            (pensionDraft.monthlyReplenishment * 0.5).coerceAtLeast(3_000.0)
                        } else {
                            pensionDraft.monthlyReplenishment.coerceAtLeast(3_000.0)
                        },
                        isMonthlyAmount = true,
                        secondaryBenefit = if (pensionDraft.computedPdsCofinancing > 0.0) {
                            "Софинансирование до ${formatCompact(pensionDraft.computedPdsCofinancing)} за срок плана"
                        } else {
                            "Государственное софинансирование взносов и защита сбережений"
                        },
                        ctaLabel = "Оформить ПДС"
                    )
                )
            }
            if (includeIis) {
                add(
                    PartnerProductOffer(
                        id = PRODUCT_FINAM_IIS,
                        provider = PartnerProvider.FINAM,
                        step = ReviewWizardStep.PENSION,
                        title = "Финам • ИИС-3 и автоследование",
                        subtitle = "Долгосрочный портфель с налоговым вычетом и льготой на доход",
                        highlightBadge = if (pensionDraft.computedIisAnnualDeduction > 0.0) {
                            "вычет до ${formatCompact(pensionDraft.computedIisAnnualDeduction)}/год"
                        } else {
                            "вычет 13–15%"
                        },
                        amount = if (includePds) {
                            (pensionDraft.monthlyReplenishment * 0.5).coerceAtLeast(5_000.0)
                        } else {
                            pensionDraft.monthlyReplenishment.coerceAtLeast(5_000.0)
                        },
                        isMonthlyAmount = true,
                        secondaryBenefit = "Освобождение от НДФЛ на инвестдоход и вычет на взносы",
                        ctaLabel = "Открыть ИИС в Финам"
                    )
                )
            }
            if (!includePds && !includeIis && !drafts.containsKey(ReviewWizardStep.MAIN_GOAL)) {
                val horizonYears = (pensionDraft.termMonths / 12).coerceAtLeast(1)
                add(
                    PartnerProductOffer(
                        id = PRODUCT_FINAM_PORTFOLIO,
                        provider = PartnerProvider.FINAM,
                        step = ReviewWizardStep.PENSION,
                        title = "Портфель акций и облигаций в Финам",
                        subtitle = "Долгосрочная стратегия под «${pensionDraft.goalName}» на $horizonYears лет",
                        highlightBadge = "~${String.format(java.util.Locale.US, "%.1f", pensionDraft.effectiveYieldPercent).replace('.', ',')}% год.",
                        amount = pensionDraft.monthlyReplenishment.takeIf { it > 0.0 } ?: pensionDraft.initialCapital,
                        isMonthlyAmount = pensionDraft.monthlyReplenishment > 0.0,
                        secondaryBenefit = "Классический брокерский портфель без ограничений на вывод",
                        ctaLabel = "Подключить в Финам"
                    )
                )
            }
        }

        val mainDraft = drafts[ReviewWizardStep.MAIN_GOAL]
        if (mainDraft != null) {
            val horizonYears = (mainDraft.termMonths / 12).coerceAtLeast(1)
            add(
                PartnerProductOffer(
                    id = PRODUCT_FINAM_PORTFOLIO,
                    provider = PartnerProvider.FINAM,
                    step = ReviewWizardStep.MAIN_GOAL,
                    title = "Портфель акций и облигаций в Финам",
                    subtitle = "Целевая стратегия под «${mainDraft.goalName}» на $horizonYears лет",
                    highlightBadge = "~${String.format(java.util.Locale.US, "%.1f", mainDraft.effectiveYieldPercent).replace('.', ',')}% год.",
                    amount = mainDraft.monthlyReplenishment.takeIf { it > 0.0 } ?: mainDraft.initialCapital,
                    isMonthlyAmount = mainDraft.monthlyReplenishment > 0.0,
                    secondaryBenefit = "Автоматическая ребалансировка под риск-профиль цели",
                    ctaLabel = "Подключить в Финам"
                )
            )
        }
    }

    /**
     * Applies tuned wizard drafts onto the CalculationResponse immediately for 60fps local consistency before/after server sync.
     */
    fun applyDraftsToCalculation(
        calculation: CalculationResponse?,
        drafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): CalculationResponse? {
        if (calculation == null || drafts.isEmpty()) return calculation
        val byGoalIdx = drafts.values.associateBy { it.goalIndex }
        val updatedGoals = calculation.goals.mapIndexed { idx, goal ->
            val draft = byGoalIdx[idx] ?: return@mapIndexed goal
            if (!draft.modified) return@mapIndexed goal
            val newProjected = draft.projectedCapital
            val newYield = draft.effectiveYieldPercent
            val newTax = draft.computedTaxBenefit
            val newCofin = if (draft.step == ReviewWizardStep.PENSION) draft.computedPdsCofinancing else (goal.summary?.totalCofinancing ?: 0.0)
            goal.copy(
                termMonths = draft.termMonths,
                riskProfile = draft.riskProfile,
                summary = (goal.summary ?: com.example.data.model.GoalCalculationSummary()).copy(
                    initialCapital = draft.initialCapital,
                    monthlyReplenishment = draft.monthlyReplenishment,
                    targetMonths = draft.termMonths,
                    projectedCapitalAtEnd = newProjected,
                    totalCapitalAtEnd = newProjected,
                    accumulationYieldPercent = newYield,
                    portfolioYieldAnnual = newYield,
                    targetCoverage = if (draft.step == ReviewWizardStep.LIFE) draft.computedInsuranceLimit else goal.summary?.targetCoverage,
                    totalTaxBenefit = newTax.takeIf { it > 0.0 } ?: goal.summary?.totalTaxBenefit,
                    totalCofinancing = newCofin.takeIf { it > 0.0 } ?: goal.summary?.totalCofinancing
                ),
                financials = goal.financials?.copy(
                    initialCapital = draft.initialCapital,
                    recommendedReplenishment = draft.monthlyReplenishment,
                    portfolioYieldAnnualPercent = newYield,
                    costWithInflation = newProjected
                )
            )
        }
        val newTotalCapital = updatedGoals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
        val newTotalInit = updatedGoals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
        val newTotalMonthly = updatedGoals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val newTotalBenefits = updatedGoals.sumOf(PortfolioAnalytics::effectiveTaxAndCofinancing)
        return calculation.copy(
            summary = (calculation.summary ?: com.example.data.model.CalculationSummary()).copy(
                goalsCount = updatedGoals.size,
                totalCapital = newTotalCapital,
                totalStateBenefit = newTotalBenefits.takeIf { it > 0.0 } ?: calculation.summary?.totalStateBenefit,
                consolidatedPortfolio = calculation.summary?.consolidatedPortfolio?.copy(
                    totalInitialCapital = newTotalInit,
                    totalMonthlyReplenishment = newTotalMonthly
                )
            ),
            goals = updatedGoals
        )
    }

    private fun normalizeThreeRisk(raw: String?): String = when (raw?.uppercase()) {
        "CONSERVATIVE", "MODERATELY_CONSERVATIVE" -> "CONSERVATIVE"
        "AGGRESSIVE", "MODERATELY_AGGRESSIVE" -> "AGGRESSIVE"
        else -> "BALANCED"
    }

    private fun defaultTermMonths(step: ReviewWizardStep): Int = when (step) {
        ReviewWizardStep.RESERVE -> 12
        ReviewWizardStep.LIFE -> 120
        ReviewWizardStep.PENSION -> 240
        else -> 84
    }

    private fun defaultYieldFor(step: ReviewWizardStep, risk: String): Double = when (step) {
        ReviewWizardStep.RESERVE -> 14.5
        ReviewWizardStep.LIFE -> 10.5
        else -> when (risk) {
            "CONSERVATIVE" -> 12.5
            "AGGRESSIVE" -> 18.2
            else -> 15.2
        }
    }

    private fun defaultTypeId(step: ReviewWizardStep): Int = when (step) {
        ReviewWizardStep.RESERVE -> 7
        ReviewWizardStep.LIFE -> 5
        ReviewWizardStep.PENSION -> 1
        else -> 4
    }

    private fun buildSmartShortLabel(
        goalName: String,
        kind: ReviewWizardStep,
        goal: CalculatedGoalResultDto
    ): String {
        val clean = goalName.trim()
        val lower = clean.lowercase()
        return when (kind) {
            ReviewWizardStep.RESERVE -> "Резерв"
            ReviewWizardStep.LIFE -> "Защита семьи"
            ReviewWizardStep.PENSION -> {
                if (PortfolioAnalytics.isPensionGoal(goal) || "пенси" in lower) {
                    "Пенсия"
                } else {
                    "Пассивный доход"
                }
            }
            else -> when {
                PortfolioAnalytics.isRentGoal(goal) || "рент" in lower -> "Рентный доход"
                PortfolioAnalytics.isInheritanceGoal(goal) || "наследств" in lower -> "Наследство"
                goal.goalType.equals("INVESTMENT", true) || goal.goalTypeId == 3 ||
                    "приумнож" in lower || "сохранить и приумнож" in lower -> "Рост капитала"
                "первый взнос" in lower || "первоначальный взнос" in lower -> "Первый взнос"
                "ипотек" in lower -> "Ипотека"
                "образов" in lower || "вуз" in lower -> "Образование"
                "квартир" in lower -> "Квартира"
                "загородн" in lower -> "Загородный дом"
                "дом" in lower -> "Дом"
                "авто" in lower || "машин" in lower -> "Автомобиль"
                "ремонт" in lower -> "Ремонт"
                "путешеств" in lower || "отпуск" in lower -> "Путешествие"
                "переезд" in lower -> "Переезд"
                "бизнес" in lower -> "Бизнес"
                "свадьб" in lower -> "Свадьба"
                clean.length <= 14 -> clean
                else -> {
                    val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val acc = StringBuilder()
                    for (w in words) {
                        val candidate = if (acc.isEmpty()) w else "${acc} $w"
                        if (candidate.length <= 15) {
                            acc.clear()
                            acc.append(candidate)
                        } else {
                            break
                        }
                    }
                    acc.toString().ifBlank { words.firstOrNull().orEmpty().take(15) }
                }
            }
        }
    }

    private fun defaultGoalName(step: ReviewWizardStep): String = when (step) {
        ReviewWizardStep.RESERVE -> "Ликвидный финансовый резерв"
        ReviewWizardStep.LIFE -> "Защита жизни и здоровья"
        ReviewWizardStep.PENSION -> "Пенсионный капитал"
        else -> "Главная финансовая цель"
    }

    private fun formatCompact(amount: Double): String {
        val rounded = amount.roundToLong()
        val str = rounded.toString().reversed().chunked(3).joinToString("\u00A0").reversed()
        return "$str\u00A0₽"
    }

    const val PRODUCT_RESERVE_DEPOSIT = "deposit_reserve"
    const val PRODUCT_RESERVE_FINAM_MM = "finam_money_market"
    const val PRODUCT_SBER_LIFE_NSJ = "sber_life_nsj"
    const val PRODUCT_NPF_PDS = "npf_pds"
    const val PRODUCT_FINAM_IIS = "finam_iis3"
    const val PRODUCT_FINAM_PORTFOLIO = "finam_goal_portfolio"
}
