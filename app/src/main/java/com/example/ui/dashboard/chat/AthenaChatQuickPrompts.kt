package com.example.ui.dashboard.chat

import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.util.OnboardingFormatters

object AthenaChatQuickPrompts {

    fun buildPrompts(
        dashboard: ClientDashboardData?,
        isClientRole: Boolean
    ): List<String> {
        val calc = dashboard?.calculation
        val goals = calc?.goals.orEmpty()
        val summary = calc?.summary
        val benefits = PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
        val gapGoal = goals.firstOrNull {
            it.summary?.status.equals("GAP", ignoreCase = true) || ((it.financials?.capitalGap ?: 0.0) > 0.0)
        }

        if (!isClientRole) {
            return buildList {
                add("Подготовь 3 тезиса для презентации плана клиенту")
                if (gapGoal != null && !gapGoal.goalName.isNullOrBlank()) {
                    add("Как закрыть разрыв по цели «${gapGoal.goalName}»?")
                } else {
                    add("Какие риски и слабые места в текущем плане?")
                }
                add("Как снизить ежемесячный платёж без потери целей?")
                if (benefits.total > 0.0) {
                    add("Как объяснить клиенту выгоду по вычетам и ПДС?")
                } else {
                    add("Какие продукты и аргументы предложить на встрече?")
                }
            }
        }

        return buildList {
            if (gapGoal != null && !gapGoal.goalName.isNullOrBlank()) {
                add("Как закрыть разрыв по цели «${gapGoal.goalName}»?")
            }
            add("Как уменьшить ежемесячный платёж?")
            add("Объясни простыми словами мой портфель")
            if (benefits.total > 0.0) {
                add("Как получить вычеты на ${OnboardingFormatters.formatRub(benefits.total)}?")
            }
            add("С чего лучше начать в этом месяце?")
        }.take(4)
    }

    /**
     * Used ONLY in unauthenticated Local Preview Mode (when the user entered without login).
     * Authenticated sessions always communicate directly with the PFP backend AI endpoints.
     */
    fun buildLocalPreviewReply(
        question: String,
        dashboard: ClientDashboardData?,
        isClientRole: Boolean
    ): String {
        val calc = dashboard?.calculation
        val goals = calc?.goals.orEmpty()
        val summary = calc?.summary
        val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
            ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val totalInitial = summary?.consolidatedPortfolio?.totalInitialCapital
            ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
        val totalCapital = summary?.totalCapital
            ?: goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
        val benefits = PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
        val q = question.lowercase()

        val body = when {
            q.contains("платёж") || q.contains("платеж") || q.contains("взнос") || q.contains("пополн") -> buildString {
                appendLine("Сейчас суммарное пополнение по плану составляет **${OnboardingFormatters.formatRub(totalMonthly)}/мес**.")
                appendLine()
                appendLine("Снизить ежемесячную нагрузку можно тремя способами:")
                appendLine("• **Сдвинуть срок** самой крупной цели на 1–3 года — сложный процент снизит платёж заметнее всего.")
                appendLine("• **Направить часть стартового капитала** (${OnboardingFormatters.formatRub(totalInitial)}) в приоритетную долгосрочную цель.")
                appendLine("• **Пересмотреть сумму цели** — нажмите на карточку любой цели на дашборде, чтобы сразу пересчитать план.")
            }

            q.contains("вычет") || q.contains("пдс") || q.contains("налог") || q.contains("господ") -> buildString {
                if (benefits.total > 0.0) {
                    appendLine("По вашему плану расчётный потенциал господдержки и налоговых вычетов составляет **+${OnboardingFormatters.formatRub(benefits.total)}**.")
                    appendLine()
                    if (benefits.pdsCofinancing > 0.0) {
                        appendLine("• **Софинансирование ПДС:** +${OnboardingFormatters.formatRub(benefits.pdsCofinancing)} (действует при регулярных взносах в НПФ).")
                    }
                    if (benefits.totalTaxDeductions > 0.0) {
                        appendLine("• **Налоговые вычеты (ИИС-3 / ПДС / НСЖ):** +${OnboardingFormatters.formatRub(benefits.totalTaxDeductions)} при наличии дохода с НДФЛ.")
                    }
                    appendLine("• Чтобы не потерять льготу за текущий год, важно внести взнос до конца декабря.")
                } else {
                    appendLine("В текущем составе портфеля нет инструментов с налоговыми вычетами или софинансированием ПДС — поэтому в расчёте показана только чистая инвестиционная доходность.")
                }
            }

            q.contains("портфел") || q.contains("инструмент") || q.contains("акци") || q.contains("облигац") -> buildString {
                val instruments = PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary, goals)
                    .ifEmpty { PortfolioAnalytics.buildConsolidatedInitialAllocation(summary, goals) }
                appendLine("**Итоговая структура вашего портфеля** (прогнозный капитал **${OnboardingFormatters.formatRub(totalCapital)}**):")
                appendLine()
                if (instruments.isNotEmpty()) {
                    instruments.take(5).forEach { inst ->
                        val shareText = inst.share?.let { "${it.toInt()}%" }.orEmpty()
                        val yieldText = inst.yield?.let { " (~${OnboardingFormatters.formatPercent(it)})" }.orEmpty()
                        appendLine("• **${inst.name}** — $shareText$yieldText")
                    }
                } else {
                    appendLine("• Портфель диверсифицирован согласно вашему риск-профилю и срокам целей.")
                }
                appendLine()
                appendLine("Портфель разделяет ликвидный резерв (быстрый доступ) и долгосрочный рост капитала.")
            }

            q.contains("тезис") || q.contains("встреч") || q.contains("презент") -> buildString {
                appendLine("**3 ключевых тезиса для встречи с клиентом (${dashboard?.displayName.orEmpty()}):**")
                appendLine()
                appendLine("1. **Прозрачная математика:** старт ${OnboardingFormatters.formatRub(totalInitial)}, ежемесячный взнос **${OnboardingFormatters.formatRub(totalMonthly)}/мес**, прогнозный капитал — **${OnboardingFormatters.formatRub(totalCapital)}**.")
                appendLine("2. **Приоритеты под защитой:** в плане учтено целей — **${goals.size}**, с разделением на ликвидный резерв и долгосрочные накопления.")
                appendLine("3. **Контроль каждые 6 месяцев:** план автоматически отслеживает прогресс и предлагает мягкую ребалансировку без лишнего риска.")
            }

            else -> buildString {
                val prefix = if (isClientRole) "По вашему финансовому плану" else "По плану клиента ${dashboard?.displayName.orEmpty()}"
                appendLine("$prefix сейчас рассчитано **${goals.size} целей** с общим прогнозным капиталом **${OnboardingFormatters.formatRub(totalCapital)}**.")
                appendLine()
                appendLine("• **Стартовый капитал:** ${OnboardingFormatters.formatRub(totalInitial)}")
                appendLine("• **Ежемесячное пополнение:** ${OnboardingFormatters.formatRub(totalMonthly)}/мес")
                if (benefits.total > 0.0) {
                    appendLine("• **Налоговые вычеты и ПДС:** +${OnboardingFormatters.formatRub(benefits.total)}")
                }
                appendLine()
                appendLine("На первом шаге рекомендую запустить ликвидный резерв и настроить автоматический ежемесячный платёж в день получения дохода.")
            }
        }

        return "$body\n\n_Демо-режим: для живого диалога с серверным AI-советником войдите в кабинет._"
    }
}
