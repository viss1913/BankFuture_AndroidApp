package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.ClientCreditItemDto
import com.example.data.model.ClientDashboardData
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters
import kotlin.math.roundToInt

@Composable
fun CreditsSection(
    dashboard: ClientDashboardData,
    onAskAthenaForCredits: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val credits = dashboard.liabilities
    val totalDebt = credits.sumOf { it.balance.coerceAtLeast(0.0) }
        .takeIf { it > 0.0 } ?: (dashboard.liabilitiesTotal ?: 0.0).coerceAtLeast(0.0)
    val totalMonthlyPayment = credits.sumOf { it.monthlyPayment.coerceAtLeast(0.0) }
    val householdIncome = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
        .coerceAtLeast(0.0)
    val dtiPercent = if (householdIncome > 0.0 && totalMonthlyPayment > 0.0) {
        ((totalMonthlyPayment / householdIncome) * 100.0).roundToInt()
    } else {
        0
    }

    val weightedRate = if (totalDebt > 0.0 && credits.any { it.rate > 0.0 }) {
        val weightedSum = credits.sumOf { it.balance.coerceAtLeast(0.0) * it.rate.coerceAtLeast(0.0) }
        weightedSum / totalDebt
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("credits_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (credits.isEmpty() && totalDebt <= 0.0) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianPalette.CardSurface,
                border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ObsidianPalette.EmeraldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = ObsidianPalette.Emerald,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = "Кредитов нет — долговая нагрузка 0%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "У вас нет активных кредитных обязательств в финансовом плане. Весь свободный денежный поток работает на достижение ваших целей.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = ObsidianPalette.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Debt Summary Card
            val heroBg = Brush.linearGradient(
                colors = listOf(Color(0xFF17202E), Color(0xFF111722), Color(0xFF1B2331))
            )
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBg)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "КРЕДИТНЫЙ ПОРТФЕЛЬ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ObsidianPalette.Gold
                    )
                    Text(
                        text = OnboardingFormatters.formatRub(totalDebt),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp
                        ),
                        color = ObsidianPalette.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Платёж в месяц",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianPalette.TextMuted
                            )
                            Text(
                                text = "${OnboardingFormatters.formatRub(totalMonthlyPayment)}/мес",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.TextPrimary
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (householdIncome > 0.0) "Долговая нагрузка (ПДН)" else "Средняя ставка",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianPalette.TextMuted
                            )
                            Text(
                                text = if (householdIncome > 0.0) {
                                    "$dtiPercent% дохода"
                                } else if (weightedRate != null) {
                                    "${OnboardingFormatters.formatPercent(weightedRate)} годовых"
                                } else {
                                    "—"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = when {
                                    dtiPercent >= 40 -> ObsidianPalette.Coral
                                    dtiPercent >= 25 -> ObsidianPalette.Gold
                                    else -> ObsidianPalette.Emerald
                                }
                            )
                        }
                    }
                }
            }

            // Individual credit cards
            credits.forEachIndexed { idx, credit ->
                CreditItemCard(
                    credit = credit,
                    testTag = "credit_item_card_$idx"
                )
            }
        }

        // Smart CTA for Athena advice
        Button(
            onClick = {
                val prompt = if (credits.isEmpty() && totalDebt <= 0.0) {
                    "У меня сейчас нет кредитов. Подскажи, в каких случаях в моём финансовом плане имеет смысл использовать кредитное плечо (например, льготную ипотеку), а когда лучше копить?"
                } else {
                    "Проанализируй мои кредиты (общий остаток ${OnboardingFormatters.formatRub(totalDebt)}, платёж ${OnboardingFormatters.formatRub(totalMonthlyPayment)}/мес): что выгоднее — досрочное погашение, рефинансирование или направить свободные деньги в инвестиции по моему ПФП?"
                }
                onAskAthenaForCredits(prompt)
            },
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianPalette.Gold,
                contentColor = ObsidianPalette.GoldInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("credits_ask_athena_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (credits.isEmpty() && totalDebt <= 0.0) {
                    "Обсудить стратегию с Афиной"
                } else {
                    "Разобрать кредиты с Афиной"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
private fun CreditItemCard(
    credit: ClientCreditItemDto,
    testTag: String
) {
    val typeLabel = when (credit.type.uppercase()) {
        "MORTGAGE" -> "Ипотека"
        "AUTO" -> "Автокредит"
        "CREDIT_CARD" -> "Кредитная карта"
        "CONSUMER" -> "Потребительский кредит"
        else -> credit.type.ifBlank { "Кредит" }
    }
    val isHighRate = credit.rate >= 18.0

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isHighRate) ObsidianPalette.CoralSoft
                            else ObsidianPalette.SapphireSoft
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CreditCard,
                        contentDescription = null,
                        tint = if (isHighRate) ObsidianPalette.Coral else ObsidianPalette.Sapphire,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = credit.name.ifBlank { typeLabel },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianPalette.TextMuted
                    )
                }

                if (credit.rate > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isHighRate) ObsidianPalette.CoralSoft else ObsidianPalette.GoldSoft
                    ) {
                        Text(
                            text = "${OnboardingFormatters.formatPercent(credit.rate)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isHighRate) ObsidianPalette.Coral else ObsidianPalette.Gold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Остаток долга",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianPalette.TextMuted
                    )
                    Text(
                        text = OnboardingFormatters.formatRub(credit.balance),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianPalette.TextPrimary
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Платёж в месяц",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianPalette.TextMuted
                    )
                    Text(
                        text = "${OnboardingFormatters.formatRub(credit.monthlyPayment)}/мес",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.Gold
                    )
                }
            }
        }
    }
}
