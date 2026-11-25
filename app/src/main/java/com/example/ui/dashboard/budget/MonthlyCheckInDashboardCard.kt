package com.example.ui.dashboard.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyCheckInDashboardCard(
    state: MonthlyCheckInUiState,
    onOpenExpensesImport: () -> Unit,
    onOpenReplenishments: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalItems = state.replenishmentItems.size
    val doneItems = state.completedReplenishmentsCount
    val progress = if (totalItems > 0) doneItems.toFloat() / totalItems.toFloat() else 0f

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.42f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_monthly_checkin_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ParchmentGoldContainer
                ) {
                    Box(
                        modifier = Modifier.size(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "СВЕРКА МЕСЯЦА • ${state.currentMonthLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrassSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Траты из банка и пополнения",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary
                    )
                }

                if (totalItems > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (doneItems == totalItems) MintSageContainer else WarmStoneSurfaceVariant
                    ) {
                        Text(
                            text = "$doneItems/$totalItems",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = if (state.hasLoggedExpenses) {
                    "Учтено трат: ${OnboardingFormatters.formatRub(state.totalSpent)} • Пополнения по плану: ${OnboardingFormatters.formatRub(state.totalReplenishmentsAmount)}/мес."
                } else {
                    "Загрузите выписку или итоги трат за ${state.previousMonthLabel.lowercase()}, чтобы получить разбор бюджета и отметить пополнения месяца."
                },
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.5.sp),
                color = CharcoalOnBackground.copy(alpha = 0.85f)
            )

            if (totalItems > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = EmeraldPrimary,
                        trackColor = WarmStoneSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Внесено: ${OnboardingFormatters.formatRub(state.completedReplenishmentsAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = if (state.reminderEnabled) {
                                "Напоминание ${state.reminderDayOfMonth}-го числа"
                            } else {
                                "Напоминание выкл."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenExpensesImport,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_checkin_import_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.hasLoggedExpenses) "Разбор трат" else "Загрузить траты",
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenReplenishments,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_checkin_replenish_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Checklist,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Пополнения",
                        color = EmeraldPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
