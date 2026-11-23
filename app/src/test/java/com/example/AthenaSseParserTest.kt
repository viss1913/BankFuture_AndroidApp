package com.example

import com.example.data.model.AiChatRole
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.data.remote.AthenaSseParser
import com.example.data.remote.SseLineResult
import com.example.ui.dashboard.chat.AthenaChatQuickPrompts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AthenaSseParserTest {

    @Test
    fun parseSseLine_handlesOpenRouterDeltaAndDone() {
        val chunk1 = AthenaSseParser.parseSseLine("""data: {"choices":[{"delta":{"content":"Прив"}}]}""")
        assertEquals(SseLineResult.Delta("Прив"), chunk1)

        val chunk2 = AthenaSseParser.parseSseLine("""data: {"choices":[{"delta":{"content":"ет!"}}]}""")
        assertEquals(SseLineResult.Delta("ет!"), chunk2)

        val done = AthenaSseParser.parseSseLine("data: [DONE]")
        assertEquals(SseLineResult.Done, done)
    }

    @Test
    fun parseSseLine_handlesDirectFieldsErrorsAndComments() {
        assertEquals(SseLineResult.Ignore, AthenaSseParser.parseSseLine(": keep-alive"))
        assertEquals(SseLineResult.Ignore, AthenaSseParser.parseSseLine("event: message"))
        assertEquals(
            SseLineResult.Delta("Тестовый фрагмент"),
            AthenaSseParser.parseSseLine("""data: {"content":"Тестовый фрагмент"}""")
        )
        assertEquals(
            SseLineResult.Error("Превышен лимит запросов"),
            AthenaSseParser.parseSseLine("""data: {"error":{"message":"Превышен лимит запросов"}}""")
        )
    }

    @Test
    fun parseNonStreamingJsonReply_extractsResponseField() {
        val raw = """{"stage":"consulting","response":"Ваш ежемесячный платёж комфортен для бюджета."}"""
        val reply = AthenaSseParser.parseNonStreamingJsonReply(raw)
        assertEquals("Ваш ежемесячный платёж комфортен для бюджета.", reply)
    }

    @Test
    fun parseHistoryJson_mapsUserAndAssistantAndSkipsSystem() {
        val raw = """
            [
              {"id": 1, "role": "system", "content": "hidden"},
              {"id": 2, "stage_key": "consulting", "role": "user", "content": "Сколько откладывать?", "created_at": "2026-11-23T10:00:00Z"},
              {"id": 3, "stage_key": "consulting", "role": "assistant", "content": "Рекомендую 45 000 ₽/мес.", "created_at": "2026-11-23T10:00:05Z"}
            ]
        """.trimIndent()
        val parsed = AthenaSseParser.parseHistoryJson(raw)
        assertEquals(2, parsed.size)
        assertEquals(AiChatRole.USER, parsed[0].role)
        assertEquals("Сколько откладывать?", parsed[0].content)
        assertEquals("consulting", parsed[0].stageKey)
        assertEquals(AiChatRole.ASSISTANT, parsed[1].role)
        assertEquals("Рекомендую 45 000 ₽/мес.", parsed[1].content)
    }

    @Test
    fun parseBrandingJson_extractsDisplayNameAndTagline() {
        val raw = """{"display_name":"Виктория","tagline":"Ваш личный финансовый советник","avatar_url":"https://example.com/a.jpg"}"""
        val branding = AthenaSseParser.parseBrandingJson(raw)
        assertNotNull(branding)
        assertEquals("Виктория", branding?.displayName)
        assertEquals("Ваш личный финансовый советник", branding?.tagline)
        assertEquals("https://example.com/a.jpg", branding?.avatarUrl)
    }

    @Test
    fun quickPrompts_adaptsToGapGoalAndRole() {
        val dash = ClientDashboardData(
            clientId = 42,
            displayName = "Иванов Алексей",
            calculation = CalculationResponse(
                goals = listOf(
                    CalculatedGoalResultDto(
                        goalId = 1,
                        goalTypeId = 4,
                        goalName = "Квартира в Москве",
                        summary = GoalCalculationSummary(status = "GAP", monthlyReplenishment = 50_000.0),
                        financials = GoalFinancialsDto(capitalGap = 500_000.0)
                    )
                )
            )
        )
        val clientPrompts = AthenaChatQuickPrompts.buildPrompts(dash, isClientRole = true)
        assertTrue(clientPrompts.any { it.contains("Квартира в Москве") })

        val agentPrompts = AthenaChatQuickPrompts.buildPrompts(dash, isClientRole = false)
        assertTrue(agentPrompts.any { it.contains("тезиса", ignoreCase = true) })
        assertTrue(agentPrompts.any { it.contains("Квартира в Москве") })
    }
}
