package com.example

import com.example.data.model.AdvisorCommandSection
import com.example.data.model.AiChatRole
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.data.remote.AthenaSseParser
import com.example.data.remote.SseLineResult
import com.example.data.repository.AthenaChatRepository
import com.example.ui.dashboard.chat.AthenaChatQuickPrompts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AthenaSseParserTest {

    @Test
    fun parseSseLine_handlesAdvisorClassifierCommandTextDoneAndError() {
        val cmdTaxes = AthenaSseParser.parseSseLine(
            """data: {"type":"classifier_command","command":"/taxes","stage_key":"/taxes","classifierSkipped":false}"""
        )
        assertEquals(
            SseLineResult.ClassifierCommand(
                command = "/taxes",
                stageKey = "/taxes",
                classifierSkipped = false
            ),
            cmdTaxes
        )

        val cmdStartSkipped = AthenaSseParser.parseSseLine(
            """data: {"type":"classifier_command","command":"/start","stage_key":"/start","classifierSkipped":true}"""
        )
        assertEquals(
            SseLineResult.ClassifierCommand(
                command = "/start",
                stageKey = "/start",
                classifierSkipped = true
            ),
            cmdStartSkipped
        )

        val textChunk = AthenaSseParser.parseSseLine("""data: {"type":"text","text":"По ИИС доступен вычет "}""")
        assertEquals(SseLineResult.Delta("По ИИС доступен вычет "), textChunk)

        val doneEvent = AthenaSseParser.parseSseLine("""data: {"type":"done"}""")
        assertEquals(SseLineResult.Done, doneEvent)

        val errEvent = AthenaSseParser.parseSseLine("""data: {"type":"error","error":"План не найден"}""")
        assertEquals(SseLineResult.Error("План не найден"), errEvent)
    }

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
    fun parseHistoryJson_handlesAdvisorFlowPayloadAndSkipsSystem() {
        val raw = """
            {
              "flow_key": "advisor",
              "messages": [
                {"role": "system", "content": "internal prompt", "stage_key": "/start"},
                {"role": "user", "content": "Привет, расскажи про вычеты", "stage_key": "/taxes", "created_at": "2026-11-26T08:00:00Z"},
                {"role": "assistant", "content": "Вы можете получить вычет по ИИС.", "stage_key": "/taxes", "created_at": "2026-11-26T08:00:03Z"}
              ]
            }
        """.trimIndent()
        val parsed = AthenaSseParser.parseHistoryJson(raw)
        assertEquals(2, parsed.size)
        assertEquals(AiChatRole.USER, parsed[0].role)
        assertEquals("Привет, расскажи про вычеты", parsed[0].content)
        assertEquals("/taxes", parsed[0].stageKey)
        assertEquals(AiChatRole.ASSISTANT, parsed[1].role)
        assertEquals("Вы можете получить вычет по ИИС.", parsed[1].content)
        assertEquals("/taxes", parsed[1].stageKey)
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
    fun advisorCommandSection_parsesAllSixCommands() {
        assertEquals(AdvisorCommandSection.START, AdvisorCommandSection.fromCommandOrStage("/start"))
        assertEquals(AdvisorCommandSection.TAXES, AdvisorCommandSection.fromCommandOrStage("/taxes"))
        assertEquals(AdvisorCommandSection.SBER, AdvisorCommandSection.fromCommandOrStage("sber"))
        assertEquals(AdvisorCommandSection.FINAM, AdvisorCommandSection.fromCommandOrStage(" /FINAM "))
        assertEquals(AdvisorCommandSection.NEWS, AdvisorCommandSection.fromCommandOrStage("/news"))
        assertEquals(AdvisorCommandSection.PLAN, AdvisorCommandSection.fromCommandOrStage("/plan"))
        assertNull(AdvisorCommandSection.fromCommandOrStage("unknown"))
        assertNull(AdvisorCommandSection.fromCommandOrStage(null))
    }

    @Test
    fun advisorRepository_buildsContractUrlsAndBodiesForAgentAndClient() {
        val base = "https://pfp-api.bank-future.com/api/"

        assertEquals(
            "https://pfp-api.bank-future.com/api/pfp/ai/advisor/chat/stream",
            AthenaChatRepository.buildAdvisorStreamUrl(base)
        )

        // Agent history includes ?client_id=
        assertEquals(
            "https://pfp-api.bank-future.com/api/pfp/ai/advisor/history?client_id=15",
            AthenaChatRepository.buildAdvisorHistoryUrl(base, clientId = 15, isClientRole = false)
        )
        assertNull(
            AthenaChatRepository.buildAdvisorHistoryUrl(base, clientId = null, isClientRole = false)
        )

        // Client history omits client_id (resolved from Bearer token)
        assertEquals(
            "https://pfp-api.bank-future.com/api/pfp/ai/advisor/history",
            AthenaChatRepository.buildAdvisorHistoryUrl(base, clientId = 15, isClientRole = true)
        )

        // Agent stream body includes client_id and optional goal_id
        val agentBodyWithGoal = AthenaChatRepository.buildAdvisorStreamBody(
            message = "Объясни пенсию",
            clientId = 15,
            goalId = 42,
            isClientRole = false
        )
        assertNotNull(agentBodyWithGoal)
        assertTrue(agentBodyWithGoal!!.contains(""""message":"Объясни пенсию""""))
        assertTrue(agentBodyWithGoal.contains(""""client_id":15"""))
        assertTrue(agentBodyWithGoal.contains(""""goal_id":42"""))

        val agentBodyNoGoal = AthenaChatRepository.buildAdvisorStreamBody(
            message = "Покажи итоги плана",
            clientId = 15,
            goalId = null,
            isClientRole = false
        )
        assertNotNull(agentBodyNoGoal)
        assertTrue(agentBodyNoGoal!!.contains(""""client_id":15"""))
        assertFalse(agentBodyNoGoal.contains("goal_id"))

        // Agent without clientId cannot send
        assertNull(
            AthenaChatRepository.buildAdvisorStreamBody(
                message = "Привет",
                clientId = null,
                goalId = null,
                isClientRole = false
            )
        )

        // Client stream body MUST omit client_id, still passes goal_id if focused
        val clientBodyWithGoal = AthenaChatRepository.buildAdvisorStreamBody(
            message = "Что по моей цели?",
            clientId = 15,
            goalId = 7,
            isClientRole = true
        )
        assertNotNull(clientBodyWithGoal)
        assertTrue(clientBodyWithGoal!!.contains(""""message":"Что по моей цели?""""))
        assertFalse(clientBodyWithGoal.contains("client_id"))
        assertTrue(clientBodyWithGoal.contains(""""goal_id":7"""))

        // Blank message rejected
        assertNull(
            AthenaChatRepository.buildAdvisorStreamBody(
                message = "   ",
                clientId = 15,
                goalId = null,
                isClientRole = true
            )
        )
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

    @Test
    fun parseSseLine_parsesUiActionsAndSkipsUnknownTypes() {
        val line = """data: {"type":"ui_actions","actions":[{"type":"open_budget_balancer","label":"Снизить платёж","subtitle":"Уложить в 50 000 ₽/мес","primary":true},{"type":"open_goal_edit","label":"Изменить дом","goal_id":42},{"type":"unknown_future_widget","label":"Игнорировать"},{"type":"send_prompt","label":"Показать расчёт по ИИС","prompt":"Посчитай вычет по ИИС"}]}"""
        val parsed = AthenaSseParser.parseSseLine(line)
        assertTrue(parsed is SseLineResult.UiActions)
        val actions = (parsed as SseLineResult.UiActions).actions
        assertEquals(3, actions.size)
        assertEquals(com.example.data.model.AdvisorUiActionType.OPEN_BUDGET_BALANCER, actions[0].type)
        assertEquals("Снизить платёж", actions[0].label)
        assertEquals("Уложить в 50 000 ₽/мес", actions[0].subtitle)
        assertTrue(actions[0].primary)
        assertEquals(com.example.data.model.AdvisorUiActionType.OPEN_GOAL_EDIT, actions[1].type)
        assertEquals(42, actions[1].goalId)
        assertEquals(com.example.data.model.AdvisorUiActionType.SEND_PROMPT, actions[2].type)
        assertEquals("Посчитай вычет по ИИС", actions[2].prompt)
    }

    @Test
    fun parseHistoryJson_preservesPersistedUiActionsOnAssistantMessage() {
        val raw = """
            {
              "flow_key": "advisor",
              "messages": [
                {
                  "role": "assistant",
                  "content": "Вот ваши вычеты по ИИС.",
                  "stage_key": "/taxes",
                  "ui_actions": [
                    {"type": "open_taxes", "label": "Открыть вычеты", "primary": true}
                  ]
                }
              ]
            }
        """.trimIndent()
        val parsed = AthenaSseParser.parseHistoryJson(raw)
        assertEquals(1, parsed.size)
        assertEquals(1, parsed[0].uiActions.size)
        assertEquals(com.example.data.model.AdvisorUiActionType.OPEN_TAXES, parsed[0].uiActions[0].type)
    }

    @Test
    fun actionResolver_suggestsBudgetBalancerOnDeficitAndTaxesOnTaxesCommand() {
        val dash = ClientDashboardData(
            clientId = 15,
            displayName = "Иван",
            avgMonthlyIncome = 200_000.0,
            expenses = listOf(com.example.data.model.ClientExpenseItemDto(name = "Жизнь", category = "Жизнь", amount = 150_000.0)),
            calculation = CalculationResponse(
                goals = listOf(
                    CalculatedGoalResultDto(
                        goalId = 7,
                        goalTypeId = 4,
                        goalName = "Загородный дом",
                        termMonths = 72,
                        summary = GoalCalculationSummary(
                            monthlyReplenishment = 90_000.0,
                            targetAmountInitial = 6_000_000.0,
                            projectedCapitalAtEnd = 7_500_000.0
                        )
                    )
                )
            )
        )

        val deficitActions = com.example.ui.dashboard.chat.AthenaChatActionResolver.resolveFallbackActions(
            section = AdvisorCommandSection.PLAN,
            userQuestion = "Как уменьшить ежемесячный платёж?",
            assistantReply = "Можно увеличить срок цели Загородный дом.",
            dashboard = dash,
            activeGoalId = 7,
            activeGoalName = "Загородный дом"
        )
        assertTrue(deficitActions.any { it.type == com.example.data.model.AdvisorUiActionType.OPEN_BUDGET_BALANCER })

        val taxActions = com.example.ui.dashboard.chat.AthenaChatActionResolver.resolveFallbackActions(
            section = AdvisorCommandSection.TAXES,
            userQuestion = "Какие налоговые вычеты мне доступны?",
            assistantReply = "Доступен вычет по ИИС и ПДС.",
            dashboard = dash,
            activeGoalId = null,
            activeGoalName = null
        )
        assertTrue(taxActions.any { it.type == com.example.data.model.AdvisorUiActionType.OPEN_TAXES })
    }

    @Test
    fun advisorBriefing_buildsContractUrlBodyAndParsesJson() {
        val base = "https://pfp-api.bank-future.com/api/"
        assertEquals(
            "https://pfp-api.bank-future.com/api/pfp/ai/advisor/briefing",
            AthenaChatRepository.buildAdvisorBriefingUrl(base)
        )

        val clientBody = AthenaChatRepository.buildAdvisorBriefingBody(
            clientId = 15,
            isClientRole = true,
            command = "/home"
        )
        assertNotNull(clientBody)
        assertTrue(clientBody!!.contains(""""command":"/home""""))
        assertFalse(clientBody.contains("client_id"))

        val agentBody = AthenaChatRepository.buildAdvisorBriefingBody(
            clientId = 15,
            isClientRole = false,
            command = "/home"
        )
        assertNotNull(agentBody)
        assertTrue(agentBody!!.contains(""""command":"/home""""))
        assertTrue(agentBody.contains(""""client_id":15"""))

        assertNull(
            AthenaChatRepository.buildAdvisorBriefingBody(
                clientId = null,
                isClientRole = false,
                command = "/home"
            )
        )

        val parsed = AthenaChatRepository.parseBriefingJson(
            """{"headline":"Обновление вашего плана","text":"С возвращением! Ваш резерв сформирован, а по пенсии уже идёт рост.","cta_label":"Обсудить план","cta_prompt":"Подведи итог моего плана"}"""
        )
        assertNotNull(parsed)
        assertEquals("Обновление вашего плана", parsed?.headline)
        assertEquals("С возвращением! Ваш резерв сформирован, а по пенсии уже идёт рост.", parsed?.text)
        assertEquals("Обсудить план", parsed?.ctaLabel)
        assertEquals("Подведи итог моего плана", parsed?.ctaPrompt)

        val nested = AthenaChatRepository.parseBriefingJson(
            """{"data":{"response":"Краткая сводка от Афины."}}"""
        )
        assertNotNull(nested)
        assertEquals("Краткая сводка от Афины.", nested?.text)
    }

    @Test
    fun portfolioAnalytics_groupsGoalsSemanticallyWithDynamicTitles() {
        val reserve = CalculatedGoalResultDto(goalId = 1, goalTypeId = 7, goalType = "FIN_RESERVE", goalName = "Финансовый резерв")
        val life = CalculatedGoalResultDto(goalId = 2, goalTypeId = 5, goalType = "LIFE", goalName = "Защита жизни и здоровья")
        val pension = CalculatedGoalResultDto(goalId = 3, goalTypeId = 1, goalType = "PENSION", goalName = "Достойная пенсия", termMonths = 180)
        val passive = CalculatedGoalResultDto(goalId = 4, goalTypeId = 2, goalType = "PASSIVE_INCOME", goalName = "Пассивный доход", termMonths = 120)
        val house = CalculatedGoalResultDto(goalId = 5, goalTypeId = 4, goalType = "OTHER", goalName = "Загородный дом", termMonths = 60)
        val legacy = CalculatedGoalResultDto(goalId = 6, goalTypeId = 11, goalType = "INHERITANCE", goalName = "Наследство детям", termMonths = 240)

        val allGroups = com.example.ui.dashboard.PortfolioAnalytics.groupGoalsSemantically(
            listOf(house, legacy, life, passive, reserve, pension)
        )
        assertEquals(4, allGroups.size)
        assertEquals(com.example.ui.dashboard.GoalSemanticGroupKind.RESERVE_AND_PROTECTION, allGroups[0].kind)
        assertEquals("Резерв и защита", allGroups[0].title)
        assertEquals(listOf(4, 2), allGroups[0].items.map { it.originalIndex })

        assertEquals(com.example.ui.dashboard.GoalSemanticGroupKind.FUTURE_INCOME, allGroups[1].kind)
        assertEquals("Будущая пенсия и пассивный доход", allGroups[1].title)

        assertEquals(com.example.ui.dashboard.GoalSemanticGroupKind.OTHER_GOALS, allGroups[2].kind)
        assertEquals("Остальные цели", allGroups[2].title)

        assertEquals(com.example.ui.dashboard.GoalSemanticGroupKind.INHERITANCE, allGroups[3].kind)
        assertEquals("Наследство", allGroups[3].title)

        // Dynamic title: pension only
        val pensionOnly = com.example.ui.dashboard.PortfolioAnalytics.groupGoalsSemantically(listOf(pension))
        assertEquals(1, pensionOnly.size)
        assertEquals("Достойная пенсия", pensionOnly[0].title)

        // Dynamic title: passive income only
        val passiveOnly = com.example.ui.dashboard.PortfolioAnalytics.groupGoalsSemantically(listOf(passive))
        assertEquals(1, passiveOnly.size)
        assertEquals("Пассивный доход в будущем", passiveOnly[0].title)
    }

    @Test
    fun portfolioAnalytics_resolvesTargetMonthYearExceptReserveAndLife() {
        val reserve = CalculatedGoalResultDto(goalTypeId = 7, goalType = "FIN_RESERVE", termMonths = 12)
        val life = CalculatedGoalResultDto(goalTypeId = 5, goalType = "LIFE", termMonths = 180)
        val house = CalculatedGoalResultDto(goalTypeId = 4, goalType = "OTHER", termMonths = 36)
        val pension = CalculatedGoalResultDto(goalTypeId = 1, goalType = "PENSION", summary = GoalCalculationSummary(targetMonths = 144))
        val openRent = CalculatedGoalResultDto(goalTypeId = 8, goalType = "RENT")

        assertNull(com.example.ui.dashboard.PortfolioAnalytics.resolveTargetMonthYearForDisplay(reserve))
        assertNull(com.example.ui.dashboard.PortfolioAnalytics.resolveTargetMonthYearForDisplay(life))

        val houseDate = com.example.ui.dashboard.PortfolioAnalytics.resolveTargetMonthYearForDisplay(house)
        assertNotNull(houseDate)
        assertTrue(houseDate!!.matches(Regex("""^[А-ЯЁ][а-яё]+ \d{4}$""")))

        val pensionDate = com.example.ui.dashboard.PortfolioAnalytics.resolveTargetMonthYearForDisplay(pension)
        assertNotNull(pensionDate)
        assertTrue(pensionDate!!.matches(Regex("""^[А-ЯЁ][а-яё]+ \d{4}$""")))

        assertEquals(
            "Бессрочно",
            com.example.ui.dashboard.PortfolioAnalytics.resolveTargetMonthYearForDisplay(openRent)
        )
    }
}
