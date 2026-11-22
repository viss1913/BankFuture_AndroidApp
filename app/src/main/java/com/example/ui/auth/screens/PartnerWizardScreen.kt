package com.example.ui.auth.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AuthMeResponse
import com.example.ui.auth.PartnerWizardFormState
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.AuthHeroScaffold
import com.example.ui.auth.components.InlineFeedbackBanner

@Composable
fun PartnerWizardScreen(
    profile: AuthMeResponse,
    state: PartnerWizardFormState,
    serverConfig: ServerConfigUiState,
    canNavigateBack: Boolean,
    onUpdateForm: ((PartnerWizardFormState) -> PartnerWizardFormState) -> Unit,
    onSubmitSet: () -> Unit,
    onSubmitSkip: () -> Unit,
    onLogout: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val partnerLabel = profile.partnerAgentIdLabel ?: "Finam ID"

    AuthHeroScaffold(
        badge = stringResource(R.string.wizard_badge),
        title = stringResource(R.string.wizard_title),
        subtitle = stringResource(R.string.wizard_subtitle),
        serverConfig = serverConfig,
        onOpenServerConfig = onOpenServerConfig,
        onBackClick = if (canNavigateBack) onBack else null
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
                InlineFeedbackBanner(message = state.successMessage, isSuccess = true)

                Text(
                    text = "${profile.displayName} • ${profile.email.orEmpty()}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!profile.finamAgentRegistrationUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(profile.finamAgentRegistrationUrl)
                            )
                            context.startActivity(intent)
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("wizard_open_finam_reg_btn")
                    ) {
                        Text(stringResource(R.string.wizard_open_finam_reg))
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = state.partnerAgentId,
                    onValueChange = { v -> onUpdateForm { it.copy(partnerAgentId = v) } },
                    label = { Text(partnerLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_partner_id_input")
                )

                OutlinedTextField(
                    value = state.partnerRefUrl,
                    onValueChange = { v -> onUpdateForm { it.copy(partnerRefUrl = v) } },
                    label = { Text(stringResource(R.string.reg_agent_partner_url_label)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Link, contentDescription = null)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_partner_url_input")
                )

                Button(
                    onClick = onSubmitSet,
                    enabled = !state.isLoading,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("wizard_save_btn")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.wizard_save_btn),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (profile.parentAgentId != null) {
                    OutlinedButton(
                        onClick = onSubmitSkip,
                        enabled = !state.isLoading,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("wizard_skip_btn")
                    ) {
                        Text(stringResource(R.string.wizard_skip_btn))
                    }
                }

                if (!canNavigateBack) {
                    TextButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("wizard_logout_btn")
                    ) {
                        Text(stringResource(R.string.action_logout))
                    }
                }
            }
        }
    }
}
