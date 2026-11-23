package com.example.ui.dashboard.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatedGoalResultDto
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.termLabelRu
import com.example.ui.onboarding.components.goalHeroDrawableRes
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlin.math.roundToInt

@Composable
fun DashboardGoalsSection(
    goals: List<CalculatedGoalResultDto>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (goals.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Цели по этому финансовому плану ещё не добавлены.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSageOnSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
            return
        }

        // Concise aggregate header across all goals
        val totalInitial = remember(goals) { goals.sumOf(PortfolioAnalytics::effectiveInitialCapital) }
        val totalMonthly = remember(goals) { goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment) }
        val totalTarget = remember(goals) { goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital) }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_goals_summary_strip")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Сводка по целям (${goals.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "Итого: ${OnboardingFormatters.formatRub(totalTarget)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = BrassSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoalMetricCell(
                        label = "Текущий капитал",
                        value = OnboardingFormatters.formatRub(totalInitial),
                        emphasized = false,
                        modifier = Modifier.weight(1f)
                    )
                    GoalMetricCell(
                        label = "Пополнять в месяц",
                        value = if (totalMonthly > 0.0) "${OnboardingFormatters.formatRub(totalMonthly)}/мес" else "0 ₽/мес",
                        emphasized = totalMonthly > 0.0,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        goals.forEachIndexed { idx, goal ->
            FamilyOfficeGoalCard(
                index = idx,
                goal = goal,
                initiallyExpanded = false
            )
        }
    }
}

@Composable
fun FamilyOfficeGoalCard(
    index: Int,
    goal: CalculatedGoalResultDto,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    var expanded by remember(goal.goalId, index) { mutableStateOf(initiallyExpanded) }
    val categoryType = remember(goal.goalType, goal.goalTypeId, goal.goalName) {
        PortfolioAnalytics.resolveCategoryForGoal(goal)
    }
    val summary = goal.summary
    val details = goal.details
    val isLife = PortfolioAnalytics.isLifeGoal(goal)
    val isRent = PortfolioAnalytics.isRentGoal(goal)
    val isReserve = PortfolioAnalytics.isReserveGoal(goal)
    val isPassive = PortfolioAnalytics.isPassiveIncomeGoal(goal) || PortfolioAnalytics.isPensionGoal(goal)

    val endCapital = remember(goal) { PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal) }
    val initialCapital = remember(goal) { PortfolioAnalytics.effectiveInitialCapital(goal) }
    val monthlyContribution = remember(goal) { PortfolioAnalytics.effectiveMonthlyReplenishment(goal) }
    val costInitial = remember(goal) { PortfolioAnalytics.effectiveGoalCostInitial(goal) }
    val yieldVal = remember(goal) { PortfolioAnalytics.effectiveGoalYieldPercent(goal) }
    val taxDeduction = remember(goal) { PortfolioAnalytics.effectiveTaxDeduction(goal) }
    val pdsCofinancing = remember(goal) { PortfolioAnalytics.effectivePdsCofinancing(goal) }
    val benefitTotal = (taxDeduction + pdsCofinancing).coerceAtLeast(0.0)

    val termMonths = (goal.termMonths ?: summary?.targetMonths ?: 12).coerceAtLeast(1)
    val targetYear = remember(termMonths) { PresentationInsightsEngine.targetYearForMonths(termMonths) }
    val termMainText = remember(termMonths) { termLabelRu(termMonths) }
    val termSubText = if (isRent) "Бессрочная рента" else "до $targetYear г."

    val hasError = !goal.error.isNullOrBlank()
    val hasGap = summary?.status.equals("GAP", ignoreCase = true) || ((goal.financials?.capitalGap ?: 0.0) > 0.0)

    // Cost of the goal formatted clearly for the client
    val goalCostLabel = when {
        isLife -> "Страховая защита"
        isRent -> "Ожидаемая рента"
        isPassive -> "Нужный капитал"
        isReserve -> "Цель резерва"
        else -> "Стоимость цели"
    }
    val goalCostMainValue = when {
        isLife -> OnboardingFormatters.formatRub(summary?.targetCoverage ?: goal.nsjCalculation?.totalLimit ?: endCapital)
        isRent -> "${OnboardingFormatters.formatRub(summary?.projectedMonthlyIncome ?: endCapital)}/мес"
        isPassive -> OnboardingFormatters.formatRub(
            summary?.requiredCapitalAtEnd ?: goal.passiveIncomeCalculation?.requiredCapital ?: endCapital
        )
        costInitial != null && !isReserve -> OnboardingFormatters.formatRub(costInitial)
        else -> OnboardingFormatters.formatRub(endCapital)
    }
    val goalCostSubText = when {
        isPassive -> {
            val desired = summary?.desiredMonthlyIncome ?: goal.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
            desired?.takeIf { it > 0.0 }?.let { "доход ${OnboardingFormatters.formatRub(it)}/мес" }
        }
        !isLife && !isRent && !isReserve && costInitial != null && endCapital > costInitial * 1.02 -> {
            "с инфляцией ${OnboardingFormatters.formatRub(endCapital)}"
        }
        yieldVal != null && yieldVal > 0.0 -> {
            "прогноз ~${OnboardingFormatters.formatPercent(yieldVal)} год."
        }
        else -> null
    }

    // Funding progress today (initialCapital vs target capital)
    val denominatorForProgress = when {
        isLife -> 0.0
        isPassive -> summary?.requiredCapitalAtEnd ?: goal.passiveIncomeCalculation?.requiredCapital ?: endCapital
        else -> endCapital.takeIf { it > 0.0 } ?: (costInitial ?: 0.0)
    }
    val fundedFraction = if (denominatorForProgress > 0.0) {
        (initialCapital / denominatorForProgress).toFloat().coerceIn(0f, 1f)
    } else {
        null
    }

    val cardBorder = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.90f), SubtleHairlineOutline)
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_goal_card_${goal.goalId ?: index}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
        ) {
            // Sleek atmospheric goal photo header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                Image(
                    painter = painterResource(id = goalHeroDrawableRes(categoryType)),
                    contentDescription = goal.goalName ?: "Финансовая цель",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xFF071610).copy(alpha = 0.28f),
                                0.45f to Color(0xFF071610).copy(alpha = 0.44f),
                                1.0f to Color(0xFF071610).copy(alpha = 0.84f)
                            )
                        )
                )

                // Top badges over banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF0B1F17).copy(alpha = 0.62f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = PortfolioAnalytics.goalTypeLabelRu(goal.goalType, goal.goalTypeId).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color.White.copy(alpha = 0.96f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        yieldVal?.takeIf { it > 0.0 }?.let { y ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF0B1F17).copy(alpha = 0.62f),
                                border = BorderStroke(0.6.dp, Color(0xFFE6CA8B).copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "~${OnboardingFormatters.formatPercent(y)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFFF6D58E),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                hasError -> Color(0xFF8C2424).copy(alpha = 0.90f)
                                hasGap -> Color(0xFF8C3B24).copy(alpha = 0.86f)
                                else -> Color(0xFF0E4A35).copy(alpha = 0.84f)
                            },
                            border = BorderStroke(
                                0.6.dp,
                                when {
                                    hasError || hasGap -> Color(0xFFF4B69F)
                                    else -> Color(0xFFE6CA8B).copy(alpha = 0.65f)
                                }
                            )
                        ) {
                            Text(
                                text = when {
                                    hasError -> "ОШИБКА"
                                    hasGap -> "УСИЛИТЬ"
                                    else -> "В ПЛАНЕ"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = if (hasError || hasGap) Color(0xFFFFEDE6) else Color(0xFFF6D58E),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Goal Title + Expand Indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, bottom = 22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = goal.goalName ?: "Цель #${index + 1}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 17.5.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IvoryOnPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Свернуть детали цели" else "Раскрыть детали цели",
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Crisp ivory card body with the 4 core client metrics upfront
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = PureCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 92.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Row 1: Текущий капитал | Пополнение / мес
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoalMetricCell(
                            label = "Текущий капитал",
                            value = OnboardingFormatters.formatRub(initialCapital),
                            subText = if (initialCapital <= 0.0) "старт с нуля" else "на старте",
                            emphasized = false,
                            modifier = Modifier.weight(1f)
                        )
                        GoalMetricCell(
                            label = if (isLife) "Взнос в месяц" else "Пополнение / мес",
                            value = if (monthlyContribution > 0.0) {
                                "${OnboardingFormatters.formatRub(monthlyContribution)}/мес"
                            } else {
                                "0 ₽/мес"
                            },
                            subText = if (monthlyContribution <= 0.0) "без доплат" else "ежемесячно",
                            emphasized = monthlyContribution > 0.0,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Row 2: Срок | Стоимость цели
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoalMetricCell(
                            label = "Срок",
                            value = termMainText,
                            subText = termSubText,
                            emphasized = false,
                            modifier = Modifier.weight(1f)
                        )
                        GoalMetricCell(
                            label = goalCostLabel,
                            value = goalCostMainValue,
                            subText = goalCostSubText,
                            emphasized = false,
                            valueColor = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Visual funding progress bar (Текущий капитал / Стоимость цели)
                    if (fundedFraction != null) {
                        val fundedPct = (fundedFraction * 100f).roundToInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Сформировано на старте",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSageOnSurfaceVariant
                                )
                                Text(
                                    text = "$fundedPct% от цели",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (fundedPct > 0) EmeraldPrimary else MutedSageOnSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(WarmStoneSurfaceVariant)
                            ) {
                                if (fundedFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fundedFraction.coerceAtLeast(0.03f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(EmeraldPrimary, BrassSecondary)
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Verified tax / state benefit pill ONLY if genuinely present in goal instruments
                    if (benefitTotal > 0.0) {
                        val benefitTitle = when {
                            pdsCofinancing > 0.0 && taxDeduction > 0.0 -> "Вычеты и софинансирование ПДС"
                            pdsCofinancing > 0.0 -> "Софинансирование ПДС"
                            else -> "Налоговые вычеты"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ParchmentGoldContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalance,
                                    contentDescription = null,
                                    tint = BrassSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$benefitTitle: +${OnboardingFormatters.formatRub(benefitTotal)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CharcoalOnBackground
                                )
                            }
                        }
                    }

                    if (!goal.error.isNullOrBlank()) {
                        InlineFeedbackBanner(message = goal.error)
                    }

                    // Expanded goal-specific analytics drawer (NO per-goal portfolio clutter)
                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = SubtleHairlineOutline)

                            if (!isLife && !isRent) {
                                costInitial?.let {
                                    GoalKeyMetric("Стоимость в сегодняшних ценах", OnboardingFormatters.formatRub(it))
                                }
                                (summary?.targetAmountFuture ?: goal.financials?.costWithInflation)
                                    ?.takeIf { it > 0.0 }
                                    ?.let {
                                        GoalKeyMetric("Стоимость с учётом инфляции", OnboardingFormatters.formatRub(it))
                                    }
                                GoalKeyMetric("Прогноз капитала к $targetYear г.", OnboardingFormatters.formatRub(endCapital))
                            }

                            yieldVal?.takeIf { it > 0.0 }?.let { y ->
                                GoalKeyMetric("Ожидаемая доходность", "${OnboardingFormatters.formatPercent(y)} год.")
                            }

                            goal.financials?.capitalGap?.takeIf { it > 0.0 && !isLife }?.let {
                                GoalKeyMetric("Нехватка капитала (GAP)", OnboardingFormatters.formatRub(it))
                            }

                            if (isPassive) {
                                (summary?.desiredMonthlyIncome ?: goal.passiveIncomeCalculation?.desiredMonthlyIncomeInitial)
                                    ?.takeIf { it > 0.0 }
                                    ?.let { GoalKeyMetric("Желаемый доход (сегодня)", "${OnboardingFormatters.formatRub(it)}/мес") }
                                (goal.passiveIncomeCalculation?.desiredMonthlyIncomeWithInflation ?: summary?.projectedMonthlyIncome)
                                    ?.takeIf { it > 0.0 }
                                    ?.let { GoalKeyMetric("Доход к $targetYear г. (с инфляцией)", "${OnboardingFormatters.formatRub(it)}/мес") }
                                summary?.payoutAgeAtGoal?.let {
                                    GoalKeyMetric("Возраст выхода на доход", "$it лет")
                                }
                            }

                            if (taxDeduction > 0.0) {
                                GoalKeyMetric("Налоговые вычеты", "+${OnboardingFormatters.formatRub(taxDeduction)}")
                            }
                            if (pdsCofinancing > 0.0) {
                                GoalKeyMetric("Софинансирование ПДС", "+${OnboardingFormatters.formatRub(pdsCofinancing)}")
                            }

                            details?.programName?.takeIf { isLife }?.let { prog ->
                                GoalKeyMetric("Программа НСЖ", prog)
                            }
                            (details?.companyName ?: details?.insurerName)?.let { ins ->
                                GoalKeyMetric("Страховая компания", ins)
                            }
                            (summary?.annualPremium ?: details?.annualPremium)?.takeIf { it > 0.0 }?.let { prem ->
                                GoalKeyMetric("Годовой взнос", OnboardingFormatters.formatRub(prem))
                            }

                            val risks = details?.risks.orEmpty()
                            if (risks.isNotEmpty()) {
                                InsuranceCoverageBox(
                                    title = "Покрытие рисков по полису",
                                    rows = risks.map { (it.riskName ?: "Риск") to OnboardingFormatters.formatRub(it.limitAmount) }
                                )
                            }

                            val matrixRisks = details?.insuranceRisks.orEmpty()
                            if (matrixRisks.isNotEmpty()) {
                                InsuranceCoverageBox(
                                    title = "Страховая матрица программы",
                                    rows = matrixRisks.map { mr ->
                                        val desc = listOfNotNull(
                                            mr.paymentRatio?.let { "коэф. ${OnboardingFormatters.formatPercent(it)}" },
                                            mr.yieldPercent?.let { "дох. ${OnboardingFormatters.formatPercent(it)}" }
                                        ).joinToString(" • ").ifBlank { "включено" }
                                        (mr.riskName ?: mr.productName ?: "Покрытие") to desc
                                    }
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
private fun GoalMetricCell(
    label: String,
    value: String,
    subText: String? = null,
    emphasized: Boolean = false,
    valueColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val bgColor = if (emphasized) MintSageContainer.copy(alpha = 0.55f) else WarmStoneSurfaceVariant.copy(alpha = 0.55f)
    val borderColor = if (emphasized) EmeraldPrimary.copy(alpha = 0.30f) else SubtleHairlineOutline
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSageOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = valueColor ?: if (emphasized) EmeraldPrimary else CharcoalOnBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (!subText.isNullOrBlank()) {
                Text(
                    text = subText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GoalKeyMetric(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MutedSageOnSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = CharcoalOnBackground,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun InsuranceCoverageBox(
    title: String,
    rows: List<Pair<String, String>>
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = CharcoalOnBackground
                )
            }
            rows.forEach { (label, valText) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = valText,
                        style = MaterialTheme.typography.labelMedium,
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}
