package com.example.ui.onboarding.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.Male
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaChoreographyState
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaStepUiReveal
import com.example.ui.onboarding.components.AthenaThinkingLoader
import com.example.ui.onboarding.components.DateDotsVisualTransformation
import com.example.ui.onboarding.components.defaultThinkingPhraseForStep
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialChoicePill
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InputUnfocusedOutline
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.util.BirthDateValidation
import com.example.util.OnboardingFormatters
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingStep1IntroScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit,
    onBirthDateInputChange: (String) -> Unit,
    onSubmitNext: () -> Unit = {},
    questionToCardSpacing: Dp = 32.dp,
    choreography: AthenaChoreographyState? = null
) {
    val showNameInputs = state.isVoluntaryLaunch || state.knowledgeStatus?.hasName != true
    val showGenderSelector = state.isVoluntaryLaunch || state.knowledgeStatus?.hasGender != true
    val showBirthDateSection = state.isVoluntaryLaunch || state.knowledgeStatus?.hasBirthDate != true

    val dateMask = remember { DateDotsVisualTransformation() }
    val rawBirthDigits = state.birthDateInput.filter { it.isDigit() }.take(8)
    val validation = state.birthDateValidation
    val isBirthDateError = validation is BirthDateValidation.Error
    val focusManager = LocalFocusManager.current

    var showDatePicker by remember { mutableStateOf(false) }

    val greetingFirstName = state.greetingFirstName
    val questionHeadline = when {
        showNameInputs -> "Здравствуйте! Давайте познакомимся"
        !greetingFirstName.isNullOrBlank() -> "Здравствуйте, $greetingFirstName!\nКогда вы родились?"
        else -> "Здравствуйте!\nКогда вы родились?"
    }
    val questionSubtitle = if (showNameInputs) {
        "Подскажите ваше имя, пол и дату рождения — это поможет рассчитать горизонт накоплений и подобрать стратегию для вашей семьи."
    } else {
        "Это поможет рассчитать горизонт накоплений, пенсионные цели и подобрать комфортную стратегию для вашей семьи."
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = PureCardSurface,
        unfocusedContainerColor = PureCardSurface,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = InputUnfocusedOutline,
        errorBorderColor = TerracottaError,
        errorContainerColor = PureCardSurface
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(questionToCardSpacing)
    ) {
        val isThinking = choreography?.isThinking == true
        val isTyping = choreography?.isTyping == true
        val displayedSubtitle = choreography?.displayedText ?: questionSubtitle

        // Unified Athena question block (badge + H1 + thinking/streaming subtitle)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 40.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    choreography?.skipToReady()
                }
                .testTag("athena_step1_question_block"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AthenaLeafSeal(size = 24.dp)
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
                        text = if (isThinking) "ДУМАЕТ" else "ФИНАНСОВЫЙ СОВЕТНИК",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp
                        ),
                        color = if (isThinking) BrassSecondary else MutedSageOnSurfaceVariant
                    )
                }
            }

            Text(
                text = questionHeadline,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step1_headline")
            )

            AnimatedContent(
                targetState = isThinking,
                transitionSpec = {
                    fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(160))
                },
                label = "athena_step1_thinking"
            ) { thinking ->
                if (thinking) {
                    AthenaThinkingLoader(label = defaultThinkingPhraseForStep(1))
                } else {
                    Text(
                        text = if (isTyping) "$displayedSubtitle▍" else displayedSubtitle,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        color = CharcoalOnBackground.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // Central accent input card — reveals smoothly after Athena finishes streaming
        AthenaStepUiReveal(visible = choreography?.isUiVisible ?: true) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (isBirthDateError) TerracottaError.copy(alpha = 0.35f) else SubtleHairlineOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_step1_input_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showNameInputs) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.firstName,
                            onValueChange = { v -> onUpdateForm { it.copy(firstName = v) } },
                            placeholder = {
                                Text(
                                    text = "Имя",
                                    color = MutedSageOnSurfaceVariant.copy(alpha = 0.65f)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_first_name_input")
                        )
                        OutlinedTextField(
                            value = state.lastName,
                            onValueChange = { v -> onUpdateForm { it.copy(lastName = v) } },
                            placeholder = {
                                Text(
                                    text = "Фамилия",
                                    color = MutedSageOnSurfaceVariant.copy(alpha = 0.65f)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_last_name_input")
                        )
                    }
                }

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
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = rawBirthDigits,
                            onValueChange = { raw ->
                                onBirthDateInputChange(raw.filter { it.isDigit() }.take(8))
                            },
                            placeholder = {
                                Text(
                                    text = "ДД.ММ.ГГГГ (например, 14.05.1988)",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                    color = MutedSageOnSurfaceVariant.copy(alpha = 0.58f)
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        showDatePicker = true
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("onboarding_birthdate_picker_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = "Выбрать дату в календаре",
                                        tint = if (isBirthDateError) TerracottaError else EmeraldPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            isError = isBirthDateError,
                            visualTransformation = dateMask,
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium,
                                color = CharcoalOnBackground,
                                letterSpacing = 0.6.sp
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (state.isStep1Ready) {
                                        onSubmitNext()
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_birthdate_input")
                        )

                        // Smooth dynamic Athena response OR calm validation message
                        AnimatedContent(
                            targetState = validation,
                            transitionSpec = {
                                fadeIn() togetherWith fadeOut()
                            },
                            label = "birthdate_dynamic_feedback"
                        ) { currentValidation ->
                            when (currentValidation) {
                                is BirthDateValidation.Valid -> {
                                    val ageText = OnboardingFormatters.formatAgeYears(currentValidation.age)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MintSageContainer.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_birthdate_age_feedback")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldPrimary,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(18.dp)
                                            )
                                            Text(
                                                text = "Вам $ageText — отличный горизонт для долгосрочных целей и капитала.",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 14.sp,
                                                    lineHeight = 20.sp
                                                ),
                                                color = EmeraldPrimary
                                            )
                                        }
                                    }
                                }
                                is BirthDateValidation.Error -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                            .testTag("onboarding_birthdate_error_feedback"),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = TerracottaError,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(17.dp)
                                        )
                                        Text(
                                            text = currentValidation.message,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp
                                            ),
                                            color = TerracottaError
                                        )
                                    }
                                }
                                BirthDateValidation.Empty,
                                BirthDateValidation.Incomplete -> {
                                    Spacer(modifier = Modifier.height(0.dp))
                                }
                            }
                        }
                    }
                } else {
                    Row(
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
                            state.age?.let { OnboardingFormatters.formatAgeYears(it) }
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
    }

    if (showDatePicker) {
        val nowCal = remember { Calendar.getInstance(TimeZone.getTimeZone("UTC")) }
        val maxYear = nowCal.get(Calendar.YEAR) - 18
        val minYear = nowCal.get(Calendar.YEAR) - 100
        val maxBirthMillis = remember(maxYear) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(maxYear, nowCal.get(Calendar.MONTH), nowCal.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        }
        val minBirthMillis = remember(minYear) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(minYear, Calendar.JANUARY, 1)
            }.timeInMillis
        }
        val defaultInitialMillis = remember(state.birthDateIso, maxYear) {
            state.birthDateIso?.let { OnboardingFormatters.isoToUtcMillis(it) }
                ?: Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    clear()
                    set(1988, Calendar.MAY, 14)
                }.timeInMillis
        }

        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = defaultInitialMillis.coerceIn(minBirthMillis, maxBirthMillis),
            yearRange = minYear..maxYear,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis in minBirthMillis..maxBirthMillis
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year in minYear..maxYear
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onBirthDateInputChange(OnboardingFormatters.utcMillisToDisplayDigits(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Выбрать", color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Отмена", color = MutedSageOnSurfaceVariant)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = PureCardSurface)
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = PureCardSurface,
                    selectedDayContainerColor = EmeraldPrimary,
                    todayDateBorderColor = EmeraldPrimary
                )
            )
        }
    }
}
