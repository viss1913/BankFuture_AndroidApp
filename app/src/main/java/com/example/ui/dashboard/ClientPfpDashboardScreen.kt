package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.components.ReportViewerDialog
import com.example.ui.dashboard.sections.DashboardFinanceReportSection
import com.example.ui.dashboard.sections.DashboardGoalsSection
import com.example.ui.dashboard.sections.DashboardOverviewSection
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
        ?: goals.sumOf { it.summary?.projectedCapitalAtEnd ?: it.summary?.totalCapitalAtEnd ?: 0.0 }
    val totalInitial = summary?.consolidatedPortfolio?.totalInitialCapital
        ?: goals.sumOf { it.summary?.initialCapital ?: 0.0 }
    val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment
        ?: goals.sumOf { it.summary?.monthlyReplenishment ?: 0.0 }
    val totalBenefit = summary?.totalStateBenefit
        ?: summary?.taxBenefitsSummary?.totals?.totalStateBenefits
        ?: goals.sumOf { (it.summary?.totalTaxBenefit ?: 0.0) + (it.summary?.totalCofinancing ?: 0.0) }

    val riskLabel = riskProfileLabelRu(
        dashboard?.riskProfileResult?.riskProfileExtended
            ?: dashboard?.riskProfileResult?.riskProfile
            ?: goals.firstOrNull { it.riskProfileExtended != null || it.riskProfile != null }
                ?.let { it.riskProfileExtended ?: it.riskProfile }
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (state.openedFromFirstRun || isClientRole) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isClientRole) {
                            OutlinedButton(
                                onClick = onRecalculateOrEdit,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_recalculate_btn")
                            ) {
                                Text("Пересчитать ПФП")
                            }
                        }
                        if (state.openedFromFirstRun) {
                            Button(
                                onClick = onBack,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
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
            // Emerald Executive Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0A3025), Color(0xFF0E3B2E))
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("dashboard_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Назад",
                                            tint = Color(0xFFFAF9F5)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (state.openedFromFirstRun) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF9DF0D4),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = if (state.openedFromFirstRun) {
                                            "ПФП РАССЧИТАН И СОХРАНЁН"
                                        } else {
                                            "ПЕРСОНАЛЬНЫЙ ФИНАНСОВЫЙ ПЛАН"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFE5BE6D)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = onRefreshDashboard,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dashboard_refresh_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Обновить данные ПФП",
                                        tint = Color(0xFFFAF9F5)
                                    )
                                }
                                Surface(
                                    onClick = onOpenProfile,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dashboard_profile_btn")
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountCircle,
                                            contentDescription = "Профиль кабинета",
                                            tint = Color(0xFFFAF9F5)
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = dashboard?.displayName ?: "Загружаем ПФП...",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color(0xFFFAF9F5)
                            )
                            val age = dashboard?.birthDate?.let { OnboardingFormatters.calculateAgeFromIso(it) }
                            val subInfo = buildList {
                                age?.let { add("$it лет") }
                                dashboard?.email?.takeIf { it.isNotBlank() }?.let { add(it) }
                                if (riskLabel != null) add("Риск: $riskLabel")
                            }.joinToString(" • ")
                            if (subInfo.isNotBlank()) {
                                Text(
                                    text = subInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD5DFDA)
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
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (dashboard != null) {
                // Hero Capital Summary + Quick Report Bar
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InlineFeedbackBanner(message = state.errorMessage)

                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "СОВОКУПНЫЙ ПРОГНОЗНЫЙ КАПИТАЛ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        )
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = Color.White.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "Целей: ${summary?.goalsCount ?: goals.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFF6D58E),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = OnboardingFormatters.formatRub(totalCapital),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )

                                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        HeroMiniStat("Стартовый капитал", OnboardingFormatters.formatRub(totalInitial))
                                        HeroMiniStat("Взносы/мес", OnboardingFormatters.formatRub(totalMonthly))
                                    }

                                    if (totalBenefit > 0.0) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = Color(0xFFF6D58E).copy(alpha = 0.18f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Налоговые вычеты и софинансирование ПДС: +${OnboardingFormatters.formatRub(totalBenefit)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFFF6D58E),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Quick Report Actions Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenHtmlReport,
                                    enabled = !state.report.isLoadingHtml && !state.report.isLoadingPdf,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_quick_html_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Article,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Отчёт HTML", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = onOpenPdfReport,
                                    enabled = !state.report.isLoadingHtml && !state.report.isLoadingPdf,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_quick_pdf_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Отчёт PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Segmented Tab Bar
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TabRow(
                            selectedTabIndex = state.selectedTab.ordinal,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[state.selectedTab.ordinal]),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                        ) {
                            DashboardTab.entries.forEach { tab ->
                                val title = if (tab == DashboardTab.GOALS && goals.isNotEmpty()) {
                                    "${tab.title} (${goals.size})"
                                } else {
                                    tab.title
                                }
                                Tab(
                                    selected = state.selectedTab == tab,
                                    onClick = { onSelectTab(tab) },
                                    text = {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("dashboard_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Tab Body
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                        ) {
                            when (state.selectedTab) {
                                DashboardTab.OVERVIEW -> DashboardOverviewSection(
                                    dashboard = dashboard,
                                    calculation = calculation
                                )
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
}

@Composable
private fun HeroMiniStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFD5DFDA)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFFAF9F5)
        )
    }
}

private fun riskProfileLabelRu(code: String?): String? {
    return when (code?.uppercase()) {
        "CONSERVATIVE" -> "Консервативный"
        "MODERATELY_CONSERVATIVE" -> "Умеренно-консервативный"
        "BALANCED" -> "Сбалансированный"
        "MODERATELY_AGGRESSIVE" -> "Умеренно-агрессивный"
        "AGGRESSIVE" -> "Агрессивный"
        else -> null
    }
}
