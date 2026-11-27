package com.example.ui.dashboard.sections

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AthenaHomeBriefingState
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.GoalSemanticGroupKind
import com.example.ui.dashboard.PlanStateBenefits
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.RebalancePromptState
import com.example.ui.dashboard.SemanticGoalGroup
import com.example.ui.dashboard.budget.MonthlyCheckInUiState
import com.example.ui.dashboard.chat.formatAthenaMarkdown
import com.example.ui.onboarding.components.GoalTypeVisualBadge
import com.example.ui.theme.AlabasterBackground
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
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Calm staggered entrance animation for Private Banking Home dashboard cards.
 */
@Composable
fun HomeAnimatedEntrance(
    orderIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((orderIndex.coerceIn(0, 8) * 50L))
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
            initialOffsetY = { (it * 0.08f).roundToInt().coerceIn(10, 26) }
        ),
        modifier = modifier
    ) {
        content()
    }
}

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
                    maxLines = 2,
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
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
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
 * Signature Deep Forest Emerald «Финансовый план» container holding client goals
 * organized into visual semantic blocks (Резерв и защита, Достойная пенсия / Пассивный доход,
 * Остальные цели, Наследство) with explicit target Month + Year on every goal except Reserve & Life.
 */
@Composable
fun HomeFinancialPlanCard(
    goals: List<CalculatedGoalResultDto>,
    onGoalClick: (Int) -> Unit,
    onOpenAllGoals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticGroups = remember(goals) {
        PortfolioAnalytics.groupGoalsSemantically(goals)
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
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("home_financial_plan_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerGradient)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            text = if (goals.isNotEmpty()) "ПФП (${goals.size})" else "ПФП",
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

            if (semanticGroups.isEmpty()) {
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
                semanticGroups.forEach { group ->
                    HomeSemanticGoalBlock(
                        group = group,
                        onGoalClick = onGoalClick
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSemanticGoalBlock(
    group: SemanticGoalGroup,
    onGoalClick: (Int) -> Unit
) {
    val isInheritance = group.kind == GoalSemanticGroupKind.INHERITANCE
    val groupIcon = when (group.kind) {
        GoalSemanticGroupKind.RESERVE_AND_PROTECTION -> Icons.Outlined.Shield
        GoalSemanticGroupKind.FUTURE_INCOME -> Icons.Outlined.Savings
        GoalSemanticGroupKind.OTHER_GOALS -> Icons.Outlined.Flag
        GoalSemanticGroupKind.INHERITANCE -> Icons.Outlined.WorkspacePremium
    }
    val blockBg = if (isInheritance) {
        Color(0xFFC9A66B).copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.075f)
    }
    val blockBorder = if (isInheritance) {
        Color(0xFFE4C58D).copy(alpha = 0.42f)
    } else {
        Color.White.copy(alpha = 0.13f)
    }
    val headerAccent = if (isInheritance) Color(0xFFF3D9A4) else IvoryOnPrimary.copy(alpha = 0.94f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = blockBg,
        border = BorderStroke(0.9.dp, blockBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_goal_group_${group.kind.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = groupIcon,
                    contentDescription = null,
                    tint = headerAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.2.sp
                    ),
                    color = headerAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (group.items.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${group.items.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = headerAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            group.items.forEach { item ->
                HomeCompactGoalRowCard(
                    goal = item.goal,
                    onClick = { onGoalClick(item.originalIndex) },
                    testTag = "home_goal_card_${item.originalIndex}"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCompactGoalRowCard(
    goal: CalculatedGoalResultDto,
    onClick: () -> Unit,
    testTag: String
) {
    val isLife = PortfolioAnalytics.isLifeGoal(goal)
    val isReserve = PortfolioAnalytics.isReserveGoal(goal)
    val isReserveDone = PortfolioAnalytics.isReserveAchieved(goal)
    val isPassive = PortfolioAnalytics.isPassiveIncomeGoal(goal) || PortfolioAnalytics.isPensionGoal(goal)
    val isRent = PortfolioAnalytics.isRentGoal(goal)

    val monthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
    val costInitial = PortfolioAnalytics.effectiveGoalCostInitial(goal)
    val endCapital = PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
    val desiredIncomeToday = PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(goal)
    val reserveAmount = PortfolioAnalytics.effectiveReserveCurrentAmount(goal)
    val targetMonthYear = remember(goal.termMonths, goal.summary?.targetMonths, goal.goalType, goal.goalTypeId) {
        PortfolioAnalytics.resolveTargetMonthYearForDisplay(goal)
    }
    val visualCategory = remember(goal.goalType, goal.goalTypeId, goal.goalName) {
        PortfolioAnalytics.resolveCategoryForGoal(goal)
    }

    val rightActionText: String? = when {
        isReserveDone -> OnboardingFormatters.formatRub(reserveAmount)
        monthly > 0.0 -> "+${OnboardingFormatters.formatRub(monthly)}/мес"
        isLife -> "Активна"
        else -> null
    }

    val subtitleText = when {
        isReserveDone -> "Резерв сформирован"
        isReserve -> "В резерве: ${OnboardingFormatters.formatRub(reserveAmount)}"
        isLife -> {
            val coverage = goal.summary?.targetCoverage ?: goal.nsjCalculation?.totalLimit ?: endCapital
            if (coverage > 0.0) "Покрытие: ${OnboardingFormatters.formatRub(coverage)}" else "Защита жизни"
        }
        isPassive || isRent -> {
            val monthlyTarget = desiredIncomeToday ?: costInitial
            if (monthlyTarget != null && monthlyTarget > 0.0) {
                "Цель: ${OnboardingFormatters.formatRub(monthlyTarget)}/мес"
            } else {
                "Капитал: ${OnboardingFormatters.formatRub(endCapital)}"
            }
        }
        else -> {
            val todayCost = costInitial ?: endCapital
            "Цель: ${OnboardingFormatters.formatRub(todayCost)}"
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = PureCardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoalTypeVisualBadge(
                type = visualCategory,
                size = 44.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = goal.goalName ?: "Финансовая цель",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.padding(end = 8.dp)
                    )

                    if (!rightActionText.isNullOrBlank()) {
                        Text(
                            text = rightActionText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = if (isReserveDone) CharcoalOnBackground else EmeraldPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Target Month & Year for every goal EXCEPT Liquid Reserve & Life Protection
                if (!targetMonthYear.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Срок: $targetMonthYear",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = EmeraldPrimary.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Monthly Cashflow Summary Card on Home:
 * «Доходы − Расходы − На цели = Свободно» with proportional stacked bar,
 * real expense check-in integration, and quick screenshot import entry.
 */
@Composable
fun HomeCashflowBalanceCard(
    dashboard: ClientDashboardData,
    totalMonthlyReplenishment: Double,
    checkInState: MonthlyCheckInUiState,
    onOpenBudgetImport: () -> Unit,
    onOpenBudgetReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val income = remember(dashboard, checkInState.householdIncome) {
        val fromDashboard = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
            .coerceAtLeast(0.0)
        if (fromDashboard > 0.0) fromDashboard else checkInState.householdIncome.coerceAtLeast(0.0)
    }
    val hasLoggedActuals = checkInState.hasLoggedExpenses
    val expenses = remember(dashboard, checkInState.totalSpent, hasLoggedActuals) {
        if (hasLoggedActuals) {
            checkInState.totalSpent.coerceAtLeast(0.0)
        } else {
            (dashboard.expenses.sumOf { it.amount }.coerceAtLeast(0.0) +
                dashboard.liabilities.sumOf { it.monthlyPayment }.coerceAtLeast(0.0))
                .coerceAtLeast(0.0)
        }
    }

    val planGoalsAmount = totalMonthlyReplenishment.coerceAtLeast(0.0)
    val totalOutflow = expenses + planGoalsAmount
    val remainder = income - totalOutflow
    val isDeficit = income > 0.0 && remainder < -1.0
    val isTight = income > 0.0 && !isDeficit && (totalOutflow / income) >= 0.90

    val statusText = when {
        income <= 0.0 -> "Указать бюджет"
        isDeficit -> "Дефицит"
        isTight -> "Впритык"
        else -> "Комфортно"
    }
    val statusBg = when {
        income <= 0.0 -> WarmStoneSurfaceVariant
        isDeficit -> TerracottaError.copy(alpha = 0.14f)
        isTight -> ParchmentGoldContainer
        else -> SuccessGreenContainerLight
    }
    val statusFg = when {
        income <= 0.0 -> MutedSageOnSurfaceVariant
        isDeficit -> TerracottaError
        isTight -> BrassSecondary
        else -> SuccessGreenLight
    }

    val sourceCaption = when {
        hasLoggedActuals && checkInState.previousMonthLabel.isNotBlank() ->
            "По факту за ${checkInState.previousMonthLabel}"
        hasLoggedActuals -> "По загруженным расходам"
        expenses > 0.0 -> "По данным профиля • сверьте по выписке"
        else -> "Расходы ещё не добавлены"
    }

    val barExpensesColor = Color(0xFFC2B299)
    val barGoalsColor = EmeraldPrimary
    val barRemainderColor = Color(0xFF4CAF7D)

    Surface(
        onClick = { if (hasLoggedActuals) onOpenBudgetReview() else onOpenBudgetImport() },
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDeficit) TerracottaError.copy(alpha = 0.35f) else SubtleHairlineOutline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_cashflow_balance_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MintSageContainer.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (isDeficit) TerracottaError else EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Баланс месяца",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sourceCaption,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        ),
                        color = statusFg,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Proportional stacked allocation bar
            if (income > 0.0) {
                val barDenominator = maxOf(income, totalOutflow, 1.0)
                val expFraction = (expenses / barDenominator).toFloat().coerceIn(0f, 1f)
                val goalsFraction = (planGoalsAmount / barDenominator).toFloat().coerceIn(0f, 1f)
                val freeFraction = (remainder.coerceAtLeast(0.0) / barDenominator).toFloat().coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(WarmStoneSurfaceVariant),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (expFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(expFraction)
                                .fillMaxHeight()
                                .background(barExpensesColor)
                        )
                    }
                    if (goalsFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(goalsFraction)
                                .fillMaxHeight()
                                .background(barGoalsColor)
                        )
                    }
                    if (freeFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(freeFraction)
                                .fillMaxHeight()
                                .background(barRemainderColor)
                        )
                    }
                }
            }

            // Formula breakdown: 3 columns on normal fonts, clean stacked rows on large fonts
            val stackCashflowRows = LocalDensity.current.fontScale >= 1.25f
            if (stackCashflowRows) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CashflowFormulaHorizontalRow(
                        label = "Доходы",
                        value = if (income > 0.0) OnboardingFormatters.formatRub(income) else "—",
                        dotColor = null,
                        valueColor = CharcoalOnBackground
                    )
                    CashflowFormulaHorizontalRow(
                        label = "Расходы",
                        value = if (expenses > 0.0) "−${OnboardingFormatters.formatRub(expenses)}" else "Не указаны",
                        dotColor = barExpensesColor,
                        valueColor = if (expenses > 0.0) CharcoalOnBackground else MutedSageOnSurfaceVariant
                    )
                    CashflowFormulaHorizontalRow(
                        label = "На цели",
                        value = if (planGoalsAmount > 0.0) "−${OnboardingFormatters.formatRub(planGoalsAmount)}" else "0 ₽",
                        dotColor = barGoalsColor,
                        valueColor = EmeraldPrimary
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CashflowFormulaColumn(
                        label = "Доходы",
                        value = if (income > 0.0) OnboardingFormatters.formatRub(income) else "—",
                        dotColor = null,
                        valueColor = CharcoalOnBackground,
                        modifier = Modifier.weight(1f)
                    )
                    CashflowFormulaColumn(
                        label = "Расходы",
                        value = if (expenses > 0.0) "−${OnboardingFormatters.formatRub(expenses)}" else "Не указаны",
                        dotColor = barExpensesColor,
                        valueColor = if (expenses > 0.0) CharcoalOnBackground else MutedSageOnSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    CashflowFormulaColumn(
                        label = "На цели",
                        value = if (planGoalsAmount > 0.0) "−${OnboardingFormatters.formatRub(planGoalsAmount)}" else "0 ₽",
                        dotColor = barGoalsColor,
                        valueColor = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Net monthly balance footer strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    isDeficit -> TerracottaError.copy(alpha = 0.09f)
                    income > 0.0 -> MintSageContainer.copy(alpha = 0.55f)
                    else -> WarmStoneSurfaceVariant.copy(alpha = 0.7f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        if (income > 0.0 && !isDeficit) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(barRemainderColor)
                            )
                        }
                        Text(
                            text = when {
                                income <= 0.0 -> "Добавьте доходы и траты"
                                isDeficit -> "Не хватает на план"
                                else -> "Свободно после целей"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp
                            ),
                            color = if (isDeficit) TerracottaError else CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (income > 0.0) {
                        Text(
                            text = if (isDeficit) {
                                "−${OnboardingFormatters.formatRub(abs(remainder))}"
                            } else {
                                "+${OnboardingFormatters.formatRub(remainder)}"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = if (isDeficit) TerracottaError else SuccessGreenLight,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Quick action strip to upload banking screenshot if expenses aren't synced yet
            if (!hasLoggedActuals) {
                Surface(
                    onClick = onOpenBudgetImport,
                    shape = RoundedCornerShape(12.dp),
                    color = WarmStoneSurfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(0.8.dp, SubtleHairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("home_cashflow_upload_screenshot_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Загрузить скрин расходов",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                ),
                                color = EmeraldPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CashflowFormulaColumn(
    label: String,
    value: String,
    dotColor: Color?,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MutedSageOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 17.sp
            ),
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CashflowFormulaHorizontalRow(
    label: String,
    value: String,
    dotColor: Color?,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSageOnSurfaceVariant,
                maxLines = 2
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 2
        )
    }
}

/**
 * Clean «Ближайшие события» card integrating monthly replenishment schedule,
 * next-year April tax deduction, next-year August PDS state co-financing,
 * monthly budget check-in, and semi-annual rebalance with zero text truncation.
 */
@Composable
fun HomeUpcomingEventsCard(
    totalMonthlyReplenishment: Double,
    stateBenefits: PlanStateBenefits,
    checkInState: MonthlyCheckInUiState,
    rebalancePrompt: RebalancePromptState?,
    onOpenReplenishments: () -> Unit,
    onOpenBudgetCheckIn: () -> Unit,
    onOpenRebalance: () -> Unit,
    onOpenTaxes: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val events = remember(totalMonthlyReplenishment, stateBenefits, checkInState, rebalancePrompt) {
        buildUpcomingEvents(
            totalMonthlyReplenishment = totalMonthlyReplenishment,
            stateBenefits = stateBenefits,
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
                                UpcomingEventAction.TAXES -> onOpenTaxes()
                                UpcomingEventAction.REPORTS -> onOpenReports()
                            }
                        }
                        .padding(vertical = 10.dp, horizontal = 2.dp)
                        .testTag("home_event_row_$idx"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = event.dateLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!event.trailingHighlight.isNullOrBlank()) {
                        Text(
                            text = event.trailingHighlight,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = if (event.isAlertAccent) BrassSecondary else SuccessGreenLight,
                            textAlign = TextAlign.End,
                            maxLines = 2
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
 * Rich Editorial «Сводка от Афины» card for the Home dashboard.
 * Uses live AI briefing from backend (`POST /api/pfp/ai/advisor/briefing` with `/home`)
 * when available, with a rich multi-paragraph personalized fallback based on the open plan.
 */
@Composable
fun HomeAthenaTipBanner(
    dashboard: ClientDashboardData,
    goals: List<CalculatedGoalResultDto>,
    stateBenefits: PlanStateBenefits,
    checkInState: MonthlyCheckInUiState,
    onAskAthena: (String) -> Unit,
    briefingState: AthenaHomeBriefingState = AthenaHomeBriefingState(),
    onRefreshBriefing: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fallback = remember(dashboard, goals, stateBenefits, checkInState) {
        buildRichAthenaHomeBriefing(dashboard, goals, stateBenefits, checkInState)
    }

    val effectiveHeadline = briefingState.headline?.takeIf { it.isNotBlank() } ?: fallback.headline
    val effectiveText = briefingState.text?.takeIf { it.isNotBlank() } ?: fallback.bodyText
    val effectiveCtaLabel = briefingState.ctaLabel?.takeIf { it.isNotBlank() } ?: fallback.ctaLabel
    val effectiveCtaPrompt = briefingState.ctaPrompt?.takeIf { it.isNotBlank() } ?: fallback.ctaPrompt

    var isExpanded by remember(effectiveText) { mutableStateOf(false) }
    val canCollapse = effectiveText.length > 260 || effectiveText.count { it == '\n' } >= 2

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.36f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("home_athena_tip_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ParchmentGoldContainer.copy(alpha = 0.42f),
                            PureCardSurface,
                            PureCardSurface
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Athena portrait + title + refresh
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(modifier = Modifier.size(44.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_athena_avatar),
                        contentDescription = "Афина — ваш финансовый советник",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.5.dp, BrassSecondary, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(PureCardSurface)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(if (briefingState.isLoading) BrassSecondary else Color(0xFF1F9D68))
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "АФИНА • СОВЕТНИК",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BrassSecondary
                        )
                        if (briefingState.isFromBackend) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MintSageContainer.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "AI",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = effectiveHeadline,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        ),
                        color = EmeraldPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onRefreshBriefing != null) {
                    IconButton(
                        onClick = onRefreshBriefing,
                        enabled = !briefingState.isLoading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_athena_briefing_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Обновить сводку от Афины",
                            tint = if (briefingState.isLoading) BrassSecondary else MutedSageOnSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Smooth body transition between loading shimmer and briefing text
            AnimatedContent(
                targetState = briefingState.isLoading && briefingState.text.isNullOrBlank(),
                transitionSpec = {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                },
                label = "athena_home_briefing_body"
            ) { showLoadingPulse ->
                if (showLoadingPulse) {
                    AthenaBriefingLoadingPulse()
                } else {
                    val formattedText = remember(effectiveText) {
                        formatAthenaMarkdown(effectiveText, accentColor = EmeraldPrimary)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = formattedText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.8.sp,
                                lineHeight = 20.5.sp
                            ),
                            color = CharcoalOnBackground.copy(alpha = 0.88f),
                            maxLines = if (canCollapse && !isExpanded) 5 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (canCollapse) {
                            Text(
                                text = if (isExpanded) "Свернуть" else "Читать полностью",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = BrassSecondary,
                                modifier = Modifier
                                    .clickable { isExpanded = !isExpanded }
                                    .padding(vertical = 2.dp)
                                    .testTag("home_athena_briefing_toggle_btn")
                            )
                        }
                    }
                }
            }

            // Action button to continue live dialogue with Athena
            Surface(
                onClick = { onAskAthena(effectiveCtaPrompt) },
                shape = RoundedCornerShape(14.dp),
                color = MintSageContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("home_athena_briefing_cta_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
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
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = effectiveCtaLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = EmeraldPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AthenaBriefingLoadingPulse() {
    val transition = rememberInfiniteTransition(label = "home_briefing_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_alpha"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(pulseAlpha)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Афина просматривает ваши цели, портфель и ближайшие шаги...",
            style = MaterialTheme.typography.bodySmall,
            color = MutedSageOnSurfaceVariant
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(WarmStoneSurfaceVariant)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(WarmStoneSurfaceVariant)
        )
    }
}

private enum class UpcomingEventAction {
    REPLENISHMENTS,
    BUDGET_CHECKIN,
    REBALANCE,
    TAXES,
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
    stateBenefits: PlanStateBenefits,
    checkInState: MonthlyCheckInUiState,
    rebalancePrompt: RebalancePromptState?
): List<UpcomingEventRow> {
    val cal = Calendar.getInstance()
    val currentYear = cal.get(Calendar.YEAR)
    val nextYear = currentYear + 1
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

    val taxDeductionNextYear = stateBenefits.upcomingTaxDeductionAmount
    val pdsCofinNextYear = stateBenefits.upcomingPdsCofinancingAmount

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
        }

        if (taxDeductionNextYear > 0.0) {
            add(
                UpcomingEventRow(
                    dateLabel = "Апрель $nextYear",
                    title = "Налоговый вычет",
                    trailingHighlight = "+${OnboardingFormatters.formatRub(taxDeductionNextYear)}",
                    action = UpcomingEventAction.TAXES
                )
            )
        }

        if (pdsCofinNextYear > 0.0) {
            add(
                UpcomingEventRow(
                    dateLabel = "Август $nextYear",
                    title = "Софинансирование ПДС",
                    trailingHighlight = "+${OnboardingFormatters.formatRub(pdsCofinNextYear)}",
                    action = UpcomingEventAction.TAXES
                )
            )
        }

        if (size < 2) {
            add(
                UpcomingEventRow(
                    dateLabel = secondDateLabel,
                    title = "Отчёт о результатах ПФП",
                    trailingHighlight = null,
                    action = UpcomingEventAction.REPORTS
                )
            )
        }
    }.take(5)
}

private data class RichHomeBriefingFallback(
    val headline: String,
    val bodyText: String,
    val ctaLabel: String,
    val ctaPrompt: String
)

private fun buildRichAthenaHomeBriefing(
    dashboard: ClientDashboardData,
    goals: List<CalculatedGoalResultDto>,
    stateBenefits: PlanStateBenefits,
    checkInState: MonthlyCheckInUiState
): RichHomeBriefingFallback {
    val totalMonthly = goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
    val totalFutureCapital = goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
    val reserveGoal = goals.firstOrNull(PortfolioAnalytics::isReserveGoal)
    val nearestTimedGoal = goals
        .filter { !PortfolioAnalytics.isReserveGoal(it) && !PortfolioAnalytics.isLifeGoal(it) }
        .filter { (it.termMonths ?: it.summary?.targetMonths ?: 0) > 0 }
        .minByOrNull { it.termMonths ?: it.summary?.targetMonths ?: Int.MAX_VALUE }

    val income = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 }
    val expenses = dashboard.expenses.sumOf { it.amount.coerceAtLeast(0.0) }
    val freeCashflow = if (income != null && expenses > 0.0) income - expenses else null

    val paragraphs = buildList {
        // Paragraph 1: Plan overview & trajectory
        val firstLine = buildString {
            append("Рада видеть вас снова! Сейчас в вашем финансовом плане ")
            append("${goals.size} ${goalsWordRu(goals.size)}")
            if (totalFutureCapital > 0.0) {
                append(" с расчётным капиталом около **${OnboardingFormatters.formatRub(totalFutureCapital)}**")
            }
            append(".")
            if (nearestTimedGoal != null) {
                val nearestDate = PortfolioAnalytics.resolveTargetMonthYearForDisplay(nearestTimedGoal)
                val nearestName = nearestTimedGoal.goalName ?: "ближайшая цель"
                if (nearestDate != null) {
                    append(" Ближайший ориентир — «$nearestName» к **$nearestDate**.")
                }
            }
        }
        add(firstLine)

        // Paragraph 2: Cashflow / reserve / benefits focus
        when {
            freeCashflow != null && totalMonthly > freeCashflow && freeCashflow > 0.0 -> {
                add(
                    "Обратите внимание на нагрузку: взносы по плану составляют **${OnboardingFormatters.formatRub(totalMonthly)}/мес** при свободном остатке около **${OnboardingFormatters.formatRub(freeCashflow)}/мес**. Мы можем мягко сбалансировать сроки или суммы целей, чтобы план стал полностью комфортным."
                )
            }
            stateBenefits.total > 0.0 -> {
                add(
                    "Сильная сторона вашего плана — государственные льготы: суммарно заложено **+${OnboardingFormatters.formatRub(stateBenefits.total)}** (${stateBenefits.shortComponentsLabel()}). Главное — вовремя вносить регулярные пополнения, чтобы забирать максимум вычетов каждый год."
                )
            }
            reserveGoal != null && PortfolioAnalytics.isReserveAchieved(reserveGoal) -> {
                val resRub = OnboardingFormatters.formatRub(PortfolioAnalytics.effectiveReserveCurrentAmount(reserveGoal))
                add(
                    "Финансовая подушка **$resRub** уже сформирована — это отличная опора. Все дальнейшие регулярные пополнения (${OnboardingFormatters.formatRub(totalMonthly)}/мес) работают напрямую на рост вашего капитала и будущий доход."
                )
            }
            !checkInState.hasLoggedExpenses -> {
                add(
                    "Чтобы я точнее отслеживала динамику вашего капитала, загрузите выписку или итоги расходов за прошлый месяц — сравним факт с планом и проверим, можно ли ускорить ближайшие цели."
                )
            }
            totalMonthly > 0.0 -> {
                add(
                    "Плановое ежемесячное пополнение — **${OnboardingFormatters.formatRub(totalMonthly)}/мес**. Регулярность взносов даёт основной эффект сложного процента на длинном горизонте."
                )
            }
        }
    }

    val (headline, ctaLabel, ctaPrompt) = when {
        freeCashflow != null && totalMonthly > freeCashflow && freeCashflow > 0.0 -> Triple(
            "Проверим комфорт платежей по плану",
            "Обсудить, как снизить платёж",
            "Помоги мягко снизить ежемесячный платёж по моему плану, чтобы не было дефицита бюджета."
        )
        stateBenefits.total > 0.0 -> Triple(
            "Ваш план работает с налоговым ускорением",
            "Разобрать мои вычеты и план",
            "Объясни пошагово, как мне получить все доступные +${OnboardingFormatters.formatRub(stateBenefits.total)} по налоговым вычетам и софинансированию."
        )
        else -> Triple(
            "Краткая сводка по вашему плану",
            "Обсудить план с Афиной",
            "Сделай подробный разбор моего финансового плана: на что обратить внимание в этом месяце?"
        )
    }

    return RichHomeBriefingFallback(
        headline = headline,
        bodyText = paragraphs.joinToString("\n\n"),
        ctaLabel = ctaLabel,
        ctaPrompt = ctaPrompt
    )
}

private fun goalsWordRu(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "целей"
        mod10 == 1 -> "цель"
        mod10 in 2..4 -> "цели"
        else -> "целей"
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
