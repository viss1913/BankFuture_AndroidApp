package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AuthMeResponse
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.budget.MonthlyCheckInCallbacks
import com.example.ui.dashboard.budget.MonthlyCheckInScreen
import com.example.ui.dashboard.budget.MonthlyCheckInStep
import com.example.ui.dashboard.budget.MonthlyCheckInUiState
import com.example.ui.dashboard.chat.AthenaChatUiState
import com.example.ui.dashboard.chat.AthenaLiveChatScreen
import com.example.ui.dashboard.components.FamilyOfficeBottomBar
import com.example.ui.dashboard.components.GoalEditModalDialog
import com.example.ui.dashboard.components.RawJsonInspectorDialog
import com.example.ui.dashboard.components.RebalanceCheckInDialog
import com.example.ui.dashboard.components.ReferralPartnerCheckoutDialog
import com.example.ui.dashboard.components.ReportViewerDialog
import com.example.ui.dashboard.review.PartnerProductOffer
import com.example.ui.dashboard.review.ReviewWizardCallbacks
import com.example.ui.dashboard.review.ReviewWizardScreen
import com.example.ui.dashboard.sections.DashboardBenefitsSection
import com.example.ui.dashboard.sections.DashboardBudgetHealthCard
import com.example.ui.dashboard.sections.DashboardGoalsSection
import com.example.ui.dashboard.sections.DashboardMoreSection
import com.example.ui.dashboard.sections.DashboardOverviewSection
import com.example.ui.dashboard.sections.DashboardProductsSection
import com.example.ui.dashboard.sections.HomeAthenaTipBanner
import com.example.ui.dashboard.sections.HomeCapitalSparklineCard
import com.example.ui.dashboard.sections.HomeFinancialPlanCard
import com.example.ui.dashboard.sections.HomeUpcomingEventsCard
import com.example.ui.dashboard.sections.PortfolioAuditPreviewSection
import com.example.ui.onboarding.risk.RiskProfileAdvisor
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
import com.example.ui.theme.WarmStoneSurfaceVariant
import java.util.Calendar

data class AthenaChatCallbacks(
    val onOpenChat: () -> Unit,
    val onOpenChatWithPrompt: (String) -> Unit,
    val onCloseChat: () -> Unit,
    val onInputChanged: (String) -> Unit,
    val onSendMessage: () -> Unit,
    val onSendQuickPrompt: (String) -> Unit,
    val onStopStreaming: () -> Unit,
    val onRetryLastMessage: () -> Unit,
    val onRefreshHistory: () -> Unit,
    val onClearHistory: () -> Unit
)

@Composable
fun ClientPfpDashboardScreen(
    state: DashboardUiState,
    agentProfile: AuthMeResponse?,
    isClientRole: Boolean,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    onSelectBottomTab: (DashboardBottomTab, PfpSubTab?, PortfolioSubTab?, Boolean) -> Unit,
    onSelectPfpTab: (PfpSubTab) -> Unit,
    onSelectPortfolioTab: (PortfolioSubTab) -> Unit,
    onSetProductsViewOpen: (Boolean) -> Unit,
    onRefreshDashboard: () -> Unit,
    onOpenProfile: () -> Unit,
    onRecalculateOrEdit: () -> Unit,
    onToggleIncludeCover: (Boolean) -> Unit,
    onToggleIncludeSummary: (Boolean) -> Unit,
    onOpenHtmlReport: () -> Unit,
    onOpenPdfReport: () -> Unit,
    onSendPdfEmail: () -> Unit,
    onDismissReportViewer: () -> Unit,
    onLaunchReviewWizard: () -> Unit,
    onEditGoal: (Int) -> Unit,
    onAddGoal: () -> Unit,
    onDismissGoalEdit: () -> Unit,
    onSubmitGoalEdit: (GoalEditSubmission) -> Unit,
    onSubmitNewGoal: (GoalEditSubmission) -> Unit,
    onDeleteEditingGoal: () -> Unit,
    onDismissGoalEditSuccess: () -> Unit,
    onDismissAutoRolloverBanner: () -> Unit,
    onOpenRebalanceDialog: () -> Unit,
    onDismissRebalanceDialog: () -> Unit,
    onDismissRebalancePromptForNow: () -> Unit,
    onKeepGoalsAsIsForRebalance: () -> Unit,
    onApplySemiAnnualRebalance: () -> Unit,
    onEditGoalFromRebalance: (Int) -> Unit,
    onSendPartnerEmail: (PartnerProductOffer) -> Unit,
    onSimulatePlusOneMonth: () -> Unit,
    onSimulatePlusSixMonths: () -> Unit,
    onResetLifecycleMarks: () -> Unit,
    reviewCallbacks: ReviewWizardCallbacks,
    chatState: AthenaChatUiState,
    chatCallbacks: AthenaChatCallbacks,
    checkInState: MonthlyCheckInUiState,
    checkInCallbacks: MonthlyCheckInCallbacks
) {
    val dashboard = state.dashboard
    val calculation = dashboard?.calculation

    // Full-screen Athena Live Chat overlay (returns cleanly to current bottom tab)
    if (chatState.isOpen && dashboard != null) {
        AthenaLiveChatScreen(
            state = chatState,
            onClose = chatCallbacks.onCloseChat,
            onInputChanged = chatCallbacks.onInputChanged,
            onSendMessage = chatCallbacks.onSendMessage,
            onSendQuickPrompt = chatCallbacks.onSendQuickPrompt,
            onStopStreaming = chatCallbacks.onStopStreaming,
            onRetryLastMessage = chatCallbacks.onRetryLastMessage,
            onRefreshHistory = chatCallbacks.onRefreshHistory,
            onClearHistory = chatCallbacks.onClearHistory
        )
        return
    }

    // Full-screen Review Wizard overlay
    if (state.reviewWizard.isActive && dashboard != null) {
        ReviewWizardScreen(
            dashboard = dashboard,
            calculation = calculation,
            wizardState = state.reviewWizard,
            reportState = state.report,
            canSendEmail = !isClientRole,
            callbacks = reviewCallbacks
        )
        if (state.report.activeViewerMode != null) {
            ReportViewerDialog(
                clientName = dashboard.displayName,
                reportState = state.report,
                onDismiss = onDismissReportViewer,
                onToggleIncludeCover = onToggleIncludeCover,
                onToggleIncludeSummary = onToggleIncludeSummary,
                onReloadHtml = onOpenHtmlReport,
                onReloadPdf = onOpenPdfReport
            )
        }
        return
    }

    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()

    val totalCapital = summary?.totalCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
    val totalInitial = summary?.consolidatedPortfolio?.totalInitialCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
    val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
        ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
    val stateBenefits = remember(summary, goals) {
        PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
    }
    val avgYield = remember(goals) {
        goals.mapNotNull(PortfolioAnalytics::effectiveGoalYieldPercent)
            .takeIf { it.isNotEmpty() }
            ?.average()
    }

    val riskCode = dashboard?.riskProfileResult?.riskProfileExtended
        ?: dashboard?.riskProfileResult?.riskProfile
        ?: goals.firstOrNull { !it.riskProfileExtended.isNullOrBlank() || !it.riskProfile.isNullOrBlank() }
            ?.let { it.riskProfileExtended ?: it.riskProfile }
    val riskLabel = riskCode?.let(RiskProfileAdvisor::labelRu)

    var showRawJsonDialog by remember { mutableStateOf(false) }

    val showBudgetAttentionDot = remember(checkInState) {
        !checkInState.hasLoggedExpenses ||
            checkInState.replenishmentItems.any { !it.isCompleted }
    }

    // Hardware back: Products sub-view -> MORE -> HOME -> Agent client list (if allowed)
    BackHandler(
        enabled = state.isProductsViewOpen || state.selectedTab != DashboardBottomTab.HOME || canNavigateBack
    ) {
        when {
            state.isProductsViewOpen -> onSetProductsViewOpen(false)
            state.selectedTab != DashboardBottomTab.HOME -> {
                onSelectBottomTab(DashboardBottomTab.HOME, null, null, false)
            }
            canNavigateBack -> onBack()
        }
    }

    EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                FamilyOfficeBottomBar(
                    selectedTab = state.selectedTab,
                    showBudgetAttentionDot = showBudgetAttentionDot,
                    onSelectTab = { tab ->
                        onSelectBottomTab(tab, null, null, false)
                    }
                )
            }
        ) { innerPadding ->
            if (state.selectedTab == DashboardBottomTab.BUDGET && dashboard != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    MonthlyCheckInScreen(
                        state = checkInState,
                        callbacks = checkInCallbacks,
                        isEmbeddedTab = true
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Top Header adapted cleanly per tab
                    item {
                        when (state.selectedTab) {
                            DashboardBottomTab.HOME -> {
                                HomeDesignerTopHeader(
                                    clientDisplayName = dashboard?.displayName,
                                    hasNotificationDot = showBudgetAttentionDot,
                                    showBackToClients = state.openedFromFirstRun && !isClientRole && canNavigateBack,
                                    onOpenNotifications = {
                                        checkInCallbacks.onOpenCheckIn(MonthlyCheckInStep.REPLENISHMENTS)
                                    },
                                    onOpenProfile = onOpenProfile,
                                    onBackToClients = onBack
                                )
                            }

                            DashboardBottomTab.PFP -> {
                                PfpGoalsTopHeader(
                                    onAddGoal = onAddGoal
                                )
                            }

                            else -> {
                                SecondaryTabTopHeader(
                                    title = if (state.isProductsViewOpen) {
                                        "Продукты и счета"
                                    } else {
                                        state.selectedTab.title
                                    },
                                    subtitle = dashboard?.displayName,
                                    showBackButton = state.isProductsViewOpen,
                                    onBack = { onSetProductsViewOpen(false) },
                                    onRefresh = onRefreshDashboard,
                                    onOpenProfile = onOpenProfile
                                )
                            }
                        }
                    }

                    if (state.isLoading && dashboard == null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = EmeraldPrimary)
                            }
                        }
                    } else if (dashboard != null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 6.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 580.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    DashboardStatusBanners(
                                        state = state,
                                        showRebalanceBanner = state.selectedTab != DashboardBottomTab.HOME,
                                        onDismissAutoRolloverBanner = onDismissAutoRolloverBanner,
                                        onOpenRebalanceDialog = onOpenRebalanceDialog,
                                        onDismissRebalancePromptForNow = onDismissRebalancePromptForNow,
                                        onDismissGoalEditSuccess = onDismissGoalEditSuccess
                                    )

                                    when (state.selectedTab) {
                                        DashboardBottomTab.HOME -> {
                                            HomeCapitalSparklineCard(
                                                totalInitialCapital = totalInitial,
                                                projectedCapital = totalCapital,
                                                netWorth = dashboard.netWorth,
                                                avgYieldPercent = avgYield,
                                                totalMonthlyReplenishment = totalMonthly,
                                                onOpenPortfolio = {
                                                    onSelectBottomTab(
                                                        DashboardBottomTab.PORTFOLIO,
                                                        null,
                                                        PortfolioSubTab.STRUCTURE,
                                                        false
                                                    )
                                                }
                                            )

                                            HomeFinancialPlanCard(
                                                goals = goals,
                                                onGoalClick = onEditGoal,
                                                onOpenAllGoals = {
                                                    onSelectBottomTab(
                                                        DashboardBottomTab.PFP,
                                                        PfpSubTab.GOALS,
                                                        null,
                                                        false
                                                    )
                                                }
                                            )

                                            HomeUpcomingEventsCard(
                                                totalMonthlyReplenishment = totalMonthly,
                                                checkInState = checkInState,
                                                rebalancePrompt = state.rebalancePrompt,
                                                onOpenReplenishments = {
                                                    checkInCallbacks.onOpenCheckIn(MonthlyCheckInStep.REPLENISHMENTS)
                                                },
                                                onOpenBudgetCheckIn = {
                                                    checkInCallbacks.onOpenCheckIn(MonthlyCheckInStep.IMPORT_EXPENSES)
                                                },
                                                onOpenRebalance = onOpenRebalanceDialog,
                                                onOpenReports = {
                                                    onSelectBottomTab(
                                                        DashboardBottomTab.PFP,
                                                        PfpSubTab.BENEFITS,
                                                        null,
                                                        false
                                                    )
                                                }
                                            )

                                            HomeAthenaTipBanner(
                                                dashboard = dashboard,
                                                goals = goals,
                                                stateBenefits = stateBenefits,
                                                checkInState = checkInState,
                                                onAskAthena = chatCallbacks.onOpenChatWithPrompt
                                            )
                                        }

                                        DashboardBottomTab.PFP -> {
                                            TwoWaySegmentedBar(
                                                leftLabel = PfpSubTab.GOALS.title,
                                                rightLabel = PfpSubTab.BENEFITS.title,
                                                isLeftSelected = state.selectedPfpTab == PfpSubTab.GOALS,
                                                leftTestTag = "pfp_subtab_goals",
                                                rightTestTag = "pfp_subtab_benefits",
                                                onSelectLeft = { onSelectPfpTab(PfpSubTab.GOALS) },
                                                onSelectRight = { onSelectPfpTab(PfpSubTab.BENEFITS) }
                                            )

                                            when (state.selectedPfpTab) {
                                                PfpSubTab.GOALS -> DashboardGoalsSection(
                                                    goals = goals,
                                                    onEditGoal = onEditGoal,
                                                    onAddGoal = onAddGoal,
                                                    onAskAthena = chatCallbacks.onOpenChat,
                                                    onCreateNewPlan = onRecalculateOrEdit
                                                )

                                                PfpSubTab.BENEFITS -> Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    val wizardStepCount = state.reviewWizard.totalGoalSteps
                                                    if (wizardStepCount > 0) {
                                                        AthenaReviewWizardLaunchBanner(
                                                            stepsCount = wizardStepCount,
                                                            onClick = onLaunchReviewWizard
                                                        )
                                                    }
                                                    DashboardBenefitsSection(
                                                        dashboard = dashboard,
                                                        calculation = calculation,
                                                        reportState = state.report,
                                                        canSendEmailToClient = !isClientRole,
                                                        onToggleIncludeCover = onToggleIncludeCover,
                                                        onToggleIncludeSummary = onToggleIncludeSummary,
                                                        onOpenHtmlReport = onOpenHtmlReport,
                                                        onOpenPdfReport = onOpenPdfReport,
                                                        onSendPdfEmail = onSendPdfEmail
                                                    )
                                                }
                                            }
                                        }

                                        DashboardBottomTab.PORTFOLIO -> {
                                            TwoWaySegmentedBar(
                                                leftLabel = PortfolioSubTab.STRUCTURE.title,
                                                rightLabel = PortfolioSubTab.AUDIT.title,
                                                isLeftSelected = state.selectedPortfolioTab == PortfolioSubTab.STRUCTURE,
                                                leftTestTag = "portfolio_subtab_structure",
                                                rightTestTag = "portfolio_subtab_audit",
                                                onSelectLeft = { onSelectPortfolioTab(PortfolioSubTab.STRUCTURE) },
                                                onSelectRight = { onSelectPortfolioTab(PortfolioSubTab.AUDIT) }
                                            )

                                            when (state.selectedPortfolioTab) {
                                                PortfolioSubTab.STRUCTURE -> Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                                ) {
                                                    DashboardBudgetHealthCard(
                                                        dashboard = dashboard,
                                                        totalPlanMonthly = totalMonthly
                                                    )
                                                    DashboardOverviewSection(
                                                        dashboard = dashboard,
                                                        calculation = calculation
                                                    )
                                                }

                                                PortfolioSubTab.AUDIT -> PortfolioAuditPreviewSection(
                                                    dashboard = dashboard,
                                                    totalInitialCapital = totalInitial,
                                                    totalMonthlyReplenishment = totalMonthly,
                                                    goalsCount = summary?.goalsCount ?: goals.size,
                                                    riskLabel = riskLabel,
                                                    onDiscussPortfolioWithAthena = chatCallbacks.onOpenChatWithPrompt,
                                                    onOpenPfpPortfolio = {
                                                        onSelectPortfolioTab(PortfolioSubTab.STRUCTURE)
                                                    }
                                                )
                                            }
                                        }

                                        DashboardBottomTab.MORE -> {
                                            if (state.isProductsViewOpen) {
                                                DashboardProductsSection(
                                                    dashboard = dashboard,
                                                    wizardState = state.reviewWizard,
                                                    agentProfile = agentProfile,
                                                    onToggleProduct = reviewCallbacks.onToggleProduct,
                                                    onOpenCheckout = reviewCallbacks.onOpenCheckout,
                                                    onOpenReviewWizard = onLaunchReviewWizard
                                                )
                                            } else {
                                                DashboardMoreSection(
                                                    clientName = dashboard.displayName,
                                                    selectedProductsCount = state.reviewWizard.selectedProductIds.size,
                                                    hasActiveChatMessages = chatState.messages.isNotEmpty(),
                                                    hasReviewWizard = state.reviewWizard.totalGoalSteps > 0,
                                                    isClientRole = isClientRole,
                                                    canNavigateBackToClients = canNavigateBack,
                                                    onOpenAthenaChat = chatCallbacks.onOpenChat,
                                                    onOpenProducts = { onSetProductsViewOpen(true) },
                                                    onLaunchReviewWizard = onLaunchReviewWizard,
                                                    onOpenBudgetReminders = {
                                                        checkInCallbacks.onOpenCheckIn(MonthlyCheckInStep.REPLENISHMENTS)
                                                    },
                                                    onOpenProfile = onOpenProfile,
                                                    onRecalculatePfp = onRecalculateOrEdit,
                                                    onOpenClientsList = onBack,
                                                    onOpenRawJsonInspector = { showRawJsonDialog = true }
                                                )
                                            }
                                        }

                                        DashboardBottomTab.BUDGET -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.report.activeViewerMode != null && dashboard != null) {
        ReportViewerDialog(
            clientName = dashboard.displayName,
            reportState = state.report,
            onDismiss = onDismissReportViewer,
            onToggleIncludeCover = onToggleIncludeCover,
            onToggleIncludeSummary = onToggleIncludeSummary,
            onReloadHtml = onOpenHtmlReport,
            onReloadPdf = onOpenPdfReport
        )
    }

    state.reviewWizard.checkoutOffer?.let { offer ->
        ReferralPartnerCheckoutDialog(
            offer = offer,
            agentProfile = agentProfile,
            clientEmail = dashboard?.email,
            canSendPartnerEmail = !isClientRole,
            isAlreadySubmitted = offer.id in state.reviewWizard.submittedCheckoutIds,
            dispatchState = state.checkoutDispatch,
            onOpenReferralConfirmed = { reviewCallbacks.onConfirmCheckout(offer) },
            onSendPartnerEmail = onSendPartnerEmail,
            onDismiss = reviewCallbacks.onDismissCheckout
        )
    }

    if (showRawJsonDialog && dashboard != null) {
        RawJsonInspectorDialog(
            rawPayload = dashboard.rawDebugExchange.orEmpty(),
            onSimulatePlusOneMonth = if (goals.isNotEmpty()) onSimulatePlusOneMonth else null,
            onSimulatePlusSixMonths = if (goals.isNotEmpty()) onSimulatePlusSixMonths else null,
            onResetLifecycleMarks = onResetLifecycleMarks,
            onDismiss = { showRawJsonDialog = false }
        )
    }

    val editIndex = state.editingGoalIndex
    val goalBeingEdited = editIndex?.let { goals.getOrNull(it) }
    if (dashboard != null && (state.isAddingGoal || (editIndex != null && goalBeingEdited != null))) {
        val matchingRaw = if (!state.isAddingGoal && editIndex != null && goalBeingEdited != null) {
            dashboard.rawGoals.firstOrNull { it.id != null && it.id == goalBeingEdited.goalId }
                ?: dashboard.rawGoals.getOrNull(editIndex)
        } else {
            null
        }
        GoalEditModalDialog(
            isAddMode = state.isAddingGoal,
            goalIndex = if (state.isAddingGoal) goals.size else editIndex!!,
            goal = if (state.isAddingGoal) null else goalBeingEdited,
            rawGoal = matchingRaw,
            canDelete = !state.isAddingGoal && goals.size > 1,
            defaultRiskProfile = riskCode,
            isSubmitting = state.isRecalculatingGoal,
            errorMessage = state.goalEditError,
            onDismiss = onDismissGoalEdit,
            onSubmit = if (state.isAddingGoal) onSubmitNewGoal else onSubmitGoalEdit,
            onDelete = if (!state.isAddingGoal && goals.size > 1) onDeleteEditingGoal else null
        )
    }

    val activeRebalancePrompt = state.rebalancePrompt
    if (state.isRebalanceDialogOpen && activeRebalancePrompt != null) {
        RebalanceCheckInDialog(
            prompt = activeRebalancePrompt,
            isApplying = state.isApplyingRebalance,
            errorMessage = state.rebalanceError,
            onEditGoal = onEditGoalFromRebalance,
            onApplyRebalance = onApplySemiAnnualRebalance,
            onKeepAsIs = onKeepGoalsAsIsForRebalance,
            onDismiss = onDismissRebalanceDialog
        )
    }
}

/**
 * Clean Private Banking top bar matching the designer mockup:
 * Crest + "Family Office" on the left, Notification Bell + Avatar on the right,
 * and warm personal greeting below.
 */
@Composable
private fun HomeDesignerTopHeader(
    clientDisplayName: String?,
    hasNotificationDot: Boolean,
    showBackToClients: Boolean,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onBackToClients: () -> Unit
) {
    val firstName = remember(clientDisplayName) {
        extractFirstName(clientDisplayName)
    }
    val greetingPrefix = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Доброе утро"
            in 12..17 -> "Добрый день"
            in 18..22 -> "Добрый вечер"
            else -> "Здравствуйте"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (showBackToClients) {
                        Surface(
                            onClick = onBackToClients,
                            shape = CircleShape,
                            color = PureCardSurface,
                            border = BorderStroke(1.dp, SubtleHairlineOutline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_back_to_clients_btn")
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "К списку клиентов",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.ic_pfp_emblem_1795246804215),
                        contentDescription = "Family Office",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = "Family Office",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        ),
                        color = CharcoalOnBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_notifications_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = "Уведомления и сверка месяца",
                                tint = CharcoalOnBackground,
                                modifier = Modifier.size(23.dp)
                            )
                            if (hasNotificationDot) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 1.dp, y = (-1).dp)
                                        .clip(CircleShape)
                                        .background(BrassSecondary)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenProfile,
                        shape = CircleShape,
                        color = WarmStoneSurfaceVariant,
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_profile_btn")
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Профиль кабинета",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (firstName != null) "$greetingPrefix, $firstName!" else "$greetingPrefix!",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Ваш личный финансовый план",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSageOnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PfpGoalsTopHeader(
    onAddGoal: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Ваши цели",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Финансовые планы и накопления",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                onClick = onAddGoal,
                shape = RoundedCornerShape(999.dp),
                color = EmeraldPrimary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pfp_quick_add_goal_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = IvoryOnPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Цель",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        color = IvoryOnPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryTabTopHeader(
    title: String,
    subtitle: String?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (showBackButton) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = PureCardSurface,
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("secondary_header_back_btn")
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Назад",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp
                        ),
                        color = EmeraldPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Обновить данные ПФП",
                        tint = EmeraldPrimary
                    )
                }
                Surface(
                    onClick = onOpenProfile,
                    shape = CircleShape,
                    color = PureCardSurface,
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_profile_btn")
                ) {
                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Профиль кабинета",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatusBanners(
    state: DashboardUiState,
    showRebalanceBanner: Boolean,
    onDismissAutoRolloverBanner: () -> Unit,
    onOpenRebalanceDialog: () -> Unit,
    onDismissRebalancePromptForNow: () -> Unit,
    onDismissGoalEditSuccess: () -> Unit
) {
    InlineFeedbackBanner(message = state.errorMessage)

    if (state.isRunningAutoRollover) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MintSageContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_auto_rollover_loading")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = EmeraldPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Актуализируем план за прошедший месяц...",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary
                )
            }
        }
    }

    state.autoRolloverSummaryBanner?.let { rolloverMsg ->
        Surface(
            onClick = onDismissAutoRolloverBanner,
            shape = RoundedCornerShape(16.dp),
            color = MintSageContainer.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.30f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_auto_rollover_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = rolloverMsg,
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "Нажмите, чтобы скрыть",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }
        }
    }

    if (showRebalanceBanner) {
        state.rebalancePrompt?.let { prompt ->
            SemiAnnualRebalanceBannerCard(
                prompt = prompt,
                onReviewClick = onOpenRebalanceDialog,
                onSnoozeClick = onDismissRebalancePromptForNow
            )
        }
    }

    state.goalEditSuccessMessage?.let { successMsg ->
        Surface(
            onClick = onDismissGoalEditSuccess,
            shape = RoundedCornerShape(16.dp),
            color = MintSageContainer,
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.30f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_goal_recalc_success_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = successMsg,
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PfpQuickActionsRow(
    isLoadingReport: Boolean,
    onAddGoal: () -> Unit,
    onOpenHtmlReport: () -> Unit,
    onOpenPdfReport: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onAddGoal,
            shape = RoundedCornerShape(14.dp),
            color = EmeraldPrimary,
            modifier = Modifier
                .weight(1.1f)
                .height(48.dp)
                .testTag("pfp_quick_add_goal_btn")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = IvoryOnPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Цель",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryOnPrimary,
                    maxLines = 1
                )
            }
        }

        Surface(
            onClick = { if (!isLoadingReport) onOpenHtmlReport() },
            shape = RoundedCornerShape(14.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("dashboard_quick_html_btn")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Article,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "HTML",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary,
                    maxLines = 1
                )
            }
        }

        Surface(
            onClick = { if (!isLoadingReport) onOpenPdfReport() },
            shape = RoundedCornerShape(14.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("dashboard_quick_pdf_btn")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = null,
                    tint = BrassSecondary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "PDF",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TwoWaySegmentedBar(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    leftTestTag: String,
    rightTestTag: String,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SegmentedPillChoice(
                label = leftLabel,
                selected = isLeftSelected,
                testTag = leftTestTag,
                onClick = onSelectLeft,
                modifier = Modifier.weight(1f)
            )
            SegmentedPillChoice(
                label = rightLabel,
                selected = !isLeftSelected,
                testTag = rightTestTag,
                onClick = onSelectRight,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedPillChoice(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) PureCardSurface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        border = if (selected) BorderStroke(0.8.dp, SubtleHairlineOutline) else null,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) EmeraldPrimary else MutedSageOnSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SemiAnnualRebalanceBannerCard(
    prompt: RebalancePromptState,
    onReviewClick: () -> Unit,
    onSnoozeClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ParchmentGoldContainer.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_rebalance_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ПОЛУГОДОВАЯ СВЕРКА • ${prompt.monthsSinceLastRebalance} МЕС.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = "Пора проверить цели и ребалансировать портфель",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = CharcoalOnBackground
                )
                Text(
                    text = if (prompt.glidePathSuggestionsCount > 0) {
                        "Для ${prompt.glidePathSuggestionsCount} целей приближается срок — можно снизить риск."
                    } else {
                        "Прошло полгода с последней сверки. Можно скорректировать цели или оставить план без изменений."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageOnSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onReviewClick,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("dashboard_rebalance_review_btn")
                ) {
                    Text(
                        text = "Проверить цели",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onSnoozeClick,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("dashboard_rebalance_snooze_btn")
                ) {
                    Text("Не сейчас")
                }
            }
        }
    }
}

@Composable
private fun AthenaReviewWizardLaunchBanner(
    stepsCount: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MintSageContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("dashboard_launch_review_wizard_btn")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = EmeraldPrimary
            ) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = IvoryOnPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Пошаговая презентация плана от Афины",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary,
                    maxLines = 2
                )
                val stageWord = when {
                    stepsCount % 100 in 11..14 -> "этапов"
                    stepsCount % 10 == 1 -> "этап"
                    stepsCount % 10 in 2..4 -> "этапа"
                    else -> "этапов"
                }
                Text(
                    text = "Афина простыми словами разберёт $stepsCount $stageWord пирамиды",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Открыть пошаговый обзор",
                tint = EmeraldPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun extractFirstName(fullName: String?): String? {
    val parts = fullName.orEmpty()
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    if (parts.isEmpty()) return null
    // Russian FIO format often puts Surname first ("Иванов Иван Иванович" -> "Иван")
    return if (parts.size >= 2 && looksLikeRussianSurname(parts[0])) {
        parts[1]
    } else {
        parts[0]
    }
}

private fun looksLikeRussianSurname(token: String): Boolean {
    val lower = token.lowercase()
    val endings = listOf("ов", "ова", "ев", "ева", "ёв", "ёва", "ин", "ина", "ский", "ская", "цкий", "цкая", "ко", "их", "ых")
    return lower.length >= 4 && endings.any { lower.endsWith(it) }
}
