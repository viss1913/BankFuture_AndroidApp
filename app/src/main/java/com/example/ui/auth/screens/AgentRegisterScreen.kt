package com.example.ui.auth.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.AgentRegisterFormState
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.AuthHeroScaffold
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.auth.components.PasswordInputField
import com.example.ui.auth.components.ProjectKeyChipRow
import com.example.ui.auth.components.StepIndicatorBar

@Composable
fun AgentRegisterScreen(
    state: AgentRegisterFormState,
    serverConfig: ServerConfigUiState,
    onUpdateForm: ((AgentRegisterFormState) -> AgentRegisterFormState) -> Unit,
    onParsePartnerClick: () -> Unit,
    onSubmitStep1: () -> Unit,
    onSubmitStep2: () -> Unit,
    onBackToStep1: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onBack: () -> Unit
) {
    AuthHeroScaffold(
        badge = stringResource(R.string.reg_agent_badge),
        title = stringResource(R.string.reg_agent_title),
        subtitle = stringResource(R.string.reg_agent_subtitle),
        serverConfig = serverConfig,
        onOpenServerConfig = onOpenServerConfig,
        onBackClick = onBack
    ) {
        StepIndicatorBar(
            currentStep = state.step,
            step1Label = stringResource(R.string.reg_agent_step_1_label),
            step2Label = stringResource(R.string.reg_agent_step_2_label)
        )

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

                AnimatedContent(
                    targetState = state.step,
                    label = "agent_register_step"
                ) { step ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (step == 1) {
                            ProjectKeyChipRow(
                                projectKey = state.projectKey,
                                isEditable = state.isProjectKeyEditable,
                                onToggleEdit = {
                                    onUpdateForm { it.copy(isProjectKeyEditable = !it.isProjectKeyEditable) }
                                },
                                onProjectKeyChange = { v -> onUpdateForm { it.copy(projectKey = v) } },
                                textFieldTestTag = "agent_reg_project_key_input",
                                toggleTestTag = "agent_reg_project_key_toggle"
                            )

                            OutlinedTextField(
                                value = state.email,
                                onValueChange = { v -> onUpdateForm { it.copy(email = v) } },
                                label = { Text("${stringResource(R.string.login_email_label)} *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("agent_reg_email_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.lastName,
                                    onValueChange = { v -> onUpdateForm { it.copy(lastName = v) } },
                                    label = { Text(stringResource(R.string.reg_agent_last_name_label)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("agent_reg_last_name_input")
                                )
                                OutlinedTextField(
                                    value = state.firstName,
                                    onValueChange = { v -> onUpdateForm { it.copy(firstName = v) } },
                                    label = { Text(stringResource(R.string.reg_agent_first_name_label)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("agent_reg_first_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = state.phone,
                                onValueChange = { v -> onUpdateForm { it.copy(phone = v) } },
                                label = { Text(stringResource(R.string.reg_agent_phone_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Next
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("agent_reg_phone_input")
                            )

                            Surface(
                                onClick = {
                                    onUpdateForm {
                                        it.copy(isPartnerSectionExpanded = !it.isPartnerSectionExpanded)
                                    }
                                },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("agent_reg_partner_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.reg_agent_partner_section),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (state.isPartnerSectionExpanded) {
                                            Icons.Default.ExpandLess
                                        } else {
                                            Icons.Default.ExpandMore
                                        },
                                        contentDescription = null
                                    )
                                }
                            }

                            AnimatedVisibility(visible = state.isPartnerSectionExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedTextField(
                                        value = state.partnerAgentId,
                                        onValueChange = { v -> onUpdateForm { it.copy(partnerAgentId = v) } },
                                        label = { Text(stringResource(R.string.reg_agent_partner_id_label)) },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("agent_reg_partner_id_input")
                                    )

                                    OutlinedTextField(
                                        value = state.partnerRefUrl,
                                        onValueChange = { v -> onUpdateForm { it.copy(partnerRefUrl = v) } },
                                        label = { Text(stringResource(R.string.reg_agent_partner_url_label)) },
                                        leadingIcon = {
                                            Icon(imageVector = Icons.Outlined.Link, contentDescription = null)
                                        },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("agent_reg_partner_url_input")
                                    )

                                    OutlinedButton(
                                        onClick = onParsePartnerClick,
                                        enabled = !state.isParsingPartner,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("agent_reg_parse_partner_btn")
                                    ) {
                                        if (state.isParsingPartner) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(stringResource(R.string.reg_agent_parse_partner_btn))
                                        }
                                    }

                                    InlineFeedbackBanner(
                                        message = state.parsedPartnerInfo,
                                        isSuccess = true
                                    )

                                    OutlinedTextField(
                                        value = state.refCode,
                                        onValueChange = { v -> onUpdateForm { it.copy(refCode = v) } },
                                        label = { Text(stringResource(R.string.reg_agent_ref_label)) },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("agent_reg_ref_input")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Button(
                                onClick = onSubmitStep1,
                                enabled = !state.isLoading,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("agent_reg_step1_submit_btn")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.reg_agent_send_code_btn),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        } else {
                            InlineFeedbackBanner(
                                message = stringResource(
                                    R.string.reg_agent_code_sent_banner,
                                    state.email,
                                    state.expiresInMinutes ?: 10
                                ),
                                isSuccess = true
                            )

                            OutlinedTextField(
                                value = state.otpCode,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(6)
                                    onUpdateForm { it.copy(otpCode = digits) }
                                },
                                label = { Text(stringResource(R.string.reg_agent_otp_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.NumberPassword,
                                    imeAction = ImeAction.Next
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("agent_reg_otp_input")
                            )

                            PasswordInputField(
                                value = state.password,
                                onValueChange = { v -> onUpdateForm { it.copy(password = v) } },
                                label = stringResource(R.string.reg_agent_password_label),
                                isVisible = state.isPasswordVisible,
                                onToggleVisibility = {
                                    onUpdateForm { it.copy(isPasswordVisible = !it.isPasswordVisible) }
                                },
                                imeAction = ImeAction.Next,
                                testTag = "agent_reg_password_input"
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
                                testTag = "agent_reg_confirm_password_input"
                            )

                            Button(
                                onClick = onSubmitStep2,
                                enabled = !state.isLoading,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("agent_reg_step2_submit_btn")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.reg_agent_finish_btn),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            TextButton(
                                onClick = onBackToStep1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("agent_reg_back_step1_btn")
                            ) {
                                Text(stringResource(R.string.reg_agent_change_email_btn))
                            }
                        }
                    }
                }
            }
        }
    }
}
