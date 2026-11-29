package com.example.ui.onboarding.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.util.OnboardingFormatters
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun OnboardingStep3BudgetScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit,
    onSubmitNext: () -> Unit = {},
    scrollState: ScrollState? = null,
    scrollContentCoords: LayoutCoordinates? = null
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeVisible = imeBottomPx > 0
    val spouseFocusRequester = remember { FocusRequester() }

    var personalIncomeCardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var isPersonalIncomeFocused by remember { mutableStateOf(false) }
    var isSpouseIncomeFocused by remember { mutableStateOf(false) }
    var wasImeVisible by remember { mutableStateOf(false) }
    var scrollRequestToken by remember { mutableIntStateOf(0) }
    var scrollLockActive by remember { mutableStateOf(false) }

    LaunchedEffect(isImeVisible, isPersonalIncomeFocused, isSpouseIncomeFocused, state.hasSpouse) {
        if (isImeVisible && !wasImeVisible && state.hasSpouse && (isPersonalIncomeFocused || isSpouseIncomeFocused)) {
            scrollLockActive = true
            scrollRequestToken++
        }
        wasImeVisible = isImeVisible
    }

    LaunchedEffect(
        scrollRequestToken,
        scrollLockActive,
        imeBottomPx,
        scrollState?.maxValue,
        scrollContentCoords,
        personalIncomeCardCoords
    ) {
        if (!scrollLockActive || !state.hasSpouse) return@LaunchedEffect
        val activeScroll = scrollState ?: return@LaunchedEffect
        val topMarginPx = with(density) { 4.dp.toPx() }
        withFrameNanos { }
        delay(90L)
        val root = scrollContentCoords
        val cardCoords = personalIncomeCardCoords
        if (root != null && cardCoords != null && root.isAttached && cardCoords.isAttached) {
            val rawTargetY = root.localPositionOf(cardCoords, Offset.Zero).y
            val desiredScroll = (rawTargetY - topMarginPx).roundToInt().coerceIn(0, activeScroll.maxValue)
            if (kotlin.math.abs(activeScroll.value - desiredScroll) > 4) {
                activeScroll.animateScrollTo(
                    value = desiredScroll,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    LaunchedEffect(scrollRequestToken) {
        if (scrollRequestToken > 0) {
            delay(850L)
            scrollLockActive = false
        }
    }

    val partnerIncomeTitle = partnerIncomeCardTitle(state.gender)
    val athenaMessage = remember(
        state.firstName,
        state.lastName,
        state.currentAgentProfile?.displayName,
        state.isVoluntaryLaunch,
        state.gender,
        state.maritalStatus
    ) {
        AthenaScripts.messageForStep(state)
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
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Unified Athena Header Block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("athena_step3_header_block"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Доходы семьи",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step3_headline")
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

        // Card 1: Personal Monthly Income
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (state.showStep3IncomeError) TerracottaError.copy(alpha = 0.45f) else SubtleHairlineOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    personalIncomeCardCoords = coords
                }
                .animateContentSize(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
                .testTag("onboarding_personal_income_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Ваш доход",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground
                    )
                }

                OutlinedTextField(
                    value = state.avgMonthlyIncomeText,
                    onValueChange = { raw ->
                        val digits = raw.filter { c -> c.isDigit() }.take(10)
                        onUpdateForm {
                            it.copy(
                                avgMonthlyIncomeText = digits,
                                showStep3IncomeError = false,
                                errorMessage = null
                            )
                        }
                    },
                    placeholder = {
                        Text(
                            text = "Доход в месяц, ₽",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                            color = MutedSageOnSurfaceVariant.copy(alpha = 0.65f)
                        )
                    },
                    suffix = if (state.avgMonthlyIncomeText.isNotEmpty()) {
                        {
                            Text(
                                text = "₽",
                                style = MaterialTheme.typography.titleMedium,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                    } else {
                        null
                    },
                    isError = state.showStep3IncomeError,
                    visualTransformation = thousandMask,
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = CharcoalOnBackground
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = if (state.hasSpouse) ImeAction.Next else ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            if (state.hasSpouse) {
                                runCatching { spouseFocusRequester.requestFocus() }
                            }
                        },
                        onDone = {
                            focusManager.clearFocus()
                            if (state.isStep3Ready) {
                                onSubmitNext()
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            val newlyFocused = focusState.isFocused && !isPersonalIncomeFocused
                            isPersonalIncomeFocused = focusState.isFocused
                            if (newlyFocused && state.hasSpouse) {
                                scrollLockActive = true
                                scrollRequestToken++
                            }
                        }
                        .testTag("onboarding_income_input")
                )

                Text(
                    text = "Указывайте сумму на руки — после вычета налогов",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )

                AnimatedVisibility(
                    visible = state.showStep3IncomeError,
                    enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(140))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_income_error_hint"),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = TerracottaError,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "Укажите ежемесячный доход, чтобы мы могли собрать план",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            color = TerracottaError
                        )
                    }
                }

                AnimatedVisibility(
                    visible = state.avgMonthlyIncome > 0.0,
                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    AnnualIncomeHintPill(
                        monthlyIncome = state.avgMonthlyIncome,
                        modifier = Modifier.testTag("onboarding_income_annual_hint")
                    )
                }
            }
        }

        // Card 2: Partner Monthly Income (visible only when married or civil union)
        AnimatedVisibility(
            visible = state.hasSpouse,
            enter = fadeIn(tween(200)) + expandVertically(tween(200)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureCardSurface,
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
                    .testTag("onboarding_spouse_income_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PeopleOutline,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = partnerIncomeTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CharcoalOnBackground
                        )
                    }

                    OutlinedTextField(
                        value = state.spouseIncomeText,
                        onValueChange = { raw ->
                            val digits = raw.filter { c -> c.isDigit() }.take(10)
                            onUpdateForm {
                                it.copy(
                                    spouseIncomeText = digits,
                                    spouseEmploymentStatus = if ((digits.toDoubleOrNull() ?: 0.0) > 0.0) {
                                        "employed"
                                    } else {
                                        "not_employed"
                                    }
                                )
                            }
                        },
                        placeholder = {
                            Text(
                                text = "Доход в месяц, ₽",
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                color = MutedSageOnSurfaceVariant.copy(alpha = 0.65f)
                            )
                        },
                        suffix = if (state.spouseIncomeText.isNotEmpty()) {
                            {
                                Text(
                                    text = "₽",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MutedSageOnSurfaceVariant
                                )
                            }
                        } else {
                            null
                        },
                        visualTransformation = thousandMask,
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium,
                            color = CharcoalOnBackground
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                if (state.isStep3Ready) {
                                    onSubmitNext()
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(spouseFocusRequester)
                            .onFocusChanged { focusState ->
                                val newlyFocused = focusState.isFocused && !isSpouseIncomeFocused
                                isSpouseIncomeFocused = focusState.isFocused
                                if (newlyFocused && state.hasSpouse) {
                                    scrollLockActive = true
                                    scrollRequestToken++
                                }
                            }
                            .testTag("onboarding_spouse_income_input")
                    )

                    Text(
                        text = "На руки (после вычета налогов). Если сейчас дохода нет — оставьте поле пустым",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = MutedSageOnSurfaceVariant
                    )

                    AnimatedVisibility(
                        visible = state.spouseMonthlyIncome > 0.0,
                        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                    ) {
                        AnnualIncomeHintPill(
                            monthlyIncome = state.spouseMonthlyIncome,
                            modifier = Modifier.testTag("onboarding_spouse_income_annual_hint")
                        )
                    }
                }
            }
        }

        // Guaranteed scroll runway while IME is open or focusing so Personal & Partner cards sit cleanly at top
        if (state.hasSpouse && (isImeVisible || scrollLockActive)) {
            Spacer(modifier = Modifier.height(220.dp))
        }
    }
}

@Composable
private fun AnnualIncomeHintPill(
    monthlyIncome: Double,
    modifier: Modifier = Modifier
) {
    val annualText = OnboardingFormatters.formatRub(monthlyIncome * 12.0)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MintSageContainer.copy(alpha = 0.55f),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Это около $annualText в год",
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium
            ),
            color = EmeraldPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

fun partnerIncomeCardTitle(gender: String?): String = when (normalizeOnboardingGender(gender)) {
    "male" -> "Доход супруги"
    "female" -> "Доход супруга"
    else -> "Доход супруга или супруги"
}
