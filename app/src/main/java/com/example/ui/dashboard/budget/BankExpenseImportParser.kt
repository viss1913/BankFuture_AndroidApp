package com.example.ui.dashboard.budget

import com.example.util.OnboardingFormatters
import java.nio.charset.Charset
import kotlin.math.abs
import kotlin.math.roundToLong

enum class ExpenseCategoryKey(
    val titleRu: String,
    val shortTitleRu: String,
    val isDiscretionary: Boolean
) {
    HOUSING("Жильё и ЖКХ", "Жильё", false),
    FOOD("Супермаркеты и еда", "Продукты", false),
    DINING("Кафе и рестораны", "Кафе", true),
    TRANSPORT("Транспорт и авто", "Транспорт", false),
    CREDITS("Кредиты и ипотека", "Кредиты", false),
    CHILDREN_HEALTH("Дети, учёба и здоровье", "Семья и здоровье", false),
    LIFESTYLE("Покупки, подписки и отдых", "Покупки и отдых", true),
    OTHER("Прочие расходы", "Прочее", true)
}

data class BudgetCategoryEntry(
    val key: ExpenseCategoryKey,
    val amount: Double = 0.0,
    val amountText: String = ""
)

data class BankImportResult(
    val totalsByCategory: Map<ExpenseCategoryKey, Double>,
    val parsedItemsCount: Int,
    val skippedItemsCount: Int,
    val sourceSummary: String
)

data class BudgetAdvisorSummary(
    val totalSpent: Double,
    val householdIncome: Double,
    val plannedMonthlyContribution: Double,
    val actualFreeCashflow: Double,
    val surplusAfterPlan: Double,
    val discretionaryTotal: Double,
    val discretionarySharePercent: Double,
    val topCategory: Pair<ExpenseCategoryKey, Double>?,
    val headline: String,
    val insights: List<String>
)

object BankExpenseImportParser {

    fun decodeSmartText(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val utf8 = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        val hasCyrillicUtf8 = utf8.any { it in '\u0400'..'\u04FF' }
        val hasReplacement = utf8.contains('\uFFFD')
        if (hasCyrillicUtf8 && !hasReplacement) {
            return utf8
        }
        val cp1251 = runCatching {
            String(bytes, Charset.forName("windows-1251"))
        }.getOrNull()
        if (!cp1251.isNullOrBlank() && cp1251.any { it in '\u0400'..'\u04FF' }) {
            return cp1251.removePrefix("\uFEFF")
        }
        return utf8
    }

    fun parseCsvBytes(bytes: ByteArray): BankImportResult {
        val text = decodeSmartText(bytes)
        return parseCsvText(text)
    }

    fun parseCsvText(rawText: String): BankImportResult {
        val lines = rawText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return BankImportResult(emptyMap(), 0, 0, "Пустой файл")
        }

        val delimiter = detectDelimiter(lines.take(5))
        val headerIdx = findHeaderRowIndex(lines, delimiter)
        val headers = if (headerIdx >= 0) {
            splitCsvLine(lines[headerIdx], delimiter).map { it.trim().lowercase() }
        } else {
            emptyList()
        }

        val amountCol = findColumnIndex(
            headers,
            listOf("сумма платежа", "сумма операции", "сумма списания", "расход", "сумма", "amount", "sum")
        )
        val categoryCol = findColumnIndex(
            headers,
            listOf("категория", "category", "группа")
        )
        val descCol = findColumnIndex(
            headers,
            listOf("описание", "назначение", "мерчант", "получатель", "description", "details", "comment")
        )
        val statusCol = findColumnIndex(
            headers,
            listOf("статус", "status")
        )
        val typeCol = findColumnIndex(
            headers,
            listOf("тип операции", "тип", "вид операции", "type")
        )

        val startRow = if (headerIdx >= 0) headerIdx + 1 else 0
        val parsedRows = mutableListOf<ParsedRow>()
        var skipped = 0

        for (idx in startRow until lines.size) {
            val cols = splitCsvLine(lines[idx], delimiter)
            if (cols.size < 2) {
                skipped++
                continue
            }

            if (statusCol >= 0 && statusCol < cols.size) {
                val st = cols[statusCol].lowercase()
                if (st.contains("failed") || st.contains("отмен") || st.contains("отклон") || st.contains("возврат")) {
                    skipped++
                    continue
                }
            }

            val rawCategory = if (categoryCol >= 0 && categoryCol < cols.size) cols[categoryCol] else cols.getOrElse(0) { "" }
            val rawDesc = if (descCol >= 0 && descCol < cols.size) cols[descCol] else ""
            val rawType = if (typeCol >= 0 && typeCol < cols.size) cols[typeCol] else ""

            val amount = if (amountCol >= 0 && amountCol < cols.size) {
                parseSignedAmount(cols[amountCol])
            } else {
                cols.firstNotNullOfOrNull { parseSignedAmount(it) }
            }

            if (amount == null || abs(amount) < 1.0) {
                skipped++
                continue
            }

            parsedRows += ParsedRow(
                amount = amount,
                category = rawCategory,
                description = rawDesc,
                operationType = rawType
            )
        }

        val hasNegativeValues = parsedRows.any { it.amount < 0.0 }
        val totals = linkedMapOf<ExpenseCategoryKey, Double>()
        var counted = 0

        for (row in parsedRows) {
            val combinedText = "${row.category} ${row.description} ${row.operationType}".lowercase()
            if (isIncomeOrTransfer(combinedText)) {
                skipped++
                continue
            }
            // In bank exports with signed values (e.g. T-Bank, Alfa), expenses are negative
            if (hasNegativeValues && row.amount > 0.0) {
                skipped++
                continue
            }
            val expenseAmount = abs(row.amount)
            val mappedCategory = mapToCategory(row.category, row.description)
            totals[mappedCategory] = (totals[mappedCategory] ?: 0.0) + expenseAmount
            counted++
        }

        val roundedTotals = totals.mapValues { (_, v) -> v.roundToLong().toDouble() }
        val summaryText = if (counted > 0) {
            "Выписка CSV • распознано операций: $counted"
        } else {
            "Не найдено расходных операций в файле"
        }

        return BankImportResult(
            totalsByCategory = roundedTotals,
            parsedItemsCount = counted,
            skippedItemsCount = skipped,
            sourceSummary = summaryText
        )
    }

    fun parsePastedSummaryText(rawText: String): BankImportResult {
        val lines = rawText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val totals = linkedMapOf<ExpenseCategoryKey, Double>()
        var counted = 0
        var skipped = 0

        val amountRegex = Regex("""[-+]?\d[\d\s\u00A0.,]{0,14}(?=\s*(?:₽|руб|р\.?|rub|$|\s))""", RegexOption.IGNORE_CASE)

        for (line in lines) {
            val lower = line.lowercase()
            if (lower.startsWith("итого") || lower.startsWith("всего") || isIncomeOrTransfer(lower)) {
                skipped++
                continue
            }
            val matches = amountRegex.findAll(line).toList()
            val candidateMatch = matches.lastOrNull { m ->
                val v = parseSignedAmount(m.value)
                v != null && abs(v) >= 10.0
            }
            if (candidateMatch == null) {
                skipped++
                continue
            }
            val value = parseSignedAmount(candidateMatch.value)?.let { abs(it) } ?: continue
            val labelPart = line.removeRange(candidateMatch.range)
                .replace(Regex("""[₽—–\-:•]"""), " ")
                .replace(Regex("""\b(руб\.?|р\.?|rub)\b""", RegexOption.IGNORE_CASE), " ")
                .trim()

            val mapped = mapToCategory(labelPart, line)
            totals[mapped] = (totals[mapped] ?: 0.0) + value
            counted++
        }

        val roundedTotals = totals.mapValues { (_, v) -> v.roundToLong().toDouble() }
        val summaryText = if (counted > 0) {
            "Импорт из текста • строк распознано: $counted"
        } else {
            "Не удалось найти пары «категория — сумма»"
        }

        return BankImportResult(
            totalsByCategory = roundedTotals,
            parsedItemsCount = counted,
            skippedItemsCount = skipped,
            sourceSummary = summaryText
        )
    }

    fun mapToCategory(rawCategory: String, rawDescription: String = ""): ExpenseCategoryKey {
        val text = "$rawCategory $rawDescription".lowercase()
        return when {
            containsAny(
                text,
                "ипотек", "кредит", "займ", "рассрочк", "долг", "loan", "mortgage", "погашен"
            ) -> ExpenseCategoryKey.CREDITS

            containsAny(
                text,
                "жкх", "коммунал", "квартплат", "аренд", "жиль", "недвижим", "дом и ремонт",
                "ремонт", "мебел", "электроэнерг", "газпром межрегион", "rent", "housing", "utilities"
            ) -> ExpenseCategoryKey.HOUSING

            containsAny(
                text,
                "ресторан", "кафе", "кофей", "фастфуд", "доставка еды", "яндекс еда",
                "деливери", "самокат кафе", "бар", "столов", "вкусно и точка", "cofix", "stars coffee",
                "dining", "restaurant", "cafe", "coffee"
            ) -> ExpenseCategoryKey.DINING

            containsAny(
                text,
                "супермаркет", "продукт", "еда", "пятёрочк", "пятерочк", "перекрёсток", "перекресток",
                "магнит", "вкусвилл", "азбука вкуса", "лента", "ашан", "metro", "дикси", "окей",
                "grocery", "groceries", "supermarket", "food"
            ) -> ExpenseCategoryKey.FOOD

            containsAny(
                text,
                "транспорт", "такси", "яндекс go", "метро", "топлив", "азс", "бензин", "парковк",
                "авто", "каршеринг", "жд", "авиа", "ржд", "билеты", "лукойл", "роснефть", "газпромнефть",
                "transport", "taxi", "fuel", "auto"
            ) -> ExpenseCategoryKey.TRANSPORT

            containsAny(
                text,
                "дет", "школ", "сад", "обучен", "образован", "кружк", "репетитор", "алимент",
                "здоров", "аптек", "медицин", "клиник", "врач", "стоматолог", "анализ", "инвитро",
                "health", "pharmacy", "education", "children"
            ) -> ExpenseCategoryKey.CHILDREN_HEALTH

            containsAny(
                text,
                "одежд", "обув", "маркетплейс", "wildberries", "ozon", "яндекс маркет", "подписк",
                "развлечен", "кино", "театр", "спорт", "фитнес", "красот", "салон", "путешеств",
                "отел", "электроник", "техник", "подарк", "хобби", "связь", "интернет",
                "shopping", "entertainment", "subscription", "beauty", "sport"
            ) -> ExpenseCategoryKey.LIFESTYLE

            else -> ExpenseCategoryKey.OTHER
        }
    }

    fun buildAdvisorBudgetReport(
        categories: List<BudgetCategoryEntry>,
        householdIncome: Double,
        plannedMonthlyContribution: Double
    ): BudgetAdvisorSummary {
        val positive = categories.filter { it.amount > 0.0 }
        val totalSpent = positive.sumOf { it.amount }
        val discretionaryTotal = positive.filter { it.key.isDiscretionary }.sumOf { it.amount }
        val discretionaryShare = if (totalSpent > 0.0) (discretionaryTotal / totalSpent) * 100.0 else 0.0
        val topCategory = positive.maxByOrNull { it.amount }?.let { it.key to it.amount }

        val actualFree = (householdIncome - totalSpent).coerceAtLeast(0.0)
        val surplusAfterPlan = householdIncome - totalSpent - plannedMonthlyContribution

        val headline = when {
            totalSpent <= 0.0 -> "Загрузите или введите расходы за прошлый месяц"
            householdIncome <= 0.0 -> "Структура трат собрана — ${OnboardingFormatters.formatRub(totalSpent)} за месяц"
            surplusAfterPlan >= 0.0 -> "Бюджет в плюсе — плановый взнос полностью обеспечен"
            else -> "Расходы съедают часть взноса в финансовый план"
        }

        val insights = buildList {
            if (totalSpent > 0.0 && householdIncome > 0.0) {
                val spendPct = ((totalSpent / householdIncome) * 100.0).roundToLong()
                if (surplusAfterPlan >= 0.0) {
                    add(
                        "Траты составили $spendPct% дохода (${OnboardingFormatters.formatRub(totalSpent)}). После пополнения плана (${OnboardingFormatters.formatRub(plannedMonthlyContribution)}) остаётся буфер ${OnboardingFormatters.formatRub(surplusAfterPlan)}."
                    )
                } else {
                    val gap = abs(surplusAfterPlan)
                    add(
                        "Для комфортного взноса ${OnboardingFormatters.formatRub(plannedMonthlyContribution)}/мес сейчас не хватает ${OnboardingFormatters.formatRub(gap)}. Стоит пересмотреть необязательные категории или срок одной из целей."
                    )
                }
            }
            if (topCategory != null && totalSpent > 0.0) {
                val share = ((topCategory.second / totalSpent) * 100.0).roundToLong()
                add(
                    "Крупнейшая статья расходов — «${topCategory.first.titleRu}»: ${OnboardingFormatters.formatRub(topCategory.second)} ($share% всех трат)."
                )
            }
            if (discretionaryTotal > 0.0 && discretionaryShare >= 22.0) {
                val potentialSave = (discretionaryTotal * 0.15).roundToLong().toDouble()
                add(
                    "Гибкие траты (кафе, покупки, подписки, прочее) заняли ${discretionaryShare.roundToLong()}% бюджета. Оптимизация всего на 15% высвободит ~${OnboardingFormatters.formatRub(potentialSave)}/мес в капитал."
                )
            }
        }

        return BudgetAdvisorSummary(
            totalSpent = totalSpent,
            householdIncome = householdIncome,
            plannedMonthlyContribution = plannedMonthlyContribution,
            actualFreeCashflow = actualFree,
            surplusAfterPlan = surplusAfterPlan,
            discretionaryTotal = discretionaryTotal,
            discretionarySharePercent = discretionaryShare,
            topCategory = topCategory,
            headline = headline,
            insights = insights
        )
    }

    fun buildAthenaDiscussionPrompt(
        monthLabel: String,
        categories: List<BudgetCategoryEntry>,
        householdIncome: Double,
        plannedMonthlyContribution: Double
    ): String {
        val nonZero = categories.filter { it.amount > 0.0 }.sortedByDescending { it.amount }
        val total = nonZero.sumOf { it.amount }
        return buildString {
            appendLine("Афина, разбери мой фактический бюджет за $monthLabel и дай 3 конкретных совета, как оптимизировать расходы без стресса и спокойно пополнять мой финансовый план.")
            if (householdIncome > 0.0) {
                appendLine("Доход семьи: ${OnboardingFormatters.formatRub(householdIncome)}/мес.")
            }
            appendLine("Фактические траты: ${OnboardingFormatters.formatRub(total)}/мес. Плановое пополнение целей ПФП: ${OnboardingFormatters.formatRub(plannedMonthlyContribution)}/мес.")
            if (nonZero.isNotEmpty()) {
                appendLine("Разбивка расходов по категориям:")
                nonZero.forEach { entry ->
                    val pct = if (total > 0.0) ((entry.amount / total) * 100.0).roundToLong() else 0L
                    appendLine("- ${entry.key.titleRu}: ${OnboardingFormatters.formatRub(entry.amount)} ($pct%)")
                }
            }
        }.trim()
    }

    private data class ParsedRow(
        val amount: Double,
        val category: String,
        val description: String,
        val operationType: String
    )

    private fun detectDelimiter(sampleLines: List<String>): Char {
        val joined = sampleLines.joinToString("\n")
        val semi = joined.count { it == ';' }
        val comma = joined.count { it == ',' }
        val tab = joined.count { it == '\t' }
        return when {
            semi >= comma && semi >= tab && semi > 0 -> ';'
            tab >= comma && tab > 0 -> '\t'
            else -> ','
        }
    }

    private fun findHeaderRowIndex(lines: List<String>, delimiter: Char): Int {
        for (i in 0 until minOf(lines.size, 6)) {
            val lower = lines[i].lowercase()
            if (containsAny(lower, "сумма", "категория", "описание", "дата операции", "amount", "category")) {
                if (splitCsvLine(lines[i], delimiter).size >= 2) {
                    return i
                }
            }
        }
        return -1
    }

    private fun findColumnIndex(headers: List<String>, keywords: List<String>): Int {
        if (headers.isEmpty()) return -1
        for (kw in keywords) {
            val exact = headers.indexOfFirst { it == kw }
            if (exact >= 0) return exact
        }
        for (kw in keywords) {
            val partial = headers.indexOfFirst { it.contains(kw) }
            if (partial >= 0) return partial
        }
        return -1
    }

    internal fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result += current.toString().trim()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result += current.toString().trim()
        return result
    }

    internal fun parseSignedAmount(raw: String): Double? {
        val cleaned = raw
            .replace("\u00A0", "")
            .replace(" ", "")
            .replace("₽", "")
            .replace("RUB", "", ignoreCase = true)
            .replace("руб.", "", ignoreCase = true)
            .replace("руб", "", ignoreCase = true)
            .replace("−", "-")
            .trim()
        if (cleaned.isEmpty()) return null

        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> {
                if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                    cleaned.replace(".", "").replace(',', '.')
                } else {
                    cleaned.replace(",", "")
                }
            }
            cleaned.contains(',') -> {
                val afterComma = cleaned.substringAfterLast(',')
                if (afterComma.length <= 2) cleaned.replace(',', '.') else cleaned.replace(",", "")
            }
            else -> cleaned
        }
        return normalized.toDoubleOrNull()
    }

    private fun isIncomeOrTransfer(lower: String): Boolean {
        return containsAny(
            lower,
            "пополнение", "зарплата", "кэшбэк", "кешбэк", "cashback",
            "перевод между счетами", "перевод себе", "проценты на остаток", "входящий перевод",
            "возврат средств", "дивиденд"
        )
    }

    private fun containsAny(text: String, vararg tokens: String): Boolean {
        return tokens.any { text.contains(it) }
    }
}
