package com.example.ui.dashboard.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.RiskProfileResultDto
import com.example.ui.dashboard.PlanStateBenefits
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.components.AllocationSlice
import com.example.ui.dashboard.components.CapitalTrajectoryChart
import com.example.ui.dashboard.components.DashboardChartPalette
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters
import kotlin.math.abs

private enum class PortfolioAllocationView(val label: String) {
    INITIAL("Старт"),
    MONTHLY("В месяц")
}

/**
 * Calm, scannable Private Banking Portfolio overview in Obsidian & Champagne Gold:
 * 1. Hero Summary Card (Initial Capital + Monthly Replenishment + Expected Yield + 1-line Budget Comfort)
 * 2. Single Interactive Allocation Card with [Старт | В месяц] toggle — zero 3x instrument duplication!
 * 3. Capital Growth Trajectory Chart
 * 4. Progressive Disclosure Accordions (collapsed by default) for State Benefits & Risk Profile
 */
@Composable
fun DashboardOverviewSection(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    modifier: Modifier = Modifier
) {
    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()

    val effectiveInitial = remember(summary, goals) {
        summary?.consolidatedPortfolio?.totalInitialCapital
            ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
    }
    val effectiveMonthly = remember(summary, goals) {
        summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
            ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
    }
    val stateBenefits = remember(summary, goals) {
        PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
    }

    val initialSlices = remember(summary, goals, effectiveInitial) {
        val raw = PortfolioAnalytics.buildConsolidatedInitialAllocation(summary, goals)
        val totalAmt = raw.sumOf { (it.amount ?: 0.0).coerceAtLeast(0.0) }
        raw.mapIndexed { idx, row ->
            val share = row.share?.takeIf { it > 0.0 }
                ?: if (totalAmt > 0.0 && (row.amount ?: 0.0) > 0.0) ((row.amount ?: 0.0) / totalAmt) * 100.0
                else if (raw.isNotEmpty()) 100.0 / raw.size else 0.0
            AllocationSlice(
                name = row.name?.takeIf { it.isNotBlank() } ?: "Инструмент ${idx + 1}",
                sharePercent = share,
                amount = row.amount,
                yieldPercent = row.yield,
                shortTermYield = row.shortTermYield,
                productType = row.productType,
                color = DashboardChartPalette[idx % DashboardChartPalette.size]
            )
        }
    }
    val monthlySlices = remember(summary, goals, effectiveMonthly) {
        val raw = PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary, goals)
        val totalAmt = raw.sumOf { (it.amount ?: 0.0).coerceAtLeast(0.0) }
        raw.mapIndexed { idx, row ->
            val share = row.share?.takeIf { it > 0.0 }
                ?: if (totalAmt > 0.0 && (row.amount ?: 0.0) > 0.0) ((row.amount ?: 0.0) / totalAmt) * 100.0
                else if (raw.isNotEmpty()) 100.0 / raw.size else 0.0
            AllocationSlice(
                name = row.name?.takeIf { it.isNotBlank() } ?: "Инструмент ${idx + 1}",
                sharePercent = share,
                amount = row.amount,
                yieldPercent = row.yield,
                shortTermYield = row.shortTermYield,
                productType = row.productType,
                color = DashboardChartPalette[idx % DashboardChartPalette.size]
            )
        }
    }

    val weightedYield = remember(goals, initialSlices, monthlySlices) {
        var weightSum = 0.0
        var yieldSum = 0.0
        goals.forEach { goal ->
            val y = PortfolioAnalytics.effectiveGoalYieldPercent(goal) ?: return@forEach
            if (y > 0.0) {
                val w = (
                    PortfolioAnalytics.effectiveInitialCapital(goal) +
                        PortfolioAnalytics.effectiveMonthlyReplenishment(goal) * 12.0
                    ).coerceAtLeast(1.0)
                weightSum += w
                yieldSum += y * w
            }
        }
        if (weightSum > 0.0) {
            yieldSum / weightSum
        } else {
            val slices = initialSlices.ifEmpty { monthlySlices }
            val sw = slices.sumOf { if ((it.yieldPercent ?: 0.0) > 0.0) it.sharePercent.coerceAtLeast(0.0) else 0.0 }
            if (sw > 0.0) {
                slices.sumOf {
                    val y = it.yieldPercent ?: 0.0
                    if (y > 0.0) y * it.sharePercent.coerceAtLeast(0.0) else 0.0
                } / sw
            } else {
                null
            }
        }
    }

    val riskResult = dashboard.riskProfileResult
    val riskProfileCode = riskResult?.riskProfileExtended?.takeIf { it.isNotBlank() }
        ?: riskResult?.riskProfile?.takeIf { it.isNotBlank() }
        ?: goals.firstOrNull { !it.riskProfileExtended.isNullOrBlank() || !it.riskProfile.isNullOrBlank() }
            ?.let { it.riskProfileExtended?.takeIf { s -> s.isNotBlank() } ?: it.riskProfile }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("portfolio_overview_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Calm Hero Portfolio Summary (merges key KPIs + 1-line budget comfort status)
        PortfolioHeroSummaryCard(
            dashboard = dashboard,
            initialCapital = effectiveInitial,
            monthlyReplenishment = effectiveMonthly,
            expectedYieldPercent = weightedYield
        )

        // 2. Single Unified Interactive Portfolio Composition (no 3x repetition!)
        if (initialSlices.isNotEmpty() || monthlySlices.isNotEmpty()) {
            UnifiedPortfolioStructureCard(
                initialSlices = initialSlices,
                monthlySlices = monthlySlices,
                totalInitial = effectiveInitial,
                totalMonthly = effectiveMonthly
            )
        } else {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianPalette.CardSurface,
                border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Инструменты портфеля появятся после расчёта финансового плана.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ObsidianPalette.TextSecondary,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }

        // 3. Growth Trajectory Chart
        CapitalTrajectoryChart(goals = goals)

        // 4. Progressive Disclosure Accordions (collapsed by default for breathing room)
        if (stateBenefits.total > 0.0) {
            CollapsibleBenefitsAccordion(benefits = stateBenefits)
        }

        if (!riskProfileCode.isNullOrBlank() || riskResult != null) {
            CollapsibleRiskProfileAccordion(
                riskProfileCode = riskProfileCode,
                riskResult = riskResult
            )
        }
    }
}

@Composable
private fun PortfolioHeroSummaryCard(
    dashboard: ClientDashboardData,
    initialCapital: Double,
    monthlyReplenishment: Double,
    expectedYieldPercent: Double?
) {
    val income = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
        .coerceAtLeast(0.0)
    val fixedOutflow = PortfolioAnalytics.effectiveMonthlyFixedOutflow(dashboard)
    val hasBudgetCheck = income > 0.0 && monthlyReplenishment > 0.0
    val remainder = income - fixedOutflow - monthlyReplenishment
    val isDeficit = hasBudgetCheck && remainder < -1.0
    val isTight = hasBudgetCheck && !isDeficit && (fixedOutflow + monthlyReplenishment) / income >= 0.88

    val heroGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1A2231),
            Color(0xFF131924),
            Color(0xFF10151F)
        )
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portfolio_hero_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ИТОГОВЫЙ ПОРТФЕЛЬ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ObsidianPalette.Gold
                )

                expectedYieldPercent?.takeIf { it > 0.0 }?.let { yld ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianPalette.EmeraldSoft,
                        border = BorderStroke(0.8.dp, ObsidianPalette.BorderEmerald)
                    ) {
                        Text(
                            text = "~${OnboardingFormatters.formatPercent(yld)} годовых",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = ObsidianPalette.Emerald,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Two spacious primary metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianPalette.InsetSurface,
                    border = BorderStroke(0.8.dp, ObsidianPalette.BorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Стартовый капитал",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextSecondary,
                            maxLines = 2
                        )
                        Text(
                            text = if (initialCapital > 0.0) {
                                OnboardingFormatters.formatRub(initialCapital)
                            } else {
                                "0 ₽"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                lineHeight = 22.sp
                            ),
                            color = ObsidianPalette.TextPrimary,
                            maxLines = 2
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianPalette.InsetSurface,
                    border = BorderStroke(0.8.dp, ObsidianPalette.BorderGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Пополнение в месяц",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextSecondary,
                            maxLines = 2
                        )
                        Text(
                            text = if (monthlyReplenishment > 0.0) {
                                OnboardingFormatters.formatRub(monthlyReplenishment)
                            } else {
                                "0 ₽"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                lineHeight = 22.sp
                            ),
                            color = ObsidianPalette.Gold,
                            maxLines = 2
                        )
                    }
                }
            }

            // Compact 1-line budget comfort pill (replaces separate heavy BudgetHealthCard)
            if (hasBudgetCheck) {
                val pillBg = when {
                    isDeficit -> ObsidianPalette.CoralSoft
                    isTight -> ObsidianPalette.GoldSoft
                    else -> ObsidianPalette.EmeraldSoft
                }
                val pillBorder = when {
                    isDeficit -> ObsidianPalette.BorderCoral
                    isTight -> ObsidianPalette.BorderGold
                    else -> ObsidianPalette.BorderEmerald
                }
                val pillColor = when {
                    isDeficit -> ObsidianPalette.Coral
                    isTight -> ObsidianPalette.Gold
                    else -> ObsidianPalette.Emerald
                }
                val statusText = when {
                    isDeficit -> "Дефицит бюджета: −${OnboardingFormatters.formatRub(abs(remainder))}/мес"
                    isTight -> "Нагрузка впритык • остаток +${OnboardingFormatters.formatRub(remainder)}/мес"
                    else -> "Комфортная нагрузка • свободно +${OnboardingFormatters.formatRub(remainder)}/мес"
                }

                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = pillBg,
                    border = BorderStroke(0.8.dp, pillBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portfolio_budget_comfort_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isDeficit || isTight) Icons.Outlined.WarningAmber else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = pillColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                lineHeight = 17.sp
                            ),
                            color = ObsidianPalette.TextPrimary,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single interactive Portfolio Structure card with a calm [Старт | В месяц] switcher,
 * animated Donut Chart, and spacious multi-line instrument rows (no clipping, no duplication).
 */
@Composable
private fun UnifiedPortfolioStructureCard(
    initialSlices: List<AllocationSlice>,
    monthlySlices: List<AllocationSlice>,
    totalInitial: Double,
    totalMonthly: Double
) {
    val hasInitial = initialSlices.isNotEmpty()
    val hasMonthly = monthlySlices.isNotEmpty()

    var selectedView by remember(hasInitial, hasMonthly) {
        mutableStateOf(
            if (hasInitial) PortfolioAllocationView.INITIAL else PortfolioAllocationView.MONTHLY
        )
    }
    val effectiveView = when {
        selectedView == PortfolioAllocationView.INITIAL && hasInitial -> PortfolioAllocationView.INITIAL
        selectedView == PortfolioAllocationView.MONTHLY && hasMonthly -> PortfolioAllocationView.MONTHLY
        hasInitial -> PortfolioAllocationView.INITIAL
        else -> PortfolioAllocationView.MONTHLY
    }

    val activeSlices = if (effectiveView == PortfolioAllocationView.INITIAL) initialSlices else monthlySlices
    val activeTotal = if (effectiveView == PortfolioAllocationView.INITIAL) totalInitial else totalMonthly
    val isMonthlyView = effectiveView == PortfolioAllocationView.MONTHLY

    var selectedSliceIdx by remember(effectiveView, activeSlices) { mutableIntStateOf(-1) }
    var animPlayed by remember(effectiveView) { mutableStateOf(false) }
    LaunchedEffect(effectiveView) { animPlayed = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (animPlayed) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "portfolio_donut_sweep"
    )

    val totalShare = remember(activeSlices) {
        activeSlices.sumOf { it.sharePercent }.takeIf { it > 0.0 } ?: 100.0
    }
    val focusedSlice = activeSlices.getOrNull(selectedSliceIdx)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("portfolio_unified_structure_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card header
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Состав портфеля",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    ),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = if (isMonthlyView) {
                        "Куда направляется ежемесячное пополнение"
                    } else {
                        "Как распределяется стартовый капитал"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianPalette.TextSecondary
                )
            }

            // Switcher shown ONLY when both Start and Monthly allocations exist
            if (hasInitial && hasMonthly) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianPalette.InsetSurface,
                    border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PortfolioAllocationView.entries.forEach { mode ->
                            val isSelected = mode == effectiveView
                            Surface(
                                onClick = {
                                    selectedView = mode
                                    selectedSliceIdx = -1
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) ObsidianPalette.CardSurfaceElevated else Color.Transparent,
                                border = if (isSelected) BorderStroke(0.9.dp, ObsidianPalette.BorderGold) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("portfolio_alloc_mode_${mode.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (mode == PortfolioAllocationView.INITIAL) {
                                            "Стартовый капитал"
                                        } else {
                                            "Ежемесячно"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) ObsidianPalette.Gold else ObsidianPalette.TextSecondary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Centered generous Donut Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(176.dp)
                        .clickable { selectedSliceIdx = -1 },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(176.dp)) {
                        val baseStroke = 22.dp.toPx()
                        val highlightStroke = 27.dp.toPx()
                        val inset = highlightStroke / 2f + 2.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val gapAngle = if (activeSlices.size > 1) 2.6f else 0f
                        var startAngle = -90f

                        activeSlices.forEachIndexed { idx, slice ->
                            val sweep = ((slice.sharePercent / totalShare) * 360.0).toFloat() * sweepProgress
                            val actualSweep = (sweep - gapAngle).coerceAtLeast(1.2f)
                            val isFocused = selectedSliceIdx == idx
                            val dimmed = selectedSliceIdx >= 0 && !isFocused
                            drawArc(
                                color = if (dimmed) slice.color.copy(alpha = 0.28f) else slice.color,
                                startAngle = startAngle,
                                sweepAngle = actualSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(
                                    width = if (isFocused) highlightStroke else baseStroke,
                                    cap = StrokeCap.Butt
                                )
                            )
                            startAngle += sweep
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        if (focusedSlice != null) {
                            Text(
                                text = OnboardingFormatters.formatPercent(focusedSlice.sharePercent),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                ),
                                color = focusedSlice.color,
                                maxLines = 1
                            )
                            focusedSlice.amount?.takeIf { it > 0.0 }?.let { amt ->
                                Text(
                                    text = if (isMonthlyView) {
                                        "${OnboardingFormatters.formatRub(amt)}/мес"
                                    } else {
                                        OnboardingFormatters.formatRub(amt)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = ObsidianPalette.TextPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        } else {
                            Text(
                                text = if (isMonthlyView) "В месяц" else "Всего",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianPalette.TextSecondary
                            )
                            Text(
                                text = if (activeTotal > 0.0) {
                                    OnboardingFormatters.formatRub(activeTotal)
                                } else {
                                    "100%"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp
                                ),
                                color = ObsidianPalette.TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Spacious, readable instrument rows — full names, zero clipping
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                activeSlices.forEachIndexed { idx, slice ->
                    val isSelected = selectedSliceIdx == idx
                    val fraction = (slice.sharePercent / totalShare).toFloat().coerceIn(0.02f, 1f)

                    Surface(
                        onClick = {
                            selectedSliceIdx = if (selectedSliceIdx == idx) -1 else idx
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) ObsidianPalette.CardSurfaceElevated else ObsidianPalette.InsetSurface,
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.8.dp,
                            color = if (isSelected) slice.color.copy(alpha = 0.72f) else ObsidianPalette.BorderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portfolio_instrument_row_$idx")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = slice.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 20.sp
                                        ),
                                        color = ObsidianPalette.TextPrimary,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val metaParts = buildList {
                                        slice.productType?.takeIf { it.isNotBlank() }?.let { add(it) }
                                        slice.yieldPercent?.takeIf { it > 0.0 }?.let {
                                            add("~${OnboardingFormatters.formatPercent(it)} годовых")
                                        }
                                    }
                                    if (metaParts.isNotEmpty()) {
                                        Text(
                                            text = metaParts.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            ),
                                            color = ObsidianPalette.TextSecondary,
                                            maxLines = 2
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = OnboardingFormatters.formatPercent(slice.sharePercent),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        ),
                                        color = if (isSelected) slice.color else ObsidianPalette.TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    slice.amount?.takeIf { it > 0.0 }?.let { amt ->
                                        Text(
                                            text = if (isMonthlyView) {
                                                "${OnboardingFormatters.formatRub(amt)}/мес"
                                            } else {
                                                OnboardingFormatters.formatRub(amt)
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp
                                            ),
                                            color = ObsidianPalette.TextSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Calm 4dp proportional bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ObsidianPalette.BorderSubtle.copy(alpha = 0.55f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(slice.color)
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
private fun CollapsibleBenefitsAccordion(
    benefits: PlanStateBenefits
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(20.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderEmerald),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("portfolio_benefits_accordion")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ObsidianPalette.EmeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = ObsidianPalette.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Вычеты и господдержка",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary,
                        maxLines = 2
                    )
                    Text(
                        text = "+${OnboardingFormatters.formatRub(benefits.total)} за горизонт плана",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.Emerald
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Подробнее",
                    tint = ObsidianPalette.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = ObsidianPalette.BorderSubtle)
                    if (benefits.pdsCofinancing > 0.0) {
                        AccordionKeyValueRow(
                            label = "Софинансирование ПДС",
                            value = "+${OnboardingFormatters.formatRub(benefits.pdsCofinancing)}"
                        )
                    }
                    if (benefits.pdsDeduction > 0.0) {
                        AccordionKeyValueRow(
                            label = "Налоговый вычет ПДС",
                            value = "+${OnboardingFormatters.formatRub(benefits.pdsDeduction)}"
                        )
                    }
                    if (benefits.iisDeduction > 0.0) {
                        AccordionKeyValueRow(
                            label = "Налоговый вычет ИИС",
                            value = "+${OnboardingFormatters.formatRub(benefits.iisDeduction)}"
                        )
                    }
                    if (benefits.nsjDeduction > 0.0) {
                        AccordionKeyValueRow(
                            label = "Социальный вычет НСЖ",
                            value = "+${OnboardingFormatters.formatRub(benefits.nsjDeduction)}"
                        )
                    }
                    if (benefits.childrenDeduction > 0.0) {
                        AccordionKeyValueRow(
                            label = "Вычет на детей",
                            value = "+${OnboardingFormatters.formatRub(benefits.childrenDeduction)}"
                        )
                    }
                    if (benefits.uncategorizedTaxDeduction > 0.0) {
                        AccordionKeyValueRow(
                            label = "Налоговые вычеты по плану",
                            value = "+${OnboardingFormatters.formatRub(benefits.uncategorizedTaxDeduction)}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleRiskProfileAccordion(
    riskProfileCode: String?,
    riskResult: RiskProfileResultDto?
) {
    var expanded by remember { mutableStateOf(false) }
    val labelRu = remember(riskProfileCode) { RiskProfileAdvisor.labelRu(riskProfileCode) }
    val summaryText = riskResult?.explanation?.summary?.takeIf { it.isNotBlank() }
        ?: RiskProfileAdvisor.descriptionRu(riskProfileCode)
    val recommendations = riskResult?.explanation?.recommendations.orEmpty()
    val baseScore = riskResult?.baseScore
    val behaviorScore = riskResult?.behaviorScore
    val finalScore = riskResult?.finalScore

    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(20.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("portfolio_risk_accordion")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ObsidianPalette.GoldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Риск-профиль инвестора",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary,
                        maxLines = 2
                    )
                    Text(
                        text = labelRu,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.Gold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Подробнее",
                    tint = ObsidianPalette.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = ObsidianPalette.BorderSubtle)

                    if (baseScore != null || behaviorScore != null || finalScore != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            baseScore?.let { score ->
                                RiskMiniStatPill(
                                    label = "Базовый",
                                    value = "$score б.",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            behaviorScore?.let { score ->
                                RiskMiniStatPill(
                                    label = "Поведение",
                                    value = "$score б.",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            finalScore?.let { score ->
                                RiskMiniStatPill(
                                    label = "Итого",
                                    value = "$score б.",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = ObsidianPalette.TextSecondary
                    )

                    if (recommendations.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Рекомендации",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.Gold
                            )
                            recommendations.take(3).forEach { rec ->
                                Text(
                                    text = "• $rec",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = ObsidianPalette.TextSecondary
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
private fun AccordionKeyValueRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ObsidianPalette.TextSecondary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = ObsidianPalette.Emerald,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun RiskMiniStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianPalette.InsetSurface,
        border = BorderStroke(0.8.dp, ObsidianPalette.BorderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianPalette.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = ObsidianPalette.TextPrimary,
                maxLines = 1
            )
        }
    }
}

/**
 * Retained in Obsidian style for any standalone callers.
 */
@Composable
fun DashboardBudgetHealthCard(
    dashboard: ClientDashboardData,
    totalPlanMonthly: Double,
    modifier: Modifier = Modifier
) {
    val income = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
        .coerceAtLeast(0.0)
    if (income <= 0.0 && totalPlanMonthly <= 0.0) return

    val fixedOutflow = PortfolioAnalytics.effectiveMonthlyFixedOutflow(dashboard)
    val remainder = income - fixedOutflow - totalPlanMonthly
    val isDeficit = income > 0.0 && remainder < -1.0

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(
            1.dp,
            if (isDeficit) ObsidianPalette.BorderCoral else ObsidianPalette.BorderEmerald
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isDeficit) ObsidianPalette.CoralSoft else ObsidianPalette.EmeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = if (isDeficit) ObsidianPalette.Coral else ObsidianPalette.Emerald,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDeficit) "Дефицит бюджета" else "Комфортная нагрузка",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = if (isDeficit) {
                        "Не хватает ${OnboardingFormatters.formatRub(abs(remainder))}/мес на план"
                    } else {
                        "Свободно +${OnboardingFormatters.formatRub(remainder.coerceAtLeast(0.0))}/мес"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDeficit) ObsidianPalette.Coral else ObsidianPalette.Emerald
                )
            }
        }
    }
}
