package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.GoalTypeVisualBadge
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.goals.FinancialReserveAdvisor
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.util.OnboardingFormatters

data class ReserveStepCallbacks(
    val onReserveAmountChange: (String) -> Unit,
    val onReserveCommentChange: (String) -> Unit,
    val onResetToRecommendation: () -> Unit,
    val onDeclineReserve: () -> Unit,
    val onRestoreReserve: () -> Unit
)

@Composable
fun OnboardingStep9ReserveScreen(
    state: OnboardingFormState,
    callbacks: ReserveStepCallbacks
) {
    val recommendation = FinancialReserveAdvisor.calculateRecommendation(state)
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Recommendation summary & formula breakdown card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_reserve_recommendation_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoalTypeVisualBadge(
                        type = GoalCategoryType.CAPITAL_PRESERVE,
                        size = 54.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ПРЕДЛОЖЕНИЕ АФИНЫ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(recommendation.recommendedAmount),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("onboarding_reserve_recommended_value")
                        )
                    }
                }

                Text(
                    text = recommendation.explanationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReserveMetricRow(
                        label = "Расходы семьи × 3 мес.",
                        value = OnboardingFormatters.formatRub(recommendation.expensesThreeMonths)
                    )
                    ReserveMetricRow(
                        label = "20% денежного капитала",
                        value = OnboardingFormatters.formatRub(recommendation.twentyPercentCapital)
                    )
                    if (recommendation.sixMonthsIncome > 0.0) {
                        ReserveMetricRow(
                            label = "Потолок (6 мес. дохода)",
                            value = OnboardingFormatters.formatRub(recommendation.sixMonthsIncome)
                        )
                    }
                }
            }
        }

        if (state.reserveDeclined) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_reserve_declined_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Вы отказались от финансового резерва",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Резерв не будет включён в расчёт ПФП. Если решите добавить его обратно, нажмите кнопку ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = callbacks.onRestoreReserve,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_reserve_restore_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Вернуть ликвидный резерв")
                    }
                }
            }
        } else {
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
                        text = "Параметры вашего резерва",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = state.reserveAmountText,
                        onValueChange = callbacks.onReserveAmountChange,
                        label = { Text("Сумма ликвидного резерва, ₽") },
                        placeholder = { Text("0") },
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
                            .testTag("onboarding_reserve_amount_input")
                    )

                    if (state.reserveManuallyEdited) {
                        TextButton(
                            onClick = callbacks.onResetToRecommendation,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_reserve_reset_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Подставить рекомендацию (${OnboardingFormatters.formatRub(recommendation.recommendedAmount)})"
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.reserveComment,
                        onValueChange = callbacks.onReserveCommentChange,
                        label = { Text("Комментарий (необязательно)") },
                        placeholder = { Text("Например: держим на накопительном счёте") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_reserve_comment_input")
                    )

                    OutlinedButton(
                        onClick = callbacks.onDeclineReserve,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_reserve_decline_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Отказаться от финрезерва")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReserveMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
