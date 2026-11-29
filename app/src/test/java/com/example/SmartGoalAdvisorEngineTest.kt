package com.example

import androidx.compose.ui.text.AnnotatedString
import com.example.ui.onboarding.DraftAsset
import com.example.ui.onboarding.DraftChild
import com.example.ui.onboarding.DraftCredit
import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.ThousandSeparatorVisualTransformation
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartGoalAdvisorEngineTest {

    private fun buildIds(): () -> Long {
        var nextId = 1000L
        return { nextId++ }
    }

    @Test
    fun ageGenderThresholds_maleBoundariesRouteCorrectly() {
        val age39 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "male", age = 39, avgMonthlyIncomeText = "200000"),
            buildIds()
        )
        assertEquals(GoalCategoryType.PASSIVE_INCOME, age39.first().type)
        assertFalse(age39.first().isSimpleYesNo)

        val age40 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "male", age = 40, avgMonthlyIncomeText = "200000"),
            buildIds()
        )
        assertEquals(GoalCategoryType.RETIREMENT, age40.first().type)

        val age55 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "male", age = 55, avgMonthlyIncomeText = "200000"),
            buildIds()
        )
        assertEquals(GoalCategoryType.RETIREMENT, age55.first().type)

        val age56 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "male", age = 56, avgMonthlyIncomeText = "200000"),
            buildIds()
        )
        assertEquals(1, age56.size)
        assertEquals(GoalCategoryType.CAPITAL_PRESERVE, age56[0].type)
        assertTrue(age56[0].isSimpleYesNo)
    }

    @Test
    fun ageGenderThresholds_femaleBoundariesRouteCorrectly() {
        val age34 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "female", age = 34),
            buildIds()
        )
        assertEquals(GoalCategoryType.PASSIVE_INCOME, age34.first().type)

        val age35 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "female", age = 35),
            buildIds()
        )
        assertEquals(GoalCategoryType.RETIREMENT, age35.first().type)

        val age50 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "female", age = 50),
            buildIds()
        )
        assertEquals(GoalCategoryType.RETIREMENT, age50.first().type)

        val age51 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "female", age = 51),
            buildIds()
        )
        assertEquals(1, age51.size)
        assertEquals(GoalCategoryType.CAPITAL_PRESERVE, age51[0].type)
        assertTrue(age51[0].isSimpleYesNo)
    }

    @Test
    fun isElderlyClient_andDynamicLegacySuggestion_behaveCorrectly() {
        assertFalse(SmartGoalAdvisorEngine.isElderlyClient(gender = "male", age = 55))
        assertTrue(SmartGoalAdvisorEngine.isElderlyClient(gender = "male", age = 56))
        assertFalse(SmartGoalAdvisorEngine.isElderlyClient(gender = "female", age = 50))
        assertTrue(SmartGoalAdvisorEngine.isElderlyClient(gender = "female", age = 51))
        assertFalse(SmartGoalAdvisorEngine.isElderlyClient(gender = "female", age = null))

        val capitalPreserveGoal = DraftGoal(
            id = 77L,
            goalCategory = GoalCategoryType.CAPITAL_PRESERVE,
            initialCapitalText = "10000000",
            termYearsText = "10"
        )
        val legacySuggestion = SmartGoalAdvisorEngine.buildLegacySuggestionFromCapitalPreserve(
            state = OnboardingFormState(firstName = "Иван", gender = "male", age = 60),
            capitalPreserveGoal = capitalPreserveGoal,
            allocateGoalId = buildIds()
        )
        assertEquals(GoalCategoryType.LEGACY, legacySuggestion.type)
        assertEquals("3000000", legacySuggestion.previewGoal.targetAmountText)
        assertFalse(legacySuggestion.isSimpleYesNo)
        assertTrue(legacySuggestion.athenaPrompt.contains("Иван"))
    }

    @Test
    fun childEducationSuggestedOnlyForChildrenUnder16() {
        val suggestions = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(
                gender = "male",
                age = 38,
                children = listOf(
                    DraftChild(id = 1L, name = "Миша", age = 10),
                    DraftChild(id = 2L, name = "Оля", age = 16)
                )
            ),
            buildIds()
        )
        val eduSuggestions = suggestions.filter { it.type == GoalCategoryType.CHILD_EDUCATION }
        assertEquals(1, eduSuggestions.size)
        assertEquals("Образование: Миша", eduSuggestions.first().previewGoal.name)
        assertEquals("8", eduSuggestions.first().previewGoal.termYearsText)
    }

    @Test
    fun rentExpenseWithoutHomeOrMortgageTriggersDownPaymentSuggestion() {
        val withRentOnly = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(
                gender = "male",
                age = 32,
                expenseRentText = "80000"
            ),
            buildIds()
        )
        assertTrue(withRentOnly.any { it.type == GoalCategoryType.MORTGAGE_DOWN_PAYMENT })

        val withRentAndApartment = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(
                gender = "male",
                age = 32,
                expenseRentText = "80000",
                assets = listOf(DraftAsset(id = 1L, name = "Квартира", amountText = "10000000"))
            ),
            buildIds()
        )
        assertFalse(withRentAndApartment.any { it.type == GoalCategoryType.MORTGAGE_DOWN_PAYMENT })

        val withRentAndMortgage = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(
                gender = "male",
                age = 32,
                expenseRentText = "80000",
                credits = listOf(DraftCredit(id = 1L, type = "MORTGAGE", name = "Ипотека на квартиру"))
            ),
            buildIds()
        )
        assertFalse(withRentAndMortgage.any { it.type == GoalCategoryType.MORTGAGE_DOWN_PAYMENT })
    }

    @Test
    fun freeTextMatcher_detectsCommonRussianGoalPhrases() {
        assertEquals(GoalCategoryType.CAR, SmartGoalAdvisorEngine.matchFreeTextGoal("хочу купить машину жене"))
        assertEquals(GoalCategoryType.COUNTRY_HOUSE, SmartGoalAdvisorEngine.matchFreeTextGoal("построить загородный дом"))
        assertEquals(GoalCategoryType.TRAVEL, SmartGoalAdvisorEngine.matchFreeTextGoal("поехать в отпуск на море"))
        assertEquals(GoalCategoryType.MORTGAGE_DOWN_PAYMENT, SmartGoalAdvisorEngine.matchFreeTextGoal("накопить на первый взнос по ипотеке"))
        assertEquals(GoalCategoryType.RELOCATION, SmartGoalAdvisorEngine.matchFreeTextGoal("переезд в другой город"))
        assertEquals(GoalCategoryType.CHILD_EDUCATION, SmartGoalAdvisorEngine.matchFreeTextGoal("обучение сына в вузе"))
        assertNull(SmartGoalAdvisorEngine.matchFreeTextGoal("абвгд"))
    }

    @Test
    fun catalogExcludesPassiveIncomeAndRetirement_whenEitherAlreadyAdded() {
        val withPassiveIncome = listOf(
            com.example.ui.onboarding.DraftGoal(
                id = 1L,
                goalCategory = GoalCategoryType.PASSIVE_INCOME
            )
        )
        assertFalse(SmartGoalAdvisorEngine.isCategoryAvailableInCatalog(GoalCategoryType.PASSIVE_INCOME, withPassiveIncome))
        assertFalse(SmartGoalAdvisorEngine.isCategoryAvailableInCatalog(GoalCategoryType.RETIREMENT, withPassiveIncome))
        assertTrue(SmartGoalAdvisorEngine.isCategoryAvailableInCatalog(GoalCategoryType.APARTMENT, withPassiveIncome))

        val withRetirement = listOf(
            com.example.ui.onboarding.DraftGoal(
                id = 2L,
                goalCategory = GoalCategoryType.RETIREMENT
            )
        )
        assertFalse(SmartGoalAdvisorEngine.isCategoryAvailableInCatalog(GoalCategoryType.PASSIVE_INCOME, withRetirement))
        assertFalse(SmartGoalAdvisorEngine.isCategoryAvailableInCatalog(GoalCategoryType.RETIREMENT, withRetirement))
    }

    @Test
    fun capitalPreserveValidation_usesInitialCapitalOrMonthlyReplenishment() {
        val emptyPreserve = com.example.ui.onboarding.DraftGoal(
            id = 10L,
            goalCategory = GoalCategoryType.CAPITAL_PRESERVE,
            targetAmountText = "",
            initialCapitalText = "",
            monthlyReplenishmentText = "",
            termYearsText = "10"
        )
        assertFalse(SmartGoalAdvisorEngine.isGoalValid(emptyPreserve))

        val validPreserve = emptyPreserve.copy(initialCapitalText = "10000000", monthlyReplenishmentText = "50000")
        assertTrue(SmartGoalAdvisorEngine.isGoalValid(validPreserve))
        assertTrue(SmartGoalAdvisorEngine.effectiveTargetAmountForPayload(validPreserve) >= 10_000_000.0)
    }

    @Test
    fun catalogHidesChildEducation_whenClientHasNoChildren() {
        val childlessState = OnboardingFormState(gender = "male", age = 32, children = emptyList())
        val ordered = SmartGoalAdvisorEngine.buildOrderedCatalogCategories(childlessState)
        assertFalse(GoalCategoryType.CHILD_EDUCATION in ordered)
        assertFalse(
            SmartGoalAdvisorEngine.isCategoryAvailableInCatalog(
                GoalCategoryType.CHILD_EDUCATION,
                childlessState
            )
        )

        val parentState = OnboardingFormState(
            gender = "male",
            age = 38,
            children = listOf(DraftChild(id = 1L, name = "Миша", age = 7))
        )
        val parentOrdered = SmartGoalAdvisorEngine.buildOrderedCatalogCategories(parentState)
        assertTrue(GoalCategoryType.CHILD_EDUCATION in parentOrdered)
    }

    @Test
    fun catalogOrdering_under55PlacesHousingTopAndPreserveLegacyBottom_over55PlacesPreserveLegacyTop() {
        val youngChildless = OnboardingFormState(gender = "male", age = 28, children = emptyList())
        val youngOrdered = SmartGoalAdvisorEngine.buildOrderedCatalogCategories(youngChildless)
        assertEquals(GoalCategoryType.APARTMENT, youngOrdered[0])
        assertEquals(GoalCategoryType.COUNTRY_HOUSE, youngOrdered[1])
        assertTrue(youngOrdered.indexOf(GoalCategoryType.CAPITAL_PRESERVE) > youngOrdered.indexOf(GoalCategoryType.TRAVEL))
        assertTrue(youngOrdered.indexOf(GoalCategoryType.LEGACY) > youngOrdered.indexOf(GoalCategoryType.TRAVEL))
        assertEquals(GoalCategoryType.CUSTOM, youngOrdered.last())

        val middleAged = OnboardingFormState(gender = "female", age = 45, children = emptyList())
        val middleOrdered = SmartGoalAdvisorEngine.buildOrderedCatalogCategories(middleAged)
        assertEquals(GoalCategoryType.APARTMENT, middleOrdered[0])
        assertEquals(GoalCategoryType.COUNTRY_HOUSE, middleOrdered[1])
        assertTrue(middleOrdered.indexOf(GoalCategoryType.CAPITAL_PRESERVE) >= middleOrdered.size - 3)
        assertTrue(middleOrdered.indexOf(GoalCategoryType.LEGACY) >= middleOrdered.size - 3)

        val senior = OnboardingFormState(gender = "male", age = 58, children = emptyList())
        val seniorOrdered = SmartGoalAdvisorEngine.buildOrderedCatalogCategories(senior)
        assertEquals(GoalCategoryType.CAPITAL_PRESERVE, seniorOrdered[0])
        assertEquals(GoalCategoryType.LEGACY, seniorOrdered[1])
        assertFalse(GoalCategoryType.CHILD_EDUCATION in seniorOrdered)
    }

    @Test
    fun catalogExcludesAlreadySelectedGoals_evenRepeatableOnes() {
        val stateWithChildEduAndApartment = OnboardingFormState(
            gender = "male",
            age = 35,
            children = listOf(DraftChild(id = 1L, name = "Анна", age = 6)),
            goals = listOf(
                DraftGoal(id = 10L, goalCategory = GoalCategoryType.CHILD_EDUCATION, name = "Образование: Анна"),
                DraftGoal(id = 11L, goalCategory = GoalCategoryType.APARTMENT, name = "Квартира")
            )
        )
        val remaining = SmartGoalAdvisorEngine.buildOrderedCatalogCategories(stateWithChildEduAndApartment)
        assertFalse(GoalCategoryType.CHILD_EDUCATION in remaining)
        assertFalse(GoalCategoryType.APARTMENT in remaining)
        assertTrue(GoalCategoryType.COUNTRY_HOUSE in remaining)
    }

    @Test
    fun thousandSeparatorTransformation_formatsDigitsAndMapsOffsetsSafely() {
        val mask = ThousandSeparatorVisualTransformation()
        assertEquals("", mask.filter(AnnotatedString("")).text.text)
        assertEquals("500", mask.filter(AnnotatedString("500")).text.text)
        assertEquals("1 500", mask.filter(AnnotatedString("1500")).text.text)
        assertEquals("1 000 000", mask.filter(AnnotatedString("1000000")).text.text)
        assertEquals("15 000 000", mask.filter(AnnotatedString("15000000")).text.text)

        val raw = "1234567"
        val transformed = mask.filter(AnnotatedString(raw))
        assertEquals("1 234 567", transformed.text.text)
        for (i in 0..raw.length) {
            val t = transformed.offsetMapping.originalToTransformed(i)
            assertTrue(t in 0..transformed.text.length)
        }
        for (j in 0..transformed.text.length) {
            val o = transformed.offsetMapping.transformedToOriginal(j)
            assertTrue(o in 0..raw.length)
        }
    }

    @Test
    fun retirementIncomeReplacement_uses40And60PercentByYearsRemainingAndGender() {
        // Male retires at 65: age 54 -> 11 years (> 10) -> 60% of 300k = 180k
        val maleOver10 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "male", age = 54, avgMonthlyIncomeText = "300000"),
            buildIds()
        ).first { it.type == GoalCategoryType.RETIREMENT }
        assertEquals("180000", maleOver10.previewGoal.targetAmountText)
        assertEquals("65", maleOver10.previewGoal.details.startAgeText)

        // Male retires at 65: age 55 -> 10 years (<= 10) -> 40% of 300k = 120k
        val maleAtOrUnder10 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "male", age = 55, avgMonthlyIncomeText = "300000"),
            buildIds()
        ).first { it.type == GoalCategoryType.RETIREMENT }
        assertEquals("120000", maleAtOrUnder10.previewGoal.targetAmountText)
        assertEquals("65", maleAtOrUnder10.previewGoal.details.startAgeText)

        // Lower income is not inflated to 80k when 40% is 60k
        val maleModerateIncome = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "male", age = 55, avgMonthlyIncomeText = "150000"),
            buildIds()
        ).first { it.type == GoalCategoryType.RETIREMENT }
        assertEquals("60000", maleModerateIncome.previewGoal.targetAmountText)

        // Female retires at 60: age 49 -> 11 years (> 10) -> 60% of 300k = 180k
        val femaleOver10 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "female", age = 49, avgMonthlyIncomeText = "300000"),
            buildIds()
        ).first { it.type == GoalCategoryType.RETIREMENT }
        assertEquals("180000", femaleOver10.previewGoal.targetAmountText)
        assertEquals("60", femaleOver10.previewGoal.details.startAgeText)

        // Female retires at 60: age 50 -> 10 years (<= 10) -> 40% of 300k = 120k
        val femaleAtOrUnder10 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(gender = "female", age = 50, avgMonthlyIncomeText = "300000"),
            buildIds()
        ).first { it.type == GoalCategoryType.RETIREMENT }
        assertEquals("120000", femaleAtOrUnder10.previewGoal.targetAmountText)
        assertEquals("60", femaleAtOrUnder10.previewGoal.details.startAgeText)

        // Catalog creation uses same rule (male 49 -> 16 years > 10 -> 60% of 300k = 180k)
        val catalogMale49 = SmartGoalAdvisorEngine.createDraftFromCatalog(
            type = GoalCategoryType.RETIREMENT,
            state = OnboardingFormState(gender = "male", age = 49, avgMonthlyIncomeText = "300000"),
            allocateGoalId = buildIds()
        )
        assertEquals("180000", catalogMale49.targetAmountText)
        assertEquals("65", catalogMale49.details.startAgeText)
    }

    @Test
    fun passiveIncomeForYoungClients_defaultsTo15YearsWithEngagingCopy() {
        val male25 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(firstName = "Артём", gender = "male", age = 25, avgMonthlyIncomeText = "250000"),
            buildIds()
        ).first { it.type == GoalCategoryType.PASSIVE_INCOME }
        assertEquals("15", male25.previewGoal.termYearsText)
        assertEquals("40", male25.previewGoal.details.startAgeText)
        assertTrue(male25.description.contains("40"))
        assertTrue(male25.athenaPrompt.contains("15 лет"))

        val male39 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(firstName = "Саша", gender = "male", age = 39, avgMonthlyIncomeText = "300000"),
            buildIds()
        ).first { it.type == GoalCategoryType.PASSIVE_INCOME }
        assertEquals("15", male39.previewGoal.termYearsText)
        assertEquals("54", male39.previewGoal.details.startAgeText)

        val female28 = SmartGoalAdvisorEngine.buildInitialSuggestions(
            OnboardingFormState(firstName = "Лена", gender = "female", age = 28, avgMonthlyIncomeText = "200000"),
            buildIds()
        ).first { it.type == GoalCategoryType.PASSIVE_INCOME }
        assertEquals("15", female28.previewGoal.termYearsText)
        assertEquals("43", female28.previewGoal.details.startAgeText)

        val catalogYoung = SmartGoalAdvisorEngine.createDraftFromCatalog(
            type = GoalCategoryType.PASSIVE_INCOME,
            state = OnboardingFormState(gender = "male", age = 26, avgMonthlyIncomeText = "200000"),
            allocateGoalId = buildIds()
        )
        assertEquals("15", catalogYoung.termYearsText)
        assertEquals("41", catalogYoung.details.startAgeText)
    }
}

