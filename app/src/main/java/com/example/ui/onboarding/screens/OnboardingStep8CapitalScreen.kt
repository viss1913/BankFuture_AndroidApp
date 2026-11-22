package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.util.OnboardingFormatters

@Composable
fun OnboardingStep8CapitalScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit
) {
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
            Text(
                text = "Денежный капитал сейчас",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            CapitalCategoryRow(
                icon = Icons.Outlined.Payments,
                title = "Кэш",
                subtitle = "Наличные и деньги на картах",
                value = state.capitalCashText,
                onValueChange = { digits -> onUpdateForm { it.copy(capitalCashText = digits) } },
                imeAction = ImeAction.Next,
                testTag = "onboarding_capital_cash_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            CapitalCategoryRow(
                icon = Icons.Outlined.AccountBalance,
                title = "Депозиты и накопительные счета",
                subtitle = "Вклады и счета в банках",
                value = state.capitalDepositsText,
                onValueChange = { digits -> onUpdateForm { it.copy(capitalDepositsText = digits) } },
                imeAction = ImeAction.Next,
                testTag = "onboarding_capital_deposits_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            CapitalCategoryRow(
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                title = "Инвестиции",
                subtitle = "Акции, облигации, фонды, ПДС, ИИС",
                value = state.capitalInvestmentsText,
                onValueChange = { digits -> onUpdateForm { it.copy(capitalInvestmentsText = digits) } },
                imeAction = ImeAction.Done,
                testTag = "onboarding_capital_investments_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Итого денежный капитал",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = OnboardingFormatters.formatRub(state.monetaryCapitalTotal),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("onboarding_capital_total_text")
                )
            }
        }
    }
}

@Composable
private fun CapitalCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    testTag: String
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }) },
            placeholder = { Text("0") },
            suffix = { Text("₽") },
            visualTransformation = thousandMask,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = imeAction
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .width(158.dp)
                .testTag(testTag)
        )
    }
}
