package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RawJsonInspectorDialog(
    rawPayload: String,
    onSimulatePlusOneMonth: (() -> Unit)? = null,
    onSimulatePlusSixMonths: (() -> Unit)? = null,
    onResetLifecycleMarks: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AlabasterBackground,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Инспектор и симуляция ПФП",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Обмен с API и тест жизненного цикла плана",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("raw_json_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Закрыть",
                            tint = CharcoalOnBackground
                        )
                    }
                }

                if (onSimulatePlusOneMonth != null || onSimulatePlusSixMonths != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MintSageContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debug_lifecycle_simulation_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "СИМУЛЯЦИЯ ЖИЗНЕННОГО ЦИКЛА (ВАРИАНТ А)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.6.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldPrimary
                            )
                            Text(
                                text = "Проверьте ежемесячный автосдвиг капитала и полугодовую сверку на текущем плане без ожидания реального месяца.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalOnBackground
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                onSimulatePlusOneMonth?.let { action ->
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            action()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("debug_simulate_1m_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FastForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("+1 мес. (автосдвиг)")
                                    }
                                }
                                onSimulatePlusSixMonths?.let { action ->
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            action()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = ParchmentGoldContainer,
                                        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("debug_simulate_6m_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Balance,
                                                contentDescription = null,
                                                tint = BrassSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "+6 мес. (ребалансировка)",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CharcoalOnBackground
                                            )
                                        }
                                    }
                                }
                                onResetLifecycleMarks?.let { reset ->
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            reset()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("debug_reset_lifecycle_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Сбросить отметки")
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureCardSurface,
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    val payloadToDisplay = rawPayload.ifBlank {
                        "Сырой JSON ответа сервера пока не записан для этого экрана. Нажмите «Обновить» или пересчитайте любую цель."
                    }
                    SelectionContainer {
                        Text(
                            text = payloadToDisplay,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            ),
                            color = CharcoalOnBackground,
                            modifier = Modifier
                                .background(WarmStoneSurfaceVariant.copy(alpha = 0.25f))
                                .verticalScroll(vScroll)
                                .horizontalScroll(hScroll)
                                .padding(12.dp)
                        )
                    }
                }

                if (rawPayload.isNotBlank()) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(rawPayload))
                            copied = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("raw_json_copy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (copied) "Скопировано в буфер обмена" else "Скопировать JSON",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
