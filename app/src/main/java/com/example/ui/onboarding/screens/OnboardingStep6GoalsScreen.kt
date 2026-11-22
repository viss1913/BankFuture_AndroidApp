package com.example.ui.onboarding.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.GoalHeroBanner
import com.example.ui.onboarding.components.GoalTypeVisualBadge
import com.example.ui.onboarding.components.goalHeroDrawableRes
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.onboarding.goals.GoalPriority
import com.example.ui.onboarding.goals.GoalSuggestion
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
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
    val isRetirement = suggestion.type == GoalCategoryType.RETIREMENT
    val isIncomeGoal = suggestion.type == GoalCategoryType.PASSIVE_INCOME || isRetirement
    val termYears = preview.termYearsText.toIntOrNull() ?: suggestion.type.defaultTermYears
    val estimatedMonthlyContribution = SmartGoalAdvisorEngine.estimateMonthlyContribution(preview)
    val badgeText = buildString {
        if (state.goalSuggestions.size > 1) {
            append("${state.currentSuggestionIndex + 1} ИЗ ${state.goalSuggestions.size}")
        }
        if (state.goals.isNotEmpty()) {
            if (isNotEmpty()) append(" • ")
            append("В ПЛАНЕ: ${state.goals.size}")
        }
    }.takeIf { it.isNotBlank() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Layered hero photo + clean rounded card overlap (no muddy transition)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_suggestion_card")
        ) {
            GoalHeroBanner(
                type = suggestion.type,
                headline = suggestion.headline,
                subtitle = suggestion.description,
                badgeText = badgeText,
                height = 232.dp,
                contentBottomPadding = 38.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 204.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top anchor figure + corner pencil button for editing parameters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (!suggestion.isSimpleYesNo) {
                                Text(
                                    text = OnboardingFormatters.formatRub(preview.targetAmount),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 31.sp,
                                        lineHeight = 36.sp,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    color = EmeraldPrimary
                                )
                                Text(
                                    text = if (isIncomeGoal) "в месяц" else "целевая сумма",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MutedSageOnSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "РЕКОМЕНДУЕМАЯ ЦЕЛЬ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSageOnSurfaceVariant
                                )
                                Text(
                                    text = suggestion.headline,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = EmeraldPrimary
                                )
                            }
                        }

                        IconButton(
                            onClick = callbacks.onToggleEditSuggestionInline,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("goal_suggestion_edit_btn")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = WarmStoneSurfaceVariant.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, SubtleHairlineOutline),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isEditingSuggestionInline) {
                                            Icons.Default.Close
                                        } else {
                                            Icons.Default.Edit
                                        },
                                        contentDescription = if (state.isEditingSuggestionInline) {
                                            "Свернуть параметры"
                                        } else {
                                            "Изменить параметры"
                                        },
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Parameters strip (estimated monthly contribution + horizon, non-duplicate)
                    if (!suggestion.isSimpleYesNo && !state.isEditingSuggestionInline) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WarmStoneSurfaceVariant.copy(alpha = 0.48f),
                            border = BorderStroke(1.dp, SubtleHairlineOutline.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Savings,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Расчётный взнос",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSageOnSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (estimatedMonthlyContribution > 0.0) {
                                            "~${OnboardingFormatters.formatRub(estimatedMonthlyContribution)}/мес"
                                        } else {
                                            "От капитала"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp
                                        ),
                                        color = CharcoalOnBackground,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                if (!isRetirement) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(48.dp)
                                            .background(SubtleHairlineOutline)
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Горизонт цели",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSageOnSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "$termYears ${SmartGoalAdvisorEngine.yearsWord(termYears)}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.5.sp
                                            ),
                                            color = CharcoalOnBackground,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.isEditingSuggestionInline) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = SubtleHairlineOutline)
                            GoalDetailEditorCard(
                                goal = preview,
                                state = state,
                                onGoalChange = { updated ->
                                    callbacks.onUpdateCurrentSuggestionGoal { updated }
                                }
                            )
                        }
                    }

                    Button(
                        onClick = callbacks.onAcceptCurrentSuggestion,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("goal_suggestion_accept_btn")
                    ) {
                        Text(
                            text = when {
                                state.isEditingSuggestionInline -> "Сохранить и добавить"
                                suggestion.isSimpleYesNo -> "Да, добавить"
                                else -> "Принять цель"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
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
                onClick = callbacks.onDeclineCurrentSuggestion,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("goal_suggestion_decline_btn")
            ) {
                Text("Не сейчас")
            }

            TextButton(
                onClick = callbacks.onJumpToCatalog,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("goal_skip_to_catalog_btn")
            ) {
                Text("Выбрать в каталоге →")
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
        // Added goals block ("что уже завели")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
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
                            tint = EmeraldPrimary,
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
                        text = "Цели пока не добавлены — выберите нужные категории ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.goals.forEachIndexed { idx, goal ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = SubtleHairlineOutline.copy(alpha = 0.7f)
                            )
                        }
                        val detailsLine = formatGoalBriefDetails(goal)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_catalog_added_item_$idx"),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoalTypeVisualBadge(type = goal.goalCategory, size = 46.dp)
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
                                    tint = EmeraldPrimary,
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

        // Available goal categories with matching clean rounded overlap cards
        if (availableCategories.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Добавить цель из каталога",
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
        shape = RoundedCornerShape(18.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 2.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("goal_catalog_tile_${category.code}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = goalHeroDrawableRes(category)),
                contentDescription = category.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .align(Alignment.TopCenter)
            )

            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                color = PureCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 80.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = category.shortHint,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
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

    Box(modifier = Modifier.fillMaxWidth()) {
        GoalHeroBanner(
            type = goal.goalCategory,
            headline = goal.goalCategory.title,
            subtitle = goal.goalCategory.shortHint,
            badgeText = goal.goalCategory.groupName.uppercase(),
            height = 176.dp,
            contentBottomPadding = 34.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 152.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                        shape = RoundedCornerShape(999.dp),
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
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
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
                        Text("Сохранить")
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
        if (state.goals.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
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
                            color = EmeraldPrimary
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
                                    text = "Ориентир взносов превышает свободный остаток (${OnboardingFormatters.formatRub(state.freeMonthlyCashflow)}/мес). Расставьте приоритеты ↑/↓.",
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
                shape = RoundedCornerShape(22.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Цели пока не добавлены",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Добавьте хотя бы одну цель из каталога.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        state.goals.forEachIndexed { idx, goal ->
            val estMonthly = SmartGoalAdvisorEngine.estimateMonthlyContribution(goal)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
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
                        GoalTypeVisualBadge(type = goal.goalCategory, size = 48.dp)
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
                                    append(formatGoalBriefDetails(goal))
                                    if (goal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE) {
                                        val monthly = goal.monthlyReplenishment ?: 0.0
                                        if (monthly > 0.0) {
                                            append(" • +${OnboardingFormatters.formatRub(monthly)}/мес")
                                        }
                                    } else if (estMonthly > 0.0) {
                                        append(" • ~${OnboardingFormatters.formatRub(estMonthly)}/мес")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = SubtleHairlineOutline)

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

        if (state.declinedSuggestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureCardSurface,
                border = BorderStroke(1.dp, SubtleHairlineOutline),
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
            shape = RoundedCornerShape(999.dp),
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

private fun formatGoalBriefDetails(goal: DraftGoal): String {
    val term = goal.termYearsText.toIntOrNull()
    val termSuffix = term?.let { " • $it ${SmartGoalAdvisorEngine.yearsWord(it)}" }.orEmpty()
    return when (goal.goalCategory) {
        GoalCategoryType.RETIREMENT -> buildString {
            append("${OnboardingFormatters.formatRub(goal.targetAmount)}/мес")
            val startAge = goal.details.startAgeText.trim()
            if (startAge.isNotBlank()) {
                append(" • с $startAge лет")
            }
        }
        GoalCategoryType.PASSIVE_INCOME ->
            "${OnboardingFormatters.formatRub(goal.targetAmount)}/мес$termSuffix"
        GoalCategoryType.CAPITAL_PRESERVE ->
            "Капитал: ${OnboardingFormatters.formatRub(goal.initialCapital)}$termSuffix"
        else ->
            "${OnboardingFormatters.formatRub(goal.targetAmount)}$termSuffix"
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
        GoalTypeVisualBadge(type = suggestion.type, size = 38.dp)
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
            shape = RoundedCornerShape(999.dp),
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
