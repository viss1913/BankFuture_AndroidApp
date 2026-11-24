package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TrendingUp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CalculatedGoalResultDto
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.TerracottaError
import com.example.util.OnboardingFormatters
import java.util.Locale

@Composable
fun DashboardGoalsSection(
    goals: List<CalculatedGoalResultDto>,
    onEditGoal: (Int) -> Unit,
    onAddGoal: () -> Unit,
    onAskAthena: (() -> Unit)? = null,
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
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Цели по этому финансовому плану ещё не добавлены.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSageOnSurfaceVariant
                    )
                    Button(
                        onClick = onAddGoal,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_add_goal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Добавить первую цель")
                    }
                }
            }
        } else {
            goals.forEachIndexed { idx, goal ->
                FamilyOfficeGoalCard(
                    index = idx,
                    goal = goal,
                    onEditClick = { onEditGoal(idx) }
                )
            }
        }

        // Compact Athena footer banner matching the new clean «Ваши цели» design
        if (onAskAthena != null) {
            Surface(
                onClick = onAskAthena,
                shape = RoundedCornerShape(20.dp),
                color = ParchmentGoldContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.30f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("pfp_goals_ask_athena_banner")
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFBE9BF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Ваши цели на правильном пути",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Обсудите цели и пополнения с Афиной",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = EmeraldPrimary
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_athena_avatar),
                                contentDescription = "Афина",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color(0xFFE6CA8B), CircleShape)
                            )
                            Text(
                                text = "Спросить",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = IvoryOnPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = IvoryOnPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Always-available «Создать новый финансовый план» button
        if (onCreateNewPlan != null) {
            OutlinedButton(
                onClick = onCreateNewPlan,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.40f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .height(48.dp)
                    .testTag("pfp_create_new_plan_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Создать новый финансовый план",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            }
        }
    }
}

/**
 * Clean, airy Private Wealth Goal Card matching the new «Ваши цели» design:
 * - Soft pastel square icon on left
 * - Goal name (no redundant "В плане" pill!)
 * - Big bold headline: today's goal cost (or current formed amount for Reserve)
 * - Clean footer: next month's required replenishment + target year / yield + chevron
 */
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

    val endCapital = remember(goal) { PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal) }
    val reserveAmount = remember(goal) { PortfolioAnalytics.effectiveReserveCurrentAmount(goal) }
    val monthlyContribution = remember(goal) { PortfolioAnalytics.effectiveMonthlyReplenishment(goal) }
    val costInitial = remember(goal) { PortfolioAnalytics.effectiveGoalCostInitial(goal) }
    val desiredIncomeToday = remember(goal) { PortfolioAnalytics.effectiveDesiredMonthlyIncomeToday(goal) }
    val yieldVal = remember(goal) { PortfolioAnalytics.effectiveGoalYieldPercent(goal) }
    val taxDeduction = remember(goal) { PortfolioAnalytics.effectiveTaxDeduction(goal) }
    val pdsCofinancing = remember(goal) { PortfolioAnalytics.effectivePdsCofinancing(goal) }
    val benefitTotal = (taxDeduction + pdsCofinancing).coerceAtLeast(0.0)

    val termMonths = (goal.termMonths ?: summary?.targetMonths ?: 12).coerceAtLeast(1)
    val targetYear = remember(termMonths) { PresentationInsightsEngine.targetYearForMonths(termMonths) }

    val hasError = !goal.error.isNullOrBlank()
    val hasGap = summary?.status.equals("GAP", ignoreCase = true) || ((goal.financials?.capitalGap ?: 0.0) > 0.0)

    val (icon, iconTint, iconBg) = remember(goal.goalType, goal.goalTypeId, goal.goalName) {
        resolvePfpGoalCardIcon(goal)
    }

    // Headline value & caption strictly following today's money + reserve-as-achieved rules
    val (headlineValue, headlineCaption) = when {
        isReserveDone -> {
            OnboardingFormatters.formatRub(reserveAmount) to "Сформированный финансовый резерв"
        }
        isReserve -> {
            OnboardingFormatters.formatRub(reserveAmount) to "В финансовом резерве"
        }
        isLife -> {
            val coverage = summary?.targetCoverage ?: goal.nsjCalculation?.totalLimit ?: endCapital
            OnboardingFormatters.formatRub(coverage) to "Страховое покрытие"
        }
        isPassive || isRent -> {
            when {
                desiredIncomeToday != null -> {
                    "${OnboardingFormatters.formatRub(desiredIncomeToday)}/мес" to "Стоимость цели (в сегодняшних деньгах)"
                }
                costInitial != null -> {
                    OnboardingFormatters.formatRub(costInitial) to "Стоимость цели (в сегодняшних деньгах)"
                }
                else -> {
                    OnboardingFormatters.formatRub(endCapital) to "Целевой капитал"
                }
            }
        }
        else -> {
            val todayCost = costInitial ?: endCapital
            OnboardingFormatters.formatRub(todayCost) to "Стоимость цели (в сегодняшних деньгах)"
        }
    }

    // Footer left: what to do next month
    val nextMonthLabel = when {
        isReserveDone -> "Цель достигнута"
        monthlyContribution > 0.0 -> "${OnboardingFormatters.formatRub(monthlyContribution)}/мес"
        isLife -> "Полис активен"
        else -> "Без пополнений"
    }

    // Footer middle: secondary key fact (yield for reserve, target year for accumulating goals)
    val secondaryMetaLabel: String? = when {
        isReserveDone -> yieldVal?.takeIf { it > 0.0 }?.let { "~${OnboardingFormatters.formatPercent(it)} годовых" }
        isRent -> yieldVal?.takeIf { it > 0.0 }?.let { "~${OnboardingFormatters.formatPercent(it)} годовых" }
        else -> "До $targetYear года"
    }

    Surface(
        onClick = onEditClick,
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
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
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(23.dp)
                    )
                }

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
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.5.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // Show badge ONLY when there is a real issue (error or gap) — no noisy "В плане"
                        if (hasError || hasGap) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (hasError) TerracottaError.copy(alpha = 0.14f) else ParchmentGoldContainer,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (hasError) TerracottaError.copy(alpha = 0.4f) else BrassSecondary.copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = if (hasError) "Ошибка" else "Усилить",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    color = if (hasError) TerracottaError else BrassSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = headlineValue,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CharcoalOnBackground,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = headlineCaption,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MutedSageOnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.72f))

            // Clean single-line footer: Next month action | Term or Yield | Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isReserveDone) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Outlined.CalendarToday
                        },
                        contentDescription = null,
                        tint = if (isReserveDone || monthlyContribution > 0.0) {
                            SuccessGreenLight
                        } else {
                            MutedSageOnSurfaceVariant
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = nextMonthLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isReserveDone || monthlyContribution > 0.0) {
                            EmeraldPrimary
                        } else {
                            MutedSageOnSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (!secondaryMetaLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(SubtleHairlineOutline)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isReserveDone || isRent) {
                            Icon(
                                imageVector = Icons.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = MutedSageOnSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = secondaryMetaLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Редактировать цель",
                    tint = MutedSageOnSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Show verified state benefit pill ONLY if present
            if (benefitTotal > 0.0) {
                val benefitTitle = when {
                    pdsCofinancing > 0.0 && taxDeduction > 0.0 -> "Вычеты и софинансирование ПДС"
                    pdsCofinancing > 0.0 -> "Софинансирование ПДС"
                    else -> "Налоговые вычеты"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentGoldContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "$benefitTitle: +${OnboardingFormatters.formatRub(benefitTotal)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 1,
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

private fun resolvePfpGoalCardIcon(goal: CalculatedGoalResultDto): Triple<ImageVector, Color, Color> {
    val type = goal.goalType.orEmpty().uppercase(Locale.ROOT)
    val name = goal.goalName.orEmpty().lowercase(Locale.ROOT)
    return when {
        PortfolioAnalytics.isReserveGoal(goal) || name.contains("резерв") || name.contains("подуш") -> {
            Triple(Icons.Filled.Shield, EmeraldPrimary, Color(0xFFE4EFE8))
        }
        PortfolioAnalytics.isLifeGoal(goal) || name.contains("жизн") || name.contains("защит") -> {
            Triple(Icons.Filled.Favorite, TerracottaError, Color(0xFFFCE9E6))
        }
        PortfolioAnalytics.isPensionGoal(goal) || PortfolioAnalytics.isPassiveIncomeGoal(goal) ||
            name.contains("пенс") || name.contains("пассив") -> {
            Triple(Icons.Filled.BeachAccess, Color(0xFF7B5B20), Color(0xFFF5ECDA))
        }
        type.contains("REAL_ESTATE") || name.contains("кварт") || name.contains("дом") ||
            name.contains("недвиж") || name.contains("ипотек") -> {
            Triple(Icons.Filled.Home, Color(0xFF2B5978), Color(0xFFE5EEF6))
        }
        type.contains("EDUCATION") || name.contains("образ") || name.contains("ребен") || name.contains("дет") -> {
            Triple(Icons.Filled.School, Color(0xFF4A4882), Color(0xFFECEBF7))
        }
        type.contains("CAR") || name.contains("авто") || name.contains("машин") -> {
            Triple(Icons.Filled.DirectionsCar, EmeraldPrimary, MintSageContainer.copy(alpha = 0.75f))
        }
        type.contains("TRAVEL") || name.contains("путеш") || name.contains("отпуск") -> {
            Triple(Icons.Filled.FlightTakeoff, Color(0xFF2B5956), Color(0xFFDCEBE9))
        }
        else -> {
            Triple(Icons.Filled.TrendingUp, EmeraldPrimary, Color(0xFFE6EFE9))
        }
    }
}
