package com.example.ui.dashboard.review

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationSummary
import com.example.ui.dashboard.PortfolioAnalytics
import kotlin.math.roundToInt

/**
 * Finam / Comon autofollow strategy extracted from the fast server HTML report
 * (or structured risk-profile guidance when the HTML has no dedicated autofollow table).
 */
data class ReportHtmlAutofollowStrategy(
    val title: String,
    val yieldText: String?,
    val description: String,
    val categoryTag: String,
    val url: String? = null,
    val isFromReportHtml: Boolean = true
)

/**
 * Normalized target balance across the 3 core asset classes for the client's plan.
 */
data class AssetClassMixBreakdown(
    val bondsPct: Int,
    val equitiesPct: Int,
    val protectivePct: Int,
    val derivedFromPortfolio: Boolean
)

/**
 * Pure-JVM parser for extracting Finam / Comon autofollow strategies from the server HTML report
 * and computing the client's Bonds / Equities / Protective asset-class balance.
 */
object ReportHtmlStrategyParser {

    private val scriptStyleRegex = Regex(
        pattern = "<(script|style)[^>]*>[\\s\\S]*?</\\1>",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val tagRegex = Regex("<[^>]+>")
    private val whitespaceRegex = Regex("\\s+")
    private val yieldRegex = Regex(
        pattern = "([+\\-]?\\d{1,3}(?:[.,]\\d{1,2})?\\s*%(?:\\s*(?:год\\.?|годовых|в\\s*год))?)",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val comonAnchorRegex = Regex(
        pattern = "<a[^>]*href\\s*=\\s*[\"']([^\"']*(?:comon\\.ru|finam\\.ru[^\"']*(?:auto|strateg|comon))[^\"']*)[\"'][^>]*>([\\s\\S]*?)</a>",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val tableRowRegex = Regex(
        pattern = "<tr[^>]*>([\\s\\S]*?)</tr>",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val tableCellRegex = Regex(
        pattern = "<t[dh][^>]*>([\\s\\S]*?)</t[dh]>",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val cardBlockRegex = Regex(
        pattern = "<(?:div|article|section|li)[^>]*class\\s*=\\s*[\"'][^\"']*(?:strategy|autofollow|comon|auto-follow|finam-strat)[^\"']*[\"'][^>]*>([\\s\\S]{25,2200}?)</(?:div|article|section|li)>",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val headingRegex = Regex(
        pattern = "<(?:h[1-6]|strong|b)[^>]*>([\\s\\S]*?)</(?:h[1-6]|strong|b)>",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val paragraphRegex = Regex(
        pattern = "<p[^>]*>([\\s\\S]*?)</p>",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val hrefRegex = Regex(
        pattern = "href\\s*=\\s*[\"']([^\"']+)[\"']",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun parseAutofollowStrategies(rawHtml: String): List<ReportHtmlAutofollowStrategy> {
        if (rawHtml.isBlank()) return emptyList()
        val cleanedHtml = scriptStyleRegex.replace(rawHtml, " ")
        val found = linkedMapOf<String, ReportHtmlAutofollowStrategy>()

        // Strategy pass 1: explicit strategy/autofollow/comon cards in the HTML report
        cardBlockRegex.findAll(cleanedHtml).forEach { match ->
            val block = match.groupValues[1]
            extractStrategyFromBlock(block)?.let { strat ->
                val key = strat.title.lowercase()
                if (!found.containsKey(key)) found[key] = strat
            }
        }

        // Strategy pass 2: table rows mentioning autofollow / comon / Finam strategies or inside an autofollow section
        val sectionSlice = sliceAutofollowSection(cleanedHtml) ?: cleanedHtml
        tableRowRegex.findAll(sectionSlice).forEach { rowMatch ->
            val rowHtml = rowMatch.groupValues[1]
            val cells = tableCellRegex.findAll(rowHtml).map { cleanText(it.groupValues[1]) }.toList()
            if (cells.size >= 2) {
                val first = cells[0]
                val joined = cells.joinToString(" ")
                val isHeaderRow = first.lowercase() in setOf(
                    "стратегия", "название", "инструмент", "актив", "портфель", "продукт"
                )
                val looksRelevant = sectionSlice != cleanedHtml ||
                    joined.contains("автослед", ignoreCase = true) ||
                    joined.contains("comon", ignoreCase = true) ||
                    rowHtml.contains("comon.ru", ignoreCase = true) ||
                    joined.contains("финам", ignoreCase = true)
                if (!isHeaderRow && looksRelevant && first.length in 3..90) {
                    val yieldCell = cells.drop(1).firstOrNull { yieldRegex.containsMatchIn(it) }
                    val yieldValue = yieldCell?.let { yieldRegex.find(it)?.groupValues?.get(1)?.trim() }
                    val descParts = cells.drop(1).filter { it.isNotBlank() && it != yieldCell }
                    val desc = descParts.joinToString(" • ").ifBlank {
                        "Стратегия автоследования из вашего персонального отчёта Финам."
                    }
                    val link = hrefRegex.find(rowHtml)?.groupValues?.get(1)
                        ?.takeIf { it.startsWith("http", ignoreCase = true) }
                    val key = first.lowercase()
                    if (!found.containsKey(key) && (yieldValue != null || link != null || descParts.isNotEmpty())) {
                        found[key] = ReportHtmlAutofollowStrategy(
                            title = first,
                            yieldText = yieldValue,
                            description = desc.take(220),
                            categoryTag = inferCategoryTag("$first $desc"),
                            url = link,
                            isFromReportHtml = true
                        )
                    }
                }
            }
        }

        // Strategy pass 3: direct Comon / Finam strategy anchor links with surrounding snippet
        comonAnchorRegex.findAll(cleanedHtml).forEach { match ->
            val url = match.groupValues[1].trim()
            val title = cleanText(match.groupValues[2])
            if (title.length in 3..90 &&
                !title.equals("подробнее", ignoreCase = true) &&
                !title.equals("открыть", ignoreCase = true) &&
                !title.equals("перейти", ignoreCase = true)
            ) {
                val key = title.lowercase()
                if (!found.containsKey(key)) {
                    val windowStart = (match.range.first - 140).coerceAtLeast(0)
                    val windowEnd = (match.range.last + 360).coerceAtMost(cleanedHtml.length)
                    val surrounding = cleanText(cleanedHtml.substring(windowStart, windowEnd))
                    val yieldValue = yieldRegex.find(surrounding)?.groupValues?.get(1)?.trim()
                    val cleanedDesc = surrounding
                        .replace(title, "", ignoreCase = true)
                        .trim(' ', '—', '-', '•', ':', '.', ',')
                        .take(190)
                        .ifBlank { "Готовая стратегия автоследования Финам (Comon) с автоматическим повторением сделок." }
                    found[key] = ReportHtmlAutofollowStrategy(
                        title = title,
                        yieldText = yieldValue,
                        description = cleanedDesc,
                        categoryTag = inferCategoryTag("$title $cleanedDesc"),
                        url = url,
                        isFromReportHtml = true
                    )
                }
            }
        }

        return found.values.take(6)
    }

    private fun extractStrategyFromBlock(blockHtml: String): ReportHtmlAutofollowStrategy? {
        val fullText = cleanText(blockHtml)
        if (fullText.length < 15) return null
        val title = headingRegex.find(blockHtml)?.groupValues?.get(1)?.let(::cleanText)
            ?.takeIf { it.length in 3..90 }
            ?: fullText.split("•", "—", "\n").firstOrNull()?.trim()?.take(75)
            ?: return null
        val yieldValue = yieldRegex.find(fullText)?.groupValues?.get(1)?.trim()
        val description = paragraphRegex.findAll(blockHtml)
            .map { cleanText(it.groupValues[1]) }
            .filter { it.isNotBlank() && !it.equals(title, ignoreCase = true) }
            .joinToString(" ")
            .ifBlank {
                fullText.removePrefix(title).trim(' ', '—', '-', ':', '•')
            }
            .take(220)
            .ifBlank { "Стратегия автоследования из персонального отчёта Финам." }
        val url = hrefRegex.find(blockHtml)?.groupValues?.get(1)
            ?.takeIf { it.startsWith("http", ignoreCase = true) }

        return ReportHtmlAutofollowStrategy(
            title = title,
            yieldText = yieldValue,
            description = description,
            categoryTag = inferCategoryTag("$title $description"),
            url = url,
            isFromReportHtml = true
        )
    }

    private fun sliceAutofollowSection(html: String): String? {
        val keywords = listOf("автоследован", "comon", "стратегии финам", "готовые стратегии")
        val lower = html.lowercase()
        val startIdx = keywords.mapNotNull { kw -> lower.indexOf(kw).takeIf { it >= 0 } }.minOrNull()
            ?: return null
        val endIdx = (startIdx + 12_000).coerceAtMost(html.length)
        return html.substring(startIdx, endIdx)
    }

    private fun inferCategoryTag(text: String): String {
        val lower = text.lowercase()
        return when {
            "облигац" in lower || "купон" in lower || "офз" in lower || "консерват" in lower -> "Облигации"
            "дивиденд" in lower || "акци" in lower || "рост" in lower || "агрессив" in lower -> "Акции"
            "денежн" in lower || "ликвид" in lower || "lqdt" in lower -> "Ликвидность"
            "валют" in lower || "золот" in lower || "замещ" in lower -> "Защита / Валюта"
            else -> "Сбалансированная"
        }
    }

    private fun cleanText(htmlFragment: String): String {
        val noTags = tagRegex.replace(htmlFragment, " ")
        val decoded = noTags
            .replace("&nbsp;", " ")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#8381;", "₽")
        return whitespaceRegex.replace(decoded, " ").trim()
    }

    /**
     * Computes the target Bonds / Equities / Protective split from the consolidated portfolio,
     * falling back to the client's risk profile mix if instrument types are not granular.
     */
    fun computeAssetClassMix(
        summary: CalculationSummary?,
        goals: List<CalculatedGoalResultDto>,
        riskProfileCode: String?
    ): AssetClassMixBreakdown {
        val rows = PortfolioAnalytics.buildConsolidatedPortfolioRows(summary, goals)
        var bondsWeight = 0.0
        var equitiesWeight = 0.0
        var protectiveWeight = 0.0

        rows.forEach { row ->
            val weight = row.initialAmount + row.monthlyAmount * 12.0
            if (weight <= 0.0) return@forEach
            val tag = "${row.name} ${row.productType.orEmpty()}".lowercase()
            when {
                "акци" in tag || "stock" in tag || "equit" in tag || "пиф акц" in tag -> {
                    equitiesWeight += weight
                }
                "облигац" in tag || "bond" in tag || "офз" in tag || "купон" in tag -> {
                    bondsWeight += weight
                }
                "вклад" in tag || "депозит" in tag || "денежн" in tag || "резерв" in tag ||
                    "lqdt" in tag || "sbmm" in tag || "нсж" in tag || "страх" in tag ||
                    "cash" in tag || "deposit" in tag || "money_market" in tag || "life" in tag -> {
                    protectiveWeight += weight
                }
                "пдс" in tag || "pds" in tag -> {
                    bondsWeight += weight * 0.75
                    equitiesWeight += weight * 0.25
                }
                "иис" in tag || "iis" in tag -> {
                    bondsWeight += weight * 0.55
                    equitiesWeight += weight * 0.45
                }
                else -> {
                    bondsWeight += weight * 0.55
                    equitiesWeight += weight * 0.35
                    protectiveWeight += weight * 0.10
                }
            }
        }

        val total = bondsWeight + equitiesWeight + protectiveWeight
        if (total > 0.0) {
            val bonds = ((bondsWeight / total) * 100.0).roundToInt().coerceIn(0, 100)
            val equities = ((equitiesWeight / total) * 100.0).roundToInt().coerceIn(0, 100 - bonds)
            val protective = (100 - bonds - equities).coerceAtLeast(0)
            return AssetClassMixBreakdown(
                bondsPct = bonds,
                equitiesPct = equities,
                protectivePct = protective,
                derivedFromPortfolio = true
            )
        }

        return when (riskProfileCode?.uppercase()) {
            "CONSERVATIVE", "MODERATELY_CONSERVATIVE" -> AssetClassMixBreakdown(
                bondsPct = 65,
                equitiesPct = 15,
                protectivePct = 20,
                derivedFromPortfolio = false
            )
            "AGGRESSIVE", "MODERATELY_AGGRESSIVE" -> AssetClassMixBreakdown(
                bondsPct = 30,
                equitiesPct = 60,
                protectivePct = 10,
                derivedFromPortfolio = false
            )
            else -> AssetClassMixBreakdown(
                bondsPct = 50,
                equitiesPct = 35,
                protectivePct = 15,
                derivedFromPortfolio = false
            )
        }
    }

    /**
     * Curated educational archetypes used only when the HTML report does not contain explicit
     * Finam/Comon strategy rows (marked `isFromReportHtml = false` so the UI labels them honestly).
     */
    fun buildGuidanceArchetypes(riskProfileCode: String?): List<ReportHtmlAutofollowStrategy> {
        val isAggressive = riskProfileCode?.uppercase()?.contains("AGGRESSIVE") == true
        val isConservative = riskProfileCode?.uppercase()?.contains("CONSERVATIVE") == true
        return listOf(
            ReportHtmlAutofollowStrategy(
                title = "Облигационная стратегия (ОФЗ и корп. облигации)",
                yieldText = "Якорь стабильности",
                description = "Сглаживает колебания рынка и формирует регулярный купонный поток — основа для целей 1–5 лет.",
                categoryTag = "Облигации",
                url = "https://www.comon.ru/strategies/",
                isFromReportHtml = false
            ),
            ReportHtmlAutofollowStrategy(
                title = if (isConservative) {
                    "Умеренно-сбалансированная стратегия"
                } else {
                    "Сбалансированная стратегия (Облигации + Акции)"
                },
                yieldText = "Баланс роста и риска",
                description = "Сочетает надёжные купоны с долей крупнейших дивидендных компаний и регулярной ребалансировкой.",
                categoryTag = "Сбалансированная",
                url = "https://www.comon.ru/strategies/",
                isFromReportHtml = false
            ),
            ReportHtmlAutofollowStrategy(
                title = if (isAggressive) {
                    "Стратегия роста и дивидендных акций РФ"
                } else {
                    "Дивидендные акции (долгосрочная доля)"
                },
                yieldText = "Двигатель капитала",
                description = "Подключайте небольшой долей на горизонте от 5 лет, чтобы обгонять инфляцию и усиливать капитал.",
                categoryTag = "Акции",
                url = "https://www.comon.ru/strategies/",
                isFromReportHtml = false
            )
        )
    }
}
