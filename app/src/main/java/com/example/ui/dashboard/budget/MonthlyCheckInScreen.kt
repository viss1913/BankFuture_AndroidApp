package com.example.ui.dashboard.budget

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.MonthlyCheckInNotifier
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.theme.ObsidianPalette
import com.example.ui.theme.QuestionnaireStageCanvas
import com.example.ui.theme.QuestionnaireStyleTokens
import com.example.ui.theme.QuestionnaireVisualStyle
import com.example.util.OnboardingFormatters

data class MonthlyCheckInCallbacks(
    val onOpenCheckIn: (MonthlyCheckInStep) -> Unit,
    val onCloseCheckIn: () -> Unit,
    val onSelectStep: (MonthlyCheckInStep) -> Unit,
    val onImportScreenshotUri: (Uri) -> Unit,
    val onImportCsvUri: (Uri) -> Unit,
    val onPastedTextChanged: (String) -> Unit,
    val onImportPastedText: () -> Unit,
    val onUpdateCategoryAmount: (ExpenseCategoryKey, String) -> Unit,
    val onPrefillFromProfile: () -> Unit,
    val onClearCategories: () -> Unit,
    val onToggleReplenishment: (String) -> Unit,
    val onMarkAllReplenishmentsDone: () -> Unit,
    val onUpdateReminder: (Boolean, Int) -> Unit,
    val onSendTestNotification: () -> Unit,
    val onDiscussBudgetWithAthena: () -> Unit,
    val onOpenProductsTab: () -> Unit
)

@Composable
fun MonthlyCheckInScreen(
    state: MonthlyCheckInUiState,
    callbacks: MonthlyCheckInCallbacks,
    onOpenDrawer: (() -> Unit)? = null,
    onOpenAthenaChat: (() -> Unit)? = null,
    isEmbeddedTab: Boolean = false
) {
    if (!isEmbeddedTab) {
        BackHandler(onBack = callbacks.onCloseCheckIn)
    }

    val context = LocalContext.current
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        if (granted) {
            action?.invoke()
        } else {
            callbacks.onSendTestNotification()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            callbacks.onImportScreenshotUri(uri)
        }
    }

    val anyFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            callbacks.onImportCsvUri(uri)
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !MonthlyCheckInNotifier.hasNotificationPermission(context)
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val stageTokens = remember { QuestionnaireStyleTokens.forStyle(QuestionnaireVisualStyle.OBSIDIAN_GOLD) }

    QuestionnaireStageCanvas(tokens = stageTokens, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Header + 3-step segmented pill
            Surface(
                color = ObsidianPalette.BarSurface,
                border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isEmbeddedTab) {
                                Surface(
                                    onClick = { onOpenDrawer?.invoke() ?: callbacks.onCloseCheckIn() },
                                    shape = CircleShape,
                                    color = ObsidianPalette.CardSurfaceElevated,
                                    border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag(
                                            if (onOpenDrawer != null) "monthly_checkin_menu_btn"
                                            else "monthly_checkin_back_btn"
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
                                            tint = ObsidianPalette.Gold,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "СЕМЕЙНЫЙ БЮДЖЕТ • ${state.currentMonthLabel.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.85.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = ObsidianPalette.Gold
                                )
                                Text(
                                    text = "Траты, советы и пополнения",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ObsidianPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        MonthlyCheckInStepSwitcher(
                            selected = state.activeStep,
                            onSelect = callbacks.onSelectStep
                        )
                    }
                }
            }

            // Content Body
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (isEmbeddedTab) Modifier else Modifier.navigationBarsPadding()),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    ) {
                        when (state.activeStep) {
                            MonthlyCheckInStep.IMPORT_EXPENSES -> ImportExpensesStepContent(
                                state = state,
                                onPickScreenshot = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onPickAnyFile = {
                                    anyFilePickerLauncher.launch(arrayOf("*/*"))
                                },
                                callbacks = callbacks
                            )

                            MonthlyCheckInStep.BUDGET_REVIEW -> BudgetReviewStepContent(
                                state = state,
                                callbacks = callbacks
                            )

                            MonthlyCheckInStep.REPLENISHMENTS -> ReplenishmentsAndReminderStepContent(
                                state = state,
                                callbacks = callbacks,
                                onToggleReminder = { enabled ->
                                    if (enabled) {
                                        runWithNotificationPermission {
                                            callbacks.onUpdateReminder(true, state.reminderDayOfMonth)
                                        }
                                    } else {
                                        callbacks.onUpdateReminder(false, state.reminderDayOfMonth)
                                    }
                                },
                                onSelectDay = { day ->
                                    runWithNotificationPermission {
                                        callbacks.onUpdateReminder(true, day)
                                    }
                                },
                                onSendTest = {
                                    runWithNotificationPermission {
                                        callbacks.onSendTestNotification()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyCheckInStepSwitcher(
    selected: MonthlyCheckInStep,
    onSelect: (MonthlyCheckInStep) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ObsidianPalette.InsetSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            MonthlyCheckInStep.entries.forEach { step ->
                val isSelected = step == selected
                Surface(
                    onClick = { onSelect(step) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) ObsidianPalette.CardSurfaceElevated else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, ObsidianPalette.BorderGold) else null,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("monthly_checkin_step_${step.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) ObsidianPalette.Gold else ObsidianPalette.TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportExpensesStepContent(
    state: MonthlyCheckInUiState,
    onPickScreenshot: () -> Unit,
    onPickAnyFile: () -> Unit,
    callbacks: MonthlyCheckInCallbacks
) {
    val clipboard = LocalClipboardManager.current
    var showPastePanel by remember { mutableStateOf(false) }
    val thousandMask = remember { ThousandSeparatorVisualTransformation() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        InlineFeedbackBanner(message = state.importErrorMessage)

        state.importSuccessMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianPalette.EmeraldSoft,
                border = BorderStroke(1.dp, ObsidianPalette.BorderEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = ObsidianPalette.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianPalette.TextPrimary
                    )
                }
            }
        }

        // Bank Statement & Screenshot Import Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ЗАГРУЗКА ИЗ МОБИЛЬНОГО БАНКА",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.85.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ObsidianPalette.Gold
                )
                Text(
                    text = "Траты за ${state.previousMonthLabel.lowercase()}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )
                Text(
                    text = "Загрузите скриншот категорий расходов из Т-Банка, Сбера, Альфы, ВТБ или любой файл (фото, PDF, CSV) — Афина разнесёт траты по категориям.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = ObsidianPalette.TextSecondary
                )

                Button(
                    onClick = onPickScreenshot,
                    enabled = !state.isImportingFile,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianPalette.Gold,
                        contentColor = ObsidianPalette.GoldInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("monthly_checkin_pick_screenshot_btn")
                ) {
                    if (state.isImportingFile) {
                        CircularProgressIndicator(
                            color = ObsidianPalette.GoldInk,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(state.importingStatusLabel ?: "Распознаём расходы...")
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Загрузить скриншот из банка", fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = onPickAnyFile,
                    enabled = !state.isImportingFile,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianPalette.Gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("monthly_checkin_pick_csv_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Выбрать любой файл (фото, PDF, CSV)",
                        color = ObsidianPalette.Gold
                    )
                }

                OutlinedButton(
                    onClick = { showPastePanel = !showPastePanel },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianPalette.TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("monthly_checkin_toggle_paste_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = null,
                        tint = ObsidianPalette.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (showPastePanel) "Скрыть вставку текста" else "Вставить итоги из приложения банка",
                        color = ObsidianPalette.TextPrimary
                    )
                }

                AnimatedVisibility(visible = showPastePanel) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.pastedTextInput,
                            onValueChange = callbacks.onPastedTextChanged,
                            label = { Text("Категории и суммы за месяц") },
                            placeholder = {
                                Text("Супермаркеты 38 400\nКафе и рестораны 14 500\nЖКХ 11 200")
                            },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ObsidianPalette.Gold,
                                unfocusedBorderColor = ObsidianPalette.BorderSubtle,
                                focusedContainerColor = ObsidianPalette.InsetSurface,
                                unfocusedContainerColor = ObsidianPalette.InsetSurface,
                                focusedTextColor = ObsidianPalette.TextPrimary,
                                unfocusedTextColor = ObsidianPalette.TextPrimary,
                                focusedLabelColor = ObsidianPalette.Gold,
                                unfocusedLabelColor = ObsidianPalette.TextMuted,
                                focusedPlaceholderColor = ObsidianPalette.TextMuted,
                                unfocusedPlaceholderColor = ObsidianPalette.TextMuted,
                                cursorColor = ObsidianPalette.Gold
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("monthly_checkin_paste_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clipText = clipboard.getText()?.text.orEmpty()
                                    if (clipText.isNotBlank()) {
                                        callbacks.onPastedTextChanged(clipText)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text("Из буфера", color = ObsidianPalette.TextPrimary)
                            }
                            Button(
                                onClick = callbacks.onImportPastedText,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ObsidianPalette.Gold,
                                    contentColor = ObsidianPalette.GoldInk
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("monthly_checkin_parse_paste_btn")
                            ) {
                                Text("Распознать", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Editable 8-Category Quick Entry Card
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Итоги по категориям",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.TextPrimary
                        )
                        state.importSourceLabel?.let { src ->
                            Text(
                                text = src,
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianPalette.Gold
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = callbacks.onPrefillFromProfile) {
                            Text("Из ПФП", color = ObsidianPalette.Gold)
                        }
                        if (state.hasLoggedExpenses) {
                            TextButton(onClick = callbacks.onClearCategories) {
                                Text("Сброс", color = ObsidianPalette.TextMuted)
                            }
                        }
                    }
                }

                state.categories.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(expenseCategoryColor(entry.key))
                        )
                        Text(
                            text = entry.key.titleRu,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ObsidianPalette.TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        OutlinedTextField(
                            value = entry.amountText,
                            onValueChange = { callbacks.onUpdateCategoryAmount(entry.key, it) },
                            placeholder = { Text("0", color = ObsidianPalette.TextMuted) },
                            suffix = { Text("₽", color = ObsidianPalette.TextMuted) },
                            singleLine = true,
                            visualTransformation = thousandMask,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ObsidianPalette.Gold,
                                unfocusedBorderColor = ObsidianPalette.BorderSubtle,
                                focusedContainerColor = ObsidianPalette.InsetSurface,
                                unfocusedContainerColor = ObsidianPalette.InsetSurface,
                                focusedTextColor = ObsidianPalette.TextPrimary,
                                unfocusedTextColor = ObsidianPalette.TextPrimary,
                                cursorColor = ObsidianPalette.Gold
                            ),
                            modifier = Modifier
                                .width(138.dp)
                                .testTag("monthly_checkin_cat_${entry.key.name.lowercase()}")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianPalette.InsetSurface,
                    border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Итого расходы за месяц",
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianPalette.TextSecondary
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(state.totalSpent),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianPalette.Gold
                        )
                    }
                }
            }
        }

        Button(
            onClick = { callbacks.onSelectStep(MonthlyCheckInStep.BUDGET_REVIEW) },
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianPalette.Gold,
                contentColor = ObsidianPalette.GoldInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("monthly_checkin_to_review_btn")
        ) {
            Text("Разобрать бюджет и диаграмму", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun BudgetReviewStepContent(
    state: MonthlyCheckInUiState,
    callbacks: MonthlyCheckInCallbacks
) {
    val summary = state.advisorSummary

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BudgetExpenseDonutChart(categories = state.categories)

        CashflowAllocationStripCard(summary = summary)

        // Advisor Conclusions & Athena Handoff
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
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
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "ВЫВОД КОНСУЛЬТАНТА",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.85.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ObsidianPalette.Gold
                    )
                }

                Text(
                    text = summary.headline,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.TextPrimary
                )

                summary.insights.forEach { insight ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianPalette.InsetSurface,
                        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = insight,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = ObsidianPalette.TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Button(
                    onClick = callbacks.onDiscussBudgetWithAthena,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianPalette.Gold,
                        contentColor = ObsidianPalette.GoldInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("monthly_checkin_discuss_athena_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Обсудить этот бюджет с Афиной", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { callbacks.onSelectStep(MonthlyCheckInStep.REPLENISHMENTS) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianPalette.Gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("monthly_checkin_to_replenishments_btn")
                ) {
                    Text("К списку пополнений на месяц", color = ObsidianPalette.Gold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = ObsidianPalette.Gold,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReplenishmentsAndReminderStepContent(
    state: MonthlyCheckInUiState,
    callbacks: MonthlyCheckInCallbacks,
    onToggleReminder: (Boolean) -> Unit,
    onSelectDay: (Int) -> Unit,
    onSendTest: () -> Unit
) {
    val totalCount = state.replenishmentItems.size
    val doneCount = state.completedReplenishmentsCount
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Monthly Replenishment Progress Hero Card
        val heroGradient = Brush.linearGradient(
            colors = listOf(Color(0xFF17202E), Color(0xFF111722), Color(0xFF1B2331))
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(heroGradient)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ПОПОЛНЕНИЯ • ${state.currentMonthLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.85.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ObsidianPalette.Gold
                    )
                    if (state.completedMonthsCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ObsidianPalette.GoldSoft
                        ) {
                            Text(
                                text = "Месяцев по плану: ${state.completedMonthsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianPalette.Gold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "${OnboardingFormatters.formatRub(state.completedReplenishmentsAmount)} из ${OnboardingFormatters.formatRub(state.totalReplenishmentsAmount)}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = ObsidianPalette.TextPrimary
                )

                LinearProgressIndicator(
                    progress = { progress },
                    color = ObsidianPalette.Gold,
                    trackColor = ObsidianPalette.InsetSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Text(
                    text = if (totalCount > 0 && doneCount == totalCount) {
                        "Отлично! Все плановые пополнения за этот месяц выполнены."
                    } else {
                        "Отмечайте инструменты по мере пополнения, чтобы план шёл точно по графику."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianPalette.TextSecondary
                )
            }
        }

        // Replenishment Checklist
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Куда направить взносы",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary
                    )
                    if (totalCount > 0 && doneCount < totalCount) {
                        TextButton(onClick = callbacks.onMarkAllReplenishmentsDone) {
                            Text("Отметить все", color = ObsidianPalette.Gold)
                        }
                    }
                }

                if (state.replenishmentItems.isEmpty()) {
                    Text(
                        text = "В текущем плане пока не заданы регулярные ежемесячные пополнения.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianPalette.TextSecondary
                    )
                } else {
                    state.replenishmentItems.forEachIndexed { idx, item ->
                        Surface(
                            onClick = { callbacks.onToggleReplenishment(item.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (item.isCompleted) ObsidianPalette.EmeraldSoft else ObsidianPalette.InsetSurface,
                            border = BorderStroke(
                                1.dp,
                                if (item.isCompleted) ObsidianPalette.BorderEmerald else ObsidianPalette.BorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("monthly_checkin_replenish_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (item.isCompleted) ObsidianPalette.Emerald else ObsidianPalette.CardSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Выполнено",
                                            tint = ObsidianPalette.GoldInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Transparent,
                                            border = BorderStroke(1.5.dp, ObsidianPalette.BorderGoldStrong),
                                            modifier = Modifier.size(26.dp)
                                        ) {}
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = ObsidianPalette.TextPrimary,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianPalette.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = OnboardingFormatters.formatRub(item.amount),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (item.isCompleted) ObsidianPalette.Emerald else ObsidianPalette.Gold
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = callbacks.onOpenProductsTab,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianPalette.Gold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("monthly_checkin_open_products_btn")
                    ) {
                        Text("Открыть счета и партнёрские продукты", color = ObsidianPalette.Gold)
                    }
                }
            }
        }

        // Monthly Start Reminder Notification Settings Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurface,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("monthly_checkin_reminder_card")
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
                        color = ObsidianPalette.GoldSoft
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = ObsidianPalette.Gold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Напоминание в начале месяца",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.TextPrimary
                        )
                        Text(
                            text = "Напомним обсудить траты с Афиной и пополнить цели",
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianPalette.TextSecondary
                        )
                    }
                    Switch(
                        checked = state.reminderEnabled,
                        onCheckedChange = onToggleReminder,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianPalette.GoldInk,
                            checkedTrackColor = ObsidianPalette.Gold,
                            uncheckedThumbColor = ObsidianPalette.TextMuted,
                            uncheckedTrackColor = ObsidianPalette.InsetSurface,
                            uncheckedBorderColor = ObsidianPalette.BorderSubtle
                        ),
                        modifier = Modifier.testTag("monthly_checkin_reminder_switch")
                    )
                }

                if (state.reminderEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ДЕНЬ НАПОМИНАНИЯ (В ${state.reminderHourOfDay}:00)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = ObsidianPalette.TextMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 2, 5, 10, 15).forEach { day ->
                                val selected = state.reminderDayOfMonth == day
                                Surface(
                                    onClick = { onSelectDay(day) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) ObsidianPalette.Gold else ObsidianPalette.InsetSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) ObsidianPalette.Gold else ObsidianPalette.BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("monthly_checkin_day_$day")
                                ) {
                                    Text(
                                        text = "$day-е число",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = if (selected) ObsidianPalette.GoldInk else ObsidianPalette.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onSendTest,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ObsidianPalette.TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("monthly_checkin_test_notification_btn")
                ) {
                    Text("Проверить уведомление сейчас", color = ObsidianPalette.TextPrimary)
                }

                state.reminderStatusMessage?.let { statusMsg ->
                    Text(
                        text = statusMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianPalette.Gold,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }
    }
}
