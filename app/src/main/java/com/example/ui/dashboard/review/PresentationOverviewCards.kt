package com.example.ui.dashboard.review

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.abs

/**
 * Hero card that answers the #1 client question immediately:
 * "How much do I need to set aside EVERY MONTH, how much at start, and what is the end capital?"
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyPaymentHeroCard(
    overview: PlanMonthlyOverview,
    headerTag: String = "СКОЛЬКО ОТКЛАДЫВАТЬ ПО ПЛАНУ",
    modifier: Modifier = Modifier
) {
    val heroGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF0A2C20), EmeraldPrimary, Color(0xFF154735))
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_monthly_hero_card")
    ) {
        Column(
            modifier = Modifier
                .background(heroGradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = headerTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 15.sp
                    ),
                    color = Color(0xFFE6CA8B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Целей: ${overview.goalsCount} • до ${termLabelRu(overview.maxHorizonMonths)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IvoryOnPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (overview.totalMonthlyPayment > 0.0) {
                        "${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)} / мес"
                    } else {
                        "Без ежемесячных взносов"
                    },
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 28.sp,
                        lineHeight = 33.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = IvoryOnPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (overview.totalMonthlyPayment > 0.0) {
                        "Суммарное пополнение всех целей сейчас"
                    } else {
                        "План работает за счёт стартового капитала"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC8D7D0)
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "На старте",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFC8D7D0)
                    )
                    Text(
                        text = if (overview.totalInitialCapital > 0.0) {
                            OnboardingFormatters.formatRub(overview.totalInitialCapital)
                        } else {
                            "0 ₽"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryOnPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(
                    modifier = Modifier.weight(1.25f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Итог по всем целям",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFC8D7D0),
                        textAlign = TextAlign.End
                    )
                    Text(
                        text = OnboardingFormatters.formatRub(overview.totalTargetCapital),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF6D58E),
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (overview.totalStateBenefit > 0.0 || overview.weightedYieldPercent != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    overview.weightedYieldPercent?.takeIf { it > 0.0 }?.let { y ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = "Ср. доходность: ~${OnboardingFormatters.formatPercent(y)} год.",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryOnPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (overview.totalStateBenefit > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFF6D58E).copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "Вычеты и льготы: +${OnboardingFormatters.formatRub(overview.totalStateBenefit)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFF6D58E),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (overview.totalInitialCapital > 0.0 || overview.totalStateBenefit > 0.0) {
                val helperLines = buildList {
                    if (overview.totalInitialCapital > 0.0) {
                        add("Стартовый капитал ${OnboardingFormatters.formatRub(overview.totalInitialCapital)} автоматически распределён между целями плана.")
                    }
                    if (overview.totalStateBenefit > 0.0) {
                        val sb = overview.stateBenefits
                        when {
                            sb.totalTaxDeductions > 0.0 && sb.pdsCofinancing > 0.0 ->
                                add("Налоговые вычеты (${OnboardingFormatters.formatRub(sb.totalTaxDeductions)}) возвращаются от ФНС дополнительно к капиталу, а софинансирование ПДС (${OnboardingFormatters.formatRub(sb.pdsCofinancing)}) начисляется на счёт программы.")
                            sb.totalTaxDeductions > 0.0 ->
                                add("Налоговые вычеты (+${OnboardingFormatters.formatRub(sb.totalTaxDeductions)}) возвращаются от ФНС дополнительно к итоговому капиталу — их можно реинвестировать.")
                            sb.pdsCofinancing > 0.0 ->
                                add("Софинансирование ПДС (+${OnboardingFormatters.formatRub(sb.pdsCofinancing)}) начисляется на счёт программы и уже учтено в итоговом капитале.")
                            else ->
                                add("Налоговые вычеты и льготы (+${OnboardingFormatters.formatRub(overview.totalStateBenefit)}) возвращаются от ФНС дополнительно к основному капиталу.")
                        }
                    }
                }
                Text(
                    text = helperLines.joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    ),
                    color = Color(0xFFC8D7D0).copy(alpha = 0.92f)
                )
            }
        }
    }
}

/**
 * Honest cashflow reality check card (inspired by Page 3 & Page 5 of the advisor PDF report):
 * Income vs Fixed Expenses vs Plan Contributions -> Surplus or Deficit in plain rubles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetRealityCheckCard(
    overview: PlanMonthlyOverview,
    balancerAssessment: BudgetBalanceAssessment? = null,
    onOpenBudgetBalancer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val income = overview.householdIncome ?: return
    val balance = overview.cashflowBalanceAfterPlan ?: return

    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val maxVal = maxOf(income, overview.fixedExpensesAndCredits, overview.totalMonthlyPayment, 1.0)
    val incomeRatio by animateFloatAsState(
        targetValue = if (started) (income / maxVal).toFloat().coerceIn(0.08f, 1f) else 0f,
        animationSpec = tween(560, easing = FastOutSlowInEasing),
        label = "budget_income_bar"
    )
    val fixedRatio by animateFloatAsState(
        targetValue = if (started) (overview.fixedExpensesAndCredits / maxVal).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = tween(620, easing = FastOutSlowInEasing),
        label = "budget_fixed_bar"
    )
    val planRatio by animateFloatAsState(
        targetValue = if (started) (overview.totalMonthlyPayment / maxVal).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = tween(680, easing = FastOutSlowInEasing),
        label = "budget_plan_bar"
    )

    val isDeficit = overview.budgetStatus == BudgetHealthStatus.DEFICIT
    val isTight = overview.budgetStatus == BudgetHealthStatus.TIGHT
    val accentColor = when (overview.budgetStatus) {
        BudgetHealthStatus.DEFICIT -> TerracottaError
        BudgetHealthStatus.TIGHT -> BrassSecondary
        else -> EmeraldPrimary
    }
    val cardBg = if (isDeficit) Color(0xFFFFF6F3) else PureCardSurface
    val borderCol = if (isDeficit) TerracottaError.copy(alpha = 0.45f) else SubtleHairlineOutline

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_budget_reality_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "ПОТЯНЕТЕ ЛИ ВЫ ЭТОТ ПЛАТЁЖ?",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 15.sp
                    ),
                    color = accentColor,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(end = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isDeficit || isTight) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when (overview.budgetStatus) {
                                BudgetHealthStatus.DEFICIT -> "Нужна правка"
                                BudgetHealthStatus.TIGHT -> "Плотный бюджет"
                                else -> "Комфортно"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor,
                            maxLines = 2
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                BudgetFlowBarRow(
                    label = "Доходы в месяц",
                    amountText = OnboardingFormatters.formatRub(income),
                    fraction = incomeRatio,
                    barColor = SlateTealTertiary,
                    amountColor = CharcoalOnBackground
                )
                if (overview.fixedExpensesAndCredits > 0.0) {
                    BudgetFlowBarRow(
                        label = "Обязательные расходы и кредиты",
                        amountText = "−${OnboardingFormatters.formatRub(overview.fixedExpensesAndCredits)}",
                        fraction = fixedRatio,
                        barColor = Color(0xFFB4B0A4),
                        amountColor = MutedSageOnSurfaceVariant
                    )
                }
                BudgetFlowBarRow(
                    label = "Взносы на все цели плана",
                    amountText = "−${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}",
                    fraction = planRatio,
                    barColor = accentColor,
                    amountColor = accentColor
                )
            }

            HorizontalDivider(color = SubtleHairlineOutline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDeficit) "Ежемесячный дефицит" else "Остаётся свободно на жизнь",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CharcoalOnBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (isDeficit) {
                        "−${OnboardingFormatters.formatRub(abs(balance))}"
                    } else {
                        "+${OnboardingFormatters.formatRub(balance)}"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    textAlign = TextAlign.End,
                    maxLines = 2
                )
            }

            val mode = balancerAssessment?.mode
            val canLaunchBalancer = onOpenBudgetBalancer != null && balancerAssessment?.canOfferBalancer == true

            val verdictText = when {
                mode == BudgetBalanceMode.NO_FREE_CASHFLOW ->
                    "Обязательные расходы и кредиты сейчас равны или превышают доходы. Сначала нужно освободить запас в личном бюджете, и уже потом подстраивать цели."
                isDeficit && canLaunchBalancer && overview.heaviestGoal != null ->
                    "Главная нагрузка — «${overview.heaviestGoal.goalName}» (${OnboardingFormatters.formatRub(overview.heaviestGoal.monthlyAmount)}/мес, ${overview.heaviestGoal.shareOfMonthlyPct}% платежа). Можно прямо сейчас рассчитать точные варианты — растянуть сроки или снизить бюджет целей."
                isDeficit && canLaunchBalancer ->
                    "Взносы сейчас выше свободного остатка. Нажмите ниже, чтобы сервер рассчитал точные варианты без дефицита."
                isDeficit && overview.heaviestGoal != null ->
                    "Главная нагрузка — «${overview.heaviestGoal.goalName}» (${OnboardingFormatters.formatRub(overview.heaviestGoal.monthlyAmount)}/мес, ${overview.heaviestGoal.shareOfMonthlyPct}% платежа). После презентации в дашборде стоит увеличить её срок или пересмотреть сумму."
                isDeficit ->
                    "Взносы сейчас выше свободного остатка. Сначала выровняем бюджет в дашборде, и только потом запустим накопления."
                mode == BudgetBalanceMode.SURPLUS && canLaunchBalancer ->
                    "План занимает всего ${overview.loadOfFreeCashflowPct ?: 0}% свободного остатка. Можно усилить резерв, приблизить цели или увеличить будущий доход, оставив 20% запаса на жизнь."
                isTight ->
                    "План укладывается в ваш доход, но запас небольшой — важно держать финансовую подушку отдельно."
                else ->
                    "План комфортно ложится в бюджет (${overview.loadOfFreeCashflowPct ?: 0}% свободного остатка) — можно спокойно запускать."
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDeficit) TerracottaError.copy(alpha = 0.09f) else MintSageContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = verdictText,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = if (isDeficit) Color(0xFF7D2D1E) else EmeraldPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }

            if (canLaunchBalancer) {
                if (mode == BudgetBalanceMode.DEFICIT) {
                    Button(
                        onClick = onOpenBudgetBalancer,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("budget_balancer_open_deficit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Подогнать под бюджет",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (mode == BudgetBalanceMode.SURPLUS) {
                    OutlinedButton(
                        onClick = onOpenBudgetBalancer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("budget_balancer_open_surplus_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Усилить план свободным остатком",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetFlowBarRow(
    label: String,
    amountText: String,
    fraction: Float,
    barColor: Color,
    amountColor: Color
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
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = amountColor,
                textAlign = TextAlign.End,
                maxLines = 2
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(WarmStoneSurfaceVariant.copy(alpha = 0.55f))
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
            }
        }
    }
}

/**
 * Breakdown of where every ruble of the monthly payment goes across ALL goals
 * (inspired by Page 4 of the advisor PDF report).
 */
@Composable
fun GoalsMonthlyBreakdownCard(
    overview: PlanMonthlyOverview,
    modifier: Modifier = Modifier
) {
    if (overview.goalShares.isEmpty()) return
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_goals_monthly_breakdown")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ИЗ ЧЕГО СКЛАДЫВАЕТСЯ ПЛАТЁЖ В МЕСЯЦ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = "Все ${overview.goalsCount} ${goalsWordOverview(overview.goalsCount)} плана в цифрах",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
                if (overview.totalInitialCapital > 0.0) {
                    Text(
                        text = "Включая цели, сформированные за счёт стартового капитала",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }

            overview.goalShares.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                val targetFraction = if (item.monthlyAmount > 0.0) {
                    (item.shareOfMonthlyPct / 100f).coerceIn(0.06f, 1f)
                } else {
                    0f
                }
                val animFraction by animateFloatAsState(
                    targetValue = if (started) targetFraction else 0f,
                    animationSpec = tween(580 + idx * 60, easing = FastOutSlowInEasing),
                    label = "goal_share_$idx"
                )
                val barColor = when {
                    item.isHeaviestBurden && overview.budgetStatus == BudgetHealthStatus.DEFICIT -> TerracottaError
                    item.stepKind == ReviewWizardStep.PENSION -> SlateTealTertiary
                    item.stepKind == ReviewWizardStep.LIFE -> BrassSecondary
                    else -> EmeraldPrimary
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Row 1: Full goal name (up to 2 lines) + monthly contribution
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = item.goalName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        )

                        Text(
                            text = if (item.monthlyAmount > 0.0) {
                                "${OnboardingFormatters.formatRub(item.monthlyAmount)}/мес"
                            } else {
                                "0 ₽/мес"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = if (item.monthlyAmount > 0.0) barColor else MutedSageOnSurfaceVariant,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                    }

                    if (item.isHeaviestBurden && overview.budgetStatus == BudgetHealthStatus.DEFICIT) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = TerracottaError.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Главная нагрузка",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = TerracottaError,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Row 2: Term on left + share/start on right (no crammed middle text)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${termLabelRu(item.termMonths)} (до ${item.targetYear} г.)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = if (item.monthlyAmount > 0.0) {
                                "${item.shareOfMonthlyPct}% платежа"
                            } else if (item.initialAmount > 0.0) {
                                "старт ${OnboardingFormatters.formatRub(item.initialAmount)}"
                            } else {
                                "без пополнения"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                    }

                    // Row 3: Start allocation + full projected capital value with breathing room
                    val bottomLine = buildString {
                        if (item.initialAmount > 0.0 && item.monthlyAmount > 0.0) {
                            append("Старт: ${OnboardingFormatters.formatRub(item.initialAmount)} • ")
                        }
                        append("Итог цели: ${OnboardingFormatters.formatRub(item.projectedCapital)}")
                    }
                    Text(
                        text = bottomLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.monthlyAmount > 0.0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(WarmStoneSurfaceVariant.copy(alpha = 0.55f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animFraction)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(barColor)
                            )
                        }
                    } else if (item.initialAmount > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MintSageContainer.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "Сформирована на старте • без ежемесячной доплаты",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = EmeraldPrimary,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Step-down payment timeline (distills the 6-page calendar from the PDF into 2–4 crystal-clear phases):
 * shows the client that peak monthly burden drops sharply once near-term goals are achieved.
 */
@Composable
fun PaymentStepDownTimelineCard(
    phases: List<PaymentStepDownPhase>,
    modifier: Modifier = Modifier
) {
    if (phases.size < 2) return
    val maxMonthly = phases.maxOfOrNull { it.monthlyAmount }?.coerceAtLeast(1.0) ?: 1.0

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_payment_stepdown_card")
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
                    imageVector = Icons.Outlined.TrendingDown,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "КОГДА ПЛАТЁЖ СТАНЕТ ЛЕГЧЕ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrassSecondary
                    )
                    Text(
                        text = "Максимальная нагрузка — не навсегда",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary
                    )
                }
            }

            phases.forEachIndexed { idx, phase ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.6f))
                val ratio = (phase.monthlyAmount / maxMonthly).toFloat().coerceIn(0.08f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = phase.periodLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = CharcoalOnBackground
                            )
                            Text(
                                text = phase.note,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = MutedSageOnSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${OnboardingFormatters.formatRub(phase.monthlyAmount)}/мес",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (idx == 0) CharcoalOnBackground else EmeraldPrimary,
                                textAlign = TextAlign.End,
                                maxLines = 2
                            )
                            if (phase.dropPercentFromStart > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MintSageContainer
                                ) {
                                    Text(
                                        text = "−${phase.dropPercentFromStart}% легче",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = EmeraldPrimary,
                                        maxLines = 2,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(WarmStoneSurfaceVariant.copy(alpha = 0.55f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (idx == 0) BrassSecondary else EmeraldPrimary)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2x2 Key Numbers Grid for every individual goal step (mirrors the 4-parameter row on Pages 6, 7, 9, 11
 * of the advisor PDF report, with Monthly Payment highlighted first so the user never misses it).
 */
@Composable
fun GoalFourKeyNumbersGrid(
    monthlyAmount: Double,
    initialAmount: Double,
    termMonths: Int,
    targetYear: Int,
    projectedCapital: Double,
    yieldPercent: Double,
    monthlyLabel: String = "Откладывать в месяц",
    endLabel: String = "Итог к $targetYear г.",
    monthlySubtext: String? = null,
    initialSubtext: String? = null,
    endSubtext: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_goal_four_numbers"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tile 1: Monthly commitment — highlighted in Emerald so the eye locks onto it first
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EmeraldPrimary,
                border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = monthlyLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE6CA8B),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (monthlyAmount > 0.0) {
                            "${OnboardingFormatters.formatRub(monthlyAmount)}/мес"
                        } else {
                            "0 ₽/мес"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            lineHeight = 20.sp
                        ),
                        color = IvoryOnPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = monthlySubtext
                            ?: if (monthlyAmount > 0.0) "регулярный взнос" else "без доплат",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFC8D7D0),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Tile 2: Initial capital
            GoalMetricTile(
                label = "На старте",
                value = if (initialAmount > 0.0) OnboardingFormatters.formatRub(initialAmount) else "0 ₽",
                subtext = initialSubtext
                    ?: if (initialAmount > 0.0) "из стартового капитала" else "копим с нуля",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tile 3: Horizon
            GoalMetricTile(
                label = "Срок цели",
                value = termLabelRu(termMonths),
                subtext = "до $targetYear года",
                modifier = Modifier.weight(1f)
            )

            // Tile 4: End capital & yield
            GoalMetricTile(
                label = endLabel,
                value = OnboardingFormatters.formatRub(projectedCapital),
                subtext = endSubtext
                    ?: if (yieldPercent > 0.0) "~${OnboardingFormatters.formatPercent(yieldPercent)} год." else "целевая сумма",
                valueColor = EmeraldPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GoalMetricTile(
    label: String,
    value: String,
    subtext: String,
    valueColor: Color = CharcoalOnBackground,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSageOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 20.sp
                ),
                color = valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSageOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Per-goal "Where does the final amount come from?" card (mirrors Pages 10 & 12 of the PDF):
 * Start capital + Monthly deposits + State support + Investment income.
 */
@Composable
fun GoalCapitalBuildBreakdownCard(
    breakdown: GoalCapitalBuildBreakdown,
    footnote: String? = null,
    modifier: Modifier = Modifier
) {
    if (breakdown.totalCapital <= 0.0) return
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(680, easing = FastOutSlowInEasing),
        label = "goal_build_breakdown_anim"
    )

    val startColor = SlateTealTertiary
    val depositsColor = Color(0xFF7B8C85)
    val stateColor = BrassSecondary
    val incomeColor = EmeraldPrimary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_goal_capital_build")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ИЗ ЧЕГО СОБЕРЁТСЯ ИТОГОВАЯ СУММА",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = "Сколько вложите вы, а сколько заработает портфель",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WarmStoneSurfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(animProgress)
                        .height(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (breakdown.startPct > 0) {
                        Box(
                            modifier = Modifier
                                .weight(breakdown.startPct.toFloat())
                                .height(20.dp)
                                .background(startColor)
                        )
                    }
                    if (breakdown.depositsPct > 0) {
                        Box(
                            modifier = Modifier
                                .weight(breakdown.depositsPct.toFloat())
                                .height(20.dp)
                                .background(depositsColor)
                        )
                    }
                    if (breakdown.statePct > 0) {
                        Box(
                            modifier = Modifier
                                .weight(breakdown.statePct.toFloat())
                                .height(20.dp)
                                .background(stateColor)
                        )
                    }
                    if (breakdown.incomePct > 0) {
                        Box(
                            modifier = Modifier
                                .weight(breakdown.incomePct.toFloat())
                                .height(20.dp)
                                .background(incomeColor)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (breakdown.startCapital > 0.0) {
                    SimpleLegendRow(startColor, "Стартовый капитал", breakdown.startPct, breakdown.startCapital)
                }
                if (breakdown.monthlyDepositsTotal > 0.0) {
                    SimpleLegendRow(depositsColor, "Ваши пополнения за весь срок", breakdown.depositsPct, breakdown.monthlyDepositsTotal)
                }
                if (breakdown.stateSupport > 0.0) {
                    SimpleLegendRow(stateColor, "Вычеты и господдержка", breakdown.statePct, breakdown.stateSupport)
                }
                if (breakdown.investmentIncome > 0.0) {
                    SimpleLegendRow(incomeColor, "Инвестиционный доход", breakdown.incomePct, breakdown.investmentIncome)
                }
            }
            if (!footnote.isNullOrBlank()) {
                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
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

private fun goalsWordOverview(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "целей"
        mod10 == 1 -> "цель"
        mod10 in 2..4 -> "цели"
        else -> "целей"
    }
}

@Composable
private fun SimpleLegendRow(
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
                maxLines = 2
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
 * Numbered first-month roadmap card (inspired by Page 19 of the advisor PDF report):
 * turns abstract numbers into 3–4 concrete human steps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvisorActionChecklistCard(
    actions: List<AdvisorActionItem>,
    modifier: Modifier = Modifier
) {
    if (actions.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("presentation_advisor_checklist")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ПЛАН ДЕЙСТВИЙ • С ЧЕГО НАЧАТЬ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = "Пошаговый маршрут на первый месяц",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            }

            actions.forEachIndexed { idx, action ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.65f))
                val badgeBg = if (action.isUrgent) TerracottaError.copy(alpha = 0.14f) else ParchmentGoldContainer
                val badgeFg = if (action.isUrgent) TerracottaError else BrassSecondary
                val circleBg = if (action.isUrgent) TerracottaError else EmeraldPrimary

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(circleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${action.stepNumber}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryOnPrimary
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = action.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = CharcoalOnBackground,
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .padding(end = 6.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeBg,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = action.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = badgeFg,
                                    maxLines = 2,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = action.description,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
