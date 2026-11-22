package com.example.ui.dashboard.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.onboarding.components.GoalTypeVisualBadge
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.util.OnboardingFormatters

@Composable
fun DashboardGoalsSection(
    goals: List<CalculatedGoalResultDto>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (goals.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Цели по этому финансовому плану ещё не добавлены.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
            return
        }

        goals.forEachIndexed { idx, goal ->
            GoalResultDetailCard(
                index = idx,
                goal = goal,
                initiallyExpanded = idx == 0
            )
        }
    }
}

@Composable
private fun GoalResultDetailCard(
    index: Int,
    goal: CalculatedGoalResultDto,
    initiallyExpanded: Boolean
) {
    var expanded by remember(goal.goalId, index) { mutableStateOf(initiallyExpanded) }
    val categoryType = remember(goal.goalType, goal.goalTypeId, goal.goalName) {
        resolveCategoryForGoal(goal)
    }
    val summary = goal.summary
    val details = goal.details
    val isLife = goal.goalType.equals("LIFE", ignoreCase = true) || goal.goalTypeId == 5
    val isRent = goal.goalType.equals("RENT", ignoreCase = true) || goal.goalTypeId == 8
    val isPassive = goal.goalType.equals("PASSIVE_INCOME", ignoreCase = true) || goal.goalTypeId == 2

    val endCapital = summary?.projectedCapitalAtEnd
        ?: summary?.totalCapitalAtEnd
        ?: summary?.targetCoverage
        ?: goal.passiveIncomeCalculation?.requiredCapital
        ?: goal.nsjCalculation?.totalLimit
    val horizonYears = ((goal.termMonths ?: summary?.targetMonths ?: 12) + 11) / 12

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoalTypeVisualBadge(
                    type = categoryType,
                    size = 46.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.goalName ?: "Цель #${index + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitleParts = buildList {
                        add(goalTypeLabelRu(goal.goalType, goal.goalTypeId))
                        if (!isRent) add("Горизонт $horizonYears г.")
                    }
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Подробнее",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Highlight KPI row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when {
                            isLife -> "Страховой лимит"
                            isRent -> "Ожидаемая рента/мес"
                            else -> "Прогноз к концу срока"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val primaryValue = when {
                        isLife -> summary?.targetCoverage ?: goal.nsjCalculation?.totalLimit ?: endCapital
                        isRent -> summary?.projectedMonthlyIncome
                        else -> endCapital
                    }
                    Text(
                        text = OnboardingFormatters.formatRub(primaryValue),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val monthly = summary?.monthlyReplenishment
                    ?: goal.financials?.recommendedReplenishment
                    ?: summary?.annualPremium?.let { it / 12.0 }
                if (monthly != null && monthly > 0.0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isLife) "Взнос (экв./мес)" else "Пополнение/мес",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(monthly),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    (summary?.initialCapital ?: goal.financials?.initialCapital)?.takeIf { it > 0.0 }?.let {
                        GoalKeyMetric("Стартовый капитал", OnboardingFormatters.formatRub(it))
                    }
                    (summary?.targetAmountInitial ?: goal.financials?.costInitial)?.takeIf { it > 0.0 && !isLife }?.let {
                        GoalKeyMetric("Цель (в текущих ценах)", OnboardingFormatters.formatRub(it))
                    }
                    (summary?.targetAmountFuture ?: goal.financials?.costWithInflation)?.takeIf { it > 0.0 && !isLife }?.let {
                        GoalKeyMetric("Цель с учётом инфляции", OnboardingFormatters.formatRub(it))
                    }
                    goal.financials?.capitalGap?.takeIf { it > 0.0 && !isLife }?.let {
                        GoalKeyMetric("Нехватка капитала (GAP)", OnboardingFormatters.formatRub(it))
                    }
                    goal.financials?.monthlyReplenishmentWithoutPds?.takeIf { it > 0.0 && !isLife }?.let {
                        GoalKeyMetric("Взнос без ПДС/мес", OnboardingFormatters.formatRub(it))
                    }

                    if (isPassive) {
                        val desired = summary?.desiredMonthlyIncome
                            ?: goal.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
                        desired?.takeIf { it > 0.0 }?.let {
                            GoalKeyMetric("Желаемый доход/мес", OnboardingFormatters.formatRub(it))
                        }
                        summary?.requiredCapitalAtEnd?.takeIf { it > 0.0 }?.let {
                            GoalKeyMetric("Необходимый капитал", OnboardingFormatters.formatRub(it))
                        }
                        summary?.payoutAgeAtGoal?.let {
                            GoalKeyMetric("Возраст выхода на доход", "$it лет")
                        }
                    }

                    val yieldVal = summary?.accumulationYieldPercent
                        ?: summary?.portfolioYieldAnnual
                        ?: summary?.payoutYieldPercent
                        ?: summary?.investmentYieldPercent
                        ?: goal.financials?.portfolioYieldAnnualPercent
                        ?: goal.passiveIncomeCalculation?.yieldPercent
                    yieldVal?.takeIf { it > 0.0 }?.let {
                        GoalKeyMetric("Ожидаемая доходность", OnboardingFormatters.formatPercent(it))
                    }

                    val taxTotal = (summary?.totalTaxBenefit ?: 0.0) + (details?.totalTaxDeductions ?: 0.0)
                    val cofin = summary?.totalCofinancing
                        ?: goal.pdsCofinancing?.totalCofinancingWithInvestment
                        ?: goal.pdsCofinancing?.totalCofinancingNominal
                        ?: 0.0
                    if (taxTotal > 0.0) {
                        val effectiveTax = summary?.totalTaxBenefit ?: details?.totalTaxDeductions
                        GoalKeyMetric("Налоговые вычеты", "+${OnboardingFormatters.formatRub(effectiveTax)}")
                    }
                    if (cofin > 0.0) {
                        GoalKeyMetric("Софинансирование ПДС", "+${OnboardingFormatters.formatRub(cofin)}")
                    }
                    goal.pdsCofinancing?.cofinancingNextYear?.takeIf { it > 0.0 }?.let { nextYr ->
                        GoalKeyMetric("ПДС софинансирование (след. год)", "+${OnboardingFormatters.formatRub(nextYr)}")
                    }

                    details?.portfolioName?.let { pName ->
                        GoalKeyMetric("Портфель", pName)
                    }
                    details?.programName?.let { prog ->
                        GoalKeyMetric("Программа НСЖ", prog)
                    }
                    (details?.companyName ?: details?.insurerName)?.let { ins ->
                        GoalKeyMetric("Страховая компания", ins)
                    }
                    summary?.annualPremium?.takeIf { it > 0.0 }?.let { prem ->
                        GoalKeyMetric("Годовой взнос", OnboardingFormatters.formatRub(prem))
                    }

                    // LIFE risks coverage table
                    val risks = details?.risks.orEmpty()
                    if (risks.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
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
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Покрытие рисков по полису",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                risks.forEach { risk ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = risk.riskName ?: "Риск",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = OnboardingFormatters.formatRub(risk.limitAmount),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // INHERITANCE matrix risks
                    val matrixRisks = details?.insuranceRisks.orEmpty()
                    if (matrixRisks.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Страховая матрица программы",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                matrixRisks.forEach { mr ->
                                    val desc = listOfNotNull(
                                        mr.paymentRatio?.let { "коэф. ${OnboardingFormatters.formatPercent(it)}" },
                                        mr.yieldPercent?.let { "дох. ${OnboardingFormatters.formatPercent(it)}" }
                                    ).joinToString(" • ")
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = mr.riskName ?: mr.productName ?: "Покрытие",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = desc.ifBlank { "включено" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val instruments = details?.initialInstruments?.takeIf { it.isNotEmpty() }
                        ?: details?.instruments.orEmpty()
                    if (instruments.isNotEmpty()) {
                        InstrumentMiniList("Стартовый портфель", instruments)
                    }

                    val monthlyInstruments = details?.monthlyInstruments.orEmpty()
                    if (monthlyInstruments.isNotEmpty()) {
                        InstrumentMiniList("Регулярное пополнение", monthlyInstruments)
                    }

                    if (!goal.error.isNullOrBlank()) {
                        InlineFeedbackBanner(message = goal.error)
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun InstrumentMiniList(title: String, items: List<PortfolioInstrumentLine>) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            items.forEach { inst ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = inst.name ?: inst.productType ?: "Инструмент",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    val info = buildList {
                        inst.share?.let { add(OnboardingFormatters.formatPercent(it)) }
                        inst.amount?.takeIf { it > 0.0 }?.let { add(OnboardingFormatters.formatRub(it)) }
                    }.joinToString(" • ")
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun goalTypeLabelRu(goalType: String?, goalTypeId: Int?): String {
    return when {
        goalType.equals("FIN_RESERVE", true) || goalTypeId == 7 -> "Финансовый резерв"
        goalType.equals("PASSIVE_INCOME", true) || goalTypeId == 2 -> "Пассивный доход"
        goalType.equals("PENSION", true) -> "Пенсионный капитал"
        goalType.equals("LIFE", true) || goalTypeId == 5 -> "Защита жизни и здоровья (НСЖ)"
        goalType.equals("INHERITANCE", true) || goalTypeId == 11 -> "Наследство"
        goalType.equals("RENT", true) || goalTypeId == 8 -> "Рентный доход"
        goalType.equals("INVESTMENT", true) || goalTypeId == 3 -> "Накопление и инвестиции"
        else -> "Финансовая цель"
    }
}

private fun resolveCategoryForGoal(goal: CalculatedGoalResultDto): GoalCategoryType {
    val name = goal.goalName.orEmpty().lowercase()
    return when {
        goal.goalType.equals("FIN_RESERVE", true) || goal.goalTypeId == 7 -> GoalCategoryType.CAPITAL_PRESERVE
        goal.goalType.equals("PASSIVE_INCOME", true) || goal.goalTypeId == 2 -> {
            if ("пенси" in name) GoalCategoryType.RETIREMENT else GoalCategoryType.PASSIVE_INCOME
        }
        goal.goalType.equals("LIFE", true) || goal.goalTypeId == 5 -> GoalCategoryType.LEGACY
        goal.goalType.equals("INHERITANCE", true) || goal.goalTypeId == 11 -> GoalCategoryType.LEGACY
        "квартир" in name -> GoalCategoryType.APARTMENT
        "дом" in name -> GoalCategoryType.COUNTRY_HOUSE
        "образов" in name || "вуз" in name -> GoalCategoryType.CHILD_EDUCATION
        "авто" in name || "машин" in name -> GoalCategoryType.CAR
        "путешеств" in name || "отпуск" in name -> GoalCategoryType.TRAVEL
        "ремонт" in name -> GoalCategoryType.RENOVATION
        "бизнес" in name -> GoalCategoryType.BUSINESS
        "сохран" in name -> GoalCategoryType.CAPITAL_PRESERVE
        else -> GoalCategoryType.CAPITAL
    }
}
