package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PlanStateBenefits
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.RebalancePromptState
import com.example.ui.dashboard.budget.MonthlyCheckInUiState
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.SuccessGreenContainerLight
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import java.util.Calendar
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Light warm-cream Hero Capital Card with subtle growth sparkline chart on the right,
 * inspired by modern Private Banking / WealthTech design.
 */
@Composable
fun HomeCapitalSparklineCard(
    totalInitialCapital: Double,
    projectedCapital: Double,
    netWorth: Double?,
    avgYieldPercent: Double?,
    totalMonthlyReplenishment: Double,
    onOpenPortfolio: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Prefer real current capital (or netWorth if available), falling back to projected capital
    val headlineAmount = when {
        totalInitialCapital > 0.0 -> totalInitialCapital
        netWorth != null && netWorth > 0.0 -> netWorth
        else -> projectedCapital
    }
    val headlineLabel = when {
        totalInitialCapital > 0.0 || (netWorth != null && netWorth > 0.0) -> "Общий капитал"
        else -> "Целевой капитал"
    }

    val sparklinePoints = remember(totalInitialCapital, projectedCapital, totalMonthlyReplenishment, avgYieldPercent) {
        buildSparklineSeries(
            initial = totalInitialCapital.coerceAtLeast(100_000.0),
            monthly = totalMonthlyReplenishment,
            annualYieldPct = avgYieldPercent ?: 12.0,
            projectedTarget = projectedCapital
        )
    }

    val cardBg = Brush.linearGradient(
        colors = listOf(
            Color(0xFFF3F1E9),
            Color(0xFFEBECE4),
            Color(0xFFE2E8E0)
        )
    )

    Surface(
        onClick = onOpenPortfolio,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_capital_sparkline_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg)
        ) {
            // Subtle rising sparkline area chart anchored on the right side
            CapitalMiniSparkline(
                points = sparklinePoints,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth(0.46f)
                    .height(86.dp)
                    .padding(top = 12.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = headlineLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = MutedSageOnSurfaceVariant
                )

                Text(
                    text = OnboardingFormatters.formatRub(headlineAmount),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val yieldPillText = when {
                        avgYieldPercent != null && avgYieldPercent > 0.0 -> {
                            "+${OnboardingFormatters.formatPercent(avgYieldPercent)} в год"
                        }
                        projectedCapital > headlineAmount -> {
                            "Прогноз ${OnboardingFormatters.formatRub(projectedCapital)}"
                        }
                        else -> "Смотреть портфель"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SuccessGreenContainerLight,
                        border = BorderStroke(0.6.dp, SuccessGreenLight.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = yieldPillText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                ),
                                color = SuccessGreenLight,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = SuccessGreenLight,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapitalMiniSparkline(
    points: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: 0f
        val maxVal = points.maxOrNull() ?: 1f
        val range = (maxVal - minVal).coerceAtLeast(0.001f)
        val w = size.width
        val h = size.height
        val topPad = h * 0.14f
        val bottomPad = h * 0.12f
        val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

        val coords = points.mapIndexed { i, v ->
            val x = (i.toFloat() / (points.size - 1).toFloat()) * w
            val norm = (v - minVal) / range
            val y = h - bottomPad - (norm * usableH)
            x to y
        }

        val linePath = Path().apply {
            moveTo(coords.first().first, coords.first().second)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val curr = coords[i]
                val midX = (prev.first + curr.first) / 2f
                cubicTo(midX, prev.second, midX, curr.second, curr.first, curr.second)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().first, h)
            lineTo(coords.first().first, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    EmeraldPrimary.copy(alpha = 0.24f),
                    EmeraldPrimary.copy(alpha = 0.08f),
                    Color.Transparent
                )
            )
        )

        drawPath(
            path = linePath,
            color = EmeraldPrimary.copy(alpha = 0.85f),
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Signature Deep Forest Emerald «Финансовый план» container holding up to 3 crisp white goal cards.
 */
@Composable
fun HomeFinancialPlanCard(
    goals: List<CalculatedGoalResultDto>,
    onGoalClick: (Int) -> Unit,
    onOpenAllGoals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prioritizedGoals = remember(goals) {
        val indexed = goals.mapIndexed { idx, goal -> idx to goal }
        val ordered = buildList {
            indexed.firstOrNull { PortfolioAnalytics.isReserveGoal(it.second) }?.let(::add)
            indexed.firstOrNull {
                PortfolioAnalytics.isPensionGoal(it.second) || PortfolioAnalytics.isPassiveIncomeGoal(it.second)
            }?.let { if (it !in this) add(it) }
            indexed.firstOrNull { PortfolioAnalytics.isLifeGoal(it.second) }?.let { if (it !in this) add(it) }
            indexed.forEach { if (size < 3 && it !in this) add(it) }
        }
        ordered.take(3)
    }

    val containerGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0E3929),
            EmeraldPrimary,
            Color(0xFF0B2B20)
        )
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_financial_plan_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerGradient)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Финансовый план",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    ),
                    color = IvoryOnPrimary
                )

                Surface(
                    onClick = onOpenAllGoals,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.testTag("home_plan_all_goals_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (goals.size > 3) "Все (${goals.size})" else "Все цели",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = IvoryOnPrimary.copy(alpha = 0.92f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = IvoryOnPrimary.copy(alpha = 0.92f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (prioritizedGoals.isEmpty()) {
                Surface(
                    onClick = onOpenAllGoals,
                    shape = RoundedCornerShape(16.dp),
                    color = PureCardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Добавьте первую финансовую цель, чтобы отслеживать прогресс плана.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                prioritizedGoals.forEach { (originalIndex, goal) ->
                    HomeCompactGoalRowCard(
                        goal = goal,
                        onClick = { onGoalClick(originalIndex) },
                        testTag = "home_goal_card_$originalIndex"
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCompactGoalRowCard(
    goal: CalculatedGoalResultDto,
    onClick: () -> Unit,
    testTag: String
) {
    val isLife = PortfolioAnalytics.isLifeGoal(goal)
    val isReserve = PortfolioAnalytics.isReserveGoal(goal)
    val isPension = PortfolioAnalytics.isPensionGoal(goal) || PortfolioAnalytics.isPassiveIncomeGoal(goal)

    val initial = PortfolioAnalytics.effectiveInitialCapital(goal)
    val monthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
    val target = PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
    val progressRatio = when {
        isLife -> null
        target > 0.0 -> (initial / target).toFloat().coerceIn(0.04f, 1f)
        else -> null
    }
    val progressPercent = progressRatio?.let { (it * 100f).roundToInt().coerceIn(0, 100) }

    val (icon, iconTint, iconBg) = resolveGoalBadgeStyle(goal)

    val subtitle = when {
        isLife -> {
            val coverage = goal.summary?.targetCoverage ?: goal.nsjCalculation?.totalLimit ?: target
            val termMonths = goal.summary?.targetMonths
            buildString {
                if (coverage > 0.0) append("Покрытие ${OnboardingFormatters.formatRub(coverage)}")
                if (termMonths != null && termMonths >= 12) {
                    if (isNotEmpty()) append(" • ")
                    append("${termMonths / 12} лет")
                }
            }.ifBlank { "Защита капитала и семьи" }
        }
        isReserve -> {
            buildString {
                append(OnboardingFormatters.formatRub(initial))
                if (target > 0.0) {
                    append(" из ")
                    append(OnboardingFormatters.formatRub(target))
                }
            }
        }
        else -> {
            buildString {
                if (initial > 0.0) {
                    append(OnboardingFormatters.formatRub(initial))
                } else if (target > 0.0) {
                    append("Цель ${OnboardingFormatters.formatRub(target)}")
                }
                if (monthly > 0.0) {
                    if (isNotEmpty()) append(" • ")
                    append("${OnboardingFormatters.formatRub(monthly)}/мес")
                }
            }.ifBlank { "В плане" }
        }
    }

    val statusPillText: String? = when {
        isLife -> "Активна"
        isReserve && progressPercent != null -> null
        isPension -> "В плане"
        progressPercent != null && progressPercent >= 100 -> "Готово"
        progressPercent != null && progressPercent >= 15 -> null
        else -> "В плане"
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = PureCardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = goal.goalName ?: "Финансовая цель",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        ),
                        color = CharcoalOnBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    if (statusPillText != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SuccessGreenContainerLight
                        ) {
                            Text(
                                text = statusPillText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = SuccessGreenLight,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else if (progressPercent != null) {
                        Text(
                            text = "$progressPercent%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = EmeraldPrimary
                        )
                    }
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (progressRatio != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(WarmStoneSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressRatio)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(EmeraldPrimary)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean «Ближайшие события» card integrating monthly replenishment schedule,
 * monthly budget check-in, and semi-annual rebalance smoothly.
 */
@Composable
fun HomeUpcomingEventsCard(
    totalMonthlyReplenishment: Double,
    checkInState: MonthlyCheckInUiState,
    rebalancePrompt: RebalancePromptState?,
    onOpenReplenishments: () -> Unit,
    onOpenBudgetCheckIn: () -> Unit,
    onOpenRebalance: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val events = remember(totalMonthlyReplenishment, checkInState, rebalancePrompt) {
        buildUpcomingEvents(
            totalMonthlyReplenishment = totalMonthlyReplenishment,
            checkInState = checkInState,
            rebalancePrompt = rebalancePrompt
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_upcoming_events_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Ближайшие события",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                ),
                color = CharcoalOnBackground,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            events.forEachIndexed { idx, event ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = SubtleHairlineOutline.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            when (event.action) {
                                UpcomingEventAction.REPLENISHMENTS -> onOpenReplenishments()
                                UpcomingEventAction.BUDGET_CHECKIN -> onOpenBudgetCheckIn()
                                UpcomingEventAction.REBALANCE -> onOpenRebalance()
                                UpcomingEventAction.REPORTS -> onOpenReports()
                            }
                        }
                        .padding(vertical = 10.dp, horizontal = 2.dp)
                        .testTag("home_event_row_$idx"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = event.dateLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp
                        ),
                        color = MutedSageOnSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.width(52.dp)
                    )

                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = CharcoalOnBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!event.trailingHighlight.isNullOrBlank()) {
                        Text(
                            text = event.trailingHighlight,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = if (event.isAlertAccent) BrassSecondary else SuccessGreenLight,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MutedSageOnSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact warm-cream «Совет от Афины» strip at the bottom of the Home dashboard.
 * Tapping launches Live Chat with Athena preloaded with the exact topic.
 */
@Composable
fun HomeAthenaTipBanner(
    dashboard: ClientDashboardData,
    goals: List<CalculatedGoalResultDto>,
    stateBenefits: PlanStateBenefits,
    checkInState: MonthlyCheckInUiState,
    onAskAthena: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val (tipText, chatPrompt) = remember(dashboard, goals, stateBenefits, checkInState) {
        buildSmartAthenaHomeTip(goals, stateBenefits, checkInState)
    }

    Surface(
        onClick = { onAskAthena(chatPrompt) },
        shape = RoundedCornerShape(18.dp),
        color = ParchmentGoldContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("home_athena_tip_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFBE9BF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = "Совет от Афины",
                    tint = BrassSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            color = CharcoalOnBackground
                        )
                    ) {
                        append("Совет от Афины: ")
                    }
                    withStyle(SpanStyle(color = CharcoalOnBackground.copy(alpha = 0.85f))) {
                        append(tipText)
                        append(" ")
                    }
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldPrimary
                        )
                    ) {
                        append("Подробнее →")
                    }
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.5.sp
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private enum class UpcomingEventAction {
    REPLENISHMENTS,
    BUDGET_CHECKIN,
    REBALANCE,
    REPORTS
}

private data class UpcomingEventRow(
    val dateLabel: String,
    val title: String,
    val trailingHighlight: String?,
    val isAlertAccent: Boolean = false,
    val action: UpcomingEventAction
)

private fun buildUpcomingEvents(
    totalMonthlyReplenishment: Double,
    checkInState: MonthlyCheckInUiState,
    rebalancePrompt: RebalancePromptState?
): List<UpcomingEventRow> {
    val cal = Calendar.getInstance()
    val todayDay = cal.get(Calendar.DAY_OF_MONTH)
    val shortMonths = arrayOf("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
    val reminderDay = checkInState.reminderDayOfMonth.coerceIn(1, 28)

    val nextReplenishCal = Calendar.getInstance().apply {
        if (todayDay > reminderDay) {
            add(Calendar.MONTH, 1)
        }
        set(Calendar.DAY_OF_MONTH, reminderDay)
    }
    val replenishDateLabel = "${nextReplenishCal.get(Calendar.DAY_OF_MONTH)} ${shortMonths[nextReplenishCal.get(Calendar.MONTH)]}"

    val checkInDateCal = Calendar.getInstance().apply {
        val targetDay = (reminderDay + 5).coerceAtMost(28)
        if (todayDay > targetDay) add(Calendar.MONTH, 1)
        set(Calendar.DAY_OF_MONTH, targetDay)
    }
    val secondDateLabel = "${checkInDateCal.get(Calendar.DAY_OF_MONTH)} ${shortMonths[checkInDateCal.get(Calendar.MONTH)]}"

    return buildList {
        if (totalMonthlyReplenishment > 0.0) {
            val pendingCount = checkInState.replenishmentItems.count { !it.isCompleted }
            val allDone = checkInState.replenishmentItems.isNotEmpty() && pendingCount == 0
            add(
                UpcomingEventRow(
                    dateLabel = if (allDone) replenishDateLabel else "Сейчас",
                    title = if (allDone) "Следующее пополнение" else "Пополнение портфеля",
                    trailingHighlight = "+${OnboardingFormatters.formatRub(totalMonthlyReplenishment)}",
                    action = UpcomingEventAction.REPLENISHMENTS
                )
            )
        }

        if (rebalancePrompt != null) {
            add(
                UpcomingEventRow(
                    dateLabel = "Важно",
                    title = "Полугодовая сверка портфеля",
                    trailingHighlight = "Проверить",
                    isAlertAccent = true,
                    action = UpcomingEventAction.REBALANCE
                )
            )
        }

        if (!checkInState.hasLoggedExpenses) {
            add(
                UpcomingEventRow(
                    dateLabel = secondDateLabel,
                    title = "Сверка бюджета за месяц",
                    trailingHighlight = "Загрузить",
                    action = UpcomingEventAction.BUDGET_CHECKIN
                )
            )
        } else {
            add(
                UpcomingEventRow(
                    dateLabel = secondDateLabel,
                    title = "Отчёт о результатах ПФП",
                    trailingHighlight = null,
                    action = UpcomingEventAction.REPORTS
                )
            )
        }
    }.take(3)
}

private fun buildSmartAthenaHomeTip(
    goals: List<CalculatedGoalResultDto>,
    stateBenefits: PlanStateBenefits,
    checkInState: MonthlyCheckInUiState
): Pair<String, String> {
    val reserveGoal = goals.firstOrNull { PortfolioAnalytics.isReserveGoal(it) }
    if (reserveGoal != null) {
        val current = PortfolioAnalytics.effectiveInitialCapital(reserveGoal)
        val target = PortfolioAnalytics.effectiveTargetOrProjectedCapital(reserveGoal)
        val gap = (target - current).coerceAtLeast(0.0)
        if (target > 0.0 && gap > 1_000.0 && (current / target) in 0.25..0.98) {
            val formattedGap = OnboardingFormatters.formatRub(gap)
            return Pair(
                "добавьте $formattedGap в финрезерв, чтобы закрыть подушку на 100%.",
                "Подскажи, как быстрее и выгоднее закрыть оставшиеся $formattedGap до 100% финансового резерва и где лучше держать эти деньги?"
            )
        }
    }

    if (!checkInState.hasLoggedExpenses) {
        return Pair(
            "загрузите выписку за прошлый месяц — разберём расходы и найдём свободные деньги на цели.",
            "Как мне правильно разобрать семейный бюджет за прошлый месяц и сколько комфортно направлять на цели ПФП?"
        )
    }

    if (stateBenefits.total > 0.0) {
        val benefitStr = OnboardingFormatters.formatRub(stateBenefits.total)
        return Pair(
            "по вашему плану доступно +$benefitStr налоговых вычетов и софинансирования — проверьте сроки взносов.",
            "Объясни пошагово, как мне получить все доступные +$benefitStr по налоговым вычетам и софинансированию в моём плане."
        )
    }

    return Pair(
        "спросите меня о любом инструменте в портфеле или как ускорить достижение ваших целей.",
        "Сделай короткий разбор моего финансового плана: что сейчас самое сильное и что можно улучшить?"
    )
}

private fun resolveGoalBadgeStyle(goal: CalculatedGoalResultDto): Triple<ImageVector, Color, Color> {
    val type = goal.goalType.orEmpty().uppercase(Locale.ROOT)
    val name = goal.goalName.orEmpty().lowercase(Locale.ROOT)
    return when {
        PortfolioAnalytics.isReserveGoal(goal) || name.contains("резерв") || name.contains("подуш") -> {
            Triple(Icons.Filled.Shield, EmeraldPrimary, Color(0xFFE5EFE9))
        }
        PortfolioAnalytics.isLifeGoal(goal) || name.contains("жизн") || name.contains("защит") -> {
            Triple(Icons.Filled.Favorite, TerracottaError, Color(0xFFFCE9E6))
        }
        PortfolioAnalytics.isPensionGoal(goal) || PortfolioAnalytics.isPassiveIncomeGoal(goal) ||
            name.contains("пенс") || name.contains("пассив") -> {
            Triple(Icons.Filled.BeachAccess, Color(0xFF2B6F4B), Color(0xFFE7F2EA))
        }
        type.contains("REAL_ESTATE") || name.contains("кварт") || name.contains("дом") || name.contains("ипотек") -> {
            Triple(Icons.Filled.Home, BrassSecondary, ParchmentGoldContainer)
        }
        type.contains("EDUCATION") || name.contains("образ") || name.contains("ребен") || name.contains("дет") -> {
            Triple(Icons.Filled.School, Color(0xFF2B5956), Color(0xFFDCEBE9))
        }
        type.contains("CAR") || name.contains("авто") || name.contains("машин") -> {
            Triple(Icons.Filled.DirectionsCar, EmeraldPrimary, MintSageContainer)
        }
        type.contains("TRAVEL") || name.contains("путеш") || name.contains("отпуск") -> {
            Triple(Icons.Filled.FlightTakeoff, Color(0xFF2B5956), Color(0xFFDCEBE9))
        }
        else -> {
            Triple(Icons.Filled.TrendingUp, EmeraldPrimary, Color(0xFFE6EFE9))
        }
    }
}

private fun buildSparklineSeries(
    initial: Double,
    monthly: Double,
    annualYieldPct: Double,
    projectedTarget: Double
): List<Float> {
    val r = (annualYieldPct.coerceIn(4.0, 28.0) / 100.0) / 12.0
    val base = initial.coerceAtLeast(50_000.0)
    // Gentle realistic upward trajectory with slight market waves like the mockup
    val raw = List(10) { step ->
        val months = step * 4
        val compounded = base * (1.0 + r).pow(months) +
            if (r > 0.0) monthly * (((1.0 + r).pow(months) - 1.0) / r) else monthly * months
        val wave = when (step) {
            3 -> 0.96
            6 -> 0.94
            7 -> 0.97
            else -> 1.0
        }
        (compounded * wave).toFloat()
    }
    val finalVal = raw.lastOrNull() ?: 1f
    val firstVal = raw.firstOrNull() ?: 0f
    return if (finalVal <= firstVal && projectedTarget > 0.0) {
        listOf(0.20f, 0.30f, 0.42f, 0.38f, 0.56f, 0.62f, 0.57f, 0.72f, 0.85f, 1.0f)
    } else {
        raw
    }
}
