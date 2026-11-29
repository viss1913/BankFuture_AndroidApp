package com.example.ui.onboarding.goals

import com.example.ui.onboarding.DraftGoal
import com.example.ui.onboarding.OnboardingFormState
import com.example.util.OnboardingFormatters
import kotlin.math.pow
import kotlin.math.roundToLong

data class SmartGoalConfig(
    val malePensionFrom: Int = 40,
    val malePensionTo: Int = 55,
    val femalePensionFrom: Int = 35,
    val femalePensionTo: Int = 50,
    val childEducationMaxAge: Int = 16,
    val educationStartAge: Int = 18,
    val passiveIncomeStartAge: Int = 50,
    val passiveIncomeDefaultTermYears: Int = 15,
    val retirementStartAgeMale: Int = 65,
    val retirementStartAgeFemale: Int = 60,
    val defaultDownPaymentPct: Int = 20,
    val maxActiveGoals: Int = 15,
    val defaultInflationRate: Double = 0.06
)

object SmartGoalAdvisorEngine {

    val config = SmartGoalConfig()

    fun isElderlyClient(gender: String?, age: Int?): Boolean {
        if (age == null) return false
        val pensionTo = if (gender == "female") config.femalePensionTo else config.malePensionTo
        return age > pensionTo
    }

    fun buildInitialSuggestions(
        state: OnboardingFormState,
        allocateGoalId: () -> Long
    ): List<GoalSuggestion> {
        val suggestions = mutableListOf<GoalSuggestion>()
        val name = state.firstName.trim()
        val greeting = if (name.isNotBlank()) "$name, " else ""
        val age = state.age
        val gender = state.gender
        val isFemale = gender == "female"
        // Pension & Passive Income suggestions are based on the client's personal income, not combined family income
        val incomeBase = state.avgMonthlyIncome.takeIf { it > 0.0 } ?: state.householdMonthlyIncome
        val suggestedMonthlyIncome = roundToNiceTenThousands(
            (incomeBase * 0.7).coerceIn(80_000.0, 1_500_000.0)
        )

        // 1. Age & gender starting goal (TZ section 5 + user's Group C sequence)
        if (age != null) {
            val pensionFrom = if (isFemale) config.femalePensionFrom else config.malePensionFrom
            val pensionTo = if (isFemale) config.femalePensionTo else config.malePensionTo

            when {
                age < pensionFrom -> {
                    val termYears = config.passiveIncomeDefaultTermYears
                    val targetAge = age + termYears
                    suggestions += GoalSuggestion(
                        id = "sug_age_group_a",
                        type = GoalCategoryType.PASSIVE_INCOME,
                        reasonRule = "age_group_A",
                        headline = "Пассивный доход в будущем",
                        description = "Капитал, который приносит доход уже с $targetAge лет",
                        athenaPrompt = "${greeting}пассивный доход — одна из самых сильных целей для вашего возраста: капитал начинает работать на вас и даёт настоящую свободу выбора, без привязки к зарплате. Заложила комфортный горизонт 15 лет — оставьте как есть или настройте под себя.",
                        isSimpleYesNo = false,
                        previewGoal = DraftGoal(
                            id = allocateGoalId(),
                            goalCategory = GoalCategoryType.PASSIVE_INCOME,
                            goalTypeId = GoalCategoryType.PASSIVE_INCOME.backendPortfolioClassId,
                            name = "Пассивный доход в будущем",
                            targetAmountText = suggestedMonthlyIncome.toLong().toString(),
                            termYearsText = termYears.toString(),
                            initialCapitalText = "0",
                            priority = GoalPriority.HIGH,
                            source = "ai_suggested",
                            suggestionRule = "age_group_A",
                            details = GoalDetails(startAgeText = targetAge.toString())
                        )
                    )
                }
                age in pensionFrom..pensionTo -> {
                    val defaultRetireAge = if (isFemale) config.retirementStartAgeFemale else config.retirementStartAgeMale
                    val targetAge = maxOf(defaultRetireAge, age + 5)
                    val yearsToRetirement = (targetAge - age).coerceIn(3, 45)
                    val pensionMonthlyIncome = computeSuggestedPensionMonthlyIncome(
                        incomeBase = incomeBase,
                        yearsToRetirement = yearsToRetirement
                    )
                    suggestions += GoalSuggestion(
                        id = "sug_age_group_b",
                        type = GoalCategoryType.RETIREMENT,
                        reasonRule = "age_group_B",
                        headline = "Достойная пенсия",
                        description = "Сохранение привычного уровня жизни с $targetAge лет",
                        athenaPrompt = "${greeting}в вашем возрасте важно заложить личный пенсионный капитал, чтобы не зависеть только от госвыплат. Предлагаю цель с ориентиром — примите или измените параметры.",
                        isSimpleYesNo = false,
                        previewGoal = DraftGoal(
                            id = allocateGoalId(),
                            goalCategory = GoalCategoryType.RETIREMENT,
                            goalTypeId = GoalCategoryType.RETIREMENT.backendPortfolioClassId,
                            name = "Достойная пенсия",
                            targetAmountText = pensionMonthlyIncome.toLong().toString(),
                            termYearsText = yearsToRetirement.toString(),
                            initialCapitalText = "0",
                            priority = GoalPriority.HIGH,
                            source = "ai_suggested",
                            suggestionRule = "age_group_B",
                            details = GoalDetails(startAgeText = targetAge.toString())
                        )
                    )
                }
                else -> {
                    // Group C (56+ male, 51+ female): first ask to Preserve & Grow Capital.
                    // Legacy suggestion is offered dynamically ONLY if the user enters Capital Preserve.
                    suggestions += GoalSuggestion(
                        id = "sug_age_group_c_capital",
                        type = GoalCategoryType.CAPITAL_PRESERVE,
                        reasonRule = "age_group_C_capital",
                        headline = "Сохранить и приумножить капитал",
                        description = "Защита накоплений от инфляции и стабильный рост",
                        athenaPrompt = "${greeting}на этом этапе важно защитить накопления от инфляции. Добавим цель «Сохранить и приумножить капитал»?",
                        isSimpleYesNo = true,
                        previewGoal = DraftGoal(
                            id = allocateGoalId(),
                            goalCategory = GoalCategoryType.CAPITAL_PRESERVE,
                            goalTypeId = GoalCategoryType.CAPITAL_PRESERVE.backendPortfolioClassId,
                            name = "Сохранить и приумножить капитал",
                            targetAmountText = "",
                            termYearsText = "10",
                            initialCapitalText = "",
                            monthlyReplenishmentText = "",
                            priority = GoalPriority.HIGH,
                            source = "ai_suggested",
                            suggestionRule = "age_group_C_capital"
                        )
                    )
                }
            }
        } else {
            // Fallback if age was not available
            suggestions += GoalSuggestion(
                id = "sug_age_fallback",
                type = GoalCategoryType.PASSIVE_INCOME,
                reasonRule = "age_fallback",
                headline = "Пассивный доход в будущем",
                description = "Капитал, который работает на вас и даёт финансовую свободу",
                athenaPrompt = "${greeting}пассивный доход — классная цель: за 15 лет капитал начинает приносить регулярный доход и даёт финансовую свободу. Примите ориентир или настройте параметры под себя.",
                isSimpleYesNo = false,
                previewGoal = DraftGoal(
                    id = allocateGoalId(),
                    goalCategory = GoalCategoryType.PASSIVE_INCOME,
                    goalTypeId = GoalCategoryType.PASSIVE_INCOME.backendPortfolioClassId,
                    name = "Пассивный доход в будущем",
                    targetAmountText = suggestedMonthlyIncome.toLong().toString(),
                    termYearsText = config.passiveIncomeDefaultTermYears.toString(),
                    initialCapitalText = "0",
                    priority = GoalPriority.HIGH,
                    source = "ai_suggested",
                    suggestionRule = "age_fallback",
                    details = GoalDetails(startAgeText = "55")
                )
            )
        }

        // 2. Children under 16 -> Education goal (single card for 1 child, unified multi-child card for 2+)
        data class EligibleChildEdu(
            val childId: Long,
            val label: String,
            val age: Int,
            val yearsToCollege: Int,
            val draftGoal: DraftGoal
        )
        val defaultEduCost = 2_500_000L
        val eligibleChildren = state.children.mapIndexedNotNull { idx, child ->
            val childAge = child.age ?: return@mapIndexedNotNull null
            if (childAge >= config.childEducationMaxAge) return@mapIndexedNotNull null
            val yearsToCollege = (config.educationStartAge - childAge).coerceAtLeast(1)
            val childLabel = OnboardingFormatters.capitalizeFirstLetter(child.name.trim())
                .ifBlank { "Ребёнок ${idx + 1}" }
            val draftGoal = DraftGoal(
                id = allocateGoalId(),
                goalCategory = GoalCategoryType.CHILD_EDUCATION,
                goalTypeId = GoalCategoryType.CHILD_EDUCATION.backendPortfolioClassId,
                name = "Образование: $childLabel",
                targetAmountText = defaultEduCost.toString(),
                termYearsText = yearsToCollege.toString(),
                initialCapitalText = "0",
                priority = GoalPriority.HIGH,
                source = "ai_suggested",
                suggestionRule = "child_under_16",
                details = GoalDetails(
                    childId = child.id,
                    childName = childLabel,
                    childAge = childAge,
                    educationStartAgeText = config.educationStartAge.toString(),
                    educationFormat = "own_city"
                )
            )
            EligibleChildEdu(
                childId = child.id,
                label = childLabel,
                age = childAge,
                yearsToCollege = yearsToCollege,
                draftGoal = draftGoal
            )
        }

        if (eligibleChildren.size == 1) {
            val item = eligibleChildren.first()
            suggestions += GoalSuggestion(
                id = "sug_child_edu_${item.childId}",
                type = GoalCategoryType.CHILD_EDUCATION,
                reasonRule = "child_under_16",
                headline = "Образование: ${item.label}",
                description = "Ребёнку ${OnboardingFormatters.formatChildAgeBadge(item.age)} • к ${config.educationStartAge} годам",
                athenaPrompt = "До поступления в вуз (${item.label}) около ${item.yearsToCollege} ${yearsWord(item.yearsToCollege)}. Заложим капитал на обучение?",
                isSimpleYesNo = false,
                linkedChildId = item.childId,
                previewGoal = item.draftGoal
            )
        } else if (eligibleChildren.size > 1) {
            val childrenSummary = eligibleChildren.joinToString(", ") {
                "${it.label} (${OnboardingFormatters.formatChildAgeBadge(it.age)})"
            }
            suggestions += GoalSuggestion(
                id = "sug_child_edu_group",
                type = GoalCategoryType.CHILD_EDUCATION,
                reasonRule = "children_under_16_group",
                headline = "Образование детей",
                description = "$childrenSummary • к ${config.educationStartAge} годам",
                athenaPrompt = "У вас ${eligibleChildren.size} детей до ${config.childEducationMaxAge} лет — заложим капитал на обучение для каждого? Примите ориентир или настройте стоимость отдельно по каждому ребёнку.",
                isSimpleYesNo = false,
                previewGoal = eligibleChildren.first().draftGoal,
                childGoals = eligibleChildren.map { it.draftGoal }
            )
        }

        // 3. Cross-intake smart suggestion: paying rent + no owned/pledged apartment or house
        val hasHomeAsset = state.assets.any {
            val lower = it.name.lowercase()
            "квартир" in lower || "дом" in lower
        }
        val hasMortgage = state.credits.any { it.type == "MORTGAGE" } || state.expenseMortgage > 0.0
        if (state.expenseRent > 0.0 && !hasHomeAsset && !hasMortgage) {
            val estHomePrice = 12_000_000L
            val downPct = config.defaultDownPaymentPct
            val downAmount = estHomePrice * downPct / 100
            suggestions += GoalSuggestion(
                id = "sug_rent_down_payment",
                type = GoalCategoryType.MORTGAGE_DOWN_PAYMENT,
                reasonRule = "rent_without_property",
                headline = "Первый взнос на квартиру",
                description = "Аренда ${OnboardingFormatters.formatRub(state.expenseRent)}/мес — стартовый капитал на своё жильё",
                athenaPrompt = "В расходах указана аренда жилья (${OnboardingFormatters.formatRub(state.expenseRent)}/мес). Предлагаю цель с ориентиром — примите или измените параметры.",
                isSimpleYesNo = false,
                previewGoal = DraftGoal(
                    id = allocateGoalId(),
                    goalCategory = GoalCategoryType.MORTGAGE_DOWN_PAYMENT,
                    goalTypeId = GoalCategoryType.MORTGAGE_DOWN_PAYMENT.backendPortfolioClassId,
                    name = "Первый взнос на квартиру",
                    targetAmountText = downAmount.toString(),
                    termYearsText = "3",
                    initialCapitalText = "0",
                    priority = GoalPriority.MEDIUM,
                    source = "ai_suggested",
                    suggestionRule = "rent_without_property",
                    details = GoalDetails(
                        propertyPriceText = estHomePrice.toString(),
                        downPaymentPct = downPct
                    )
                )
            )
        }

        return suggestions
    }

    fun buildLegacySuggestionFromCapitalPreserve(
        state: OnboardingFormState,
        capitalPreserveGoal: DraftGoal?,
        allocateGoalId: () -> Long
    ): GoalSuggestion {
        val name = state.firstName.trim()
        val greeting = if (name.isNotBlank()) "$name, " else ""
        val enteredCapital = capitalPreserveGoal?.initialCapital?.takeIf { it > 0.0 }
            ?: state.monetaryCapitalTotal.takeIf { it > 0.0 }
            ?: state.assetsTotal
        val suggestedLegacyAmount = when {
            enteredCapital >= 1_000_000.0 ->
                roundToNiceHundredThousands((enteredCapital * 0.30).coerceIn(500_000.0, 50_000_000.0))
            enteredCapital > 0.0 ->
                roundToNiceTenThousands((enteredCapital * 0.30).coerceAtLeast(100_000.0))
            else -> 3_000_000.0
        }
        val capitalDisplay = enteredCapital.takeIf { it > 0.0 }?.let { OnboardingFormatters.formatRub(it) }
        val prompt = if (capitalDisplay != null) {
            "${greeting}вы сохраняете капитал $capitalDisplay. Предлагаю выделить часть (${OnboardingFormatters.formatRub(suggestedLegacyAmount)}) на цель «Наследство и защита семьи» — примите или скорректируйте сумму."
        } else {
            "${greeting}предлагаю выделить часть капитала на цель «Наследство и защита семьи» — примите или измените параметры."
        }
        return GoalSuggestion(
            id = "sug_age_group_c_legacy",
            type = GoalCategoryType.LEGACY,
            reasonRule = "age_group_C_legacy",
            headline = "Наследство и защита семьи",
            description = "Адресная передача части капитала близким",
            athenaPrompt = prompt,
            isSimpleYesNo = false,
            previewGoal = DraftGoal(
                id = allocateGoalId(),
                goalCategory = GoalCategoryType.LEGACY,
                goalTypeId = GoalCategoryType.LEGACY.backendPortfolioClassId,
                name = "Наследство и защита семьи",
                targetAmountText = suggestedLegacyAmount.roundToLong().toString(),
                termYearsText = "15",
                initialCapitalText = "0",
                priority = GoalPriority.MEDIUM,
                source = "ai_suggested",
                suggestionRule = "age_group_C_legacy"
            )
        )
    }

    fun matchFreeTextGoal(query: String): GoalCategoryType? {
        val q = query.trim().lowercase()
        if (q.length < 2) return null
        return when {
            listOf("машин", "авто", "тачк", "кроссовер", "седан").any { it in q } -> GoalCategoryType.CAR
            listOf("ипотек", "первый взнос", "первоначал").any { it in q } -> GoalCategoryType.MORTGAGE_DOWN_PAYMENT
            listOf("квартир", "однуш", "двуш", "трёш", "треш", "студи", "жиль").any { it in q } -> GoalCategoryType.APARTMENT
            listOf("загород", "дом", "дач", "коттедж", "участ").any { it in q } -> GoalCategoryType.COUNTRY_HOUSE
            listOf("переезд", "релокац", "эмиграц").any { it in q } -> GoalCategoryType.RELOCATION
            listOf("ремонт", "отделк", "дизайн", "мебел").any { it in q } -> GoalCategoryType.RENOVATION
            listOf("путешеств", "отпуск", "море", "поездк", "тур", "отдох", "европ", "турц").any { it in q } -> GoalCategoryType.TRAVEL
            listOf("свадьб", "юбилей", "торжеств", "праздник", "событ").any { it in q } -> GoalCategoryType.WEDDING_EVENT
            listOf("бизнес", "своё дело", "свое дело", "стартап", "кафе", "кофейн", "магазин").any { it in q } -> GoalCategoryType.BUSINESS
            listOf("учеб", "вуз", "институт", "универ", "образован", "школ", "ребён", "ребен", "сын", "доч").any { it in q } -> GoalCategoryType.CHILD_EDUCATION
            listOf("пенси", "старост").any { it in q } -> GoalCategoryType.RETIREMENT
            listOf("пассив", "рантье", "дивиденд", "рент").any { it in q } -> GoalCategoryType.PASSIVE_INCOME
            listOf("наслед", "переда", "защит").any { it in q } -> GoalCategoryType.LEGACY
            listOf("сохран", "приумнож", "инфляц").any { it in q } -> GoalCategoryType.CAPITAL_PRESERVE
            listOf("капитал", "накоп", "миллион", "млн").any { it in q } -> GoalCategoryType.CAPITAL
            else -> null
        }
    }

    fun createDraftFromCatalog(
        type: GoalCategoryType,
        state: OnboardingFormState,
        allocateGoalId: () -> Long,
        customTitle: String? = null
    ): DraftGoal {
        val existingCount = state.goals.count { it.goalCategory == type }
        val baseTitle = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: type.title
        val finalTitle = if (existingCount > 0 && type.repeatable) "$baseTitle (${existingCount + 1})" else baseTitle
        val travelersCount = (1 + (if (state.hasSpouse) 1 else 0) + state.children.size).coerceIn(1, 15)
        val incomeBase = state.avgMonthlyIncome.takeIf { it > 0.0 } ?: 200_000.0
        val incomeHint = roundToNiceTenThousands((incomeBase * 0.7).coerceIn(80_000.0, 1_500_000.0)).toLong()

        return when (type) {
            GoalCategoryType.PASSIVE_INCOME -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = incomeHint.toString(),
                termYearsText = config.passiveIncomeDefaultTermYears.toString(),
                priority = GoalPriority.HIGH,
                source = "catalog",
                details = GoalDetails(
                    startAgeText = (state.age?.plus(config.passiveIncomeDefaultTermYears)
                        ?: config.passiveIncomeStartAge).toString()
                )
            )
            GoalCategoryType.RETIREMENT -> {
                val isFemale = state.gender == "female"
                val defaultRetireAge = if (isFemale) config.retirementStartAgeFemale else config.retirementStartAgeMale
                val targetAge = state.age?.let { maxOf(defaultRetireAge, it + 5) } ?: defaultRetireAge
                val yearsToRetirement = state.age?.let { (targetAge - it).coerceIn(3, 45) } ?: 15
                val pensionMonthly = computeSuggestedPensionMonthlyIncome(
                    incomeBase = incomeBase,
                    yearsToRetirement = yearsToRetirement
                ).toLong()
                DraftGoal(
                    id = allocateGoalId(),
                    goalCategory = type,
                    goalTypeId = type.backendPortfolioClassId,
                    name = finalTitle,
                    targetAmountText = pensionMonthly.toString(),
                    termYearsText = yearsToRetirement.toString(),
                    priority = GoalPriority.HIGH,
                    source = "catalog",
                    details = GoalDetails(startAgeText = targetAge.toString())
                )
            }
            GoalCategoryType.APARTMENT -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "12000000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog"
            )
            GoalCategoryType.COUNTRY_HOUSE -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "15000000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog"
            )
            GoalCategoryType.MORTGAGE_DOWN_PAYMENT -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "2400000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog",
                details = GoalDetails(propertyPriceText = "12000000", downPaymentPct = 20)
            )
            GoalCategoryType.TRAVEL -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = (travelersCount * 150_000L).toString(),
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.LOW,
                source = "catalog",
                details = GoalDetails(travelersText = travelersCount.toString())
            )
            GoalCategoryType.CAR -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "3500000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog",
                details = GoalDetails(propertyPriceText = "3500000", tradeInAmountText = "0")
            )
            GoalCategoryType.RENOVATION -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "2000000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog"
            )
            GoalCategoryType.CHILD_EDUCATION -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "2500000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.HIGH,
                source = "catalog"
            )
            GoalCategoryType.BUSINESS -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "3000000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog"
            )
            GoalCategoryType.WEDDING_EVENT -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "1500000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog"
            )
            GoalCategoryType.CAPITAL_PRESERVE -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "",
                termYearsText = type.defaultTermYears.toString(),
                initialCapitalText = "",
                monthlyReplenishmentText = "",
                priority = GoalPriority.HIGH,
                source = "catalog"
            )
            GoalCategoryType.LEGACY, GoalCategoryType.CAPITAL -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "5000000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog"
            )
            GoalCategoryType.RELOCATION -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = finalTitle,
                targetAmountText = "2500000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "catalog"
            )
            GoalCategoryType.CUSTOM -> DraftGoal(
                id = allocateGoalId(),
                goalCategory = type,
                goalTypeId = type.backendPortfolioClassId,
                name = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: "Моя цель",
                targetAmountText = "1000000",
                termYearsText = type.defaultTermYears.toString(),
                priority = GoalPriority.MEDIUM,
                source = "custom"
            )
        }
    }

    fun isCategoryAvailableInCatalog(
        category: GoalCategoryType,
        activeGoals: List<DraftGoal>
    ): Boolean {
        val hasIncomeOrPension = activeGoals.any {
            it.goalCategory == GoalCategoryType.PASSIVE_INCOME ||
                it.goalCategory == GoalCategoryType.RETIREMENT
        }
        if (hasIncomeOrPension &&
            (category == GoalCategoryType.PASSIVE_INCOME || category == GoalCategoryType.RETIREMENT)
        ) {
            return false
        }
        if (activeGoals.any { it.goalCategory == category }) {
            return false
        }
        return true
    }

    fun isCategoryAvailableInCatalog(
        category: GoalCategoryType,
        state: OnboardingFormState
    ): Boolean {
        if (category == GoalCategoryType.CHILD_EDUCATION && state.children.isEmpty()) {
            return false
        }
        return isCategoryAvailableInCatalog(category, state.goals)
    }

    fun buildOrderedCatalogCategories(state: OnboardingFormState): List<GoalCategoryType> {
        val effectiveAge = state.age ?: 35
        val isFemale = state.gender == "female"
        val pensionFrom = if (isFemale) config.femalePensionFrom else config.malePensionFrom
        val hasChildren = state.children.isNotEmpty()
        val hasHomeAsset = state.assets.any {
            val lower = it.name.lowercase()
            "квартир" in lower || "дом" in lower
        }
        val hasMortgage = state.credits.any {
            it.type == "MORTGAGE" || "ипотек" in it.name.lowercase()
        } || state.expenseMortgage > 0.0
        val needsFirstHome = state.expenseRent > 0.0 || (!hasHomeAsset && !hasMortgage)

        val preferredOrder: List<GoalCategoryType> = when {
            effectiveAge < 35 -> buildList {
                add(GoalCategoryType.APARTMENT)
                add(GoalCategoryType.COUNTRY_HOUSE)
                if (needsFirstHome) {
                    add(GoalCategoryType.MORTGAGE_DOWN_PAYMENT)
                }
                if (hasChildren) {
                    add(GoalCategoryType.CHILD_EDUCATION)
                }
                add(GoalCategoryType.CAR)
                add(GoalCategoryType.TRAVEL)
                add(GoalCategoryType.RELOCATION)
                add(GoalCategoryType.WEDDING_EVENT)
                add(GoalCategoryType.RENOVATION)
                if (!needsFirstHome) {
                    add(GoalCategoryType.MORTGAGE_DOWN_PAYMENT)
                }
                add(GoalCategoryType.BUSINESS)
                add(GoalCategoryType.CAPITAL)
                add(GoalCategoryType.PASSIVE_INCOME)
                add(GoalCategoryType.RETIREMENT)
                add(GoalCategoryType.CAPITAL_PRESERVE)
                add(GoalCategoryType.LEGACY)
                add(GoalCategoryType.CUSTOM)
            }

            effectiveAge < 55 -> buildList {
                add(GoalCategoryType.APARTMENT)
                add(GoalCategoryType.COUNTRY_HOUSE)
                if (hasChildren) {
                    add(GoalCategoryType.CHILD_EDUCATION)
                }
                if (needsFirstHome) {
                    add(GoalCategoryType.MORTGAGE_DOWN_PAYMENT)
                }
                add(GoalCategoryType.CAR)
                add(GoalCategoryType.TRAVEL)
                add(GoalCategoryType.RELOCATION)
                add(GoalCategoryType.RENOVATION)
                add(GoalCategoryType.CAPITAL)
                if (effectiveAge >= pensionFrom) {
                    add(GoalCategoryType.RETIREMENT)
                    add(GoalCategoryType.PASSIVE_INCOME)
                } else {
                    add(GoalCategoryType.PASSIVE_INCOME)
                    add(GoalCategoryType.RETIREMENT)
                }
                add(GoalCategoryType.BUSINESS)
                if (!needsFirstHome) {
                    add(GoalCategoryType.MORTGAGE_DOWN_PAYMENT)
                }
                add(GoalCategoryType.WEDDING_EVENT)
                add(GoalCategoryType.CAPITAL_PRESERVE)
                add(GoalCategoryType.LEGACY)
                add(GoalCategoryType.CUSTOM)
            }

            else -> buildList {
                add(GoalCategoryType.CAPITAL_PRESERVE)
                add(GoalCategoryType.LEGACY)
                add(GoalCategoryType.RETIREMENT)
                add(GoalCategoryType.PASSIVE_INCOME)
                add(GoalCategoryType.COUNTRY_HOUSE)
                add(GoalCategoryType.APARTMENT)
                add(GoalCategoryType.TRAVEL)
                add(GoalCategoryType.RELOCATION)
                add(GoalCategoryType.RENOVATION)
                if (hasChildren) {
                    add(GoalCategoryType.CHILD_EDUCATION)
                }
                add(GoalCategoryType.CAR)
                add(GoalCategoryType.CAPITAL)
                add(GoalCategoryType.BUSINESS)
                add(GoalCategoryType.MORTGAGE_DOWN_PAYMENT)
                add(GoalCategoryType.WEDDING_EVENT)
                add(GoalCategoryType.CUSTOM)
            }
        }

        val fullOrder = (preferredOrder + GoalCategoryType.entries).distinct()
        return fullOrder.filter { isCategoryAvailableInCatalog(it, state) }
    }

    fun isGoalValid(goal: DraftGoal): Boolean {
        val hasValidTerm = (goal.termYearsText.toIntOrNull() ?: 0) in 1..60
        if (goal.name.isBlank() || !hasValidTerm) return false
        return if (goal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE) {
            goal.initialCapital > 0.0 || (goal.monthlyReplenishment ?: 0.0) > 0.0
        } else {
            goal.targetAmount > 0.0
        }
    }

    fun effectiveTargetAmountForPayload(goal: DraftGoal, annualYieldPercent: Double = 12.0): Double {
        if (goal.goalCategory != GoalCategoryType.CAPITAL_PRESERVE) {
            return goal.targetAmount
        }
        val months = goal.termMonths.coerceAtLeast(1)
        val monthlyRate = (annualYieldPercent / 100.0) / 12.0
        val fvInitial = goal.initialCapital * (1.0 + monthlyRate).pow(months.toDouble())
        val monthly = goal.monthlyReplenishment ?: 0.0
        val fvMonthly = if (monthly > 0.0 && monthlyRate > 0.0) {
            monthly * (((1.0 + monthlyRate).pow(months.toDouble()) - 1.0) / monthlyRate)
        } else {
            monthly * months
        }
        return maxOf(1.0, (fvInitial + fvMonthly).roundToLong().toDouble())
    }

    fun computeSuggestedPensionMonthlyIncome(
        incomeBase: Double,
        yearsToRetirement: Int
    ): Double {
        if (incomeBase <= 0.0) return 80_000.0
        val ratio = if (yearsToRetirement <= 10) 0.40 else 0.60
        return roundToNiceTenThousands((incomeBase * ratio).coerceIn(20_000.0, 1_500_000.0))
    }

    fun buildAthenaPromptForSubStep(
        subStep: GoalFlowSubStep,
        activeSuggestion: GoalSuggestion?,
        editingGoal: DraftGoal?,
        state: OnboardingFormState
    ): String {
        val name = state.firstName.trim()
        val greeting = if (name.isNotBlank()) ", $name" else ""
        return when (subStep) {
            GoalFlowSubStep.AI_SUGGESTIONS -> {
                activeSuggestion?.athenaPrompt
                    ?: "Все рекомендации просмотрены — дополните план из каталога или нажмите «Далее»."
            }
            GoalFlowSubStep.CATALOG -> {
                if (state.goals.isEmpty()) {
                    "Выберите цели для вашего финансового плана или сразу перейдите дальше."
                } else {
                    "Базовые цели уже в вашем плане. Можете добавить крупные покупки или сразу перейти дальше."
                }
            }
            GoalFlowSubStep.EDIT_GOAL -> {
                when (editingGoal?.goalCategory) {
                    GoalCategoryType.CAPITAL_PRESERVE ->
                        "Укажите первоначальный капитал, срок и комфортное пополнение в месяц."
                    GoalCategoryType.RETIREMENT ->
                        "Укажите желаемый ежемесячный доход на пенсии в сегодняшних деньгах."
                    GoalCategoryType.PASSIVE_INCOME ->
                        "Укажите желаемый ежемесячный доход и срок достижения цели."
                    GoalCategoryType.CUSTOM ->
                        "Укажите название цели, стоимость и срок."
                    else ->
                        "Укажите стоимость цели «${editingGoal?.name.orEmpty()}» и срок."
                }
            }
            GoalFlowSubStep.SUMMARY -> {
                if (state.goals.isEmpty()) {
                    "Список целей пока пуст. Добавьте хотя бы одну цель из каталога."
                } else {
                    "Проверьте итоговый список целей$greeting и расставьте приоритеты."
                }
            }
        }
    }

    private fun roundToNiceTenThousands(value: Double): Double {
        return ((value / 10_000.0).roundToLong() * 10_000L).toDouble()
    }

    private fun roundToNiceHundredThousands(value: Double): Double {
        if (value <= 0.0) return 0.0
        return ((value / 100_000.0).roundToLong() * 100_000L).toDouble()
    }

    private fun roundToNiceMillions(value: Double): Double {
        if (value <= 0.0) return 0.0
        return ((value / 1_000_000.0).roundToLong() * 1_000_000L).toDouble()
    }

    fun yearsWord(n: Int): String {
        val mod100 = n % 100
        val mod10 = n % 10
        return when {
            mod100 in 11..14 -> "лет"
            mod10 == 1 -> "год"
            mod10 in 2..4 -> "года"
            else -> "лет"
        }
    }

    fun estimateRussianStatePensionToday(clientMonthlyIncome: Double?): Double {
        val income = (clientMonthlyIncome ?: 120_000.0).coerceAtLeast(25_000.0)
        // Russian SFR 2026 baseline: fixed payment (~8 907 RUB) + accrued IPK
        val annualContributionBase = (income * 12.0).coerceAtMost(2_759_000.0)
        val ipkPerYear = ((annualContributionBase / 2_759_000.0) * 10.0).coerceIn(1.2, 10.0)
        val estimatedTotalIpk = (ipkPerYear * 25.0).coerceIn(30.0, 210.0)
        val rawPension = 8_907.0 + estimatedTotalIpk * 145.69
        return ((rawPension / 1_000.0).roundToLong() * 1_000.0).coerceIn(18_000.0, 39_000.0)
    }

    fun formatDropMultiple(ratio: Double): String {
        val safe = ratio.coerceAtLeast(1.0)
        val roundedTenth = (safe * 10.0).roundToLong() / 10.0
        val whole = roundedTenth.toInt()
        val isWhole = kotlin.math.abs(roundedTenth - whole) < 0.05
        return if (isWhole) {
            val mod100 = whole % 100
            val mod10 = whole % 10
            val word = when {
                mod100 in 11..14 -> "раз"
                mod10 in 2..4 -> "раза"
                else -> "раз"
            }
            "в $whole $word"
        } else {
            val formatted = String.format(java.util.Locale.US, "%.1f", roundedTenth).replace('.', ',')
            "в $formatted раза"
        }
    }
}
