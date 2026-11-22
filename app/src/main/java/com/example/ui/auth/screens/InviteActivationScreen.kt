package com.example.ui.auth.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.InviteActivationFormState
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.AuthHeroScaffold
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.auth.components.PasswordInputField

@Composable
fun InviteActivationScreen(
    state: InviteActivationFormState,
    serverConfig: ServerConfigUiState,
    onUpdateForm: ((InviteActivationFormState) -> InviteActivationFormState) -> Unit,
    onCheckInvite: () -> Unit,
    onActivateInvite: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onBack: () -> Unit
) {
    AuthHeroScaffold(
        badge = stringResource(R.string.invite_badge),
        title = stringResource(R.string.invite_title),
        subtitle = stringResource(R.string.invite_subtitle),
        serverConfig = serverConfig,
        onOpenServerConfig = onOpenServerConfig,
        onBackClick = onBack
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InlineFeedbackBanner(message = state.errorMessage)

                OutlinedTextField(
                    value = state.rawTokenInput,
                    onValueChange = { v -> onUpdateForm { it.copy(rawTokenInput = v) } },
                    label = { Text(stringResource(R.string.invite_token_label)) },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_token_input")
                )

                OutlinedButton(
                    onClick = onCheckInvite,
                    enabled = !state.isCheckingPreview && !state.isActivating,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("invite_check_button")
                ) {
                    if (state.isCheckingPreview) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.invite_check_btn))
                    }
                }

                state.preview?.let { preview ->
                    val statusText = when {
                        preview.valid -> stringResource(R.string.invite_status_valid)
                        preview.expired -> stringResource(R.string.invite_status_expired)
                        preview.used -> stringResource(R.string.invite_status_used)
                        else -> stringResource(R.string.invite_status_invalid)
                    }
                    InlineFeedbackBanner(
                        message = buildString {
                            append(statusText)
                            val fullName = listOfNotNull(preview.firstName, preview.lastName)
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                            if (fullName.isNotBlank()) {
                                append(" • ")
                                append(fullName)
                            }
                            if (!preview.email.isNullOrBlank()) {
                                append(" (")
                                append(preview.email)
                                append(")")
                            }
                        },
                        isSuccess = preview.valid
                    )
                }

                if (state.preview == null || state.preview.valid) {
                    Spacer(modifier = Modifier.height(4.dp))

                    PasswordInputField(
                        value = state.password,
                        onValueChange = { v -> onUpdateForm { it.copy(password = v) } },
                        label = stringResource(R.string.reg_agent_password_label),
                        isVisible = state.isPasswordVisible,
                        onToggleVisibility = {
                            onUpdateForm { it.copy(isPasswordVisible = !it.isPasswordVisible) }
                        },
                        imeAction = ImeAction.Next,
                        testTag = "invite_password_input"
                    )

                    PasswordInputField(
                        value = state.confirmPassword,
                        onValueChange = { v -> onUpdateForm { it.copy(confirmPassword = v) } },
                        label = stringResource(R.string.reg_agent_password_confirm_label),
                        isVisible = state.isPasswordVisible,
                        onToggleVisibility = {
                            onUpdateForm { it.copy(isPasswordVisible = !it.isPasswordVisible) }
                        },
                        imeAction = ImeAction.Done,
                        testTag = "invite_confirm_password_input"
                    )

                    Button(
                        onClick = onActivateInvite,
                        enabled = !state.isActivating && !state.isCheckingPreview,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("invite_activate_button")
                    ) {
                        if (state.isActivating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.invite_activate_btn),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
