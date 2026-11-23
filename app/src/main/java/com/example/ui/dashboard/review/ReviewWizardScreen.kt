package com.example.ui.dashboard.review

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.ReportUiState
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialBotanicalCanvas
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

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
    val onEnterFullDashboard: () -> Unit
)

@Composable
fun ReviewWizardScreen(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    wizardState: ReviewWizardState,
    reportState: ReportUiState,
    canSendEmail: Boolean,
    callbacks: ReviewWizardCallbacks
) {
    BackHandler {
        if (wizardState.previousStepOrNull() != null) {
            callbacks.onPreviousStep()
        } else {
            callbacks.onSkipToDashboard()
        }
    }

    val goals = calculation?.goals.orEmpty()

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
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "FAMILY OFFICE • ПРЕЗЕНТАЦИЯ ПЛАНА",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.7.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = BrassSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                TextButton(
                                    onClick = callbacks.onSkipToDashboard,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("wizard_skip_top_btn")
                                ) {
                                    Text(
                                        text = "К дашборду",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (wizardState.activePyramidSteps.isNotEmpty()) {
                                PyramidProgressStrip(
                                    steps = wizardState.activePyramidSteps,
                                    currentStep = wizardState.currentStep
                                )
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
            AnimatedContent(
                targetState = wizardState.currentStep,
                transitionSpec = {
                    fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(140))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "review_wizard_step_transition"
            ) { step ->
                // Each step owns its own fresh ScrollState starting at 0,
                // guaranteeing the screen is ALWAYS at the top so Athena's message is immediately visible.
                val stepScrollState = rememberScrollState(initial = 0)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(stepScrollState)
                        .padding(horizontal = 20.dp)
                        .padding(top = 14.dp, bottom = 28.dp)
                        .testTag("wizard_scroll_container_${step.analyticsKey}"),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                    ) {
                        when (step) {
                            ReviewWizardStep.INTRO -> WizardIntroBody(
                                dashboard = dashboard,
                                calculation = calculation,
                                wizardState = wizardState,
                                reportState = reportState,
                                onSkip = callbacks.onSkipToDashboard,
                                onDownloadDraftPdf = { callbacks.onDownloadPdf("intro") }
                            )
                            ReviewWizardStep.RESERVE -> {
                                val draft = wizardState.draftsByStep[ReviewWizardStep.RESERVE]
                                if (draft != null) {
                                    ReservePresentationStepBody(
                                        dashboard = dashboard,
                                        draft = draft,
                                        goalDto = goals.getOrNull(draft.goalIndex)
                                    )
                                }
                            }
                            ReviewWizardStep.LIFE -> {
                                val draft = wizardState.draftsByStep[ReviewWizardStep.LIFE]
                                if (draft != null) {
                                    LifePresentationStepBody(
                                        draft = draft,
                                        goalDto = goals.getOrNull(draft.goalIndex)
                                    )
                                }
                            }
                            ReviewWizardStep.PENSION -> {
                                val draft = wizardState.draftsByStep[ReviewWizardStep.PENSION]
                                if (draft != null) {
                                    PensionPresentationStepBody(
                                        draft = draft,
                                        goalDto = goals.getOrNull(draft.goalIndex)
                                    )
                                }
                            }
                            ReviewWizardStep.MAIN_GOAL -> {
                                val draft = wizardState.draftsByStep[ReviewWizardStep.MAIN_GOAL]
                                if (draft != null) {
                                    MainGoalPresentationStepBody(
                                        dashboard = dashboard,
                                        draft = draft,
                                        goalDto = goals.getOrNull(draft.goalIndex),
                                        allDrafts = wizardState.draftsByStep
                                    )
                                }
                            }
                            ReviewWizardStep.FINAL -> WizardFinalBody(
                                dashboard = dashboard,
                                calculation = calculation,
                                wizardState = wizardState,
                                reportState = reportState,
                                canSendEmail = canSendEmail,
                                onDownloadPdf = { callbacks.onDownloadPdf("final") },
                                onSendEmail = callbacks.onSendEmail
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PyramidProgressStrip(
    steps: List<ReviewWizardStep>,
    currentStep: ReviewWizardStep
) {
    val activeIdx = when (currentStep) {
        ReviewWizardStep.INTRO -> -1
        ReviewWizardStep.FINAL -> steps.size
        else -> steps.indexOf(currentStep)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, step ->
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
                Text(
                    text = "${idx + 1}. ${step.shortTitle}",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WizardIntroBody(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    wizardState: ReviewWizardState,
    reportState: ReportUiState,
    onSkip: () -> Unit,
    onDownloadDraftPdf: () -> Unit
) {
    val goals = calculation?.goals.orEmpty()
    val totalCapital = calculation?.summary?.totalCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
    val shortTermReserve = PortfolioAnalytics.shortTermReserveCapital(goals)
    val longTermCapital = PortfolioAnalytics.longTermInvestmentCapital(goals)
    val longTermHorizon = PortfolioAnalytics.longTermHorizonLabel(goals)
    val totalBenefit = calculation?.summary?.totalStateBenefit
        ?: calculation?.summary?.taxBenefitsSummary?.totals?.totalStateBenefits
        ?: goals.sumOf(PortfolioAnalytics::effectiveTaxAndCofinancing)
    val stepsCount = wizardState.activePyramidSteps.size

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Athena speaks FIRST at the very top of the screen
        AthenaStepSpeechCard(
            tag = "ПЕРСОНАЛЬНЫЙ СОВЕТНИК",
            title = "Ваш финансовый план готов — давайте разберём его суть",
            message = "Я выстроила ваш план по классической пирамиде финансового планирования: сначала защитный фундамент (ликвидный резерв и страхование), затем долгосрочный рост с господдержкой и ваша главная цель. За $stepsCount ${stepsWord(stepsCount)} я простыми словами объясню, зачем нужен каждый уровень и как именно будут работать ваши деньги."
        )

        // Editorial emerald summary card
        val heroGradient = Brush.linearGradient(
            colors = listOf(Color(0xFF0A2C20), EmeraldPrimary, Color(0xFF154735))
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(heroGradient)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ИТОГ РАСЧЁТА",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFFE6CA8B),
                        maxLines = 1,
                        softWrap = false
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Целей: ${goals.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryOnPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val primaryCapital = if (shortTermReserve > 0.0 && longTermCapital > 0.0) {
                        longTermCapital
                    } else {
                        totalCapital
                    }
                    Text(
                        text = OnboardingFormatters.formatRub(primaryCapital),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IvoryOnPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    val horizonText = longTermHorizon?.let { " ($it)" }.orEmpty()
                    Text(
                        text = if (shortTermReserve > 0.0 && longTermCapital > 0.0) {
                            "Прогнозный долгосрочный капитал$horizonText"
                        } else {
                            "Прогнозный капитал по плану$horizonText"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC8D7D0)
                    )
                }

                if (shortTermReserve > 0.0 || totalBenefit > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.09f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (shortTermReserve > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Краткосрочный резерв (1 год)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFC8D7D0),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = OnboardingFormatters.formatRub(shortTermReserve),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = IvoryOnPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (totalBenefit > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Вычеты и господдержка",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFC8D7D0),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "+${OnboardingFormatters.formatRub(totalBenefit)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFF6D58E),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pyramid roadmap overview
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
                    text = "Что мы разберём по шагам",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
                wizardState.activePyramidSteps.forEachIndexed { idx, step ->
                    val draft = wizardState.draftsByStep[step]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MintSageContainer,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = draft?.goalName ?: step.shortTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = CharcoalOnBackground,
                                maxLines = 2
                            )
                            draft?.let { d ->
                                Text(
                                    text = "${termLabelRu(d.termMonths)} • ${OnboardingFormatters.formatRub(d.projectedCapital)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSageOnSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Secondary skip & PDF links
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSkip,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("wizard_intro_skip_btn")
            ) {
                Text(
                    text = "Весь дашборд",
                    maxLines = 1,
                    softWrap = false
                )
            }
            OutlinedButton(
                onClick = onDownloadDraftPdf,
                enabled = !reportState.isLoadingPdf,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("wizard_intro_pdf_btn")
            ) {
                if (reportState.isLoadingPdf) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.PictureAsPdf,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Скачать PDF",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WizardFinalBody(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    wizardState: ReviewWizardState,
    reportState: ReportUiState,
    canSendEmail: Boolean,
    onDownloadPdf: () -> Unit,
    onSendEmail: () -> Unit
) {
    val context = LocalContext.current
    val goals = calculation?.goals.orEmpty()
    val totalCapital = calculation?.summary?.totalCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
    val shortTermReserve = PortfolioAnalytics.shortTermReserveCapital(goals)
    val longTermCapital = PortfolioAnalytics.longTermInvestmentCapital(goals)
    val longTermHorizon = PortfolioAnalytics.longTermHorizonLabel(goals)
    val totalBenefit = calculation?.summary?.totalStateBenefit
        ?: calculation?.summary?.taxBenefitsSummary?.totals?.totalStateBenefits
        ?: goals.sumOf(PortfolioAnalytics::effectiveTaxAndCofinancing)
    val loadPct = ReviewWizardCalculator.computeFreeCashflowLoadPercent(dashboard, wizardState.draftsByStep)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ИТОГ ПРЕЗЕНТАЦИИ",
            title = "Теперь у вас есть полная картина вашего плана",
            message = "Мы прошли все уровни финансовой пирамиды — от защитного резерва и страхового щита до долгосрочного капитала и главной цели. Теперь вы можете перейти в полный дашборд для детального просмотра портфелей, вычетов и продуктов, или сразу сохранить PDF-отчёт."
        )

        // Final Summary Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = EmeraldPrimary,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val primaryCapital = if (shortTermReserve > 0.0 && longTermCapital > 0.0) {
                    longTermCapital
                } else {
                    totalCapital
                }
                Text(
                    text = if (shortTermReserve > 0.0 && longTermCapital > 0.0 && !longTermHorizon.isNullOrBlank()) {
                        "ДОЛГОСРОЧНЫЙ КАПИТАЛ ($longTermHorizon)".uppercase()
                    } else {
                        "ИТОГОВЫЙ ПРОГНОЗНЫЙ КАПИТАЛ"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = Color(0xFFE6CA8B)
                )
                Text(
                    text = OnboardingFormatters.formatRub(primaryCapital),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = IvoryOnPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (shortTermReserve > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Резерв (1 год): ${OnboardingFormatters.formatRub(shortTermReserve)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryOnPrimary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (totalBenefit > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFF6D58E).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "Вычеты и ПДС: +${OnboardingFormatters.formatRub(totalBenefit)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFF6D58E),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    loadPct?.let { pct ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (pct > 100) TerracottaError.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Свободный поток: $pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryOnPrimary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Clean summary of all reviewed pyramid steps
        if (wizardState.activePyramidSteps.isNotEmpty()) {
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
                        text = "Сводка уровней вашего плана",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary
                    )
                    wizardState.activePyramidSteps.forEachIndexed { idx, step ->
                        val draft = wizardState.draftsByStep[step] ?: return@forEachIndexed
                        if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = draft.goalName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = CharcoalOnBackground,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = termLabelRu(draft.termMonths),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSageOnSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = OnboardingFormatters.formatRub(draft.projectedCapital),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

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
                    text = "Отчёт по финансовому плану",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = CharcoalOnBackground
                )
                OutlinedButton(
                    onClick = onDownloadPdf,
                    enabled = !reportState.isLoadingPdf,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wizard_final_pdf_btn")
                ) {
                    if (reportState.isLoadingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Открыть PDF-отчёт")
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
                                appendLine("Прогнозный капитал: ${OnboardingFormatters.formatRub(totalCapital)}")
                                if (shortTermReserve > 0.0) {
                                    appendLine("Финансовый резерв: ${OnboardingFormatters.formatRub(shortTermReserve)}")
                                }
                                if (totalBenefit > 0.0) {
                                    appendLine("Вычеты и господдержка: +${OnboardingFormatters.formatRub(totalBenefit)}")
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
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("wizard_final_share_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Поделиться", maxLines = 1, softWrap = false)
                    }

                    if (canSendEmail && !dashboard.email.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onSendEmail,
                            enabled = !reportState.isSendingEmail,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("wizard_final_email_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("На Email", maxLines = 1, softWrap = false)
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
                    val stepsCount = wizardState.activePyramidSteps.size
                    Button(
                        onClick = onStart,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("wizard_start_btn")
                    ) {
                        Text(
                            text = "Начать презентацию ($stepsCount ${stepsWord(stepsCount)})",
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
                ReviewWizardStep.FINAL -> {
                    OutlinedButton(
                        onClick = onPrevious,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .height(50.dp)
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
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("wizard_enter_dashboard_btn")
                    ) {
                        Text(
                            text = "Перейти в полный дашборд ПФП",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                else -> {
                    val nextStep = wizardState.nextStepOrNull()
                    val nextLabel = when (nextStep) {
                        ReviewWizardStep.LIFE -> "Далее: Защита жизни"
                        ReviewWizardStep.PENSION -> "Далее: Пенсия"
                        ReviewWizardStep.MAIN_GOAL -> {
                            val mainName = wizardState.draftsByStep[ReviewWizardStep.MAIN_GOAL]?.goalName
                            if (!mainName.isNullOrBlank() && mainName.length <= 18) "Далее: $mainName" else "Далее: Главная цель"
                        }
                        ReviewWizardStep.FINAL -> "К итогам плана"
                        else -> "Далее"
                    }
                    OutlinedButton(
                        onClick = onPrevious,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("wizard_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Назад", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("wizard_next_btn")
                    ) {
                        Text(
                            text = nextLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
