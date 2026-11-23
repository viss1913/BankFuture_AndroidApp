package com.example.ui.dashboard.review

import com.example.data.model.ClientDashboardData
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.util.OnboardingFormatters
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class AthenaQuickQuestion(
    val id: String,
    val prompt: String,
    val answer: String
)

data class ReserveComparisonMetrics(
    val initialAmount: Double,
    val projectedReserve: Double,
    val plainAccountProjected: Double,
    val extraGainRub: Double,
    val coverageMonths: Double?,
    val targetMonthsMin: Int = 3,
    val targetMonthsIdeal: Int = 6,
    val termMonths: Int,
    val yieldPercent: Double
)

data class LifeLeverageMetrics(
    val monthlyPremium: Double,
    val annualPremium: Double,
    val insuranceLimit: Double,
    val leverageVsMonthly: Int,
    val taxBenefitTotal: Double,
    val termMonths: Int
)

data class CompoundGrowthBreakdown(
    val personalContributions: Double,
    val stateSupport: Double,
    val investmentIncome: Double,
    val totalCapital: Double,
    val personalPct: Int,
    val statePct: Int,
    val marketPct: Int
)

data class MonthlyBudgetBreakdown(
    val householdIncome: Double,
    val fixedExpensesAndCredits: Double,
    val planMonthlyContributions: Double,
    val remainingForLife: Double,
    val fixedPct: Int,
    val planPct: Int,
    val freePct: Int,
    val freeCashflowLoadPct: Int?,
    val isOverloaded: Boolean
)

/**
 * Pure deterministic presentation calculations & contextual Q&A generator for Athena.
 * All numbers come directly from the client's calculated PFP without LLM hallucination risk.
 */
object PresentationInsightsEngine {

    fun computeReserveComparison(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft
    ): ReserveComparisonMetrics {
        val months = draft.termMonths.coerceAtLeast(1)
        val init = draft.initialCapital.coerceAtLeast(0.0)
        val monthly = draft.monthlyReplenishment.coerceAtLeast(0.0)
        val projected = draft.projectedCapital.coerceAtLeast(init + monthly * months)
        // Baseline ordinary bank account (~3% annual) for visual contrast
        val plainRateMonthly = 0.03 / 12.0
        val plainGrowth = (1.0 + plainRateMonthly).pow(months.toDouble())
        val plainFvInit = init * plainGrowth
        val plainFvMonthly = if (monthly > 0.0) {
            monthly * ((plainGrowth - 1.0) / plainRateMonthly)
        } else {
            0.0
        }
        val plainProjected = (plainFvInit + plainFvMonthly).roundToLong().toDouble()
        val extraGain = (projected - plainProjected).coerceAtLeast(0.0)
        val coverageMonths = ReviewWizardCalculator.reserveCoverageMonths(dashboard, init)

        return ReserveComparisonMetrics(
            initialAmount = init,
            projectedReserve = projected,
            plainAccountProjected = plainProjected,
            extraGainRub = extraGain,
            coverageMonths = coverageMonths,
            termMonths = months,
            yieldPercent = draft.effectiveYieldPercent
        )
    }

    fun computeLifeLeverage(draft: GoalTuningDraft): LifeLeverageMetrics {
        val monthly = draft.monthlyReplenishment.coerceAtLeast(0.0)
        val annual = monthly * 12.0
        val limit = draft.computedInsuranceLimit.coerceAtLeast(0.0)
        val multiplier = if (monthly > 0.0) {
            (limit / monthly).roundToInt().coerceAtLeast(1)
        } else {
            0
        }
        return LifeLeverageMetrics(
            monthlyPremium = monthly,
            annualPremium = annual,
            insuranceLimit = limit,
            leverageVsMonthly = multiplier,
            taxBenefitTotal = draft.computedTaxBenefit.coerceAtLeast(0.0),
            termMonths = draft.termMonths.coerceAtLeast(12)
        )
    }

    fun computeCompoundBreakdown(draft: GoalTuningDraft): CompoundGrowthBreakdown {
        val months = draft.termMonths.coerceAtLeast(1)
        val personalRaw = (draft.initialCapital.coerceAtLeast(0.0) +
            draft.monthlyReplenishment.coerceAtLeast(0.0) * months)
        val stateRaw = (draft.computedPdsCofinancing.coerceAtLeast(0.0) +
            draft.computedTaxBenefit.coerceAtLeast(0.0))
        val total = draft.projectedCapital.coerceAtLeast(personalRaw + stateRaw)
        val personal = personalRaw.coerceAtMost(total)
        val state = stateRaw.coerceAtMost((total - personal).coerceAtLeast(0.0))
        val market = (total - personal - state).coerceAtLeast(0.0)

        if (total <= 0.0) {
            return CompoundGrowthBreakdown(
                personalContributions = 0.0,
                stateSupport = 0.0,
                investmentIncome = 0.0,
                totalCapital = 0.0,
                personalPct = 100,
                statePct = 0,
                marketPct = 0
            )
        }

        val pPct = ((personal / total) * 100.0).roundToInt().coerceIn(0, 100)
        val sPct = ((state / total) * 100.0).roundToInt().coerceIn(0, 100 - pPct)
        val mPct = (100 - pPct - sPct).coerceAtLeast(0)

        return CompoundGrowthBreakdown(
            personalContributions = personal,
            stateSupport = state,
            investmentIncome = market,
            totalCapital = total,
            personalPct = pPct,
            statePct = sPct,
            marketPct = mPct
        )
    }

    fun computeMonthlyBudgetBreakdown(
        dashboard: ClientDashboardData,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): MonthlyBudgetBreakdown? {
        val income = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
            .coerceAtLeast(0.0)
        if (income <= 0.0) return null

        val fixed = (dashboard.expenses.sumOf { it.amount }.coerceAtLeast(0.0) +
            dashboard.liabilities.sumOf { it.monthlyPayment }.coerceAtLeast(0.0))
            .coerceAtLeast(0.0)
        val planMonthly = allDrafts.values
            .filter { it.step != ReviewWizardStep.RESERVE }
            .sumOf { it.monthlyReplenishment.coerceAtLeast(0.0) }

        val freeCashflow = (income - fixed).coerceAtLeast(0.0)
        val remaining = (income - fixed - planMonthly).coerceAtLeast(0.0)
        val loadPct = if (freeCashflow > 0.0) {
            ((planMonthly / freeCashflow) * 100.0).roundToInt().coerceIn(0, 999)
        } else if (planMonthly > 0.0) {
            999
        } else {
            0
        }
        val overloaded = (fixed + planMonthly) > income + 1.0

        val denominator = maxOf(income, fixed + planMonthly).coerceAtLeast(1.0)
        val fixedPct = ((fixed / denominator) * 100.0).roundToInt().coerceIn(0, 100)
        val planPct = ((planMonthly / denominator) * 100.0).roundToInt().coerceIn(0, 100 - fixedPct)
        val freePct = (100 - fixedPct - planPct).coerceAtLeast(0)

        return MonthlyBudgetBreakdown(
            householdIncome = income,
            fixedExpensesAndCredits = fixed,
            planMonthlyContributions = planMonthly,
            remainingForLife = remaining,
            fixedPct = fixedPct,
            planPct = planPct,
            freePct = freePct,
            freeCashflowLoadPct = loadPct,
            isOverloaded = overloaded
        )
    }

    fun buildQuickQuestionsForStep(
        step: ReviewWizardStep,
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): List<AthenaQuickQuestion> {
        return when (step) {
            ReviewWizardStep.RESERVE -> buildReserveQuestions(dashboard, draft)
            ReviewWizardStep.LIFE -> buildLifeQuestions(dashboard, draft, allDrafts)
            ReviewWizardStep.PENSION -> buildPensionQuestions(draft)
            ReviewWizardStep.MAIN_GOAL -> buildMainGoalQuestions(dashboard, draft, allDrafts)
            else -> emptyList()
        }
    }

    private fun buildReserveQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft
    ): List<AthenaQuickQuestion> {
        val metrics = computeReserveComparison(dashboard, draft)
        val monthsText = metrics.coverageMonths?.let {
            val rounded = (it * 10.0).roundToInt() / 10.0
            "${String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')} мес."
        }
        return listOf(
            AthenaQuickQuestion(
                id = "reserve_urgent",
                prompt = "А если деньги понадобятся завтра?",
                answer = "Именно для этого резерв размещается в ликвидных инструментах (фонды денежного рынка или накопительный счёт). Вы можете забрать нужную сумму за 1 рабочий день без штрафов и без потери уже накопленного дохода (~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} годовых)."
            ),
            AthenaQuickQuestion(
                id = "reserve_why_no_stocks",
                prompt = "Почему резерв не в акциях?",
                answer = "Акции отлично растут на горизонте 5–10 лет, но в любой отдельный месяц могут временно просесть на 15–25%. Если деньги понадобятся срочно, придётся фиксировать убыток. Резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} должен быть предсказуемым в любой день."
            ),
            AthenaQuickQuestion(
                id = "reserve_enough",
                prompt = "Достаточно ли моей суммы?",
                answer = if (monthsText != null) {
                    "Сейчас ваш резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} покрывает около $monthsText обязательных расходов семьи. Комфортный стандарт Private Banking — от 3 до 6 месяцев, и при доходности ~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} к концу срока он вырастет до ${OnboardingFormatters.formatRub(draft.projectedCapital)}."
                } else {
                    "Ориентир финансовой устойчивости — запас на 3–6 месяцев обязательных расходов семьи. За ${termLabelRu(draft.termMonths)} ваш резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} подрастёт до ${OnboardingFormatters.formatRub(draft.projectedCapital)}."
                }
            )
        )
    }

    private fun buildLifeQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): List<AthenaQuickQuestion> {
        val leverage = computeLifeLeverage(draft)
        val reserveAmount = allDrafts[ReviewWizardStep.RESERVE]?.initialCapital ?: 0.0
        return listOf(
            AthenaQuickQuestion(
                id = "life_nothing_happens",
                prompt = "А если ничего не случится?",
                answer = "В накопительных программах защиты жизни (НСЖ) ваши взносы не «сгорают», как в автостраховке. Если за ${termLabelRu(draft.termMonths)} страховой случай не наступит, вы получаете обратно накопленный капитал — при этом всё это время семья была под защитой на ${OnboardingFormatters.formatRub(leverage.insuranceLimit)}."
            ),
            AthenaQuickQuestion(
                id = "life_tax_deduction",
                prompt = "Как вернуть налоговый вычет?",
                answer = if (leverage.taxBenefitTotal > 0.0) {
                    "По договорам страхования жизни от 5 лет положен социальный вычет 13% НДФЛ (с суммы до 150 000 ₽ взносов в год). В вашем плане за весь срок это около +${OnboardingFormatters.formatRub(leverage.taxBenefitTotal)} — возврат оформляется через ФНС или работодателя."
                } else {
                    "По долгосрочным договорам от 5 лет государство возвращает 13% от ежегодных взносов через социальный налоговый вычет по НДФЛ (при наличии официального налогооблагаемого дохода)."
                }
            ),
            AthenaQuickQuestion(
                id = "life_vs_reserve",
                prompt = "Зачем страховка, если есть резерв?",
                answer = if (reserveAmount > 0.0) {
                    "Резерв (${OnboardingFormatters.formatRub(reserveAmount)}) закрывает бытовые паузы на несколько месяцев. А страховой полис за ${OnboardingFormatters.formatRub(leverage.monthlyPremium)}/мес с первого дня открывает защиту на ${OnboardingFormatters.formatRub(leverage.insuranceLimit)} — это в ${leverage.leverageVsMonthly} раз больше одного ежемесячного взноса."
                } else {
                    "Резерв покрывает текущие расходы на несколько месяцев, а страховой щит за ${OnboardingFormatters.formatRub(leverage.monthlyPremium)}/мес мгновенно защищает семью на ${OnboardingFormatters.formatRub(leverage.insuranceLimit)} — сумму, которую иначе пришлось бы копить годами."
                }
            )
        )
    }

    private fun buildPensionQuestions(draft: GoalTuningDraft): List<AthenaQuickQuestion> {
        val breakdown = computeCompoundBreakdown(draft)
        val riskLabel = RiskProfileAdvisor.labelRu(draft.riskProfile)
        return listOf(
            AthenaQuickQuestion(
                id = "pension_state_money",
                prompt = "Откуда берётся доплата государства?",
                answer = if (breakdown.stateSupport > 0.0) {
                    "План объединяет два легальных механизма: софинансирование по ПДС (государство добавляет до 36 000 ₽ в год в течение 10 лет) и налоговые вычеты (ИИС-3 / ПДС до 52 000 ₽ в год). Суммарно в вашем расчёте это +${OnboardingFormatters.formatRub(breakdown.stateSupport)}."
                } else {
                    "В долгосрочном пенсионном контуре государство поощряет регулярные взносы через ПДС (софинансирование до 36 000 ₽/год) и налоговые вычеты на ИИС-3 (возврат 13–15% НДФЛ)."
                }
            ),
            AthenaQuickQuestion(
                id = "pension_how_much_mine",
                prompt = "Сколько из итога я вложу сам?",
                answer = "Из прогнозного капитала ${OnboardingFormatters.formatRub(breakdown.totalCapital)} ваши личные взносы составляют ${OnboardingFormatters.formatRub(breakdown.personalContributions)} (${breakdown.personalPct}%). Остальные ${100 - breakdown.personalPct}% — это работа сложного процента (${OnboardingFormatters.formatRub(breakdown.investmentIncome)}) и господдержка (${OnboardingFormatters.formatRub(breakdown.stateSupport)})."
            ),
            AthenaQuickQuestion(
                id = "pension_market_drop",
                prompt = "А если рынок временно упадёт?",
                answer = "На горизонте ${termLabelRu(draft.termMonths)} временные снижения рынка работают на вас: регулярный взнос ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес покупает активы дешевле. Кроме того, профиль «$riskLabel» распределяет портфель между облигациями, акциями и ПДС для сглаживания колебаний."
            )
        )
    }

    private fun buildMainGoalQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): List<AthenaQuickQuestion> {
        val budget = computeMonthlyBudgetBreakdown(dashboard, allDrafts)
        return listOf(
            AthenaQuickQuestion(
                id = "main_inflation",
                prompt = "Почему сумма выше сегодняшней цены?",
                answer = if (draft.targetAmountInitial > 0.0 && draft.projectedCapital > draft.targetAmountInitial * 1.03) {
                    "Сегодня цель «${draft.goalName}» стоит ${OnboardingFormatters.formatRub(draft.targetAmountInitial)}, но за ${termLabelRu(draft.termMonths)} цены вырастут из-за инфляции примерно до ${OnboardingFormatters.formatRub(draft.projectedCapital)}. План сразу закладывает будущую стоимость, чтобы к дате покупки денег точно хватило."
                } else {
                    "При расчёте любой цели на несколько лет вперёд мы учитываем инфляцию, чтобы к моменту покупки покупательная способность вашего капитала ${OnboardingFormatters.formatRub(draft.projectedCapital)} не отстала от реальных цен."
                }
            ),
            AthenaQuickQuestion(
                id = "main_budget_comfort",
                prompt = "Хватит ли денег на обычную жизнь?",
                answer = if (budget != null && budget.freeCashflowLoadPct != null) {
                    if (budget.isOverloaded) {
                        "Сейчас суммарные взносы по всем целям (${OnboardingFormatters.formatRub(budget.planMonthlyContributions)}/мес) превышают свободный остаток после расходов. После презентации в дашборде мы сможем спокойно пересмотреть сроки или приоритеты целей."
                    } else {
                        "Суммарные взносы по всему плану (${OnboardingFormatters.formatRub(budget.planMonthlyContributions)}/мес) занимают ${budget.freeCashflowLoadPct}% от вашего свободного денежного потока. После обязательных расходов, кредитов и всех взносов на руках остаётся ещё ${OnboardingFormatters.formatRub(budget.remainingForLife)}/мес."
                    }
                } else {
                    "Взнос по этой цели — ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес. Он рассчитан так, чтобы цель достигалась ритмично и без стресса для семейного бюджета."
                }
            ),
            AthenaQuickQuestion(
                id = "main_change_later",
                prompt = "Можно ли менять план позже?",
                answer = "Да, финансовый план — это живой маршрут, а не жёсткий контракт. Когда меняются доходы, появляются премии или новые цели, план в любой момент пересчитывается в дашборде вместе с вашим советником."
            )
        )
    }
}
