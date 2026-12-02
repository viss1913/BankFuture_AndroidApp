package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters
import kotlin.math.pow
import kotlin.math.roundToLong

private enum class DepositOption(val label: String, val rateDelta: Double) {
    MAX_RATE("Макс. ставка", 0.0),
    REPLENISHABLE("С пополнением", -1.2),
    WITHDRAWABLE("Со снятием", -2.5)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepositSelectorSection(
    suggestedReserveAmount: Double,
    onAskAthenaForDeposit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultAmount = remember(suggestedReserveAmount) {
        if (suggestedReserveAmount >= 50_000.0) {
            suggestedReserveAmount.roundToLong().toString()
        } else {
            "500000"
        }
    }

    var amountInput by remember(defaultAmount) { mutableStateOf(defaultAmount) }
    var termMonths by remember { mutableIntStateOf(6) }
    var selectedOption by remember { mutableStateOf(DepositOption.MAX_RATE) }
    var withCapitalization by remember { mutableStateOf(true) }
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    val amount = amountInput.filter { it.isDigit() }.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    // Indicative market yield range in RU banking for planning estimates
    val baseRate = when (termMonths) {
        3 -> 19.0
        6 -> 20.0
        12 -> 19.2
        else -> 17.5
    }
    val effectiveRate = (baseRate + selectedOption.rateDelta).coerceAtLeast(10.0)
    val projectedInterest = remember(amount, termMonths, effectiveRate, withCapitalization) {
        if (amount <= 0.0) {
            0.0
        } else if (withCapitalization) {
            val monthlyRate = (effectiveRate / 100.0) / 12.0
            amount * ((1.0 + monthlyRate).pow(termMonths) - 1.0)
        } else {
            amount * (effectiveRate / 100.0) * (termMonths / 12.0)
        }
    }
    val finalTotal = amount + projectedInterest

    // ASV insurance limit 1.4M RUB per bank
    val needsBankSplit = amount > 1_400_000.0
    val asvBanksNeeded = if (amount > 0.0) kotlin.math.ceil(amount / 1_400_000.0).toInt().coerceAtLeast(1) else 1

    val subtleChipColors = FilterChipDefaults.filterChipColors(
        containerColor = ObsidianPalette.InsetSurface,
        labelColor = ObsidianPalette.TextSecondary,
        selectedContainerColor = ObsidianPalette.GoldSoft,
        selectedLabelColor = ObsidianPalette.Gold
    )
    val strongChipColors = FilterChipDefaults.filterChipColors(
        containerColor = ObsidianPalette.InsetSurface,
        labelColor = ObsidianPalette.TextSecondary,
        selectedContainerColor = ObsidianPalette.Gold,
        selectedLabelColor = ObsidianPalette.GoldInk
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = ObsidianPalette.BorderSubtle,
        selectedBorderColor = ObsidianPalette.BorderGold
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("deposit_selector_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero summary card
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "ОРИЕНТИР ДОХОДНОСТИ ВКЛАДА",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ObsidianPalette.Gold
                    )
                }

                Text(
                    text = "+${OnboardingFormatters.formatRub(projectedInterest)}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp
                    ),
                    color = ObsidianPalette.Emerald
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Итого к концу срока",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextMuted
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(finalTotal),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.TextPrimary
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Ориентир ставки",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.TextMuted
                        )
                        Text(
                            text = "~${OnboardingFormatters.formatPercent(effectiveRate)} годовых",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.Gold
                        )
                    }
                }
            }
        }

        // Parameters Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Параметры вклада",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                        amountInput = raw.filter { it.isDigit() }.take(10)
                    },
                    label = { Text("Сумма размещения, ₽") },
                    singleLine = true,
                    visualTransformation = thousandMask,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ObsidianPalette.Gold,
                        unfocusedBorderColor = ObsidianPalette.BorderSubtle,
                        focusedContainerColor = ObsidianPalette.InsetSurface,
                        unfocusedContainerColor = ObsidianPalette.InsetSurface,
                        focusedTextColor = ObsidianPalette.TextPrimary,
                        unfocusedTextColor = ObsidianPalette.TextPrimary,
                        focusedLabelColor = ObsidianPalette.Gold,
                        unfocusedLabelColor = ObsidianPalette.TextMuted,
                        cursorColor = ObsidianPalette.Gold
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_amount_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = buildList {
                        if (suggestedReserveAmount >= 50_000.0) {
                            add("Резерв" to suggestedReserveAmount.roundToLong())
                        }
                        add("300 тыс" to 300_000L)
                        add("700 тыс" to 700_000L)
                        add("1,4 млн" to 1_400_000L)
                    }
                    presets.forEach { (label, presetVal) ->
                        val selected = amount.roundToLong() == presetVal
                        FilterChip(
                            selected = selected,
                            onClick = { amountInput = presetVal.toString() },
                            label = { Text(label) },
                            colors = subtleChipColors,
                            border = chipBorder
                        )
                    }
                }

                HorizontalDivider(color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Срок размещения",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = ObsidianPalette.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3 to "3 мес", 6 to "6 мес", 12 to "1 год", 24 to "2 года").forEach { (m, label) ->
                            FilterChip(
                                selected = termMonths == m,
                                onClick = { termMonths = m },
                                label = { Text(label) },
                                colors = strongChipColors,
                                border = chipBorder
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Условия",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = ObsidianPalette.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DepositOption.entries.forEach { option ->
                            FilterChip(
                                selected = selectedOption == option,
                                onClick = { selectedOption = option },
                                label = { Text(option.label) },
                                colors = strongChipColors,
                                border = chipBorder
                            )
                        }
                        FilterChip(
                            selected = withCapitalization,
                            onClick = { withCapitalization = !withCapitalization },
                            label = { Text("Капитализация") },
                            colors = subtleChipColors,
                            border = chipBorder
                        )
                    }
                }
            }
        }

        // ASV Insurance & Tax Note
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianPalette.CardSurfaceElevated,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = if (needsBankSplit) ObsidianPalette.Gold else ObsidianPalette.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (needsBankSplit) {
                            "Лимит АСВ: лучше разделить на $asvBanksNeeded банка (до 1,4 млн ₽ в каждом)"
                        } else {
                            "Сумма полностью застрахована АСВ (в пределах 1,4 млн ₽)"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = ObsidianPalette.TextPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = ObsidianPalette.TextMuted,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = "Доход по вкладам сверх необлагаемого лимита (1 млн ₽ × макс. ключевая ставка ЦБ за год) облагается НДФЛ. Для резерва на 1–3 месяца рассмотрите фонд денежного рынка или накопительный счёт.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianPalette.TextSecondary
                    )
                }
            }
        }

        // Action CTA with Athena
        Button(
            onClick = {
                val capLabel = if (withCapitalization) "с капитализацией" else "с выплатой процентов в конце"
                val prompt = "Помоги подобрать оптимальный депозит или альтернативу (накопительный счёт / фонд ликвидности) на сумму ${OnboardingFormatters.formatRub(amount)} на срок $termMonths мес., условие: ${selectedOption.label}, $capLabel. Учти мой финансовый план и налог на проценты."
                onAskAthenaForDeposit(prompt)
            },
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianPalette.Gold,
                contentColor = ObsidianPalette.GoldInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("deposit_ask_athena_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Подобрать лучший вклад с Афиной",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}
