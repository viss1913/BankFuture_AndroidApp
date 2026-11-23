package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.data.model.CalculatedGoalResultDto
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.util.OnboardingFormatters
import java.util.Calendar
import java.util.TreeMap
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

data class TrajectoryPoint(
    val label: String,
    val totalCapital: Double,
    val totalInvested: Double = 0.0,
    val totalStateSupport: Double = 0.0
) {
    val investmentGain: Double
        get() = (totalCapital - totalInvested).coerceAtLeast(0.0)
}

data class AllocationSlice(
    val name: String,
    val sharePercent: Double,
    val amount: Double?,
    val yieldPercent: Double?,
    val shortTermYield: Double?,
    val productType: String?,
    val color: Color
)

val DashboardChartPalette = listOf(
    Color(0xFF0E6B50), // Deep Emerald
    Color(0xFFD4A23F), // Warm Gold
    Color(0xFF2B6F99), // Royal Slate Blue
    Color(0xFF7B4E9A), // Plum Violet
    Color(0xFF3E8E68), // Jade Mint
    Color(0xFFC25D45), // Terracotta
    Color(0xFF496A73)  // Pewter Teal
)

fun buildTrajectoryPoints(goals: List<CalculatedGoalResultDto>): List<TrajectoryPoint> {
    if (goals.isEmpty()) return emptyList()

    // Try aggregating exact monthly_schedule points grouped by year
    val schedulePointsByYear = TreeMap<Int, MutableMap<Int, Triple<Double, Double, Double>>>()
    var hasSchedules = false
    for ((gIdx, goal) in goals.withIndex()) {
        val schedule = goal.details?.monthlySchedule.orEmpty()
        if (schedule.isNotEmpty()) {
            hasSchedules = true
            var cumBenefit = 0.0
            var cumInvested = PortfolioAnalytics.effectiveInitialCapital(goal)
            for (pt in schedule) {
                val year = pt.date?.take(4)?.toIntOrNull() ?: continue
                cumBenefit += (pt.taxDeduction ?: 0.0) + (pt.cofinancing ?: 0.0)
                cumInvested += (pt.replenishment ?: 0.0).coerceAtLeast(0.0)
                val cap = pt.totalCapital ?: 0.0
                val goalMap = schedulePointsByYear.getOrPut(year) { mutableMapOf() }
                goalMap[gIdx] = Triple(cap, cumInvested, cumBenefit)
            }
        }
    }

    if (hasSchedules && schedulePointsByYear.size >= 2) {
        val lastKnownPerGoal = mutableMapOf<Int, Triple<Double, Double, Double>>()
        return schedulePointsByYear.entries.map { (year, updates) ->
            updates.forEach { (gIdx, triple) -> lastKnownPerGoal[gIdx] = triple }
            val sumCap = lastKnownPerGoal.values.sumOf { it.first }
            val sumInvested = lastKnownPerGoal.values.sumOf { it.second }
            val sumBen = lastKnownPerGoal.values.sumOf { it.third }
            TrajectoryPoint(
                label = year.toString(),
                totalCapital = sumCap,
                totalInvested = sumInvested.coerceAtMost(sumCap),
                totalStateSupport = sumBen
            )
        }
    }

    // Smooth compound projection fallback when compact saved goals_summary omits monthly_schedule
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val maxYears = goals.maxOfOrNull { ((it.termMonths ?: it.summary?.targetMonths ?: 12) + 11) / 12 }
        ?.coerceIn(1, 35) ?: 5

    return (0..maxYears).map { yr ->
        var totalCap = 0.0
        var totalInv = 0.0
        var totalBen = 0.0
        for (goal in goals) {
            val sum = goal.summary
            val gYears = (((goal.termMonths ?: sum?.targetMonths ?: 12) + 11) / 12).coerceAtLeast(1)
            val init = PortfolioAnalytics.effectiveInitialCapital(goal)
            val end = PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
            val monthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
            val annualYield = (PortfolioAnalytics.effectiveGoalYieldPercent(goal) ?: 12.0) / 100.0
            val effectiveYr = yr.coerceAtMost(gYears)

            val investedAtYear = if (PortfolioAnalytics.isLifeGoal(goal)) {
                monthly * effectiveYr * 12
            } else {
                init + monthly * effectiveYr * 12
            }

            val valueAtYear = if (effectiveYr == 0) {
                init
            } else if (effectiveYr >= gYears) {
                end
            } else {
                val mRate = annualYield / 12.0
                val months = effectiveYr * 12
                val compounded = if (mRate > 0.0) {
                    init * (1.0 + mRate).pow(months) +
                        monthly * (((1.0 + mRate).pow(months) - 1.0) / mRate)
                } else {
                    init + monthly * months
                }
                val endCompounded = if (mRate > 0.0) {
                    init * (1.0 + mRate).pow(gYears * 12) +
                        monthly * (((1.0 + mRate).pow(gYears * 12) - 1.0) / mRate)
                } else {
                    init + monthly * gYears * 12
                }
                if (endCompounded > 0.0 && end > 0.0) {
                    compounded * (end / endCompounded)
                } else {
                    init + (end - init) * (effectiveYr.toDouble() / gYears.toDouble())
                }
            }
            totalCap += valueAtYear
            totalInv += investedAtYear
            val goalSupport = PortfolioAnalytics.effectiveTaxAndCofinancing(goal)
            totalBen += goalSupport * (effectiveYr.toDouble() / gYears.toDouble())
        }
        TrajectoryPoint(
            label = (currentYear + yr).toString(),
            totalCapital = totalCap,
            totalInvested = totalInv.coerceAtMost(totalCap),
            totalStateSupport = totalBen
        )
    }
}

@Composable
fun CapitalTrajectoryChart(
    goals: List<CalculatedGoalResultDto>,
    modifier: Modifier = Modifier
) {
    val points = remember(goals) { buildTrajectoryPoints(goals) }
    if (points.size < 2) return

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val clampedIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[clampedIndex]
    val maxCap = remember(points) { max(points.maxOf { it.totalCapital }, 1.0) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = Color(0xFFD4A23F)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Траектория капитала",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Нажмите на точку графика, чтобы посмотреть год",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${selectedPoint.label} г.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "Капитал (${selectedPoint.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(selectedPoint.totalCapital),
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentGoldContainer.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "Ваши вложения",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(selectedPoint.totalInvested),
                            style = MaterialTheme.typography.titleSmall,
                            color = BrassSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (selectedPoint.investmentGain > 0.0 || selectedPoint.totalStateSupport > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedPoint.investmentGain > 0.0) {
                        Text(
                            text = "Доход от инвестиций: +${OnboardingFormatters.formatRub(selectedPoint.investmentGain)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary
                        )
                    }
                    if (selectedPoint.totalStateSupport > 0.0) {
                        Text(
                            text = "Льготы: +${OnboardingFormatters.formatRub(selectedPoint.totalStateSupport)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassSecondary
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val usableW = size.width.toFloat().coerceAtLeast(1f)
                            val ratio = (offset.x / usableW).coerceIn(0f, 1f)
                            selectedIndex = (ratio * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
                        }
                    }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    val leftPad = 8.dp.toPx()
                    val rightPad = 12.dp.toPx()
                    val topPad = 12.dp.toPx()
                    val bottomPad = 12.dp.toPx()

                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal reference grid lines
                    val gridSteps = 3
                    for (step in 0..gridSteps) {
                        val y = topPad + chartH * (step.toFloat() / gridSteps.toFloat())
                        drawLine(
                            color = gridColor.copy(alpha = 0.7f),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + chartW, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (step < gridSteps) {
                                PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                            } else null
                        )
                    }

                    val coords = points.mapIndexed { idx, pt ->
                        val x = leftPad + chartW * (idx.toFloat() / points.lastIndex.toFloat())
                        val yRatio = (pt.totalCapital / maxCap).toFloat().coerceIn(0f, 1f)
                        val y = topPad + chartH * (1f - yRatio)
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        coords.forEachIndexed { idx, offset ->
                            if (idx == 0) moveTo(offset.x, offset.y)
                            else {
                                val prev = coords[idx - 1]
                                val midX = (prev.x + offset.x) / 2f
                                cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                            }
                        }
                    }

                    val areaPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, topPad + chartH)
                        lineTo(coords.first().x, topPad + chartH)
                        close()
                    }

                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.28f),
                                primaryColor.copy(alpha = 0.02f)
                            ),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                    )

                    val investedCoords = points.mapIndexed { idx, pt ->
                        val x = leftPad + chartW * (idx.toFloat() / points.lastIndex.toFloat())
                        val yRatio = (pt.totalInvested / maxCap).toFloat().coerceIn(0f, 1f)
                        val y = topPad + chartH * (1f - yRatio)
                        Offset(x, y)
                    }

                    val investedPath = Path().apply {
                        investedCoords.forEachIndexed { idx, offset ->
                            if (idx == 0) moveTo(offset.x, offset.y)
                            else {
                                val prev = investedCoords[idx - 1]
                                val midX = (prev.x + offset.x) / 2f
                                cubicTo(midX, prev.y, midX, offset.y, offset.x, offset.y)
                            }
                        }
                    }

                    drawPath(
                        path = investedPath,
                        color = goldColor.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Selected point indicator
                    val selOffset = coords[clampedIndex]
                    val selInvestedOffset = investedCoords[clampedIndex]
                    drawLine(
                        color = goldColor.copy(alpha = 0.7f),
                        start = Offset(selOffset.x, topPad),
                        end = Offset(selOffset.x, topPad + chartH),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 5.dp.toPx(),
                        center = selInvestedOffset
                    )
                    drawCircle(
                        color = goldColor,
                        radius = 3.5.dp.toPx(),
                        center = selInvestedOffset
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = selOffset
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 5.dp.toPx(),
                        center = selOffset
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${points.first().label} г.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${points[points.size / 2].label} г.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${points.last().label} г.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                    Text(
                        text = "Итоговый капитал",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(goldColor)
                    )
                    Text(
                        text = "Ваши вложения (пунктир)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun AllocationDonutChart(
    title: String,
    subtitle: String,
    centerTopLabel: String,
    centerValue: String,
    slices: List<AllocationSlice>,
    modifier: Modifier = Modifier
) {
    if (slices.isEmpty()) return

    val totalShare = remember(slices) {
        val s = slices.sumOf { it.sharePercent }
        if (s > 0.0) s else 100.0
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(134.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(134.dp)) {
                        val strokeW = 20.dp.toPx()
                        val inset = strokeW / 2f + 2.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val gapAngle = if (slices.size > 1) 2.5f else 0f
                        var startAngle = -90f
                        slices.forEach { slice ->
                            val sweep = ((slice.sharePercent / totalShare) * 360.0).toFloat()
                            val actualSweep = (sweep - gapAngle).coerceAtLeast(1.5f)
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = actualSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = centerTopLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = centerValue,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slices.forEach { slice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slice.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detailParts = buildList {
                                    add("${OnboardingFormatters.formatPercent(slice.sharePercent)}")
                                    slice.amount?.takeIf { it > 0.0 }?.let { add(OnboardingFormatters.formatRub(it)) }
                                    slice.yieldPercent?.takeIf { it > 0.0 }?.let {
                                        add("дох. ${OnboardingFormatters.formatPercent(it)}")
                                    }
                                }
                                Text(
                                    text = detailParts.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
