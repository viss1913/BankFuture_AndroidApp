package com.example.ui.onboarding.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.LocalOnboardingFocusAutoScroll
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InputUnfocusedOutline
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

private data class EducationCostPreset(
    val id: String,
    val title: String,
    val amountLabel: String,
    val annualLabel: String,
    val rawDigits: String
)

private val EducationFiveYearPresets = listOf(
    EducationCostPreset(
        id = "region",
        title = "Регион",
        amountLabel = "1 250 000 ₽",
        annualLabel = "~250 тыс. ₽/год",
        rawDigits = "1250000"
    ),
    EducationCostPreset(
        id = "moscow_spb",
        title = "Москва / СПб",
        amountLabel = "2 500 000 ₽",
        annualLabel = "~500 тыс. ₽/год",
        rawDigits = "2500000"
    ),
    EducationCostPreset(
        id = "top_uni",
        title = "Топ-вузы",
        amountLabel = "5 000 000 ₽",
        annualLabel = "~1 млн ₽/год",
        rawDigits = "5000000"
    )
)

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
                EditorialGoalField(
                    label = "Начальный капитал",
                    value = goal.initialCapitalText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(initialCapitalText = raw.filter { it.isDigit() }.take(11)))
                    },
                    placeholder = "Например, 5 000 000",
                    suffix = "₽",
                    visualTransformation = thousandMask,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    testTag = "goal_editor_initial_input"
                )

                EditorialGoalField(
                    label = "Срок (лет)",
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
                    },
                    placeholder = "10",
                    suffix = "лет",
                    visualTransformation = VisualTransformation.None,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    testTag = "goal_editor_term_input"
                )

                EditorialGoalField(
                    label = "Пополнение в месяц",
                    value = goal.monthlyReplenishmentText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(monthlyReplenishmentText = raw.filter { it.isDigit() }.take(10)))
                    },
                    placeholder = "0",
                    suffix = "₽/мес",
                    visualTransformation = thousandMask,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    testTag = "goal_editor_monthly_input"
                )
            }

            GoalCategoryType.RETIREMENT -> {
                val startAgeText = goal.details.startAgeText.ifBlank {
                    if (state.gender == "female") "60" else "65"
                }
                val termYears = goal.termYearsText.toIntOrNull() ?: goal.goalCategory.defaultTermYears

                EditorialGoalField(
                    label = "Желаемый доход",
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }.take(10)))
                    },
                    placeholder = "Например, 150 000",
                    suffix = "₽/мес",
                    visualTransformation = thousandMask,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    testTag = "goal_editor_amount_input"
                )

                // Read-only static horizon note — retirement horizon is calculated automatically
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmStoneSurfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_editor_fixed_horizon_info")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MutedSageOnSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Горизонт цели: $termYears ${SmartGoalAdvisorEngine.yearsWord(termYears)} (автоматически до выхода на пенсию в $startAgeText лет)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }
            }

            GoalCategoryType.PASSIVE_INCOME -> {
                val termYears = goal.termYearsText.toIntOrNull()
                val startAgeHint = if (state.age != null && termYears != null && termYears > 0) {
                    "Ориентир: старт с ${state.age + termYears} лет"
                } else {
                    null
                }

                EditorialGoalField(
                    label = "Желаемый доход",
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }.take(10)))
                    },
                    placeholder = "Например, 140 000",
                    suffix = "₽/мес",
                    visualTransformation = thousandMask,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    testTag = "goal_editor_amount_input"
                )

                EditorialGoalField(
                    label = "Срок (лет)",
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        val cleanTerm = raw.filter { it.isDigit() }.take(2)
                        val parsedTerm = cleanTerm.toIntOrNull()
                        val updatedDetails = if (state.age != null && parsedTerm != null && parsedTerm > 0) {
                            goal.details.copy(startAgeText = (state.age + parsedTerm).toString())
                        } else {
                            goal.details
                        }
                        onGoalChange(
                            goal.copy(
                                termYearsText = cleanTerm,
                                details = updatedDetails
                            )
                        )
                    },
                    placeholder = "14",
                    suffix = "лет",
                    helperText = startAgeHint,
                    visualTransformation = VisualTransformation.None,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    testTag = "goal_editor_term_input"
                )
            }

            GoalCategoryType.CHILD_EDUCATION -> {
                ChildEducationGoalFields(
                    goal = goal,
                    thousandMask = thousandMask,
                    onGoalChange = onGoalChange,
                    showPresetsCaption = true,
                    amountTestTag = "goal_editor_amount_input",
                    termTestTag = "goal_editor_term_input",
                    presetTagPrefix = "edu_preset"
                )
            }

            GoalCategoryType.CUSTOM -> {
                EditorialGoalField(
                    label = "Название цели",
                    value = goal.name,
                    onValueChange = { v -> onGoalChange(goal.copy(name = v.take(60))) },
                    placeholder = "Например, Дом у моря",
                    suffix = null,
                    visualTransformation = VisualTransformation.None,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                    testTag = "goal_editor_name_input"
                )

                EditorialGoalField(
                    label = "Стоимость",
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }.take(11)))
                    },
                    placeholder = "Например, 1 000 000",
                    suffix = "₽",
                    visualTransformation = thousandMask,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    testTag = "goal_editor_amount_input"
                )

                EditorialGoalField(
                    label = "Срок (лет)",
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
                    },
                    placeholder = "5",
                    suffix = "лет",
                    visualTransformation = VisualTransformation.None,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    testTag = "goal_editor_term_input"
                )
            }

            else -> {
                val amountLabel = when (category) {
                    GoalCategoryType.MORTGAGE_DOWN_PAYMENT -> "Первый взнос"
                    GoalCategoryType.CAPITAL, GoalCategoryType.LEGACY -> "Целевая сумма"
                    else -> "Стоимость"
                }

                EditorialGoalField(
                    label = amountLabel,
                    value = goal.targetAmountText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }.take(11)))
                    },
                    placeholder = "Например, 2 500 000",
                    suffix = "₽",
                    visualTransformation = thousandMask,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    testTag = "goal_editor_amount_input"
                )

                EditorialGoalField(
                    label = "Срок (лет)",
                    value = goal.termYearsText,
                    onValueChange = { raw ->
                        onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
                    },
                    placeholder = "5",
                    suffix = "лет",
                    visualTransformation = VisualTransformation.None,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    testTag = "goal_editor_term_input"
                )
            }
        }
    }
}

@Composable
fun ChildEducationMultiEditor(
    childGoals: List<DraftGoal>,
    onChildGoalChange: (Long, DraftGoal) -> Unit,
    modifier: Modifier = Modifier
) {
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        childGoals.forEachIndexed { idx, childGoal ->
            key(childGoal.id) {
                val rawChildName = childGoal.details.childName.ifBlank {
                    childGoal.name.removePrefix("Образование:").trim()
                }
                val displayChildName = OnboardingFormatters.capitalizeFirstLetter(rawChildName)
                    .ifBlank { "Ребёнок ${idx + 1}" }
                val childAge = childGoal.details.childAge
                val childTerm = childGoal.termYearsText.toIntOrNull()
                    ?: GoalCategoryType.CHILD_EDUCATION.defaultTermYears
                val childHeader = if (childAge != null) {
                    "$displayChildName · сейчас ${OnboardingFormatters.formatChildAgeBadge(childAge)}"
                } else {
                    displayChildName
                }
                val childTermHint = if (childAge != null) {
                    val defaultTo18 = (SmartGoalAdvisorEngine.config.educationStartAge - childAge).coerceAtLeast(1)
                    if (childTerm == defaultTo18) {
                        "До 18 лет: $childTerm ${SmartGoalAdvisorEngine.yearsWord(childTerm)}"
                    } else {
                        "Срок цели: $childTerm ${SmartGoalAdvisorEngine.yearsWord(childTerm)}"
                    }
                } else {
                    null
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AlabasterBackground.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_edu_child_editor_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = BrassSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = childHeader,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = EmeraldPrimary
                                )
                                if (childTermHint != null) {
                                    Text(
                                        text = childTermHint,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = MutedSageOnSurfaceVariant
                                    )
                                }
                            }
                        }

                        ChildEducationGoalFields(
                            goal = childGoal,
                            thousandMask = thousandMask,
                            onGoalChange = { updated -> onChildGoalChange(childGoal.id, updated) },
                            showPresetsCaption = false,
                            amountTestTag = "goal_edu_child_amount_$idx",
                            termTestTag = "goal_edu_child_term_$idx",
                            presetTagPrefix = "edu_child_${idx}_preset"
                        )
                    }
                }
            }
        }

        Text(
            text = "Ориентир за 5 лет обучения в текущих ценах. Можно указать любую свою сумму",
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.5.sp
            ),
            color = MutedSageOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
internal fun ChildEducationGoalFields(
    goal: DraftGoal,
    thousandMask: ThousandSeparatorVisualTransformation,
    onGoalChange: (DraftGoal) -> Unit,
    showPresetsCaption: Boolean,
    amountTestTag: String,
    termTestTag: String,
    presetTagPrefix: String
) {
    val perYearHint = OnboardingFormatters.formatEducationPerYearHint(goal.targetAmount)
    val childAge = goal.details.childAge
    val termHelper = childAge?.let {
        "Сейчас ребёнку ${OnboardingFormatters.formatChildAgeBadge(it)} • ориентир к ${SmartGoalAdvisorEngine.config.educationStartAge} годам"
    }

    EditorialGoalField(
        label = "Стоимость обучения (за 5 лет)",
        value = goal.targetAmountText,
        onValueChange = { raw ->
            onGoalChange(goal.copy(targetAmountText = raw.filter { it.isDigit() }.take(11)))
        },
        placeholder = "Например, 2 500 000",
        suffix = "₽",
        helperText = perYearHint,
        visualTransformation = thousandMask,
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Next,
        testTag = amountTestTag
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EducationFiveYearPresets.forEach { preset ->
            val isSelected = goal.targetAmountText.replace(" ", "") == preset.rawDigits
            EducationPresetChip(
                preset = preset,
                selected = isSelected,
                onClick = {
                    onGoalChange(goal.copy(targetAmountText = preset.rawDigits))
                },
                modifier = Modifier.testTag("${presetTagPrefix}_${preset.id}")
            )
        }

        if (showPresetsCaption) {
            Text(
                text = "Ориентир за 5 лет обучения в текущих ценах. Можно указать любую свою сумму",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp
                ),
                color = MutedSageOnSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, top = 2.dp)
            )
        }
    }

    EditorialGoalField(
        label = "Срок до поступления (лет)",
        value = goal.termYearsText,
        onValueChange = { raw ->
            onGoalChange(goal.copy(termYearsText = raw.filter { it.isDigit() }.take(2)))
        },
        placeholder = "10",
        suffix = "лет",
        helperText = termHelper,
        visualTransformation = VisualTransformation.None,
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Done,
        testTag = termTestTag
    )
}

@Composable
private fun EducationPresetChip(
    preset: EducationCostPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MintSageContainer.copy(alpha = 0.72f) else PureCardSurface,
        animationSpec = tween(durationMillis = 150),
        label = "edu_preset_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else InputUnfocusedOutline,
        animationSpec = tween(durationMillis = 150),
        label = "edu_preset_border"
    )
    val titleColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else CharcoalOnBackground,
        animationSpec = tween(durationMillis = 150),
        label = "edu_preset_title"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${preset.title} · ${preset.amountLabel}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = titleColor
            )
            Text(
                text = "(${preset.annualLabel})",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                ),
                color = if (selected) EmeraldPrimary.copy(alpha = 0.85f) else MutedSageOnSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditorialGoalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    suffix: String?,
    visualTransformation: VisualTransformation,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    testTag: String,
    helperText: String? = null,
    modifier: Modifier = Modifier
) {
    val autoScroll = LocalOnboardingFocusAutoScroll.current
    var isFocused by remember { mutableStateOf(false) }
    var fieldCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { fieldCoords = it },
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MutedSageOnSurfaceVariant,
            maxLines = 1
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = PureCardSurface,
            border = BorderStroke(
                width = if (isFocused) 1.6.dp else 1.dp,
                color = if (isFocused) EmeraldPrimary else InputUnfocusedOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp
                            ),
                            color = MutedSageOnSurfaceVariant.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CharcoalOnBackground
                        ),
                        visualTransformation = visualTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = keyboardType,
                            imeAction = imeAction
                        ),
                        cursorBrush = SolidColor(EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                val nowFocused = focusState.isFocused
                                if (nowFocused != isFocused) {
                                    isFocused = nowFocused
                                    autoScroll?.onFieldFocusChanged(nowFocused, fieldCoords, 12.dp)
                                }
                            }
                            .testTag(testTag)
                    )
                }

                if (!suffix.isNullOrBlank()) {
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = if (isFocused || value.isNotEmpty()) EmeraldPrimary else MutedSageOnSurfaceVariant
                    )
                }
            }
        }

        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = EmeraldPrimary.copy(alpha = 0.85f),
                modifier = Modifier
                    .padding(start = 2.dp)
                    .testTag("goal_editor_term_helper")
            )
        }
    }
}
