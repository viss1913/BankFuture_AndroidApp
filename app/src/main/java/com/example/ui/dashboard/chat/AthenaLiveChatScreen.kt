package com.example.ui.dashboard.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AdvisorCommandSection
import com.example.data.model.AdvisorUiAction
import com.example.data.model.AdvisorUiActionType
import com.example.data.model.AiChatMessageUi
import com.example.data.model.AiChatRole
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialBotanicalCanvas
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlinx.coroutines.delay

@Composable
fun AthenaLiveChatScreen(
    state: AthenaChatUiState,
    onClose: () -> Unit,
    onInputChanged: (String) -> Unit,
    onSendMessage: () -> Unit,
    onSendQuickPrompt: (String) -> Unit,
    onStopStreaming: () -> Unit,
    onRetryLastMessage: () -> Unit,
    onRefreshHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onSelectGoalContext: (Int?) -> Unit = {},
    onExecuteUiAction: (AdvisorUiAction) -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null
) {
    BackHandler(onBack = onClose)

    val listState = rememberLazyListState()
    var showClearConfirm by remember { mutableStateOf(false) }

    val lastMessageLen = state.messages.lastOrNull()?.content?.length ?: 0
    LaunchedEffect(state.messages.size, lastMessageLen) {
        if (state.messages.isNotEmpty()) {
            val targetIdx = state.messages.lastIndex
            runCatching { listState.animateScrollToItem(targetIdx) }
        }
    }

    EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Private Wealth Live Chat Header
            AthenaChatHeader(
                state = state,
                onClose = onClose,
                onOpenDrawer = onOpenDrawer,
                onRefresh = onRefreshHistory,
                onRequestClear = { showClearConfirm = true },
                onSelectGoalContext = onSelectGoalContext
            )

            // Main message stream area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                ) {
                    if (!state.errorMessage.isNullOrBlank()) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            InlineFeedbackBanner(message = state.errorMessage)
                        }
                    }

                    if (state.isLoadingHistory && state.messages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = EmeraldPrimary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Загружаем историю диалога...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSageOnSurfaceVariant
                                )
                            }
                        }
                    } else if (state.messages.isEmpty()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                AthenaWelcomeCard(
                                    state = state,
                                    onPromptClick = onSendQuickPrompt
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("athena_chat_messages_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = state.messages,
                                key = { it.id }
                            ) { message ->
                                AthenaChatMessageBubble(
                                    message = message,
                                    assistantName = state.branding.displayName,
                                    onRetry = onRetryLastMessage,
                                    onExecuteUiAction = onExecuteUiAction
                                )
                            }
                        }
                    }
                }
            }

            // Compact quick-prompts rail when dialog already started and not currently streaming
            AnimatedVisibility(
                visible = state.messages.isNotEmpty() && !state.isStreaming && state.quickPrompts.isNotEmpty(),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.quickPrompts) { prompt ->
                            Surface(
                                onClick = { onSendQuickPrompt(prompt) },
                                shape = RoundedCornerShape(999.dp),
                                color = PureCardSurface,
                                border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.42f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Composer Bar
            AthenaChatComposerBar(
                inputText = state.inputText,
                isStreaming = state.isStreaming,
                onInputChanged = onInputChanged,
                onSend = onSendMessage,
                onStop = onStopStreaming
            )
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = PureCardSurface,
            title = {
                Text(
                    text = "Очистить историю чата?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            },
            text = {
                Text(
                    text = "Все предыдущие сообщения с ${state.branding.displayName} по этому финансовому плану будут удалены, и вы сможете начать диалог с чистого листа.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSageOnSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaError),
                    modifier = Modifier.testTag("athena_chat_clear_confirm_btn")
                ) {
                    Text("Очистить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Отмена", color = EmeraldPrimary)
                }
            }
        )
    }
}

@Composable
private fun AthenaChatHeader(
    state: AthenaChatUiState,
    onClose: () -> Unit,
    onOpenDrawer: (() -> Unit)?,
    onRefresh: () -> Unit,
    onRequestClear: () -> Unit,
    onSelectGoalContext: (Int?) -> Unit
) {
    Surface(
        color = AlabasterBackground.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { onOpenDrawer?.invoke() ?: onClose() },
                        shape = CircleShape,
                        color = PureCardSurface,
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(
                                if (onOpenDrawer != null) "athena_chat_menu_btn"
                                else "athena_chat_back_btn"
                            )
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (onOpenDrawer != null) {
                                    Icons.Default.Menu
                                } else {
                                    Icons.AutoMirrored.Filled.ArrowBack
                                },
                                contentDescription = if (onOpenDrawer != null) {
                                    "Открыть меню разделов"
                                } else {
                                    "Вернуться на дашборд"
                                },
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.size(42.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_athena_avatar),
                            contentDescription = state.branding.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(1.5.dp, BrassSecondary, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(AlabasterBackground)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(if (state.isStreaming) BrassSecondary else Color(0xFF1F9D68))
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = state.branding.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.isLocalPreviewMode) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ParchmentGoldContainer
                                ) {
                                    Text(
                                        text = "ДЕМО",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = BrassSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = when {
                                state.isStreaming -> "Печатает ответ..."
                                state.isLoadingHistory -> "Синхронизация истории..."
                                else -> state.branding.tagline
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.isStreaming) BrassSecondary else MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!state.isLocalPreviewMode) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !state.isLoadingHistory && !state.isStreaming,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("athena_chat_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Обновить историю чата",
                                tint = EmeraldPrimary
                            )
                        }
                    }

                    if (state.isLocalPreviewMode && state.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onRequestClear,
                            enabled = !state.isStreaming && !state.isClearingHistory,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("athena_chat_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Очистить историю чата",
                                tint = MutedSageOnSurfaceVariant
                            )
                        }
                    }
                }

                // Active Plan Context Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintSageContainer.copy(alpha = 0.60f),
                    border = BorderStroke(0.8.dp, EmeraldPrimary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        val monthlyPart = if (state.totalMonthlyReplenishment > 0.0) {
                            " • ${OnboardingFormatters.formatRub(state.totalMonthlyReplenishment)}/мес"
                        } else {
                            ""
                        }
                        val goalFocusPart = state.activeGoalName?.let { " • Цель: $it" }.orEmpty()
                        Text(
                            text = if (goalFocusPart.isNotEmpty()) {
                                "Контекст: ${state.activeClientName}$goalFocusPart"
                            } else {
                                "Контекст: ${state.activeClientName} • Целей: ${state.goalsCount}$monthlyPart"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Goal Context Selector (passes goal_id on next message)
                if (state.availableGoals.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("athena_chat_goal_context_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item(key = "all_plan") {
                            val selected = state.activeGoalId == null
                            Surface(
                                onClick = { onSelectGoalContext(null) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) EmeraldPrimary else PureCardSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) EmeraldPrimary else SubtleHairlineOutline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("athena_chat_goal_chip_all")
                            ) {
                                Text(
                                    text = "Весь план",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) IvoryOnPrimary else CharcoalOnBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }

                        items(
                            items = state.availableGoals,
                            key = { it.goalId }
                        ) { goalCtx ->
                            val selected = state.activeGoalId == goalCtx.goalId
                            Surface(
                                onClick = { onSelectGoalContext(goalCtx.goalId) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) EmeraldPrimary else PureCardSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) EmeraldPrimary else SubtleHairlineOutline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("athena_chat_goal_chip_${goalCtx.goalId}")
                            ) {
                                Text(
                                    text = goalCtx.goalName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) IvoryOnPrimary else CharcoalOnBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 180.dp)
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Passive Topic Highlight Rail from SSE classifier_command (never switches app screens)
                AnimatedVisibility(
                    visible = state.activeCommand != null,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120))
                ) {
                    val activeSection = state.activeCommand
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("athena_chat_topic_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            items = AdvisorCommandSection.entries,
                            key = { it.command }
                        ) { section ->
                            val isActive = section == activeSection
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isActive) {
                                    ParchmentGoldContainer
                                } else {
                                    WarmStoneSurfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (isActive) 1.dp else 0.7.dp,
                                    color = if (isActive) {
                                        BrassSecondary.copy(alpha = 0.85f)
                                    } else {
                                        SubtleHairlineOutline.copy(alpha = 0.7f)
                                    }
                                ),
                                modifier = Modifier.testTag("athena_chat_topic_${section.name.lowercase()}")
                            ) {
                                Text(
                                    text = section.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isActive) EmeraldPrimary else MutedSageOnSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AthenaWelcomeCard(
    state: AthenaChatUiState,
    onPromptClick: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.38f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("athena_chat_welcome_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_athena_avatar),
                    contentDescription = state.branding.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, BrassSecondary, CircleShape)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "ЖИВОЙ ДИАЛОГ С ${state.branding.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrassSecondary
                    )
                    Text(
                        text = if (state.isClientRole) {
                            "Разберём ваш план в деталях"
                        } else {
                            "Помогу подготовить стратегию по клиенту"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary
                    )
                }
            }

            Text(
                text = if (state.isClientRole) {
                    "Я вижу все ваши цели, текущие накопления, состав портфеля и налоговые льготы. Задайте любой вопрос — отвечу простым языком с опорой на ваши цифры."
                } else {
                    "В контекст уже загружены профиль клиента, все цели, итоговый портфель и расчётные показатели. Спросите о рисках, аргументах для встречи или оптимизации взносов."
                },
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = CharcoalOnBackground.copy(alpha = 0.85f)
            )

            if (state.quickPrompts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ПОПУЛЯРНЫЕ ВОПРОСЫ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MutedSageOnSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        state.quickPrompts.forEachIndexed { idx, prompt ->
                            Surface(
                                onClick = { onPromptClick(prompt) },
                                shape = RoundedCornerShape(16.dp),
                                color = WarmStoneSurfaceVariant.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("athena_chat_prompt_$idx")
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthenaChatMessageBubble(
    message: AiChatMessageUi,
    assistantName: String,
    onRetry: () -> Unit,
    onExecuteUiAction: (AdvisorUiAction) -> Unit
) {
    val isUser = message.role == AiChatRole.USER
    val clipboard = LocalClipboardManager.current
    var copied by remember(message.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            val userGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF0E392B), EmeraldPrimary)
            )
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .testTag("athena_chat_user_bubble")
            ) {
                Box(
                    modifier = Modifier
                        .background(userGradient)
                        .padding(horizontal = 15.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 20.5.sp
                        ),
                        color = IvoryOnPrimary
                    )
                }
            }
        } else {
            val bubbleBg = if (message.isError) MaterialTheme.colorScheme.errorContainer else PureCardSurface
            val bubbleBorder = if (message.isError) {
                TerracottaError.copy(alpha = 0.35f)
            } else {
                BrassSecondary.copy(alpha = 0.30f)
            }
            Surface(
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                color = bubbleBg,
                border = BorderStroke(1.dp, bubbleBorder),
                shadowElevation = if (message.isError) 0.dp else 1.dp,
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .testTag("athena_chat_assistant_bubble")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AthenaLeafSeal(size = 20.dp)
                            Text(
                                text = assistantName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = if (message.isError) TerracottaError else EmeraldPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val section = if (!message.isError) {
                                AdvisorCommandSection.fromCommandOrStage(message.stageKey)
                            } else {
                                null
                            }
                            if (section != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (section == AdvisorCommandSection.PLAN || section == AdvisorCommandSection.START) {
                                        MintSageContainer.copy(alpha = 0.85f)
                                    } else {
                                        ParchmentGoldContainer.copy(alpha = 0.90f)
                                    },
                                    border = BorderStroke(
                                        0.7.dp,
                                        if (section == AdvisorCommandSection.PLAN || section == AdvisorCommandSection.START) {
                                            EmeraldPrimary.copy(alpha = 0.25f)
                                        } else {
                                            BrassSecondary.copy(alpha = 0.45f)
                                        }
                                    )
                                ) {
                                    Text(
                                        text = section.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = EmeraldPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (!message.isStreaming && !message.isError && message.content.isNotBlank()) {
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(message.content))
                                    copied = true
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (copied) MintSageContainer else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copied) Icons.Default.Check else Icons.Outlined.ContentCopy,
                                        contentDescription = "Скопировать ответ",
                                        tint = if (copied) EmeraldPrimary else MutedSageOnSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    if (copied) {
                                        Text(
                                            text = "Скопировано",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = EmeraldPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (message.isStreaming && message.content.isEmpty()) {
                        StreamingThinkingDots()
                    } else {
                        val displayText = if (message.isStreaming) {
                            "${message.content}▍"
                        } else {
                            message.content
                        }
                        val formatted = remember(displayText, message.isError) {
                            formatAthenaMarkdown(
                                raw = displayText,
                                accentColor = if (message.isError) TerracottaError else EmeraldPrimary
                            )
                        }
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp
                            ),
                            color = if (message.isError) TerracottaError else CharcoalOnBackground.copy(alpha = 0.90f)
                        )
                    }

                    if (!message.isStreaming && !message.isError && message.uiActions.isNotEmpty()) {
                        AthenaMessageUiActions(
                            actions = message.uiActions,
                            onActionClick = onExecuteUiAction
                        )
                    }

                    if (message.isError) {
                        TextButton(
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("athena_chat_retry_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Повторить отправку",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthenaMessageUiActions(
    actions: List<AdvisorUiAction>,
    onActionClick: (AdvisorUiAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("athena_chat_ui_actions_container"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.forEachIndexed { idx, action ->
            val isPrimary = action.primary || (idx == 0 && actions.none { it.primary })
            val icon = when (action.type) {
                AdvisorUiActionType.OPEN_BUDGET_BALANCER -> Icons.Outlined.Tune
                AdvisorUiActionType.OPEN_GOAL_EDIT -> Icons.Outlined.Edit
                AdvisorUiActionType.OPEN_REVIEW_WIZARD -> Icons.Outlined.AutoAwesome
                AdvisorUiActionType.OPEN_TAXES -> Icons.Outlined.ReceiptLong
                AdvisorUiActionType.OPEN_DEPOSITS -> Icons.Outlined.Savings
                AdvisorUiActionType.OPEN_PRODUCTS -> Icons.Outlined.AccountBalance
                AdvisorUiActionType.OPEN_PORTFOLIO -> Icons.Outlined.PieChart
                AdvisorUiActionType.OPEN_BUDGET_CHECKIN -> Icons.Outlined.AccountBalanceWallet
                AdvisorUiActionType.OPEN_CREDITS -> Icons.Outlined.CreditCard
                AdvisorUiActionType.OPEN_PDF_REPORT -> Icons.Outlined.PictureAsPdf
                AdvisorUiActionType.SEND_PROMPT -> Icons.Outlined.AutoAwesome
            }

            Surface(
                onClick = { onActionClick(action) },
                shape = RoundedCornerShape(14.dp),
                color = if (isPrimary) {
                    MintSageContainer.copy(alpha = 0.72f)
                } else {
                    AlabasterBackground.copy(alpha = 0.85f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isPrimary) {
                        EmeraldPrimary.copy(alpha = 0.34f)
                    } else {
                        BrassSecondary.copy(alpha = 0.42f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("athena_chat_action_${action.type.wireType}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPrimary) EmeraldPrimary else ParchmentGoldContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isPrimary) IvoryOnPrimary else EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            ),
                            color = EmeraldPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!action.subtitle.isNullOrBlank()) {
                            Text(
                                text = action.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = MutedSageOnSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = action.label,
                        tint = if (isPrimary) EmeraldPrimary else BrassSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingThinkingDots() {
    val transition = rememberInfiniteTransition(label = "athena_stream_dots")
    val a1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 0), RepeatMode.Reverse),
        label = "d1"
    )
    val a2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 160), RepeatMode.Reverse),
        label = "d2"
    )
    val a3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 320), RepeatMode.Reverse),
        label = "d3"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        listOf(a1, a2, a3).forEach { alphaVal ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(alphaVal)
                    .clip(CircleShape)
                    .background(BrassSecondary)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Анализирует ваш финансовый план...",
            style = MaterialTheme.typography.bodySmall,
            color = MutedSageOnSurfaceVariant
        )
    }
}

@Composable
private fun AthenaChatComposerBar(
    inputText: String,
    isStreaming: Boolean,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        color = AlabasterBackground.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChanged,
                    placeholder = {
                        Text(
                            text = "Спросите Афину о целях, платежах или портфеле...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PureCardSurface,
                        unfocusedContainerColor = PureCardSurface,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = SubtleHairlineOutline,
                        cursorColor = EmeraldPrimary
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (!isStreaming && inputText.isNotBlank()) {
                                onSend()
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("athena_chat_input")
                )

                val canSend = inputText.isNotBlank() && !isStreaming
                Surface(
                    onClick = {
                        if (isStreaming) onStop() else if (canSend) onSend()
                    },
                    shape = CircleShape,
                    color = when {
                        isStreaming -> BrassSecondary
                        canSend -> EmeraldPrimary
                        else -> WarmStoneSurfaceVariant
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(if (isStreaming) "athena_chat_stop_btn" else "athena_chat_send_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isStreaming) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                            contentDescription = if (isStreaming) "Остановить генерацию" else "Отправить сообщение",
                            tint = if (isStreaming || canSend) IvoryOnPrimary else MutedSageOnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun formatAthenaMarkdown(
    raw: String,
    accentColor: Color
): AnnotatedString {
    val lines = raw.lines()
    return buildAnnotatedString {
        lines.forEachIndexed { lineIdx, originalLine ->
            val trimmed = originalLine.trimStart()
            val (isHeading, cleanedLine) = when {
                trimmed.startsWith("### ") -> true to trimmed.removePrefix("### ").trim()
                trimmed.startsWith("## ") -> true to trimmed.removePrefix("## ").trim()
                trimmed.startsWith("# ") -> true to trimmed.removePrefix("# ").trim()
                trimmed.startsWith("- ") -> false to "• ${trimmed.removePrefix("- ")}"
                trimmed.startsWith("* ") -> false to "• ${trimmed.removePrefix("* ")}"
                else -> false to originalLine
            }

            if (isHeading) {
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        fontSize = 15.5.sp
                    )
                ) {
                    appendInlineMarkdown(cleanedLine, accentColor)
                }
            } else {
                appendInlineMarkdown(cleanedLine, accentColor)
            }

            if (lineIdx < lines.lastIndex) {
                append('\n')
            }
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    accentColor: Color
) {
    var i = 0
    while (i < text.length) {
        if (i + 1 < text.length && text[i] == '*' && text[i + 1] == '*') {
            val end = text.indexOf("**", startIndex = i + 2)
            if (end > i + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accentColor)) {
                    append(text.substring(i + 2, end))
                }
                i = end + 2
                continue
            }
        }
        if (text[i] == '_' && (i == 0 || text[i - 1].isWhitespace())) {
            val end = text.indexOf('_', startIndex = i + 1)
            if (end > i + 1 && (end + 1 == text.length || !text[end + 1].isLetterOrDigit())) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = MutedSageOnSurfaceVariant)) {
                    append(text.substring(i + 1, end))
                }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}
