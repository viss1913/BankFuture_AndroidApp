package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.util.OnboardingFormatters

@Composable
fun OnboardingStep4ExpensesScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Расходы семьи (в месяц)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            ExpenseCategoryRow(
                icon = Icons.Outlined.AccountBalance,
                title = "Кредиты",
                value = state.expenseCreditsText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseCreditsText = digits) } },
                testTag = "onboarding_expense_credits_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.Home,
                title = "Ипотека",
                value = state.expenseMortgageText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseMortgageText = digits) } },
                testTag = "onboarding_expense_mortgage_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.Apartment,
                title = "Аренда недвижимости",
                value = state.expenseRentText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseRentText = digits) } },
                testTag = "onboarding_expense_rent_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.VolunteerActivism,
                title = "Алименты",
                value = state.expenseAlimonyText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseAlimonyText = digits) } },
                testTag = "onboarding_expense_alimony_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.School,
                title = "Обучение детей",
                value = state.expenseChildrenEducationText,
                onValueChange = { digits ->
                    onUpdateForm { it.copy(expenseChildrenEducationText = digits) }
                },
                testTag = "onboarding_expense_children_education_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Поддержка родителей",
                value = state.expenseParentsSupportText,
                onValueChange = { digits ->
                    onUpdateForm { it.copy(expenseParentsSupportText = digits) }
                },
                testTag = "onboarding_expense_parents_support_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            ExpenseCategoryRow(
                icon = Icons.Outlined.Payments,
                title = "Другое",
                subtitle = "(еда, транспорт, связь)",
                value = state.expenseOtherText,
                onValueChange = { digits -> onUpdateForm { it.copy(expenseOtherText = digits) } },
                imeAction = ImeAction.Done,
                testTag = "onboarding_expense_other_input"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Итого расходов в месяц",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = OnboardingFormatters.formatRub(state.expenseCategoriesTotal),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }) },
            placeholder = { Text("0") },
            suffix = { Text("₽") },
            visualTransformation = thousandMask,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = imeAction
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .width(156.dp)
                .testTag(testTag)
        )
    }
}
