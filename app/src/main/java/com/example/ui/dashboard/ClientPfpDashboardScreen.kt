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
import androidx.compose.material.icons.outlined.Article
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
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.components.RawJsonInspectorDialog
import com.example.ui.dashboard.components.ReportViewerDialog
import com.example.ui.dashboard.sections.DashboardFinanceReportSection
import com.example.ui.dashboard.sections.DashboardGoalsSection
import com.example.ui.dashboard.sections.DashboardOverviewSection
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
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

@Composable
fun ClientPfpDashboardScreen(
    state: DashboardUiState,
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
    onDismissReportViewer: () -> Unit
) {
    BackHandler(enabled = canNavigateBack) {
        onBack()
    }

    val dashboard = state.dashboard
    val calculation = dashboard?.calculation
    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()

    val totalCapital = summary?.totalCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
    val totalInitial = summary?.consolidatedPortfolio?.totalInitialCapital
        ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
    val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
        ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
    val totalBenefit = summary?.totalStateBenefit
        ?: summary?.taxBenefitsSummary?.totals?.totalStateBenefits
        ?: goals.sumOf(PortfolioAnalytics::effectiveTaxAndCofinancing)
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
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 32.dp)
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
                                    if (!dashboard?.rawDebugExchange.isNullOrBlank()) {
                                        IconButton(
                                            onClick = { showRawJsonDialog = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("dashboard_raw_json_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Code,
                                                contentDescription = "Показать сырой JSON сервера",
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

                                PrivateWealthHeroCard(
                                    totalCapital = totalCapital,
                                    totalInitial = totalInitial,
                                    totalMonthly = totalMonthly,
                                    totalBenefit = totalBenefit,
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
                                goalsCount = goals.size,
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
                                            AthenaDashboardBriefCard(
                                                transitionKey = "${dashboard.clientId}_${goals.size}_${totalCapital.toLong()}",
                                                brief = athenaBrief
                                            )
                                        }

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
                                                        text = "Финансовые цели (${goals.size})",
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = EmeraldPrimary
                                                    )
                                                    TextButton(onClick = { onSelectTab(DashboardTab.GOALS) }) {
                                                        Text(
                                                            text = "Подробнее",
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
                                                goals.forEachIndexed { idx, goal ->
                                                    FamilyOfficeGoalCard(
                                                        index = idx,
                                                        goal = goal,
                                                        initiallyExpanded = false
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
                                        goals = goals
                                    )

                                    DashboardTab.FINANCE_AND_REPORT -> DashboardFinanceReportSection(
                                        dashboard = dashboard,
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

    if (showRawJsonDialog && !dashboard?.rawDebugExchange.isNullOrBlank()) {
        RawJsonInspectorDialog(
            rawPayload = dashboard?.rawDebugExchange.orEmpty(),
            onDismiss = { showRawJsonDialog = false }
        )
    }
}

@Composable
private fun PrivateWealthHeroCard(
    totalCapital: Double,
    totalInitial: Double,
    totalMonthly: Double,
    totalBenefit: Double,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ПРОГНОЗНЫЙ КАПИТАЛ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFE6CA8B)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    avgYieldPercent?.takeIf { it > 0.0 }?.let { y ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "~${OnboardingFormatters.formatPercent(y)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF6D58E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = OnboardingFormatters.formatRub(totalCapital),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = IvoryOnPrimary
            )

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
                        label = "Взносы / мес",
                        value = OnboardingFormatters.formatRub(totalMonthly)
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

            if (totalBenefit > 0.0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF6D58E).copy(alpha = 0.16f),
                    border = BorderStroke(0.6.dp, Color(0xFFF6D58E).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Вычеты и софинансирование ПДС: +${OnboardingFormatters.formatRub(totalBenefit)}",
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
private fun HeroMiniStat(
    label: String,
    value: String,
    alignEnd: Boolean = false
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFC8D7D0)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = IvoryOnPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FamilyOfficeSegmentedTabs(
    selectedTab: DashboardTab,
    goalsCount: Int,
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
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DashboardTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val label = if (tab == DashboardTab.GOALS && goalsCount > 0) {
                    "${tab.title} ($goalsCount)"
                } else {
                    tab.title
                }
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
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) EmeraldPrimary else MutedSageOnSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AthenaDashboardBriefCard(
    transitionKey: Any,
    brief: DashboardAthenaBrief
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
        }
    }
}
