package com.example.ui.dashboard.review

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuthMeResponse
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.ReportUiState
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialBotanicalCanvas
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlin.math.abs

data class ReviewWizardCallbacks(
    val onStartWizard: () -> Unit,
    val onSkipToDashboard: () -> Unit,
    val onDownloadPdf: (source: String) -> Unit,
    val onSendEmail: () -> Unit,
    val onUpdateDraft: (GoalTuningDraft) -> Unit,
    val onSelectReserveChoice: (ReserveInstrumentChoice) -> Unit,
    val onToggleProduct: (PartnerProductOffer) -> Unit,
    val onNextStep: () -> Unit,
    val onPreviousStep: () -> Unit,
    val onOpenCheckout: (PartnerProductOffer) -> Unit,
    val onConfirmCheckout: (PartnerProductOffer) -> Unit,
    val onDismissCheckout: () -> Unit,
    val onEnterFullDashboard: () -> Unit,
    val onOpenBudgetBalancer: () -> Unit = {},
    val onDismissBudgetBalancer: () -> Unit = {},
    val onRetryBudgetBalancer: () -> Unit = {},
    val onApplyBudgetBalancerScenario: (BudgetBalancerScenario) -> Unit = {},
    val onOpenDepositAgent: () -> Unit = {},
    val onOpenHtmlReport: () -> Unit = {}
)

@Composable
fun ReviewWizardScreen(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    wizardState: ReviewWizardState,
    reportState: ReportUiState,
    canSendEmail: Boolean,
    callbacks: ReviewWizardCallbacks,
    agentProfile: AuthMeResponse? = null
) {
    BackHandler {
        if (wizardState.previousStepOrNull() != null) {
            callbacks.onPreviousStep()
        } else {
            callbacks.onSkipToDashboard()
        }
    }

    val goals = calculation?.goals.orEmpty()
    val overview = remember(dashboard, calculation, wizardState.presentationGoals, wizardState.draftsByStep) {
        PresentationInsightsEngine.computePlanMonthlyOverview(
            dashboard = dashboard,
            calculation = calculation,
            wizardState = wizardState
        )
    }
    val balancerAssessment = remember(overview, dashboard, calculation) {
        PlanBudgetBalancerEngine.assess(
            overview = overview,
            dashboard = dashboard,
            calculation = calculation
        )
    }

    // Track already-seen flow keys so forward navigation plays Athena's live typing effect
    // while going "Back" opens content immediately.
    var visitedKeys by remember(dashboard.clientId) {
        mutableStateOf<Set<String>>(emptySet())
    }

    EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Surface(
                    color = AlabasterBackground.copy(alpha = 0.96f),
                    border = BorderStroke(0.8.dp, SubtleHairlineOutline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "РАЗБОР ФИНАНСОВОГО ПЛАНА",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.6.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 14.sp
                                    ),
                                    color = BrassSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = callbacks.onSkipToDashboard,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("wizard_skip_top_btn")
                                ) {
                                    Text(
                                        text = "Дашборд",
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

                            if (wizardState.totalGoalSteps > 0) {
                                PresentationProgressStrip(wizardState = wizardState)
                            }
                        }
                    }
                }
            },
            bottomBar = {
                ReviewWizardBottomBar(
                    wizardState = wizardState,
                    onPrevious = callbacks.onPreviousStep,
                    onNext = callbacks.onNextStep,
                    onStart = callbacks.onStartWizard,
                    onEnterDashboard = callbacks.onEnterFullDashboard
                )
            }
        ) { innerPadding ->
            // Keying AnimatedContent by unique flowKey (intro / goal_<idx> / final) guarantees
            // a fresh ScrollState(0) on EVERY transition, even between two accumulation goals.
            AnimatedContent(
                targetState = wizardState.currentFlowKey,
                transitionSpec = {
                    fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(140))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "review_wizard_step_transition"
            ) { flowKey ->
                val stepScrollState = rememberScrollState(initial = 0)
                val shouldAnimate = remember(flowKey) { flowKey !in visitedKeys }
                val markVisited: () -> Unit = {
                    if (flowKey !in visitedKeys) {
                        visitedKeys = visitedKeys + flowKey
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(stepScrollState)
                        .padding(horizontal = 20.dp)
                        .padding(top = 14.dp, bottom = 52.dp)
                        .testTag("wizard_scroll_container_$flowKey"),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                    ) {
                        when (flowKey) {
                            "intro" -> WizardIntroBody(
                                overview = overview,
                                balancerAssessment = balancerAssessment,
                                wizardState = wizardState,
                                reportState = reportState,
                                animateTyping = shouldAnimate,
                                onStepRevealed = markVisited,
                                onOpenBudgetBalancer = callbacks.onOpenBudgetBalancer,
                                onSkip = callbacks.onSkipToDashboard,
                                onDownloadDraftPdf = { callbacks.onDownloadPdf("intro") }
                            )
                            "final" -> WizardFinalBody(
                                dashboard = dashboard,
                                calculation = calculation,
                                overview = overview,
                                reportState = reportState,
                                canSendEmail = canSendEmail,
                                animateTyping = shouldAnimate,
                                onStepRevealed = markVisited,
                                onDownloadPdf = { callbacks.onDownloadPdf("final") },
                                onSendEmail = callbacks.onSendEmail
                            )
                            "action_steps" -> WizardActionStepsBody(
                                dashboard = dashboard,
                                calculation = calculation,
                                wizardState = wizardState,
                                agentProfile = agentProfile,
                                animateTyping = shouldAnimate,
                                onStepRevealed = markVisited,
                                onOpenDepositAgent = callbacks.onOpenDepositAgent,
                                onOpenHtmlReport = callbacks.onOpenHtmlReport
                            )
                            else -> {
                                val resolvedGoal = wizardState.presentationGoals.firstOrNull { it.id == flowKey }
                                    ?: wizardState.currentPresentationGoal
                                    ?: wizardState.draftsByStep[wizardState.currentStep]?.let { d ->
                                        PresentationGoalStep(
                                            id = flowKey,
                                            goalIndex = d.goalIndex,
                                            stepKind = d.step,
                                            draft = d,
                                            shortLabel = d.step.shortTitle
                                        )
                                    }

                                if (resolvedGoal != null) {
                                    val stepNumber = (wizardState.presentationGoals.indexOfFirst { it.id == resolvedGoal.id }
                                        .takeIf { it >= 0 } ?: wizardState.stepIndexInPyramid.coerceAtLeast(0)) + 1
                                    val totalSteps = wizardState.totalGoalSteps.coerceAtLeast(1)
                                    val goalDto = goals.getOrNull(resolvedGoal.goalIndex)

                                    when (resolvedGoal.stepKind) {
                                        ReviewWizardStep.RESERVE -> ReservePresentationStepBody(
                                            stepNumber = stepNumber,
                                            totalSteps = totalSteps,
                                            dashboard = dashboard,
                                            goalStep = resolvedGoal,
                                            goalDto = goalDto,
                                            allDrafts = wizardState.draftsByStep,
                                            overview = overview,
                                            animateTyping = shouldAnimate,
                                            onStepRevealed = markVisited
                                        )
                                        ReviewWizardStep.LIFE -> LifePresentationStepBody(
                                            stepNumber = stepNumber,
                                            totalSteps = totalSteps,
                                            dashboard = dashboard,
                                            goalStep = resolvedGoal,
                                            goalDto = goalDto,
                                            allDrafts = wizardState.draftsByStep,
                                            overview = overview,
                                            animateTyping = shouldAnimate,
                                            onStepRevealed = markVisited
                                        )
                                        ReviewWizardStep.PENSION -> PensionPresentationStepBody(
                                            stepNumber = stepNumber,
                                            totalSteps = totalSteps,
                                            dashboard = dashboard,
                                            goalStep = resolvedGoal,
                                            goalDto = goalDto,
                                            allDrafts = wizardState.draftsByStep,
                                            overview = overview,
                                            animateTyping = shouldAnimate,
                                            onStepRevealed = markVisited
                                        )
                                        else -> MainGoalPresentationStepBody(
                                            stepNumber = stepNumber,
                                            totalSteps = totalSteps,
                                            dashboard = dashboard,
                                            goalStep = resolvedGoal,
                                            goalDto = goalDto,
                                            allDrafts = wizardState.draftsByStep,
                                            overview = overview,
                                            animateTyping = shouldAnimate,
                                            onStepRevealed = markVisited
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

    PlanBudgetBalancerSheet(
        state = wizardState.budgetBalancer,
        onDismiss = callbacks.onDismissBudgetBalancer,
        onRetry = callbacks.onRetryBudgetBalancer,
        onApplyScenario = callbacks.onApplyBudgetBalancerScenario
    )
}

@Composable
private fun PresentationProgressStrip(wizardState: ReviewWizardState) {
    val goalSteps = wizardState.presentationGoals
    val labels = if (goalSteps.isNotEmpty()) {
        goalSteps.map { it.shortLabel }
    } else {
        wizardState.activePyramidSteps.map { it.shortTitle }
    }
    if (labels.isEmpty()) return

    val activeIdx = when (wizardState.currentStep) {
        ReviewWizardStep.INTRO -> -1
        ReviewWizardStep.FINAL, ReviewWizardStep.ACTION_STEPS -> labels.size
        else -> wizardState.stepIndexInPyramid
    }
    val compactMode = labels.size > 4 || LocalDensity.current.fontScale >= 1.2f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { idx, label ->
                val isDone = idx < activeIdx
                val isCurrent = idx == activeIdx
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                when {
                                    isDone -> EmeraldPrimary
                                    isCurrent -> BrassSecondary
                                    else -> SubtleHairlineOutline
                                }
                            )
                    )
                    if (!compactMode) {
                        Text(
                            text = "${idx + 1}. $label",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = when {
                                isCurrent -> EmeraldPrimary
                                isDone -> CharcoalOnBackground
                                else -> MutedSageOnSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val fullGoalTitle = goalSteps.getOrNull(activeIdx)?.draft?.goalName
            ?: labels.getOrNull(activeIdx).orEmpty()
        val statusCaption = when (wizardState.currentStep) {
            ReviewWizardStep.INTRO -> "Обзор плана • впереди ${labels.size} ${stepsWord(labels.size)} по целям"
            ReviewWizardStep.FINAL -> "Итоговая шпаргалка • коротко по целям и портфелям"
            ReviewWizardStep.ACTION_STEPS -> "Конкретные шаги • депозит, защита и брокерский счёт"
            else -> "Шаг ${activeIdx + 1} из ${labels.size} • $fullGoalTitle"
        }
        if (compactMode ||
            wizardState.currentStep == ReviewWizardStep.INTRO ||
            wizardState.currentStep == ReviewWizardStep.FINAL ||
            wizardState.currentStep == ReviewWizardStep.ACTION_STEPS
        ) {
            Text(
                text = statusCaption,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp
                ),
                color = EmeraldPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WizardIntroBody(
    overview: PlanMonthlyOverview,
    balancerAssessment: BudgetBalanceAssessment,
    wizardState: ReviewWizardState,
    reportState: ReportUiState,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit,
    onOpenBudgetBalancer: () -> Unit,
    onSkip: () -> Unit,
    onDownloadDraftPdf: () -> Unit
) {
    val stepsCount = wizardState.totalGoalSteps

    val advisorTitle = when (overview.budgetStatus) {
        BudgetHealthStatus.DEFICIT -> "Честный разбор: план нужно облегчить"
        BudgetHealthStatus.TIGHT -> "План сходится — нагрузка плотная"
        BudgetHealthStatus.COMFORTABLE -> "План готов и комфортно ложится в бюджет"
        BudgetHealthStatus.UNKNOWN -> "Ваш финансовый план готов — главное в цифрах"
    }

    val advisorMessage = when (overview.budgetStatus) {
        BudgetHealthStatus.DEFICIT -> {
            val free = overview.freeBeforePlan ?: 0.0
            val deficit = abs(overview.cashflowBalanceAfterPlan ?: 0.0)
            val heaviestNote = overview.heaviestGoal?.let {
                " Сильнее всего тянет цель «${it.goalName}» — ${OnboardingFormatters.formatRub(it.monthlyAmount)}/мес (${it.shareOfMonthlyPct}% платежа)."
            }.orEmpty()
            "Скажу прямо: чтобы выполнить все цели в выбранные сроки, нужно откладывать ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес, а после расходов у вас остаётся ${OnboardingFormatters.formatRub(free)}/мес — не хватает ${OnboardingFormatters.formatRub(deficit)}/мес.$heaviestNote Ниже видно весь расклад."
        }
        BudgetHealthStatus.TIGHT -> {
            val rest = overview.cashflowBalanceAfterPlan ?: 0.0
            "Чтобы достичь всех ${overview.goalsCount} ${goalsWord(overview.goalsCount)}, нужно откладывать ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес — это ${overview.loadOfFreeCashflowPct ?: 0}% вашего свободного остатка, на руках останется ${OnboardingFormatters.formatRub(rest)}/мес. Давайте за $stepsCount ${stepsWord(stepsCount)} разберём каждую цель, чтобы вы точно понимали, куда идёт каждый рубль."
        }
        BudgetHealthStatus.COMFORTABLE -> {
            val rest = overview.cashflowBalanceAfterPlan ?: 0.0
            "Хорошая новость: план реалистичен. Для всех целей достаточно откладывать ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес (${overview.loadOfFreeCashflowPct ?: 0}% свободного остатка), и у вас останется ${OnboardingFormatters.formatRub(rest)}/мес на обычную жизнь. Сейчас за $stepsCount ${stepsWord(stepsCount)} разберём каждую цель простым языком."
        }
        BudgetHealthStatus.UNKNOWN -> {
            val initNote = if (overview.totalInitialCapital > 0.0) {
                " и разместить ${OnboardingFormatters.formatRub(overview.totalInitialCapital)} на старте"
            } else {
                ""
            }
            "Чтобы прийти ко всем ${overview.goalsCount} ${goalsWord(overview.goalsCount)} в срок, нужно откладывать ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес$initNote. Ниже — понятная разбивка, сколько уходит на каждую цель, а дальше за $stepsCount ${stepsWord(stepsCount)} разберём детали."
        }
    }

    var contentVisible by remember(animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "step_intro_${overview.goalsCount}_${overview.totalMonthlyPayment.toLong()}",
            tag = "ГЛАВНОЕ В ПЛАНЕ",
            title = advisorTitle,
            message = advisorMessage,
            secondaryIsWarning = overview.budgetStatus == BudgetHealthStatus.DEFICIT,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(240)) + expandVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                wizardState.syncNotice?.takeIf { it.isNotBlank() }?.let { notice ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = com.example.ui.theme.MintSageContainer,
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_intro_sync_notice")
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp
                            ),
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                // #1 Hero: Exact monthly payment + start capital + total target capital
                MonthlyPaymentHeroCard(overview = overview)

                // #2 Honest Cashflow Check: Income vs Expenses vs Plan -> Surplus/Deficit + Rebalancer CTA
                BudgetRealityCheckCard(
                    overview = overview,
                    balancerAssessment = balancerAssessment,
                    onOpenBudgetBalancer = onOpenBudgetBalancer
                )

                // #3 Where every ruble of the monthly payment goes across ALL goals
                GoalsMonthlyBreakdownCard(overview = overview)

                // #4 When the monthly payment drops as near-term goals finish
                PaymentStepDownTimelineCard(phases = overview.paymentPhases)

                // Secondary skip & PDF links
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkip,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("wizard_intro_skip_btn")
                    ) {
                        Text(
                            text = "В дашборд",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onDownloadDraftPdf,
                        enabled = !reportState.isLoadingPdf,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("wizard_intro_pdf_btn")
                    ) {
                        if (reportState.isLoadingPdf) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = BrassSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "PDF-отчёт",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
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
private fun WizardFinalBody(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    overview: PlanMonthlyOverview,
    reportState: ReportUiState,
    canSendEmail: Boolean,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit,
    onDownloadPdf: () -> Unit,
    onSendEmail: () -> Unit
) {
    val context = LocalContext.current

    val finalTitle = if (overview.budgetStatus == BudgetHealthStatus.DEFICIT) {
        "Итоговая шпаргалка: главные цифры плана"
    } else {
        "Итоговая шпаргалка вашего плана готова"
    }

    val finalMessage = if (overview.budgetStatus == BudgetHealthStatus.DEFICIT) {
        val heaviest = overview.heaviestGoal?.goalName?.let { " «$it»" }.orEmpty()
        "Мы разобрали все цели. Ниже — короткая шпаргалка по распределению капитала и портфелям. Сначала выравниваем ежемесячный платёж (можно пересмотреть срок или сумму цели$heaviest в дашборде), а на следующем экране разберём конкретные шаги запуска."
    } else {
        "Теперь у вас перед глазами вся картина: ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес на цели и итоговый капитал ${OnboardingFormatters.formatRub(overview.totalTargetCapital)}. Ниже — короткая шпаргалка по капиталу и портфелям, а дальше перейдём к конкретным шагам запуска."
    }

    var contentVisible by remember(animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "step_final_${overview.goalsCount}_${overview.totalMonthlyPayment.toLong()}",
            tag = "ИТОГОВАЯ ШПАРГАЛКА",
            title = finalTitle,
            message = finalMessage,
            secondaryIsWarning = overview.budgetStatus == BudgetHealthStatus.DEFICIT,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(240)) + expandVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Top summary hero block
                MonthlyPaymentHeroCard(
                    overview = overview,
                    headerTag = "ИТОГОВАЯ ШПАРГАЛКА ПО ПЛАНУ"
                )

                // Concise 4-card breakdown: initial goals, monthly goals, initial portfolio, monthly portfolio
                WizardSummaryCheatSheetCards(calculation = calculation)

                // Document & Share Block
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
                            text = "Подробный финансовый отчёт",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground
                        )
                        Text(
                            text = "Полный PDF-документ с графиками роста капитала, таблицами по каждой цели и налоговыми вычетами.",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MutedSageOnSurfaceVariant
                        )
                        Button(
                            onClick = onDownloadPdf,
                            enabled = !reportState.isLoadingPdf,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("wizard_final_pdf_btn")
                        ) {
                            if (reportState.isLoadingPdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = PureCardSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Афина готовит PDF-отчёт…",
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Подробный финансовый отчёт (PDF)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val shareText = buildString {
                                        appendLine("Персональный финансовый план • ${dashboard.displayName}")
                                        appendLine("Откладывать в месяц: ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес")
                                        if (overview.totalInitialCapital > 0.0) {
                                            appendLine("Стартовый капитал: ${OnboardingFormatters.formatRub(overview.totalInitialCapital)}")
                                        }
                                        appendLine("Итоговый капитал по всем целям: ${OnboardingFormatters.formatRub(overview.totalTargetCapital)}")
                                        if (overview.totalStateBenefit > 0.0) {
                                            appendLine("Вычеты и господдержка: +${OnboardingFormatters.formatRub(overview.totalStateBenefit)}")
                                        }
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Финансовый план ${dashboard.displayName}")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(intent, "Поделиться планом"))
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("wizard_final_share_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Поделиться",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (canSendEmail && !dashboard.email.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = onSendEmail,
                                    enabled = !reportState.isSendingEmail,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("wizard_final_email_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "На Email",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun ReviewWizardBottomBar(
    wizardState: ReviewWizardState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStart: () -> Unit,
    onEnterDashboard: () -> Unit
) {
    Surface(
        color = AlabasterBackground.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SubtleHairlineOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (wizardState.currentStep) {
                ReviewWizardStep.INTRO -> {
                    val stepsCount = wizardState.totalGoalSteps
                    Button(
                        onClick = onStart,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("wizard_start_btn")
                    ) {
                        Text(
                            text = "Разобрать цели ($stepsCount ${stepsWord(stepsCount)})",
                            textAlign = TextAlign.Center,
                            maxLines = 2,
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
                ReviewWizardStep.FINAL -> {
                    OutlinedButton(
                        onClick = onPrevious,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("wizard_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("wizard_to_action_steps_btn")
                    ) {
                        Text(
                            text = "Конкретные шаги",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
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
                ReviewWizardStep.ACTION_STEPS -> {
                    OutlinedButton(
                        onClick = onPrevious,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("wizard_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = onEnterDashboard,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("wizard_enter_dashboard_btn")
                    ) {
                        Text(
                            text = "Открыть дашборд ПФП",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                else -> {
                    val nextLabelRaw = wizardState.nextGoalStepLabel()
                    val nextLabel = when {
                        nextLabelRaw.isNullOrBlank() -> "Далее"
                        nextLabelRaw.startsWith("Итог") -> "К итоговой шпаргалке"
                        else -> "Далее: $nextLabelRaw"
                    }
                    val compactBackBtn = LocalDensity.current.fontScale >= 1.3f
                    OutlinedButton(
                        onClick = onPrevious,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = if (compactBackBtn) 14.dp else 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("wizard_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            modifier = Modifier.size(17.dp)
                        )
                        if (!compactBackBtn) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Назад",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("wizard_next_btn")
                    ) {
                        Text(
                            text = nextLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PartnerCheckoutDialog(
    offer: PartnerProductOffer,
    isAlreadySubmitted: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val amountText = if (offer.isMonthlyAmount) {
        "${OnboardingFormatters.formatRub(offer.amount)} в месяц"
    } else {
        OnboardingFormatters.formatRub(offer.amount)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureCardSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = offer.provider.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = BrassSecondary
                )
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = offer.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CharcoalOnBackground
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmStoneSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Параметры заявки",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant
                        )
                        Text(
                            text = "Сумма: $amountText",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Ориентир: ${offer.highlightBadge}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalOnBackground
                        )
                        offer.secondaryBenefit?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                    }
                }
                if (isAlreadySubmitted) {
                    Text(
                        text = "Запрос на оформление уже зафиксирован в вашем плане. Персональный советник сопроводит открытие счёта.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPrimary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("checkout_confirm_btn")
            ) {
                Text(if (isAlreadySubmitted) "Готово" else "Зафиксировать заявку")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        }
    )
}

private fun stepsWord(count: Int): String = when {
    count % 100 in 11..14 -> "шагов"
    count % 10 == 1 -> "шаг"
    count % 10 in 2..4 -> "шага"
    else -> "шагов"
}

private fun goalsWord(count: Int): String = when {
    count % 100 in 11..14 -> "целей"
    count % 10 == 1 -> "цель"
    count % 10 in 2..4 -> "цели"
    else -> "целей"
}
