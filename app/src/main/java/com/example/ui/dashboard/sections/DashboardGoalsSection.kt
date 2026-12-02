package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatedGoalResultDto
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.GoalSemanticGroupKind
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.SemanticGoalGroup
import com.example.ui.onboarding.components.GoalTypeVisualBadge
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters

@Composable
fun DashboardGoalsSection(
    goals: List<CalculatedGoalResultDto>,
    onEditGoal: (Int) -> Unit,
    onAddGoal: () -> Unit,
    onCreateNewPlan: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (goals.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianPalette.CardSurface,
                border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Цели по этому финансовому плану ещё не добавлены.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ObsidianPalette.TextSecondary
                    )
                    Button(
                        onClick = onAddGoal,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianPalette.Gold,
                            contentColor = ObsidianPalette.GoldInk
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_add_goal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Добавить первую цель",
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        } else {
            val semanticGroups = remember(goals) {
                PortfolioAnalytics.groupGoalsSemantically(goals)
            }
            semanticGroups.forEachIndexed { groupIdx, group ->
                GoalSemanticSectionBlock(
                    group = group,
                    isFirst = groupIdx == 0,
                    onEditGoal = onEditGoal
                )
            }
        }

        if (onCreateNewPlan != null) {
            OutlinedButton(
                onClick = onCreateNewPlan,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = ObsidianPalette.Gold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .heightIn(min = 48.dp)
                    .testTag("pfp_create_new_plan_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = ObsidianPalette.Gold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Создать новый финансовый план",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.Gold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun GoalSemanticSectionBlock(
    group: SemanticGoalGroup,
    isFirst: Boolean,
    onEditGoal: (Int) -> Unit
) {
    val isInheritance = group.kind == GoalSemanticGroupKind.INHERITANCE
    val groupIcon = when (group.kind) {
        GoalSemanticGroupKind.RESERVE_AND_PROTECTION -> Icons.Outlined.Shield
        GoalSemanticGroupKind.FUTURE_INCOME -> Icons.Outlined.Savings
        GoalSemanticGroupKind.OTHER_GOALS -> Icons.Outlined.Flag
        GoalSemanticGroupKind.INHERITANCE -> Icons.Outlined.WorkspacePremium
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (isFirst) 0.dp else 8.dp)
            .testTag("pfp_goal_group_${group.kind.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(ObsidianPalette.GoldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = groupIcon,
                    contentDescription = null,
                    tint = ObsidianPalette.Gold,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    ),
                    color = if (isInheritance) ObsidianPalette.Gold else ObsidianPalette.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = group.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = ObsidianPalette.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ObsidianPalette.CardSurfaceElevated,
                border = BorderStroke(0.8.dp, ObsidianPalette.BorderSubtle)
            ) {
                Text(
                    text = "${group.items.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.Gold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        group.items.forEach { item ->
            FamilyOfficeGoalCard(
                index = item.originalIndex,
                goal = item.goal,
                onEditClick = { onEditGoal(item.originalIndex) }
            )
        }
    }
}

@Composable
fun FamilyOfficeGoalCard(
    index: Int,
    goal: CalculatedGoalResultDto,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = goal.summary
    val isLife = PortfolioAnalytics.isLifeGoal(goal)
    val isRent = PortfolioAnalytics.isRentGoal(goal)
    val isReserve = PortfolioAnalytics.isReserveGoal(goal)
    val isReserveDone = PortfolioAnalytics.isReserveAchieved(goal)
    val isPassive = PortfolioAnalytics.isPassiveIncomeGoal(goal) || PortfolioAnalytics.isPensionGoal(goal)

    val initialCapital = remember(goal) { PortfolioAnalytics.effectiveInitialCapital(goal) }
    val futureCapital = remember(goal) { PortfolioAnalytics.effectiveFutureCapital(goal) }
    val reserveAmount = remember(goal) { PortfolioAnalytics.effectiveReserveCurrentAmount(goal) }
    val monthlyContribution = remember(goal) { PortfolioAnalytics.effectiveMonthlyReplenishment(goal) }
    val costInitial = remember(goal) { PortfolioAnalytics.effectiveGoalCostInitial(goal) }
    val desiredIncomeToday = remember(goal) { PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(goal) }
    val taxDeduction = remember(goal) { PortfolioAnalytics.effectiveTaxDeduction(goal) }
    val pdsCofinancing = remember(goal) { PortfolioAnalytics.effectivePdsCofinancing(goal) }
    val benefitTotal = (taxDeduction + pdsCofinancing).coerceAtLeast(0.0)

    val displayTargetMonthYear = remember(goal.termMonths, goal.summary?.targetMonths, goal.goalType, goal.goalTypeId) {
        PortfolioAnalytics.resolveTargetMonthYearForDisplay(goal)
    }
    val fourthMetricLabel = if (isReserve || isLife) "Статус" else "Срок"
    val fourthMetricValue = when {
        isReserveDone -> "Сформирован"
        isReserve -> "Пополняется"
        isLife -> "Полис активен"
        !displayTargetMonthYear.isNullOrBlank() -> displayTargetMonthYear
        else -> "По плану"
    }

    val hasError = !goal.error.isNullOrBlank()
    val hasGap = summary?.status.equals("GAP", ignoreCase = true) || ((goal.financials?.capitalGap ?: 0.0) > 0.0)

    val visualCategory = remember(goal.goalType, goal.goalTypeId, goal.goalName) {
        PortfolioAnalytics.resolveCategoryForGoal(goal)
    }

    val (headlineValue, headlineCaption) = when {
        isReserveDone -> OnboardingFormatters.formatRub(reserveAmount) to "Сформированный финансовый резерв"
        isReserve -> OnboardingFormatters.formatRub(reserveAmount) to "Финансовый резерв"
        isLife -> {
            val coverage = summary?.targetCoverage ?: goal.nsjCalculation?.totalLimit ?: futureCapital
            OnboardingFormatters.formatRub(coverage) to "Страховое покрытие"
        }
        isPassive || isRent -> {
            val monthlyTarget = desiredIncomeToday ?: costInitial
            if (monthlyTarget != null && monthlyTarget > 0.0) {
                "${OnboardingFormatters.formatRub(monthlyTarget)}/мес" to "Стоимость цели (в сегодняшних деньгах)"
            } else {
                OnboardingFormatters.formatRub(futureCapital) to "Целевой капитал"
            }
        }
        else -> {
            val todayCost = costInitial ?: futureCapital
            OnboardingFormatters.formatRub(todayCost) to "Стоимость цели (в сегодняшних деньгах)"
        }
    }

    val currentCapitalValue = if (isReserve) {
        OnboardingFormatters.formatRub(reserveAmount)
    } else {
        OnboardingFormatters.formatRub(initialCapital)
    }

    val replenishmentValue = when {
        isReserveDone -> "Не требуется"
        monthlyContribution > 0.0 -> "${OnboardingFormatters.formatRub(monthlyContribution)}/мес"
        isLife -> "Полис активен"
        else -> "0 ₽/мес"
    }

    val futureCapitalLabel = if (isLife) "К концу срока" else "Капитал в будущем"
    val futureCapitalValue = OnboardingFormatters.formatRub(
        if (isReserve && futureCapital <= 0.0) reserveAmount else futureCapital
    )

    Surface(
        onClick = onEditClick,
        shape = RoundedCornerShape(22.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(
            1.dp,
            if (hasError) ObsidianPalette.BorderCoral else ObsidianPalette.BorderSubtle
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("dashboard_goal_card_${goal.goalId ?: index}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GoalTypeVisualBadge(
                    type = visualCategory,
                    size = 48.dp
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
                            text = goal.goalName ?: "Цель #${index + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp
                            ),
                            color = ObsidianPalette.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (hasError || hasGap) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (hasError) ObsidianPalette.CoralSoft else ObsidianPalette.GoldSoft,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (hasError) ObsidianPalette.BorderCoral else ObsidianPalette.BorderGold
                                )
                            ) {
                                Text(
                                    text = if (hasError) "Ошибка" else "Усилить",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    color = if (hasError) ObsidianPalette.Coral else ObsidianPalette.Gold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Редактировать цель",
                                tint = ObsidianPalette.TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Text(
                        text = headlineValue,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ObsidianPalette.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = headlineCaption,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        ),
                        color = ObsidianPalette.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Crisp 2×2 dark inset metrics card
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = ObsidianPalette.InsetSurface,
                border = BorderStroke(0.8.dp, ObsidianPalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GoalMetricCell(
                            label = "Текущий капитал",
                            value = currentCapitalValue,
                            valueColor = ObsidianPalette.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        GoalMetricCell(
                            label = "Пополнение",
                            value = replenishmentValue,
                            valueColor = if (!isReserveDone && monthlyContribution > 0.0) {
                                ObsidianPalette.Gold
                            } else {
                                ObsidianPalette.TextPrimary
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GoalMetricCell(
                            label = futureCapitalLabel,
                            value = futureCapitalValue,
                            valueColor = ObsidianPalette.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        GoalMetricCell(
                            label = fourthMetricLabel,
                            value = fourthMetricValue,
                            valueColor = if (!isReserve && !isLife && !displayTargetMonthYear.isNullOrBlank()) {
                                ObsidianPalette.Emerald
                            } else {
                                ObsidianPalette.TextPrimary
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (benefitTotal > 0.0) {
                val benefitTitle = when {
                    pdsCofinancing > 0.0 && taxDeduction > 0.0 -> "Вычеты и софинансирование ПДС"
                    pdsCofinancing > 0.0 -> "Софинансирование ПДС"
                    else -> "Налоговые вычеты"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianPalette.EmeraldSoft,
                    border = BorderStroke(0.8.dp, ObsidianPalette.BorderEmerald),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = ObsidianPalette.Emerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "$benefitTitle: +${OnboardingFormatters.formatRub(benefitTotal)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = ObsidianPalette.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!goal.error.isNullOrBlank()) {
                InlineFeedbackBanner(message = goal.error)
            }
        }
    }
}

@Composable
private fun GoalMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Normal
            ),
            color = ObsidianPalette.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.5.sp,
                lineHeight = 17.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
