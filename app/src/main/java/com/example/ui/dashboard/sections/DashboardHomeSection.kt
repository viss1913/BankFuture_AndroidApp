package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.UploadFile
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
import com.example.ui.onboarding.components.GoalTypeVisualBadge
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
import kotlin.math.abs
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
 * Signature Deep Forest Emerald «Финансовый план» container holding all client goal cards
 * prioritized with Reserve, Pension/Passive Income, and Life Protection first.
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
        buildList {
            indexed.firstOrNull { PortfolioAnalytics.isReserveGoal(it.second) }?.let(::add)
            indexed.firstOrNull {
                PortfolioAnalytics.isPensionGoal(it.second) || PortfolioAnalytics.isPassiveIncomeGoal(it.second)
            }?.let { if (it !in this) add(it) }
            indexed.firstOrNull { PortfolioAnalytics.isLifeGoal(it.second) }?.let { if (it !in this) add(it) }
            indexed.forEach { if (it !in this) add(it) }
        }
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
    val isReserveDone = PortfolioAnalytics.isReserveAchieved(goal)
    val isPassive = PortfolioAnalytics.isPassiveIncomeGoal(goal) || PortfolioAnalytics.isPensionGoal(goal)
    val isRent = PortfolioAnalytics.isRentGoal(goal)

    val monthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
    val costInitial = PortfolioAnalytics.effectiveGoalCostInitial(goal)
    val endCapital = PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
    val desiredIncomeToday = PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(goal)
    val reserveAmount = PortfolioAnalytics.effectiveReserveCurrentAmount(goal)
    val visualCategory = remember(goal.goalType, goal.goalTypeId, goal.goalName) {
        PortfolioAnalytics.resolveCategoryForGoal(goal)
    }

    // Primary right-side figure: for formed reserve -> current amount; otherwise next-month replenishment
    val rightActionText: String? = when {
        isReserveDone -> OnboardingFormatters.formatRub(reserveAmount)
        monthly > 0.0 -> "+${OnboardingFormatters.formatRub(monthly)}/мес"
        isLife -> "Активна"
        else -> null
    }

    // Clean subtitle: What the client wants (today's rubles — ALWAYS ₽/мес for Pension/Passive Income)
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
                verticalArrangement = Arrangement.spacedBy(3.dp)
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

                    if (!rightActionText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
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

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sourceCaption,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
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
                        maxLines = 1,
                        softWrap = false,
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

            // 3-column formula breakdown: Доходы | Расходы | На цели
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
                        modifier = Modifier.weight(1f)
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
                            maxLines = 1,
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
                            maxLines = 1,
                            softWrap = false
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
                                text = "Загрузить скриншот расходов из банка",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                ),
                                color = EmeraldPrimary,
                                maxLines = 1,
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp
            ),
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dedicated «Налоговые вычеты и льготы» highlight card on the Home dashboard.
 * Surfaces total state benefits, current-year return potential, and component breakdown
 * (ПДС / ИИС / НСЖ / Дети), tapping directly into «Налоги и вычеты».
 */
@Composable
fun HomeTaxBenefitsCard(
    stateBenefits: PlanStateBenefits,
    onOpenTaxes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasBenefits = stateBenefits.total > 0.0
    val breakdownChips = remember(stateBenefits) {
        buildList {
            if (stateBenefits.pdsCofinancing > 0.0) {
                add("ПДС +${OnboardingFormatters.formatRub(stateBenefits.pdsCofinancing)}")
            }
            val totalPdsIis = stateBenefits.pdsDeduction + stateBenefits.iisDeduction
            if (totalPdsIis > 0.0) {
                val label = when {
                    stateBenefits.pdsDeduction > 0.0 && stateBenefits.iisDeduction > 0.0 -> "ИИС/ПДС"
                    stateBenefits.iisDeduction > 0.0 -> "ИИС"
                    else -> "Вычет ПДС"
                }
                add("$label +${OnboardingFormatters.formatRub(totalPdsIis)}")
            }
            if (stateBenefits.nsjDeduction > 0.0) {
                add("НСЖ +${OnboardingFormatters.formatRub(stateBenefits.nsjDeduction)}")
            }
            if (stateBenefits.childrenDeduction > 0.0) {
                add("Дети +${OnboardingFormatters.formatRub(stateBenefits.childrenDeduction)}")
            }
        }.take(3)
    }

    val cardBrush = if (hasBenefits) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFF6FAF5),
                Color(0xFFEBF4EC)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(PureCardSurface, PureCardSurface)
        )
    }

    Surface(
        onClick = onOpenTaxes,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasBenefits) EmeraldPrimary.copy(alpha = 0.22f) else SubtleHairlineOutline
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("home_tax_benefits_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (hasBenefits) EmeraldPrimary else MintSageContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Savings,
                            contentDescription = null,
                            tint = if (hasBenefits) IvoryOnPrimary else EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (hasBenefits) stateBenefits.summaryBadgeTitle() else "Налоги и вычеты",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasBenefits) {
                                "Доступно к возврату по вашему плану"
                            } else {
                                "Проверьте потенциал возврата НДФЛ (ИИС, ПДС, НСЖ)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Открыть налоги и вычеты",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (hasBenefits) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "+${OnboardingFormatters.formatRub(stateBenefits.total)}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 26.sp
                        ),
                        color = SuccessGreenLight,
                        maxLines = 1,
                        softWrap = false
                    )

                    if (stateBenefits.year2026Total > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PureCardSurface.copy(alpha = 0.88f),
                            border = BorderStroke(0.8.dp, SuccessGreenLight.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "В этом году: +${OnboardingFormatters.formatRub(stateBenefits.year2026Total)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (breakdownChips.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        breakdownChips.forEach { chipLabel ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = PureCardSurface.copy(alpha = 0.85f),
                                border = BorderStroke(0.6.dp, SubtleHairlineOutline)
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    color = CharcoalOnBackground,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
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
    if (stateBenefits.total > 0.0) {
        val benefitStr = OnboardingFormatters.formatRub(stateBenefits.total)
        return Pair(
            "по вашему плану доступно +$benefitStr налоговых вычетов и софинансирования — проверьте сроки взносов.",
            "Объясни пошагово, как мне получить все доступные +$benefitStr по налоговым вычетам и софинансированию в моём плане."
        )
    }

    if (!checkInState.hasLoggedExpenses) {
        return Pair(
            "загрузите выписку за прошлый месяц — разберём расходы и найдём свободные деньги на цели.",
            "Как мне правильно разобрать семейный бюджет за прошлый месяц и сколько комфортно направлять на цели ПФП?"
        )
    }

    val totalMonthly = goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
    if (totalMonthly > 0.0) {
        val monthlyStr = OnboardingFormatters.formatRub(totalMonthly)
        return Pair(
            "в следующем месяце запланировано пополнение $monthlyStr — разберём, куда выгоднее направить взнос.",
            "Подскажи, как оптимально распределить мой ежемесячный взнос $monthlyStr по целям и счетам?"
        )
    }

    return Pair(
        "спросите меня о любом инструменте в портфеле или как ускорить достижение ваших целей.",
        "Сделай короткий разбор моего финансового плана: что сейчас самое сильное и что можно улучшить?"
    )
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
