package com.example.ui.onboarding.goals

import com.example.ui.onboarding.DraftGoal

enum class GoalCategoryType(
    val code: String,
    val title: String,
    val shortHint: String,
    val groupName: String,
    val repeatable: Boolean,
    val backendPortfolioClassId: Int,
    val defaultTermYears: Int
) {
    PASSIVE_INCOME(
        code = "passive_income",
        title = "Пассивный доход в будущем",
        shortHint = "Регулярный доход от капитала",
        groupName = "Долгосрочная",
        repeatable = false,
        backendPortfolioClassId = 2,
        defaultTermYears = 15
    ),
    RETIREMENT(
        code = "retirement",
        title = "Достойная пенсия",
        shortHint = "Привычный уровень жизни на пенсии",
        groupName = "Долгосрочная",
        repeatable = false,
        backendPortfolioClassId = 1,
        defaultTermYears = 15
    ),
    CAPITAL_PRESERVE(
        code = "capital_preserve",
        title = "Сохранить и приумножить капитал",
        shortHint = "Защита накоплений от инфляции",
        groupName = "Долгосрочная",
        repeatable = false,
        backendPortfolioClassId = 3,
        defaultTermYears = 10
    ),
    LEGACY(
        code = "legacy",
        title = "Наследство / защита семьи",
        shortHint = "Передача капитала близким",
        groupName = "Долгосрочная",
        repeatable = false,
        backendPortfolioClassId = 11,
        defaultTermYears = 15
    ),
    CHILD_EDUCATION(
        code = "child_education",
        title = "Образование ребёнка",
        shortHint = "Вуз и развитие без нагрузки на бюджет",
        groupName = "Семья",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 10
    ),
    APARTMENT(
        code = "apartment",
        title = "Квартира",
        shortHint = "Покупка новой или расширение жилья",
        groupName = "Недвижимость",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 5
    ),
    COUNTRY_HOUSE(
        code = "country_house",
        title = "Загородный дом",
        shortHint = "Собственный дом или участок",
        groupName = "Недвижимость",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 7
    ),
    MORTGAGE_DOWN_PAYMENT(
        code = "mortgage_down_payment",
        title = "Первый взнос на ипотеку",
        shortHint = "Накопить стартовую сумму для покупки",
        groupName = "Недвижимость",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 3
    ),
    RELOCATION(
        code = "relocation",
        title = "Переезд",
        shortHint = "Финансовый запас для смены города или страны",
        groupName = "Образ жизни",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 2
    ),
    RENOVATION(
        code = "renovation",
        title = "Ремонт",
        shortHint = "Обновление интерьера и обустройство",
        groupName = "Недвижимость",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 1
    ),
    TRAVEL(
        code = "travel",
        title = "Путешествие",
        shortHint = "Отпуск мечты или регулярные поездки",
        groupName = "Образ жизни",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 1
    ),
    CAR(
        code = "car",
        title = "Автомобиль",
        shortHint = "Покупка или обновление машины",
        groupName = "Образ жизни",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 2
    ),
    WEDDING_EVENT(
        code = "wedding_event",
        title = "Свадьба / событие",
        shortHint = "Важное семейное торжество",
        groupName = "Образ жизни",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 1
    ),
    CAPITAL(
        code = "capital",
        title = "Крупный капитал",
        shortHint = "Накопить целевую сумму на будущее",
        groupName = "Финансы",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 10
    ),
    BUSINESS(
        code = "business",
        title = "Свой бизнес",
        shortHint = "Стартовый капитал для проекта",
        groupName = "Финансы",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 3
    ),
    CUSTOM(
        code = "custom",
        title = "Своя цель",
        shortHint = "Любая индивидуальная финансовая цель",
        groupName = "Прочее",
        repeatable = true,
        backendPortfolioClassId = 4,
        defaultTermYears = 3
    )
}

enum class GoalPriority(val code: String, val label: String) {
    HIGH("high", "Высокий"),
    MEDIUM("medium", "Средний"),
    LOW("low", "Низкий")
}

enum class GoalFlowSubStep {
    AI_SUGGESTIONS,
    CATALOG,
    EDIT_GOAL,
    SUMMARY
}

data class GoalSuggestion(
    val id: String,
    val type: GoalCategoryType,
    val reasonRule: String,
    val headline: String,
    val description: String,
    val athenaPrompt: String,
    val isSimpleYesNo: Boolean,
    val previewGoal: DraftGoal,
    val linkedChildId: Long? = null,
    val childGoals: List<DraftGoal> = emptyList()
) {
    val effectiveGoals: List<DraftGoal>
        get() = childGoals.ifEmpty { listOf(previewGoal) }

    val isMultiChildEducation: Boolean
        get() = type == GoalCategoryType.CHILD_EDUCATION && childGoals.size > 1
}

data class GoalDetails(
    val startAgeText: String = "",
    val childId: Long? = null,
    val childName: String = "",
    val childAge: Int? = null,
    val educationStartAgeText: String = "18",
    val educationFormat: String = "unknown", // "own_city" | "other_city" | "abroad" | "unknown"
    val includeLiving: Boolean = false,
    val city: String = "",
    val propertyType: String = "any", // "new" | "resale" | "any"
    val rooms: String = "", // "studio" | "1" | "2" | "3" | "4+"
    val areaSqmText: String = "",
    val withMortgage: String = "unknown", // "yes" | "no" | "unknown"
    val landOwned: Boolean = false,
    val landAreaSotkaText: String = "",
    val propertyPriceText: String = "",
    val downPaymentPct: Int = 20,
    val destination: String = "",
    val travelersText: String = "2",
    val isRecurring: Boolean = false,
    val carModel: String = "",
    val tradeInAmountText: String = "",
    val businessIndustry: String = "",
    val businessReserveText: String = "",
    val renovationType: String = "capital", // "cosmetic" | "capital" | "design"
    val eventType: String = "wedding", // "wedding" | "anniversary" | "other"
    val guestsText: String = "",
    val description: String = ""
)
