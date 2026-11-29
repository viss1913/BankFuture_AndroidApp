package com.example.ui.dashboard.budget

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.ClientDashboardData
import com.example.notifications.MonthlyCheckInNotifier
import com.example.ui.dashboard.PortfolioAnalytics
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MonthlyCheckInStep(val title: String) {
    IMPORT_EXPENSES("1. Траты"),
    BUDGET_REVIEW("2. Разбор"),
    REPLENISHMENTS("3. Пополнения")
}

data class MonthlyReplenishmentItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val sharePercent: Double? = null,
    val isCompleted: Boolean = false
)

data class MonthlyCheckInUiState(
    val isOpen: Boolean = false,
    val activeStep: MonthlyCheckInStep = MonthlyCheckInStep.IMPORT_EXPENSES,
    val clientId: Int? = null,
    val clientName: String = "",
    val yearMonth: String = "",
    val currentMonthLabel: String = "",
    val previousMonthLabel: String = "",
    val householdIncome: Double = 0.0,
    val plannedMonthlyTotal: Double = 0.0,
    val categories: List<BudgetCategoryEntry> = defaultEmptyCategories(),
    val importSourceLabel: String? = null,
    val importSuccessMessage: String? = null,
    val importErrorMessage: String? = null,
    val isImportingFile: Boolean = false,
    val importingStatusLabel: String? = null,
    val pastedTextInput: String = "",
    val replenishmentItems: List<MonthlyReplenishmentItem> = emptyList(),
    val completedMonthsCount: Int = 0,
    val reminderEnabled: Boolean = true,
    val reminderDayOfMonth: Int = 2,
    val reminderHourOfDay: Int = 11,
    val reminderStatusMessage: String? = null
) {
    val totalSpent: Double
        get() = categories.sumOf { it.amount }

    val hasLoggedExpenses: Boolean
        get() = totalSpent > 0.0

    val completedReplenishmentsCount: Int
        get() = replenishmentItems.count { it.isCompleted }

    val completedReplenishmentsAmount: Double
        get() = replenishmentItems.filter { it.isCompleted }.sumOf { it.amount }

    val totalReplenishmentsAmount: Double
        get() = replenishmentItems.sumOf { it.amount }.takeIf { it > 0.0 } ?: plannedMonthlyTotal

    val advisorSummary: BudgetAdvisorSummary
        get() = BankExpenseImportParser.buildAdvisorBudgetReport(
            categories = categories,
            householdIncome = householdIncome,
            plannedMonthlyContribution = plannedMonthlyTotal
        )

    companion object {
        fun defaultEmptyCategories(): List<BudgetCategoryEntry> =
            ExpenseCategoryKey.entries.map { BudgetCategoryEntry(key = it, amount = 0.0, amountText = "") }
    }
}

class MonthlyCheckInViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = SessionPreferences(application.applicationContext)
    private val moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    private val _uiState = MutableStateFlow(MonthlyCheckInUiState())
    val uiState: StateFlow<MonthlyCheckInUiState> = _uiState.asStateFlow()

    private var activeDashboard: ClientDashboardData? = null
    private var syncedKey: String? = null

    fun syncDashboardContext(dashboard: ClientDashboardData) {
        activeDashboard = dashboard
        val (yearMonth, currentLabel, previousLabel) = resolveMonthLabels()
        val calc = dashboard.calculation
        val goals = calc?.goals.orEmpty()
        val summary = calc?.summary
        val plannedMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
            ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val householdIncome = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
            .coerceAtLeast(0.0)

        val baseReplenishments = buildReplenishmentItems(dashboard, plannedMonthly)
        val key = "${dashboard.clientId}_${yearMonth}_${goals.size}_${plannedMonthly.roundToLong()}"
        val isNewSync = syncedKey != key
        syncedKey = key

        if (!isNewSync) {
            return
        }

        viewModelScope.launch {
            val savedJson = preferences.getMonthlyCheckInJson(dashboard.clientId, yearMonth)
            val savedSnapshot = parseSavedSnapshot(savedJson)
            val completedMonths = preferences.getCompletedCheckInMonths(dashboard.clientId)
            val reminder = preferences.getMonthlyReminderSettings()

            val mergedCategories = if (savedSnapshot != null && savedSnapshot.categoryAmounts.isNotEmpty()) {
                ExpenseCategoryKey.entries.map { cat ->
                    val amount = savedSnapshot.categoryAmounts[cat.name] ?: 0.0
                    BudgetCategoryEntry(
                        key = cat,
                        amount = amount,
                        amountText = if (amount > 0.0) amount.roundToLong().toString() else ""
                    )
                }
            } else {
                buildProfilePrefilledCategories(dashboard)
            }

            val mergedReplenishments = baseReplenishments.map { item ->
                item.copy(isCompleted = item.id in savedSnapshot?.completedIds.orEmpty())
            }

            val effectiveSource = savedSnapshot?.sourceLabel
                ?: if (mergedCategories.any { it.amount > 0.0 }) "Предзаполнено из профиля ПФП" else null

            _uiState.update { prev ->
                prev.copy(
                    clientId = dashboard.clientId,
                    clientName = dashboard.greetingFirstName ?: dashboard.displayName,
                    yearMonth = yearMonth,
                    currentMonthLabel = currentLabel,
                    previousMonthLabel = previousLabel,
                    householdIncome = householdIncome,
                    plannedMonthlyTotal = plannedMonthly,
                    categories = mergedCategories,
                    importSourceLabel = effectiveSource,
                    replenishmentItems = mergedReplenishments,
                    completedMonthsCount = completedMonths.size,
                    reminderEnabled = reminder.enabled,
                    reminderDayOfMonth = reminder.dayOfMonth,
                    reminderHourOfDay = reminder.hourOfDay
                )
            }
        }
    }

    fun openCheckIn(
        dashboard: ClientDashboardData,
        initialStep: MonthlyCheckInStep = MonthlyCheckInStep.IMPORT_EXPENSES
    ) {
        syncDashboardContext(dashboard)
        _uiState.update {
            it.copy(
                isOpen = true,
                activeStep = initialStep,
                importErrorMessage = null,
                importSuccessMessage = null,
                reminderStatusMessage = null
            )
        }
    }

    fun closeCheckIn() {
        _uiState.update { it.copy(isOpen = false) }
    }

    fun selectStep(step: MonthlyCheckInStep) {
        _uiState.update { it.copy(activeStep = step, importErrorMessage = null) }
    }

    fun onPastedTextChanged(text: String) {
        _uiState.update { it.copy(pastedTextInput = text, importErrorMessage = null) }
    }

    fun importScreenshotFromUri(uri: Uri) {
        viewModelScope.launch {
            val fileName = resolveDisplayName(uri)
            _uiState.update {
                it.copy(
                    isImportingFile = true,
                    importingStatusLabel = "Афина распознаёт скриншот...",
                    importErrorMessage = null,
                    importSuccessMessage = null
                )
            }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ExpenseScreenshotAiParser.parseImageUri(
                        context = getApplication(),
                        uri = uri,
                        displayName = fileName
                    )
                }
            }
            handleImportResult(
                result = result,
                emptyMessage = "На скриншоте не удалось найти суммы расходов. Подойдёт экран «Расходы за месяц» или «Аналитика» в приложении банка.",
                fallbackError = "Не удалось распознать скриншот."
            )
        }
    }

    fun importCsvFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val mimeType = app.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            val fileName = resolveDisplayName(uri)
            val ext = fileName.orEmpty().substringAfterLast('.', "").lowercase(Locale.ROOT)

            val isLikelyImage = mimeType.startsWith("image/") ||
                ext in setOf("png", "jpg", "jpeg", "webp", "heic", "heif", "bmp", "gif")

            _uiState.update {
                it.copy(
                    isImportingFile = true,
                    importingStatusLabel = if (isLikelyImage) {
                        "Афина распознаёт скриншот..."
                    } else {
                        "Обрабатываем выбранный файл..."
                    },
                    importErrorMessage = null,
                    importSuccessMessage = null
                )
            }

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (isLikelyImage) {
                        return@runCatching ExpenseScreenshotAiParser.parseImageUri(
                            context = app,
                            uri = uri,
                            displayName = fileName
                        )
                    }

                    val bytes = app.contentResolver
                        .openInputStream(uri)
                        ?.use { it.readBytes() }
                        ?: error("Не удалось прочитать выбранный файл")

                    // Check magic bytes in case MIME / extension was missing
                    if (looksLikeImageBytes(bytes)) {
                        return@runCatching ExpenseScreenshotAiParser.parseImageUri(
                            context = app,
                            uri = uri,
                            displayName = fileName
                        )
                    }

                    val isPdf = mimeType == "application/pdf" || ext == "pdf" || looksLikePdfBytes(bytes)
                    if (isPdf) {
                        return@runCatching ExpenseScreenshotAiParser.parseDocumentBytes(
                            bytes = bytes,
                            mimeType = "application/pdf",
                            displayName = fileName
                        )
                    }

                    // Fast local CSV/TSV parser first (instant, zero network)
                    val csvParsed = BankExpenseImportParser.parseCsvBytes(bytes)
                    if (csvParsed.parsedItemsCount > 0 && csvParsed.totalsByCategory.isNotEmpty()) {
                        return@runCatching csvParsed
                    }

                    // Fallback to Gemini multimodal/text extraction for non-standard bank exports or any file
                    val textSample = runCatching { bytes.decodeToString() }.getOrDefault("")
                    val looksReadableText = textSample.isNotBlank() &&
                        textSample.count { it == '\uFFFD' } < textSample.length / 10
                    if (looksReadableText) {
                        ExpenseScreenshotAiParser.parseTextFallback(textSample, fileName)
                    } else {
                        ExpenseScreenshotAiParser.parseDocumentBytes(
                            bytes = bytes,
                            mimeType = mimeType.ifBlank { "application/octet-stream" },
                            displayName = fileName
                        )
                    }
                }
            }

            handleImportResult(
                result = result,
                emptyMessage = "В файле не найдено расходных операций. Подойдёт скриншот расходов из мобильного банка, PDF или CSV-выписка — либо введите итоги ниже.",
                fallbackError = "Не удалось обработать выбранный файл."
            )
        }
    }

    private fun handleImportResult(
        result: Result<BankImportResult>,
        emptyMessage: String,
        fallbackError: String
    ) {
        result.fold(
            onSuccess = { imported ->
                if (imported.parsedItemsCount == 0 || imported.totalsByCategory.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isImportingFile = false,
                            importingStatusLabel = null,
                            importErrorMessage = emptyMessage
                        )
                    }
                } else {
                    applyImportedTotals(
                        totals = imported.totalsByCategory,
                        sourceLabel = imported.sourceSummary,
                        successMessage = "${imported.sourceSummary}. Проверьте категории и перейдите к разбору."
                    )
                }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        isImportingFile = false,
                        importingStatusLabel = null,
                        importErrorMessage = err.localizedMessage?.takeIf { msg -> msg.isNotBlank() } ?: fallbackError
                    )
                }
            }
        )
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun looksLikeImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        val isPng = b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47
        val isJpg = b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF
        val isWebp = bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return isPng || isJpg || isWebp
    }

    private fun looksLikePdfBytes(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
    }

    fun importFromPastedText() {
        val raw = _uiState.value.pastedTextInput.trim()
        if (raw.isEmpty()) {
            _uiState.update { it.copy(importErrorMessage = "Вставьте строки с категориями и суммами из мобильного банка") }
            return
        }
        val imported = BankExpenseImportParser.parsePastedSummaryText(raw)
        if (imported.parsedItemsCount == 0 || imported.totalsByCategory.isEmpty()) {
            _uiState.update {
                it.copy(
                    importErrorMessage = "Не удалось распознать суммы. Пример формата: «Супермаркеты 35 000», «Кафе 12 000»."
                )
            }
            return
        }
        applyImportedTotals(
            totals = imported.totalsByCategory,
            sourceLabel = imported.sourceSummary,
            successMessage = "${imported.sourceSummary}. Суммы разнесены по категориям."
        )
        _uiState.update { it.copy(pastedTextInput = "") }
    }

    private fun applyImportedTotals(
        totals: Map<ExpenseCategoryKey, Double>,
        sourceLabel: String,
        successMessage: String
    ) {
        val updated = ExpenseCategoryKey.entries.map { cat ->
            val value = totals[cat] ?: 0.0
            BudgetCategoryEntry(
                key = cat,
                amount = value,
                amountText = if (value > 0.0) value.roundToLong().toString() else ""
            )
        }
        _uiState.update {
            it.copy(
                isImportingFile = false,
                importingStatusLabel = null,
                categories = updated,
                importSourceLabel = sourceLabel,
                importSuccessMessage = successMessage,
                importErrorMessage = null
            )
        }
        persistCurrentState()
    }

    fun updateCategoryAmountText(key: ExpenseCategoryKey, rawInput: String) {
        val digitsOnly = rawInput.filter { it.isDigit() }.take(9)
        val amount = digitsOnly.toDoubleOrNull() ?: 0.0
        _uiState.update { state ->
            state.copy(
                categories = state.categories.map { entry ->
                    if (entry.key == key) {
                        entry.copy(amount = amount, amountText = digitsOnly)
                    } else {
                        entry
                    }
                },
                importSourceLabel = "Скорректировано вручную",
                importErrorMessage = null
            )
        }
        persistCurrentState()
    }

    fun prefillFromClientProfile() {
        val dash = activeDashboard ?: return
        val prefilled = buildProfilePrefilledCategories(dash)
        if (prefilled.all { it.amount <= 0.0 }) {
            _uiState.update {
                it.copy(importErrorMessage = "В анкете клиента пока не заполнены помесячные расходы")
            }
            return
        }
        _uiState.update {
            it.copy(
                categories = prefilled,
                importSourceLabel = "Подставлено из профиля ПФП",
                importSuccessMessage = "Суммы загружены из анкеты клиента — скорректируйте по факту за месяц.",
                importErrorMessage = null
            )
        }
        persistCurrentState()
    }

    fun clearAllCategories() {
        _uiState.update {
            it.copy(
                categories = MonthlyCheckInUiState.defaultEmptyCategories(),
                importSourceLabel = null,
                importSuccessMessage = null,
                importErrorMessage = null
            )
        }
        persistCurrentState()
    }

    fun toggleReplenishmentItem(itemId: String) {
        _uiState.update { state ->
            val updated = state.replenishmentItems.map { item ->
                if (item.id == itemId) item.copy(isCompleted = !item.isCompleted) else item
            }
            state.copy(replenishmentItems = updated)
        }
        persistCurrentState()
    }

    fun markAllReplenishmentsDone() {
        _uiState.update { state ->
            state.copy(
                replenishmentItems = state.replenishmentItems.map { it.copy(isCompleted = true) }
            )
        }
        persistCurrentState()
    }

    fun updateReminderSettings(enabled: Boolean, dayOfMonth: Int) {
        val st = _uiState.value
        val clampedDay = dayOfMonth.coerceIn(1, 28)
        _uiState.update {
            it.copy(
                reminderEnabled = enabled,
                reminderDayOfMonth = clampedDay,
                reminderStatusMessage = if (enabled) {
                    "Напоминание запланировано на $clampedDay-е число каждого месяца в ${st.reminderHourOfDay}:00"
                } else {
                    "Ежемесячное напоминание отключено"
                }
            )
        }
        viewModelScope.launch {
            preferences.saveMonthlyReminderSettings(
                enabled = enabled,
                dayOfMonth = clampedDay,
                hourOfDay = st.reminderHourOfDay
            )
            val app = getApplication<Application>()
            if (enabled) {
                MonthlyCheckInNotifier.scheduleNextMonthlyReminder(
                    context = app,
                    dayOfMonth = clampedDay,
                    hourOfDay = st.reminderHourOfDay,
                    clientName = st.clientName,
                    monthlyPlanAmount = st.plannedMonthlyTotal
                )
            } else {
                MonthlyCheckInNotifier.cancelMonthlyReminder(app)
            }
        }
    }

    fun sendTestNotificationNow() {
        val st = _uiState.value
        val sent = MonthlyCheckInNotifier.showMonthlyCheckInNotification(
            context = getApplication(),
            clientName = st.clientName,
            monthlyPlanAmount = st.plannedMonthlyTotal
        )
        _uiState.update {
            it.copy(
                reminderStatusMessage = if (sent) {
                    "Тестовое уведомление отправлено — проверьте шторку Android"
                } else {
                    "Разрешите уведомления в настройках Android, чтобы получать напоминания в начале месяца"
                }
            )
        }
    }

    fun buildAthenaDiscussionPrompt(): String {
        val st = _uiState.value
        return BankExpenseImportParser.buildAthenaDiscussionPrompt(
            monthLabel = st.previousMonthLabel.ifBlank { "прошлый месяц" },
            categories = st.categories,
            householdIncome = st.householdIncome,
            plannedMonthlyContribution = st.plannedMonthlyTotal
        )
    }

    fun reset() {
        activeDashboard = null
        syncedKey = null
        _uiState.value = MonthlyCheckInUiState()
    }

    private fun persistCurrentState() {
        val st = _uiState.value
        val clientId = st.clientId ?: return
        val ym = st.yearMonth.takeIf { it.isNotBlank() } ?: return

        val payload = mapOf(
            "source" to (st.importSourceLabel ?: ""),
            "categories" to st.categories
                .filter { it.amount > 0.0 }
                .associate { it.key.name to it.amount.roundToLong() },
            "completedIds" to st.replenishmentItems
                .filter { it.isCompleted }
                .map { it.id }
        )
        val json = runCatching { mapAdapter.toJson(payload) }.getOrNull() ?: return

        viewModelScope.launch {
            preferences.saveMonthlyCheckInJson(clientId, ym, json)
            val allDone = st.replenishmentItems.isNotEmpty() && st.replenishmentItems.all { it.isCompleted }
            val existingCompleted = preferences.getCompletedCheckInMonths(clientId).toMutableSet()
            val changed = if (allDone) existingCompleted.add(ym) else existingCompleted.remove(ym)
            if (changed) {
                preferences.saveCompletedCheckInMonths(clientId, existingCompleted)
                _uiState.update { it.copy(completedMonthsCount = existingCompleted.size) }
            }
        }
    }

    private data class SavedCheckInSnapshot(
        val sourceLabel: String?,
        val categoryAmounts: Map<String, Double>,
        val completedIds: Set<String>
    )

    private fun parseSavedSnapshot(rawJson: String?): SavedCheckInSnapshot? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val map = mapAdapter.fromJson(rawJson) ?: return null
            val source = (map["source"] as? String)?.takeIf { it.isNotBlank() }
            val rawCats = map["categories"] as? Map<*, *>
            val catMap = buildMap<String, Double> {
                rawCats?.forEach { (k, v) ->
                    val keyStr = k as? String ?: return@forEach
                    val num = (v as? Number)?.toDouble() ?: return@forEach
                    put(keyStr, num)
                }
            }
            val rawCompleted = map["completedIds"] as? List<*>
            val completedSet = rawCompleted?.mapNotNull { it as? String }?.toSet().orEmpty()
            SavedCheckInSnapshot(
                sourceLabel = source,
                categoryAmounts = catMap,
                completedIds = completedSet
            )
        }.getOrNull()
    }

    private fun buildProfilePrefilledCategories(dashboard: ClientDashboardData): List<BudgetCategoryEntry> {
        val totals = linkedMapOf<ExpenseCategoryKey, Double>()
        dashboard.expenses.forEach { exp ->
            if (exp.amount > 0.0) {
                val mapped = when (exp.category?.uppercase()) {
                    "HOUSING", "MORTGAGE" -> ExpenseCategoryKey.HOUSING
                    "CREDITS", "CREDIT", "LOANS", "LOAN" -> ExpenseCategoryKey.CREDITS
                    "CHILDREN" -> ExpenseCategoryKey.CHILDREN_HEALTH
                    else -> BankExpenseImportParser.mapToCategory(exp.name.orEmpty(), exp.category.orEmpty())
                }
                totals[mapped] = (totals[mapped] ?: 0.0) + exp.amount
            }
        }
        val extraLiabilitiesMonthly = PortfolioAnalytics.extraMonthlyLiabilitiesNotInExpenses(dashboard)
        if (extraLiabilitiesMonthly > 0.0) {
            totals[ExpenseCategoryKey.CREDITS] = (totals[ExpenseCategoryKey.CREDITS] ?: 0.0) + extraLiabilitiesMonthly
        }
        return ExpenseCategoryKey.entries.map { cat ->
            val value = totals[cat]?.roundToLong()?.toDouble() ?: 0.0
            BudgetCategoryEntry(
                key = cat,
                amount = value,
                amountText = if (value > 0.0) value.roundToLong().toString() else ""
            )
        }
    }

    private fun buildReplenishmentItems(
        dashboard: ClientDashboardData,
        plannedMonthly: Double
    ): List<MonthlyReplenishmentItem> {
        val calc = dashboard.calculation
        val goals = calc?.goals.orEmpty()
        val summary = calc?.summary

        val consolidated = PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary, goals)
        if (consolidated.isNotEmpty()) {
            return consolidated.mapIndexedNotNull { idx, inst ->
                val amt = inst.amount?.takeIf { it > 0.0 }
                    ?: inst.share?.takeIf { it > 0.0 && plannedMonthly > 0.0 }?.let { plannedMonthly * it / 100.0 }
                    ?: return@mapIndexedNotNull null
                val rounded = amt.roundToLong().toDouble()
                val title = inst.name.orEmpty().ifBlank { "Инструмент #${idx + 1}" }
                val sub = buildList {
                    inst.share?.takeIf { it > 0.0 }?.let { add("Доля ${it.roundToLong()}%") }
                    inst.yield?.takeIf { it > 0.0 }?.let { add("~${String.format(Locale.US, "%.1f", it)}% годовых") }
                }.joinToString(" • ").ifBlank { "Регулярное пополнение по портфелю" }
                MonthlyReplenishmentItem(
                    id = "inst_${idx}_${title.lowercase().hashCode()}",
                    title = title,
                    subtitle = sub,
                    amount = rounded,
                    sharePercent = inst.share
                )
            }
        }

        return goals.mapIndexedNotNull { idx, goal ->
            val monthly = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
            if (monthly <= 0.0) return@mapIndexedNotNull null
            val name = goal.goalName.orEmpty().ifBlank { "Цель #${idx + 1}" }
            MonthlyReplenishmentItem(
                id = "goal_${goal.goalId ?: idx}_${name.lowercase().hashCode()}",
                title = name,
                subtitle = "Ежемесячный взнос по цели ПФП",
                amount = monthly.roundToLong().toDouble()
            )
        }
    }

    private fun resolveMonthLabels(): Triple<String, String, String> {
        val monthNamesNom = listOf(
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
        )
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val monthIdx = cal.get(Calendar.MONTH)
        val ym = String.format(Locale.US, "%04d-%02d", year, monthIdx + 1)
        val currentLabel = "${monthNamesNom[monthIdx]} $year"

        val prevCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val prevYear = prevCal.get(Calendar.YEAR)
        val prevIdx = prevCal.get(Calendar.MONTH)
        val previousLabel = "${monthNamesNom[prevIdx]} $prevYear"
        return Triple(ym, currentLabel, previousLabel)
    }
}
