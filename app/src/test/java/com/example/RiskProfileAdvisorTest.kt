package com.example

import com.example.data.model.PortfolioClassDto
import com.example.ui.onboarding.DraftCredit
import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskProfileAdvisorTest {

    @Test
    fun finamRiskV1Questionnaire_hasAllEightOrderedQuestionsAndFourOptionsEach() {
        val q = RiskProfileAdvisor.FINAM_RISK_V1_QUESTIONNAIRE
        assertEquals(1, q.id)
        assertEquals("finam-risk-v1", q.code)

        val ordered = RiskProfileAdvisor.orderedQuestions(q)
        assertEquals(8, ordered.size)
        assertEquals(
            listOf(
                "drawdown_reaction",
                "uncertainty_attitude",
                "investment_success_benchmark",
                "social_comparison_reaction",
                "management_involvement",
                "calmness_tradeoff",
                "post_loss_behavior",
                "investment_experience"
            ),
            ordered.map { it.code }
        )

        ordered.forEach { question ->
            assertEquals(4, question.options.size)
            assertEquals(listOf("a1", "a2", "a3", "a4"), question.options.map { it.code })
        }
    }

    @Test
    fun completenessAndFirstUnanswered_trackAllEightAnswers() {
        val q = RiskProfileAdvisor.FINAM_RISK_V1_QUESTIONNAIRE
        val ordered = RiskProfileAdvisor.orderedQuestions(q)

        val partial = ordered.take(3).associate { it.code to "a2" }
        assertFalse(RiskProfileAdvisor.isQuestionnaireComplete(q, partial))
        assertEquals(3, RiskProfileAdvisor.firstUnansweredIndex(q, partial))

        val complete = ordered.associate { it.code to "a2" }
        assertTrue(RiskProfileAdvisor.isQuestionnaireComplete(q, complete))
        assertEquals(0, RiskProfileAdvisor.firstUnansweredIndex(q, complete))
    }

    @Test
    fun foldToThreeLevels_mapsFiveExtendedLevelsToThreeApiLevels() {
        assertEquals("CONSERVATIVE", RiskProfileAdvisor.foldToThreeLevels("CONSERVATIVE"))
        assertEquals("CONSERVATIVE", RiskProfileAdvisor.foldToThreeLevels("MODERATELY_CONSERVATIVE"))
        assertEquals("BALANCED", RiskProfileAdvisor.foldToThreeLevels("BALANCED"))
        assertEquals("AGGRESSIVE", RiskProfileAdvisor.foldToThreeLevels("MODERATELY_AGGRESSIVE"))
        assertEquals("AGGRESSIVE", RiskProfileAdvisor.foldToThreeLevels("AGGRESSIVE"))
    }

    @Test
    fun evaluateLocalFallback_appliesGuestCapAndUncappedClientScoring() {
        val state = OnboardingFormState(
            gender = "male",
            avgMonthlyIncomeText = "350000",
            expenseOtherText = "120000",
            capitalDepositsText = "1200000",
            employmentType = "employed",
            goals = listOf(
                DraftGoal(
                    id = 1L,
                    goalCategory = GoalCategoryType.RETIREMENT,
                    goalTypeId = 2,
                    termYearsText = "20"
                )
            ),
            credits = listOf(
                DraftCredit(id = 1L, balanceText = "0", monthlyPaymentText = "0", rateText = "0")
            )
        )
        val riskiestAnswers = RiskProfileAdvisor.orderedQuestions(null).associate { it.code to "a1" }

        val (guestResult, guestExp) = RiskProfileAdvisor.evaluateLocalFallback(
            state = state,
            answers = riskiestAnswers,
            isGuestCapped = true
        )
        assertEquals(2.6, guestResult.maxFinalScoreByCapacity ?: 0.0, 0.001)
        assertEquals(1.0, guestResult.behaviorScore ?: 0.0, 0.001)
        assertEquals(1.25, guestResult.behaviorCoefficient ?: 0.0, 0.001)
        assertTrue((guestResult.finalScore ?: 99.0) <= 2.71)
        assertTrue(guestExp.keyFactors.isNotEmpty())
        assertNotNull(guestExp.caution)

        val (clientResult, _) = RiskProfileAdvisor.evaluateLocalFallback(
            state = state,
            answers = riskiestAnswers,
            isGuestCapped = false
        )
        assertNull(clientResult.maxFinalScoreByCapacity)
        assertTrue((clientResult.finalScore ?: 0.0) > (guestResult.finalScore ?: 0.0))
        assertEquals(
            RiskProfileAdvisor.foldToThreeLevels(clientResult.riskProfileExtended),
            clientResult.riskProfile
        )
    }

    @Test
    fun resolveGoalTypeId_mapsAllMainGoalsToOther_onlyCapitalPreserveToInvestment_andPreservesFixedIds() {
        val serverClasses = listOf(
            PortfolioClassDto(id = 1, code = "PENSION", name = "Пенсия"),
            PortfolioClassDto(id = 2, code = "PASSIVE_INCOME", name = "Пассивный доход"),
            PortfolioClassDto(id = 3, code = "INVESTMENT", name = "Сохранить и приумножить"),
            PortfolioClassDto(id = 4, code = "OTHER", name = "Прочие цели"),
            PortfolioClassDto(id = 11, code = "INHERITANCE", name = "Наследство")
        )

        assertEquals(1, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.RETIREMENT, serverClasses))
        assertEquals(2, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.PASSIVE_INCOME, serverClasses))
        assertEquals(3, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.CAPITAL_PRESERVE, serverClasses))
        assertEquals(11, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.LEGACY, serverClasses))

        listOf(
            GoalCategoryType.APARTMENT,
            GoalCategoryType.COUNTRY_HOUSE,
            GoalCategoryType.MORTGAGE_DOWN_PAYMENT,
            GoalCategoryType.RELOCATION,
            GoalCategoryType.RENOVATION,
            GoalCategoryType.CHILD_EDUCATION,
            GoalCategoryType.TRAVEL,
            GoalCategoryType.CAR,
            GoalCategoryType.WEDDING_EVENT,
            GoalCategoryType.CAPITAL,
            GoalCategoryType.BUSINESS,
            GoalCategoryType.CUSTOM
        ).forEach { category ->
            assertEquals(4, RiskProfileAdvisor.resolveGoalTypeId(category, serverClasses))
            assertEquals(4, RiskProfileAdvisor.resolveGoalTypeId(category, emptyList()))
        }

        assertEquals(1, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.RETIREMENT, emptyList()))
        assertEquals(2, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.PASSIVE_INCOME, emptyList()))
        assertEquals(3, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.CAPITAL_PRESERVE, emptyList()))
        assertEquals(11, RiskProfileAdvisor.resolveGoalTypeId(GoalCategoryType.LEGACY, emptyList()))
    }
}
