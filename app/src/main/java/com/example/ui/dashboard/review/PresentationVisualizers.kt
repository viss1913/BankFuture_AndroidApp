package com.example.ui.dashboard.review

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaThinkingLoader
import com.example.ui.onboarding.components.rememberAthenaChoreography
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SlateTealTertiary
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlin.math.roundToInt

/**
 * Custom editorial 4-tier Financial Planning Pyramid rendered in Compose Canvas.
 * Bottom tier = Foundation (Reserve), ascending to Apex (Main Goal).
 */
@Composable
fun FinancialPyramidVisualizer(
    steps: List<ReviewWizardStep>,
    draftsByStep: Map<ReviewWizardStep, GoalTuningDraft>,
    allCompleted: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    // Display top-to-bottom visually: apex (Main Goal) at top, foundation (Reserve) at bottom
    val tiersTopToBottom = steps.reversed()
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateTrigger = true }
    val fillProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "pyramid_reveal"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_pyramid_visualizer")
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
                Text(
                    text = if (allCompleted) "ПИРАМИДА ВАШЕГО ПЛАНА СОБРАНА" else "ПИРАМИДА ФИНАНСОВОГО ПЛАНА",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 15.sp
                    ),
                    color = BrassSecondary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                if (allCompleted) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Layered trapezoid pyramid drawn with Compose Canvas (scales vertically with font size)
            val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.45f)
            val tierCount = tiersTopToBottom.size
            val tierHeightDp = (46f * fontScale).dp
            val gapDp = 5.dp
            val totalHeightDp = (tierHeightDp * tierCount) + (gapDp * (tierCount - 1))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeightDp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val gapPx = gapDp.toPx()
                    val rowH = (size.height - gapPx * (tierCount - 1)) / tierCount
                    val centerX = size.width / 2f
                    val minTopHalfWidth = size.width * 0.24f
                    val maxBottomHalfWidth = size.width * 0.50f

                    tiersTopToBottom.forEachIndexed { idx, _ ->
                        val topFraction = idx.toFloat() / tierCount.toFloat()
                        val bottomFraction = (idx + 1).toFloat() / tierCount.toFloat()
                        val topHalfW = (minTopHalfWidth + (maxBottomHalfWidth - minTopHalfWidth) * topFraction) * fillProgress
                        val bottomHalfW = (minTopHalfWidth + (maxBottomHalfWidth - minTopHalfWidth) * bottomFraction) * fillProgress

                        val yTop = idx * (rowH + gapPx)
                        val yBottom = yTop + rowH

                        val path = Path().apply {
                            moveTo(centerX - topHalfW, yTop)
                            lineTo(centerX + topHalfW, yTop)
                            lineTo(centerX + bottomHalfW, yBottom)
                            lineTo(centerX - bottomHalfW, yBottom)
                            close()
                        }

                        val fillColor = when {
                            allCompleted && idx == 0 -> BrassSecondary
                            allCompleted -> EmeraldPrimary.copy(alpha = 0.72f + (idx * 0.08f).coerceAtMost(0.28f))
                            idx == tierCount - 1 -> EmeraldPrimary
                            idx == tierCount - 2 -> SlateTealTertiary
                            idx == 0 -> BrassSecondary.copy(alpha = 0.88f)
                            else -> EmeraldPrimary.copy(alpha = 0.80f)
                        }

                        drawPath(path = path, color = fillColor)
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.28f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }

                // Centered crisp labels on top of each trapezoid tier
                Column(
                    modifier = Modifier.matchParentSize(),
                    verticalArrangement = Arrangement.spacedBy(gapDp)
                ) {
                    tiersTopToBottom.forEachIndexed { idx, step ->
                        val stepNumber = steps.indexOf(step) + 1
                        val draft = draftsByStep[step]
                        val title = draft?.goalName?.takeIf { it.length <= 24 } ?: step.shortTitle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$stepNumber. $title",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    ),
                                    color = IvoryOnPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (draft != null) {
                                    Text(
                                        text = OnboardingFormatters.formatRub(draft.projectedCapital),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = Color(0xFFF6E7C1),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Идём снизу вверх: от надёжного фундамента (1) к вашей вершине ($tierCount).",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSageOnSurfaceVariant
            )
        }
    }
}

/**
 * Step 1 (Reserve) visual metaphor:
 * 1) Months-of-safety progress gauge (0..6+ months of expenses)
 * 2) Visual comparison: Ordinary account (~3%) vs Liquid Reserve (~14.5-15.8%)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReserveSafetyGaugeCard(
    metrics: ReserveComparisonMetrics,
    modifier: Modifier = Modifier
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val months = metrics.coverageMonths
    val gaugeFractionTarget = ((months ?: 3.0) / 6.0).toFloat().coerceIn(0.08f, 1f)
    val animatedGauge by animateFloatAsState(
        targetValue = if (started) gaugeFractionTarget else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "reserve_months_gauge"
    )

    val maxBar = maxOf(metrics.projectedReserve, metrics.plainAccountProjected, 1.0)
    val plainRatio by animateFloatAsState(
        targetValue = if (started) (metrics.plainAccountProjected / maxBar).toFloat().coerceIn(0.15f, 1f) else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "reserve_plain_bar"
    )
    val reserveRatio by animateFloatAsState(
        targetValue = if (started) (metrics.projectedReserve / maxBar).toFloat().coerceIn(0.2f, 1f) else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "reserve_plan_bar"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_reserve_gauge")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (months != null) {
                val rounded = (months * 10.0).roundToInt() / 10.0
                val monthsStr = String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ЗАПАС СПОКОЙСТВИЯ СЕМЬИ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 15.sp
                            ),
                            color = BrassSecondary,
                            maxLines = 2,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .padding(end = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MintSageContainer.copy(alpha = 0.7f),
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Text(
                                text = "$monthsStr мес. расходов",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldPrimary,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Gauge track with 3-month milestone marker
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(WarmStoneSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedGauge)
                                .height(14.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(EmeraldPrimary)
                        )
                        // 3-month ideal minimum tick line at 50%
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val xMid = size.width * 0.5f
                            drawLine(
                                color = BrassSecondary,
                                start = Offset(xMid, 0f),
                                end = Offset(xMid, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0 мес", style = MaterialTheme.typography.labelSmall, color = MutedSageOnSurfaceVariant)
                        Text("3 мес (база)", style = MaterialTheme.typography.labelSmall, color = BrassSecondary)
                        Text("6+ мес", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                    }
                }
            }

            // Clean reserve projection (without 3% bank comparison)
            val totalDeposited = (metrics.initialAmount + metrics.monthlyContribution * metrics.termMonths)
                .coerceAtLeast(0.0)
            val pureGain = (metrics.projectedReserve - totalDeposited).coerceAtLeast(0.0)
            val depositFraction = if (metrics.projectedReserve > 0.0) {
                (totalDeposited / metrics.projectedReserve).toFloat().coerceIn(0.15f, 1f)
            } else {
                1f
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "КАК РАСТЁТ РЕЗЕРВ (${termLabelRu(metrics.termMonths).uppercase()})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MutedSageOnSurfaceVariant
                )

                ComparisonBarRow(
                    label = "Ваши вложения",
                    amountText = OnboardingFormatters.formatRub(totalDeposited),
                    fraction = depositFraction,
                    barColor = WarmStoneSurfaceVariant.copy(alpha = 0.95f),
                    textColor = MutedSageOnSurfaceVariant
                )
                ComparisonBarRow(
                    label = "Ликвидный резерв (~${OnboardingFormatters.formatPercent(metrics.yieldPercent)})",
                    amountText = OnboardingFormatters.formatRub(metrics.projectedReserve),
                    fraction = reserveRatio,
                    barColor = EmeraldPrimary,
                    textColor = EmeraldPrimary
                )

                if (pureGain > 100.0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ParchmentGoldContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Дополнительный процентный доход за ${termLabelRu(metrics.termMonths)}: +${OnboardingFormatters.formatRub(pureGain)} при свободном доступе к деньгам.",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                lineHeight = 17.5.sp
                            ),
                            color = CharcoalOnBackground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    amountText: String,
    fraction: Float,
    barColor: Color,
    textColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = CharcoalOnBackground,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = textColor,
                textAlign = TextAlign.End,
                maxLines = 2
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(WarmStoneSurfaceVariant.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(9.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

/**
 * Step 2 (Life Protection) visual metaphor:
 * "Day-1 Leverage Shield" — small monthly contribution unlocks immediate full protection limit.
 */
@Composable
fun LifeLeverageShieldCard(
    metrics: LifeLeverageMetrics,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_life_leverage")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ЭФФЕКТ ЗАЩИТНОГО ПЛЕЧА С 1-ГО ДНЯ",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = BrassSecondary
            )

            val stackVertically = LocalDensity.current.fontScale >= 1.25f

            val contributionTile: @Composable (Modifier) -> Unit = { tileMod ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmStoneSurfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = tileMod
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Ваш взнос",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(metrics.monthlyPremium),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "в месяц",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }
            }

            val shieldTile: @Composable (Modifier) -> Unit = { tileMod ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldPrimary,
                    border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
                    modifier = tileMod
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = Color(0xFFF6D58E),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Щит сразу",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF6D58E),
                                maxLines = 2
                            )
                        }
                        Text(
                            text = OnboardingFormatters.formatRub(metrics.insuranceLimit),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryOnPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "на ${termLabelRu(metrics.termMonths)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFC8D7D0)
                        )
                    }
                }
            }

            if (stackVertically) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    contributionTile(Modifier.fillMaxWidth())
                    if (metrics.leverageVsMonthly > 1) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ParchmentGoldContainer,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "Плечо защиты ×${metrics.leverageVsMonthly}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BrassSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    shieldTile(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    contributionTile(Modifier.weight(0.42f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (metrics.leverageVsMonthly > 1) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ParchmentGoldContainer
                            ) {
                                Text(
                                    text = "×${metrics.leverageVsMonthly}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BrassSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    shieldTile(Modifier.weight(0.58f))
                }
            }

            if (metrics.taxBenefitTotal > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintSageContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Социальный налоговый вычет 13% вернёт до +${OnboardingFormatters.formatRub(metrics.taxBenefitTotal)} за срок программы.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/**
 * Step 3 (Pension / Long Horizon) visual metaphor:
 * 3-layer Compound Growth breakdown — Personal Contributions vs State Support vs Market Compound Return.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompoundGrowth3LayerCard(
    breakdown: CompoundGrowthBreakdown,
    termMonths: Int,
    footnote: String? = null,
    modifier: Modifier = Modifier
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "compound_3layer_anim"
    )

    val personalColor = Color(0xFF7B8C85)
    val stateColor = BrassSecondary
    val marketColor = EmeraldPrimary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_compound_3layer")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ИЗ ЧЕГО СКЛАДЫВАЕТСЯ КАПИТАЛ ЧЕРЕЗ ${termLabelRu(termMonths).uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = "Сила сложного процента и господдержки",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            }

            // Animated 3-segment stacked bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WarmStoneSurfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(animProgress)
                        .height(22.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (breakdown.personalPct > 0) {
                        Box(
                            modifier = Modifier
                                .weight(breakdown.personalPct.toFloat())
                                .height(22.dp)
                                .background(personalColor)
                        )
                    }
                    if (breakdown.statePct > 0) {
                        Box(
                            modifier = Modifier
                                .weight(breakdown.statePct.toFloat())
                                .height(22.dp)
                                .background(stateColor)
                        )
                    }
                    if (breakdown.marketPct > 0) {
                        Box(
                            modifier = Modifier
                                .weight(breakdown.marketPct.toFloat())
                                .height(22.dp)
                                .background(marketColor)
                        )
                    }
                }
            }

            // Detailed 3-row legend
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BreakdownLegendRow(
                    dotColor = personalColor,
                    label = "Ваши личные взносы",
                    pct = breakdown.personalPct,
                    amount = breakdown.personalContributions
                )
                if (breakdown.stateSupport > 0.0) {
                    BreakdownLegendRow(
                        dotColor = stateColor,
                        label = "Доплата государства (ПДС + вычеты)",
                        pct = breakdown.statePct,
                        amount = breakdown.stateSupport
                    )
                }
                BreakdownLegendRow(
                    dotColor = marketColor,
                    label = "Инвестиционный доход (сложный %)",
                    pct = breakdown.marketPct,
                    amount = breakdown.investmentIncome
                )
            }

            if (breakdown.marketPct + breakdown.statePct >= 40) {
                val summarySource = if (breakdown.stateSupport > 0.0) {
                    "рынок и государство"
                } else {
                    "инвестиционный доход портфеля"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintSageContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${breakdown.marketPct + breakdown.statePct}% итогового капитала создаёт $summarySource, а не ваш кошелёк.",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (!footnote.isNullOrBlank()) {
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BreakdownLegendRow(
    dotColor: Color,
    label: String,
    pct: Int,
    amount: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "$label ($pct%)",
                style = MaterialTheme.typography.bodySmall,
                color = CharcoalOnBackground,
                maxLines = 3
            )
        }
        Text(
            text = OnboardingFormatters.formatRub(amount),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary,
            textAlign = TextAlign.End,
            maxLines = 2
        )
    }
}

/**
 * Step 4 (Main Goal) visual metaphor:
 * 1) Inflation bridge timeline: Today's price -> Future target capital
 * 2) Monthly family budget flow: Mandatory expenses / Plan contributions / Remaining for life
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainGoalInflationAndBudgetCard(
    draft: GoalTuningDraft,
    budget: MonthlyBudgetBreakdown?,
    inflationPct: Double? = null,
    modifier: Modifier = Modifier
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(680, easing = FastOutSlowInEasing),
        label = "main_goal_visual_anim"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1) Inflation bridge card
        if (draft.targetAmountInitial > 0.0) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("presentation_inflation_bridge")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "МАРШРУТ ЦЕЛИ С УЧЁТОМ ИНФЛЯЦИИ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrassSecondary
                    )
                    val largeFont = LocalDensity.current.fontScale >= 1.25f
                    if (largeFont) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Сегодня",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedSageOnSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(draft.targetAmountInitial),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CharcoalOnBackground,
                                    textAlign = TextAlign.End,
                                    maxLines = 2
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "К дате цели (${termLabelRu(draft.termMonths)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedSageOnSurfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(draft.projectedCapital),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldPrimary,
                                    textAlign = TextAlign.End,
                                    maxLines = 2
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Сегодня",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSageOnSurfaceVariant
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(draft.targetAmountInitial),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CharcoalOnBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ParchmentGoldContainer
                            ) {
                                Text(
                                    text = termLabelRu(draft.termMonths),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = BrassSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "К дате цели",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSageOnSurfaceVariant,
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(draft.projectedCapital),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldPrimary,
                                    textAlign = TextAlign.End,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Timeline rail
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(WarmStoneSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animProgress)
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(EmeraldPrimary)
                        )
                    }

                    val years = (draft.termMonths / 12.0).coerceAtLeast(0.5)
                    val impliedInfl = if (draft.targetAmountInitial > 0.0 && draft.projectedCapital > draft.targetAmountInitial) {
                        (Math.pow(draft.projectedCapital / draft.targetAmountInitial, 1.0 / years) - 1.0) * 100.0
                    } else {
                        null
                    }
                    val shownInfl = (inflationPct ?: impliedInfl)?.takeIf { it in 0.5..30.0 }
                    val inflRateText = shownInfl?.let {
                        "базовая инфляция ~${OnboardingFormatters.formatPercent(it)} в год"
                    } ?: "базовая прогнозная инфляция"
                    Text(
                        text = "В расчёт заложена $inflRateText (не индивидуальный прогноз рынка). Фактическую стоимость цели и темп инфляции уточняем каждые 3 месяца при ребалансировке плана.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 16.5.sp
                        ),
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }
        }

        // 2) Monthly family budget breakdown card
        if (budget != null) {
            val fixedColor = Color(0xFFB7B3A8)
            val planColor = if (budget.isOverloaded) TerracottaError else EmeraldPrimary
            val freeColor = Color(0xFF4F8E75)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (budget.isOverloaded) Color(0xFFFFF4F1) else PureCardSurface,
                border = BorderStroke(
                    1.dp,
                    if (budget.isOverloaded) TerracottaError.copy(alpha = 0.45f) else SubtleHairlineOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("presentation_budget_breakdown")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "КАК РАСПРЕДЕЛЯЕТСЯ МЕСЯЧНЫЙ ДОХОД",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (budget.isOverloaded) TerracottaError else BrassSecondary,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .padding(end = 8.dp)
                        )
                        budget.freeCashflowLoadPct?.let { pct ->
                            Text(
                                text = "$pct% остатка",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = planColor,
                                maxLines = 2,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(WarmStoneSurfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth(animProgress)
                                .height(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (budget.fixedPct > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(budget.fixedPct.toFloat())
                                        .height(18.dp)
                                        .background(fixedColor)
                                )
                            }
                            if (budget.planPct > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(budget.planPct.toFloat())
                                        .height(18.dp)
                                        .background(planColor)
                                )
                            }
                            if (budget.freePct > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(budget.freePct.toFloat())
                                        .height(18.dp)
                                        .background(freeColor)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (budget.fixedExpensesAndCredits > 0.0) {
                            BreakdownLegendRow(
                                dotColor = fixedColor,
                                label = "Расходы и кредиты",
                                pct = budget.fixedPct,
                                amount = budget.fixedExpensesAndCredits
                            )
                        }
                        BreakdownLegendRow(
                            dotColor = planColor,
                            label = "Все взносы по плану",
                            pct = budget.planPct,
                            amount = budget.planMonthlyContributions
                        )
                        if (budget.remainingForLife > 0.0) {
                            BreakdownLegendRow(
                                dotColor = freeColor,
                                label = "Свободный остаток на жизнь",
                                pct = budget.freePct,
                                amount = budget.remainingForLife
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Contextual "Ask Athena" quick Q&A chips for each presentation step.
 * Tapping a chip types out a personalized answer backed by the client's real numbers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AthenaQuickQaSection(
    stepKey: String,
    questions: List<AthenaQuickQuestion>,
    modifier: Modifier = Modifier,
    headerTitle: String = "Частые вопросы к Афине по этому этапу"
) {
    if (questions.isEmpty()) return
    var selectedQuestionId by remember(stepKey) { mutableStateOf<String?>(null) }
    val activeQuestion = questions.firstOrNull { it.id == selectedQuestionId }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_qa_section_$stepKey")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = null,
                    tint = BrassSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                questions.forEach { q ->
                    val isSelected = q.id == selectedQuestionId
                    Surface(
                        onClick = {
                            selectedQuestionId = if (isSelected) null else q.id
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) EmeraldPrimary else MintSageContainer.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) EmeraldPrimary else EmeraldPrimary.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("presentation_qa_chip_${q.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = if (isSelected) Color(0xFFF6D58E) else BrassSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = q.prompt,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) IvoryOnPrimary else EmeraldPrimary
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = activeQuestion != null,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
            ) {
                activeQuestion?.let { question ->
                    AthenaTypedAnswerBubble(
                        transitionKey = "${stepKey}_${question.id}",
                        answerText = question.answer
                    )
                }
            }
        }
    }
}

@Composable
private fun AthenaTypedAnswerBubble(
    transitionKey: Any,
    answerText: String
) {
    val choreography = rememberAthenaChoreography(
        transitionKey = transitionKey,
        message = answerText,
        thinkingDurationMs = 220L,
        pauseAfterTextMs = 80L
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { choreography.skipToReady() }
            .testTag("presentation_qa_answer_bubble")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AthenaLeafSeal(size = 20.dp)
                Text(
                    text = if (choreography.isThinking) "АФИНА СЧИТАЕТ..." else "ОТВЕТ АФИНЫ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary
                )
            }
            AnimatedContent(
                targetState = choreography.isThinking,
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                label = "athena_qa_typing"
            ) { thinking ->
                if (thinking) {
                    AthenaThinkingLoader(label = "Афина сверяет цифры вашего плана")
                } else {
                    Text(
                        text = if (choreography.isTyping) {
                            "${choreography.displayedText}▍"
                        } else {
                            choreography.displayedText
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}
