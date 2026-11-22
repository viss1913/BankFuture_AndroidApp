package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Landscape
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
import com.example.ui.onboarding.DraftAsset
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingStep5RealEstateScreen(
    state: OnboardingFormState,
    onAddAsset: (String, String, String) -> Unit,
    onUpdateAsset: (Long, (DraftAsset) -> DraftAsset) -> Unit,
    onRemoveAsset: (Long) -> Unit
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        state.assets.forEachIndexed { idx, asset ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_asset_card_$idx")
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
                                imageVector = propertyIconForName(asset.name),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = asset.name.ifBlank { "Недвижимость" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("onboarding_asset_title_$idx")
                            )
                        }
                        IconButton(
                            onClick = { onRemoveAsset(asset.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_remove_asset_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Удалить объект",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        value = asset.amountText,
                        onValueChange = { raw ->
                            onUpdateAsset(asset.id) {
                                it.copy(amountText = raw.filter { c -> c.isDigit() })
                            }
                        },
                        label = { Text("Стоимость") },
                        placeholder = { Text("Например, 15 000 000") },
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
                            .testTag("onboarding_asset_amount_$idx")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Тип собственности",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OwnershipChoiceCard(
                                selected = asset.ownershipType != "PLEDGED",
                                label = "В собственности",
                                onClick = {
                                    onUpdateAsset(asset.id) { it.copy(ownershipType = "OWNED") }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_asset_owned_$idx")
                            )
                            OwnershipChoiceCard(
                                selected = asset.ownershipType == "PLEDGED",
                                label = "В залоге",
                                onClick = {
                                    onUpdateAsset(asset.id) { it.copy(ownershipType = "PLEDGED") }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_asset_pledged_$idx")
                            )
                        }
                    }
                }
            }
        }

        // Add real estate buttons placed below the property card(s)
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
                        imageVector = Icons.Outlined.HomeWork,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (state.assets.isEmpty()) {
                            "Объекты недвижимости"
                        } else {
                            "Добавить недвижимость"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (state.assets.isEmpty()) {
                    Text(
                        text = "Добавьте квартиру, дом или другую недвижимость — либо нажмите «Пропустить» ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        OutlinedButton(
                            onClick = {
                                onAddAsset("REAL_ESTATE", preset.title, preset.defaultYield)
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_add_asset_preset_$idx")
                        ) {
                            Text(preset.buttonLabel, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

private data class PropertyPreset(
    val buttonLabel: String,
    val title: String,
    val defaultYield: String
)

@Composable
private fun OwnershipChoiceCard(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

private fun propertyIconForName(name: String): ImageVector {
    val lower = name.lowercase()
    return when {
        "квартир" in lower -> Icons.Outlined.Apartment
        "дом" in lower -> Icons.Outlined.Home
        "зем" in lower || "участ" in lower -> Icons.Outlined.Landscape
        else -> Icons.Outlined.HomeWork
    }
}
