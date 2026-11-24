package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline

@Composable
fun DashboardMoreSection(
    clientName: String,
    selectedProductsCount: Int,
    hasActiveChatMessages: Boolean,
    hasReviewWizard: Boolean,
    isClientRole: Boolean,
    canNavigateBackToClients: Boolean,
    onOpenAthenaChat: () -> Unit,
    onOpenProducts: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Featured Live AI Advisor Card
        val athenaGradient = Brush.linearGradient(
            colors = listOf(Color(0xFF0A2C20), EmeraldPrimary, Color(0xFF154735))
        )
        Surface(
            onClick = onOpenAthenaChat,
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.50f)),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("more_open_athena_chat_btn")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(athenaGradient)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_athena_avatar),
                        contentDescription = "Чат с Афиной",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFFE6CA8B), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34D399))
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Чат с Афиной",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryOnPrimary
                    )
                    Text(
                        text = if (hasActiveChatMessages) {
                            "Продолжить живой диалог по плану"
                        } else {
                            "Персональный AI-советник • онлайн"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE6CA8B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFFE6CA8B),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Main Services Group
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MoreMenuRow(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Продукты и счета",
                    subtitle = if (selectedProductsCount > 0) {
                        "Выбрано инструментов: $selectedProductsCount"
                    } else {
                        "ИИС-3, ПДС, брокерский счёт, НСЖ"
                    },
                    testTag = "more_products_btn",
                    onClick = onOpenProducts
                )

                if (hasReviewWizard) {
                    HorizontalDivider(
                        color = SubtleHairlineOutline.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    MoreMenuRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Презентация плана от Афины",
                        subtitle = "Пошаговый разбор целей и инструментов",
                        testTag = "more_review_wizard_btn",
                        onClick = onLaunchReviewWizard
                    )
                }

                HorizontalDivider(
                    color = SubtleHairlineOutline.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Напоминания о сверке месяца",
                    subtitle = "Настройка даты уведомления и пополнений",
                    testTag = "more_reminders_btn",
                    onClick = onOpenBudgetReminders
                )
            }
        }

        // Account & Workspace Group
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MoreMenuRow(
                    icon = Icons.Outlined.AccountCircle,
                    title = "Профиль и кабинет",
                    subtitle = clientName,
                    testTag = "more_profile_btn",
                    onClick = onOpenProfile
                )

                if (isClientRole) {
                    HorizontalDivider(
                        color = SubtleHairlineOutline.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    MoreMenuRow(
                        icon = Icons.Outlined.Refresh,
                        title = "Пересчитать финансовый план",
                        subtitle = "Обновить анкету, доходы и риск-профиль",
                        testTag = "more_recalculate_pfp_btn",
                        onClick = onRecalculatePfp
                    )
                }

                if (!isClientRole && canNavigateBackToClients) {
                    HorizontalDivider(
                        color = SubtleHairlineOutline.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    MoreMenuRow(
                        icon = Icons.Outlined.PeopleOutline,
                        title = "Список клиентов",
                        subtitle = "Вернуться в рабочее пространство агента",
                        testTag = "more_clients_list_btn",
                        onClick = onOpenClientsList
                    )
                }

                HorizontalDivider(
                    color = SubtleHairlineOutline.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                MoreMenuRow(
                    icon = Icons.Outlined.Code,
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
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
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
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MintSageContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(20.dp)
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
                        fontSize = 14.5.sp
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MutedSageOnSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
