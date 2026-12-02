package com.example.ui.onboarding.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.GoalHeroBanner
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.components.autoScrollToTopOnFocus
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

data class LifeProtectionStepCallbacks(
    val onAmountChange: (String) -> Unit,
    val onTermChange: (String) -> Unit = {},
    val onResetToRecommendation: () -> Unit,
    val onConfirm: () -> Unit,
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
    var isEditingInline by remember { mutableStateOf(state.lifeProtectionAmountText.isBlank()) }

    val displayedAmount = if (state.lifeProtectionAmountText.isNotBlank()) {
        state.lifeProtectionAmount
    } else {
        recommendation.recommendedLimit
    }

    val adaptiveSubtitle = if (state.children.isNotEmpty()) {
        "Защита жизни — чтобы у детей сохранились привычный уклад, забота и старт в будущее при любых обстоятельствах"
    } else {
        "Защита жизни — спокойствие и финансовая опора вашей семьи, если с вами случится непредвиденное"
    }

    if (state.lifeProtectionDeclined) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureCardSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_life_declined_card")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Вы отказались от защиты жизни",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Защита жизни не будет добавлена в ПФП. При необходимости вы можете вернуть её прямо сейчас.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageOnSurfaceVariant
                )
                Button(
                    onClick = callbacks.onRestore,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = IvoryOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("onboarding_life_restore_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Вернуть защиту жизни",
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                OutlinedButton(
                    onClick = callbacks.onDecline,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_life_keep_declined_btn")
                ) {
                    Text(
                        text = "Продолжить без защиты",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = MutedSageOnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
        return
    }

    val fontScaleExtraDp = ((LocalDensity.current.fontScale.coerceIn(1f, 1.5f) - 1f) * 90f).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_life_recommendation_card")
    ) {
        GoalHeroBanner(
            type = GoalCategoryType.LEGACY,
            drawableResOverride = R.drawable.img_goal_life_protection_1795590396784,
            headline = "Защита жизни",
            subtitle = adaptiveSubtitle,
            height = 248.dp + fontScaleExtraDp,
            contentBottomPadding = 42.dp,
            enhancedContrast = true,
            subtitleMaxLines = 5,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureCardSurface.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        SubtleHairlineOutline
                    )
                )
            ),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 220.dp + fontScaleExtraDp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = OnboardingFormatters.formatRub(displayedAmount),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 31.sp,
                                lineHeight = 36.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            color = EmeraldPrimary,
                            modifier = Modifier.testTag("onboarding_life_recommended_value")
                        )
                        Text(
                            text = if (state.lifeProtectionManuallyEdited) {
                                "сумма защиты жизни"
                            } else {
                                "ориентир от Афины"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MutedSageOnSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { isEditingInline = !isEditingInline },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_life_edit_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = WarmStoneSurfaceVariant.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, SubtleHairlineOutline),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isEditingInline) Icons.Default.Close else Icons.Default.Edit,
                                    contentDescription = if (isEditingInline) {
                                        "Свернуть сумму"
                                    } else {
                                        "Изменить сумму защиты"
                                    },
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isEditingInline) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = SubtleHairlineOutline)

                        OutlinedTextField(
                            value = state.lifeProtectionAmountText,
                            onValueChange = callbacks.onAmountChange,
                            label = {
                                Text(
                                    text = "Защита жизни, ₽ *",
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
                                imeAction = ImeAction.Done
                            ),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .autoScrollToTopOnFocus(topMarginDp = 12.dp)
                                .testTag("onboarding_life_amount_input")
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
                                    "Вернуть рекомендацию (${OnboardingFormatters.formatRub(recommendation.recommendedLimit)})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = callbacks.onConfirm,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_life_confirm_btn")
                    ) {
                        Text(
                            text = "Добавить защиту",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = callbacks.onDecline,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_life_decline_btn")
                    ) {
                        Text(
                            text = "Отказаться",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = MutedSageOnSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
