package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.MoreSubScreen
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters

@Composable
fun DashboardMoreSection(
    clientName: String,
    reserveCapital: Double,
    creditsCount: Int,
    totalDebt: Double,
    totalStateBenefits: Double,
    hasReviewWizard: Boolean,
    isClientRole: Boolean,
    canNavigateBackToClients: Boolean,
    onOpenSubScreen: (MoreSubScreen) -> Unit,
    onLaunchReviewWizard: () -> Unit,
    onOpenBudgetReminders: () -> Unit,
    onOpenProfile: () -> Unit,
    onRecalculatePfp: () -> Unit,
    onOpenClientsList: () -> Unit,
    onOpenRawJsonInspector: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_more_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "ФИНАНСОВЫЕ СЕРВИСЫ",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = ObsidianPalette.Gold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // 4 Primary Financial Services
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MoreMenuRow(
                    icon = Icons.Outlined.QueryStats,
                    iconTint = ObsidianPalette.Gold,
                    iconBg = ObsidianPalette.GoldSoft,
                    title = "Аудит портфеля",
                    subtitle = "Проверка рисков, комиссий и диверсификации",
                    badgeText = "Скоро",
                    badgeBg = ObsidianPalette.GoldSoft,
                    badgeColor = ObsidianPalette.Gold,
                    testTag = "more_portfolio_audit_btn",
                    onClick = { onOpenSubScreen(MoreSubScreen.PORTFOLIO_AUDIT) }
                )

                HorizontalDivider(
                    color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                MoreMenuRow(
                    icon = Icons.Outlined.Savings,
                    iconTint = ObsidianPalette.Emerald,
                    iconBg = ObsidianPalette.EmeraldSoft,
                    title = "Подобрать депозит",
                    subtitle = if (reserveCapital > 0.0) {
                        "Расчёт доходности на резерв ${OnboardingFormatters.formatRub(reserveCapital)}"
                    } else {
                        "Калькулятор вкладов, лимит АСВ и подбор с Афиной"
                    },
                    testTag = "more_deposits_btn",
                    onClick = { onOpenSubScreen(MoreSubScreen.DEPOSITS) }
                )

                HorizontalDivider(
                    color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                MoreMenuRow(
                    icon = Icons.Outlined.CreditCard,
                    iconTint = ObsidianPalette.Sapphire,
                    iconBg = ObsidianPalette.SapphireSoft,
                    title = "Кредиты",
                    subtitle = when {
                        totalDebt > 0.0 -> {
                            val countSuffix = if (creditsCount > 0) " ($creditsCount)" else ""
                            "Остаток долга: ${OnboardingFormatters.formatRub(totalDebt)}$countSuffix"
                        }
                        else -> "Кредитов нет • долговая нагрузка 0%"
                    },
                    testTag = "more_credits_btn",
                    onClick = { onOpenSubScreen(MoreSubScreen.CREDITS) }
                )

                HorizontalDivider(
                    color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                MoreMenuRow(
                    icon = Icons.Outlined.ReceiptLong,
                    iconTint = ObsidianPalette.Emerald,
                    iconBg = ObsidianPalette.EmeraldSoft,
                    title = "Налоги и вычеты",
                    subtitle = if (totalStateBenefits > 0.0) {
                        "Доступно к возврату: +${OnboardingFormatters.formatRub(totalStateBenefits)}"
                    } else {
                        "ИИС-3, ПДС, НСЖ, вычеты на детей и отчёты ПФП"
                    },
                    badgeText = if (totalStateBenefits > 0.0) "+${OnboardingFormatters.formatRub(totalStateBenefits)}" else null,
                    badgeBg = ObsidianPalette.EmeraldSoft,
                    badgeColor = ObsidianPalette.Emerald,
                    testTag = "more_taxes_btn",
                    onClick = { onOpenSubScreen(MoreSubScreen.TAXES) }
                )
            }
        }

        Text(
            text = "УПРАВЛЕНИЕ И КАБИНЕТ",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = ObsidianPalette.TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // Account & Planning Utilities
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (hasReviewWizard) {
                    MoreMenuRow(
                        icon = Icons.Outlined.AutoAwesome,
                        iconTint = ObsidianPalette.Gold,
                        iconBg = ObsidianPalette.GoldSoft,
                        title = "Презентация плана от Афины",
                        subtitle = "Пошаговый разбор целей и инструментов",
                        testTag = "more_review_wizard_btn",
                        onClick = onLaunchReviewWizard
                    )
                    HorizontalDivider(
                        color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                MoreMenuRow(
                    icon = Icons.Outlined.NotificationsActive,
                    iconTint = ObsidianPalette.Gold,
                    iconBg = ObsidianPalette.GoldSoft,
                    title = "Напоминания о сверке месяца",
                    subtitle = "Настройка даты уведомления и пополнений",
                    testTag = "more_reminders_btn",
                    onClick = onOpenBudgetReminders
                )

                HorizontalDivider(
                    color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                MoreMenuRow(
                    icon = Icons.Outlined.AccountCircle,
                    iconTint = ObsidianPalette.TextPrimary,
                    iconBg = ObsidianPalette.CardSurfaceElevated,
                    title = "Профиль и кабинет",
                    subtitle = clientName,
                    testTag = "more_profile_btn",
                    onClick = onOpenProfile
                )

                HorizontalDivider(
                    color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                MoreMenuRow(
                    icon = Icons.Outlined.Refresh,
                    iconTint = ObsidianPalette.Emerald,
                    iconBg = ObsidianPalette.EmeraldSoft,
                    title = "Создать новый финансовый план",
                    subtitle = "Пройти анкету и рассчитать новый ПФП",
                    testTag = "more_recalculate_pfp_btn",
                    onClick = onRecalculatePfp
                )

                if (!isClientRole && canNavigateBackToClients) {
                    HorizontalDivider(
                        color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    MoreMenuRow(
                        icon = Icons.Outlined.PeopleOutline,
                        iconTint = ObsidianPalette.Sapphire,
                        iconBg = ObsidianPalette.SapphireSoft,
                        title = "Список клиентов",
                        subtitle = "Вернуться в рабочее пространство агента",
                        testTag = "more_clients_list_btn",
                        onClick = onOpenClientsList
                    )
                }

                HorizontalDivider(
                    color = ObsidianPalette.BorderSubtle.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                MoreMenuRow(
                    icon = Icons.Outlined.Code,
                    iconTint = ObsidianPalette.TextMuted,
                    iconBg = ObsidianPalette.InsetSurface,
                    title = "Диагностика ПФП и цикл",
                    subtitle = "Инспектор данных и симуляция месяцев",
                    testTag = "more_raw_json_btn",
                    onClick = onOpenRawJsonInspector
                )
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    badgeText: String? = null,
    badgeBg: Color = ObsidianPalette.GoldSoft,
    badgeColor: Color = ObsidianPalette.Gold
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp
                    ),
                    color = ObsidianPalette.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = ObsidianPalette.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = badgeColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ObsidianPalette.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
