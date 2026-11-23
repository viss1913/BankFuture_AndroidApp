package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.RebalancePromptState
import com.example.ui.dashboard.review.termLabelRu
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline

@Composable
fun RebalanceCheckInDialog(
    prompt: RebalancePromptState,
    isApplying: Boolean,
    errorMessage: String?,
    onEditGoal: (Int) -> Unit,
    onApplyRebalance: () -> Unit,
    onKeepAsIs: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = AlabasterBackground,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 680.dp)
                .testTag("rebalance_checkin_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0A2C20), EmeraldPrimary, Color(0xFF154735))
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ПОЛУГОДОВАЯ СВЕРКА • ${prompt.monthsSinceLastRebalance} МЕС.",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.7.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color(0xFFF6D58E)
                            )
                            Text(
                                text = "Ребалансировка портфеля",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = IvoryOnPrimary
                            )
                        }

                        IconButton(
                            onClick = { if (!isApplying) onDismiss() },
                            enabled = !isApplying,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("rebalance_close_btn")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Закрыть окно ребалансировки",
                                        tint = IvoryOnPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MintSageContainer.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.24f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = "Прошло полгода с последней сверки. Вы можете обновить параметры любой цели или провести ребалансировку портфеля. Если всё устраивает — оставьте план без изменений.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalOnBackground
                            )
                        }
                    }

                    InlineFeedbackBanner(message = errorMessage)

                    prompt.recommendations.forEach { rec ->
                        val hasSuggestion = rec.recommendedRiskProfile != null
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PureCardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (hasSuggestion) BrassSecondary.copy(alpha = 0.55f) else SubtleHairlineOutline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rec.goalName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = CharcoalOnBackground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Осталось: ${termLabelRu(rec.remainingTermMonths)} • ${RiskProfileAdvisor.labelRu(rec.currentRiskProfile)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSageOnSurfaceVariant
                                        )
                                    }

                                    TextButton(
                                        onClick = { onEditGoal(rec.goalIndex) },
                                        enabled = !isApplying,
                                        modifier = Modifier.testTag("rebalance_edit_goal_${rec.goalIndex}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Изменить",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldPrimary
                                        )
                                    }
                                }

                                if (hasSuggestion) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ParchmentGoldContainer.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = rec.summaryNote,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = CharcoalOnBackground,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = rec.summaryNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSageOnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SubtleHairlineOutline)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PureCardSurface)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApplyRebalance,
                        enabled = !isApplying,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rebalance_apply_btn")
                    ) {
                        if (isApplying) {
                            CircularProgressIndicator(
                                color = IvoryOnPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Пересчитываем портфель...")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Balance,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (prompt.glidePathSuggestionsCount > 0) {
                                    "Провести ребалансировку"
                                } else {
                                    "Актуализировать портфель"
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onKeepAsIs,
                        enabled = !isApplying,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("rebalance_keep_as_is_btn")
                    ) {
                        Text("Оставить цели как есть")
                    }
                }
            }
        }
    }
}
