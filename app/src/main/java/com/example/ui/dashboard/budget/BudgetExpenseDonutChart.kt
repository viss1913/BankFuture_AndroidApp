package com.example.ui.dashboard.budget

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters
import kotlin.math.roundToLong

fun expenseCategoryColor(key: ExpenseCategoryKey): Color = when (key) {
    ExpenseCategoryKey.HOUSING -> Color(0xFF34C78E)
    ExpenseCategoryKey.FOOD -> Color(0xFF4FD1C5)
    ExpenseCategoryKey.DINING -> Color(0xFFE5C478)
    ExpenseCategoryKey.TRANSPORT -> Color(0xFF5CA9FF)
    ExpenseCategoryKey.CREDITS -> Color(0xFFF0786B)
    ExpenseCategoryKey.CHILDREN_HEALTH -> Color(0xFFB088F9)
    ExpenseCategoryKey.LIFESTYLE -> Color(0xFFF3A953)
    ExpenseCategoryKey.OTHER -> Color(0xFF8C9BB0)
}

@Composable
fun BudgetExpenseDonutChart(
    categories: List<BudgetCategoryEntry>,
    modifier: Modifier = Modifier
) {
    val activeSlices = remember(categories) {
        categories.filter { it.amount > 0.0 }.sortedByDescending { it.amount }
    }
    val total = remember(activeSlices) { activeSlices.sumOf { it.amount } }
    var selectedIdx by remember(activeSlices) { mutableIntStateOf(-1) }

    if (activeSlices.isEmpty() || total <= 0.0) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Нет данных для диаграммы",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = "Загрузите CSV-выписку или укажите траты по категориям на первом шаге.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianPalette.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val highlighted = activeSlices.getOrNull(selectedIdx)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .testTag("budget_expense_donut_chart")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Расходы по категориям",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                if (highlighted != null) {
                    Text(
                        text = "Сбросить выбор",
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianPalette.Gold,
                        modifier = Modifier.clickable { selectedIdx = -1 }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(196.dp)) {
                    val strokeWidth = 30.dp.toPx()
                    val selectedStrokeWidth = 36.dp.toPx()
                    val inset = selectedStrokeWidth / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)

                    var startAngle = -90f
                    val gapDegrees = if (activeSlices.size > 1) 2.2f else 0f

                    activeSlices.forEachIndexed { idx, slice ->
                        val rawSweep = ((slice.amount / total) * 360.0).toFloat()
                        val sweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                        val isSelected = idx == selectedIdx
                        val sliceColor = expenseCategoryColor(slice.key)
                        val effectiveAlpha = if (selectedIdx == -1 || isSelected) 1f else 0.30f

                        drawArc(
                            color = sliceColor.copy(alpha = effectiveAlpha),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) selectedStrokeWidth else strokeWidth,
                                cap = StrokeCap.Butt
                            )
                        )
                        startAngle += rawSweep
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 36.dp)
                ) {
                    Text(
                        text = highlighted?.key?.shortTitleRu?.uppercase() ?: "ВСЕГО ЗА МЕСЯЦ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (highlighted != null) expenseCategoryColor(highlighted.key) else ObsidianPalette.Gold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = OnboardingFormatters.formatRub(highlighted?.amount ?: total),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ObsidianPalette.TextPrimary,
                        maxLines = 1
                    )
                    if (highlighted != null) {
                        val pct = ((highlighted.amount / total) * 100.0).roundToLong()
                        Text(
                            text = "$pct% всех трат",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextSecondary
                        )
                    } else {
                        Text(
                            text = "${activeSlices.size} категорий",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextSecondary
                        )
                    }
                }
            }

            // Interactive Category Legend
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeSlices.forEachIndexed { idx, entry ->
                    val sharePct = ((entry.amount / total) * 100.0).roundToLong()
                    val isSelected = idx == selectedIdx
                    val sliceColor = expenseCategoryColor(entry.key)

                    Surface(
                        onClick = { selectedIdx = if (isSelected) -1 else idx },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) ObsidianPalette.CardSurfaceElevated else ObsidianPalette.InsetSurface,
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 1.dp,
                            color = if (isSelected) sliceColor else ObsidianPalette.BorderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_donut_legend_${entry.key.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(sliceColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.key.titleRu,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = ObsidianPalette.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.key.isDiscretionary) {
                                    Text(
                                        text = "Гибкая категория",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = ObsidianPalette.Gold
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = OnboardingFormatters.formatRub(entry.amount),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ObsidianPalette.TextPrimary
                                )
                                Text(
                                    text = "$sharePct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianPalette.TextMuted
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
fun CashflowAllocationStripCard(
    summary: BudgetAdvisorSummary,
    modifier: Modifier = Modifier
) {
    if (summary.householdIncome <= 0.0) return

    val income = summary.householdIncome
    val spentFrac = (summary.totalSpent / income).toFloat().coerceIn(0f, 1f)
    val planFrac = (summary.plannedMonthlyContribution / income).toFloat().coerceIn(0f, (1f - spentFrac).coerceAtLeast(0f))
    val freeFrac = (1f - spentFrac - planFrac).coerceAtLeast(0f)
    val isDeficit = summary.surplusAfterPlan < 0.0

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(
            1.dp,
            if (isDeficit) ObsidianPalette.BorderCoral else ObsidianPalette.BorderSubtle
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "РАСПРЕДЕЛЕНИЕ ДОХОДА ЗА МЕСЯЦ",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = ObsidianPalette.Gold
            )

            // Stacked horizontal bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ObsidianPalette.InsetSurface),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (spentFrac > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(spentFrac)
                            .height(12.dp)
                            .background(if (isDeficit) ObsidianPalette.Coral else ObsidianPalette.Gold)
                    )
                }
                if (planFrac > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(planFrac)
                            .height(12.dp)
                            .background(ObsidianPalette.Sapphire)
                    )
                }
                if (freeFrac > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(freeFrac)
                            .height(12.dp)
                            .background(ObsidianPalette.Emerald)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CashflowLegendItem(
                    color = if (isDeficit) ObsidianPalette.Coral else ObsidianPalette.Gold,
                    label = "Траты",
                    value = OnboardingFormatters.formatRub(summary.totalSpent)
                )
                CashflowLegendItem(
                    color = ObsidianPalette.Sapphire,
                    label = "План ПФП",
                    value = OnboardingFormatters.formatRub(summary.plannedMonthlyContribution)
                )
                CashflowLegendItem(
                    color = if (isDeficit) ObsidianPalette.Coral else ObsidianPalette.Emerald,
                    label = if (isDeficit) "Дефицит" else "Запас",
                    value = OnboardingFormatters.formatRub(kotlin.math.abs(summary.surplusAfterPlan)),
                    alignEnd = true
                )
            }
        }
    }
}

@Composable
private fun CashflowLegendItem(
    color: Color,
    label: String,
    value: String,
    alignEnd: Boolean = false
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianPalette.TextMuted
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = ObsidianPalette.TextPrimary
        )
    }
}
