package com.example.ui.dashboard.review

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.components.AthenaHeroEmblem
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.LocalQuestionnaireTokens
import com.example.ui.theme.QuestionnaireStageCanvas
import com.example.util.OnboardingFormatters
import kotlin.math.abs
import kotlin.math.roundToLong

// Cohesive Obsidian & Champagne tokens for the Live Post-Calculation Balancing CJM
private val BalancerCardBg = Color(0xFF141A24)
private val BalancerSpotlightBg = Color(0xFF181E2B)
private val BalancerElevatedFieldBg = Color(0xFF0E131B)
private val BalancerBorderSubtle = Color(0xFF283142)
private val BalancerTextPrimary = Color(0xFFF6F1E6)
private val BalancerTextSecondary = Color(0xFFA6B0BE)
private val BalancerChampagne = Color(0xFFE5C478)
private val BalancerChampagneDark = Color(0xFF14110A)
private val BalancerEmerald = Color(0xFF34C78E)
private val BalancerCoral = Color(0xFFF0786B)

data class PostCalcGoalBalancerCallbacks(
    val onKeepAsIs: () -> Unit = {},
    val onEnterTuning: () -> Unit = {},
    val onBackToDecision: () -> Unit = {},
    val onStepAmount: (goalIndex: Int, direction: Int) -> Unit = { _, _ -> },
    val onEditAmount: (goalIndex: Int, rawText: String) -> Unit = { _, _ -> },
    val onStepTerm: (goalIndex: Int, deltaYears: Int) -> Unit = { _, _ -> },
    val onEditTerm: (goalIndex: Int, rawText: String) -> Unit = { _, _ -> },
    val onRecalculate: () -> Unit = {},
    val onProceedToPlan: () -> Unit = {}
)

/**
 * Unified Live Post-Calculation CJM for Scenario 2 (OVERLOAD) and Scenario 3 (SURPLUS).
 *
 * - Immediately introduces Athena's honest diagnosis + highlights the #1 heaviest/key goal.
 * - Every cost or term tap triggers instant automatic full-plan recalculation (zero manual "Recalculate" button).
 * - Sticky top Budget Corridor Bar animates live with "Было → Стало" delta.
 */
@Composable
fun PostCalcGoalBalancerFlow(
    state: PostCalcGoalBalancerState,
    callbacks: PostCalcGoalBalancerCallbacks
) {
    if (!state.isActive) return

    BackHandler {
        if (!state.isCommitting) {
            callbacks.onKeepAsIs()
        }
    }

    val tokens = LocalQuestionnaireTokens.current
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }
    val spotlightGoal = state.items.firstOrNull()
    val otherGoals = remember(state.items) {
        if (state.items.size > 1) state.items.drop(1) else emptyList()
    }
    val controlsEnabled = !state.isCommitting
    val isOverloadEntry = state.entryScenario == PostCalcBalancerScenario.OVERLOAD

    QuestionnaireStageCanvas(
        tokens = tokens,
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFA0A0D12),
                                    Color(0xEB0C1017),
                                    Color(0x000C1017)
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LiveBudgetCorridorCard(
                        state = state,
                        onRetryRecalc = callbacks.onRecalculate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                    )
                }
            },
            bottomBar = {
                LiveBalancerBottomBar(
                    state = state,
                    onKeepAsIs = callbacks.onKeepAsIs,
                    onProceedToPlan = callbacks.onProceedToPlan
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .testTag("post_calc_tuning_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Athena Live Diagnosis Card (tailored to Overload / Surplus / Balanced)
                    item(key = "athena_live_diagnosis") {
                        AthenaBalancerDiagnosisCard(
                            state = state,
                            spotlightGoal = spotlightGoal
                        )
                    }

                    // 2. Inline Error Banner with Instant Retry (only on API failure)
                    if (!state.errorMessage.isNullOrBlank()) {
                        item(key = "balancer_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = BalancerCoral.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, BalancerCoral.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_calc_tuning_error")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.errorMessage,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                        color = Color(0xFFFFCFC8),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = callbacks.onRecalculate,
                                        shape = RoundedCornerShape(999.dp),
                                        color = BalancerCoral.copy(alpha = 0.25f),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("post_calc_retry_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Повторить расчёт",
                                                tint = BalancerTextPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Повторить",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = BalancerTextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. #1 Spotlight Goal Card (heaviest / primary goal with 1-tap quick suggestion chips)
                    if (spotlightGoal != null) {
                        item(key = "spotlight_goal_${spotlightGoal.goalIndex}") {
                            TunableGoalCard(
                                item = spotlightGoal,
                                isSpotlight = true,
                                isOverloadEntry = isOverloadEntry,
                                enabled = controlsEnabled,
                                thousandMask = thousandMask,
                                onStepAmount = { dir -> callbacks.onStepAmount(spotlightGoal.goalIndex, dir) },
                                onEditAmount = { txt -> callbacks.onEditAmount(spotlightGoal.goalIndex, txt) },
                                onStepTerm = { delta -> callbacks.onStepTerm(spotlightGoal.goalIndex, delta) },
                                onEditTerm = { txt -> callbacks.onEditTerm(spotlightGoal.goalIndex, txt) }
                            )
                        }
                    }

                    // 4. Remaining Editable Goals (if more than 1)
                    if (otherGoals.isNotEmpty()) {
                        item(key = "other_goals_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "ДРУГИЕ ЦЕЛИ ПЛАНА",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.1.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = BalancerTextSecondary
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = BalancerBorderSubtle.copy(alpha = 0.7f)
                                )
                            }
                        }

                        itemsIndexed(
                            items = otherGoals,
                            key = { _, item -> "goal_${item.goalIndex}_${item.goalId ?: 0}" }
                        ) { _, item ->
                            TunableGoalCard(
                                item = item,
                                isSpotlight = false,
                                isOverloadEntry = isOverloadEntry,
                                enabled = controlsEnabled,
                                thousandMask = thousandMask,
                                onStepAmount = { dir -> callbacks.onStepAmount(item.goalIndex, dir) },
                                onEditAmount = { txt -> callbacks.onEditAmount(item.goalIndex, txt) },
                                onStepTerm = { delta -> callbacks.onStepTerm(item.goalIndex, delta) },
                                onEditTerm = { txt -> callbacks.onEditTerm(item.goalIndex, txt) }
                            )
                        }
                    }

                    // 5. Calm note about protected Reserve / Life goals if present
                    if (state.hasExcludedReserveOrLife) {
                        item(key = "protected_goals_note") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BalancerCardBg.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, BalancerBorderSubtle.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Финансовый резерв и защита жизни (${OnboardingFormatters.formatRub(state.excludedFixedMonthly)}/мес) зафиксированы в основе плана и уже учтены в нагрузке выше.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = BalancerTextSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthenaBalancerDiagnosisCard(
    state: PostCalcGoalBalancerState,
    spotlightGoal: TunableGoalItem?
) {
    val currentScenario = state.currentScenario
    val namePrefix = state.clientFirstName?.takeIf { it.isNotBlank() }?.let { "$it, " }.orEmpty()
    val spotlightName = spotlightGoal?.goalName?.let { "«$it»" } ?: "первой цели"
    val gapAmount = abs(state.totalMonthlyPayment - state.freeBeforePlan)

    val (eyebrow, headline, bodyText) = when {
        currentScenario == PostCalcBalancerScenario.IN_CORRIDOR -> Triple(
            "БАЛАНС ДОСТИГНУТ",
            "Отлично! План теперь идеально вписывается в бюджет",
            "На цели уходит ${state.loadOfFreeCashflowPct}% свободного остатка (${OnboardingFormatters.formatRub(state.totalMonthlyPayment)}/мес). Можно ещё подкрутить детали или сразу перейти к презентации целей и портфелей."
        )
        state.entryScenario == PostCalcBalancerScenario.OVERLOAD -> Triple(
            "ПЛАН НУЖНО СБАЛАНСИРОВАТЬ",
            "${namePrefix}сейчас цели требуют больше свободных денег",
            "По расчёту не хватает ${OnboardingFormatters.formatRub(gapAmount)}/мес. Предлагаю начать с самой крупной цели — $spotlightName: слегка уменьшите её сумму или увеличьте срок. Весь план пересчитается автоматически при каждом нажатии."
        )
        else -> Triple(
            "ЕСТЬ СВОБОДНЫЙ ЗАПАС",
            "${namePrefix}у вас остаётся много свободных денег",
            "План задействует только ${state.loadOfFreeCashflowPct}% свободного остатка — около ${OnboardingFormatters.formatRub(gapAmount)}/мес пока не работают. Предлагаю усилить цель $spotlightName: увеличить сумму или сократить срок — план сразу пересчитается сам."
        )
    }

    val accentBorder = when (currentScenario) {
        PostCalcBalancerScenario.IN_CORRIDOR -> BalancerEmerald.copy(alpha = 0.55f)
        PostCalcBalancerScenario.OVERLOAD -> BalancerCoral.copy(alpha = 0.45f)
        PostCalcBalancerScenario.SURPLUS -> BalancerChampagne.copy(alpha = 0.50f)
        PostCalcBalancerScenario.UNAVAILABLE -> BalancerBorderSubtle
    }
    val eyebrowColor = when (currentScenario) {
        PostCalcBalancerScenario.IN_CORRIDOR -> BalancerEmerald
        PostCalcBalancerScenario.OVERLOAD -> BalancerCoral
        else -> BalancerChampagne
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BalancerCardBg,
        border = BorderStroke(1.dp, accentBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_calc_athena_diagnosis")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AthenaHeroEmblem(
                    size = 40.dp,
                    isThinking = state.isRecalculating
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = eyebrowColor
                    )
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 22.sp
                        ),
                        color = BalancerTextPrimary
                    )
                }
            }

            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                ),
                color = BalancerTextSecondary
            )
        }
    }
}

@Composable
private fun LiveBudgetCorridorCard(
    state: PostCalcGoalBalancerState,
    onRetryRecalc: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scenario = state.currentScenario
    val targetAccent = when (scenario) {
        PostCalcBalancerScenario.OVERLOAD -> BalancerCoral
        PostCalcBalancerScenario.IN_CORRIDOR -> BalancerEmerald
        PostCalcBalancerScenario.SURPLUS -> BalancerChampagne
        PostCalcBalancerScenario.UNAVAILABLE -> BalancerTextSecondary
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(320),
        label = "live_accent_color"
    )

    val statusLabel = when {
        state.isRecalculating -> "Пересчитываем…"
        scenario == PostCalcBalancerScenario.OVERLOAD -> "Выше остатка"
        scenario == PostCalcBalancerScenario.IN_CORRIDOR -> "В балансе"
        scenario == PostCalcBalancerScenario.SURPLUS -> "Есть запас"
        else -> "Оценка"
    }

    val totalDelta = state.totalMonthlyPayment - state.initialTotalMonthlyPayment
    val showDelta = abs(totalDelta) >= 100.0

    val maxGaugePct = 130f
    val targetFraction = (state.loadOfFreeCashflowPct.coerceIn(0, 130) / maxGaugePct).coerceIn(0.03f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "live_corridor_fill"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF121722),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("post_calc_balance_indicator")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Top row: Live load percentage + Live recalculation / status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "На цели: ${state.loadOfFreeCashflowPct}% остатка",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = BalancerTextPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .testTag("post_calc_load_pct_text")
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isRecalculating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = BalancerChampagne
                            )
                        } else if (scenario == PostCalcBalancerScenario.IN_CORRIDOR) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = BalancerEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = if (state.isRecalculating) BalancerChampagne else accentColor
                        )
                    }
                }
            }

            // Corridor progress bar with 80–100% green target zone highlighted
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF212938))
                ) {
                    val corridorStartFrac = 80f / maxGaugePct
                    val corridorWidthFrac = 20f / maxGaugePct

                    // Highlighted 80%–100% target corridor
                    Box(
                        modifier = Modifier
                            .offset(x = maxWidth * corridorStartFrac)
                            .width(maxWidth * corridorWidthFrac)
                            .fillMaxHeight()
                            .background(BalancerEmerald.copy(alpha = 0.30f))
                    )

                    // Current animated load fill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFill)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Целевой коридор: 80–100%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = BalancerTextSecondary
                    )
                    AnimatedVisibility(
                        visible = showDelta,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val sign = if (totalDelta < 0.0) "−" else "+"
                        val deltaColor = if (totalDelta < 0.0) BalancerEmerald else BalancerChampagne
                        Text(
                            text = "Было → Стало: $sign${OnboardingFormatters.formatRub(abs(totalDelta))}/мес",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            ),
                            color = deltaColor,
                            modifier = Modifier.testTag("post_calc_total_delta")
                        )
                    }
                }
            }

            // Free cashflow vs Monthly goals payment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Свободный остаток",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = BalancerTextSecondary
                    )
                    Text(
                        text = "${OnboardingFormatters.formatRub(state.freeBeforePlan.coerceAtLeast(0.0))}/мес",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        color = BalancerTextPrimary
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Платёж по целям",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = BalancerTextSecondary
                    )
                    Text(
                        text = "${OnboardingFormatters.formatRub(state.totalMonthlyPayment)}/мес",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        color = accentColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TunableGoalCard(
    item: TunableGoalItem,
    isSpotlight: Boolean,
    isOverloadEntry: Boolean,
    enabled: Boolean,
    thousandMask: ThousandSeparatorVisualTransformation,
    onStepAmount: (direction: Int) -> Unit,
    onEditAmount: (rawText: String) -> Unit,
    onStepTerm: (deltaYears: Int) -> Unit,
    onEditTerm: (rawText: String) -> Unit
) {
    val minAmount = PostCalcGoalBalancerEngine.minAmountFor(item.kind)
    val decStep = PostCalcGoalBalancerEngine.amountStepFor(item.kind, item.amountValue, isIncrement = false)
    val incStep = PostCalcGoalBalancerEngine.amountStepFor(item.kind, item.amountValue, isIncrement = true)
    val monthlyDelta = item.monthlyReplenishment - item.initialMonthlyReplenishment

    val amountLabel = when (item.kind) {
        TunableGoalKind.PENSION -> "Желаемая пенсия в месяц"
        TunableGoalKind.PASSIVE_INCOME -> "Желаемый доход в месяц"
        TunableGoalKind.INVESTMENT_GROWTH -> "Ежемесячное пополнение"
        TunableGoalKind.CHILD_EDUCATION,
        TunableGoalKind.OTHER -> "Стоимость цели"
    }

    val amountHelperText = if (item.kind == TunableGoalKind.CHILD_EDUCATION) {
        val perYear = (item.amountValue.toDouble() / 5.0).roundToLong().toDouble()
        "~${OnboardingFormatters.formatRub(perYear)}/год за 5 лет обучения • шаг ±${OnboardingFormatters.formatRub(incStep.toDouble())}"
    } else {
        "Пересчёт всего плана запускается сразу после изменения"
    }

    val borderColor = when {
        isSpotlight -> BalancerChampagne.copy(alpha = 0.65f)
        item.isModifiedFromInitial -> BalancerEmerald.copy(alpha = 0.45f)
        else -> BalancerBorderSubtle
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isSpotlight) BalancerSpotlightBg else BalancerCardBg,
        border = BorderStroke(if (isSpotlight) 1.4.dp else 1.dp, borderColor),
        shadowElevation = if (isSpotlight) 4.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tunable_goal_card_${item.goalIndex}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Spotlight recommendation badge for the #1 goal
            if (isSpotlight) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BalancerChampagne.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, BalancerChampagne.copy(alpha = 0.40f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = BalancerChampagne,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isOverloadEntry) {
                                "САМАЯ ДОРОГАЯ ЦЕЛЬ • НАЧНИТЕ С НЕЁ"
                            } else {
                                "КЛЮЧЕВАЯ ЦЕЛЬ • МОЖНО УСИЛИТЬ"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                fontSize = 11.sp
                            ),
                            color = BalancerChampagne
                        )
                    }
                }
            }

            // Header: Icon + Full Non-Clipped Goal Title + Monthly Payment Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BalancerChampagne.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BalancerChampagne.copy(alpha = 0.30f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconForTunableKind(item.kind),
                                contentDescription = null,
                                tint = BalancerChampagne,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.goalName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                lineHeight = 21.sp
                            ),
                            color = BalancerTextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleForTunableKind(item.kind),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = BalancerTextSecondary
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BalancerChampagne.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, BalancerChampagne.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${OnboardingFormatters.formatRub(item.monthlyReplenishment)}/мес",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = BalancerChampagne,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("tunable_goal_monthly_${item.goalIndex}")
                        )
                    }
                    if (abs(monthlyDelta) >= 100.0) {
                        val sign = if (monthlyDelta < 0.0) "−" else "+"
                        val deltaColor = if (monthlyDelta < 0.0) BalancerEmerald else BalancerChampagne
                        Text(
                            text = "$sign${OnboardingFormatters.formatRub(abs(monthlyDelta))}/мес",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = deltaColor
                        )
                    }
                }
            }

            // One-tap quick action chips on the #1 Spotlight Goal
            if (isSpotlight) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isOverloadEntry) {
                        val canDecrease = enabled && item.amountValue > minAmount
                        QuickSuggestionChip(
                            label = "Уменьшить на ${OnboardingFormatters.formatRub(decStep.toDouble())}",
                            enabled = canDecrease,
                            onClick = { onStepAmount(-1) },
                            testTag = "spotlight_quick_amount_btn"
                        )
                        if (!item.isTermFixed && item.termYears < PostCalcGoalBalancerEngine.MAX_TERM_YEARS) {
                            QuickSuggestionChip(
                                label = "Сдвинуть срок +1 год",
                                enabled = enabled,
                                onClick = { onStepTerm(+1) },
                                testTag = "spotlight_quick_term_btn"
                            )
                        }
                    } else {
                        val canIncrease = enabled && item.amountValue < PostCalcGoalBalancerEngine.MAX_GOAL_AMOUNT_RUB
                        QuickSuggestionChip(
                            label = "Увеличить на ${OnboardingFormatters.formatRub(incStep.toDouble())}",
                            enabled = canIncrease,
                            onClick = { onStepAmount(+1) },
                            testTag = "spotlight_quick_amount_btn"
                        )
                        if (!item.isTermFixed && item.termYears > PostCalcGoalBalancerEngine.MIN_TERM_YEARS) {
                            QuickSuggestionChip(
                                label = "Ускорить на −1 год",
                                enabled = enabled,
                                onClick = { onStepTerm(-1) },
                                testTag = "spotlight_quick_term_btn"
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BalancerBorderSubtle.copy(alpha = 0.65f))

            // Parameter 1: Target Amount / Desired Monthly Income
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = amountLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    color = BalancerTextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StepperSquareButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Уменьшить сумму для ${item.goalName}",
                        enabled = enabled && item.amountValue > minAmount,
                        highlight = isOverloadEntry && isSpotlight,
                        onClick = { onStepAmount(-1) },
                        testTag = "goal_amount_minus_${item.goalIndex}"
                    )

                    OutlinedTextField(
                        value = item.amountInputText,
                        onValueChange = onEditAmount,
                        enabled = enabled,
                        singleLine = true,
                        visualTransformation = thousandMask,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        suffix = {
                            Text(
                                text = if (item.isIncomeKind || item.kind == TunableGoalKind.INVESTMENT_GROWTH) "₽/мес" else "₽",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = BalancerTextSecondary
                            )
                        },
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = BalancerTextPrimary,
                            textAlign = TextAlign.End
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BalancerChampagne,
                            unfocusedBorderColor = BalancerBorderSubtle,
                            focusedContainerColor = BalancerElevatedFieldBg,
                            unfocusedContainerColor = BalancerElevatedFieldBg,
                            cursorColor = BalancerChampagne,
                            focusedTextColor = BalancerTextPrimary,
                            unfocusedTextColor = BalancerTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_amount_input_${item.goalIndex}")
                    )

                    StepperSquareButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Увеличить сумму для ${item.goalName}",
                        enabled = enabled && item.amountValue < PostCalcGoalBalancerEngine.MAX_GOAL_AMOUNT_RUB,
                        highlight = !isOverloadEntry && isSpotlight,
                        onClick = { onStepAmount(+1) },
                        testTag = "goal_amount_plus_${item.goalIndex}"
                    )
                }

                Text(
                    text = amountHelperText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    ),
                    color = BalancerTextSecondary
                )
            }

            // Parameter 2: Term (years)
            if (item.isTermFixed) {
                val fixedLabel = when (item.kind) {
                    TunableGoalKind.PENSION -> "До выхода на пенсию"
                    TunableGoalKind.CHILD_EDUCATION -> "Срок до 18 лет"
                    else -> "Горизонт цели"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BalancerElevatedFieldBg,
                    border = BorderStroke(1.dp, BalancerBorderSubtle.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_term_fixed_${item.goalIndex}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = BalancerTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = fixedLabel,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                ),
                                color = BalancerTextSecondary
                            )
                        }
                        Text(
                            text = yearsPhraseRu(item.termYears),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = BalancerTextPrimary
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Срок цели",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        color = BalancerTextPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StepperSquareButton(
                            icon = Icons.Default.Remove,
                            contentDescription = "Уменьшить срок для ${item.goalName}",
                            enabled = enabled && item.termYears > PostCalcGoalBalancerEngine.MIN_TERM_YEARS,
                            highlight = !isOverloadEntry && isSpotlight,
                            onClick = { onStepTerm(-1) },
                            testTag = "goal_term_minus_${item.goalIndex}"
                        )

                        OutlinedTextField(
                            value = item.termInputText,
                            onValueChange = onEditTerm,
                            enabled = enabled,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            suffix = {
                                Text(
                                    text = yearWordOnlyRu(item.termYears),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = BalancerTextSecondary
                                )
                            },
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = BalancerTextPrimary,
                                textAlign = TextAlign.End
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BalancerChampagne,
                                unfocusedBorderColor = BalancerBorderSubtle,
                                focusedContainerColor = BalancerElevatedFieldBg,
                                unfocusedContainerColor = BalancerElevatedFieldBg,
                                cursorColor = BalancerChampagne,
                                focusedTextColor = BalancerTextPrimary,
                                unfocusedTextColor = BalancerTextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goal_term_input_${item.goalIndex}")
                        )

                        StepperSquareButton(
                            icon = Icons.Default.Add,
                            contentDescription = "Увеличить срок для ${item.goalName}",
                            enabled = enabled && item.termYears < PostCalcGoalBalancerEngine.MAX_TERM_YEARS,
                            highlight = isOverloadEntry && isSpotlight,
                            onClick = { onStepTerm(+1) },
                            testTag = "goal_term_plus_${item.goalIndex}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSuggestionChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        color = if (enabled) BalancerChampagne.copy(alpha = 0.14f) else BalancerElevatedFieldBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) BalancerChampagne.copy(alpha = 0.50f) else BalancerBorderSubtle.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp
                ),
                color = if (enabled) BalancerChampagne else BalancerTextSecondary.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun StepperSquareButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    highlight: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor = when {
        !enabled -> Color(0xFF10151F)
        highlight -> BalancerChampagne.copy(alpha = 0.22f)
        else -> Color(0xFF1C2433)
    }
    val borderColor = when {
        !enabled -> BalancerBorderSubtle.copy(alpha = 0.4f)
        highlight -> BalancerChampagne.copy(alpha = 0.72f)
        else -> BalancerBorderSubtle
    }
    val tintColor = when {
        !enabled -> BalancerTextSecondary.copy(alpha = 0.35f)
        highlight -> BalancerChampagne
        else -> BalancerTextPrimary
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .size(48.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tintColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LiveBalancerBottomBar(
    state: PostCalcGoalBalancerState,
    onKeepAsIs: () -> Unit,
    onProceedToPlan: () -> Unit
) {
    Surface(
        color = Color(0xF50B0F16),
        border = BorderStroke(1.dp, BalancerBorderSubtle.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.hasAnyEditsFromInitial) {
                OutlinedButton(
                    onClick = onKeepAsIs,
                    enabled = !state.isCommitting,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, BalancerBorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = BalancerTextSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("post_calc_keep_as_is_btn")
                ) {
                    Text(
                        text = "Как было",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }

            Button(
                onClick = if (state.hasAnyEditsFromInitial) onProceedToPlan else onKeepAsIs,
                enabled = !state.isCommitting,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BalancerChampagne,
                    contentColor = BalancerChampagneDark,
                    disabledContainerColor = BalancerChampagne.copy(alpha = 0.45f),
                    disabledContentColor = BalancerChampagneDark.copy(alpha = 0.6f)
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("post_calc_proceed_plan_btn")
            ) {
                if (state.isCommitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = BalancerChampagneDark
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Сохраняем план…",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                    )
                } else {
                    Text(
                        text = if (state.hasAnyEditsFromInitial) {
                            "Открыть обновлённый план"
                        } else {
                            "Перейти к презентации плана"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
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
}

private fun iconForTunableKind(kind: TunableGoalKind): ImageVector = when (kind) {
    TunableGoalKind.PENSION -> Icons.Outlined.AccountBalance
    TunableGoalKind.PASSIVE_INCOME -> Icons.Outlined.TrendingUp
    TunableGoalKind.CHILD_EDUCATION -> Icons.Outlined.School
    TunableGoalKind.INVESTMENT_GROWTH -> Icons.Outlined.TrendingUp
    TunableGoalKind.OTHER -> Icons.Outlined.Flag
}

private fun subtitleForTunableKind(kind: TunableGoalKind): String = when (kind) {
    TunableGoalKind.PENSION -> "Пенсионный капитал"
    TunableGoalKind.PASSIVE_INCOME -> "Пассивный доход"
    TunableGoalKind.CHILD_EDUCATION -> "Образование ребёнка"
    TunableGoalKind.INVESTMENT_GROWTH -> "Рост капитала"
    TunableGoalKind.OTHER -> "Финансовая цель"
}

private fun yearsPhraseRu(years: Int): String = "$years ${yearWordOnlyRu(years)}"

private fun yearWordOnlyRu(years: Int): String = when {
    years % 100 in 11..14 -> "лет"
    years % 10 == 1 -> "год"
    years % 10 in 2..4 -> "года"
    else -> "лет"
}
