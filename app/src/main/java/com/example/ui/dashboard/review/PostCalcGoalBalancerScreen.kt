package com.example.ui.dashboard.review

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Tune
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
import com.example.ui.onboarding.components.AthenaEditorialStepHeader
import com.example.ui.onboarding.components.AthenaStepUiReveal
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.components.rememberAthenaChoreography
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialBotanicalCanvas
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InputUnfocusedOutline
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlin.math.abs
import kotlin.math.roundToLong

data class PostCalcGoalBalancerCallbacks(
    val onEnterTuning: () -> Unit = {},
    val onKeepAsIs: () -> Unit = {},
    val onBackToDecision: () -> Unit = {},
    val onStepAmount: (goalIndex: Int, direction: Int) -> Unit = { _, _ -> },
    val onEditAmount: (goalIndex: Int, rawText: String) -> Unit = { _, _ -> },
    val onStepTerm: (goalIndex: Int, deltaYears: Int) -> Unit = { _, _ -> },
    val onEditTerm: (goalIndex: Int, rawText: String) -> Unit = { _, _ -> },
    val onRecalculate: () -> Unit = {},
    val onProceedToPlan: () -> Unit = {}
)

@Composable
fun PostCalcGoalBalancerFlow(
    state: PostCalcGoalBalancerState,
    callbacks: PostCalcGoalBalancerCallbacks
) {
    EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.stage,
            transitionSpec = {
                fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(180, easing = FastOutSlowInEasing))
            },
            label = "post_calc_balancer_stage"
        ) { stage ->
            when (stage) {
                PostCalcBalancerStage.DECISION -> PostCalcBalancerDecisionScreen(
                    state = state,
                    onEnterTuning = callbacks.onEnterTuning,
                    onKeepAsIs = callbacks.onKeepAsIs
                )
                PostCalcBalancerStage.TUNING -> PostCalcGoalTuningScreen(
                    state = state,
                    callbacks = callbacks
                )
                PostCalcBalancerStage.NONE -> Unit
            }
        }
    }
}

@Composable
private fun PostCalcBalancerDecisionScreen(
    state: PostCalcGoalBalancerState,
    onEnterTuning: () -> Unit,
    onKeepAsIs: () -> Unit
) {
    BackHandler { onKeepAsIs() }

    val isOverload = state.entryScenario == PostCalcBalancerScenario.OVERLOAD
    val firstName = state.clientFirstName?.takeIf { it.isNotBlank() }
    val namePrefix = if (firstName != null) "$firstName, " else ""

    val title = if (isOverload) "Баланс финансового плана" else "Есть запас для усиления целей"
    val athenaMessage = remember(isOverload, firstName, state.totalMonthlyPayment, state.freeBeforePlan, state.loadOfFreeCashflowPct) {
        if (isOverload) {
            val totalStr = OnboardingFormatters.formatRub(state.totalMonthlyPayment)
            val freeStr = OnboardingFormatters.formatRub(state.freeBeforePlan.coerceAtLeast(0.0))
            "${namePrefix}пополнения по целям сейчас составляют $totalStr/мес — это выше свободного остатка ($freeStr/мес). Можно мягко сбалансировать цели под ваш бюджет или перейти к плану как есть."
        } else {
            val totalStr = OnboardingFormatters.formatRub(state.totalMonthlyPayment)
            val freeStr = OnboardingFormatters.formatRub(state.freeBeforePlan.coerceAtLeast(0.0))
            "${namePrefix}сейчас на цели уходит ${state.loadOfFreeCashflowPct}% свободного остатка ($totalStr из $freeStr/мес). В бюджете есть комфортный запас — можно усилить цели или сразу перейти к презентации плана."
        }
    }

    val choreography = rememberAthenaChoreography(
        transitionKey = "post_calc_decision_${state.entryScenario}_${state.totalMonthlyPayment.roundToLong()}",
        message = athenaMessage,
        thinkingDurationMs = 700L,
        pauseAfterTextMs = 240L
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            AthenaStepUiReveal(visible = choreography.isUiVisible) {
                Surface(
                    color = AlabasterBackground.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = onEnterTuning,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = IvoryOnPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .heightIn(min = 54.dp)
                                .testTag("post_calc_enter_tuning_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOverload) "Сбалансировать план" else "Усилить цели",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onKeepAsIs,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SubtleHairlineOutline),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .heightIn(min = 50.dp)
                                .testTag("post_calc_keep_as_is_btn")
                        ) {
                            Text(
                                text = "Оставить как есть",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CharcoalOnBackground
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .testTag("post_calc_decision_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AthenaEditorialStepHeader(
                    step = 12,
                    title = title,
                    message = athenaMessage,
                    choreography = choreography,
                    headerTestTag = "post_calc_decision_header",
                    headlineTestTag = "post_calc_decision_headline",
                    thinkingLabel = "Афина оценивает нагрузку на бюджет"
                )

                AthenaStepUiReveal(visible = choreography.isUiVisible) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        BalanceCorridorIndicatorCard(
                            loadPct = state.loadOfFreeCashflowPct,
                            freeBeforePlan = state.freeBeforePlan,
                            totalMonthlyPayment = state.totalMonthlyPayment,
                            hasPendingRecalc = false,
                            compact = false
                        )

                        // Brief preview of what can be tuned
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = PureCardSurface,
                            border = BorderStroke(1.dp, SubtleHairlineOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "ЦЕЛИ ДЛЯ НАСТРОЙКИ",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.7.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = BrassSecondary
                                )

                                state.items.take(4).forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.6f))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.goalName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = CharcoalOnBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        )
                                        Text(
                                            text = "${OnboardingFormatters.formatRub(item.monthlyReplenishment)}/мес",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = EmeraldPrimary
                                        )
                                    }
                                }

                                if (state.items.size > 4) {
                                    Text(
                                        text = "И ещё ${state.items.size - 4} ${goalWordRu(state.items.size - 4)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSageOnSurfaceVariant
                                    )
                                }

                                if (state.hasExcludedReserveOrLife) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = WarmStoneSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Shield,
                                                contentDescription = null,
                                                tint = BrassSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Финансовый резерв и защита жизни остаются без изменений.",
                                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                                color = MutedSageOnSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostCalcGoalTuningScreen(
    state: PostCalcGoalBalancerState,
    callbacks: PostCalcGoalBalancerCallbacks
) {
    val isBusy = state.isRecalculating || state.isCommitting
    BackHandler(enabled = !isBusy) {
        callbacks.onBackToDecision()
    }

    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("post_calc_tuning_screen"),
        containerColor = Color.Transparent,
        topBar = {
            Surface(
                color = AlabasterBackground.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BalanceCorridorIndicatorCard(
                            loadPct = state.loadOfFreeCashflowPct,
                            freeBeforePlan = state.freeBeforePlan,
                            totalMonthlyPayment = state.totalMonthlyPayment,
                            hasPendingRecalc = state.hasPendingRecalc,
                            compact = true
                        )

                        if (!state.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TerracottaError.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = TerracottaError,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = AlabasterBackground.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Recalculate button (highlighted when user edited any field)
                        val recalcContainer = if (state.hasPendingRecalc) {
                            ParchmentGoldContainer
                        } else {
                            PureCardSurface
                        }
                        val recalcBorder = if (state.hasPendingRecalc) {
                            BrassSecondary
                        } else {
                            EmeraldPrimary.copy(alpha = 0.55f)
                        }
                        OutlinedButton(
                            onClick = callbacks.onRecalculate,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(if (state.hasPendingRecalc) 1.5.dp else 1.dp, recalcBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = recalcContainer,
                                contentColor = EmeraldPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("post_calc_recalculate_btn")
                        ) {
                            if (state.isRecalculating) {
                                CircularProgressIndicator(
                                    color = EmeraldPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Считаем…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Пересчитать",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Proceed to standard PFP presentation button
                        Button(
                            onClick = callbacks.onProceedToPlan,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = IvoryOnPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1.15f)
                                .heightIn(min = 52.dp)
                                .testTag("post_calc_proceed_to_plan_btn")
                        ) {
                            if (state.isCommitting) {
                                CircularProgressIndicator(
                                    color = IvoryOnPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Сохраняем…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "Перейти к плану",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                    .widthIn(max = 580.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "tuning_intro_caption") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Настройка целей",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Сверху цели с наибольшим ежемесячным взносом. Подберите комфортные параметры и нажмите «Пересчитать».",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }

                items(
                    items = state.items,
                    key = { it.goalIndex }
                ) { item ->
                    TunableGoalCard(
                        item = item,
                        enabled = !isBusy,
                        thousandMask = thousandMask,
                        onStepAmount = { dir -> callbacks.onStepAmount(item.goalIndex, dir) },
                        onEditAmount = { raw -> callbacks.onEditAmount(item.goalIndex, raw) },
                        onStepTerm = { delta -> callbacks.onStepTerm(item.goalIndex, delta) },
                        onEditTerm = { raw -> callbacks.onEditTerm(item.goalIndex, raw) }
                    )
                }

                if (state.hasExcludedReserveOrLife) {
                    item(key = "excluded_reserve_life_note") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WarmStoneSurfaceVariant.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, SubtleHairlineOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_calc_excluded_note")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = BrassSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Финансовый резерв и защита жизни сохраняются без изменений и уже учтены в показателе нагрузки.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = MutedSageOnSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item(key = "tuning_bottom_spacer") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun BalanceCorridorIndicatorCard(
    loadPct: Int,
    freeBeforePlan: Double,
    totalMonthlyPayment: Double,
    hasPendingRecalc: Boolean,
    compact: Boolean
) {
    val scenario = PostCalcGoalBalancerEngine.classifyLoadScenario(freeBeforePlan, totalMonthlyPayment)
    val accentColor = when (scenario) {
        PostCalcBalancerScenario.OVERLOAD -> TerracottaError
        PostCalcBalancerScenario.IN_CORRIDOR -> EmeraldPrimary
        PostCalcBalancerScenario.SURPLUS -> BrassSecondary
        PostCalcBalancerScenario.UNAVAILABLE -> MutedSageOnSurfaceVariant
    }
    val statusBadgeBg = when (scenario) {
        PostCalcBalancerScenario.OVERLOAD -> TerracottaError.copy(alpha = 0.12f)
        PostCalcBalancerScenario.IN_CORRIDOR -> MintSageContainer
        PostCalcBalancerScenario.SURPLUS -> ParchmentGoldContainer
        PostCalcBalancerScenario.UNAVAILABLE -> WarmStoneSurfaceVariant
    }
    val statusBadgeLabel = when (scenario) {
        PostCalcBalancerScenario.OVERLOAD -> "Выше остатка"
        PostCalcBalancerScenario.IN_CORRIDOR -> "В коридоре"
        PostCalcBalancerScenario.SURPLUS -> "Есть запас"
        PostCalcBalancerScenario.UNAVAILABLE -> "Оценка"
    }

    // Visual gauge runs 0%..125% so the 80%..100% corridor sits cleanly around 64%..80% of track width
    val maxGaugePct = 125f
    val targetFraction = (loadPct.coerceIn(0, 125) / maxGaugePct).coerceIn(0.02f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "corridor_fill"
    )

    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        shadowElevation = if (compact) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_calc_balance_indicator")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 11.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "На цели уходит $loadPct% свободного остатка",
                    style = if (compact) {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    },
                    color = CharcoalOnBackground,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .testTag("post_calc_load_pct_text")
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBadgeBg
                ) {
                    Text(
                        text = statusBadgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // Corridor gauge bar with 80%-100% target zone highlighted
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(WarmStoneSurfaceVariant.copy(alpha = 0.65f))
                ) {
                    val corridorStartFrac = 80f / maxGaugePct
                    val corridorWidthFrac = 20f / maxGaugePct

                    // Highlighted 80%-100% target corridor window
                    Box(
                        modifier = Modifier
                            .offset(x = maxWidth * corridorStartFrac)
                            .width(maxWidth * corridorWidthFrac)
                            .fillMaxHeight()
                            .background(EmeraldPrimary.copy(alpha = 0.22f))
                    )

                    // Current load fill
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
                        text = "Комфортный коридор: 80–100%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                    if (hasPendingRecalc) {
                        Text(
                            text = "Нужен пересчёт",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = BrassSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Свободный остаток",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                    Text(
                        text = "${OnboardingFormatters.formatRub(freeBeforePlan.coerceAtLeast(0.0))}/мес",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Пополнения по целям",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                    Text(
                        text = "${OnboardingFormatters.formatRub(totalMonthlyPayment)}/мес",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun TunableGoalCard(
    item: TunableGoalItem,
    enabled: Boolean,
    thousandMask: ThousandSeparatorVisualTransformation,
    onStepAmount: (direction: Int) -> Unit,
    onEditAmount: (rawText: String) -> Unit,
    onStepTerm: (deltaYears: Int) -> Unit,
    onEditTerm: (rawText: String) -> Unit
) {
    val minAmount = PostCalcGoalBalancerEngine.minAmountFor(item.kind)
    val displayStep = PostCalcGoalBalancerEngine.amountStepFor(item.kind, item.amountValue, isIncrement = true)
    val monthlyDelta = item.monthlyReplenishment - item.initialMonthlyReplenishment

    val amountLabel = when (item.kind) {
        TunableGoalKind.PENSION -> "Желаемая пенсия в месяц"
        TunableGoalKind.PASSIVE_INCOME -> "Желаемый доход в месяц"
        TunableGoalKind.INVESTMENT_GROWTH -> "Ежемесячное пополнение"
        TunableGoalKind.CHILD_EDUCATION,
        TunableGoalKind.OTHER -> "Целевая сумма"
    }

    val amountHelperText = if (item.kind == TunableGoalKind.CHILD_EDUCATION) {
        val perYear = (item.amountValue.toDouble() / 5.0).roundToLong().toDouble()
        "~${OnboardingFormatters.formatRub(perYear)} в год за 5 лет обучения • шаг ±${OnboardingFormatters.formatRub(displayStep.toDouble())}"
    } else {
        "Шаг ±${OnboardingFormatters.formatRub(displayStep.toDouble())} • можно ввести сумму вручную"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(
            width = if (item.isModifiedSinceRecalc) 1.4.dp else 1.dp,
            color = if (item.isModifiedSinceRecalc) BrassSecondary.copy(alpha = 0.7f) else SubtleHairlineOutline
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tunable_goal_card_${item.goalIndex}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Header: Goal Name + Calculated Monthly Contribution
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MintSageContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconForTunableKind(item.kind),
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.goalName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 21.sp
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleForTunableKind(item.kind),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MintSageContainer
                    ) {
                        Text(
                            text = "${OnboardingFormatters.formatRub(item.monthlyReplenishment)}/мес",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = EmeraldPrimary,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("tunable_goal_monthly_${item.goalIndex}")
                        )
                    }
                    if (abs(monthlyDelta) >= 100.0) {
                        val sign = if (monthlyDelta < 0.0) "−" else "+"
                        val deltaColor = if (monthlyDelta < 0.0) EmeraldPrimary else BrassSecondary
                        Text(
                            text = "$sign${OnboardingFormatters.formatRub(abs(monthlyDelta))}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = deltaColor
                        )
                    }
                }
            }

            HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.65f))

            // Parameter 1: Target Amount / Desired Monthly Income with - / + and manual input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = amountLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CharcoalOnBackground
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
                                color = MutedSageOnSurfaceVariant
                            )
                        },
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = CharcoalOnBackground,
                            textAlign = TextAlign.End
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = InputUnfocusedOutline,
                            focusedContainerColor = PureCardSurface,
                            unfocusedContainerColor = AlabasterBackground.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_amount_input_${item.goalIndex}")
                    )

                    StepperSquareButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Увеличить сумму для ${item.goalName}",
                        enabled = enabled && item.amountValue < PostCalcGoalBalancerEngine.MAX_GOAL_AMOUNT_RUB,
                        onClick = { onStepAmount(+1) },
                        testTag = "goal_amount_plus_${item.goalIndex}"
                    )
                }

                Text(
                    text = amountHelperText,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                    color = MutedSageOnSurfaceVariant
                )
            }

            // Parameter 2: Term (years) — read-only informational row for fixed-term goals, -/+ + input for variable-term goals
            if (item.isTermFixed) {
                val fixedLabel = when (item.kind) {
                    TunableGoalKind.PENSION -> "До выхода на пенсию"
                    TunableGoalKind.CHILD_EDUCATION -> "Срок до 18 лет"
                    else -> "Горизонт цели"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmStoneSurfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline.copy(alpha = 0.8f)),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = MutedSageOnSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = fixedLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                        Text(
                            text = yearsPhraseRu(item.termYears),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Срок цели",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground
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
                                    color = MutedSageOnSurfaceVariant
                                )
                            },
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = CharcoalOnBackground,
                                textAlign = TextAlign.End
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = InputUnfocusedOutline,
                                focusedContainerColor = PureCardSurface,
                                unfocusedContainerColor = AlabasterBackground.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goal_term_input_${item.goalIndex}")
                        )

                        StepperSquareButton(
                            icon = Icons.Default.Add,
                            contentDescription = "Увеличить срок для ${item.goalName}",
                            enabled = enabled && item.termYears < PostCalcGoalBalancerEngine.MAX_TERM_YEARS,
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
private fun StepperSquareButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) MintSageContainer else WarmStoneSurfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) EmeraldPrimary.copy(alpha = 0.35f) else SubtleHairlineOutline
        ),
        modifier = Modifier
            .size(48.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) EmeraldPrimary else MutedSageOnSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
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

private fun goalWordRu(count: Int): String = when {
    count % 100 in 11..14 -> "целей"
    count % 10 == 1 -> "цель"
    count % 10 in 2..4 -> "цели"
    else -> "целей"
}
