package com.example.ui.dashboard.chat

import com.example.data.model.AdvisorCommandSection
import com.example.data.model.AdvisorUiAction
import com.example.data.model.AdvisorUiActionType
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.review.BudgetBalanceMode
import com.example.ui.dashboard.review.PlanBudgetBalancerEngine
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.ReviewWizardCalculator
import com.example.util.OnboardingFormatters

/**
 * Resolves native interactive action cards shown directly inside Athena's chat replies.
 *
 * Priority:
 * 1. Backend-supplied `ui_actions` from SSE (validated against the currently open plan).
 * 2. Smart deterministic fallback derived from `classifier_command`, real open-plan metrics,
 *    focused `goal_id`, and conversation topic so the intelligent UI works immediately even before
 *    the backend starts emitting `ui_actions`.
 */
object AthenaChatActionResolver {

    private const val MAX_ACTIONS = 3
    private const val MAX_FALLBACK_ACTIONS = 2

    fun sanitizeBackendActions(
        rawActions: List<AdvisorUiAction>,
        dashboard: ClientDashboardData?,
        activeGoalId: Int?
    ): List<AdvisorUiAction> {
        if (rawActions.isEmpty()) return emptyList()
        val calculation = dashboard?.calculation
        val goals = calculation?.goals.orEmpty()
        val assessment = computeBudgetAssessment(dashboard)

        val cleaned = rawActions.mapNotNull { action ->
            when (action.type) {
                AdvisorUiActionType.OPEN_BUDGET_BALANCER -> {
                    if (assessment?.canOfferBalancer == false) return@mapNotNull null
                    action
                }
                AdvisorUiActionType.OPEN_GOAL_EDIT -> {
                    val resolvedGoalId = action.goalId?.takeIf { id -> goals.any { it.goalId == id } }
                        ?: activeGoalId?.takeIf { id -> goals.any { it.goalId == id } }
                        ?: goals.firstOrNull { it.goalId != null }?.goalId
                        ?: return@mapNotNull null
                    action.copy(goalId = resolvedGoalId)
                }
                AdvisorUiActionType.OPEN_REVIEW_WIZARD -> {
                    if (goals.isEmpty()) return@mapNotNull null
                    action
                }
                AdvisorUiActionType.SEND_PROMPT -> {
                    val prompt = action.prompt?.takeIf { it.isNotBlank() } ?: action.label
                    action.copy(prompt = prompt)
                }
                else -> action
            }
        }

        return dedupeActions(cleaned).take(MAX_ACTIONS)
    }

    fun resolveFallbackActions(
        section: AdvisorCommandSection?,
        userQuestion: String?,
        assistantReply: String,
        dashboard: ClientDashboardData?,
        activeGoalId: Int?,
        activeGoalName: String?
    ): List<AdvisorUiAction> {
        if (dashboard == null) return emptyList()
        val calculation = dashboard.calculation
        val goals = calculation?.goals.orEmpty()
        val summary = calculation?.summary
        val assessment = computeBudgetAssessment(dashboard)
        val stateBenefits = PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)

        val combinedText = buildString {
            if (!userQuestion.isNullOrBlank()) {
                append(userQuestion.lowercase())
                append(' ')
            }
            append(assistantReply.lowercase())
        }

        val candidates = mutableListOf<AdvisorUiAction>()

        val mentionsPaymentOrBalance = containsAny(
            combinedText,
            "уменьшить плат", "снизить плат", "большой плат", "тяжело платить",
            "нагрузк", "балансир", "дефицит", "не хватает", "свободн", "увеличить срок", "сократить срок"
        )
        val mentionsPdf = containsAny(
            combinedText,
            "pdf", "пдф", "отчёт", "отчет", "скачать план", "презентац"
        )
        val mentionsCredits = containsAny(
            combinedText,
            "кредит", "ипотек", "долг", "заём", "заем"
        )
        val mentionsTaxes = section == AdvisorCommandSection.TAXES || containsAny(
            combinedText,
            "налог", "вычет", "иис", "ндфл", "софинансирован", "пдс"
        )
        val mentionsDepositsOrReserve = section == AdvisorCommandSection.SBER || containsAny(
            combinedText,
            "подушк", "резерв", "вклад", "депозит", "накопительн", "сбер"
        )
        val mentionsProductsOrFinam = section == AdvisorCommandSection.FINAM || containsAny(
            combinedText,
            "финам", "comon", "брокер", "портфел", "облигац", "акци", "инструмент"
        )
        val mentionsBudgetCheckIn = containsAny(
            combinedText,
            "сверк", "расходы за месяц", "ведение бюджета", "импорт расходов", "дисциплин"
        )

        // 1. Payment / Budget Balancer (highest impact when deficit or surplus exists)
        if (assessment != null && assessment.canOfferBalancer &&
            (mentionsPaymentOrBalance || section == AdvisorCommandSection.START || section == AdvisorCommandSection.PLAN)
        ) {
            when (assessment.mode) {
                BudgetBalanceMode.DEFICIT -> {
                    candidates += AdvisorUiAction(
                        type = AdvisorUiActionType.OPEN_BUDGET_BALANCER,
                        label = "Сбалансировать платёж",
                        subtitle = "Уложить в ${OnboardingFormatters.formatRub(assessment.freeBeforePlan)}/мес без дефицита",
                        primary = true
                    )
                }
                BudgetBalanceMode.SURPLUS -> {
                    if (mentionsPaymentOrBalance || section == AdvisorCommandSection.PLAN) {
                        candidates += AdvisorUiAction(
                            type = AdvisorUiActionType.OPEN_BUDGET_BALANCER,
                            label = "Усилить финансовый план",
                            subtitle = "Задействовать свободный остаток",
                            primary = mentionsPaymentOrBalance
                        )
                    }
                }
                BudgetBalanceMode.OPTIMAL,
                BudgetBalanceMode.NO_FREE_CASHFLOW,
                BudgetBalanceMode.UNAVAILABLE -> Unit
            }
        }

        // 2. Taxes & state benefits
        if (mentionsTaxes) {
            val subtitle = if (stateBenefits.total > 0.0) {
                "По вашему плану: +${OnboardingFormatters.formatRub(stateBenefits.total)}"
            } else {
                "ИИС, ПДС и возврат НДФЛ"
            }
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_TAXES,
                label = "Открыть налоговые льготы",
                subtitle = subtitle,
                primary = section == AdvisorCommandSection.TAXES
            )
        }

        // 3. Sber / Reserve / Deposits
        if (mentionsDepositsOrReserve) {
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_DEPOSITS,
                label = "Вклады и финансовая подушка",
                subtitle = "Подобрать ставку для резерва",
                primary = section == AdvisorCommandSection.SBER
            )
            if (section == AdvisorCommandSection.SBER) {
                candidates += AdvisorUiAction(
                    type = AdvisorUiActionType.OPEN_PRODUCTS,
                    label = "Продукты по плану",
                    subtitle = "Инструменты для оформления"
                )
            }
        }

        // 4. Finam / Portfolio & Products
        if (mentionsProductsOrFinam) {
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_PRODUCTS,
                label = "Продукты и брокерский счёт",
                subtitle = "Подобранные инструменты портфеля",
                primary = section == AdvisorCommandSection.FINAM
            )
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_PORTFOLIO,
                label = "Структура портфеля",
                subtitle = "Распределение капитала по классам"
            )
        }

        // 5. PDF report
        if (mentionsPdf) {
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_PDF_REPORT,
                label = "Открыть PDF-отчёт",
                subtitle = "Полная сводка финансового плана",
                primary = true
            )
        }

        // 6. Credits
        if (mentionsCredits && dashboard.liabilities.isNotEmpty()) {
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_CREDITS,
                label = "Кредиты и нагрузка",
                subtitle = "Обязательства: ${dashboard.liabilities.size}",
                primary = true
            )
        }

        // 7. Monthly budget check-in
        if (mentionsBudgetCheckIn) {
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_BUDGET_CHECKIN,
                label = "Открыть сверку бюджета",
                subtitle = "Расходы и ежемесячные пополнения",
                primary = true
            )
        }

        // 8. Focused goal edit card when user is discussing a specific goal
        val focusedGoal = activeGoalId?.let { id -> goals.firstOrNull { it.goalId == id } }
        if (focusedGoal != null && focusedGoal.goalId != null) {
            val title = activeGoalName?.takeIf { it.isNotBlank() }
                ?: focusedGoal.goalName?.takeIf { it.isNotBlank() }
                ?: "цель"
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_GOAL_EDIT,
                label = "Изменить цель: $title",
                subtitle = "Сумма, срок и риск-профиль",
                goalId = focusedGoal.goalId,
                primary = candidates.none { it.primary }
            )
        }

        // 9. Welcome / Plan overview fallback -> launch Review Wizard
        if (candidates.isEmpty() && goals.isNotEmpty() &&
            (section == AdvisorCommandSection.START || section == AdvisorCommandSection.PLAN)
        ) {
            candidates += AdvisorUiAction(
                type = AdvisorUiActionType.OPEN_REVIEW_WIZARD,
                label = "Открыть разбор плана",
                subtitle = "Пошаговый просмотр всех ${goals.size} целей",
                primary = true
            )
        }

        val deduped = dedupeActions(candidates)
            .sortedByDescending { it.primary }
            .take(MAX_FALLBACK_ACTIONS)

        return if (deduped.isNotEmpty() && deduped.none { it.primary }) {
            listOf(deduped.first().copy(primary = true)) + deduped.drop(1)
        } else {
            deduped
        }
    }

    private fun computeBudgetAssessment(dashboard: ClientDashboardData?) = runCatching {
        val dash = dashboard ?: return@runCatching null
        val calc = dash.calculation ?: return@runCatching null
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = false)
        val overview = PresentationInsightsEngine.computePlanMonthlyOverview(dash, calc, wizard)
        PlanBudgetBalancerEngine.assess(overview, dash, calc)
    }.getOrNull()

    private fun dedupeActions(actions: List<AdvisorUiAction>): List<AdvisorUiAction> {
        val seen = LinkedHashSet<String>()
        return actions.filter { action ->
            val key = "${action.type.wireType}:${action.goalId ?: ""}:${action.prompt.orEmpty()}"
            seen.add(key)
        }
    }

    private fun containsAny(text: String, vararg needles: String): Boolean {
        return needles.any { text.contains(it) }
    }
}
