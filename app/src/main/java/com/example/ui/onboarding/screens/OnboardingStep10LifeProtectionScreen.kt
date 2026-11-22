package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HealthAndSafety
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import com.example.util.OnboardingFormatters

data class LifeProtectionStepCallbacks(
    val onAmountChange: (String) -> Unit,
    val onTermChange: (String) -> Unit,
    val onResetToRecommendation: () -> Unit,
    val onDecline: () -> Unit,
    val onRestore: () -> Unit
)

@Composable
fun OnboardingStep10LifeProtectionScreen(
    state: OnboardingFormState,
    callbacks: LifeProtectionStepCallbacks
) {
    val recommendation = LifeProtectionAdvisor.calculateRecommendation(state)
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Recommendation summary & surplus formula breakdown card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_life_recommendation_card")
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
                    LifeProtectionVisualBadge()
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ЗАЩИТА ЖИЗНИ И ЗДОРОВЬЯ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(recommendation.recommendedLimit),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("onboarding_life_recommended_value")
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
                    LifeMetricRow(
                        label = "Профицит семьи в месяц",
                        value = "${OnboardingFormatters.formatRub(recommendation.monthlySurplus)}/мес"
                    )
                    LifeMetricRow(
                        label = "10% профицита за 20 лет",
                        value = OnboardingFormatters.formatRub(recommendation.rawCalculatedLimit)
                    )
                    if (recommendation.wasCappedAtMax) {
                        LifeMetricRow(
                            label = "Максимум программы",
                            value = OnboardingFormatters.formatRub(LifeProtectionAdvisor.MAX_LIMIT_RUB)
                        )
                    }
                }
            }
        }

        if (state.lifeProtectionDeclined) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_life_declined_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Вы отказались от защиты жизни и здоровья",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Цель не будет добавлена в ПФП. Вы можете вернуть её прямо сейчас или перейти к риск-профилю.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = callbacks.onRestore,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_life_restore_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Вернуть защиту жизни и здоровья")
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
                        text = "Параметры цели",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = state.lifeProtectionAmountText,
                        onValueChange = callbacks.onAmountChange,
                        label = {
                            Text(
                                text = "Лимит защиты, ₽ *",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = { Text("Например, 3 000 000") },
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
                            .testTag("onboarding_life_amount_input")
                    )

                    OutlinedTextField(
                        value = state.lifeProtectionTermYearsText,
                        onValueChange = callbacks.onTermChange,
                        label = {
                            Text(
                                text = "Срок программы (лет) *",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        suffix = { Text("лет") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_life_term_input")
                    )

                    if (state.lifeProtectionManuallyEdited) {
                        TextButton(
                            onClick = callbacks.onResetToRecommendation,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_life_reset_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Подставить рекомендацию (${OnboardingFormatters.formatRub(recommendation.recommendedLimit)})"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = callbacks.onDecline,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_life_decline_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Отказаться от защиты")
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeProtectionVisualBadge() {
    val shape = RoundedCornerShape(15.dp)
    val iconColor = Color(0xFF7B2E37)
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFF3E0DE), Color(0xFFFAEDEB))
                )
            )
            .border(1.dp, iconColor.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = iconColor.copy(alpha = 0.08f),
                radius = this.size.minDimension * 0.56f,
                center = Offset(this.size.width * 0.85f, this.size.height * 0.15f)
            )
            drawCircle(
                color = iconColor.copy(alpha = 0.12f),
                radius = this.size.minDimension * 0.38f,
                center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
                style = Stroke(width = 1.2f)
            )
        }
        Icon(
            imageVector = Icons.Outlined.HealthAndSafety,
            contentDescription = "Защита жизни и здоровья",
            tint = iconColor,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun LifeMetricRow(label: String, value: String) {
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
