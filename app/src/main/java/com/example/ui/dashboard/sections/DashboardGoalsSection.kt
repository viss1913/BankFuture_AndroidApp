package com.example.ui.dashboard.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.PieChart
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
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.components.DashboardChartPalette
import com.example.ui.onboarding.components.goalHeroDrawableRes
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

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

        goals.forEachIndexed { idx, goal ->
            FamilyOfficeGoalCard(
                index = idx,
                goal = goal,
                initiallyExpanded = idx == 0
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    val isPassive = PortfolioAnalytics.isPassiveIncomeGoal(goal) || PortfolioAnalytics.isPensionGoal(goal)

    val endCapital = remember(goal) { PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal) }
    val initialCapital = remember(goal) { PortfolioAnalytics.effectiveInitialCapital(goal) }
    val monthlyContribution = remember(goal) { PortfolioAnalytics.effectiveMonthlyReplenishment(goal) }
    val yieldVal = remember(goal) { PortfolioAnalytics.effectiveGoalYieldPercent(goal) }
    val benefitTotal = remember(goal) { PortfolioAnalytics.effectiveTaxAndCofinancing(goal) }
    val portfolioTitle = remember(goal) { PortfolioAnalytics.resolvePortfolioTitle(goal) }
    val initialInstruments = remember(goal) { PortfolioAnalytics.resolveGoalInitialInstruments(goal) }
    val monthlyInstruments = remember(goal) { PortfolioAnalytics.resolveGoalMonthlyInstruments(goal) }
    val previewInstruments = remember(initialInstruments, monthlyInstruments) {
        val seen = LinkedHashMap<String, com.example.data.model.PortfolioInstrumentLine>()
        (initialInstruments + monthlyInstruments).forEach { inst ->
            val key = (inst.name ?: inst.productType ?: "Инструмент").trim().lowercase()
            if (!seen.containsKey(key)) {
                seen[key] = inst
            }
        }
        seen.values.toList()
    }

    val horizonYears = ((goal.termMonths ?: summary?.targetMonths ?: 12) + 11) / 12
    val hasError = !goal.error.isNullOrBlank()
    val hasGap = summary?.status.equals("GAP", ignoreCase = true) || ((goal.financials?.capitalGap ?: 0.0) > 0.0)

    val primaryLabel = when {
        isLife -> "Страховой лимит"
        isRent -> "Ожидаемая рента / мес"
        else -> "Прогноз к концу срока"
    }
    val primaryValue = when {
        isLife -> summary?.targetCoverage ?: goal.nsjCalculation?.totalLimit ?: endCapital
        isRent -> summary?.projectedMonthlyIncome ?: endCapital
        else -> endCapital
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
            // Top atmospheric goal photo banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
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
                                0.0f to Color(0xFF071610).copy(alpha = 0.25f),
                                0.45f to Color(0xFF071610).copy(alpha = 0.36f),
                                1.0f to Color(0xFF071610).copy(alpha = 0.80f)
                            )
                        )
                )

                // Top badges row over image
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF0B1F17).copy(alpha = 0.58f),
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
                        if (!isRent) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF0B1F17).copy(alpha = 0.58f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = "$horizonYears л.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                hasError -> Color(0xFF8C2424).copy(alpha = 0.90f)
                                hasGap -> Color(0xFF8C3B24).copy(alpha = 0.86f)
                                else -> Color(0xFF0E4A35).copy(alpha = 0.82f)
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

                // Goal title nestled above the overlapping white sheet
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
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                )
            }

            // Overlapping crisp ivory body sheet
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = PureCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 112.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // KPI anchor row + expand button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = primaryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSageOnSurfaceVariant
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(primaryValue),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldPrimary
                            )
                            if (isPassive) {
                                val desired = summary?.desiredMonthlyIncome
                                    ?: goal.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
                                desired?.takeIf { it > 0.0 }?.let { d ->
                                    Text(
                                        text = "Желаемый доход: ${OnboardingFormatters.formatRub(d)}/мес",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSageOnSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = when {
                                        monthlyContribution > 0.0 -> if (isLife) "Взнос / мес" else "Пополнение / мес"
                                        else -> "Стартовый капитал"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSageOnSurfaceVariant
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(
                                        if (monthlyContribution > 0.0) monthlyContribution else initialCapital
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CharcoalOnBackground
                                )
                            }
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "Свернуть детали цели" else "Раскрыть детали цели",
                                tint = MutedSageOnSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp)
                            )
                        }
                    }

                    // Always-visible Portfolio Strategy Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PieChart,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = portfolioTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CharcoalOnBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                yieldVal?.takeIf { it > 0.0 }?.let { y ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ParchmentGoldContainer
                                    ) {
                                        Text(
                                            text = "${OnboardingFormatters.formatPercent(y)} год.",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = BrassSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            if (previewInstruments.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    previewInstruments.forEachIndexed { instIdx, inst ->
                                        val shareText = if (initialInstruments.isEmpty() || monthlyInstruments.isEmpty()) {
                                            inst.share?.let { " ${it.toInt()}%" }.orEmpty()
                                        } else {
                                            ""
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = PureCardSurface,
                                            border = BorderStroke(0.8.dp, SubtleHairlineOutline)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(DashboardChartPalette[instIdx % DashboardChartPalette.size])
                                                )
                                                Text(
                                                    text = "${inst.name ?: "Инструмент"}$shareText",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CharcoalOnBackground,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (benefitTotal > 0.0) {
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
                                    text = "Господдержка и вычеты: +${OnboardingFormatters.formatRub(benefitTotal)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CharcoalOnBackground
                                )
                            }
                        }
                    }

                    if (!goal.error.isNullOrBlank()) {
                        InlineFeedbackBanner(message = goal.error)
                    }

                    // Expanded full breakdown drawer
                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = SubtleHairlineOutline)

                            if (initialCapital > 0.0) {
                                GoalKeyMetric("Стартовый капитал", OnboardingFormatters.formatRub(initialCapital))
                            }
                            (summary?.targetAmountInitial ?: details?.targetAmountInitial ?: goal.financials?.costInitial)
                                ?.takeIf { it > 0.0 && !isLife }
                                ?.let {
                                    GoalKeyMetric("Цель (в текущих ценах)", OnboardingFormatters.formatRub(it))
                                }
                            (summary?.targetAmountFuture ?: goal.financials?.costWithInflation)
                                ?.takeIf { it > 0.0 && !isLife }
                                ?.let {
                                    GoalKeyMetric("Цель с учётом инфляции", OnboardingFormatters.formatRub(it))
                                }
                            goal.financials?.capitalGap?.takeIf { it > 0.0 && !isLife }?.let {
                                GoalKeyMetric("Нехватка капитала (GAP)", OnboardingFormatters.formatRub(it))
                            }
                            goal.financials?.monthlyReplenishmentWithoutPds?.takeIf { it > 0.0 && !isLife }?.let {
                                GoalKeyMetric("Взнос без ПДС / мес", OnboardingFormatters.formatRub(it))
                            }

                            if (isPassive) {
                                (summary?.requiredCapitalAtEnd ?: goal.passiveIncomeCalculation?.requiredCapital)
                                    ?.takeIf { it > 0.0 }
                                    ?.let { GoalKeyMetric("Необходимый капитал", OnboardingFormatters.formatRub(it)) }
                                summary?.payoutAgeAtGoal?.let {
                                    GoalKeyMetric("Возраст выхода на доход", "$it лет")
                                }
                            }

                            val taxTotal = summary?.totalTaxBenefit ?: details?.totalTaxDeductions ?: 0.0
                            val cofin = summary?.totalCofinancing
                                ?: goal.pdsCofinancing?.totalCofinancingWithInvestment
                                ?: goal.pdsCofinancing?.totalCofinancingNominal
                                ?: 0.0
                            if (taxTotal > 0.0) {
                                GoalKeyMetric("Налоговые вычеты", "+${OnboardingFormatters.formatRub(taxTotal)}")
                            }
                            if (cofin > 0.0) {
                                GoalKeyMetric("Софинансирование ПДС", "+${OnboardingFormatters.formatRub(cofin)}")
                            }
                            goal.pdsCofinancing?.cofinancingNextYear?.takeIf { it > 0.0 }?.let { nextYr ->
                                GoalKeyMetric("Софинансирование (след. год)", "+${OnboardingFormatters.formatRub(nextYr)}")
                            }

                            details?.programName?.let { prog ->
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

                            if (initialInstruments.isNotEmpty()) {
                                InstrumentMiniList("Стартовый портфель", initialInstruments)
                            }
                            if (monthlyInstruments.isNotEmpty()) {
                                InstrumentMiniList("Регулярное пополнение", monthlyInstruments)
                            }
                        }
                    }
                }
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
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = CharcoalOnBackground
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

@Composable
private fun InstrumentMiniList(title: String, items: List<PortfolioInstrumentLine>) {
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
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldPrimary
            )
            items.forEachIndexed { idx, inst ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(DashboardChartPalette[idx % DashboardChartPalette.size])
                        )
                        Text(
                            text = inst.name ?: inst.productType ?: "Инструмент",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalOnBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val info = buildList {
                        inst.share?.let { add(OnboardingFormatters.formatPercent(it)) }
                        inst.amount?.takeIf { it > 0.0 }?.let { add(OnboardingFormatters.formatRub(it)) }
                        inst.yield?.takeIf { it > 0.0 }?.let { add("дох. ${OnboardingFormatters.formatPercent(it)}") }
                    }.joinToString(" • ")
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelMedium,
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}
