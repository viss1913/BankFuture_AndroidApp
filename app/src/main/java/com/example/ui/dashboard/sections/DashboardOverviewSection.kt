package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.dashboard.ConsolidatedInstrumentRow
import com.example.ui.dashboard.PlanStateBenefits
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.components.AllocationDonutChart
import com.example.ui.dashboard.components.AllocationSlice
import com.example.ui.dashboard.components.CapitalTrajectoryChart
import com.example.ui.dashboard.components.DashboardChartPalette
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DashboardOverviewSection(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    modifier: Modifier = Modifier
) {
    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()
    val consolidated = summary?.consolidatedPortfolio

    val consolidatedRows = remember(summary, goals) {
        PortfolioAnalytics.buildConsolidatedPortfolioRows(summary, goals)
    }

    val assetsAllocationSlices = remember(consolidated, goals) {
        PortfolioAnalytics.buildConsolidatedInitialAllocation(summary, goals)
            .toAllocationSlices(colorOffset = 0, fallbackLabel = "Инструмент")
    }

    val cashFlowSlices = remember(consolidated, goals) {
        PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary, goals)
            .toAllocationSlices(colorOffset = 1, fallbackLabel = "Взнос")
    }

    val totalInit = consolidated?.totalInitialCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
    val totalMonthly = consolidated?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
        ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)

    val weightedYield = remember(goals) {
        val pairs = goals.mapNotNull { g ->
            val y = PortfolioAnalytics.effectiveGoalYieldPercent(g)?.takeIf { it > 0.0 } ?: return@mapNotNull null
            val w = PortfolioAnalytics.effectiveTargetOrProjectedCapital(g).coerceAtLeast(1.0)
            w to y
        }
        val totalW = pairs.sumOf { it.first }
        if (totalW > 0.0) pairs.sumOf { it.first * it.second } / totalW else null
    }

    val stateBenefits = remember(summary, goals) {
        PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Consolidated Final Portfolio card ONLY (no per-goal portfolios!)
        if (consolidatedRows.isNotEmpty()) {
            ConsolidatedFinalPortfolioCard(
                rows = consolidatedRows,
                totalInitial = totalInit,
                totalMonthly = totalMonthly,
                weightedYieldPercent = weightedYield
            )
        }

        if (assetsAllocationSlices.isNotEmpty()) {
            AllocationDonutChart(
                title = if (totalInit > 0.0) {
                    "Итоговый портфель • Стартовый капитал"
                } else {
                    "Целевая структура итогового портфеля"
                },
                subtitle = if (totalInit > 0.0) {
                    "Единое распределение стартовой суммы по всем целям"
                } else {
                    "Единое соотношение инструментов по плану"
                },
                centerTopLabel = if (totalInit > 0.0) "Старт" else "Микс",
                centerValue = if (totalInit > 0.0) {
                    OnboardingFormatters.formatRub(totalInit)
                } else {
                    "100%"
                },
                slices = assetsAllocationSlices
            )
        }

        if (cashFlowSlices.isNotEmpty()) {
            AllocationDonutChart(
                title = "Итоговый портфель • Пополнения в месяц",
                subtitle = "Куда направляются ежемесячные взносы по всем целям",
                centerTopLabel = "В мес.",
                centerValue = OnboardingFormatters.formatRub(totalMonthly),
                slices = cashFlowSlices
            )
        }

        if (goals.isNotEmpty()) {
            CapitalTrajectoryChart(goals = goals)
        }

        // Only show verified state benefits card if real benefits > 0 (never phantom PDS on stocks/bonds!)
        if (stateBenefits.total > 0.0) {
            VerifiedStateBenefitsCard(benefits = stateBenefits)
        }

        dashboard.riskProfileResult?.let { riskRes ->
            val explanation = riskRes.explanation
            val resolvedCode = riskRes.riskProfileExtended ?: riskRes.riskProfile
            val hasScores = riskRes.baseScore != null || riskRes.behaviorScore != null || riskRes.finalScore != null
            if (explanation != null || hasScores || !resolvedCode.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PureCardSurface,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = explanation?.title ?: "Аналитика риск-профиля",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CharcoalOnBackground
                                )
                            }
                            if (!resolvedCode.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MintSageContainer
                                ) {
                                    Text(
                                        text = RiskProfileAdvisor.labelRu(resolvedCode),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (hasScores) {
                            val scoreParts = buildList {
                                riskRes.baseScore?.let {
                                    add("Базовая ёмкость: ${String.format(Locale.US, "%.2f", it)}")
                                }
                                riskRes.behaviorScore?.let { b ->
                                    val coef = riskRes.behaviorCoefficient?.let { c ->
                                        " (×${String.format(Locale.US, "%.2f", c)})"
                                    }.orEmpty()
                                    add("Поведение: ${String.format(Locale.US, "%.2f", b)}$coef")
                                }
                                riskRes.finalScore?.let {
                                    add("Итог: ${String.format(Locale.US, "%.2f", it)}")
                                }
                            }
                            Text(
                                text = scoreParts.joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary
                            )
                        }
                        explanation?.summary?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                        if (explanation?.keyFactors?.isNotEmpty() == true) {
                            HorizontalDivider(color = SubtleHairlineOutline)
                            Text(
                                text = "Ключевые факторы",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary
                            )
                            explanation.keyFactors.forEach { factor ->
                                Text(
                                    text = "• $factor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSageOnSurfaceVariant
                                )
                            }
                        }
                        if (explanation?.recommendations?.isNotEmpty() == true) {
                            HorizontalDivider(color = SubtleHairlineOutline)
                            Text(
                                text = "Рекомендации",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary
                            )
                            explanation.recommendations.forEach { rec ->
                                Text(
                                    text = "• $rec",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalOnBackground
                                )
                            }
                        }
                        explanation?.caution?.takeIf { it.isNotBlank() }?.let { caution ->
                            Text(
                                text = caution,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Budget Reality Check for the main dashboard:
 * compares household income & fixed expenses against total monthly PFP contributions.
 */
@Composable
fun DashboardBudgetHealthCard(
    dashboard: ClientDashboardData,
    totalPlanMonthly: Double,
    modifier: Modifier = Modifier
) {
    val income = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
        .coerceAtLeast(0.0)
    if (income <= 0.0 || totalPlanMonthly <= 0.0) return

    val fixedExpenses = (dashboard.expenses.sumOf { it.amount }.coerceAtLeast(0.0) +
        dashboard.liabilities.sumOf { it.monthlyPayment }.coerceAtLeast(0.0))
        .coerceAtLeast(0.0)
    val freeBeforePlan = income - fixedExpenses
    val balanceAfterPlan = freeBeforePlan - totalPlanMonthly
    val isDeficit = balanceAfterPlan < -1.0
    val isTight = !isDeficit && freeBeforePlan > 0.0 && (totalPlanMonthly / freeBeforePlan) >= 0.80

    val badgeBg = when {
        isDeficit -> TerracottaError.copy(alpha = 0.14f)
        isTight -> ParchmentGoldContainer
        else -> MintSageContainer
    }
    val badgeFg = when {
        isDeficit -> TerracottaError
        isTight -> BrassSecondary
        else -> EmeraldPrimary
    }
    val badgeText = when {
        isDeficit -> "Дефицит ${OnboardingFormatters.formatRub(abs(balanceAfterPlan))}/мес"
        isTight -> "Плотный бюджет"
        else -> "Комфортно"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, if (isDeficit) TerracottaError.copy(alpha = 0.35f) else SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_budget_health_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (isDeficit) TerracottaError else EmeraldPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "Нагрузка на бюджет",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeFg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BudgetMiniPill(
                    label = "Свободно",
                    value = OnboardingFormatters.formatRub(freeBeforePlan.coerceAtLeast(0.0)),
                    modifier = Modifier.weight(1f)
                )
                BudgetMiniPill(
                    label = "На цели",
                    value = OnboardingFormatters.formatRub(totalPlanMonthly),
                    valueColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
                BudgetMiniPill(
                    label = if (isDeficit) "Не хватает" else "Остаётся",
                    value = OnboardingFormatters.formatRub(abs(balanceAfterPlan)),
                    valueColor = if (isDeficit) TerracottaError else EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isDeficit) {
                Text(
                    text = "Пополнения по всем целям сейчас выше свободного остатка — стоит увеличить срок самой крупной цели или пересчитать приоритеты.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7D2D1E)
                )
            }
        }
    }
}

@Composable
private fun BudgetMiniPill(
    label: String,
    value: String,
    valueColor: Color = CharcoalOnBackground,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(0.8.dp, SubtleHairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MutedSageOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                ),
                color = valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Unified Consolidated Final Portfolio card (replaces per-goal portfolios).
 * Displays all instruments aggregated across the entire plan with start capital, monthly flow, and yield.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsolidatedFinalPortfolioCard(
    rows: List<ConsolidatedInstrumentRow>,
    totalInitial: Double,
    totalMonthly: Double,
    weightedYieldPercent: Double?
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_consolidated_portfolio_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PieChart,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Итоговый портфель",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground
                        )
                        Text(
                            text = "Консолидированный состав по всем целям плана",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }
                weightedYieldPercent?.takeIf { it > 0.0 }?.let { y ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ParchmentGoldContainer,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = "~${OnboardingFormatters.formatPercent(y)} год.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = BrassSecondary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Summary strip: Start + Monthly totals
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BudgetMiniPill(
                    label = "Стартовый капитал",
                    value = OnboardingFormatters.formatRub(totalInitial),
                    modifier = Modifier.weight(1f)
                )
                BudgetMiniPill(
                    label = "Пополнение / мес",
                    value = if (totalMonthly > 0.0) "${OnboardingFormatters.formatRub(totalMonthly)}/мес" else "0 ₽/мес",
                    valueColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Stacked horizontal allocation bar
            val barWeights = rows.map { r ->
                val raw = when {
                    totalMonthly > 0.0 && r.monthlySharePercent > 0.0 -> r.monthlySharePercent
                    r.initialSharePercent > 0.0 -> r.initialSharePercent
                    else -> 1.0
                }
                raw.coerceAtLeast(1.0)
            }
            val barSum = barWeights.sum().coerceAtLeast(1.0)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                rows.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .weight((barWeights[idx] / barSum).toFloat().coerceAtLeast(0.05f))
                            .height(8.dp)
                            .background(DashboardChartPalette[idx % DashboardChartPalette.size])
                    )
                }
            }

            // Consolidated per-instrument rows
            rows.forEachIndexed { idx, row ->
                if (idx > 0) {
                    HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.75f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(DashboardChartPalette[idx % DashboardChartPalette.size])
                            )
                            Text(
                                text = row.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CharcoalOnBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        row.yieldPercent?.takeIf { it > 0.0 }?.let { y ->
                            Text(
                                text = "${OnboardingFormatters.formatPercent(y)} год.",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = BrassSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (row.initialAmount > 0.0 || row.initialSharePercent > 0.0) {
                            val initText = buildString {
                                append("Старт: ")
                                if (row.initialAmount > 0.0) {
                                    append(OnboardingFormatters.formatRub(row.initialAmount))
                                    if (row.initialSharePercent > 0.0) {
                                        append(" (${row.initialSharePercent.roundToInt()}%)")
                                    }
                                } else {
                                    append("${row.initialSharePercent.roundToInt()}%")
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = WarmStoneSurfaceVariant.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = initText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CharcoalOnBackground,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (row.monthlyAmount > 0.0 || row.monthlySharePercent > 0.0) {
                            val monthlyText = buildString {
                                append("В месяц: ")
                                if (row.monthlyAmount > 0.0) {
                                    append("${OnboardingFormatters.formatRub(row.monthlyAmount)}/мес")
                                    if (row.monthlySharePercent > 0.0) {
                                        append(" (${row.monthlySharePercent.roundToInt()}%)")
                                    }
                                } else {
                                    append("${row.monthlySharePercent.roundToInt()}%")
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MintSageContainer.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = monthlyText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifiedStateBenefitsCard(benefits: PlanStateBenefits) {
    if (benefits.total <= 0.0) return

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_verified_benefits_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = benefits.summaryBadgeTitle(),
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalOnBackground
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer
                ) {
                    Text(
                        text = "+${OnboardingFormatters.formatRub(benefits.total)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrassSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (benefits.pdsCofinancing > 0.0) {
                BenefitLineItem("ПДС: софинансирование от государства", benefits.pdsCofinancing)
            }
            if (benefits.pdsDeduction > 0.0) {
                BenefitLineItem("ПДС: налоговый вычет", benefits.pdsDeduction)
            }
            if (benefits.iisDeduction > 0.0) {
                BenefitLineItem("ИИС: налоговый вычет", benefits.iisDeduction)
            }
            if (benefits.nsjDeduction > 0.0) {
                BenefitLineItem("НСЖ: социальный вычет", benefits.nsjDeduction)
            }
            if (benefits.childrenDeduction > 0.0) {
                BenefitLineItem("Стандартный вычет на детей", benefits.childrenDeduction)
            }
            if (benefits.uncategorizedTaxDeduction > 0.0) {
                BenefitLineItem("Налоговые вычеты по плану", benefits.uncategorizedTaxDeduction)
            }

            if (benefits.year2026Total > 0.0) {
                HorizontalDivider(color = SubtleHairlineOutline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Оценка возврата в ближайший год",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                    Text(
                        text = "+${OnboardingFormatters.formatRub(benefits.year2026Total)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun BenefitLineItem(
    label: String,
    total: Double
) {
    if (total <= 0.0) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CharcoalOnBackground,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = "+${OnboardingFormatters.formatRub(total)}",
            style = MaterialTheme.typography.titleSmall,
            color = EmeraldPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun List<PortfolioInstrumentLine>.toAllocationSlices(
    colorOffset: Int,
    fallbackLabel: String
): List<AllocationSlice> = mapIndexed { idx, line ->
    AllocationSlice(
        name = line.name ?: "$fallbackLabel #${idx + 1}",
        sharePercent = line.share ?: 0.0,
        amount = line.amount,
        yieldPercent = line.yield,
        shortTermYield = line.shortTermYield,
        productType = line.productType,
        color = DashboardChartPalette[(idx + colorOffset) % DashboardChartPalette.size]
    )
}
