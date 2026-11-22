package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.Male
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.DateDotsVisualTransformation
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialChoicePill
import com.example.ui.theme.EditorialSectionLabel
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant

@Composable
fun OnboardingStep1IntroScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit,
    onBirthDateInputChange: (String) -> Unit
) {
    val showNameInputs = state.isVoluntaryLaunch || state.knowledgeStatus?.hasName != true
    val showGenderSelector = state.isVoluntaryLaunch || state.knowledgeStatus?.hasGender != true
    val showBirthDateSection = state.isVoluntaryLaunch || state.knowledgeStatus?.hasBirthDate != true
    val dateMask = remember { DateDotsVisualTransformation() }
    val rawBirthDigits = state.birthDateInput.filter { it.isDigit() }.take(8)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = PureCardSurface.copy(alpha = 0.92f),
        unfocusedContainerColor = PureCardSurface.copy(alpha = 0.78f),
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = SubtleHairlineOutline
    )

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (showNameInputs) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialSectionLabel(text = "Как к вам обращаться")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.firstName,
                        onValueChange = { v -> onUpdateForm { it.copy(firstName = v) } },
                        label = { Text("Имя *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_first_name_input")
                    )
                    OutlinedTextField(
                        value = state.lastName,
                        onValueChange = { v -> onUpdateForm { it.copy(lastName = v) } },
                        label = { Text("Фамилия *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_last_name_input")
                    )
                }
            }
        }

        if (showGenderSelector || showBirthDateSection) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EditorialSectionLabel(
                    text = when {
                        showGenderSelector && showBirthDateSection -> "Пол и дата рождения"
                        showGenderSelector -> "Ваш пол"
                        else -> "Дата рождения"
                    }
                )

                if (showGenderSelector) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EditorialChoicePill(
                            selected = state.gender == "male",
                            label = "Мужчина",
                            icon = Icons.Outlined.Male,
                            onClick = { onUpdateForm { it.copy(gender = "male") } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_gender_male")
                        )
                        EditorialChoicePill(
                            selected = state.gender == "female",
                            label = "Женщина",
                            icon = Icons.Outlined.Female,
                            onClick = { onUpdateForm { it.copy(gender = "female") } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_gender_female")
                        )
                    }
                }

                if (showBirthDateSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Дата рождения",
                                style = MaterialTheme.typography.bodyLarge,
                                color = CharcoalOnBackground
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (state.age != null) {
                                    MintSageContainer
                                } else {
                                    WarmStoneSurfaceVariant
                                }
                            ) {
                                Text(
                                    text = state.age?.let { "$it лет" } ?: "Не указан",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (state.age != null) {
                                        EmeraldPrimary
                                    } else {
                                        MutedSageOnSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = SubtleHairlineOutline)

                        OutlinedTextField(
                            value = rawBirthDigits,
                            onValueChange = { raw ->
                                onBirthDateInputChange(raw.filter { it.isDigit() }.take(8))
                            },
                            label = { Text("ДД.ММ.ГГГГ *") },
                            placeholder = { Text("15.06.1988") },
                            visualTransformation = dateMask,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_birthdate_input")
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureCardSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    val genderLabel = when (state.gender) {
                        "male" -> "Мужчина"
                        "female" -> "Женщина"
                        else -> null
                    }
                    val summaryText = listOfNotNull(
                        "${state.firstName} ${state.lastName}".trim().takeIf { it.isNotBlank() },
                        genderLabel,
                        state.age?.let { "$it лет" }
                    ).joinToString(" • ")
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.titleSmall,
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}
