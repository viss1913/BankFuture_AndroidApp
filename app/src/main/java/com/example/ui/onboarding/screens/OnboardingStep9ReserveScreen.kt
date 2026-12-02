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
import androidx.compose.material.icons.outlined.Shield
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
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.GoalHeroBanner
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.components.autoScrollToTopOnFocus
import com.example.ui.onboarding.goals.FinancialReserveAdvisor
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlin.math.roundToInt

data class ReserveStepCallbacks(
    val onReserveAmountChange: (String) -> Unit,
    val onReserveCommentChange: (String) -> Unit,
    val onResetToRecommendation: () -> Unit,
    val onConfirmReserve: () -> Unit,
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
    var isEditingInline by remember { mutableStateOf(state.reserveAmountText.isBlank()) }

    val displayedAmount = if (state.reserveAmountText.isNotBlank()) {
        state.reserveAmount
    } else {
        recommendation.recommendedAmount
    }
    val coverageNote = remember(displayedAmount, state.totalMonthlyExpenses) {
        buildReserveMonthsCoverageNote(
            reserveAmount = displayedAmount,
            monthlyExpenses = state.totalMonthlyExpenses
        )
    }

    if (state.reserveDeclined) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureCardSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_reserve_declined_card")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Вы отказались от финансового резерва",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Резерв не будет включён в расчёт ПФП. При необходимости вы можете вернуть его прямо сейчас.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageOnSurfaceVariant
                )
                Button(
                    onClick = callbacks.onRestoreReserve,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = IvoryOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("onboarding_reserve_restore_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Вернуть финансовый резерв",
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                OutlinedButton(
                    onClick = callbacks.onDeclineReserve,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_reserve_keep_declined_btn")
                ) {
                    Text(
                        text = "Продолжить без резерва",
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

    val fontScaleExtraDp = ((LocalDensity.current.fontScale.coerceIn(1f, 1.5f) - 1f) * 64f).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_reserve_recommendation_card")
    ) {
        GoalHeroBanner(
            type = GoalCategoryType.CAPITAL_PRESERVE,
            headline = "Финансовый резерв",
            subtitle = "Ликвидная подушка безопасности семьи",
            height = 224.dp + fontScaleExtraDp,
            contentBottomPadding = 38.dp,
            enhancedContrast = true,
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
                .padding(top = 196.dp + fontScaleExtraDp)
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
                            modifier = Modifier.testTag("onboarding_reserve_recommended_value")
                        )
                        Text(
                            text = if (state.reserveManuallyEdited) {
                                "сумма резерва"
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
                            .testTag("onboarding_reserve_edit_btn")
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
                                        "Изменить сумму резерва"
                                    },
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (!coverageNote.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmStoneSurfaceVariant.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, SubtleHairlineOutline.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_reserve_months_note")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = coverageNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CharcoalOnBackground
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isEditingInline) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = SubtleHairlineOutline)

                        OutlinedTextField(
                            value = state.reserveAmountText,
                            onValueChange = callbacks.onReserveAmountChange,
                            label = {
                                Text(
                                    text = "Сумма резерва, ₽ *",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = { Text("0") },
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
                                    "Вернуть рекомендацию (${OnboardingFormatters.formatRub(recommendation.recommendedAmount)})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = callbacks.onConfirmReserve,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_reserve_confirm_btn")
                    ) {
                        Text(
                            text = "Добавить резерв",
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
                        onClick = callbacks.onDeclineReserve,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_reserve_decline_btn")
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

private fun buildReserveMonthsCoverageNote(
    reserveAmount: Double,
    monthlyExpenses: Double
): String? {
    if (reserveAmount <= 0.0) return null
    if (monthlyExpenses <= 0.0) {
        return "Ликвидный запас на непредвиденные расходы семьи"
    }
    val rawMonths = reserveAmount / monthlyExpenses
    if (rawMonths < 0.5) {
        return "Покроет менее месяца текущих расходов семьи"
    }
    val roundedHalf = (rawMonths * 2.0).roundToInt() / 2.0
    val formatted = if (roundedHalf % 1.0 == 0.0) {
        val whole = roundedHalf.toInt()
        "$whole ${monthsWordRu(whole)}"
    } else {
        "${roundedHalf.toString().replace('.', ',')} мес."
    }
    return "Хватит примерно на $formatted расходов семьи"
}

private fun monthsWordRu(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "месяцев"
        mod10 == 1 -> "месяц"
        mod10 in 2..4 -> "месяца"
        else -> "месяцев"
    }
}
