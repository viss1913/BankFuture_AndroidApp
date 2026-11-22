package com.example.ui.onboarding.goals

import com.example.ui.onboarding.OnboardingFormState
import com.example.util.OnboardingFormatters
import kotlin.math.roundToLong

enum class ReserveRuleReason {
    THREE_MONTHS_EXPENSES,
    TWENTY_PERCENT_CAPITAL,
    CAPPED_SIX_MONTHS_INCOME,
    NO_CAPITAL
}

data class ReserveRecommendation(
    val recommendedAmount: Double,
    val expensesThreeMonths: Double,
    val twentyPercentCapital: Double,
    val sixMonthsIncome: Double,
    val totalCapital: Double,
    val ruleReason: ReserveRuleReason,
    val explanationText: String
)

object FinancialReserveAdvisor {

    fun calculateRecommendation(state: OnboardingFormState): ReserveRecommendation {
        return calculateRecommendation(
            monthlyExpenses = state.totalMonthlyExpenses,
            monthlyIncome = state.householdMonthlyIncome,
            totalCapital = state.monetaryCapitalTotal
        )
    }

    fun calculateRecommendation(
        monthlyExpenses: Double,
        monthlyIncome: Double,
        totalCapital: Double
    ): ReserveRecommendation {
        val safeExpenses = monthlyExpenses.coerceAtLeast(0.0)
        val safeIncome = monthlyIncome.coerceAtLeast(0.0)
        val safeCapital = totalCapital.coerceAtLeast(0.0)

        val expensesThreeMonths = (safeExpenses * 3.0).roundToLong().toDouble()
        val twentyPercentCapital = (safeCapital * 0.20).roundToLong().toDouble()
        val sixMonthsIncome = (safeIncome * 6.0).roundToLong().toDouble()

        if (safeCapital <= 0.0) {
            return ReserveRecommendation(
                recommendedAmount = 0.0,
                expensesThreeMonths = expensesThreeMonths,
                twentyPercentCapital = 0.0,
                sixMonthsIncome = sixMonthsIncome,
                totalCapital = 0.0,
                ruleReason = ReserveRuleReason.NO_CAPITAL,
                explanationText = "Сейчас денежный капитал не указан (0 ₽), поэтому стартовый резерв равен 0 ₽. При желании задайте сумму резерва вручную или откажитесь от этого шага."
            )
        }

        if (safeExpenses > 0.0 && expensesThreeMonths < twentyPercentCapital) {
            return ReserveRecommendation(
                recommendedAmount = expensesThreeMonths,
                expensesThreeMonths = expensesThreeMonths,
                twentyPercentCapital = twentyPercentCapital,
                sixMonthsIncome = sixMonthsIncome,
                totalCapital = safeCapital,
                ruleReason = ReserveRuleReason.THREE_MONTHS_EXPENSES,
                explanationText = "Расходы за 3 месяца (${OnboardingFormatters.formatRub(expensesThreeMonths)}) меньше 20% вашего капитала (${OnboardingFormatters.formatRub(twentyPercentCapital)}). Рекомендуем выделить в ликвидный резерв ровно 3 месяца расходов — остальной капитал может работать на цели."
            )
        }

        val cappedByIncome = sixMonthsIncome > 0.0 && twentyPercentCapital > sixMonthsIncome
        val recommended = if (cappedByIncome) sixMonthsIncome else twentyPercentCapital
        val explanation = if (cappedByIncome) {
            "20% от капитала (${OnboardingFormatters.formatRub(twentyPercentCapital)}) превышает 6 месяцев дохода (${OnboardingFormatters.formatRub(sixMonthsIncome)}), поэтому ограничиваем ликвидный резерв суммой за 6 месяцев дохода."
        } else if (safeExpenses > 0.0) {
            "3 месяца расходов (${OnboardingFormatters.formatRub(expensesThreeMonths)}) не меньше 20% от капитала (${OnboardingFormatters.formatRub(twentyPercentCapital)}), поэтому оптимальный ликвидный резерв — 20% от всего капитала."
        } else {
            "Расходы не указаны, поэтому ориентируемся на 20% от всего капитала (не более 6 месяцев дохода)."
        }

        return ReserveRecommendation(
            recommendedAmount = recommended,
            expensesThreeMonths = expensesThreeMonths,
            twentyPercentCapital = twentyPercentCapital,
            sixMonthsIncome = sixMonthsIncome,
            totalCapital = safeCapital,
            ruleReason = if (cappedByIncome) {
                ReserveRuleReason.CAPPED_SIX_MONTHS_INCOME
            } else {
                ReserveRuleReason.TWENTY_PERCENT_CAPITAL
            },
            explanationText = explanation
        )
    }

    fun buildAthenaPrompt(state: OnboardingFormState): String {
        val name = state.firstName.trim()
        val greeting = if (name.isNotBlank()) "$name, " else ""
        val rec = calculateRecommendation(state)

        return when {
            state.reserveDeclined -> {
                "Поняла${if (name.isNotBlank()) ", $name" else ""}: отдельный финансовый резерв сейчас не формируем. При желании его можно вернуть в любой момент перед переходом к риск-профилю."
            }
            rec.ruleReason == ReserveRuleReason.NO_CAPITAL -> {
                "${greeting}свободный денежный капитал пока не указан, поэтому стартовый ликвидный резерв — 0 ₽. Можете указать желаемую сумму накопления и комментарий либо отказаться от резерва."
            }
            else -> {
                "${greeting}предлагаю зафиксировать ликвидный финансовый резерв в размере ${OnboardingFormatters.formatRub(rec.recommendedAmount)}. ${rec.explanationText} Вы можете изменить сумму, добавить комментарий или отказаться."
            }
        }
    }
}
