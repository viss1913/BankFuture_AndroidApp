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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Landscape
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
import com.example.ui.onboarding.DraftAsset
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
fun OnboardingStep5RealEstateScreen(
    state: OnboardingFormState,
    onAddAsset: (String, String, String) -> Unit,
    onUpdateAsset: (Long, (DraftAsset) -> DraftAsset) -> Unit,
    onRemoveAsset: (Long) -> Unit
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    val hasLinkedMortgageAsset = state.assets.any { it.linkedCreditId != null }
    val athenaMessage = remember(
        state.firstName,
        state.lastName,
        state.currentAgentProfile?.displayName,
        state.isVoluntaryLaunch,
        hasLinkedMortgageAsset
    ) {
        AthenaScripts.messageForStep(state)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Unified Athena Header Block (calm typography matching Steps 1–5)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("athena_step6_header_block"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Недвижимость",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step6_headline")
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

        // Compact Property Cards
        state.assets.forEachIndexed { idx, asset ->
            key(asset.id) {
                CompactPropertyCard(
                    index = idx,
                    asset = asset,
                    thousandMask = thousandMask,
                    onUpdateAsset = { transform -> onUpdateAsset(asset.id, transform) },
                    onRemoveAsset = { onRemoveAsset(asset.id) }
                )
            }
        }

        // Add Real Estate Presets Card (clean, without redundant empty-state subtitle)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_add_asset_card")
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
                        imageVector = Icons.Outlined.HomeWork,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (state.assets.isEmpty()) {
                            "Объекты недвижимости"
                        } else {
                            "Добавить недвижимость"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val propertyPresets = listOf(
                        PropertyPreset("+ Квартира", "Квартира", "8"),
                        PropertyPreset("+ Дом", "Дом", "7"),
                        PropertyPreset("+ Земля / Участок", "Земельный участок", "7"),
                        PropertyPreset("+ Коммерческая", "Коммерческая недвижимость", "10")
                    )
                    propertyPresets.forEachIndexed { idx, preset ->
                        PropertyPresetChip(
                            label = preset.buttonLabel,
                            onClick = {
                                onAddAsset("REAL_ESTATE", preset.title, preset.defaultYield)
                            },
                            modifier = Modifier.testTag("onboarding_add_asset_preset_$idx")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactPropertyCard(
    index: Int,
    asset: DraftAsset,
    thousandMask: ThousandSeparatorVisualTransformation,
    onUpdateAsset: ((DraftAsset) -> DraftAsset) -> Unit,
    onRemoveAsset: () -> Unit
) {
    val deleteInteractionSource = remember { MutableInteractionSource() }
    val isDeletePressed by deleteInteractionSource.collectIsPressedAsState()
    val isDeleteHovered by deleteInteractionSource.collectIsHoveredAsState()
    val deleteTint by animateColorAsState(
        targetValue = if (isDeletePressed || isDeleteHovered) TerracottaError else MutedSageOnSurfaceVariant,
        animationSpec = tween(durationMillis = 140),
        label = "property_delete_tint"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_asset_card_$index")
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
                        imageVector = propertyIconForName(asset.name),
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = asset.name.ifBlank { "Недвижимость" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground,
                        modifier = Modifier.testTag("onboarding_asset_title_$index")
                    )
                }

                IconButton(
                    onClick = onRemoveAsset,
                    interactionSource = deleteInteractionSource,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_remove_asset_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить объект",
                        tint = deleteTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactPropertyAmountField(
                    label = "Стоимость",
                    value = asset.amountText,
                    onValueChange = { raw ->
                        onUpdateAsset {
                            it.copy(amountText = raw.filter { c -> c.isDigit() }.take(11))
                        }
                    },
                    placeholder = "Например, 15 000 000",
                    suffix = "₽",
                    visualTransformation = thousandMask,
                    testTag = "onboarding_asset_amount_$index",
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Тип собственности",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MutedSageOnSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OwnershipChoiceCard(
                            selected = asset.ownershipType != "PLEDGED",
                            label = "В собственности",
                            onClick = {
                                onUpdateAsset { it.copy(ownershipType = "OWNED") }
                            },
                            modifier = Modifier.testTag("onboarding_asset_owned_$index")
                        )
                        OwnershipChoiceCard(
                            selected = asset.ownershipType == "PLEDGED",
                            label = "В залоге",
                            onClick = {
                                onUpdateAsset { it.copy(ownershipType = "PLEDGED") }
                            },
                            modifier = Modifier.testTag("onboarding_asset_pledged_$index")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPropertyAmountField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    suffix: String,
    visualTransformation: VisualTransformation,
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
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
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
private fun OwnershipChoiceCard(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MintSageContainer.copy(alpha = 0.72f) else PureCardSurface,
        animationSpec = tween(durationMillis = 150),
        label = "ownership_choice_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else InputUnfocusedOutline,
        animationSpec = tween(durationMillis = 150),
        label = "ownership_choice_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else CharcoalOnBackground,
        animationSpec = tween(durationMillis = 150),
        label = "ownership_choice_fg"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1,
                softWrap = false,
                color = textColor
            )
        }
    }
}

@Composable
private fun PropertyPresetChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) MintSageContainer.copy(alpha = 0.72f) else PureCardSurface,
        animationSpec = tween(durationMillis = 140),
        label = "property_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isPressed) EmeraldPrimary else InputUnfocusedOutline,
        animationSpec = tween(durationMillis = 140),
        label = "property_chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (isPressed) EmeraldPrimary else CharcoalOnBackground,
        animationSpec = tween(durationMillis = 140),
        label = "property_chip_fg"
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

private data class PropertyPreset(
    val buttonLabel: String,
    val title: String,
    val defaultYield: String
)

private fun propertyIconForName(name: String): ImageVector {
    val lower = name.lowercase()
    return when {
        "квартир" in lower -> Icons.Outlined.Apartment
        "дом" in lower -> Icons.Outlined.Home
        "зем" in lower || "участ" in lower -> Icons.Outlined.Landscape
        else -> Icons.Outlined.HomeWork
    }
}
