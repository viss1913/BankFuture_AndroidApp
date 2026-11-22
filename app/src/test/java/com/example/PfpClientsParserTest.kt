package com.example

import com.example.data.repository.PfpRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PfpClientsParserTest {

    @Test
    fun parseClientsListJson_handlesEmptyDataAndNullPaginationTotalPages() {
        val raw = """
            {
              "data": [],
              "pagination": {
                "total": 0,
                "page": 1,
                "limit": 50,
                "totalPages": null
              }
            }
        """.trimIndent()

        val parsed = PfpRepository.parseClientsListJson(raw)
        assertTrue(parsed.data.isEmpty())
        assertEquals(0, parsed.pagination?.total)
        assertEquals(0, parsed.pagination?.totalPages)
    }

    @Test
    fun parseClientsListJson_handlesMysqlStringDecimalsTinyIntBooleansAndEmptyGoalsSummary() {
        val raw = """
            {
              "data": [
                {
                  "id": 101,
                  "first_name": "Иван",
                  "last_name": "Петров",
                  "avg_monthly_income": "300000.00",
                  "assets_total": "1500000.50",
                  "liabilities_total": null,
                  "net_worth": "1500000.50",
                  "has_plan": 0,
                  "goals_summary": {},
                  "last_rebalance_at": null
                },
                {
                  "id": 102,
                  "first_name": "Анна",
                  "last_name": "Соколова",
                  "avg_monthly_income": 450000,
                  "has_plan": 1,
                  "goals_summary": {"total_capital": 8400000},
                  "last_rebalance_at": "2026-11-20T12:00:00Z"
                }
              ]
            }
        """.trimIndent()

        val parsed = PfpRepository.parseClientsListJson(raw)
        assertEquals(2, parsed.data.size)

        val noPlanClient = parsed.data[0]
        assertEquals(300000.0, noPlanClient.avgMonthlyIncome ?: 0.0, 0.01)
        assertEquals(1500000.5, noPlanClient.netWorth ?: 0.0, 0.01)
        assertNull(noPlanClient.liabilitiesTotal)
        assertEquals(false, noPlanClient.hasPlan)
        assertFalse(noPlanClient.hasAnyPfp)

        val plannedClient = parsed.data[1]
        assertEquals(true, plannedClient.hasPlan)
        assertTrue(plannedClient.hasAnyPfp)
    }

    @Test
    fun parseClientsListJson_detectsGoalsArrayAsActivePfp() {
        val raw = """
            {
              "data": [
                {
                  "id": 205,
                  "email": "client@example.com",
                  "has_plan": false,
                  "goals_summary": null,
                  "goals": [{"id": 12, "name": "Резерв"}]
                }
              ]
            }
        """.trimIndent()

        val parsed = PfpRepository.parseClientsListJson(raw)
        assertEquals(1, parsed.data.size)
        assertTrue(parsed.data.first().hasAnyPfp)
    }
}
