package com.example.ui.dashboard

import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.util.OnboardingFormatters

data class AthenaPlanInsight(
    val badge: String,
    val title: String,
    val detail: String
)

data class DashboardAthenaBrief(
    val headline: String,
    val narrative: String,
    val insights: List<AthenaPlanInsight>
)

object DashboardAthenaAdvisor {

    fun buildBrief(
        dashboard: ClientDashboardData,
        calculation: CalculationResponse?
    ): DashboardAthenaBrief {
        val goals = calculation?.goals.orEmpty()
        val summary = calculation?.summary

        val totalCapital = summary?.totalCapital
            ?: goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
        val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment
            ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val stateBenefits = PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
        val totalBenefit = stateBenefits.total

        val firstName = extractFirstName(dashboard.displayName)
        val greeting = if (firstName != null) "$firstName, " else ""

        val householdIncome = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
            .coerceAtLeast(0.0)
        val totalExpenses = (dashboard.expenses.sumOf { it.amount } +
            dashboard.liabilities.sumOf { it.monthlyPayment }).coerceAtLeast(0.0)
        val freeCashflow = (householdIncome - totalExpenses).coerceAtLeast(0.0)

        val resolvedRiskCode = dashboard.riskProfileResult?.riskProfileExtended
            ?: dashboard.riskProfileResult?.riskProfile
            ?: goals.firstOrNull { !it.riskProfileExtended.isNullOrBlank() || !it.riskProfile.isNullOrBlank() }
                ?.let { it.riskProfileExtended ?: it.riskProfile }
        val riskLabel = resolvedRiskCode?.let { RiskProfileAdvisor.labelRu(it) } ?: "Сбалансированный"

        val hasReserve = goals.any(PortfolioAnalytics::isReserveGoal)
        val hasLife = goals.any(PortfolioAnalytics::isLifeGoal)
        val hasLegacy = goals.any(PortfolioAnalytics::isInheritanceGoal)
        val hasPassive = goals.any(PortfolioAnalytics::isPassiveIncomeGoal)
        val hasGap = goals.any {
            it.summary?.status.equals("GAP", ignoreCase = true) ||
                ((it.financials?.capitalGap ?: 0.0) > 0.0)
        }

        val headline = when {
            goals.isEmpty() -> "Персональный контур Family Office"
            hasGap -> "План сформирован — есть точки усиления"
            else -> "Ваша семейная стратегия капитала готова"
        }

        val narrative = buildString {
            if (goals.isEmpty()) {
                append("${greeting}данные вашего профиля загружены. Добавьте финансовые цели или пересчитайте ПФП, чтобы я собрала структуру портфелей и прогноз капитала.")
            } else {
                append("${greeting}я собрала персональный план по ${goalsCountPhrase(goals.size)} с прогнозным капиталом ${OnboardingFormatters.formatRub(totalCapital)}. ")
                if (totalMonthly > 0.0) {
                    if (freeCashflow > 0.0) {
                        val freeShare = ((totalMonthly / freeCashflow) * 100.0).toInt().coerceIn(1, 999)
                        append("Рекомендуемый ежемесячный взнос ${OnboardingFormatters.formatRub(totalMonthly)} составляет $freeShare% от свободного денежного потока (остатка после обязательных расходов)")
                        if (freeShare <= 100) {
                            append(" и оставляет комфортный запас в бюджете. ")
                        } else {
                            append(" — вы можете скорректировать взносы или сроки целей в пошаговом обзоре. ")
                        }
                    } else {
                        append("Регулярное пополнение по плану — ${OnboardingFormatters.formatRub(totalMonthly)} в месяц. ")
                    }
                }
                val shieldParts = buildList {
                    if (hasReserve) add("ликвидная подушка безопасности")
                    if (hasLife) add("защита жизни")
                    if (hasLegacy) add("наследственный контур")
                    if (hasPassive) add("капитал для рентного дохода")
                }
                if (shieldParts.isNotEmpty()) {
                    append("В контур Family Office включены ${shieldParts.joinToString(", ")}. ")
                }
                if (totalBenefit > 0.0) {
                    val benefitDetails = stateBenefits.shortComponentsLabel()
                        .takeIf { it.isNotBlank() } ?: "налоговые вычеты"
                    append("Дополнительно план задействует $benefitDetails на ${OnboardingFormatters.formatRub(totalBenefit)}.")
                } else {
                    append("Ниже — карточки ваших целей с ключевыми суммами и итоговый портфель.")
                }
            }
        }.trim()

        val initialAlloc = PortfolioAnalytics.buildConsolidatedInitialAllocation(summary, goals)
        val monthlyAlloc = PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary, goals)
        val combinedInstruments = if (monthlyAlloc.isNotEmpty()) monthlyAlloc else initialAlloc
        val avgYield = goals.mapNotNull(PortfolioAnalytics::effectiveGoalYieldPercent)
            .takeIf { it.isNotEmpty() }
            ?.average()

        val insights = buildList {
            val topInstruments = combinedInstruments.take(2).joinToString(" • ") { inst ->
                val pct = inst.share?.let { "${it.toInt()}%" }.orEmpty()
                listOfNotNull(inst.name, pct.takeIf { it.isNotBlank() }).joinToString(" ")
            }
            add(
                AthenaPlanInsight(
                    badge = "Портфель",
                    title = riskLabel,
                    detail = buildString {
                        if (avgYield != null && avgYield > 0.0) {
                            append("Средняя доходность ~${OnboardingFormatters.formatPercent(avgYield)}")
                        } else {
                            append("Диверсификация по риск-профилю")
                        }
                        if (topInstruments.isNotBlank()) {
                            append(" • $topInstruments")
                        }
                    }
                )
            )

            if (totalMonthly > 0.0) {
                val loadText = if (freeCashflow > 0.0) {
                    if (totalMonthly <= freeCashflow) {
                        "Остаток после взносов: ${OnboardingFormatters.formatRub(freeCashflow - totalMonthly)}/мес"
                    } else {
                        "Превышает текущий остаток бюджета — можно скорректировать горизонт целей"
                    }
                } else {
                    "Равномерное распределение взносов по целям"
                }
                add(
                    AthenaPlanInsight(
                        badge = "Денежный поток",
                        title = "${OnboardingFormatters.formatRub(totalMonthly)}/мес",
                        detail = loadText
                    )
                )
            }

            if (totalBenefit > 0.0) {
                val components = stateBenefits.shortComponentsLabel()
                    .replaceFirstChar { it.uppercase() }
                    .ifBlank { "Налоговые вычеты по инструментам плана" }
                add(
                    AthenaPlanInsight(
                        badge = "Господдержка",
                        title = "+${OnboardingFormatters.formatRub(totalBenefit)}",
                        detail = components
                    )
                )
            } else if (hasReserve || hasLife || hasLegacy) {
                add(
                    AthenaPlanInsight(
                        badge = "Защита семьи",
                        title = listOfNotNull(
                            if (hasReserve) "Резерв" else null,
                            if (hasLife) "Страхование" else null,
                            if (hasLegacy) "Наследство" else null
                        ).joinToString(" • "),
                        detail = "Семейный капитал защищён от непредвиденных сценариев"
                    )
                )
            }
        }

        return DashboardAthenaBrief(
            headline = headline,
            narrative = narrative,
            insights = insights
        )
    }

    private fun extractFirstName(displayName: String): String? {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        // displayName is usually "Фамилия Имя Отчество"
        val candidate = if (parts.size >= 2) parts[1] else parts[0]
        return candidate.takeIf { !it.startsWith("Клиент", ignoreCase = true) && !it.contains("@") }
    }

    private fun goalsCountPhrase(count: Int): String {
        val mod100 = count % 100
        val mod10 = count % 10
        val word = when {
            mod100 in 11..14 -> "целям"
            mod10 == 1 -> "цели"
            else -> "целям"
        }
        return "$count $word"
    }
}
