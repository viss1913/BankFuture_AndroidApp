package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.DraftCredit
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingStep4CreditsScreen(
    state: OnboardingFormState,
    onAddCredit: (String, String, String) -> Unit,
    onUpdateCredit: (Long, (DraftCredit) -> DraftCredit) -> Unit,
    onRemoveCredit: (Long) -> Unit
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        state.credits.forEachIndexed { idx, credit ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_credit_card_$idx")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = creditIconForType(credit.type),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = creditTitleFor(credit),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("onboarding_credit_title_$idx")
                            )
                        }
                        IconButton(
                            onClick = { onRemoveCredit(credit.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_remove_credit_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Удалить кредит",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        value = credit.balanceText,
                        onValueChange = { raw ->
                            onUpdateCredit(credit.id) {
                                it.copy(balanceText = raw.filter { c -> c.isDigit() })
                            }
                        },
                        label = { Text("Остаток задолженности") },
                        placeholder = { Text("Например, 4 500 000") },
                        suffix = { Text("₽") },
                        visualTransformation = thousandMask,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_credit_balance_$idx")
                    )

                    OutlinedTextField(
                        value = credit.monthlyPaymentText,
                        onValueChange = { raw ->
                            onUpdateCredit(credit.id) {
                                it.copy(monthlyPaymentText = raw.filter { c -> c.isDigit() })
                            }
                        },
                        label = { Text("Ежемесячный платёж") },
                        placeholder = { Text("Например, 55 000") },
                        suffix = { Text("₽") },
                        visualTransformation = thousandMask,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_credit_payment_$idx")
                    )

                    OutlinedTextField(
                        value = credit.rateText,
                        onValueChange = { raw ->
                            onUpdateCredit(credit.id) {
                                it.copy(rateText = raw.filter { c -> c.isDigit() || c == '.' || c == ',' })
                            }
                        },
                        label = { Text("Ставка") },
                        placeholder = { Text("12") },
                        suffix = { Text("% годовых") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_credit_rate_$idx")
                    )
                }
            }
        }

        // Add credit buttons placed below the credit card(s)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (state.credits.isEmpty()) {
                            "Действующие кредиты и карты"
                        } else {
                            "Добавить кредит"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (state.credits.isEmpty()) {
                    Text(
                        text = "Добавьте ипотеку, автокредит или другие обязательства — либо сразу нажмите «Далее».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val creditPresets = listOf(
                        CreditPreset("MORTGAGE", "+ Ипотека на квартиру", "Ипотека на квартиру", "12"),
                        CreditPreset("MORTGAGE", "+ Ипотека на дом", "Ипотека на дом", "12"),
                        CreditPreset("AUTO_LOAN", "+ Автокредит", "Автокредит", "18"),
                        CreditPreset("CONSUMER_LOAN", "+ Потреб. кредит", "Потребительский кредит", "21"),
                        CreditPreset("CREDIT_CARD", "+ Кредитная карта", "Кредитная карта", "29")
                    )
                    creditPresets.forEach { preset ->
                        OutlinedButton(
                            onClick = {
                                onAddCredit(preset.type, preset.defaultTitle, preset.defaultRate)
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_add_credit_${preset.type}")
                        ) {
                            Text(preset.buttonLabel, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

private data class CreditPreset(
    val type: String,
    val buttonLabel: String,
    val defaultTitle: String,
    val defaultRate: String
)

private fun creditTitleFor(credit: DraftCredit): String {
    if (credit.name.isNotBlank()) return credit.name
    return when (credit.type) {
        "MORTGAGE" -> "Ипотека"
        "AUTO_LOAN" -> "Автокредит"
        "CONSUMER_LOAN" -> "Потребительский кредит"
        "CREDIT_CARD" -> "Кредитная карта"
        else -> "Кредит"
    }
}

private fun creditIconForType(type: String): ImageVector {
    return when (type) {
        "MORTGAGE" -> Icons.Outlined.Home
        "AUTO_LOAN" -> Icons.Outlined.DirectionsCar
        "CONSUMER_LOAN" -> Icons.Outlined.AccountBalance
        else -> Icons.Outlined.CreditCard
    }
}
