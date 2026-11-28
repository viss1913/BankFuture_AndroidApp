package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmCreamTop
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

@Composable
fun OnboardingStep4ExpensesScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Расходы семьи в месяц",
                style = MaterialTheme.typography.titleMedium,
                color = CharcoalOnBackground
            )

            ExpenseCategoryRow(
                icon = Icons.Outlined.AccountBalance,
                title = "Кредиты",
                value = state.expenseCreditsText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseCreditsText = digits) } },
                testTag = "onboarding_expense_credits_input"
            )

            HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.Home,
                title = "Ипотека",
                value = state.expenseMortgageText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseMortgageText = digits) } },
                testTag = "onboarding_expense_mortgage_input"
            )

            HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.Apartment,
                title = "Аренда жилья",
                value = state.expenseRentText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseRentText = digits) } },
                testTag = "onboarding_expense_rent_input"
            )

            HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.VolunteerActivism,
                title = "Алименты",
                value = state.expenseAlimonyText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseAlimonyText = digits) } },
                testTag = "onboarding_expense_alimony_input"
            )

            HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.School,
                title = "Обучение детей",
                value = state.expenseChildrenEducationText,
                onValueChange = { digits ->
                    onUpdateForm { it.copy(expenseChildrenEducationText = digits) }
                },
                testTag = "onboarding_expense_children_education_input"
            )

            HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Поддержка родителей",
                value = state.expenseParentsSupportText,
                onValueChange = { digits ->
                    onUpdateForm { it.copy(expenseParentsSupportText = digits) }
                },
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
                testTag = "onboarding_expense_other_input"
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmStoneSurfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Итого в месяц",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = MutedSageOnSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(state.expenseCategoriesTotal),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End
                        )
                    }
                    if (state.householdMonthlyIncome > 0.0) {
                        val freeCashflow = state.householdMonthlyIncome - state.expenseCategoriesTotal
                        val freeCashflowColor = when {
                            freeCashflow > 0.0 -> SuccessGreenLight
                            freeCashflow < 0.0 -> TerracottaError
                            else -> BrassSecondary
                        }
                        HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.65f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Свободный остаток",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MutedSageOnSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(freeCashflow),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = freeCashflowColor,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.End,
                                modifier = Modifier.testTag("onboarding_expenses_free_cashflow")
                            )
                        }
                    }
                }
            }
        }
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
    imeAction: ImeAction = ImeAction.Next
) {
    val hasValue = (value.toLongOrNull() ?: 0L) > 0L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    if (hasValue) MintSageContainer else WarmStoneSurfaceVariant.copy(alpha = 0.65f)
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
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = CharcoalOnBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }
        }

        EditorialCompactAmountField(
            value = value,
            onValueChange = onValueChange,
            imeAction = imeAction,
            testTag = testTag
        )
    }
}

@Composable
internal fun EditorialCompactAmountField(
    value: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    var isFocused by remember { mutableStateOf(false) }
    val hasValue = (value.toLongOrNull() ?: 0L) > 0L

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isFocused || hasValue) PureCardSurface else WarmCreamTop,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = when {
                isFocused -> EmeraldPrimary
                hasValue -> EmeraldPrimary.copy(alpha = 0.45f)
                else -> SubtleHairlineOutline
            }
        ),
        modifier = modifier
            .width(128.dp)
            .height(44.dp)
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
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.End
                        ),
                        color = MutedSageOnSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.5.sp,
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
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(testTag)
                )
            }
            Text(
                text = "₽",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (hasValue || isFocused) EmeraldPrimary else MutedSageOnSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}
