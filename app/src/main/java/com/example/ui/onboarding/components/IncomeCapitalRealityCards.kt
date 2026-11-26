package com.example.ui.onboarding.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlin.math.roundToInt

/**
 * Explains the real retirement income cliff on the client's own numbers BEFORE asking
 * them to accept a pension goal, and clearly answers "why do I need a capital here?".
 */
@Composable
fun PensionRealityWhyCapitalCard(
    currentIncome: Double?,
    desiredMonthly: Double,
    targetAge: Int?,
    modifier: Modifier = Modifier
) {
    val personalIncome = currentIncome?.takeIf { it > 0.0 }
    val estStatePension = SmartGoalAdvisorEngine.estimateRussianStatePensionToday(personalIncome)
    val referenceBaseline = if (personalIncome != null) {
        maxOf(personalIncome, desiredMonthly, estStatePension)
    } else {
        maxOf(desiredMonthly, estStatePension)
    }.coerceAtLeast(1.0)

    val topBarValue = personalIncome ?: desiredMonthly
    val topBarLabel = if (personalIncome != null) "Ваш доход сейчас" else "Комфортный доход"
    val topBarFraction = (topBarValue / referenceBaseline).toFloat().coerceIn(0.18f, 1f)
    val stateFraction = (estStatePension / referenceBaseline).toFloat().coerceIn(0.08f, 1f)

    val gapToDesired = (desiredMonthly - estStatePension).coerceAtLeast(0.0)
    val dropRatio = topBarValue / estStatePension.coerceAtLeast(1.0)
    val dropLabel = SmartGoalAdvisorEngine.formatDropMultiple(dropRatio)
    val stateSharePct = ((estStatePension / topBarValue.coerceAtLeast(1.0)) * 100.0)
        .roundToInt()
        .coerceIn(1, 100)

    val ageSuffix = targetAge?.let { " в $it лет" }.orEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pension_reality_why_capital_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Visual Income Cliff card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ParchmentGoldContainer.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.34f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.TrendingDown,
                        contentDescription = null,
                        tint = TerracottaError,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "ПОЧЕМУ ГОСПЕНСИИ НЕ ХВАТИТ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TerracottaError,
                        maxLines = 2
                    )
                }

                IncomeCliffBarRow(
                    label = topBarLabel,
                    valueText = "${OnboardingFormatters.formatRub(topBarValue)}/мес",
                    fraction = topBarFraction,
                    barColor = EmeraldPrimary,
                    valueColor = CharcoalOnBackground
                )

                IncomeCliffBarRow(
                    label = "Прогноз госпенсии (СФР)$ageSuffix",
                    valueText = "~${OnboardingFormatters.formatRub(estStatePension)}/мес",
                    fraction = stateFraction,
                    barColor = TerracottaError.copy(alpha = 0.78f),
                    valueColor = TerracottaError
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TerracottaError.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val summaryText = when {
                        dropRatio >= 1.6 && gapToDesired >= 5_000.0 -> {
                            "Доход просядет $dropLabel — госпенсия закроет лишь ~$stateSharePct%. До вашей цели не хватает ~${OnboardingFormatters.formatRub(gapToDesired)} каждый месяц."
                        }
                        gapToDesired >= 5_000.0 -> {
                            "Одной госпенсии не хватит на привычную жизнь — каждый месяц нужно доплачивать около ${OnboardingFormatters.formatRub(gapToDesired)}."
                        }
                        else -> {
                            "Госпенсия покрывает лишь базовый минимум, а расходы на медицину и жизнь с возрастом растут — личный капитал даёт запас прочности."
                        }
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp
                        ),
                        color = CharcoalOnBackground,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
                    )
                }
            }
        }

        // 2. Direct plain-language answer to "Зачем нужен капитал?"
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MintSageContainer.copy(alpha = 0.52f),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Зачем здесь капитал, а не просто копить?",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldPrimary,
                        maxLines = 2
                    )
                }
                val monthlyNote = if (gapToDesired >= 5_000.0) {
                    "проценты каждый месяц доплачивают недостающие ~${OnboardingFormatters.formatRub(gapToDesired)} к госпенсии"
                } else {
                    "проценты каждый месяц доплачивают поверх госпенсии"
                }
                Text(
                    text = "Капитал работает как 2–3 сдаваемые квартиры, только без ремонта и жильцов. Вы не проедаете накопления: сам капитал остаётся вашим (и может перейти семье), а $monthlyNote — плюс государство помогает вычетами и софинансированием.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.5.sp),
                    color = CharcoalOnBackground
                )
            }
        }
    }
}

/**
 * Plain-language explainer for the Passive Income suggestion card (< 40 age group).
 */
@Composable
fun PassiveIncomeWhyCapitalCard(
    desiredMonthly: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MintSageContainer.copy(alpha = 0.50f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("passive_income_why_capital_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Зачем создавать капитал заранее?",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = EmeraldPrimary,
                    maxLines = 2
                )
            }
            Text(
                text = "Пока вы работаете, доход на 100% зависит от вашего времени и здоровья. Капитал работает как сдаваемая недвижимость без хлопот: сам он остаётся у вас и семьи, а проценты каждый месяц приносят ${OnboardingFormatters.formatRub(desiredMonthly)}, чтобы вы работали по желанию, а не из-за счетов.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.5.sp),
                color = CharcoalOnBackground
            )
        }
    }
}

@Composable
private fun IncomeCliffBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color,
    valueColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSageOnSurfaceVariant,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(WarmStoneSurfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}
