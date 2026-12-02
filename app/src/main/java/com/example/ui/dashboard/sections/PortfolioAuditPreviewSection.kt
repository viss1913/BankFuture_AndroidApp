package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClientDashboardData
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters

@Composable
fun PortfolioAuditPreviewSection(
    dashboard: ClientDashboardData,
    totalInitialCapital: Double,
    totalMonthlyReplenishment: Double,
    goalsCount: Int,
    riskLabel: String?,
    onDiscussPortfolioWithAthena: (String) -> Unit,
    onOpenPfpPortfolio: () -> Unit
) {
    val auditPrompt = buildString {
        append("Проведи предварительный аудит моего портфеля и финансового плана. ")
        append("Сейчас у меня целей: $goalsCount")
        if (totalInitialCapital > 0.0) {
            append(", стартовый капитал: ${OnboardingFormatters.formatRub(totalInitialCapital)}")
        }
        if (totalMonthlyReplenishment > 0.0) {
            append(", ежемесячное пополнение: ${OnboardingFormatters.formatRub(totalMonthlyReplenishment)}")
        }
        if (!riskLabel.isNullOrBlank()) {
            append(", риск-профиль: $riskLabel")
        }
        append(". На что стоит обратить внимание в структуре инструментов, комиссиях и налоговых вычетах (ИИС-3, ПДС, ЛДВ)?")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portfolio_audit_preview_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Preview Hero Banner
        val heroGradient = Brush.linearGradient(
            colors = listOf(Color(0xFF17202E), Color(0xFF111722), Color(0xFF1B2331))
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(heroGradient)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianPalette.GoldSoft,
                        border = BorderStroke(0.8.dp, ObsidianPalette.BorderGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = ObsidianPalette.Gold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "В РАЗРАБОТКЕ • СКОРО",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = ObsidianPalette.Gold
                            )
                        }
                    }
                }

                Text(
                    text = "Независимый аудит портфеля",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ObsidianPalette.TextPrimary
                )

                Text(
                    text = "Скоро вы сможете загружать брокерский отчёт (PDF / Excel) в один клик, чтобы автоматически проверить состав бумаг, скрытые комиссии, налоговую нагрузку и риски.",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = ObsidianPalette.TextSecondary
                )

                // Contextual mini-summary from active client's PFP
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianPalette.InsetSurface,
                    border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Текущий капитал",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianPalette.TextMuted
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(totalInitialCapital),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.TextPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Риск-профиль",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianPalette.TextMuted
                            )
                            Text(
                                text = riskLabel ?: "По целям ПФП",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.Gold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // What the module will audit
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FactCheck,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Что проверит модуль аудита",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary
                    )
                }

                AuditFeatureRow(
                    icon = Icons.Outlined.PieChart,
                    title = "Структура и перекосы",
                    description = "Выявит дублирующиеся фонды, концентрацию в одном эмитенте и дисбаланс валют."
                )
                AuditFeatureRow(
                    icon = Icons.Outlined.Percent,
                    title = "Скрытые комиссии",
                    description = "Посчитает, сколько съедают комиссии фондов, доверительного управления и брокера."
                )
                AuditFeatureRow(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Налоговая оптимизация",
                    description = "Покажет, где вы теряете вычеты по ИИС-3, ПДС и льготе долгосрочного владения."
                )
                AuditFeatureRow(
                    icon = Icons.Outlined.Shield,
                    title = "Сверка с риск-профилем",
                    description = "Сравнит реальную просадку ваших бумаг с вашим горизонтом и целями ПФП."
                )
            }
        }

        // Working Action Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurfaceElevated,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Не хотите ждать? Разберите портфель прямо сейчас",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = "Афина уже видит ваш план (${dashboard.displayName}) и может разобрать текущие активы, риски и налоговые льготы в живом диалоге.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = ObsidianPalette.TextSecondary
                )

                Button(
                    onClick = { onDiscussPortfolioWithAthena(auditPrompt) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianPalette.Gold,
                        contentColor = ObsidianPalette.GoldInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("portfolio_audit_ask_athena_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Разобрать портфель с Афиной",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenPfpPortfolio,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ObsidianPalette.Gold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("portfolio_audit_open_pfp_btn")
                ) {
                    Text("Смотреть целевой портфель ПФП")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditFeatureRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianPalette.InsetSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(ObsidianPalette.GoldSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ObsidianPalette.Gold,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = ObsidianPalette.TextSecondary
                )
            }
        }
    }
}
