package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.data.model.TaxBenefitsSummary
import com.example.ui.dashboard.GoalPortfolioSummary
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
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import java.util.Locale

@Composable
fun DashboardOverviewSection(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    modifier: Modifier = Modifier
) {
    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()
    val consolidated = summary?.consolidatedPortfolio

    val assetsAllocationSlices = remember(consolidated, goals) {
        PortfolioAnalytics.buildConsolidatedInitialAllocation(summary, goals)
            .toAllocationSlices(colorOffset = 0, fallbackLabel = "Инструмент")
    }

    val cashFlowSlices = remember(consolidated, goals) {
        PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary, goals)
            .toAllocationSlices(colorOffset = 1, fallbackLabel = "Взнос")
    }

    val goalPortfolios = remember(goals) {
        PortfolioAnalytics.summarizeGoalPortfolios(goals)
    }

    val totalInit = consolidated?.totalInitialCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
    val totalMonthly = consolidated?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
        ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (goalPortfolios.isNotEmpty() && goalPortfolios.any {
                it.initialInstruments.isNotEmpty() || it.monthlyInstruments.isNotEmpty() || it.expectedYieldPercent != null
            }
        ) {
            PortfolioStrategyMatrixCard(portfolios = goalPortfolios)
        }

        if (assetsAllocationSlices.isNotEmpty()) {
            AllocationDonutChart(
                title = if (totalInit > 0.0) {
                    "Распределение стартового капитала"
                } else {
                    "Целевая структура портфеля"
                },
                subtitle = if (totalInit > 0.0) {
                    "Консолидированная аллокация по классам и инструментам"
                } else {
                    "Целевое соотношение инструментов по вашему плану"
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
                title = "Структура ежемесячных пополнений",
                subtitle = "Куда направляются регулярные взносы",
                centerTopLabel = "В мес.",
                centerValue = OnboardingFormatters.formatRub(totalMonthly),
                slices = cashFlowSlices
            )
        }

        if (goals.isNotEmpty()) {
            CapitalTrajectoryChart(goals = goals)
        }

        val goalsBenefitSum = remember(goals) { goals.sumOf(PortfolioAnalytics::effectiveTaxAndCofinancing) }
        val taxSummary = summary?.taxBenefitsSummary
        if (taxSummary != null) {
            TaxBenefitsBreakdownCard(taxBenefits = taxSummary)
        } else if (goalsBenefitSum > 0.0 || (summary?.totalStateBenefit ?: 0.0) > 0.0) {
            CompactStateSupportCard(
                totalSupport = summary?.totalStateBenefit ?: goalsBenefitSum,
                goals = goals
            )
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

@Composable
private fun PortfolioStrategyMatrixCard(
    portfolios: List<GoalPortfolioSummary>
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_portfolio_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PieChart,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Портфели по целям",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalOnBackground
                    )
                    Text(
                        text = "Стратегия, доходность и состав инструментов каждой цели",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }

            portfolios.forEachIndexed { idx, item ->
                if (idx > 0) {
                    HorizontalDivider(color = SubtleHairlineOutline)
                }
                val hasInit = item.initialInstruments.isNotEmpty()
                val hasMonthly = item.monthlyInstruments.isNotEmpty()
                val sameComposition = hasInit && hasMonthly &&
                    item.initialInstruments.map { (it.name ?: it.productType) to it.share?.toInt() } ==
                    item.monthlyInstruments.map { (it.name ?: it.productType) to it.share?.toInt() }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.goalName,
                                style = MaterialTheme.typography.titleSmall,
                                color = CharcoalOnBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.portfolioName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSageOnSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        item.expectedYieldPercent?.takeIf { it > 0.0 }?.let { y ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ParchmentGoldContainer,
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = "${OnboardingFormatters.formatPercent(y)} год.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = BrassSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (hasInit || hasMonthly) {
                        if (sameComposition) {
                            PortfolioInstrumentBlock(
                                sectionLabel = null,
                                instruments = item.monthlyInstruments
                            )
                        } else {
                            if (hasInit) {
                                PortfolioInstrumentBlock(
                                    sectionLabel = "Стартовый капитал",
                                    instruments = item.initialInstruments
                                )
                            }
                            if (hasMonthly) {
                                PortfolioInstrumentBlock(
                                    sectionLabel = "Ежемесячное пополнение",
                                    instruments = item.monthlyInstruments
                                )
                            }
                        }
                    } else if (item.monthlyReplenishment > 0.0 || item.initialCapital > 0.0) {
                        val flowText = buildList {
                            if (item.initialCapital > 0.0) add("Старт: ${OnboardingFormatters.formatRub(item.initialCapital)}")
                            if (item.monthlyReplenishment > 0.0) add("Взнос: ${OnboardingFormatters.formatRub(item.monthlyReplenishment)}/мес")
                        }.joinToString(" • ")
                        Text(
                            text = flowText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortfolioInstrumentBlock(
    sectionLabel: String?,
    instruments: List<PortfolioInstrumentLine>
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (!sectionLabel.isNullOrBlank()) {
            Text(
                text = sectionLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MutedSageOnSurfaceVariant
            )
        }
        val totalShare = instruments.sumOf { (it.share ?: 0.0).coerceAtLeast(0.0) }
            .takeIf { it > 0.0 } ?: instruments.size.toDouble()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            instruments.forEachIndexed { i, inst ->
                val weight = ((inst.share ?: 1.0).coerceAtLeast(0.5) / totalShare).toFloat()
                    .coerceAtLeast(0.05f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .height(6.dp)
                        .background(DashboardChartPalette[i % DashboardChartPalette.size])
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            instruments.forEachIndexed { i, inst ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(DashboardChartPalette[i % DashboardChartPalette.size])
                        )
                        Text(
                            text = inst.name ?: inst.productType ?: "Инструмент",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val rightParts = buildList {
                        inst.share?.let { add(OnboardingFormatters.formatPercent(it)) }
                        inst.yield?.takeIf { it > 0.0 }?.let { add("${OnboardingFormatters.formatPercent(it)} год.") }
                        inst.amount?.takeIf { it > 0.0 }?.let { add(OnboardingFormatters.formatRub(it)) }
                    }.joinToString(" • ")
                    Text(
                        text = rightParts,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStateSupportCard(
    totalSupport: Double,
    goals: List<CalculatedGoalResultDto>
) {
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Господдержка и вычеты",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalOnBackground
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer
                ) {
                    Text(
                        text = "+${OnboardingFormatters.formatRub(totalSupport)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrassSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            goals.forEach { goal ->
                val goalSupport = PortfolioAnalytics.effectiveTaxAndCofinancing(goal)
                if (goalSupport > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = goal.goalName ?: "Цель",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "+${OnboardingFormatters.formatRub(goalSupport)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaxBenefitsBreakdownCard(taxBenefits: TaxBenefitsSummary) {
    val pds = taxBenefits.pdsBenefits
    val iis = taxBenefits.iisBenefits
    val child = taxBenefits.childrenBenefits
    val nsj = taxBenefits.nsjBenefits
    val totals = taxBenefits.totals

    val hasAnyValue = listOfNotNull(
        pds?.totalDeductions,
        pds?.totalCofinancing,
        iis?.totalDeductions,
        child?.totalDeductions,
        nsj?.totalDeductions,
        totals?.totalStateBenefits
    ).any { it > 0.0 }
    if (!hasAnyValue) return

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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Господдержка и вычеты",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalOnBackground
                    )
                }
                totals?.totalStateBenefits?.takeIf { it > 0.0 }?.let { total ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ParchmentGoldContainer
                    ) {
                        Text(
                            text = "+${OnboardingFormatters.formatRub(total)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrassSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (pds != null && ((pds.totalCofinancing ?: 0.0) > 0.0 || (pds.totalDeductions ?: 0.0) > 0.0)) {
                BenefitLineItem(
                    label = "ПДС: софинансирование от государства",
                    value2026 = pds.cofinancing2026,
                    total = pds.totalCofinancing
                )
                BenefitLineItem(
                    label = "ПДС: налоговый вычет",
                    value2026 = pds.deduction2026,
                    total = pds.totalDeductions
                )
            }
            if (iis != null && (iis.totalDeductions ?: 0.0) > 0.0) {
                BenefitLineItem(
                    label = "ИИС: налоговый вычет",
                    value2026 = iis.deduction2026,
                    total = iis.totalDeductions
                )
            }
            if (nsj != null && (nsj.totalDeductions ?: 0.0) > 0.0) {
                BenefitLineItem(
                    label = "НСЖ: социальный вычет",
                    value2026 = nsj.deduction2026,
                    total = nsj.totalDeductions
                )
            }
            if (child != null && (child.totalDeductions ?: 0.0) > 0.0) {
                BenefitLineItem(
                    label = "Стандартный вычет на детей",
                    value2026 = child.deduction2026,
                    total = child.totalDeductions
                )
            }

            totals?.let { t ->
                HorizontalDivider(color = SubtleHairlineOutline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "В 2026 году",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant
                        )
                        val sum2026 = (t.deduction2026 ?: 0.0) + (t.cofinancing2026 ?: 0.0)
                        Text(
                            text = OnboardingFormatters.formatRub(sum2026),
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "За весь горизонт плана",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(t.totalStateBenefits),
                            style = MaterialTheme.typography.titleSmall,
                            color = CharcoalOnBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BenefitLineItem(
    label: String,
    value2026: Double?,
    total: Double?
) {
    if ((total ?: 0.0) <= 0.0 && (value2026 ?: 0.0) <= 0.0) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = CharcoalOnBackground
            )
            value2026?.takeIf { it > 0.0 }?.let {
                Text(
                    text = "в т.ч. 2026: +${OnboardingFormatters.formatRub(it)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageOnSurfaceVariant
                )
            }
        }
        Text(
            text = "+${OnboardingFormatters.formatRub(total)}",
            style = MaterialTheme.typography.titleSmall,
            color = EmeraldPrimary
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
