package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientRawGoalDto
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.GoalEditHelper
import com.example.ui.dashboard.GoalEditSubmission
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.termLabelRu
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.util.OnboardingFormatters
import kotlin.math.roundToLong

private data class NewGoalPreset(
    val goalTypeId: Int,
    val label: String,
    val defaultName: String,
    val defaultTarget: Long,
    val defaultTermMonths: Int,
    val defaultMonthly: Long = 0L
)

private val NEW_GOAL_PRESETS = listOf(
    NewGoalPreset(4, "Накопление", "Крупная покупка", 2_000_000L, 48),
    NewGoalPreset(4, "Квартира", "Покупка квартиры", 7_000_000L, 84),
    NewGoalPreset(4, "Авто", "Автомобиль", 2_500_000L, 36),
    NewGoalPreset(1, "Пенсия", "Достойная пенсия", 120_000L, 240),
    NewGoalPreset(2, "Пассивный доход", "Пассивный доход", 100_000L, 120),
    NewGoalPreset(7, "Финрезерв", "Финансовый резерв", 300_000L, 12),
    NewGoalPreset(5, "Защита жизни", "Защита жизни и семьи", 3_000_000L, 120, defaultMonthly = 3_000L),
    NewGoalPreset(3, "Инвестиции", "Рост капитала", 0L, 60, defaultMonthly = 25_000L),
    NewGoalPreset(11, "Наследство", "Наследственный капитал", 5_000_000L, 180)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalEditModalDialog(
    isAddMode: Boolean = false,
    goalIndex: Int,
    goal: CalculatedGoalResultDto?,
    rawGoal: ClientRawGoalDto?,
    canDelete: Boolean = false,
    defaultRiskProfile: String?,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (GoalEditSubmission) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDiscussGoalWithAthena: ((goalId: Int, goalName: String) -> Unit)? = null
) {
    val initialTypeId = remember(isAddMode, goal, rawGoal) {
        if (isAddMode || goal == null) 4 else GoalEditHelper.resolveGoalTypeId(goal, rawGoal)
    }
    var selectedTypeId by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableIntStateOf(initialTypeId)
    }

    val isLife = GoalEditHelper.isLifeGoal(selectedTypeId, if (isAddMode) null else goal?.goalType)
    val isReserve = GoalEditHelper.isReserveGoal(selectedTypeId, if (isAddMode) null else goal?.goalType)
    val isIncome = GoalEditHelper.isIncomeGoal(selectedTypeId, if (isAddMode) null else goal?.goalType)
    val isInvestmentGrowth = GoalEditHelper.isInvestmentGrowthGoal(selectedTypeId, if (isAddMode) null else goal?.goalType)
    val canEditRisk = GoalEditHelper.isRiskProfileEditable(selectedTypeId, if (isAddMode) null else goal?.goalType)

    val initialName = remember(isAddMode, goal, goalIndex) {
        if (isAddMode || goal == null) {
            NEW_GOAL_PRESETS.first().defaultName
        } else {
            goal.goalName?.takeIf { it.isNotBlank() } ?: rawGoal?.name ?: "Цель #${goalIndex + 1}"
        }
    }
    val initialCapVal = remember(isAddMode, goal, rawGoal) {
        if (isAddMode || goal == null) 0.0
        else PortfolioAnalytics.effectiveInitialCapital(goal).takeIf { it > 0.0 }
            ?: (rawGoal?.initialCapital ?: 0.0)
    }
    val initialMonthlyVal = remember(isAddMode, goal, rawGoal) {
        if (isAddMode || goal == null) 0.0
        else PortfolioAnalytics.effectiveMonthlyReplenishment(goal).takeIf { it > 0.0 }
            ?: (rawGoal?.monthlyReplenishment ?: 0.0)
    }
    val initialTermMonths = remember(isAddMode, goal, rawGoal) {
        if (isAddMode || goal == null) NEW_GOAL_PRESETS.first().defaultTermMonths
        else (goal.termMonths ?: goal.summary?.targetMonths ?: rawGoal?.termMonths ?: 12).coerceIn(1, 720)
    }
    val initialDesiredIncomeVal = remember(isAddMode, goal, rawGoal) {
        if (isAddMode || goal == null) 100_000.0
        else (goal.summary?.desiredMonthlyIncome
            ?: goal.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
            ?: rawGoal?.targetAmount?.takeIf { isIncome }
            ?: 100_000.0).coerceAtLeast(0.0)
    }
    val initialTargetAmountVal = remember(isAddMode, goal, rawGoal) {
        if (isAddMode || goal == null) {
            NEW_GOAL_PRESETS.first().defaultTarget.toDouble()
        } else {
            when {
                isLife -> goal.summary?.targetCoverage
                    ?: goal.nsjCalculation?.totalLimit
                    ?: rawGoal?.targetAmount
                    ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
                else -> PortfolioAnalytics.effectiveGoalCostInitial(goal)
                    ?: rawGoal?.targetAmount
                    ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
            }.coerceAtLeast(0.0)
        }
    }
    val initialRiskThree = remember(isAddMode, goal, rawGoal, defaultRiskProfile) {
        RiskProfileAdvisor.foldToThreeLevels(
            (if (isAddMode) null else goal?.riskProfile)
                ?: rawGoal?.riskProfile
                ?: defaultRiskProfile
                ?: "BALANCED"
        )
    }

    var nameText by remember(isAddMode, goal?.goalId, goalIndex) { mutableStateOf(initialName) }
    var initialCapitalText by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableStateOf(initialCapVal.roundToLong().toString())
    }
    var targetAmountText by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableStateOf(initialTargetAmountVal.roundToLong().toString())
    }
    var desiredIncomeText by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableStateOf(initialDesiredIncomeVal.roundToLong().toString())
    }
    var termMonthsText by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableStateOf(initialTermMonths.toString())
    }
    var monthlyText by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableStateOf(
            if (isAddMode) {
                ""
            } else if (initialMonthlyVal > 0.0) {
                initialMonthlyVal.roundToLong().toString()
            } else if (isLife || isInvestmentGrowth) {
                "0"
            } else {
                ""
            }
        )
    }
    var monthlyManuallyEdited by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableStateOf(isLife || isInvestmentGrowth)
    }
    var selectedRisk by remember(isAddMode, goal?.goalId, goalIndex) {
        mutableStateOf(if (canEditRisk) initialRiskThree else "CONSERVATIVE")
    }
    var validationError by remember(isAddMode, goal?.goalId, goalIndex) { mutableStateOf<String?>(null) }
    var confirmDeleteStep by remember(isAddMode, goal?.goalId, goalIndex) { mutableStateOf(false) }

    val parsedTermMonths = termMonthsText.filter { it.isDigit() }.toIntOrNull()
    val termPreviewLabel = parsedTermMonths?.takeIf { it in 1..720 }?.let { months ->
        "${termLabelRu(months)} (до ${PresentationInsightsEngine.targetYearForMonths(months)} г.)"
    }

    val quickTermPresets = remember(isReserve, isLife, isIncome) {
        when {
            isReserve -> listOf(6 to "6 мес", 12 to "1 год", 24 to "2 года", 36 to "3 года")
            isLife -> listOf(60 to "5 лет", 120 to "10 лет", 180 to "15 лет", 240 to "20 лет")
            isIncome -> listOf(60 to "5 лет", 120 to "10 лет", 180 to "15 лет", 240 to "20 лет", 300 to "25 лет")
            else -> listOf(12 to "1 год", 24 to "2 года", 36 to "3 года", 60 to "5 лет", 120 to "10 лет", 180 to "15 лет")
        }
    }

    val endCapitalNow = remember(goal) { goal?.let(PortfolioAnalytics::effectiveTargetOrProjectedCapital) ?: 0.0 }
    val yieldNow = remember(goal) { goal?.let(PortfolioAnalytics::effectiveGoalYieldPercent) }
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = AlabasterBackground,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 720.dp)
                .testTag(if (isAddMode) "goal_add_modal_dialog" else "goal_edit_modal_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Editorial Dark Emerald Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0A2C20), EmeraldPrimary, Color(0xFF154735))
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.6.dp, Color(0xFFE6CA8B).copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = PortfolioAnalytics.goalTypeLabelRu(
                                            if (isAddMode) null else goal?.goalType,
                                            selectedTypeId
                                        ).uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            letterSpacing = 0.6.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color(0xFFF6D58E),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                if (!isAddMode) {
                                    yieldNow?.takeIf { it > 0.0 }?.let { y ->
                                        Text(
                                            text = "~${OnboardingFormatters.formatPercent(y)} год.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IvoryOnPrimary.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isAddMode) "Новая финансовая цель" else "Параметры цели",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = IvoryOnPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { if (!isSubmitting) onDismiss() },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("goal_edit_close_btn")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Закрыть окно",
                                        tint = IvoryOnPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrollable Form Content
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick category preset selector in ADD mode
                    if (isAddMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Тип цели",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = CharcoalOnBackground
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NEW_GOAL_PRESETS.forEach { preset ->
                                    val selected = selectedTypeId == preset.goalTypeId &&
                                        nameText == preset.defaultName
                                    Surface(
                                        onClick = {
                                            if (!isSubmitting) {
                                                selectedTypeId = preset.goalTypeId
                                                nameText = preset.defaultName
                                                termMonthsText = preset.defaultTermMonths.toString()
                                                if (GoalEditHelper.isIncomeGoal(preset.goalTypeId)) {
                                                    desiredIncomeText = preset.defaultTarget.toString()
                                                } else if (!GoalEditHelper.isInvestmentGrowthGoal(preset.goalTypeId)) {
                                                    targetAmountText = preset.defaultTarget.toString()
                                                }
                                                if (preset.defaultMonthly > 0L) {
                                                    monthlyText = preset.defaultMonthly.toString()
                                                    monthlyManuallyEdited = true
                                                } else {
                                                    monthlyText = ""
                                                    monthlyManuallyEdited = false
                                                }
                                                if (!GoalEditHelper.isRiskProfileEditable(preset.goalTypeId)) {
                                                    selectedRisk = "CONSERVATIVE"
                                                }
                                                validationError = null
                                            }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) EmeraldPrimary else PureCardSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) EmeraldPrimary else SubtleHairlineOutline
                                        ),
                                        modifier = Modifier.testTag("goal_add_preset_${preset.label}")
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) IvoryOnPrimary else CharcoalOnBackground,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (goal != null) {
                        CurrentGoalSnapshotCard(
                            goal = goal,
                            isLife = isLife,
                            isIncome = isIncome,
                            endCapital = endCapitalNow,
                            currentMonthly = initialMonthlyVal
                        )
                    }

                    InlineFeedbackBanner(message = validationError ?: errorMessage)

                    // Goal Name
                    GoalModalTextField(
                        value = nameText,
                        onValueChange = {
                            nameText = it
                            validationError = null
                        },
                        label = "Название цели",
                        keyboardType = KeyboardType.Text,
                        enabled = !isSubmitting,
                        testTag = "goal_edit_name_input"
                    )

                    // Initial Capital (for all non-LIFE goals)
                    if (!isLife) {
                        GoalModalTextField(
                            value = initialCapitalText,
                            onValueChange = {
                                initialCapitalText = digitsOnly(it)
                                validationError = null
                            },
                            label = "Текущий (стартовый) капитал, ₽",
                            supportingText = formatRubHint(initialCapitalText),
                            keyboardType = KeyboardType.Number,
                            visualTransformation = thousandMask,
                            enabled = !isSubmitting,
                            testTag = "goal_edit_initial_capital_input"
                        )
                    }

                    // Target Cost / Desired Monthly Income / Insurance Coverage
                    if (isIncome) {
                        GoalModalTextField(
                            value = desiredIncomeText,
                            onValueChange = {
                                desiredIncomeText = digitsOnly(it)
                                validationError = null
                            },
                            label = "Желаемый доход в месяц (в текущих ценах), ₽",
                            supportingText = formatRubHint(desiredIncomeText, suffix = "/мес"),
                            keyboardType = KeyboardType.Number,
                            visualTransformation = thousandMask,
                            enabled = !isSubmitting,
                            testTag = "goal_edit_desired_income_input"
                        )
                    } else if (!isInvestmentGrowth) {
                        val targetFieldLabel = when {
                            isLife -> "Страховая защита (покрытие), ₽"
                            isReserve -> "Целевой размер резерва, ₽"
                            else -> "Стоимость цели (в текущих ценах), ₽"
                        }
                        GoalModalTextField(
                            value = targetAmountText,
                            onValueChange = {
                                targetAmountText = digitsOnly(it)
                                validationError = null
                            },
                            label = targetFieldLabel,
                            supportingText = formatRubHint(targetAmountText),
                            keyboardType = KeyboardType.Number,
                            visualTransformation = thousandMask,
                            enabled = !isSubmitting,
                            testTag = "goal_edit_target_amount_input"
                        )
                    }

                    // Term (months + quick preset chips)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoalModalTextField(
                            value = termMonthsText,
                            onValueChange = {
                                termMonthsText = digitsOnly(it, maxLen = 3)
                                validationError = null
                            },
                            label = "Срок (в месяцах)",
                            supportingText = termPreviewLabel ?: "Укажите срок от 1 до 720 месяцев",
                            keyboardType = KeyboardType.Number,
                            enabled = !isSubmitting,
                            testTag = "goal_edit_term_months_input"
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickTermPresets.forEach { (monthsPreset, label) ->
                                val selected = parsedTermMonths == monthsPreset
                                Surface(
                                    onClick = {
                                        if (!isSubmitting) {
                                            termMonthsText = monthsPreset.toString()
                                            validationError = null
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) EmeraldPrimary else PureCardSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) EmeraldPrimary else SubtleHairlineOutline
                                    ),
                                    modifier = Modifier.testTag("goal_edit_term_chip_$monthsPreset")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) IvoryOnPrimary else CharcoalOnBackground,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Monthly Replenishment (always editable + quick +/- chips and Auto mode)
                    val monthlyFieldLabel = when {
                        isLife -> "Ежемесячный взнос НСЖ, ₽/мес"
                        isInvestmentGrowth -> "Ежемесячное пополнение, ₽/мес"
                        else -> "Пополнение в месяц, ₽/мес"
                    }
                    val monthlySupportText = when {
                        isLife || isInvestmentGrowth -> formatRubHint(monthlyText, suffix = "/мес")
                        monthlyText.isBlank() -> "Авторасчёт сервером по стоимости и сроку цели"
                        monthlyManuallyEdited -> "${formatRubHint(monthlyText, suffix = "/мес") ?: ""} • задано вручную — план пересчитается от этой суммы"
                        else -> "${formatRubHint(monthlyText, suffix = "/мес") ?: ""} • текущее значение (измените для ручного пересчёта)"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoalModalTextField(
                            value = monthlyText,
                            onValueChange = {
                                val clean = digitsOnly(it)
                                monthlyText = clean
                                monthlyManuallyEdited = clean.isNotBlank() || isLife || isInvestmentGrowth
                                validationError = null
                            },
                            label = monthlyFieldLabel,
                            supportingText = monthlySupportText,
                            placeholder = if (!isLife && !isInvestmentGrowth) "Авторасчёт по стоимости и сроку" else null,
                            keyboardType = KeyboardType.Number,
                            visualTransformation = thousandMask,
                            enabled = !isSubmitting,
                            testTag = "goal_edit_monthly_input"
                        )

                        val currentMonthlyParsed = monthlyText.filter { it.isDigit() }.toLongOrNull() ?: 0L
                        val monthlyDeltaPresets = listOf(
                            -10_000L to "−10 тыс.",
                            -5_000L to "−5 тыс.",
                            5_000L to "+5 тыс.",
                            10_000L to "+10 тыс."
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            monthlyDeltaPresets.forEach { (delta, label) ->
                                Surface(
                                    onClick = {
                                        if (!isSubmitting) {
                                            val updated = (currentMonthlyParsed + delta).coerceAtLeast(0L)
                                            monthlyText = updated.toString()
                                            monthlyManuallyEdited = true
                                            validationError = null
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = PureCardSurface,
                                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                                    modifier = Modifier.testTag("goal_edit_monthly_delta_$delta")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = CharcoalOnBackground,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            if (!isLife && !isInvestmentGrowth) {
                                val isAutoSelected = !monthlyManuallyEdited && monthlyText.isBlank()
                                Surface(
                                    onClick = {
                                        if (!isSubmitting) {
                                            monthlyText = ""
                                            monthlyManuallyEdited = false
                                            validationError = null
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isAutoSelected) EmeraldPrimary else MintSageContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAutoSelected) EmeraldPrimary else EmeraldPrimary.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.testTag("goal_edit_monthly_auto_chip")
                                ) {
                                    Text(
                                        text = "Авторасчёт",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isAutoSelected) IvoryOnPrimary else EmeraldPrimary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Risk Profile selector
                    if (canEditRisk) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Риск-профиль цели",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = CharcoalOnBackground
                            )
                            val options = listOf(
                                "CONSERVATIVE" to "Консерв.",
                                "BALANCED" to "Сбалансир.",
                                "AGGRESSIVE" to "Агрессив."
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                options.forEach { (code, label) ->
                                    val isSelected = selectedRisk.equals(code, ignoreCase = true)
                                    Surface(
                                        onClick = { if (!isSubmitting) selectedRisk = code },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) EmeraldPrimary else PureCardSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) EmeraldPrimary else SubtleHairlineOutline
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("goal_edit_risk_$code")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) IvoryOnPrimary else CharcoalOnBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Notice explaining full-plan backend recalculation
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintSageContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = "Пересчёт выполняется по всему финансовому плану: обновятся показатели всех целей, итоговый портфель и ежемесячная нагрузка.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalOnBackground
                            )
                        }
                    }

                    // Discuss this specific goal with Athena (passes goal_id to advisor chat)
                    val discussGoalId = goal?.goalId?.takeIf { it > 0 }
                    if (!isAddMode && discussGoalId != null && onDiscussGoalWithAthena != null) {
                        OutlinedButton(
                            onClick = {
                                onDiscussGoalWithAthena(
                                    discussGoalId,
                                    nameText.trim().ifBlank { goal.goalName ?: "Цель #$discussGoalId" }
                                )
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("goal_edit_discuss_athena_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Обсудить эту цель с Афиной",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldPrimary
                            )
                        }
                    }

                    // 2-step safe Delete Goal section in EDIT mode
                    if (!isAddMode && canDelete && onDelete != null) {
                        if (!confirmDeleteStep) {
                            TextButton(
                                onClick = { confirmDeleteStep = true },
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("goal_edit_delete_prompt_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = TerracottaError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Удалить эту цель из плана",
                                    color = TerracottaError
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TerracottaError.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.40f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Удалить цель «${nameText.ifBlank { "Цель" }}» и пересчитать оставшийся план?",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = TerracottaError
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { confirmDeleteStep = false },
                                            enabled = !isSubmitting,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Нет")
                                        }
                                        Button(
                                            onClick = onDelete,
                                            enabled = !isSubmitting,
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TerracottaError,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("goal_edit_delete_confirm_btn")
                                        ) {
                                            Text("Удалить")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SubtleHairlineOutline)

                // Sticky Action Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PureCardSurface)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("goal_edit_cancel_btn")
                    ) {
                        Text("Отмена")
                    }

                    Button(
                        onClick = {
                            val cleanName = nameText.trim()
                            if (cleanName.isBlank()) {
                                validationError = "Укажите название цели"
                                return@Button
                            }
                            val term = termMonthsText.filter { it.isDigit() }.toIntOrNull()
                            if (term == null || term !in 1..720) {
                                validationError = "Срок должен быть от 1 до 720 месяцев"
                                return@Button
                            }
                            val initCap = if (isLife) {
                                0.0
                            } else {
                                initialCapitalText.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
                            }
                            val targetVal = if (!isIncome && !isInvestmentGrowth) {
                                targetAmountText.filter { it.isDigit() }.toDoubleOrNull()
                            } else {
                                null
                            }
                            val desiredVal = if (isIncome) {
                                desiredIncomeText.filter { it.isDigit() }.toDoubleOrNull()
                            } else {
                                null
                            }
                            val monthlyVal = monthlyText.filter { it.isDigit() }.toDoubleOrNull()

                            if (isIncome && (desiredVal == null || desiredVal <= 0.0)) {
                                validationError = "Укажите желаемый доход в месяц"
                                return@Button
                            }
                            if (!isIncome && !isInvestmentGrowth && (targetVal == null || targetVal <= 0.0)) {
                                validationError = "Укажите стоимость цели больше 0 ₽"
                                return@Button
                            }
                            if (isLife && (monthlyVal == null || monthlyVal <= 0.0)) {
                                validationError = "Укажите ежемесячный взнос НСЖ"
                                return@Button
                            }
                            if (isInvestmentGrowth && initCap <= 0.0 && (monthlyVal == null || monthlyVal <= 0.0)) {
                                validationError = "Укажите стартовый капитал или ежемесячное пополнение"
                                return@Button
                            }

                            validationError = null
                            onSubmit(
                                GoalEditSubmission(
                                    goalIndex = goalIndex,
                                    goalId = if (isAddMode) null else (goal?.goalId ?: rawGoal?.id),
                                    goalTypeId = selectedTypeId,
                                    name = cleanName,
                                    initialCapital = initCap,
                                    targetAmount = targetVal,
                                    desiredMonthlyIncome = desiredVal,
                                    termMonths = term,
                                    monthlyReplenishment = monthlyVal,
                                    monthlyReplenishmentManuallyEdited = monthlyManuallyEdited,
                                    riskProfile = if (canEditRisk) selectedRisk else "CONSERVATIVE",
                                    riskProfileExtended = if (canEditRisk) selectedRisk else "CONSERVATIVE"
                                )
                            )
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("goal_edit_recalculate_btn")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = IvoryOnPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Пересчитываем...")
                        } else {
                            Icon(
                                imageVector = if (isAddMode) Icons.Outlined.AddCircleOutline else Icons.Outlined.Calculate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isAddMode) "Добавить и пересчитать" else "Пересчитать план",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentGoalSnapshotCard(
    goal: CalculatedGoalResultDto,
    isLife: Boolean,
    isIncome: Boolean,
    endCapital: Double,
    currentMonthly: Double
) {
    val costWithInflation = goal.summary?.targetAmountFuture ?: goal.financials?.costWithInflation
    val insurer = goal.details?.companyName ?: goal.details?.insurerName
    val programName = goal.details?.programName
    val risks = goal.details?.risks.orEmpty()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "ТЕКУЩИЙ РАСЧЁТ ЦЕЛИ",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = BrassSecondary
            )
            SnapshotRow(
                label = if (isLife) "Текущий взнос" else "Текущее пополнение",
                value = "${OnboardingFormatters.formatRub(currentMonthly)}/мес"
            )
            SnapshotRow(
                label = if (isLife) "Страховой лимит" else "Прогноз капитала к сроку",
                value = OnboardingFormatters.formatRub(endCapital)
            )
            if (!isLife && !isIncome && costWithInflation != null && costWithInflation > 0.0) {
                SnapshotRow(
                    label = "Стоимость с инфляцией",
                    value = OnboardingFormatters.formatRub(costWithInflation)
                )
            }
            if (isIncome) {
                val futureIncome = PortfolioAnalytics.effectiveDesiredMonthlyIncomeFuture(goal)
                futureIncome?.takeIf { it > 0.0 }?.let {
                    SnapshotRow("Доход к сроку (с инфляцией)", "${OnboardingFormatters.formatRub(it)}/мес")
                }
            }
            if (isLife && (!programName.isNullOrBlank() || !insurer.isNullOrBlank())) {
                SnapshotRow(
                    label = "Программа",
                    value = listOfNotNull(programName, insurer).joinToString(" • ")
                )
            }
            if (risks.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ParchmentGoldContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Рисков в полисе: ${risks.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CharcoalOnBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MutedSageOnSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = CharcoalOnBackground,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GoalModalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    supportingText: String? = null,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = MutedSageOnSurfaceVariant.copy(alpha = 0.7f)) } },
        supportingText = supportingText?.takeIf { it.isNotBlank() }?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSageOnSurfaceVariant
                )
            }
        },
        singleLine = true,
        enabled = enabled,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmeraldPrimary,
            unfocusedBorderColor = SubtleHairlineOutline,
            focusedLabelColor = EmeraldPrimary,
            focusedContainerColor = PureCardSurface,
            unfocusedContainerColor = PureCardSurface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

private fun digitsOnly(input: String, maxLen: Int = 12): String =
    input.filter { it.isDigit() }.take(maxLen)

private fun formatRubHint(digits: String, suffix: String = ""): String? {
    val parsed = digits.filter { it.isDigit() }.toDoubleOrNull() ?: return null
    return "${OnboardingFormatters.formatRub(parsed)}$suffix"
}
