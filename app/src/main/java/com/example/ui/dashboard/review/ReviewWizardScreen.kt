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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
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
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialBotanicalCanvas
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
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

    val offers = remember(dashboard, wizardState.draftsByStep) {
        ReviewWizardCalculator.buildPartnerOffers(dashboard, wizardState.draftsByStep)
    }

    EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top row: Brand tag + Skip link
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "FAMILY OFFICE • РАЗБОР ПЛАНА",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.8.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = BrassSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                TextButton(
                                    onClick = callbacks.onSkipToDashboard,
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

                            // Pyramid 4-step progress indicator
                            if (wizardState.activePyramidSteps.isNotEmpty()) {
                                PyramidProgressStrip(
                                    steps = wizardState.activePyramidSteps,
                                    currentStep = wizardState.currentStep
                                )
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                        ) {
                            AnimatedContent(
                                targetState = wizardState.currentStep,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                                },
                                label = "review_wizard_step_transition"
                            ) { step ->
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
                                            ReserveReviewStepBody(
                                                dashboard = dashboard,
                                                draft = draft,
                                                selectedProductIds = wizardState.selectedProductIds,
                                                offers = offers,
                                                onUpdateDraft = callbacks.onUpdateDraft,
                                                onSelectReserveChoice = callbacks.onSelectReserveChoice
                                            )
                                        }
                                    }
                                    ReviewWizardStep.LIFE -> {
                                        val draft = wizardState.draftsByStep[ReviewWizardStep.LIFE]
                                        if (draft != null) {
                                            LifeReviewStepBody(
                                                draft = draft,
                                                selectedProductIds = wizardState.selectedProductIds,
                                                offers = offers,
                                                onUpdateDraft = callbacks.onUpdateDraft,
                                                onToggleProduct = callbacks.onToggleProduct
                                            )
                                        }
                                    }
                                    ReviewWizardStep.PENSION -> {
                                        val draft = wizardState.draftsByStep[ReviewWizardStep.PENSION]
                                        if (draft != null) {
                                            PensionReviewStepBody(
                                                draft = draft,
                                                selectedProductIds = wizardState.selectedProductIds,
                                                offers = offers,
                                                onUpdateDraft = callbacks.onUpdateDraft,
                                                onToggleProduct = callbacks.onToggleProduct
                                            )
                                        }
                                    }
                                    ReviewWizardStep.MAIN_GOAL -> {
                                        val draft = wizardState.draftsByStep[ReviewWizardStep.MAIN_GOAL]
                                        if (draft != null) {
                                            MainGoalReviewStepBody(
                                                dashboard = dashboard,
                                                draft = draft,
                                                allDrafts = wizardState.draftsByStep,
                                                selectedProductIds = wizardState.selectedProductIds,
                                                offers = offers,
                                                onUpdateDraft = callbacks.onUpdateDraft,
                                                onToggleProduct = callbacks.onToggleProduct
                                            )
                                        }
                                    }
                                    ReviewWizardStep.FINAL -> WizardFinalBody(
                                        dashboard = dashboard,
                                        calculation = calculation,
                                        wizardState = wizardState,
                                        offers = offers,
                                        reportState = reportState,
                                        canSendEmail = canSendEmail,
                                        onDownloadPdf = { callbacks.onDownloadPdf("final") },
                                        onSendEmail = callbacks.onSendEmail,
                                        onOpenCheckout = callbacks.onOpenCheckout
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    wizardState.checkoutOffer?.let { offer ->
        PartnerCheckoutDialog(
            offer = offer,
            isAlreadySubmitted = offer.id in wizardState.submittedCheckoutIds,
            onConfirm = { callbacks.onConfirmCheckout(offer) },
            onDismiss = callbacks.onDismissCheckout
        )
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

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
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

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Editorial emerald hero summary card
        val heroGradient = Brush.linearGradient(
            colors = listOf(Color(0xFF0A2C20), EmeraldPrimary, Color(0xFF154735))
        )
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(heroGradient)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ВАШ ПЛАН ГОТОВ",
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

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = OnboardingFormatters.formatRub(totalCapital),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 31.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IvoryOnPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Совокупный прогнозный капитал по плану",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC8D7D0)
                    )
                }

                // Explicit separation of short-term reserve vs long-term capital
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.09f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        if (longTermCapital > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val horizonSuffix = longTermHorizon?.let { " ($it)" }.orEmpty()
                                Text(
                                    text = "Инвестиционный капитал$horizonSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFC8D7D0),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(longTermCapital),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFF6D58E),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (totalBenefit > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF6D58E).copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Господдержка и налоговые вычеты: +${OnboardingFormatters.formatRub(totalBenefit)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFF6D58E),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Athena intro card explaining the pyramid logic
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AthenaLeafSeal(size = 26.dp)
                    Text(
                        text = "АФИНА • ПЕРСОНАЛЬНЫЙ СОВЕТНИК",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrassSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Text(
                    text = "Пройдёмся по вашему плану за ${wizardState.activePyramidSteps.size} шага",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
                Text(
                    text = "Чтобы не перегружать вас десятками таблиц, мы разберём план по пирамиде финансового планирования: от базового резерва и защиты семьи к пенсионному капиталу и вашей главной цели. На каждом шаге вы сможете подстроить суммы и выбрать удобные продукты.",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                    color = CharcoalOnBackground.copy(alpha = 0.88f)
                )

                // Pyramid roadmap chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                            Text(
                                text = draft?.goalName ?: step.shortTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CharcoalOnBackground,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Secondary skip & draft PDF links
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
                        text = "Черновик PDF",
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
    offers: List<PartnerProductOffer>,
    reportState: ReportUiState,
    canSendEmail: Boolean,
    onDownloadPdf: () -> Unit,
    onSendEmail: () -> Unit,
    onOpenCheckout: (PartnerProductOffer) -> Unit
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
    val basket = offers.filter { it.id in wizardState.selectedProductIds }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AthenaStepSpeechCard(
            tag = "ИТОГ • ПЛАН УТВЕРЖДЁН",
            title = "Ваш персональный план настроен",
            message = "Все корректировки применены. Вы можете скачать обновлённый PDF-отчёт, отправить его себе или перейти к пошаговому оформлению выбранных продуктов."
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
                Text(
                    text = "ИТОГОВЫЙ ПРОГНОЗНЫЙ КАПИТАЛ",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = Color(0xFFE6CA8B)
                )
                Text(
                    text = OnboardingFormatters.formatRub(totalCapital),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = IvoryOnPrimary
                )
                if (shortTermReserve > 0.0 || longTermCapital > 0.0) {
                    val parts = buildList {
                        if (shortTermReserve > 0.0) add("Резерв (1 год): ${OnboardingFormatters.formatRub(shortTermReserve)}")
                        if (longTermCapital > 0.0) {
                            val h = longTermHorizon?.let { " ($it)" }.orEmpty()
                            add("Инвестиции$h: ${OnboardingFormatters.formatRub(longTermCapital)}")
                        }
                    }
                    Text(
                        text = parts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC8D7D0)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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

        // Sync status badge if syncing/synced
        if (wizardState.isSyncingBackend || !wizardState.syncNotice.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MintSageContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (wizardState.isSyncingBackend) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldPrimary)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (wizardState.isSyncingBackend) {
                            "Синхронизируем обновлённые параметры с сервером для PDF..."
                        } else {
                            wizardState.syncNotice.orEmpty()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CharcoalOnBackground
                    )
                }
            }
        }

        // Document & Share Block
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Документ ПФП",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CharcoalOnBackground
                )
                Button(
                    onClick = onDownloadPdf,
                    enabled = !reportState.isLoadingPdf && !wizardState.isSyncingBackend,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("wizard_final_pdf_btn")
                ) {
                    if (reportState.isLoadingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = IvoryOnPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Скачать обновлённый PDF-отчёт")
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
                                if (totalBenefit > 0.0) {
                                    appendLine("Вычеты и господдержка: +${OnboardingFormatters.formatRub(totalBenefit)}")
                                }
                                if (basket.isNotEmpty()) {
                                    appendLine("Выбранные продукты: ${basket.joinToString(", ") { it.title }}")
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Финансовый план ${dashboard.displayName}")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "Отправить план в Telegram или мессенджер"))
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
                        Text("В Telegram", maxLines = 1, softWrap = false)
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

        // Basket of Selected Products
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Ваша корзина продуктов (${basket.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground
                    )
                }

                if (basket.isEmpty()) {
                    Text(
                        text = "Вы не отметили продукты на шагах презентации — их всегда можно подключить во вкладке «Продукты» основного дашборда.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                } else {
                    basket.forEachIndexed { idx, offer ->
                        if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline)
                        val isSubmitted = offer.id in wizardState.submittedCheckoutIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = offer.provider.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassSecondary
                                )
                                Text(
                                    text = offer.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CharcoalOnBackground,
                                    maxLines = 2
                                )
                                val sumText = if (offer.isMonthlyAmount) {
                                    "${OnboardingFormatters.formatRub(offer.amount)}/мес"
                                } else {
                                    OnboardingFormatters.formatRub(offer.amount)
                                }
                                Text(
                                    text = "$sumText • ${offer.highlightBadge}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSageOnSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onOpenCheckout(offer) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSubmitted) MintSageContainer else EmeraldPrimary,
                                    contentColor = if (isSubmitted) EmeraldPrimary else IvoryOnPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("wizard_checkout_${offer.id}")
                            ) {
                                Text(
                                    text = if (isSubmitted) "Заявка ✓" else "Оформить →",
                                    style = MaterialTheme.typography.labelMedium,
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
                            .height(52.dp)
                            .testTag("wizard_start_btn")
                    ) {
                        Text(
                            text = "Начать обзор и настройку ($stepsCount ${stepsWord(stepsCount)})",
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
                        ReviewWizardStep.FINAL -> "Утвердить план"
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
