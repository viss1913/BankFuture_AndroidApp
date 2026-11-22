package com.example.ui.onboarding.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.goals.GoalCategoryType

@Composable
fun GoalDetailEditorCard(
    goal: DraftGoal,
    state: OnboardingFormState,
    onGoalChange: (DraftGoal) -> Unit,
    modifier: Modifier = Modifier
) {
    val category = goal.goalCategory
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (category) {
            GoalCategoryType.CAPITAL_PRESERVE -> {
                OutlinedTextField(
                    value = goal.initialCapitalText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(initialCapitalText = raw.filter { it.isDigit() }))
                    },
                    label = { Text("Первоначальный капитал, ₽ *") },
                    placeholder = { Text("Например, 5 000 000") },
                    suffix = { Text("₽") },
                    visualTransformation = thousandMask,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_initial_input")
                )

                OutlinedTextField(
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
                    },
                    label = { Text("Срок (лет) *") },
                    suffix = { Text("лет") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_term_input")
                )

                OutlinedTextField(
                    value = goal.monthlyReplenishmentText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(monthlyReplenishmentText = raw.filter { it.isDigit() }))
                    },
                    label = { Text("Пополнение в месяц, ₽") },
                    placeholder = { Text("0") },
                    suffix = { Text("₽/мес") },
                    visualTransformation = thousandMask,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_monthly_input")
                )
            }

            GoalCategoryType.RETIREMENT -> {
                val startAgeText = goal.details.startAgeText.ifBlank {
                    if (state.gender == "female") "60" else "65"
                }

                OutlinedTextField(
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }))
                    },
                    label = { Text("Желаемый доход в месяц, ₽ *") },
                    supportingText = { Text("Пенсия с $startAgeText лет") },
                    suffix = { Text("₽/мес") },
                    visualTransformation = thousandMask,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_amount_input")
                )
            }

            GoalCategoryType.PASSIVE_INCOME -> {
                val termYears = goal.termYearsText.toIntOrNull()
                val startAgeHint = if (state.age != null && termYears != null && termYears > 0) {
                    "Ориентир: старт с ${state.age + termYears} лет"
                } else {
                    null
                }

                OutlinedTextField(
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }))
                    },
                    label = { Text("Желаемый доход в месяц, ₽ *") },
                    suffix = { Text("₽/мес") },
                    visualTransformation = thousandMask,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_amount_input")
                )

                OutlinedTextField(
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
                    },
                    label = { Text("Срок (лет) *") },
                    supportingText = startAgeHint?.let { hint -> { Text(hint) } },
                    suffix = { Text("лет") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_term_input")
                )
            }

            GoalCategoryType.CUSTOM -> {
                OutlinedTextField(
                    value = goal.name,
                    onValueChange = { v -> onGoalChange(goal.copy(name = v.take(60))) },
                    label = { Text("Название цели *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_name_input")
                )

                OutlinedTextField(
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }))
                    },
                    label = { Text("Стоимость / сумма, ₽ *") },
                    suffix = { Text("₽") },
                    visualTransformation = thousandMask,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_amount_input")
                )

                OutlinedTextField(
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
                    },
                    label = { Text("Срок (лет) *") },
                    suffix = { Text("лет") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_term_input")
                )
            }

            else -> {
                val amountLabel = when (category) {
                    GoalCategoryType.MORTGAGE_DOWN_PAYMENT -> "Сумма первого взноса, ₽ *"
                    GoalCategoryType.CAPITAL, GoalCategoryType.LEGACY -> "Целевая сумма, ₽ *"
                    else -> "Стоимость, ₽ *"
                }

                OutlinedTextField(
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }))
                    },
                    label = { Text(amountLabel) },
                    suffix = { Text("₽") },
                    visualTransformation = thousandMask,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_amount_input")
                )

                OutlinedTextField(
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
                    },
                    label = { Text("Срок (лет) *") },
                    suffix = { Text("лет") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_term_input")
                )
            }
        }
    }
}
