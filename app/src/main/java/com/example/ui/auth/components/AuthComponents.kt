package com.example.ui.auth.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.theme.ObsidianPalette
import com.example.ui.theme.QuestionnaireStageCanvas
import com.example.ui.theme.QuestionnaireStyleTokens
import com.example.ui.theme.QuestionnaireVisualStyle
import com.example.util.AuthValidators

/**
 * Local dark Material 3 ColorScheme built from ObsidianPalette so every auth/profile screen
 * using AuthHeroScaffold inherits cohesive Obsidian & Champagne Gold surfaces and controls.
 */
internal val ObsidianMaterialColorScheme = darkColorScheme(
    primary = ObsidianPalette.Gold,
    onPrimary = ObsidianPalette.GoldInk,
    primaryContainer = ObsidianPalette.GoldSoft,
    onPrimaryContainer = ObsidianPalette.Gold,
    secondary = ObsidianPalette.Emerald,
    onSecondary = ObsidianPalette.GoldInk,
    secondaryContainer = ObsidianPalette.EmeraldSoft,
    onSecondaryContainer = ObsidianPalette.Emerald,
    background = ObsidianPalette.CanvasTop,
    onBackground = ObsidianPalette.TextPrimary,
    surface = ObsidianPalette.CardSurface,
    onSurface = ObsidianPalette.TextPrimary,
    surfaceVariant = ObsidianPalette.InsetSurface,
    onSurfaceVariant = ObsidianPalette.TextSecondary,
    outline = ObsidianPalette.BorderSubtle,
    outlineVariant = ObsidianPalette.BorderSubtle,
    error = ObsidianPalette.Coral,
    onError = ObsidianPalette.GoldInk,
    errorContainer = ObsidianPalette.CoralSoft,
    onErrorContainer = ObsidianPalette.Coral
)

@Composable
fun AuthHeroScaffold(
    badge: String,
    title: String,
    subtitle: String,
    serverConfig: ServerConfigUiState,
    onOpenServerConfig: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val stageTokens = remember { QuestionnaireStyleTokens.forStyle(QuestionnaireVisualStyle.OBSIDIAN_GOLD) }

    MaterialTheme(
        colorScheme = ObsidianMaterialColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        QuestionnaireStageCanvas(tokens = stageTokens, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    AuthTopHeroHeader(
                        badge = badge,
                        title = title,
                        subtitle = subtitle,
                        serverConfig = serverConfig,
                        onOpenServerConfig = onOpenServerConfig,
                        onBackClick = onBackClick
                    )
                    content()
                }
            }
        }
    }
}

@Composable
fun AuthTopHeroHeader(
    badge: String,
    title: String,
    subtitle: String,
    serverConfig: ServerConfigUiState,
    onOpenServerConfig: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onBackClick,
                        shape = CircleShape,
                        color = ObsidianPalette.CardSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("nav_back_button")
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = ObsidianPalette.Gold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianPalette.Gold
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ObsidianPalette.Gold)
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianPalette.Gold
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = ObsidianPalette.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = ObsidianPalette.TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ServerStatusPill(
    serverConfig: ServerConfigUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOnDark: Boolean = true
) {
    val isConnected = serverConfig.isConfigured
    val pillText = if (isConnected) {
        AuthValidators.extractHostDisplay(serverConfig.savedBaseUrl)
    } else {
        stringResource(R.string.server_status_not_configured)
    }

    val containerColor = if (isConnected) ObsidianPalette.EmeraldSoft else ObsidianPalette.GoldSoft
    val borderColor = if (isConnected) ObsidianPalette.BorderEmerald else ObsidianPalette.BorderGold
    val textColor = ObsidianPalette.TextPrimary
    val iconColor = if (isConnected) ObsidianPalette.Emerald else ObsidianPalette.Gold

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("server_config_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isConnected) Icons.Default.CloudDone else Icons.Default.CloudQueue,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = pillText,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = stringResource(R.string.server_config_title),
                tint = ObsidianPalette.TextSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
fun StepIndicatorBar(
    currentStep: Int,
    step1Label: String,
    step2Label: String,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = if (currentStep <= 1) 0.5f else 1f,
        animationSpec = tween(durationMillis = 280),
        label = "step_progress"
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepNodeLabel(
                    number = 1,
                    label = step1Label,
                    isActive = currentStep == 1,
                    isCompleted = currentStep > 1
                )
                StepNodeLabel(
                    number = 2,
                    label = step2Label,
                    isActive = currentStep == 2,
                    isCompleted = false
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = ObsidianPalette.Gold,
                trackColor = ObsidianPalette.InsetSurface
            )
        }
    }
}

@Composable
private fun StepNodeLabel(
    number: Int,
    label: String,
    isActive: Boolean,
    isCompleted: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = when {
                isCompleted -> ObsidianPalette.Emerald
                isActive -> ObsidianPalette.Gold
                else -> ObsidianPalette.InsetSurface
            },
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = ObsidianPalette.GoldInk,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Text(
                        text = number.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) ObsidianPalette.GoldInk else ObsidianPalette.TextMuted
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isActive || isCompleted) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isActive || isCompleted) ObsidianPalette.TextPrimary else ObsidianPalette.TextMuted
        )
    }
}

@Composable
fun ProjectKeyChipRow(
    projectKey: String,
    isEditable: Boolean,
    onToggleEdit: () -> Unit,
    onProjectKeyChange: (String) -> Unit,
    textFieldTestTag: String,
    toggleTestTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = ObsidianPalette.InsetSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.project_badge_label, formatProjectKeyShort(projectKey)),
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onToggleEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(toggleTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_edit),
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianPalette.Gold
                    )
                }
            }
        }

        AnimatedVisibility(visible = isEditable) {
            OutlinedTextField(
                value = projectKey,
                onValueChange = onProjectKeyChange,
                label = { Text(stringResource(R.string.reg_agent_project_key_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = MaterialTheme.shapes.small,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(textFieldTestTag)
            )
        }
    }
}

private fun formatProjectKeyShort(key: String): String {
    val trimmed = key.trim()
    return if (trimmed.length > 16) {
        "${trimmed.take(10)}…${trimmed.takeLast(6)}"
    } else {
        trimmed
    }
}

@Composable
fun InlineFeedbackBanner(
    message: String?,
    isSuccess: Boolean = false,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = !message.isNullOrBlank()) {
        val containerColor = if (isSuccess) ObsidianPalette.EmeraldSoft else ObsidianPalette.CoralSoft
        val borderColor = if (isSuccess) ObsidianPalette.BorderEmerald else ObsidianPalette.BorderCoral
        val iconColor = if (isSuccess) ObsidianPalette.Emerald else ObsidianPalette.Coral

        Surface(
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shape = RoundedCornerShape(14.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ObsidianPalette.TextPrimary
                )
            }
        }
    }
}

@Composable
fun PasswordInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    imeAction: ImeAction = ImeAction.Done,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        trailingIcon = {
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = stringResource(
                        if (isVisible) R.string.action_hide_password else R.string.action_show_password
                    ),
                    tint = ObsidianPalette.TextSecondary
                )
            }
        },
        shape = MaterialTheme.shapes.small,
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
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerConfigBottomSheet(
    state: ServerConfigUiState,
    onUrlChange: (String) -> Unit,
    onProjectKeyChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!state.isSheetOpen) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianPalette.CardSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.server_config_title),
                style = MaterialTheme.typography.headlineMedium,
                color = ObsidianPalette.TextPrimary
            )
            Text(
                text = stringResource(R.string.server_config_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ObsidianPalette.TextSecondary
            )

            HorizontalDivider(color = ObsidianPalette.BorderSubtle)

            InlineFeedbackBanner(message = state.errorMessage)

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ObsidianPalette.Gold,
                unfocusedBorderColor = ObsidianPalette.BorderSubtle,
                focusedContainerColor = ObsidianPalette.InsetSurface,
                unfocusedContainerColor = ObsidianPalette.InsetSurface,
                focusedTextColor = ObsidianPalette.TextPrimary,
                unfocusedTextColor = ObsidianPalette.TextPrimary,
                focusedLabelColor = ObsidianPalette.Gold,
                unfocusedLabelColor = ObsidianPalette.TextMuted,
                focusedPlaceholderColor = ObsidianPalette.TextMuted,
                unfocusedPlaceholderColor = ObsidianPalette.TextMuted,
                cursorColor = ObsidianPalette.Gold
            )

            OutlinedTextField(
                value = state.baseUrlInput,
                onValueChange = onUrlChange,
                label = { Text(stringResource(R.string.server_base_url_label)) },
                placeholder = { Text(stringResource(R.string.server_base_url_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next
                ),
                shape = MaterialTheme.shapes.small,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_base_url_input")
            )

            OutlinedTextField(
                value = state.projectKeyInput,
                onValueChange = onProjectKeyChange,
                label = { Text(stringResource(R.string.server_project_key_label)) },
                placeholder = { Text(stringResource(R.string.server_project_key_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                shape = MaterialTheme.shapes.small,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_project_key_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onSave,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianPalette.Gold,
                    contentColor = ObsidianPalette.GoldInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("server_save_button")
            ) {
                Text(
                    text = stringResource(R.string.server_save_action),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
