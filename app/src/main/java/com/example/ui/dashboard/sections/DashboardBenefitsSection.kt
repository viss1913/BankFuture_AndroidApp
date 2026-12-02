package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.ReportUiState
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters

@Composable
fun DashboardBenefitsSection(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    reportState: ReportUiState,
    canSendEmailToClient: Boolean,
    onToggleIncludeCover: (Boolean) -> Unit,
    onToggleIncludeSummary: (Boolean) -> Unit,
    onOpenHtmlReport: () -> Unit,
    onOpenPdfReport: () -> Unit,
    onSendPdfEmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()
    val stateBenefits = remember(summary, goals) {
        PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
    }
    val totalBenefit = stateBenefits.total

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_benefits_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // State support & tax deductions hero card
        val heroBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF17202E), Color(0xFF111722), Color(0xFF1A222E))
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBrush)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (totalBenefit > 0.0) {
                        stateBenefits.summaryBadgeTitle().uppercase()
                    } else {
                        "НАЛОГОВЫЕ ВЫЧЕТЫ И ЛЬГОТЫ"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ObsidianPalette.Gold
                )
                Text(
                    text = if (totalBenefit > 0.0) {
                        "+${OnboardingFormatters.formatRub(totalBenefit)}"
                    } else {
                        "Не применяются в текущем портфеле"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (totalBenefit > 0.0) 27.sp else 21.sp
                    ),
                    color = if (totalBenefit > 0.0) ObsidianPalette.Emerald else ObsidianPalette.TextPrimary
                )
                Text(
                    text = if (totalBenefit > 0.0) {
                        val parts = stateBenefits.shortComponentsLabel()
                            .takeIf { it.isNotBlank() } ?: "налоговые вычеты"
                        "Расчётный эффект на горизонте плана: $parts."
                    } else {
                        "В текущем итоговом портфеле используются классические рыночные инструменты (фонды, акции, облигации), по которым софинансирование ПДС и налоговые вычеты на взносы не начисляются."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = ObsidianPalette.TextSecondary
                )
            }
        }

        // Breakdown card — only shows real verified items
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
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
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Структура налоговых выгод",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary
                    )
                }

                if (totalBenefit > 0.0) {
                    if (stateBenefits.pdsCofinancing > 0.0) {
                        BenefitLineRow(
                            "Софинансирование ПДС (государство)",
                            "+${OnboardingFormatters.formatRub(stateBenefits.pdsCofinancing)}"
                        )
                    }
                    if (stateBenefits.pdsDeduction > 0.0) {
                        BenefitLineRow(
                            "Налоговый вычет по взносам ПДС",
                            "+${OnboardingFormatters.formatRub(stateBenefits.pdsDeduction)}"
                        )
                    }
                    if (stateBenefits.iisDeduction > 0.0) {
                        BenefitLineRow(
                            "Налоговый вычет по ИИС",
                            "+${OnboardingFormatters.formatRub(stateBenefits.iisDeduction)}"
                        )
                    }
                    if (stateBenefits.nsjDeduction > 0.0) {
                        BenefitLineRow(
                            "Социальный вычет по НСЖ",
                            "+${OnboardingFormatters.formatRub(stateBenefits.nsjDeduction)}"
                        )
                    }
                    if (stateBenefits.childrenDeduction > 0.0) {
                        BenefitLineRow(
                            "Стандартный вычет на детей",
                            "+${OnboardingFormatters.formatRub(stateBenefits.childrenDeduction)}"
                        )
                    }
                    if (stateBenefits.uncategorizedTaxDeduction > 0.0) {
                        BenefitLineRow(
                            "Налоговые вычеты по плану",
                            "+${OnboardingFormatters.formatRub(stateBenefits.uncategorizedTaxDeduction)}"
                        )
                    }
                } else {
                    Text(
                        text = "По обычным брокерским счетам софинансирование и налоговые вычеты на взносы не предусмотрены. Вычеты появляются при использовании ИИС, ПДС или долгосрочного НСЖ.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = ObsidianPalette.TextSecondary
                    )
                }

                HorizontalDivider(color = ObsidianPalette.BorderSubtle)
                Text(
                    text = "Расчёт выполняется строго по инструментам, фактически включённым в ваш финансовый план, без искусственных надбавок.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianPalette.TextMuted
                )
            }
        }

        // Report generation & balance sheet section
        DashboardFinanceReportSection(
            dashboard = dashboard,
            reportState = reportState,
            canSendEmailToClient = canSendEmailToClient,
            onToggleIncludeCover = onToggleIncludeCover,
            onToggleIncludeSummary = onToggleIncludeSummary,
            onOpenHtmlReport = onOpenHtmlReport,
            onOpenPdfReport = onOpenPdfReport,
            onSendPdfEmail = onSendPdfEmail
        )
    }
}

@Composable
private fun BenefitLineRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ObsidianPalette.TextSecondary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ObsidianPalette.Emerald,
            maxLines = 1,
            softWrap = false
        )
    }
}
