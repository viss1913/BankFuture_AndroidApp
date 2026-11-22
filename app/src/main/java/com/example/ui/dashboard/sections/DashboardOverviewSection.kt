package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.data.model.TaxBenefitsSummary
import com.example.ui.dashboard.components.AllocationDonutChart
import com.example.ui.dashboard.components.AllocationSlice
import com.example.ui.dashboard.components.CapitalTrajectoryChart
import com.example.ui.dashboard.components.DashboardChartPalette
import com.example.util.OnboardingFormatters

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
        val rawInstruments = consolidated?.assetsAllocation?.takeIf { it.isNotEmpty() }
            ?: collectFallbackInstruments(goals)
        rawInstruments.mapIndexed { idx, line ->
            AllocationSlice(
                name = line.name ?: "Инструмент #${idx + 1}",
                sharePercent = line.share ?: 0.0,
                amount = line.amount,
                yieldPercent = line.yield,
                shortTermYield = line.shortTermYield,
                productType = line.productType,
                color = DashboardChartPalette[idx % DashboardChartPalette.size]
            )
        }
    }

    val cashFlowSlices = remember(consolidated) {
        consolidated?.cashFlowAllocation.orEmpty().mapIndexed { idx, line ->
            AllocationSlice(
                name = line.name ?: "Взнос #${idx + 1}",
                sharePercent = line.share ?: 0.0,
                amount = line.amount,
                yieldPercent = line.yield,
                shortTermYield = line.shortTermYield,
                productType = line.productType,
                color = DashboardChartPalette[(idx + 1) % DashboardChartPalette.size]
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (goals.isNotEmpty()) {
            CapitalTrajectoryChart(goals = goals)
        }

        if (assetsAllocationSlices.isNotEmpty()) {
            val totalInit = consolidated?.totalInitialCapital
                ?: goals.sumOf { it.summary?.initialCapital ?: 0.0 }
            AllocationDonutChart(
                title = "Распределение стартового капитала",
                subtitle = "Консолидированная аллокация по классам и инструментам",
                centerTopLabel = "Старт",
                centerValue = OnboardingFormatters.formatRub(totalInit),
                slices = assetsAllocationSlices
            )
        }

        if (cashFlowSlices.isNotEmpty()) {
            val totalMonthly = consolidated?.totalMonthlyReplenishment
                ?: goals.sumOf { it.summary?.monthlyReplenishment ?: 0.0 }
            AllocationDonutChart(
                title = "Структура ежемесячных пополнений",
                subtitle = "Куда направляются регулярные взносы",
                centerTopLabel = "В мес.",
                centerValue = OnboardingFormatters.formatRub(totalMonthly),
                slices = cashFlowSlices
            )
        }

        summary?.taxBenefitsSummary?.let { tax ->
            TaxBenefitsBreakdownCard(taxBenefits = tax)
        }

        dashboard.riskProfileResult?.let { riskRes ->
            val explanation = riskRes.explanation
            val resolvedCode = riskRes.riskProfileExtended ?: riskRes.riskProfile
            val hasScores = riskRes.baseScore != null || riskRes.behaviorScore != null || riskRes.finalScore != null
            if (explanation != null || hasScores || !resolvedCode.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = explanation?.title ?: "Аналитика риск-профиля",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!resolvedCode.isNullOrBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = com.example.ui.onboarding.risk.RiskProfileAdvisor.labelRu(resolvedCode),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (hasScores) {
                            val scoreParts = buildList {
                                riskRes.baseScore?.let {
                                    add("Базовая ёмкость: ${String.format(java.util.Locale.US, "%.2f", it)}")
                                }
                                riskRes.behaviorScore?.let { b ->
                                    val coef = riskRes.behaviorCoefficient?.let { c ->
                                        " (×${String.format(java.util.Locale.US, "%.2f", c)})"
                                    }.orEmpty()
                                    add("Поведение: ${String.format(java.util.Locale.US, "%.2f", b)}$coef")
                                }
                                riskRes.finalScore?.let {
                                    add("Итог: ${String.format(java.util.Locale.US, "%.2f", it)}")
                                }
                            }
                            Text(
                                text = scoreParts.joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        explanation?.summary?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (explanation?.keyFactors?.isNotEmpty() == true) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Ключевые факторы",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            explanation.keyFactors.forEach { factor ->
                                Text(
                                    text = "• $factor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (explanation?.recommendations?.isNotEmpty() == true) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Рекомендации",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            explanation.recommendations.forEach { rec ->
                                Text(
                                    text = "• $rec",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        explanation?.caution?.takeIf { it.isNotBlank() }?.let { caution ->
                            Text(
                                text = caution,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        tint = Color(0xFFB38223),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Господдержка и вычеты",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                totals?.totalStateBenefits?.takeIf { it > 0.0 }?.let { total ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = Color(0xFFF6D58E).copy(alpha = 0.28f)
                    ) {
                        Text(
                            text = "+${OnboardingFormatters.formatRub(total)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF7D570D),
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "В 2026 году",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val sum2026 = (t.deduction2026 ?: 0.0) + (t.cofinancing2026 ?: 0.0)
                        Text(
                            text = OnboardingFormatters.formatRub(sum2026),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "За весь горизонт плана",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(t.totalStateBenefits),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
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
                color = MaterialTheme.colorScheme.onSurface
            )
            value2026?.takeIf { it > 0.0 }?.let {
                Text(
                    text = "в т.ч. 2026: +${OnboardingFormatters.formatRub(it)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = "+${OnboardingFormatters.formatRub(total)}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun collectFallbackInstruments(
    goals: List<com.example.data.model.CalculatedGoalResultDto>
): List<PortfolioInstrumentLine> {
    val grouped = linkedMapOf<String, PortfolioInstrumentLine>()
    var totalWeight = 0.0
    for (goal in goals) {
        val list = goal.details?.initialInstruments?.takeIf { it.isNotEmpty() }
            ?: goal.details?.instruments.orEmpty()
        val baseAmount = goal.summary?.initialCapital ?: 0.0
        for (inst in list) {
            val key = inst.name ?: continue
            val contrib = inst.amount ?: ((baseAmount * (inst.share ?: 0.0)) / 100.0)
            totalWeight += contrib
            val existing = grouped[key]
            grouped[key] = if (existing == null) {
                inst.copy(amount = contrib)
            } else {
                existing.copy(amount = (existing.amount ?: 0.0) + contrib)
            }
        }
    }
    if (grouped.isEmpty() || totalWeight <= 0.0) return emptyList()
    return grouped.values.map { line ->
        line.copy(share = ((line.amount ?: 0.0) / totalWeight) * 100.0)
    }
}
