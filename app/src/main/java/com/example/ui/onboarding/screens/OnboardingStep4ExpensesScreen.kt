package com.example.ui.onboarding.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun OnboardingStep4ExpensesScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit,
    scrollState: ScrollState? = null,
    scrollContentCoords: LayoutCoordinates? = null
) {
    val hasChildren = state.children.isNotEmpty()
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeVisible = imeBottomPx > 0

    val rowCoordsMap = remember { mutableStateMapOf<String, LayoutCoordinates>() }
    var focusedFieldKey by remember { mutableStateOf<String?>(null) }
    var wasImeVisible by remember { mutableStateOf(false) }
    var scrollRequestToken by remember { mutableIntStateOf(0) }
    var scrollLockActive by remember { mutableStateOf(false) }

    val triggerScrollToField: (String) -> Unit = { key ->
        focusedFieldKey = key
        scrollLockActive = true
        scrollRequestToken++
    }

    LaunchedEffect(isImeVisible) {
        if (isImeVisible && !wasImeVisible && focusedFieldKey != null) {
            scrollLockActive = true
            scrollRequestToken++
        }
        wasImeVisible = isImeVisible
    }

    LaunchedEffect(
        scrollRequestToken,
        scrollLockActive,
        focusedFieldKey,
        imeBottomPx,
        scrollState?.maxValue,
        scrollContentCoords
    ) {
        val activeKey = focusedFieldKey ?: return@LaunchedEffect
        if (!scrollLockActive) return@LaunchedEffect
        val activeScroll = scrollState ?: return@LaunchedEffect
        val topMarginPx = with(density) { 12.dp.toPx() }
        withFrameNanos { }
        delay(85L)
        val root = scrollContentCoords
        val rowCoords = rowCoordsMap[activeKey]
        if (root != null && rowCoords != null && root.isAttached && rowCoords.isAttached) {
            val rawTargetY = root.localPositionOf(rowCoords, Offset.Zero).y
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
            delay(750L)
            scrollLockActive = false
        }
    }

    val athenaMessage = remember(
        state.firstName,
        state.lastName,
        state.currentAgentProfile?.displayName,
        state.isVoluntaryLaunch
    ) {
        AthenaScripts.messageForStep(state)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Unified Athena Header Block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("athena_step4_header_block"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Расходы семьи",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step4_headline")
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

        // Monthly Expenses Card (strict category order; hide "Обучение детей" when 0 children)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_expenses_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Расходы семьи в месяц",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = CharcoalOnBackground
                )

                ExpenseCategoryRow(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Кредиты",
                    value = state.expenseCreditsText,
                    onValueChange = { digits -> onUpdateForm { it.copy(expenseCreditsText = digits) } },
                    onFocused = { triggerScrollToField("credits") },
                    onRowPositioned = { coords -> rowCoordsMap["credits"] = coords },
                    testTag = "onboarding_expense_credits_input"
                )

                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                ExpenseCategoryRow(
                    icon = Icons.Outlined.Home,
                    title = "Ипотека",
                    value = state.expenseMortgageText,
                    onValueChange = { digits -> onUpdateForm { it.copy(expenseMortgageText = digits) } },
                    onFocused = { triggerScrollToField("mortgage") },
                    onRowPositioned = { coords -> rowCoordsMap["mortgage"] = coords },
                    testTag = "onboarding_expense_mortgage_input"
                )

                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                ExpenseCategoryRow(
                    icon = Icons.Outlined.Apartment,
                    title = "Аренда жилья",
                    value = state.expenseRentText,
                    onValueChange = { digits -> onUpdateForm { it.copy(expenseRentText = digits) } },
                    onFocused = { triggerScrollToField("rent") },
                    onRowPositioned = { coords -> rowCoordsMap["rent"] = coords },
                    testTag = "onboarding_expense_rent_input"
                )

                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                ExpenseCategoryRow(
                    icon = Icons.Outlined.VolunteerActivism,
                    title = "Алименты",
                    value = state.expenseAlimonyText,
                    onValueChange = { digits -> onUpdateForm { it.copy(expenseAlimonyText = digits) } },
                    onFocused = { triggerScrollToField("alimony") },
                    onRowPositioned = { coords -> rowCoordsMap["alimony"] = coords },
                    testTag = "onboarding_expense_alimony_input"
                )

                if (hasChildren) {
                    HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                    ExpenseCategoryRow(
                        icon = Icons.Outlined.School,
                        title = "Обучение детей",
                        value = state.expenseChildrenEducationText,
                        onValueChange = { digits ->
                            onUpdateForm { it.copy(expenseChildrenEducationText = digits) }
                        },
                        onFocused = { triggerScrollToField("children_education") },
                        onRowPositioned = { coords -> rowCoordsMap["children_education"] = coords },
                        testTag = "onboarding_expense_children_education_input"
                    )
                }

                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                ExpenseCategoryRow(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = "Поддержка родителей",
                    value = state.expenseParentsSupportText,
                    onValueChange = { digits ->
                        onUpdateForm { it.copy(expenseParentsSupportText = digits) }
                    },
                    onFocused = { triggerScrollToField("parents_support") },
                    onRowPositioned = { coords -> rowCoordsMap["parents_support"] = coords },
                    testTag = "onboarding_expense_parents_support_input"
                )

                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                ExpenseCategoryRow(
                    icon = Icons.Outlined.Payments,
                    title = "Другое",
                    subtitle = "Еда, транспорт, связь",
                    value = state.expenseOtherText,
                    onValueChange = { digits -> onUpdateForm { it.copy(expenseOtherText = digits) } },
                    imeAction = ImeAction.Done,
                    onFocused = { triggerScrollToField("other") },
                    onRowPositioned = { coords -> rowCoordsMap["other"] = coords },
                    testTag = "onboarding_expense_other_input"
                )
            }
        }

        // Scroll runway while keyboard is visible or focusing so any tapped row glides cleanly to the top
        if (isImeVisible || scrollLockActive) {
            Spacer(modifier = Modifier.height(260.dp))
        }
    }
}

@Composable
internal fun PinnedExpensesTotalBar(
    state: OnboardingFormState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MintSageContainer.copy(alpha = 0.45f))
            .testTag("onboarding_expenses_total_summary")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Итого в месяц:",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    ),
                    color = CharcoalOnBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = OnboardingFormatters.formatRub(state.expenseCategoriesTotal),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp
                    ),
                    color = EmeraldPrimary,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("onboarding_expenses_total_value")
                )
            }

            if (state.householdMonthlyIncome > 0.0 && state.expenseCategoriesTotal > 0.0) {
                val freeCashflow = state.householdMonthlyIncome - state.expenseCategoriesTotal
                val freeCashflowColor = when {
                    freeCashflow > 0.0 -> SuccessGreenLight
                    freeCashflow < 0.0 -> TerracottaError
                    else -> BrassSecondary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Свободный остаток",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = OnboardingFormatters.formatRub(freeCashflow),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = freeCashflowColor,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("onboarding_expenses_free_cashflow")
                    )
                }
            }
        }
        HorizontalDivider(color = EmeraldPrimary.copy(alpha = 0.14f))
    }
}

@Composable
private fun ExpenseCategoryRow(
    icon: ImageVector,
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    subtitle: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onFocused: () -> Unit = {},
    onRowPositioned: (LayoutCoordinates) -> Unit = {}
) {
    val hasValue = (value.toLongOrNull() ?: 0L) > 0L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned(onRowPositioned)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (hasValue) MintSageContainer else WarmStoneSurfaceVariant.copy(alpha = 0.7f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (hasValue) EmeraldPrimary else MutedSageOnSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = CharcoalOnBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }
        }

        EditorialCompactAmountField(
            value = value,
            onValueChange = onValueChange,
            imeAction = imeAction,
            testTag = testTag,
            onFocusChange = { focused -> if (focused) onFocused() }
        )
    }
}

@Composable
internal fun EditorialCompactAmountField(
    value: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    testTag: String,
    modifier: Modifier = Modifier,
    onFocusChange: (Boolean) -> Unit = {}
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    var isFocused by remember { mutableStateOf(false) }
    val hasValue = (value.toLongOrNull() ?: 0L) > 0L

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureCardSurface,
        border = BorderStroke(
            width = if (isFocused) 1.6.dp else 1.dp,
            color = when {
                isFocused -> EmeraldPrimary
                hasValue -> EmeraldPrimary.copy(alpha = 0.52f)
                else -> InputUnfocusedOutline
            }
        ),
        modifier = modifier
            .width(140.dp)
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.End
                        ),
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }.take(10)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CharcoalOnBackground,
                        textAlign = TextAlign.End
                    ),
                    visualTransformation = thousandMask,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = imeAction
                    ),
                    cursorBrush = SolidColor(EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            val nowFocused = focusState.isFocused
                            if (nowFocused != isFocused) {
                                isFocused = nowFocused
                                onFocusChange(nowFocused)
                            }
                        }
                        .testTag(testTag)
                )
            }
            Text(
                text = "₽",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (hasValue || isFocused) EmeraldPrimary else MutedSageOnSurfaceVariant
            )
        }
    }
}
