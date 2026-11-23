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
import androidx.compose.runtime.remember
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
                    text = if (totalBenefit > 0.0) {
                        stateBenefits.summaryBadgeTitle().uppercase()
                    } else {
                        "НАЛОГОВЫЕ ВЫЧЕТЫ И ЛЬГОТЫ"
                    },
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
                        "Не применяются в текущем портфеле"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (totalBenefit > 0.0) 27.sp else 21.sp
                    ),
                    color = IvoryOnPrimary
                )
                Text(
                    text = if (totalBenefit > 0.0) {
                        val parts = stateBenefits.shortComponentsLabel()
                            .takeIf { it.isNotBlank() } ?: "налоговые вычеты"
                        "Расчётный эффект на горизонте плана: $parts."
                    } else {
                        "В текущем итоговом портфеле используются классические рыночные инструменты (акции, облигации, депозиты), по которым софинансирование ПДС и налоговые вычеты не начисляются."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC8D7D0)
                )
            }
        }

        // Breakdown card — only shows real verified items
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
                        text = "По обычным брокерским счетам с акциями и облигациями, а также по банковским вкладам софинансирование и налоговые вычеты на взносы не предусмотрены. Вычеты появляются только при использовании ИИС, ПДС или долгосрочного НСЖ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }

                HorizontalDivider(color = SubtleHairlineOutline)
                Text(
                    text = "Расчёт выполняется строго по инструментам, фактически включённым в ваш финансовый план, без искусственных надбавок.",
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
