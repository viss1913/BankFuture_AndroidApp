package com.example.ui.onboarding.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.DraftCredit
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaScripts
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InputUnfocusedOutline
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingStep4CreditsScreen(
    state: OnboardingFormState,
    onAddCredit: (String, String, String) -> Unit,
    onUpdateCredit: (Long, (DraftCredit) -> DraftCredit) -> Unit,
    onRemoveCredit: (Long) -> Unit
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    val athenaMessage = remember(
        state.firstName,
        state.lastName,
        state.currentAgentProfile?.displayName,
        state.isVoluntaryLaunch
    ) {
        AthenaScripts.messageForStep(state)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Unified Athena Header Block (calm typography matching Steps 1–4)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("athena_step5_header_block"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Кредиты",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step5_headline")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AthenaLeafSeal(size = 22.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "АФИНА",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassSecondary
                    )
                    Text(
                        text = "ФИНАНСОВЫЙ СОВЕТНИК",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp
                        ),
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }

            Text(
                text = athenaMessage,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = CharcoalOnBackground.copy(alpha = 0.82f)
            )
        }

        // Compact Credit Cards
        state.credits.forEachIndexed { idx, credit ->
            key(credit.id) {
                CompactCreditCard(
                    index = idx,
                    credit = credit,
                    thousandMask = thousandMask,
                    onUpdateCredit = { transform -> onUpdateCredit(credit.id, transform) },
                    onRemoveCredit = { onRemoveCredit(credit.id) }
                )
            }
        }

        // Add Credit Presets Card with crisp outlined chips
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_add_credit_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CreditCard,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (state.credits.isEmpty()) {
                            "Действующие кредиты и карты"
                        } else {
                            "Добавить кредит"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground
                    )
                }

                if (state.credits.isEmpty()) {
                    Text(
                        text = "Добавьте ипотеку, автокредит или другие обязательства — либо сразу нажмите «Далее».",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        ),
                        color = MutedSageOnSurfaceVariant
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
                        CreditPresetChip(
                            label = preset.buttonLabel,
                            onClick = {
                                onAddCredit(preset.type, preset.defaultTitle, preset.defaultRate)
                            },
                            modifier = Modifier.testTag("onboarding_add_credit_${preset.type}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCreditCard(
    index: Int,
    credit: DraftCredit,
    thousandMask: ThousandSeparatorVisualTransformation,
    onUpdateCredit: ((DraftCredit) -> DraftCredit) -> Unit,
    onRemoveCredit: () -> Unit
) {
    val deleteInteractionSource = remember { MutableInteractionSource() }
    val isDeletePressed by deleteInteractionSource.collectIsPressedAsState()
    val isDeleteHovered by deleteInteractionSource.collectIsHoveredAsState()
    val deleteTint by animateColorAsState(
        targetValue = if (isDeletePressed || isDeleteHovered) TerracottaError else MutedSageOnSurfaceVariant,
        animationSpec = tween(durationMillis = 140),
        label = "credit_delete_tint"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_credit_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = creditIconForType(credit.type),
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = creditTitleFor(credit),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground,
                        modifier = Modifier.testTag("onboarding_credit_title_$index")
                    )
                }

                IconButton(
                    onClick = onRemoveCredit,
                    interactionSource = deleteInteractionSource,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_remove_credit_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить кредит",
                        tint = deleteTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactCreditField(
                    label = "Остаток задолженности",
                    value = credit.balanceText,
                    onValueChange = { raw ->
                        onUpdateCredit { it.copy(balanceText = raw.filter { c -> c.isDigit() }.take(10)) }
                    },
                    placeholder = "Например, 1 500 000",
                    suffix = "₽",
                    visualTransformation = thousandMask,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    testTag = "onboarding_credit_balance_$index",
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactCreditField(
                        label = "Платёж в месяц",
                        value = credit.monthlyPaymentText,
                        onValueChange = { raw ->
                            onUpdateCredit {
                                it.copy(monthlyPaymentText = raw.filter { c -> c.isDigit() }.take(9))
                            }
                        },
                        placeholder = "20 000",
                        suffix = "₽",
                        visualTransformation = thousandMask,
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                        testTag = "onboarding_credit_payment_$index",
                        modifier = Modifier.weight(1.35f)
                    )

                    CompactCreditField(
                        label = "Ставка",
                        value = credit.rateText,
                        onValueChange = { raw ->
                            onUpdateCredit {
                                it.copy(
                                    rateText = raw.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5)
                                )
                            }
                        },
                        placeholder = "12",
                        suffix = "%",
                        visualTransformation = VisualTransformation.None,
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                        testTag = "onboarding_credit_rate_$index",
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactCreditField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    suffix: String,
    visualTransformation: VisualTransformation,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MutedSageOnSurfaceVariant,
            maxLines = 1
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = PureCardSurface,
            border = BorderStroke(
                width = if (isFocused) 1.6.dp else 1.dp,
                color = if (isFocused) EmeraldPrimary else InputUnfocusedOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp
                            ),
                            color = MutedSageOnSurfaceVariant.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CharcoalOnBackground
                        ),
                        visualTransformation = visualTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = keyboardType,
                            imeAction = imeAction
                        ),
                        cursorBrush = SolidColor(EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .testTag(testTag)
                    )
                }

                Text(
                    text = suffix,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (isFocused || value.isNotEmpty()) EmeraldPrimary else MutedSageOnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CreditPresetChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) MintSageContainer.copy(alpha = 0.72f) else PureCardSurface,
        animationSpec = tween(durationMillis = 140),
        label = "credit_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isPressed) EmeraldPrimary else InputUnfocusedOutline,
        animationSpec = tween(durationMillis = 140),
        label = "credit_chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (isPressed) EmeraldPrimary else CharcoalOnBackground,
        animationSpec = tween(durationMillis = 140),
        label = "credit_chip_fg"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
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
