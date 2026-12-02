package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ClientDashboardData
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.ReportUiState
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters

@Composable
fun DashboardFinanceReportSection(
    dashboard: ClientDashboardData,
    reportState: ReportUiState,
    canSendEmailToClient: Boolean,
    onToggleIncludeCover: (Boolean) -> Unit,
    onToggleIncludeSummary: (Boolean) -> Unit,
    onOpenHtmlReport: () -> Unit,
    onOpenPdfReport: () -> Unit,
    onSendPdfEmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = ObsidianPalette.InsetSurface,
        labelColor = ObsidianPalette.TextSecondary,
        selectedContainerColor = ObsidianPalette.GoldSoft,
        selectedLabelColor = ObsidianPalette.Gold
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = ObsidianPalette.BorderSubtle,
        selectedBorderColor = ObsidianPalette.BorderGold
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Official HTML / PDF Report Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Отчёт ПФП для клиента",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = "Сформируйте брендированный HTML-отчёт с графиками, скачайте PDF-презентацию или отправьте готовый документ клиенту.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianPalette.TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = reportState.includeCover,
                        onClick = { onToggleIncludeCover(!reportState.includeCover) },
                        label = { Text("Титульная обложка") },
                        colors = chipColors,
                        border = chipBorder
                    )
                    FilterChip(
                        selected = reportState.includeSummary,
                        onClick = { onToggleIncludeSummary(!reportState.includeSummary) },
                        label = { Text("Сводный лист") },
                        colors = chipColors,
                        border = chipBorder
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenHtmlReport,
                        enabled = !reportState.isLoadingHtml && !reportState.isLoadingPdf,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianPalette.Gold,
                            contentColor = ObsidianPalette.GoldInk,
                            disabledContainerColor = ObsidianPalette.Gold.copy(alpha = 0.35f),
                            disabledContentColor = ObsidianPalette.GoldInk.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_open_html_report_btn")
                    ) {
                        if (reportState.isLoadingHtml) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianPalette.GoldInk
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Article,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("HTML-отчёт", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenPdfReport,
                        enabled = !reportState.isLoadingHtml && !reportState.isLoadingPdf,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ObsidianPalette.Gold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_open_pdf_report_btn")
                    ) {
                        if (reportState.isLoadingPdf) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianPalette.Gold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF-отчёт", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (canSendEmailToClient && !dashboard.email.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onSendPdfEmail,
                        enabled = !reportState.isSendingEmail,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ObsidianPalette.TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_send_pdf_email_btn")
                    ) {
                        if (reportState.isSendingEmail) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianPalette.Gold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = ObsidianPalette.Gold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Отправить PDF на ${dashboard.email}")
                        }
                    }
                }

                reportState.emailSuccessMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianPalette.EmeraldSoft,
                        border = BorderStroke(1.dp, ObsidianPalette.BorderEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = ObsidianPalette.Emerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.TextPrimary
                            )
                        }
                    }
                }

                if (reportState.activeViewerMode == null && !reportState.errorMessage.isNullOrBlank()) {
                    InlineFeedbackBanner(message = reportState.errorMessage)
                }
            }
        }

        // Balance sheet & Cashflow overview
        val hasBalance = dashboard.assetsTotal != null ||
            dashboard.liabilitiesTotal != null ||
            dashboard.netWorth != null ||
            dashboard.assets.isNotEmpty() ||
            dashboard.liabilities.isNotEmpty()

        if (hasBalance) {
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
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = ObsidianPalette.Gold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Активы и баланс семьи",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Всего активов",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.TextMuted
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(dashboard.assetsTotal),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.TextPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Чистый капитал",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.TextMuted
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(dashboard.netWorth),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.Gold
                            )
                        }
                    }

                    if (dashboard.assets.isNotEmpty()) {
                        HorizontalDivider(color = ObsidianPalette.BorderSubtle)
                        dashboard.assets.forEach { asset ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ObsidianPalette.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(asset.currentValue),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ObsidianPalette.TextPrimary
                                )
                            }
                        }
                    }

                    if (dashboard.liabilities.isNotEmpty() || (dashboard.liabilitiesTotal ?: 0.0) > 0.0) {
                        HorizontalDivider(color = ObsidianPalette.BorderSubtle)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreditCard,
                                contentDescription = null,
                                tint = ObsidianPalette.Coral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Обязательства: ${OnboardingFormatters.formatRub(dashboard.liabilitiesTotal)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.Coral
                            )
                        }
                        dashboard.liabilities.forEach { cr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${cr.name} (${OnboardingFormatters.formatRub(cr.monthlyPayment)}/мес)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ObsidianPalette.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = OnboardingFormatters.formatRub(cr.balance),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ObsidianPalette.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Budget Card
        if ((dashboard.avgMonthlyIncome ?: 0.0) > 0.0 || dashboard.expenses.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianPalette.CardSurface,
                border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Денежный поток (мес.)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary
                    )
                    val totalIncome = (dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0)
                    val totalExpenses = dashboard.expenses.sumOf { it.amount }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Совокупный доход",
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianPalette.TextSecondary
                        )
                        Text(
                            OnboardingFormatters.formatRub(totalIncome),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.Emerald
                        )
                    }
                    if (totalExpenses > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Зафиксированные расходы",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.TextSecondary
                            )
                            Text(
                                OnboardingFormatters.formatRub(totalExpenses),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
