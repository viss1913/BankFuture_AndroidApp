package com.example.ui.onboarding.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.DraftChild
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaScripts
import com.example.ui.onboarding.components.DateDotsVisualTransformation
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InputUnfocusedOutline
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.util.BirthDateValidation
import com.example.util.OnboardingFormatters
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingStep2FamilyScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit,
    onAddChild: () -> Unit,
    onUpdateChild: (Long, (DraftChild) -> DraftChild) -> Unit,
    onChildBirthDateChange: (Long, String) -> Unit,
    onRemoveChild: (Long) -> Unit,
    scrollState: ScrollState? = null,
    scrollContentCoords: LayoutCoordinates? = null
) {
    val maritalOptions = remember { maritalOptionsForGender(null) }
    val dateMask = remember { DateDotsVisualTransformation() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeVisible = imeBottomPx > 0

    var pickerChildId by remember { mutableStateOf<Long?>(null) }
    var expectNewChildFocus by remember { mutableStateOf(false) }
    var pendingFocusChildId by remember { mutableStateOf<Long?>(null) }
    var activeScrollTargetChildId by remember { mutableStateOf<Long?>(null) }
    var scrollRequestToken by remember { mutableIntStateOf(0) }
    var childrenCardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val childCardCoordsMap = remember { mutableStateMapOf<Long, LayoutCoordinates>() }

    val handleAddChildClick = {
        expectNewChildFocus = true
        scrollRequestToken++
        onAddChild()
    }

    LaunchedEffect(state.children.size, expectNewChildFocus) {
        if (expectNewChildFocus && state.children.isNotEmpty()) {
            val newestId = state.children.last().id
            pendingFocusChildId = newestId
            activeScrollTargetChildId = newestId
            scrollRequestToken++
            expectNewChildFocus = false
        }
    }

    // Re-settle scroll whenever a new child is added OR IME height / maxValue grows while docking
    LaunchedEffect(
        scrollRequestToken,
        activeScrollTargetChildId,
        imeBottomPx,
        scrollState?.maxValue,
        scrollContentCoords,
        childrenCardCoords
    ) {
        val targetId = activeScrollTargetChildId ?: return@LaunchedEffect
        val activeScroll = scrollState ?: return@LaunchedEffect
        val topMarginPx = with(density) { 4.dp.toPx() }
        withFrameNanos { }
        // Let BasicTextField's internal BringIntoView finish first so our top-dock scroll wins cleanly
        delay(100L)
        val root = scrollContentCoords
        val isFirstChild = state.children.size <= 1
        val targetCoords = if (isFirstChild) {
            childrenCardCoords
        } else {
            childCardCoordsMap[targetId] ?: childrenCardCoords
        }
        if (root != null && targetCoords != null && root.isAttached && targetCoords.isAttached) {
            val rawTargetY = root.localPositionOf(targetCoords, Offset.Zero).y
            val desiredScroll = (rawTargetY - topMarginPx).roundToInt().coerceIn(0, activeScroll.maxValue)
            if (kotlin.math.abs(activeScroll.value - desiredScroll) > 4) {
                activeScroll.animateScrollTo(
                    value = desiredScroll,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    // Release scroll-docking lock after IME animation settles so user can freely scroll anywhere
    LaunchedEffect(scrollRequestToken) {
        if (scrollRequestToken > 0) {
            delay(850L)
            activeScrollTargetChildId = null
        }
    }

    val athenaMessage = remember(state.firstName, state.lastName, state.currentAgentProfile?.displayName, state.isVoluntaryLaunch) {
        AthenaScripts.messageForStep(state)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Unified Athena header block (Title + badge + concise 1-2 line guidance)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("athena_step2_header_block"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Семья и дети",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step2_headline")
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

        // Card 1: Inclusive gender-neutral marital status selector
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_marital_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Семейное положение",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    maritalOptions.forEach { (code, label) ->
                        FamilyChoiceChip(
                            selected = state.maritalStatus == code,
                            label = label,
                            onClick = { onUpdateForm { it.copy(maritalStatus = code, errorMessage = null) } },
                            modifier = Modifier.testTag("marital_option_$code")
                        )
                    }
                }
            }
        }

        // Card 2: Children section (clean empty state + smooth animated child mini-cards)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    childrenCardCoords = coords
                }
                .animateContentSize(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
                .testTag("onboarding_children_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChildCare,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Дети",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground
                    )
                }

                if (state.children.isEmpty()) {
                    Text(
                        text = "Если есть дети — укажите возраст, чтобы учесть вычеты и цели на будущее",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = MutedSageOnSurfaceVariant
                    )

                    AddChildFullWidthButton(
                        label = "Добавить ребёнка",
                        onClick = handleAddChildClick,
                        modifier = Modifier.testTag("onboarding_add_child_btn")
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.children.forEachIndexed { index, child ->
                            key(child.id) {
                                ChildDraftMiniCard(
                                    index = index,
                                    child = child,
                                    dateMask = dateMask,
                                    shouldAutoFocusName = pendingFocusChildId == child.id,
                                    onAutoFocusConsumed = {
                                        if (pendingFocusChildId == child.id) {
                                            pendingFocusChildId = null
                                        }
                                    },
                                    onShowKeyboard = { keyboardController?.show() },
                                    onFieldFocused = {
                                        activeScrollTargetChildId = child.id
                                        scrollRequestToken++
                                    },
                                    onCardMeasured = { cardCoords ->
                                        childCardCoordsMap[child.id] = cardCoords
                                    },
                                    onNameChange = { name ->
                                        onUpdateChild(child.id) { it.copy(name = name) }
                                    },
                                    onBirthDateChange = { digits ->
                                        onChildBirthDateChange(child.id, digits)
                                    },
                                    onOpenCalendar = {
                                        focusManager.clearFocus()
                                        pickerChildId = child.id
                                    },
                                    onRemove = {
                                        childCardCoordsMap.remove(child.id)
                                        onRemoveChild(child.id)
                                    }
                                )
                            }
                        }
                    }

                    AddChildFullWidthButton(
                        label = "Добавить ещё ребёнка",
                        onClick = handleAddChildClick,
                        modifier = Modifier.testTag("onboarding_add_child_btn")
                    )
                }
            }
        }

        // Guaranteed scroll runway while adding/editing children so the Children card can scroll all the way to the top
        if (state.children.isNotEmpty() && (isImeVisible || activeScrollTargetChildId != null)) {
            Spacer(modifier = Modifier.height(260.dp))
        }
    }

    val activePickerChild = state.children.firstOrNull { it.id == pickerChildId }
    if (activePickerChild != null) {
        ChildBirthDatePickerDialog(
            initialIso = activePickerChild.birthDateIso,
            onDismiss = { pickerChildId = null },
            onDateSelected = { digits ->
                onChildBirthDateChange(activePickerChild.id, digits)
                pickerChildId = null
            }
        )
    }
}

@Composable
private fun FamilyChoiceChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else PureCardSurface,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "family_chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) IvoryOnPrimary else CharcoalOnBackground,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "family_chip_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else InputUnfocusedOutline,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "family_chip_border"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AddChildFullWidthButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AlabasterBackground.copy(alpha = 0.6f),
            contentColor = EmeraldPrimary
        ),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ChildDraftMiniCard(
    index: Int,
    child: DraftChild,
    dateMask: DateDotsVisualTransformation,
    shouldAutoFocusName: Boolean,
    onAutoFocusConsumed: () -> Unit,
    onShowKeyboard: () -> Unit,
    onFieldFocused: () -> Unit,
    onCardMeasured: (LayoutCoordinates) -> Unit,
    onNameChange: (String) -> Unit,
    onBirthDateChange: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onRemove: () -> Unit
) {
    val nameFocusRequester = remember { FocusRequester() }
    LaunchedEffect(shouldAutoFocusName) {
        if (shouldAutoFocusName) {
            withFrameNanos { }
            runCatching { nameFocusRequester.requestFocus() }
            onShowKeyboard()
            onAutoFocusConsumed()
        }
    }

    val rawDigits = child.birthDateInput.filter { it.isDigit() }.take(8)
    val validation = remember(child.birthDateInput, child.birthDateIso) {
        OnboardingFormatters.validateChildBirthDate(
            child.birthDateInput.ifBlank { child.birthDateIso.orEmpty() }
        )
    }
    val validAge = (validation as? BirthDateValidation.Valid)?.age
    val isFieldError = child.showBirthDateError || validation is BirthDateValidation.Error
    val inlineErrorMessage = when {
        child.showBirthDateError -> OnboardingFormatters.CHILD_BIRTHDATE_ERROR_REQUIRED
        validation is BirthDateValidation.Error -> validation.message
        else -> null
    }

    val childDisplayTitle = buildString {
        val trimmedName = OnboardingFormatters.capitalizeFirstLetter(child.name.trim())
        append(if (trimmedName.isNotEmpty()) trimmedName else "Ребёнок ${index + 1}")
        if (validAge != null) {
            append(" · ")
            append(OnboardingFormatters.formatChildAgeBadge(validAge))
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = PureCardSurface,
        unfocusedContainerColor = PureCardSurface,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = InputUnfocusedOutline,
        errorBorderColor = TerracottaError,
        errorContainerColor = PureCardSurface
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AlabasterBackground.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isFieldError) TerracottaError.copy(alpha = 0.45f) else SubtleHairlineOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onCardMeasured(coords)
            }
            .animateContentSize(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
            .testTag("onboarding_child_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = childDisplayTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    ),
                    color = EmeraldPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_remove_child_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Удалить ребёнка",
                        tint = MutedSageOnSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = child.name,
                    onValueChange = { raw ->
                        onNameChange(OnboardingFormatters.capitalizeFirstLetter(raw))
                    },
                    placeholder = {
                        Text(
                            text = "Имя (необязательно)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSageOnSurfaceVariant.copy(alpha = 0.72f)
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
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) onFieldFocused()
                        }
                        .testTag("onboarding_child_name_$index")
                )

                OutlinedTextField(
                    value = rawDigits,
                    onValueChange = { raw ->
                        onBirthDateChange(raw.filter { it.isDigit() }.take(8))
                    },
                    placeholder = {
                        Text(
                            text = "Дата рождения (ДД.ММ.ГГГГ)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSageOnSurfaceVariant.copy(alpha = 0.72f)
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = onOpenCalendar,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_child_calendar_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Выбрать дату рождения в календаре",
                                tint = if (isFieldError) TerracottaError else EmeraldPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    },
                    isError = isFieldError,
                    visualTransformation = dateMask,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) onFieldFocused()
                        }
                        .testTag("onboarding_child_birthdate_$index")
                )

                // Smooth Athena age reaction OR inline validation hint
                AnimatedContent(
                    targetState = Pair(validAge, inlineErrorMessage),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(150))
                    },
                    label = "child_athena_reaction_$index"
                ) { (age, errorText) ->
                    when {
                        errorText != null -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                                    .testTag("onboarding_child_error_$index"),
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
                                    text = errorText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = TerracottaError
                                )
                            }
                        }
                        age != null -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MintSageContainer.copy(alpha = 0.58f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_child_reaction_$index")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AthenaLeafSeal(
                                        size = 18.dp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Text(
                                        text = OnboardingFormatters.childAthenaReaction(age),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp
                                        ),
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }
                        else -> {
                            Spacer(modifier = Modifier.height(0.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChildBirthDatePickerDialog(
    initialIso: String?,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    val nowCal = remember { Calendar.getInstance(TimeZone.getTimeZone("UTC")) }
    val maxYear = nowCal.get(Calendar.YEAR)
    val minYear = (maxYear - 40).coerceAtLeast(1950)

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
    val defaultInitialMillis = remember(initialIso, maxYear) {
        initialIso?.let { OnboardingFormatters.isoToUtcMillis(it) }
            ?: Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set((maxYear - 7).coerceIn(minYear, maxYear), Calendar.JUNE, 1)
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
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onDateSelected(OnboardingFormatters.utcMillisToDisplayDigits(millis))
                    } ?: onDismiss()
                }
            ) {
                Text("Выбрать", color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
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

fun normalizeOnboardingGender(gender: String?): String? {
    val normalized = gender?.trim()?.lowercase() ?: return null
    return when {
        normalized == "male" || normalized == "m" || normalized.startsWith("муж") -> "male"
        normalized == "female" || normalized == "f" || normalized.startsWith("жен") -> "female"
        else -> null
    }
}

fun maritalOptionsForGender(@Suppress("UNUSED_PARAMETER") gender: String?): List<Pair<String, String>> {
    return listOf(
        "married" to "В браке",
        "single" to "Не в браке",
        "civil_union" to "Гражданский брак",
        "divorced" to "В разводе"
    )
}
