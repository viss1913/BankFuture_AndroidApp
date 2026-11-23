package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuthMeResponse
import com.example.ui.auth.components.InlineFeedbackBanner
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
import com.example.ui.dashboard.sections.DashboardOverviewSection
import com.example.ui.dashboard.sections.DashboardProductsSection
import com.example.ui.dashboard.sections.FamilyOfficeGoalCard
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaThinkingLoader
import com.example.ui.onboarding.components.rememberAthenaChoreography
import com.example.ui.onboarding.risk.RiskProfileAdvisor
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
import com.example.ui.theme.WarmStoneSurfaceVariant
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.dashboard.chat.AthenaChatQuickPrompts
import com.example.ui.dashboard.chat.AthenaChatUiState
import com.example.ui.dashboard.chat.AthenaLiveChatScreen
import com.example.util.OnboardingFormatters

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
    onSelectTab: (DashboardTab) -> Unit,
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
    chatCallbacks: AthenaChatCallbacks
) {
    val dashboard = state.dashboard
    val calculation = dashboard?.calculation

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

    BackHandler(enabled = canNavigateBack) {
        onBack()
    }

    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()

    val totalCapital = summary?.totalCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
    val shortTermReserve = remember(goals) { PortfolioAnalytics.shortTermReserveCapital(goals) }
    val longTermCapital = remember(goals) { PortfolioAnalytics.longTermInvestmentCapital(goals) }
    val longTermHorizonLabel = remember(goals) { PortfolioAnalytics.longTermHorizonLabel(goals) }
    val totalInitial = summary?.consolidatedPortfolio?.totalInitialCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
    val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
        ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
    val stateBenefits = remember(summary, goals) {
        PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
    }
    val totalBenefit = stateBenefits.total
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

    val athenaBrief = remember(dashboard, calculation) {
        dashboard?.let { DashboardAthenaAdvisor.buildBrief(it, calculation) }
    }
    var showRawJsonDialog by remember { mutableStateOf(false) }

    EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                if (state.openedFromFirstRun || isClientRole) {
                    Surface(
                        color = AlabasterBackground.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, SubtleHairlineOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isClientRole) {
                                OutlinedButton(
                                    onClick = onRecalculateOrEdit,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("dashboard_recalculate_btn")
                                ) {
                                    Text("Пересчитать ПФП")
                                }
                            }
                            if (state.openedFromFirstRun) {
                                Button(
                                    onClick = onBack,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("dashboard_finish_to_workspace_btn")
                                ) {
                                    Text(
                                        text = if (isClientRole) "Готово" else "К списку клиентов",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (dashboard != null && !state.isLoading) {
                    AthenaFloatingChatPill(
                        hasActiveMessages = chatState.messages.isNotEmpty(),
                        onClick = chatCallbacks.onOpenChat
                    )
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                // Editorial Private Wealth Top Header
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (canNavigateBack) {
                                        Surface(
                                            onClick = onBack,
                                            shape = CircleShape,
                                            color = PureCardSurface,
                                            border = BorderStroke(1.dp, SubtleHairlineOutline),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("dashboard_back_btn")
                                        ) {
                                            Box(
                                                modifier = Modifier.size(38.dp),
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
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (state.openedFromFirstRun) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = if (state.openedFromFirstRun) {
                                                "FAMILY OFFICE • ПФП ГОТОВ"
                                            } else {
                                                "PRIVATE WEALTH • ФИНАНСОВЫЙ ПЛАН"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = BrassSecondary
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (dashboard != null) {
                                        IconButton(
                                            onClick = { showRawJsonDialog = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("dashboard_raw_json_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Code,
                                                contentDescription = "Инспектор JSON и симуляция цикла",
                                                tint = EmeraldPrimary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onRefreshDashboard,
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
                                            modifier = Modifier.size(38.dp),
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

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = dashboard?.displayName ?: "Загружаем ПФП...",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 29.sp,
                                        lineHeight = 34.sp
                                    ),
                                    color = EmeraldPrimary
                                )
                                val age = dashboard?.birthDate?.let { OnboardingFormatters.calculateAgeFromIso(it) }
                                val subInfo = buildList {
                                    age?.let { add("$it лет") }
                                    riskLabel?.let { add("Профиль: $it") }
                                    dashboard?.email?.takeIf { it.isNotBlank() }?.let { add(it) }
                                }.joinToString(" • ")
                                if (subInfo.isNotBlank()) {
                                    Text(
                                        text = subInfo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSageOnSurfaceVariant
                                    )
                                }
                            }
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
                    // Private Wealth Hero Capital Card + Report Pills
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 580.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                                    text = "Нажмите, чтобы скрыть • Тап по цели позволяет скорректировать её вручную",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedSageOnSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                state.rebalancePrompt?.let { prompt ->
                                    SemiAnnualRebalanceBannerCard(
                                        prompt = prompt,
                                        onReviewClick = onOpenRebalanceDialog,
                                        onSnoozeClick = onDismissRebalancePromptForNow
                                    )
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

                                PrivateWealthHeroCard(
                                    totalCapital = totalCapital,
                                    shortTermReserve = shortTermReserve,
                                    longTermCapital = longTermCapital,
                                    longTermHorizonLabel = longTermHorizonLabel,
                                    totalInitial = totalInitial,
                                    totalMonthly = totalMonthly,
                                    stateBenefits = stateBenefits,
                                    netWorth = dashboard.netWorth,
                                    goalsCount = summary?.goalsCount ?: goals.size,
                                    avgYieldPercent = avgYield
                                )

                                // Refined Report Pill Actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            if (!state.report.isLoadingHtml && !state.report.isLoadingPdf) {
                                                onOpenHtmlReport()
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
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
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Отчёт HTML",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmeraldPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            if (!state.report.isLoadingHtml && !state.report.isLoadingPdf) {
                                                onOpenPdfReport()
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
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
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Отчёт PDF",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmeraldPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Segmented Pill Navigation Tabs
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FamilyOfficeSegmentedTabs(
                                selectedTab = state.selectedTab,
                                onSelectTab = onSelectTab,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 580.dp)
                            )
                        }
                    }

                    // Tab Body
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 580.dp)
                            ) {
                                when (state.selectedTab) {
                                    DashboardTab.OVERVIEW -> Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        if (athenaBrief != null) {
                                            val quickPrompts = remember(dashboard, isClientRole) {
                                                AthenaChatQuickPrompts.buildPrompts(dashboard, isClientRole).take(2)
                                            }
                                            AthenaDashboardBriefCard(
                                                transitionKey = "${dashboard.clientId}_${goals.size}_${totalCapital.toLong()}",
                                                brief = athenaBrief,
                                                quickPrompts = quickPrompts,
                                                onOpenChat = chatCallbacks.onOpenChat,
                                                onAskPrompt = chatCallbacks.onOpenChatWithPrompt
                                            )
                                        }

                                        val wizardStepCount = state.reviewWizard.totalGoalSteps
                                        if (wizardStepCount > 0) {
                                            AthenaReviewWizardLaunchBanner(
                                                stepsCount = wizardStepCount,
                                                selectedProductsCount = state.reviewWizard.selectedProductIds.size,
                                                onClick = onLaunchReviewWizard
                                            )
                                        }

                                        DashboardBudgetHealthCard(
                                            dashboard = dashboard,
                                            totalPlanMonthly = totalMonthly
                                        )

                                        if (goals.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("dashboard_overview_goals_block"),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Ваши цели (${goals.size})",
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = EmeraldPrimary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Surface(
                                                            onClick = onAddGoal,
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = MintSageContainer,
                                                            border = BorderStroke(0.8.dp, EmeraldPrimary.copy(alpha = 0.30f)),
                                                            modifier = Modifier.testTag("dashboard_overview_add_goal_btn")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Add,
                                                                    contentDescription = "Добавить цель",
                                                                    tint = EmeraldPrimary,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Text(
                                                                    text = "Цель",
                                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                                        fontWeight = FontWeight.SemiBold
                                                                    ),
                                                                    color = EmeraldPrimary,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }
                                                        TextButton(onClick = { onSelectTab(DashboardTab.GOALS) }) {
                                                            Text(
                                                                text = "Все",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = BrassSecondary
                                                            )
                                                            Spacer(modifier = Modifier.width(2.dp))
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                                contentDescription = null,
                                                                tint = BrassSecondary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                goals.forEachIndexed { idx, goal ->
                                                    FamilyOfficeGoalCard(
                                                        index = idx,
                                                        goal = goal,
                                                        onEditClick = { onEditGoal(idx) }
                                                    )
                                                }
                                            }
                                        }

                                        DashboardOverviewSection(
                                            dashboard = dashboard,
                                            calculation = calculation
                                        )
                                    }

                                    DashboardTab.GOALS -> DashboardGoalsSection(
                                        goals = goals,
                                        onEditGoal = onEditGoal,
                                        onAddGoal = onAddGoal
                                    )

                                    DashboardTab.PRODUCTS -> DashboardProductsSection(
                                        dashboard = dashboard,
                                        wizardState = state.reviewWizard,
                                        agentProfile = agentProfile,
                                        onToggleProduct = reviewCallbacks.onToggleProduct,
                                        onOpenCheckout = reviewCallbacks.onOpenCheckout,
                                        onOpenReviewWizard = onLaunchReviewWizard
                                    )

                                    DashboardTab.BENEFITS -> DashboardBenefitsSection(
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
                        "Для ${prompt.glidePathSuggestionsCount} целей приближается срок — можно снизить риск. Это необязательно, вы можете оставить всё как есть."
                    } else {
                        "Прошло полгода с последней сверки. При желании можно скорректировать цели или оставить план без изменений."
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivateWealthHeroCard(
    totalCapital: Double,
    shortTermReserve: Double,
    longTermCapital: Double,
    longTermHorizonLabel: String?,
    totalInitial: Double,
    totalMonthly: Double,
    stateBenefits: PlanStateBenefits,
    netWorth: Double?,
    goalsCount: Int,
    avgYieldPercent: Double?
) {
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0A2C20),
            EmeraldPrimary,
            Color(0xFF154735)
        )
    )
    val hasSeparatedHorizons = shortTermReserve > 0.0 && longTermCapital > 0.0
    val primaryHeadlineAmount = if (hasSeparatedHorizons) longTermCapital else totalCapital
    val primaryCaption = if (hasSeparatedHorizons && !longTermHorizonLabel.isNullOrBlank()) {
        "ДОЛГОСРОЧНЫЙ КАПИТАЛ ($longTermHorizonLabel)"
    } else if (!longTermHorizonLabel.isNullOrBlank()) {
        "ПРОГНОЗНЫЙ КАПИТАЛ ($longTermHorizonLabel)"
    } else {
        "ПРОГНОЗНЫЙ КАПИТАЛ"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.50f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(heroGradient)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = primaryCaption.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFFE6CA8B),
                maxLines = 2
            )

            Text(
                text = OnboardingFormatters.formatRub(primaryHeadlineAmount),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 31.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = IvoryOnPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            // Non-wrapping badges in FlowRow (safe on 360dp screens)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                avgYieldPercent?.takeIf { it > 0.0 }?.let { y ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.13f)
                    ) {
                        Text(
                            text = "Доходность ~${OnboardingFormatters.formatPercent(y)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF6D58E),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Целей: $goalsCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = IvoryOnPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (hasSeparatedHorizons) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFF6D58E).copy(alpha = 0.18f),
                        border = BorderStroke(0.6.dp, Color(0xFFF6D58E).copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Резерв (1 год): ${OnboardingFormatters.formatRub(shortTermReserve)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF6D58E),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.09f),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HeroMiniStat(
                        label = "Стартовый",
                        value = OnboardingFormatters.formatRub(totalInitial)
                    )
                    HeroMiniStat(
                        label = "Пополнять / мес",
                        value = OnboardingFormatters.formatRub(totalMonthly),
                        valueColor = Color(0xFFF6D58E)
                    )
                    if (netWorth != null && netWorth != 0.0) {
                        HeroMiniStat(
                            label = "Чистый баланс",
                            value = OnboardingFormatters.formatRub(netWorth),
                            alignEnd = true
                        )
                    }
                }
            }

            if (stateBenefits.total > 0.0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF6D58E).copy(alpha = 0.16f),
                    border = BorderStroke(0.6.dp, Color(0xFFF6D58E).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${stateBenefits.summaryBadgeTitle()}: +${OnboardingFormatters.formatRub(stateBenefits.total)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFF6D58E),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AthenaReviewWizardLaunchBanner(
    stepsCount: Int,
    selectedProductsCount: Int,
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

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    alignEnd: Boolean = false,
    valueColor: Color = IvoryOnPrimary
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFC8D7D0),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FamilyOfficeSegmentedTabs(
    selectedTab: DashboardTab,
    onSelectTab: (DashboardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            DashboardTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) PureCardSurface else Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    border = if (isSelected) BorderStroke(0.8.dp, SubtleHairlineOutline) else null,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_tab_${tab.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) EmeraldPrimary else MutedSageOnSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AthenaFloatingChatPill(
    hasActiveMessages: Boolean,
    onClick: () -> Unit
) {
    val pillGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF0A2C20), EmeraldPrimary, Color(0xFF154735))
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, BrassSecondary.copy(alpha = 0.72f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("dashboard_open_chat_fab")
    ) {
        Row(
            modifier = Modifier
                .background(pillGradient)
                .padding(start = 7.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(modifier = Modifier.size(34.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_athena_avatar),
                    contentDescription = "Чат с Афиной",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(1.2.dp, Color(0xFFE6CA8B), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(EmeraldPrimary)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF34D399))
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (hasActiveMessages) "Чат с Афиной" else "Спросить Афину",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = IvoryOnPrimary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Живой AI-советник",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFFE6CA8B),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AthenaDashboardBriefCard(
    transitionKey: Any,
    brief: DashboardAthenaBrief,
    quickPrompts: List<String>,
    onOpenChat: () -> Unit,
    onAskPrompt: (String) -> Unit
) {
    val choreography = rememberAthenaChoreography(
        transitionKey = transitionKey,
        message = brief.narrative,
        thinkingDurationMs = 650L,
        pauseAfterTextMs = 250L
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { choreography.skipToReady() }
            .testTag("dashboard_athena_brief")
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
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassSecondary
                    )
                    Text(
                        text = if (choreography.isThinking) "АНАЛИЗИРУЕТ" else "AI-СОВЕТНИК",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (choreography.isThinking) BrassSecondary else MutedSageOnSurfaceVariant
                    )
                }
            }

            Text(
                text = brief.headline,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary
            )

            AnimatedContent(
                targetState = choreography.isThinking,
                transitionSpec = {
                    fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(160))
                },
                label = "athena_dashboard_brief"
            ) { thinking ->
                if (thinking) {
                    AthenaThinkingLoader(label = "Афина готовит резюме вашего плана")
                } else {
                    Text(
                        text = if (choreography.isTyping) {
                            "${choreography.displayedText}▍"
                        } else {
                            choreography.displayedText
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 21.sp
                        ),
                        color = CharcoalOnBackground.copy(alpha = 0.88f)
                    )
                }
            }

            if (brief.insights.isNotEmpty() && !choreography.isThinking) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    brief.insights.forEach { insight ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarmStoneSurfaceVariant.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, SubtleHairlineOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = insight.badge.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = BrassSecondary
                                    )
                                    Text(
                                        text = insight.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSageOnSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = insight.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Live Chat Quick Entry & Starter Prompts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (quickPrompts.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        quickPrompts.forEachIndexed { idx, prompt ->
                            Surface(
                                onClick = { onAskPrompt(prompt) },
                                shape = RoundedCornerShape(999.dp),
                                color = MintSageContainer.copy(alpha = 0.65f),
                                border = BorderStroke(0.8.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                                modifier = Modifier.testTag("dashboard_brief_prompt_$idx")
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = EmeraldPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_brief_open_chat_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = Color(0xFFF6D58E),
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Открыть живой чат с Афиной",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = IvoryOnPrimary
                        )
                    }
                }
            }
        }
    }
}
