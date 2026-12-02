package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatedGoalResultDto
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.theme.ObsidianPalette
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

val DashboardChartPalette = ObsidianPalette.ChartPalette

fun buildTrajectoryPoints(goals: List<CalculatedGoalResultDto>): List<TrajectoryPoint> {
    if (goals.isEmpty()) return emptyList()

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

    val capitalLineColor = ObsidianPalette.Emerald
    val investedLineColor = ObsidianPalette.Gold
    val gridColor = ObsidianPalette.BorderSubtle

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Прогноз роста капитала",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary
                    )
                    Text(
                        text = "Коснитесь графика, чтобы посмотреть любой год",
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianPalette.TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianPalette.GoldSoft,
                    border = BorderStroke(0.8.dp, ObsidianPalette.BorderGold)
                ) {
                    Text(
                        text = "${selectedPoint.label} г.",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.Gold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianPalette.InsetSurface,
                    border = BorderStroke(0.8.dp, ObsidianPalette.BorderEmerald),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Капитал (${selectedPoint.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(selectedPoint.totalCapital),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = ObsidianPalette.Emerald,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianPalette.InsetSurface,
                    border = BorderStroke(0.8.dp, ObsidianPalette.BorderGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Ваши вложения",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(selectedPoint.totalInvested),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = ObsidianPalette.Gold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (selectedPoint.investmentGain > 0.0) {
                Text(
                    text = "Инвестиционный доход: +${OnboardingFormatters.formatRub(selectedPoint.investmentGain)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = ObsidianPalette.Emerald
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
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
                        .height(172.dp)
                ) {
                    val leftPad = 8.dp.toPx()
                    val rightPad = 12.dp.toPx()
                    val topPad = 12.dp.toPx()
                    val bottomPad = 12.dp.toPx()

                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val gridSteps = 3
                    for (step in 0..gridSteps) {
                        val y = topPad + chartH * (step.toFloat() / gridSteps.toFloat())
                        drawLine(
                            color = gridColor.copy(alpha = 0.65f),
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
                                capitalLineColor.copy(alpha = 0.28f),
                                capitalLineColor.copy(alpha = 0.02f)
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
                        color = investedLineColor.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = capitalLineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    val selOffset = coords[clampedIndex]
                    val selInvestedOffset = investedCoords[clampedIndex]
                    drawLine(
                        color = investedLineColor.copy(alpha = 0.65f),
                        start = Offset(selOffset.x, topPad),
                        end = Offset(selOffset.x, topPad + chartH),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawCircle(
                        color = ObsidianPalette.CardSurface,
                        radius = 5.5.dp.toPx(),
                        center = selInvestedOffset
                    )
                    drawCircle(
                        color = investedLineColor,
                        radius = 3.6.dp.toPx(),
                        center = selInvestedOffset
                    )
                    drawCircle(
                        color = ObsidianPalette.CardSurface,
                        radius = 7.5.dp.toPx(),
                        center = selOffset
                    )
                    drawCircle(
                        color = capitalLineColor,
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
                    color = ObsidianPalette.TextMuted
                )
                Text(
                    text = "${points[points.size / 2].label} г.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ObsidianPalette.TextMuted
                )
                Text(
                    text = "${points.last().label} г.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ObsidianPalette.TextMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(capitalLineColor)
                    )
                    Text(
                        text = "Итоговый капитал",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianPalette.TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(investedLineColor)
                    )
                    Text(
                        text = "Ваши вложения",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianPalette.TextSecondary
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
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianPalette.TextSecondary
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(152.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(152.dp)) {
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
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(
                            text = centerTopLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextSecondary
                        )
                        Text(
                            text = centerValue,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianPalette.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                slices.forEach { slice ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slice.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = ObsidianPalette.TextPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            val detailParts = buildList {
                                add(OnboardingFormatters.formatPercent(slice.sharePercent))
                                slice.amount?.takeIf { it > 0.0 }?.let { add(OnboardingFormatters.formatRub(it)) }
                                slice.yieldPercent?.takeIf { it > 0.0 }?.let {
                                    add("~${OnboardingFormatters.formatPercent(it)}")
                                }
                            }
                            Text(
                                text = detailParts.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
