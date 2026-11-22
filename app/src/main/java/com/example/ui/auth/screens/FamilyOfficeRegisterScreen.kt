package com.example.ui.auth.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.FamilyOfficeFormState
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.AuthHeroScaffold
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.auth.components.PasswordInputField
import com.example.ui.auth.components.ProjectKeyChipRow
import com.example.ui.auth.components.StepIndicatorBar

@Composable
fun FamilyOfficeRegisterScreen(
    state: FamilyOfficeFormState,
    serverConfig: ServerConfigUiState,
    onUpdateForm: ((FamilyOfficeFormState) -> FamilyOfficeFormState) -> Unit,
    onSubmitStep1: () -> Unit,
    onSubmitStep2: () -> Unit,
    onBackToStep1: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onBack: () -> Unit
) {
    AuthHeroScaffold(
        badge = stringResource(R.string.reg_fo_badge),
        title = stringResource(R.string.reg_fo_title),
        subtitle = stringResource(R.string.reg_fo_subtitle),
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
                    label = "fo_register_step"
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
                                textFieldTestTag = "fo_reg_project_key_input",
                                toggleTestTag = "fo_reg_project_key_toggle"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.lastName,
                                    onValueChange = { v -> onUpdateForm { it.copy(lastName = v) } },
                                    label = { Text("${stringResource(R.string.reg_agent_last_name_label)} *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fo_reg_last_name_input")
                                )
                                OutlinedTextField(
                                    value = state.firstName,
                                    onValueChange = { v -> onUpdateForm { it.copy(firstName = v) } },
                                    label = { Text("${stringResource(R.string.reg_agent_first_name_label)} *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fo_reg_first_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = state.middleName,
                                onValueChange = { v -> onUpdateForm { it.copy(middleName = v) } },
                                label = { Text(stringResource(R.string.reg_fo_middle_name_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fo_reg_middle_name_input")
                            )

                            OutlinedTextField(
                                value = state.phone,
                                onValueChange = { v -> onUpdateForm { it.copy(phone = v) } },
                                label = { Text("${stringResource(R.string.reg_agent_phone_label)} *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Next
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fo_reg_phone_input")
                            )

                            OutlinedTextField(
                                value = state.email,
                                onValueChange = { v -> onUpdateForm { it.copy(email = v) } },
                                label = { Text("${stringResource(R.string.login_email_label)} *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fo_reg_email_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.reg_fo_gender_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilterChip(
                                        selected = state.gender == "male",
                                        onClick = { onUpdateForm { it.copy(gender = "male") } },
                                        label = { Text(stringResource(R.string.gender_male)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("fo_gender_male_chip")
                                    )
                                    FilterChip(
                                        selected = state.gender == "female",
                                        onClick = { onUpdateForm { it.copy(gender = "female") } },
                                        label = { Text(stringResource(R.string.gender_female)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("fo_gender_female_chip")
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
                                    .testTag("fo_reg_step1_submit_btn")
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
                                    .testTag("fo_reg_otp_input")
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
                                testTag = "fo_reg_password_input"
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
                                testTag = "fo_reg_confirm_password_input"
                            )

                            Button(
                                onClick = onSubmitStep2,
                                enabled = !state.isLoading,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("fo_reg_step2_submit_btn")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.reg_fo_finish_btn),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            TextButton(
                                onClick = onBackToStep1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("fo_reg_back_step1_btn")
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
