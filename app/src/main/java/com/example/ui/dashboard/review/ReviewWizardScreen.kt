package com.example.ui.dashboard.review

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import com.example.ui.onboarding.components.AthenaStepUiReveal
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalQuestionnaireTokens
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.QuestionnaireStageCanvas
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
    val onOpenHtmlReport: () -> Unit = {},
    val postCalcBalancerCallbacks: PostCalcGoalBalancerCallbacks = PostCalcGoalBalancerCallbacks()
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
    if (wizardState.postCalcBalancer.isActive) {
        PostCalcGoalBalancerFlow(
            state = wizardState.postCalcBalancer,
            callbacks = callbacks.postCalcBalancerCallbacks
        )
        return
    }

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

    // Track already-seen flow keys so forward navigation plays smooth animations
    // while going "Back" opens content immediately.
    var visitedKeys by remember(dashboard.clientId) {
        mutableStateOf<Set<String>>(emptySet())
    }

    fun orderIndexOf(flowKey: String): Int = when (flowKey) {
        "intro" -> -1
        "final" -> wizardState.presentationGoals.size + 1
        "action_steps" -> wizardState.presentationGoals.size + 2
        else -> wizardState.presentationGoals.indexOfFirst { it.id == flowKey }
            .takeIf { it >= 0 } ?: 0
    }

    val stageTokens = LocalQuestionnaireTokens.current
    QuestionnaireStageCanvas(
        tokens = stageTokens,
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                if (wizardState.currentStep != ReviewWizardStep.INTRO) {
                    ReviewWizardBottomBar(
                        wizardState = wizardState,
                        onPrevious = callbacks.onPreviousStep,
                        onNext = callbacks.onNextStep,
                        onEnterDashboard = callbacks.onEnterFullDashboard
                    )
                }
            }
        ) { innerPadding ->
            // Keying AnimatedContent by unique flowKey guarantees fresh state & smooth directional story slides.
            AnimatedContent(
                targetState = wizardState.currentFlowKey,
                transitionSpec = {
                    val forward = orderIndexOf(targetState) >= orderIndexOf(initialState)
                    val enterSlide = slideInHorizontally(
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    ) { fullWidth -> if (forward) fullWidth / 4 else -fullWidth / 4 }
                    val exitSlide = slideOutHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) { fullWidth -> if (forward) -fullWidth / 6 else fullWidth / 6 }
                    (enterSlide + fadeIn(tween(280))) togetherWith (exitSlide + fadeOut(tween(180)))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "review_wizard_step_transition"
            ) { flowKey ->
                val shouldAnimate = remember(flowKey) { flowKey !in visitedKeys }
                val markVisited: () -> Unit = {
                    if (flowKey !in visitedKeys) {
                        visitedKeys = visitedKeys + flowKey
                    }
                }

                if (flowKey == "intro") {
                    WizardStoryIntroScreen(
                        overview = overview,
                        presentationGoals = wizardState.presentationGoals,
                        animateEntrance = shouldAnimate,
                        onStepRevealed = markVisited,
                        onStartStory = callbacks.onStartWizard,
                        onOpenBudgetBalancer = callbacks.onOpenBudgetBalancer,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val stepScrollState = rememberScrollState(initial = 0)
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
                                        val goalDto = goals.getOrNull(resolvedGoal.goalIndex)

                                        when (resolvedGoal.stepKind) {
                                            ReviewWizardStep.RESERVE -> ReserveStoryScreen(
                                                dashboard = dashboard,
                                                goalStep = resolvedGoal,
                                                goalDto = goalDto,
                                                allDrafts = wizardState.draftsByStep,
                                                overview = overview,
                                                animateEntrance = shouldAnimate,
                                                onStepRevealed = markVisited
                                            )
                                            ReviewWizardStep.LIFE -> LifeStoryScreen(
                                                dashboard = dashboard,
                                                goalStep = resolvedGoal,
                                                goalDto = goalDto,
                                                allDrafts = wizardState.draftsByStep,
                                                overview = overview,
                                                animateEntrance = shouldAnimate,
                                                onStepRevealed = markVisited
                                            )
                                            ReviewWizardStep.PENSION -> PensionStoryScreen(
                                                dashboard = dashboard,
                                                goalStep = resolvedGoal,
                                                goalDto = goalDto,
                                                allDrafts = wizardState.draftsByStep,
                                                overview = overview,
                                                animateEntrance = shouldAnimate,
                                                onStepRevealed = markVisited
                                            )
                                            else -> MainGoalStoryScreen(
                                                dashboard = dashboard,
                                                goalStep = resolvedGoal,
                                                goalDto = goalDto,
                                                allDrafts = wizardState.draftsByStep,
                                                overview = overview,
                                                animateEntrance = shouldAnimate,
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
    }

    PlanBudgetBalancerSheet(
        state = wizardState.budgetBalancer,
        onDismiss = callbacks.onDismissBudgetBalancer,
        onRetry = callbacks.onRetryBudgetBalancer,
        onApplyScenario = callbacks.onApplyBudgetBalancerScenario
    )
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

        AthenaStepUiReveal(visible = contentVisible) {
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
    onEnterDashboard: () -> Unit
) {
    val obsidianBarBg = Color(0xF50B0F16)
    val obsidianBorder = Color(0xFF283142)
    val champagneGold = Color(0xFFE5C478)
    val champagneInk = Color(0xFF14110A)
    val ivoryText = Color(0xFFF6F1E6)

    Surface(
        color = obsidianBarBg,
        border = BorderStroke(1.dp, obsidianBorder.copy(alpha = 0.75f))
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
                ReviewWizardStep.FINAL -> {
                    OutlinedButton(
                        onClick = onPrevious,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, obsidianBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ivoryText),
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = champagneGold,
                            contentColor = champagneInk
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("wizard_to_action_steps_btn")
                    ) {
                        Text(
                            text = "Запустить план",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Bold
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
                        border = BorderStroke(1.dp, obsidianBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ivoryText),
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = champagneGold,
                            contentColor = champagneInk
                        ),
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
                                fontWeight = FontWeight.Bold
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
                    OutlinedButton(
                        onClick = onPrevious,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, obsidianBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ivoryText),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = champagneGold,
                            contentColor = champagneInk
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("wizard_next_btn")
                    ) {
                        Text(
                            text = nextLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold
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
