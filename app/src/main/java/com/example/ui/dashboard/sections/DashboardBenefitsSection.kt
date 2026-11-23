package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.ReportUiState
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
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
    val taxSummary = summary?.taxBenefitsSummary
    val goalsBenefitSum = goals.sumOf(PortfolioAnalytics::effectiveTaxAndCofinancing)
    val totalBenefit = summary?.totalStateBenefit
        ?: taxSummary?.totals?.totalStateBenefits
        ?: goalsBenefitSum

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_benefits_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // State support & tax deductions hero card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = EmeraldPrimary,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "НАЛОГОВЫЕ ВЫЧЕТЫ И ГОСПОДДЕРЖКА",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFE6CA8B)
                )
                Text(
                    text = if (totalBenefit > 0.0) {
                        "+${OnboardingFormatters.formatRub(totalBenefit)}"
                    } else {
                        "Доступны налоговые льготы"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 27.sp
                    ),
                    color = IvoryOnPrimary
                )
                Text(
                    text = if (totalBenefit > 0.0) {
                        "Суммарный эффект от софинансирования ПДС, вычетов по ИИС-3, НСЖ и семейных льгот на горизонте плана."
                    } else {
                        "Подключите ПДС, ИИС-3 или НСЖ на вкладке «Продукты», чтобы ежегодно возвращать НДФЛ и получать софинансирование государства."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC8D7D0)
                )
            }
        }

        // Breakdown card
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Структура налоговых выгод",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground
                    )
                }

                if (taxSummary != null) {
                    var anyLine = false
                    taxSummary.pdsBenefits?.totalCofinancing?.takeIf { it > 0.0 }?.let {
                        anyLine = true
                        BenefitLineRow("Софинансирование ПДС (государство)", "+${OnboardingFormatters.formatRub(it)}")
                    }
                    taxSummary.pdsBenefits?.totalDeductions?.takeIf { it > 0.0 }?.let {
                        anyLine = true
                        BenefitLineRow("Налоговый вычет по взносам ПДС", "+${OnboardingFormatters.formatRub(it)}")
                    }
                    taxSummary.iisBenefits?.totalDeductions?.takeIf { it > 0.0 }?.let {
                        anyLine = true
                        BenefitLineRow("Налоговый вычет по ИИС-3", "+${OnboardingFormatters.formatRub(it)}")
                    }
                    taxSummary.nsjBenefits?.totalDeductions?.takeIf { it > 0.0 }?.let {
                        anyLine = true
                        BenefitLineRow("Социальный вычет по НСЖ", "+${OnboardingFormatters.formatRub(it)}")
                    }
                    taxSummary.childrenBenefits?.totalDeductions?.takeIf { it > 0.0 }?.let {
                        anyLine = true
                        BenefitLineRow("Стандартный вычет на детей", "+${OnboardingFormatters.formatRub(it)}")
                    }
                    if (!anyLine) {
                        BenefitLineRow("Итоговая господдержка", "+${OnboardingFormatters.formatRub(totalBenefit)}")
                    }
                } else {
                    val benefitGoals = goals.filter { PortfolioAnalytics.effectiveTaxAndCofinancing(it) > 0.0 }
                    if (benefitGoals.isNotEmpty()) {
                        benefitGoals.forEach { g ->
                            BenefitLineRow(
                                label = g.goalName ?: "Цель",
                                value = "+${OnboardingFormatters.formatRub(PortfolioAnalytics.effectiveTaxAndCofinancing(g))}"
                            )
                        }
                    } else {
                        BenefitLineRow("ПДС (госсофинансирование)", "до 36 000 ₽/год")
                        BenefitLineRow("ИИС-3 (налоговый вычет)", "до 52 000 ₽/год")
                        BenefitLineRow("НСЖ (социальный вычет)", "до 19 500 ₽/год")
                    }
                }

                HorizontalDivider(color = SubtleHairlineOutline)
                Text(
                    text = "Льготы рассчитываются по действующему Налоговому кодексу РФ с учётом ставки НДФЛ и годовых лимитов.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSageOnSurfaceVariant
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
            color = MutedSageOnSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}
