package com.example

import com.example.ui.dashboard.budget.BankExpenseImportParser
import com.example.ui.dashboard.budget.BudgetCategoryEntry
import com.example.ui.dashboard.budget.ExpenseCategoryKey
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BankExpenseImportParserTest {

    @Test
    fun parseCsvText_tBankFormat_skipsTransfersIncomeAndFailedAndMapsCategories() {
        val csv = """
            "Дата операции";"Статус";"Сумма платежа";"Категория";"Описание"
            "2026-10-02";"OK";"-12 450,00";"Супермаркеты";"ВкусВилл"
            "2026-10-03";"OK";"-3 200,00";"Рестораны";"Кофемания"
            "2026-10-05";"OK";"+250 000,00";"Зарплата";"Поступление зарплаты"
            "2026-10-06";"FAILED";"-15 000,00";"Одежда";"Отклонённый платёж"
            "2026-10-10";"OK";"-11 500,00";"ЖКХ";"Мосэнергосбыт"
            "2026-10-12";"OK";"-20 000,00";"Переводы";"Перевод между счетами"
        """.trimIndent()

        val result = BankExpenseImportParser.parseCsvText(csv)
        assertEquals(3, result.parsedItemsCount)
        assertEquals(12_450.0, result.totalsByCategory[ExpenseCategoryKey.FOOD] ?: 0.0, 0.01)
        assertEquals(3_200.0, result.totalsByCategory[ExpenseCategoryKey.DINING] ?: 0.0, 0.01)
        assertEquals(11_500.0, result.totalsByCategory[ExpenseCategoryKey.HOUSING] ?: 0.0, 0.01)
    }

    @Test
    fun parseCsvBytes_windows1251_decodesRussianCategoriesProperly() {
        val csv = "Дата;Категория;Сумма;Описание\n01.10.2026;Такси;-2400;Яндекс Go\n02.10.2026;Аптеки;-1850;Аптека 36.6"
        val cp1251Bytes = csv.toByteArray(Charset.forName("windows-1251"))

        val result = BankExpenseImportParser.parseCsvBytes(cp1251Bytes)
        assertEquals(2, result.parsedItemsCount)
        assertEquals(2_400.0, result.totalsByCategory[ExpenseCategoryKey.TRANSPORT] ?: 0.0, 0.01)
        assertEquals(1_850.0, result.totalsByCategory[ExpenseCategoryKey.CHILDREN_HEALTH] ?: 0.0, 0.01)
    }

    @Test
    fun parsePastedSummaryText_extractsCategoriesAndSkipsTotals() {
        val pasted = """
            Супермаркеты — 38 400 ₽
            Кафе и рестораны: 14500 руб
            Ипотека 65 000
            Итого: 117 900 ₽
        """.trimIndent()

        val result = BankExpenseImportParser.parsePastedSummaryText(pasted)
        assertEquals(3, result.parsedItemsCount)
        assertEquals(38_400.0, result.totalsByCategory[ExpenseCategoryKey.FOOD] ?: 0.0, 0.01)
        assertEquals(14_500.0, result.totalsByCategory[ExpenseCategoryKey.DINING] ?: 0.0, 0.01)
        assertEquals(65_000.0, result.totalsByCategory[ExpenseCategoryKey.CREDITS] ?: 0.0, 0.01)
    }

    @Test
    fun buildAdvisorBudgetReport_detectsSurplusDiscretionaryShareAndPrompt() {
        val entries = listOf(
            BudgetCategoryEntry(ExpenseCategoryKey.HOUSING, 40_000.0, "40000"),
            BudgetCategoryEntry(ExpenseCategoryKey.FOOD, 30_000.0, "30000"),
            BudgetCategoryEntry(ExpenseCategoryKey.DINING, 20_000.0, "20000"),
            BudgetCategoryEntry(ExpenseCategoryKey.LIFESTYLE, 20_000.0, "20000")
        )
        val report = BankExpenseImportParser.buildAdvisorBudgetReport(
            categories = entries,
            householdIncome = 200_000.0,
            plannedMonthlyContribution = 50_000.0
        )

        assertEquals(110_000.0, report.totalSpent, 0.01)
        assertEquals(90_000.0, report.actualFreeCashflow, 0.01)
        assertEquals(40_000.0, report.surplusAfterPlan, 0.01)
        assertEquals(ExpenseCategoryKey.HOUSING, report.topCategory?.first)
        assertTrue(report.discretionarySharePercent > 35.0)
        assertTrue(report.insights.size >= 2)

        val prompt = BankExpenseImportParser.buildAthenaDiscussionPrompt(
            monthLabel = "Октябрь 2026",
            categories = entries,
            householdIncome = 200_000.0,
            plannedMonthlyContribution = 50_000.0
        )
        assertTrue(prompt.contains("Октябрь 2026"))
        assertTrue(prompt.contains("Жильё и ЖКХ"))
        assertTrue(prompt.contains("Кафе и рестораны"))
    }
}
