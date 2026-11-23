package com.example.ui.onboarding.goals

import com.example.ui.onboarding.OnboardingFormState
import com.example.util.OnboardingFormatters
import kotlin.math.roundToLong

data class LifeProtectionRecommendation(
    val isEligible: Boolean,
    val clientAge: Int?,
    val monthlySurplus: Double,
    val rawCalculatedLimit: Double,
    val recommendedLimit: Double,
    val recommendedTermYears: Int,
    val wasCappedAtMax: Boolean,
    val ineligibilityReason: String?,
    val explanationText: String
)

object LifeProtectionAdvisor {

    const val MIN_AGE_EXCLUSIVE = 55
    const val MIN_ASSETS_RUB = 500_000.0
    const val MIN_LIMIT_RUB = 300_000.0
    const val MAX_LIMIT_RUB = 5_000_000.0
    const val SURPLUS_SHARE = 0.10
    const val HORIZON_YEARS = 20

    fun calculateRecommendation(state: OnboardingFormState): LifeProtectionRecommendation {
        return calculateRecommendation(
            age = state.age,
            monthlyIncome = state.householdMonthlyIncome,
            monthlyExpenses = state.totalMonthlyExpenses,
            gender = state.gender,
            assetsTotal = state.assetsTotal
        )
    }

    fun calculateRecommendation(
        age: Int?,
        monthlyIncome: Double,
        monthlyExpenses: Double,
        gender: String? = null,
        assetsTotal: Double = 0.0
    ): LifeProtectionRecommendation {
        val monthlySurplus = (monthlyIncome - monthlyExpenses).coerceAtLeast(0.0)
        val rawLimit = (monthlySurplus * SURPLUS_SHARE * 12.0 * HORIZON_YEARS)
            .roundToLong()
            .toDouble()

        val isElderly = SmartGoalAdvisorEngine.isElderlyClient(gender = gender, age = age)
        if (age == null || age >= MIN_AGE_EXCLUSIVE || isElderly) {
            return LifeProtectionRecommendation(
                isEligible = false,
                clientAge = age,
                monthlySurplus = monthlySurplus,
                rawCalculatedLimit = rawLimit,
                recommendedLimit = 0.0,
                recommendedTermYears = 10,
                wasCappedAtMax = false,
                ineligibilityReason = if (gender == "female") {
                    "Возраст 51 год и старше"
                } else {
                    "Возраст 55 лет и старше"
                },
                explanationText = ""
            )
        }

        if (assetsTotal < MIN_ASSETS_RUB) {
            return LifeProtectionRecommendation(
                isEligible = false,
                clientAge = age,
                monthlySurplus = monthlySurplus,
                rawCalculatedLimit = rawLimit,
                recommendedLimit = 0.0,
                recommendedTermYears = 10,
                wasCappedAtMax = false,
                ineligibilityReason = "Сумма активов менее 500 000 ₽",
                explanationText = ""
            )
        }

        if (rawLimit < MIN_LIMIT_RUB) {
            return LifeProtectionRecommendation(
                isEligible = false,
                clientAge = age,
                monthlySurplus = monthlySurplus,
                rawCalculatedLimit = rawLimit,
                recommendedLimit = 0.0,
                recommendedTermYears = 10,
                wasCappedAtMax = false,
                ineligibilityReason = "Расчётный лимит ниже 300 000 ₽",
                explanationText = ""
            )
        }

        val capped = rawLimit > MAX_LIMIT_RUB
        val finalLimit = minOf(rawLimit, MAX_LIMIT_RUB)
        val defaultTerm = (MIN_AGE_EXCLUSIVE - age).coerceIn(5, HORIZON_YEARS)

        val explanation = if (capped) {
            "10% от профицита семьи за 20 лет составляет ${OnboardingFormatters.formatRub(rawLimit)} — ограничиваем программу максимальным лимитом 5 000 000 ₽."
        } else {
            "Рассчитано как 10% от свободного профицита семьи (${OnboardingFormatters.formatRub(monthlySurplus)}/мес) за 20 лет — это ${OnboardingFormatters.formatRub(finalLimit)} страховой защиты."
        }

        return LifeProtectionRecommendation(
            isEligible = true,
            clientAge = age,
            monthlySurplus = monthlySurplus,
            rawCalculatedLimit = rawLimit,
            recommendedLimit = finalLimit,
            recommendedTermYears = defaultTerm,
            wasCappedAtMax = capped,
            ineligibilityReason = null,
            explanationText = explanation
        )
    }

    fun buildAthenaPrompt(state: OnboardingFormState): String {
        val name = state.firstName.trim()
        val greeting = if (name.isNotBlank()) "$name, " else ""
        val rec = calculateRecommendation(state)

        return when {
            state.lifeProtectionDeclined -> {
                "Поняла${if (name.isNotBlank()) ", $name" else ""}: цель «Защита жизни и здоровья» не добавляем. При желании можете вернуть её или сразу перейти к риск-профилю."
            }
            rec.wasCappedAtMax -> {
                "${greeting}пока вы активно формируете капитал, важно защитить семью и ваш доход. По профициту семьи рекомендуем максимальный лимит защиты жизни и здоровья — 5 000 000 ₽. Добавим эту цель?"
            }
            else -> {
                "${greeting}пока капитал ещё растёт, стоит защитить главный источник дохода — вашу жизнь и здоровье. Предлагаю добавить цель «Защита жизни и здоровья» с лимитом ${OnboardingFormatters.formatRub(rec.recommendedLimit)} — можете принять, подправить сумму или отказаться."
            }
        }
    }
}
