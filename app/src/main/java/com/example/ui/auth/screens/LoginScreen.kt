package com.example.ui.auth.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.auth.ForgotPasswordFormState
import com.example.ui.auth.LoginFormState
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.auth.components.ObsidianMaterialColorScheme
import com.example.ui.theme.ObsidianPalette
import com.example.ui.theme.QuestionnaireStageCanvas
import com.example.ui.theme.QuestionnaireStyleTokens
import com.example.ui.theme.QuestionnaireVisualStyle

@Composable
fun LoginScreen(
    loginState: LoginFormState,
    forgotPasswordState: ForgotPasswordFormState,
    serverConfig: ServerConfigUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLoginClick: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onDismissForgotPassword: () -> Unit,
    onForgotPasswordEmailChange: (String) -> Unit,
    onSubmitForgotPassword: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onNavigateRegisterFamilyOffice: () -> Unit,
    onNavigateActivateInvite: () -> Unit
) {
    val passwordFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val stageTokens = remember { QuestionnaireStyleTokens.forStyle(QuestionnaireVisualStyle.OBSIDIAN_GOLD) }

    MaterialTheme(
        colorScheme = ObsidianMaterialColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        QuestionnaireStageCanvas(tokens = stageTokens, modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Compact Header
                        CompactLoginHeader(
                            serverConfig = serverConfig,
                            onOpenServerConfig = onOpenServerConfig
                        )

                        // 2. Main Card — Login
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = ObsidianPalette.CardSurface,
                            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                InlineFeedbackBanner(message = loginState.errorMessage)

                                // Email field
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.login_email_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ObsidianPalette.TextSecondary
                                    )
                                    OutlinedTextField(
                                        value = loginState.email,
                                        onValueChange = onEmailChange,
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.login_email_placeholder),
                                                color = ObsidianPalette.TextMuted
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Email,
                                                contentDescription = null,
                                                tint = if (loginState.emailError != null) {
                                                    ObsidianPalette.Coral
                                                } else {
                                                    ObsidianPalette.TextSecondary
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        isError = loginState.emailError != null,
                                        supportingText = loginState.emailError?.let { err ->
                                            {
                                                Text(
                                                    text = err,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ObsidianPalette.Coral
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        enabled = !loginState.isLoading,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = { passwordFocusRequester.requestFocus() }
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = ObsidianPalette.Gold,
                                            unfocusedBorderColor = ObsidianPalette.BorderSubtle,
                                            focusedContainerColor = ObsidianPalette.InsetSurface,
                                            unfocusedContainerColor = ObsidianPalette.InsetSurface,
                                            focusedTextColor = ObsidianPalette.TextPrimary,
                                            unfocusedTextColor = ObsidianPalette.TextPrimary,
                                            cursorColor = ObsidianPalette.Gold,
                                            errorBorderColor = ObsidianPalette.Coral
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_email_input")
                                    )
                                }

                                // Password field
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.login_password_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ObsidianPalette.TextSecondary
                                        )
                                        Box(
                                            contentAlignment = Alignment.CenterEnd,
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(
                                                    enabled = !loginState.isLoading,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        onOpenForgotPassword()
                                                    }
                                                )
                                                .padding(horizontal = 6.dp)
                                                .testTag("login_forgot_password_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.login_forgot_password),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = ObsidianPalette.Gold
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = loginState.password,
                                        onValueChange = onPasswordChange,
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.login_password_placeholder),
                                                color = ObsidianPalette.TextMuted
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = if (loginState.passwordError != null) {
                                                    ObsidianPalette.Coral
                                                } else {
                                                    ObsidianPalette.TextSecondary
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = onTogglePasswordVisibility,
                                                enabled = !loginState.isLoading,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = if (loginState.isPasswordVisible) {
                                                        Icons.Default.VisibilityOff
                                                    } else {
                                                        Icons.Default.Visibility
                                                    },
                                                    contentDescription = stringResource(
                                                        if (loginState.isPasswordVisible) {
                                                            R.string.action_hide_password
                                                        } else {
                                                            R.string.action_show_password
                                                        }
                                                    ),
                                                    tint = ObsidianPalette.TextSecondary
                                                )
                                            }
                                        },
                                        isError = loginState.passwordError != null,
                                        supportingText = loginState.passwordError?.let { err ->
                                            {
                                                Text(
                                                    text = err,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ObsidianPalette.Coral
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        enabled = !loginState.isLoading,
                                        visualTransformation = if (loginState.isPasswordVisible) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus()
                                                onLoginClick()
                                            }
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = ObsidianPalette.Gold,
                                            unfocusedBorderColor = ObsidianPalette.BorderSubtle,
                                            focusedContainerColor = ObsidianPalette.InsetSurface,
                                            unfocusedContainerColor = ObsidianPalette.InsetSurface,
                                            focusedTextColor = ObsidianPalette.TextPrimary,
                                            unfocusedTextColor = ObsidianPalette.TextPrimary,
                                            cursorColor = ObsidianPalette.Gold,
                                            errorBorderColor = ObsidianPalette.Coral
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(passwordFocusRequester)
                                            .testTag("login_password_input")
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                // Primary CTA: Войти
                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onLoginClick()
                                    },
                                    enabled = !loginState.isLoading,
                                    shape = MaterialTheme.shapes.small,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ObsidianPalette.Gold,
                                        contentColor = ObsidianPalette.GoldInk,
                                        disabledContainerColor = ObsidianPalette.Gold.copy(alpha = 0.4f),
                                        disabledContentColor = ObsidianPalette.GoldInk.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("login_submit_button")
                                ) {
                                    if (loginState.isLoading) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = ObsidianPalette.GoldInk
                                            )
                                            Text(
                                                text = stringResource(R.string.login_submitting),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = stringResource(R.string.login_submit_button),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                        }

                        // 3. New users block
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    focusManager.clearFocus()
                                    onNavigateRegisterFamilyOffice()
                                },
                                enabled = !loginState.isLoading,
                                shape = MaterialTheme.shapes.medium,
                                color = ObsidianPalette.CardSurface,
                                border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_register_fo_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.login_create_account_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = ObsidianPalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.login_create_account_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ObsidianPalette.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = ObsidianPalette.GoldSoft,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = stringResource(R.string.login_create_account_title),
                                                tint = ObsidianPalette.Gold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact secondary link for invite / access code
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        enabled = !loginState.isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onNavigateActivateInvite()
                                        }
                                    )
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("open_activate_invite_card"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = ObsidianPalette.Gold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.login_invite_link),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ObsidianPalette.TextSecondary
                                )
                            }

                            Text(
                                text = stringResource(R.string.login_legal_footer),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                ),
                                color = ObsidianPalette.TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .testTag("login_legal_footer")
                            )
                        }
                    }
                }
            }
        }

        ForgotPasswordBottomSheet(
            state = forgotPasswordState,
            onEmailChange = onForgotPasswordEmailChange,
            onSubmit = onSubmitForgotPassword,
            onDismiss = onDismissForgotPassword
        )
    }
}

@Composable
private fun CompactLoginHeader(
    serverConfig: ServerConfigUiState,
    onOpenServerConfig: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ObsidianPalette.Gold)
                )
                Text(
                    text = stringResource(R.string.login_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = ObsidianPalette.Gold
                )
            }

            if (!serverConfig.isConfigured) {
                Surface(
                    onClick = onOpenServerConfig,
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianPalette.GoldSoft,
                    border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("setup_server_prompt_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.server_config_title),
                            tint = ObsidianPalette.Gold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.server_status_not_configured),
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianPalette.Gold
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.login_title),
            style = MaterialTheme.typography.headlineLarge,
            color = ObsidianPalette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = ObsidianPalette.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForgotPasswordBottomSheet(
    state: ForgotPasswordFormState,
    onEmailChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!state.isOpen) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianPalette.CardSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.forgot_password_title),
                style = MaterialTheme.typography.headlineMedium,
                color = ObsidianPalette.TextPrimary
            )
            Text(
                text = stringResource(R.string.forgot_password_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ObsidianPalette.TextSecondary
            )

            HorizontalDivider(color = ObsidianPalette.BorderSubtle)

            InlineFeedbackBanner(message = state.errorMessage, isSuccess = false)
            InlineFeedbackBanner(message = state.successMessage, isSuccess = true)

            if (state.successMessage == null) {
                OutlinedTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    label = { Text(stringResource(R.string.login_email_label)) },
                    placeholder = { Text(stringResource(R.string.login_email_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            tint = ObsidianPalette.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    isError = state.emailError != null,
                    supportingText = state.emailError?.let { err ->
                        {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.Coral
                            )
                        }
                    },
                    singleLine = true,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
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
                        .testTag("forgot_password_email_input")
                )

                Button(
                    onClick = onSubmit,
                    enabled = !state.isLoading,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianPalette.Gold,
                        contentColor = ObsidianPalette.GoldInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("forgot_password_submit_button")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianPalette.GoldInk
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.forgot_password_submit),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianPalette.Gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("forgot_password_done_button")
                ) {
                    Text(
                        text = stringResource(R.string.forgot_password_back_to_login),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
