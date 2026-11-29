package com.example.ui.onboarding.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaScripts
import com.example.ui.onboarding.components.GoalHeroBanner
import com.example.ui.onboarding.components.GoalTypeVisualBadge
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.onboarding.goals.GoalPriority
import com.example.ui.onboarding.goals.GoalSuggestion
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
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
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

data class GoalsFlowCallbacks(
    val onToggleEditSuggestionInline: () -> Unit,
    val onUpdateCurrentSuggestionGoal: ((DraftGoal) -> DraftGoal) -> Unit,
    val onUpdateCurrentSuggestionChildGoal: (Long, (DraftGoal) -> DraftGoal) -> Unit = { _, _ -> },
    val onAcceptCurrentSuggestion: () -> Unit,
    val onDeclineCurrentSuggestion: () -> Unit,
    val onJumpToCatalog: () -> Unit,
    val onOpenSubStep: (GoalFlowSubStep) -> Unit,
    val onFreeTextQueryChange: (String) -> Unit,
    val onAddFromFreeText: () -> Unit,
    val onAddFromCatalog: (GoalCategoryType) -> Unit,
    val onAddConfiguredGoal: (DraftGoal) -> Unit = {},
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
    val athenaMessage = AthenaScripts.messageForStep(state)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Unified Athena Header Block (matching Steps 1–6)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("athena_step7_header_block"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Финансовые цели",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step7_headline")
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
    val isEducation = suggestion.type == GoalCategoryType.CHILD_EDUCATION
    val isMultiChildEdu = suggestion.isMultiChildEducation
    val isIncomeGoal = suggestion.type == GoalCategoryType.PASSIVE_INCOME || isRetirement
    val isTermEditable = !suggestion.isSimpleYesNo && !isRetirement
    val termYears = preview.termYearsText.toIntOrNull() ?: suggestion.type.defaultTermYears
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    var editingChildGoalId by remember(suggestion.id) { mutableStateOf<Long?>(null) }
    var editingChildBackup by remember(suggestion.id) { mutableStateOf<DraftGoal?>(null) }
    val displayedTargetAmount = preview.targetAmount
    val amountSubtitleText = when {
        isIncomeGoal -> "в месяц • в текущих ценах"
        isEducation -> OnboardingFormatters.formatEducationPerYearHint(displayedTargetAmount)
            ?: "целевая сумма за 5 лет обучения"
        else -> "целевая сумма"
    }
    val displaySubtitle = if (
        suggestion.type == GoalCategoryType.PASSIVE_INCOME &&
        suggestion.reasonRule == "age_group_A" &&
        state.age != null &&
        termYears > 0
    ) {
        "Финансовая независимость и доход с ${state.age + termYears} лет"
    } else {
        suggestion.description
    }
    val badgeText = buildString {
        if (state.goalSuggestions.size > 1) {
            append("${state.currentSuggestionIndex + 1} ИЗ ${state.goalSuggestions.size}")
        }
        if (state.goals.isNotEmpty()) {
            if (isNotEmpty()) append(" • ")
            append("В ПЛАНЕ: ${state.goals.size}")
        }
    }.takeIf { it.isNotBlank() }

    val amountInteractionSource = remember { MutableInteractionSource() }
    val isAmountPressed by amountInteractionSource.collectIsPressedAsState()
    val amountContainerColor by animateColorAsState(
        targetValue = if (isAmountPressed) MintSageContainer.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(durationMillis = 140),
        label = "goal_amount_tap_bg"
    )

    val editInteractionSource = remember { MutableInteractionSource() }
    val isEditPressed by editInteractionSource.collectIsPressedAsState()
    val editContainerColor by animateColorAsState(
        targetValue = if (isEditPressed) MintSageContainer.copy(alpha = 0.72f) else WarmStoneSurfaceVariant.copy(alpha = 0.72f),
        animationSpec = tween(durationMillis = 140),
        label = "goal_edit_pill_bg"
    )
    val editBorderColor by animateColorAsState(
        targetValue = if (isEditPressed) EmeraldPrimary else EmeraldPrimary.copy(alpha = 0.30f),
        animationSpec = tween(durationMillis = 140),
        label = "goal_edit_pill_border"
    )

    val horizonInteractionSource = remember { MutableInteractionSource() }
    val isHorizonPressed by horizonInteractionSource.collectIsPressedAsState()
    val horizonContainerColor by animateColorAsState(
        targetValue = if (isHorizonPressed) MintSageContainer.copy(alpha = 0.50f) else WarmStoneSurfaceVariant.copy(alpha = 0.52f),
        animationSpec = tween(durationMillis = 140),
        label = "goal_horizon_tap_bg"
    )
    val horizonBorderColor by animateColorAsState(
        targetValue = if (isHorizonPressed) EmeraldPrimary.copy(alpha = 0.45f) else InputUnfocusedOutline.copy(alpha = 0.80f),
        animationSpec = tween(durationMillis = 140),
        label = "goal_horizon_tap_border"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Layered hero photo + clean rounded card overlap with high-contrast scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_suggestion_card")
        ) {
            GoalHeroBanner(
                type = suggestion.type,
                headline = suggestion.headline,
                subtitle = displaySubtitle,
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
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.92f),
                            SubtleHairlineOutline
                        )
                    )
                ),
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
                    if (isMultiChildEdu) {
                        // Multi-child education: NO summed total at the top — clear per-child breakdown cards with individual edit
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            suggestion.childGoals.forEachIndexed { childIdx, childGoal ->
                                key(childGoal.id) {
                                    val isEditingThisChild = state.isEditingSuggestionInline || editingChildGoalId == childGoal.id
                                    MultiChildEducationCard(
                                        childIdx = childIdx,
                                        childGoal = childGoal,
                                        isEditing = isEditingThisChild,
                                        showDoneAction = editingChildGoalId == childGoal.id && !state.isEditingSuggestionInline,
                                        thousandMask = thousandMask,
                                        onStartEdit = {
                                            editingChildBackup = childGoal
                                            editingChildGoalId = childGoal.id
                                        },
                                        onFinishEdit = {
                                            editingChildGoalId = null
                                            editingChildBackup = null
                                        },
                                        onCancelEdit = {
                                            if (state.isEditingSuggestionInline) {
                                                callbacks.onToggleEditSuggestionInline()
                                            } else {
                                                val backup = editingChildBackup
                                                if (backup != null && backup.id == childGoal.id) {
                                                    callbacks.onUpdateCurrentSuggestionChildGoal(childGoal.id) { backup }
                                                }
                                                editingChildGoalId = null
                                                editingChildBackup = null
                                            }
                                        },
                                        onChildGoalChange = { updated ->
                                            callbacks.onUpdateCurrentSuggestionChildGoal(childGoal.id) { updated }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Top anchor figure (clickable in view mode) + explicit "Изменить" pill or × cancel button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            if (!suggestion.isSimpleYesNo) {
                                if (!state.isEditingSuggestionInline) {
                                    Surface(
                                        onClick = callbacks.onToggleEditSuggestionInline,
                                        interactionSource = amountInteractionSource,
                                        shape = RoundedCornerShape(14.dp),
                                        color = amountContainerColor,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("goal_suggestion_amount_tap")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = OnboardingFormatters.formatRub(displayedTargetAmount),
                                                style = MaterialTheme.typography.displayMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 30.sp,
                                                    lineHeight = 35.sp,
                                                    letterSpacing = (-0.5).sp
                                                ),
                                                color = EmeraldPrimary
                                            )
                                            Text(
                                                text = amountSubtitleText,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = MutedSageOnSurfaceVariant,
                                                modifier = Modifier.testTag("goal_suggestion_amount_subtitle")
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = OnboardingFormatters.formatRub(displayedTargetAmount),
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 30.sp,
                                                lineHeight = 35.sp,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            color = EmeraldPrimary
                                        )
                                        Text(
                                            text = amountSubtitleText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MutedSageOnSurfaceVariant,
                                            modifier = Modifier.testTag("goal_suggestion_amount_subtitle")
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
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

                            if (state.isEditingSuggestionInline) {
                                IconButton(
                                    onClick = callbacks.onToggleEditSuggestionInline,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("goal_suggestion_edit_btn")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = WarmStoneSurfaceVariant.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, InputUnfocusedOutline),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Отменить изменения",
                                                tint = CharcoalOnBackground,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = callbacks.onToggleEditSuggestionInline,
                                    interactionSource = editInteractionSource,
                                    shape = RoundedCornerShape(999.dp),
                                    color = editContainerColor,
                                    border = BorderStroke(1.dp, editBorderColor),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("goal_suggestion_edit_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Изменить",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = EmeraldPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // View-mode horizon row for single goal cards
                        if (!suggestion.isSimpleYesNo && !state.isEditingSuggestionInline) {
                            if (isTermEditable) {
                                val singleChildAge = if (isEducation) preview.details.childAge else null
                                val singleDefaultTo18 = singleChildAge?.let {
                                    (SmartGoalAdvisorEngine.config.educationStartAge - it).coerceAtLeast(1)
                                }
                                val horizonTitle = when {
                                    isEducation && singleDefaultTo18 != null && termYears == singleDefaultTo18 -> "Срок до 18 лет"
                                    isEducation -> "Срок до поступления"
                                    else -> "Горизонт цели"
                                }
                                val horizonSubtitle = singleChildAge?.let {
                                    "Сейчас ребёнку ${OnboardingFormatters.formatChildAgeBadge(it)}"
                                }

                                Surface(
                                    onClick = callbacks.onToggleEditSuggestionInline,
                                    interactionSource = horizonInteractionSource,
                                    shape = RoundedCornerShape(16.dp),
                                    color = horizonContainerColor,
                                    border = BorderStroke(1.dp, horizonBorderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("goal_suggestion_horizon_tap")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = horizonTitle,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (horizonSubtitle != null) FontWeight.Medium else FontWeight.Normal
                                                ),
                                                color = if (horizonSubtitle != null) CharcoalOnBackground else MutedSageOnSurfaceVariant
                                            )
                                            if (horizonSubtitle != null) {
                                                Text(
                                                    text = horizonSubtitle,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                    color = MutedSageOnSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "$termYears ${SmartGoalAdvisorEngine.yearsWord(termYears)}",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.5.sp
                                                ),
                                                color = CharcoalOnBackground,
                                                textAlign = TextAlign.End
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = EmeraldPrimary.copy(alpha = 0.75f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Static read-only horizon row for fixed-term Retirement (no click handler, no chevron)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = WarmStoneSurfaceVariant.copy(alpha = 0.40f),
                                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("goal_suggestion_horizon_static")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = MutedSageOnSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Горизонт цели",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedSageOnSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$termYears ${SmartGoalAdvisorEngine.yearsWord(termYears)}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp
                                            ),
                                            color = CharcoalOnBackground.copy(alpha = 0.85f),
                                            textAlign = TextAlign.End
                                        )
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
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = callbacks.onAcceptCurrentSuggestion,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = IvoryOnPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("goal_suggestion_accept_btn")
                        ) {
                            Text(
                                text = "Добавить цель",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = callbacks.onDeclineCurrentSuggestion,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = PureCardSurface,
                                contentColor = CharcoalOnBackground
                            ),
                            border = BorderStroke(1.dp, InputUnfocusedOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("goal_suggestion_decline_btn")
                        ) {
                            Text(
                                text = "Отказаться",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = CharcoalOnBackground.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiChildEducationCard(
    childIdx: Int,
    childGoal: DraftGoal,
    isEditing: Boolean,
    showDoneAction: Boolean,
    thousandMask: ThousandSeparatorVisualTransformation,
    onStartEdit: () -> Unit,
    onFinishEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onChildGoalChange: (DraftGoal) -> Unit
) {
    val childName = OnboardingFormatters.capitalizeFirstLetter(
        childGoal.details.childName.ifBlank {
            childGoal.name.removePrefix("Образование:").trim()
        }
    ).ifBlank { "Ребёнок ${childIdx + 1}" }
    val childAge = childGoal.details.childAge
    val ageBadgeText = childAge?.let { OnboardingFormatters.formatChildAgeBadge(it) }
    val childTerm = childGoal.termYearsText.toIntOrNull()
        ?: GoalCategoryType.CHILD_EDUCATION.defaultTermYears
    val defaultTermTo18 = childAge?.let {
        (SmartGoalAdvisorEngine.config.educationStartAge - it).coerceAtLeast(1)
    }
    val horizonLabel = if (defaultTermTo18 == null || childTerm == defaultTermTo18) {
        "До 18 лет: $childTerm ${SmartGoalAdvisorEngine.yearsWord(childTerm)}"
    } else {
        "Срок цели: $childTerm ${SmartGoalAdvisorEngine.yearsWord(childTerm)}"
    }
    val ageAndHorizonLine = if (ageBadgeText != null) {
        "Сейчас: $ageBadgeText · $horizonLabel"
    } else {
        horizonLabel
    }
    val childPerYear = OnboardingFormatters.formatEducationPerYearHint(childGoal.targetAmount)
        ?: "Ориентир за 5 лет обучения"

    val borderColor by animateColorAsState(
        targetValue = if (isEditing) EmeraldPrimary.copy(alpha = 0.55f) else InputUnfocusedOutline.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 160),
        label = "multi_child_card_border"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isEditing) AlabasterBackground else WarmStoneSurfaceVariant.copy(alpha = 0.42f),
        animationSpec = tween(durationMillis = 160),
        label = "multi_child_card_bg"
    )

    Surface(
        onClick = { if (!isEditing) onStartEdit() },
        enabled = !isEditing,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (isEditing) 1.4.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal_suggestion_child_row_$childIdx")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MintSageContainer.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = childName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                lineHeight = 20.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ageAndHorizonLine,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MutedSageOnSurfaceVariant,
                            modifier = Modifier.testTag("goal_suggestion_child_meta_$childIdx")
                        )
                    }
                }

                if (isEditing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showDoneAction) {
                            Surface(
                                onClick = onFinishEdit,
                                shape = RoundedCornerShape(999.dp),
                                color = MintSageContainer,
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("goal_suggestion_child_done_$childIdx")
                            ) {
                                Text(
                                    text = "Готово",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onCancelEdit,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("goal_suggestion_child_cancel_$childIdx")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PureCardSurface,
                                border = BorderStroke(1.dp, InputUnfocusedOutline),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Отменить изменения",
                                        tint = CharcoalOnBackground,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        onClick = onStartEdit,
                        shape = RoundedCornerShape(999.dp),
                        color = PureCardSurface,
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("goal_suggestion_child_edit_$childIdx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Изменить",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (!isEditing) {
                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.75f))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = OnboardingFormatters.formatRub(childGoal.targetAmount),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 25.sp
                        ),
                        color = EmeraldPrimary,
                        modifier = Modifier.testTag("goal_suggestion_child_amount_$childIdx")
                    )
                    Text(
                        text = childPerYear,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.testTag("goal_suggestion_child_per_year_$childIdx")
                    )
                }
            }

            AnimatedVisibility(visible = isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.8f))
                    ChildEducationGoalFields(
                        goal = childGoal,
                        thousandMask = thousandMask,
                        onGoalChange = onChildGoalChange,
                        showPresetsCaption = true,
                        amountTestTag = "goal_edu_child_amount_$childIdx",
                        termTestTag = "goal_edu_child_term_$childIdx",
                        presetTagPrefix = "edu_child_${childIdx}_preset"
                    )
                }
            }
        }
    }
}

private sealed interface GoalSheetMode {
    data class AddNew(val draft: DraftGoal) : GoalSheetMode
    data class EditExisting(val existingId: Long, val draft: DraftGoal) : GoalSheetMode
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalCatalogSubStep(
    state: OnboardingFormState,
    callbacks: GoalsFlowCallbacks
) {
    val curatedCategories = remember {
        listOf(
            GoalCategoryType.APARTMENT,
            GoalCategoryType.COUNTRY_HOUSE,
            GoalCategoryType.MORTGAGE_DOWN_PAYMENT,
            GoalCategoryType.CAR
        )
    }
    var activeSheet by remember { mutableStateOf<GoalSheetMode?>(null) }

    val openAddSheet: (GoalCategoryType) -> Unit = { category ->
        val baseDraft = SmartGoalAdvisorEngine.createDraftFromCatalog(
            type = category,
            state = state,
            allocateGoalId = { -1L }
        )
        val initialDraft = if (category == GoalCategoryType.CUSTOM) {
            baseDraft.copy(name = "")
        } else {
            baseDraft
        }
        activeSheet = GoalSheetMode.AddNew(initialDraft)
    }

    val openEditSheet: (DraftGoal) -> Unit = { goal ->
        activeSheet = GoalSheetMode.EditExisting(existingId = goal.id, draft = goal)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Top block: "Ваш план" with compact 1-2 line rows
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_catalog_added_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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
                            text = "Ваш план",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CharcoalOnBackground
                        )
                    }
                    if (state.goals.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MintSageContainer
                        ) {
                            Text(
                                text = "${state.goals.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (state.goals.isEmpty()) {
                    Text(
                        text = "Цели пока не добавлены — выберите нужные ниже или перейдите дальше.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        state.goals.forEachIndexed { idx, goal ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = SubtleHairlineOutline.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            CompactPlanGoalRow(
                                index = idx,
                                goal = goal,
                                onEdit = { openEditSheet(goal) },
                                onDelete = { callbacks.onRemoveGoal(goal.id) }
                            )
                        }
                    }
                }
            }
        }

        // Bottom block: "Добавить ещё цель" in a clean single column (no clipped labels)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_catalog_add_more_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Добавить ещё цель",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = CharcoalOnBackground
                )

                curatedCategories.forEach { category ->
                    CatalogGoalHorizontalRow(
                        category = category,
                        onClick = { openAddSheet(category) }
                    )
                }

                OutlinedButton(
                    onClick = { openAddSheet(GoalCategoryType.CUSTOM) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AlabasterBackground.copy(alpha = 0.65f),
                        contentColor = EmeraldPrimary
                    ),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("goal_catalog_tile_custom")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Своя цель",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    val sheetMode = activeSheet
    if (sheetMode != null) {
        GoalConfigureBottomSheet(
            mode = sheetMode,
            state = state,
            onDismiss = { activeSheet = null },
            onConfirmAdd = { configuredGoal ->
                callbacks.onAddConfiguredGoal(configuredGoal)
                activeSheet = null
            },
            onConfirmEdit = { existingId, updatedGoal ->
                callbacks.onUpdateGoal(existingId) { updatedGoal }
                activeSheet = null
            }
        )
    }
}

@Composable
private fun CompactPlanGoalRow(
    index: Int,
    goal: DraftGoal,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val deleteInteractionSource = remember { MutableInteractionSource() }
    val isDeletePressed by deleteInteractionSource.collectIsPressedAsState()
    val isDeleteHovered by deleteInteractionSource.collectIsHoveredAsState()
    val deleteTint by animateColorAsState(
        targetValue = if (isDeletePressed || isDeleteHovered) TerracottaError else MutedSageOnSurfaceVariant,
        animationSpec = tween(durationMillis = 140),
        label = "plan_goal_delete_tint"
    )

    val (primaryMetric, secondaryMetric) = formatGoalBriefParts(goal)
    val displayName = normalizeGoalDisplayName(goal)

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal_catalog_added_item_$index")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GoalTypeVisualBadge(type = goal.goalCategory, size = 44.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(primaryMetric)
                        }
                        if (!secondaryMetric.isNullOrBlank()) {
                            withStyle(
                                SpanStyle(
                                    color = MutedSageOnSurfaceVariant,
                                    fontWeight = FontWeight.Normal
                                )
                            ) {
                                append(" · ")
                                append(secondaryMetric)
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("goal_catalog_added_edit_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Изменить цель",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    interactionSource = deleteInteractionSource,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("goal_catalog_added_delete_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Удалить цель",
                        tint = deleteTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogGoalHorizontalRow(
    category: GoalCategoryType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) MintSageContainer.copy(alpha = 0.45f) else PureCardSurface,
        animationSpec = tween(durationMillis = 140),
        label = "catalog_row_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isPressed) EmeraldPrimary else InputUnfocusedOutline.copy(alpha = 0.78f),
        animationSpec = tween(durationMillis = 140),
        label = "catalog_row_border"
    )
    val plusBgColor by animateColorAsState(
        targetValue = if (isPressed) EmeraldPrimary else WarmStoneSurfaceVariant.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 140),
        label = "catalog_row_plus_bg"
    )
    val plusIconColor by animateColorAsState(
        targetValue = if (isPressed) IvoryOnPrimary else EmeraldPrimary,
        animationSpec = tween(durationMillis = 140),
        label = "catalog_row_plus_fg"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("goal_catalog_tile_${category.code}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoalTypeVisualBadge(type = category, size = 56.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 2
                )
                Text(
                    text = category.shortHint,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 2
                )
            }

            Surface(
                shape = CircleShape,
                color = plusBgColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Добавить ${category.title}",
                        tint = plusIconColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalConfigureBottomSheet(
    mode: GoalSheetMode,
    state: OnboardingFormState,
    onDismiss: () -> Unit,
    onConfirmAdd: (DraftGoal) -> Unit,
    onConfirmEdit: (Long, DraftGoal) -> Unit
) {
    val isEdit = mode is GoalSheetMode.EditExisting
    val initialDraft = when (mode) {
        is GoalSheetMode.AddNew -> mode.draft
        is GoalSheetMode.EditExisting -> mode.draft
    }
    var draft by remember(mode) { mutableStateOf(initialDraft) }
    var sheetError by remember(mode) { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val sheetTitle = if (isEdit) {
        normalizeGoalDisplayName(draft)
    } else {
        draft.goalCategory.title
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureCardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("goal_configure_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoalTypeVisualBadge(type = draft.goalCategory, size = 44.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = sheetTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        color = EmeraldPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = draft.goalCategory.shortHint,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp
                        ),
                        color = MutedSageOnSurfaceVariant,
                        maxLines = 2
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("goal_sheet_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрыть",
                        tint = MutedSageOnSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(color = SubtleHairlineOutline)

            GoalDetailEditorCard(
                goal = draft,
                state = state,
                onGoalChange = { updated ->
                    draft = updated
                    sheetError = null
                }
            )

            if (!sheetError.isNullOrBlank()) {
                Text(
                    text = sheetError!!,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = TerracottaError,
                    modifier = Modifier.testTag("goal_sheet_error_text")
                )
            }

            Button(
                onClick = {
                    val prepared = if (draft.goalCategory == GoalCategoryType.CUSTOM) {
                        draft.copy(name = OnboardingFormatters.capitalizeFirstLetter(draft.name.trim()))
                    } else {
                        draft
                    }
                    when {
                        prepared.goalCategory == GoalCategoryType.CUSTOM && prepared.name.isBlank() -> {
                            sheetError = "Укажите название цели"
                        }
                        !SmartGoalAdvisorEngine.isGoalValid(prepared) -> {
                            sheetError = "Укажите корректную сумму и срок цели"
                        }
                        else -> {
                            when (mode) {
                                is GoalSheetMode.AddNew -> onConfirmAdd(prepared)
                                is GoalSheetMode.EditExisting -> onConfirmEdit(mode.existingId, prepared)
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = IvoryOnPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("goal_sheet_confirm_btn")
            ) {
                Text(
                    text = if (isEdit) "Сохранить изменения" else "Добавить в план",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1
                )
            }
        }
    }
}

private fun normalizeGoalDisplayName(goal: DraftGoal): String {
    val trimmed = goal.name.trim()
    if (trimmed.isEmpty()) return goal.goalCategory.title
    if (trimmed.startsWith("Образование:", ignoreCase = true)) {
        val afterColon = trimmed.substringAfter(":").trim()
        val normalizedChild = OnboardingFormatters.capitalizeFirstLetter(afterColon)
        return if (normalizedChild.isNotEmpty()) "Образование: $normalizedChild" else "Образование ребёнка"
    }
    return OnboardingFormatters.capitalizeFirstLetter(trimmed)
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
            color = PureCardSurface.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        SubtleHairlineOutline
                    )
                )
            ),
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

                OutlinedButton(
                    onClick = { callbacks.onRemoveGoal(goal.id) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("goal_editor_delete_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить цель",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Удалить цель", color = MaterialTheme.colorScheme.error)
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
                                maxLines = 2,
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
            Text("Выбрать главную цель")
        }
    }
}

private fun formatGoalBriefParts(goal: DraftGoal): Pair<String, String?> {
    val term = goal.termYearsText.toIntOrNull()
    val termLabel = term?.let { "$it ${SmartGoalAdvisorEngine.yearsWord(it)}" }
    return when (goal.goalCategory) {
        GoalCategoryType.RETIREMENT -> {
            val startAge = goal.details.startAgeText.trim()
            val badge = when {
                startAge.isNotBlank() -> "с $startAge лет"
                termLabel != null -> termLabel
                else -> null
            }
            "${OnboardingFormatters.formatRub(goal.targetAmount)}/мес" to badge
        }
        GoalCategoryType.PASSIVE_INCOME -> {
            val startAge = goal.details.startAgeText.trim()
            val badge = termLabel ?: startAge.takeIf { it.isNotBlank() }?.let { "с $it лет" }
            "${OnboardingFormatters.formatRub(goal.targetAmount)}/мес" to badge
        }
        GoalCategoryType.CAPITAL_PRESERVE -> {
            val amountLabel = if (goal.initialCapital > 0.0) {
                OnboardingFormatters.formatRub(goal.initialCapital)
            } else if ((goal.monthlyReplenishment ?: 0.0) > 0.0) {
                "+${OnboardingFormatters.formatRub(goal.monthlyReplenishment ?: 0.0)}/мес"
            } else {
                "Капитал"
            }
            amountLabel to termLabel
        }
        else -> {
            OnboardingFormatters.formatRub(goal.targetAmount) to termLabel
        }
    }
}

private fun formatGoalBriefDetails(goal: DraftGoal): String {
    val (primary, secondary) = formatGoalBriefParts(goal)
    return if (secondary.isNullOrBlank()) primary else "$primary • $secondary"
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
