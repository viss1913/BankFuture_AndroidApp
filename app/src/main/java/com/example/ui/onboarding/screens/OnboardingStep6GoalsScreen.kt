package com.example.ui.onboarding.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.GoalTypeVisualBadge
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.onboarding.goals.GoalPriority
import com.example.ui.onboarding.goals.GoalSuggestion
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import com.example.util.OnboardingFormatters

data class GoalsFlowCallbacks(
    val onToggleEditSuggestionInline: () -> Unit,
    val onUpdateCurrentSuggestionGoal: ((DraftGoal) -> DraftGoal) -> Unit,
    val onAcceptCurrentSuggestion: () -> Unit,
    val onDeclineCurrentSuggestion: () -> Unit,
    val onJumpToCatalog: () -> Unit,
    val onOpenSubStep: (GoalFlowSubStep) -> Unit,
    val onFreeTextQueryChange: (String) -> Unit,
    val onAddFromFreeText: () -> Unit,
    val onAddFromCatalog: (GoalCategoryType) -> Unit,
    val onOpenGoalEditor: (Long) -> Unit,
    val onUpdateGoal: (Long, (DraftGoal) -> DraftGoal) -> Unit,
    val onFinishGoalEditor: () -> Unit,
    val onRemoveGoal: (Long) -> Unit,
    val onMoveGoalUp: (Long) -> Unit,
    val onMoveGoalDown: (Long) -> Unit,
    val onRestoreDeclinedSuggestion: (String) -> Unit
)

@Composable
fun OnboardingStep6GoalsScreen(
    state: OnboardingFormState,
    callbacks: GoalsFlowCallbacks
) {
    when (state.goalFlowSubStep) {
        GoalFlowSubStep.AI_SUGGESTIONS -> {
            GoalSuggestionsSubStep(state = state, callbacks = callbacks)
        }
        GoalFlowSubStep.CATALOG -> {
            GoalCatalogSubStep(state = state, callbacks = callbacks)
        }
        GoalFlowSubStep.EDIT_GOAL -> {
            GoalEditSubStep(state = state, callbacks = callbacks)
        }
        GoalFlowSubStep.SUMMARY -> {
            GoalSummarySubStep(state = state, callbacks = callbacks)
        }
    }
}

@Composable
private fun GoalSuggestionsSubStep(
    state: OnboardingFormState,
    callbacks: GoalsFlowCallbacks
) {
    val suggestion = state.goalSuggestions.getOrNull(state.currentSuggestionIndex)
    if (suggestion == null) {
        GoalCatalogSubStep(state = state, callbacks = callbacks)
        return
    }
    val preview = suggestion.previewGoal
    val isIncomeGoal = suggestion.type == GoalCategoryType.PASSIVE_INCOME ||
        suggestion.type == GoalCategoryType.RETIREMENT

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_suggestion_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "РЕКОМЕНДАЦИЯ ${state.currentSuggestionIndex + 1} ИЗ ${state.goalSuggestions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (state.goals.isNotEmpty()) {
                        Text(
                            text = "В плане: ${state.goals.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoalTypeVisualBadge(
                        type = suggestion.type,
                        size = 58.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = suggestion.headline,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = suggestion.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!suggestion.isSimpleYesNo && !state.isEditingSuggestionInline) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ПРЕДЗАПОЛНЕННЫЕ ОРИЕНТИРЫ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isIncomeGoal) "Желаемый доход" else "Целевая сумма",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isIncomeGoal) {
                                        "${OnboardingFormatters.formatRub(preview.targetAmount)}/мес"
                                    } else {
                                        OnboardingFormatters.formatRub(preview.targetAmount)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Горизонт цели",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${preview.termYearsText} лет",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Рассчитано в сегодняшних деньгах по вашей анкете. Можно принять сразу или подправить.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = state.isEditingSuggestionInline) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        GoalDetailEditorCard(
                            goal = preview,
                            state = state,
                            onGoalChange = { updated ->
                                callbacks.onUpdateCurrentSuggestionGoal { updated }
                            }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = callbacks.onAcceptCurrentSuggestion,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("goal_suggestion_accept_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                state.isEditingSuggestionInline -> "Сохранить и добавить"
                                suggestion.isSimpleYesNo -> "Да, добавить"
                                else -> "Принять цель"
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = callbacks.onToggleEditSuggestionInline,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("goal_suggestion_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    state.isEditingSuggestionInline -> "Свернуть"
                                    suggestion.isSimpleYesNo -> "Уточнить"
                                    else -> "Изменить"
                                }
                            )
                        }

                        TextButton(
                            onClick = callbacks.onDeclineCurrentSuggestion,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("goal_suggestion_decline_btn")
                        ) {
                            Text("Не сейчас")
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = callbacks.onJumpToCatalog,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("goal_skip_to_catalog_btn")
            ) {
                Text("Я сам(а) выберу цели →")
            }

            if (state.goals.isNotEmpty()) {
                TextButton(
                    onClick = { callbacks.onOpenSubStep(GoalFlowSubStep.SUMMARY) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("К списку (${state.goals.size})")
                }
            }
        }
    }
}

@Composable
private fun GoalCatalogSubStep(
    state: OnboardingFormState,
    callbacks: GoalsFlowCallbacks
) {
    val availableCategories = SmartGoalAdvisorEngine.buildOrderedCatalogCategories(state)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Added goals summary block (replaces free-text block)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_catalog_added_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Заведённые цели",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (state.goals.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${state.goals.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (state.goals.isEmpty()) {
                    Text(
                        text = "Пока ни одна цель не заведена — выберите нужные категории ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.goals.forEachIndexed { idx, goal ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                        val isIncomeGoal = goal.goalCategory == GoalCategoryType.PASSIVE_INCOME ||
                            goal.goalCategory == GoalCategoryType.RETIREMENT
                        val detailsLine = when (goal.goalCategory) {
                            GoalCategoryType.CAPITAL_PRESERVE -> buildString {
                                append("Капитал: ${OnboardingFormatters.formatRub(goal.initialCapital)}")
                                append(" • ${goal.termYearsText} лет")
                            }
                            else -> buildString {
                                append(
                                    if (isIncomeGoal) {
                                        "${OnboardingFormatters.formatRub(goal.targetAmount)}/мес"
                                    } else {
                                        OnboardingFormatters.formatRub(goal.targetAmount)
                                    }
                                )
                                append(" • ${goal.termYearsText} лет")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_catalog_added_item_$idx"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoalTypeVisualBadge(type = goal.goalCategory, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = goal.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = detailsLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { callbacks.onOpenGoalEditor(goal.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("goal_catalog_added_edit_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Изменить цель",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { callbacks.onRemoveGoal(goal.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("goal_catalog_added_delete_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Удалить цель",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Available goal categories (only unselected & relevant for this client)
        if (availableCategories.isNotEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Выбор целей",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    availableCategories.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { category ->
                                CatalogGoalTile(
                                    category = category,
                                    onClick = { callbacks.onAddFromCatalog(category) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (state.goals.isNotEmpty()) {
            Button(
                onClick = { callbacks.onOpenSubStep(GoalFlowSubStep.SUMMARY) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("goal_catalog_to_summary_btn")
            ) {
                Text("Проверить список целей (${state.goals.size})")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CatalogGoalTile(
    category: GoalCategoryType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("goal_catalog_tile_${category.code}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GoalTypeVisualBadge(type = category, size = 40.dp)
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = category.shortHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GoalEditSubStep(
    state: OnboardingFormState,
    callbacks: GoalsFlowCallbacks
) {
    val goal = state.goals.firstOrNull { it.id == state.editingGoalId }
    if (goal == null) {
        GoalSummarySubStep(state = state, callbacks = callbacks)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoalTypeVisualBadge(type = goal.goalCategory, size = 50.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = goal.goalCategory.groupName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = goal.goalCategory.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                GoalDetailEditorCard(
                    goal = goal,
                    state = state,
                    onGoalChange = { updated ->
                        callbacks.onUpdateGoal(goal.id) { updated }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { callbacks.onRemoveGoal(goal.id) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("goal_editor_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Удалить цель",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Удалить", color = MaterialTheme.colorScheme.error)
                    }

                    Button(
                        onClick = callbacks.onFinishGoalEditor,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("goal_editor_save_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Сохранить цель")
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalSummarySubStep(
    state: OnboardingFormState,
    callbacks: GoalsFlowCallbacks
) {
    val totalInitial = state.goals.sumOf { it.initialCapital }
    val totalEstimatedMonthly = state.goals.sumOf {
        SmartGoalAdvisorEngine.estimateMonthlyContribution(it)
    }
    val hasBudgetWarning = state.householdMonthlyIncome > 0.0 &&
        totalEstimatedMonthly > state.freeMonthlyCashflow.coerceAtLeast(0.0) &&
        state.goals.isNotEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Overview summary card
        if (state.goals.isNotEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "СВОДКА ПО ЦЕЛЯМ (${state.goals.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Стартовый капитал",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(totalInitial),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ориентир взносов",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "~${OnboardingFormatters.formatRub(totalEstimatedMonthly)}/мес",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (hasBudgetWarning) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Ориентир взносов превышает свободный остаток (${OnboardingFormatters.formatRub(state.freeMonthlyCashflow)}/мес). Расставьте приоритеты ↑/↓ или увеличьте срок.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Цели пока не добавлены",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Выберите хотя бы одну цель из каталога, чтобы перейти к подбору риск-профиля.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Priority-ordered goals list
        state.goals.forEachIndexed { idx, goal ->
            val isIncomeGoal = goal.goalCategory == GoalCategoryType.PASSIVE_INCOME ||
                goal.goalCategory == GoalCategoryType.RETIREMENT
            val estMonthly = SmartGoalAdvisorEngine.estimateMonthlyContribution(goal)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_summary_item_$idx")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoalTypeVisualBadge(type = goal.goalCategory, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                PriorityChip(priority = goal.priority)
                            }
                            Text(
                                text = goal.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    if (goal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE) {
                                        append("Капитал: ${OnboardingFormatters.formatRub(goal.initialCapital)}")
                                        append(" • ${goal.termYearsText} лет")
                                        val monthly = goal.monthlyReplenishment ?: 0.0
                                        if (monthly > 0.0) {
                                            append(" • +${OnboardingFormatters.formatRub(monthly)}/мес")
                                        }
                                    } else {
                                        append(
                                            if (isIncomeGoal) {
                                                "${OnboardingFormatters.formatRub(goal.targetAmount)}/мес"
                                            } else {
                                                OnboardingFormatters.formatRub(goal.targetAmount)
                                            }
                                        )
                                        append(" • ${goal.termYearsText} лет")
                                        if (estMonthly > 0.0) {
                                            append(" • ~${OnboardingFormatters.formatRub(estMonthly)}/мес")
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.goals.size > 1) {
                                IconButton(
                                    onClick = { callbacks.onMoveGoalUp(goal.id) },
                                    enabled = idx > 0,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Повысить приоритет",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { callbacks.onMoveGoalDown(goal.id) },
                                    enabled = idx < state.goals.lastIndex,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "Понизить приоритет",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = { callbacks.onOpenGoalEditor(goal.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("goal_summary_edit_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Изменить")
                            }
                            IconButton(
                                onClick = { callbacks.onRemoveGoal(goal.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("goal_summary_delete_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Удалить цель",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Declined suggestions block (can be restored anytime)
        if (state.declinedSuggestions.isNotEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ОТЛОЖЕННЫЕ РЕКОМЕНДАЦИИ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.declinedSuggestions.forEach { sug ->
                        DeclinedSuggestionRow(
                            suggestion = sug,
                            onRestore = { callbacks.onRestoreDeclinedSuggestion(sug.id) }
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = callbacks.onJumpToCatalog,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("goal_summary_add_from_catalog_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Добавить цель из каталога")
        }
    }
}

@Composable
private fun DeclinedSuggestionRow(
    suggestion: GoalSuggestion,
    onRestore: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GoalTypeVisualBadge(type = suggestion.type, size = 34.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggestion.headline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = suggestion.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OutlinedButton(
            onClick = onRestore,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text("Вернуть", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PriorityChip(priority: GoalPriority) {
    val bgColor = when (priority) {
        GoalPriority.HIGH -> MaterialTheme.colorScheme.primaryContainer
        GoalPriority.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer
        GoalPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when (priority) {
        GoalPriority.HIGH -> MaterialTheme.colorScheme.onPrimaryContainer
        GoalPriority.MEDIUM -> MaterialTheme.colorScheme.onSecondaryContainer
        GoalPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor
    ) {
        Text(
            text = priority.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
