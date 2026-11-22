package com.example.ui.onboarding.risk

import com.example.data.model.PortfolioClassDto
import com.example.data.model.RiskOptionV2
import com.example.data.model.RiskProfileExplanationDto
import com.example.data.model.RiskProfileResultDto
import com.example.data.model.RiskQuestionV2
import com.example.data.model.RiskQuestionnaireV2
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.goals.GoalCategoryType
import kotlin.math.roundToInt

/**
 * Risk profile domain helper aligned with live BankFuture ПФП (`finam-risk-v1`, id = 1).
 * Note: In live authenticated flows the backend computes the authoritative risk profile
 * from questionnaire answers + client financial capacity. Local evaluation is used strictly
 * for offline preview mode or as a fallback when network evaluation is unavailable.
 */
object RiskProfileAdvisor {

    const val QUESTIONNAIRE_ID = 1
    const val QUESTIONNAIRE_CODE = "finam-risk-v1"

    val FINAM_RISK_V1_QUESTIONNAIRE: RiskQuestionnaireV2 = RiskQuestionnaireV2(
        id = QUESTIONNAIRE_ID,
        code = QUESTIONNAIRE_CODE,
        name = "Финам риск-профиль v1",
        description = "BaseScore + BehaviorScore методика для целей финплана.",
        questions = listOf(
            RiskQuestionV2(
                code = "drawdown_reaction",
                title = "Если стоимость портфеля временно снизится на 20%, какая реакция будет наиболее вероятной?",
                description = "Оценивает устойчивость к краткосрочным просадкам.",
                helpText = "Нужен для оценки риска панических действий при волатильности.",
                sortOrder = 1,
                options = listOf(
                    RiskOptionV2("a1", "Это нормальная часть рынка; вероятно, будут куплены активы по более низким ценам.", 1),
                    RiskOptionV2("a2", "Возникнет дискомфорт, но стратегия, скорее всего, будет сохранена.", 2),
                    RiskOptionV2("a3", "Появится сильное желание сократить риск и перевести часть средств в защитные инструменты.", 3),
                    RiskOptionV2("a4", "Возникнет желание как можно быстрее выйти из рискованных активов.", 4)
                )
            ),
            RiskQuestionV2(
                code = "uncertainty_attitude",
                title = "Как клиент обычно относится к ситуациям, где результат заранее неясен, но потенциально выгоден?",
                description = "Показывает отношение к неопределенности.",
                helpText = "Помогает подобрать риск так, чтобы стратегия была психологически переносимой.",
                sortOrder = 2,
                options = listOf(
                    RiskOptionV2("a1", "Неопределенность воспринимается как возможность для роста.", 1),
                    RiskOptionV2("a2", "Неопределенность принимается, если есть понятный план действий.", 2),
                    RiskOptionV2("a3", "Неопределенность переносится тяжело, даже если выгода выглядит разумной.", 3),
                    RiskOptionV2("a4", "Предпочтение почти всегда отдается предсказуемому результату, даже при более низкой доходности.", 4)
                )
            ),
            RiskQuestionV2(
                code = "investment_success_benchmark",
                title = "Что для клиента важнее всего при оценке успеха портфеля?",
                description = "Фиксирует приоритет: рост, баланс или сохранность.",
                helpText = "Нужно для согласования ожидаемой доходности и допустимых колебаний.",
                sortOrder = 3,
                options = listOf(
                    RiskOptionV2("a1", "Максимально возможная доходность и шанс обогнать рынок.", 1),
                    RiskOptionV2("a2", "Рост капитала выше инфляции при принятии заметных колебаний.", 2),
                    RiskOptionV2("a3", "Достижение личной финансовой цели без излишнего стресса.", 3),
                    RiskOptionV2("a4", "Сохранность капитала и спокойствие важнее, чем потенциально высокая доходность.", 4)
                )
            ),
            RiskQuestionV2(
                code = "social_comparison_reaction",
                title = "Если знакомые или медиа сообщают о более высокой доходности других стратегий, что происходит чаще всего?",
                description = "Измеряет склонность к импульсивным сменам стратегии.",
                helpText = "Снижает риск FOMO-решений в неподходящий момент.",
                sortOrder = 4,
                options = listOf(
                    RiskOptionV2("a1", "Возникнет желание быстро изменить стратегию и догнать результат.", 1),
                    RiskOptionV2("a2", "Интерес к пересмотру стратегии появляется, но решения принимаются не сразу.", 2),
                    RiskOptionV2("a3", "Сравнение неприятно, но собственная стратегия важнее чужих результатов.", 3),
                    RiskOptionV2("a4", "Чужие результаты почти не влияют; важнее соответствие портфеля своим целям.", 4)
                )
            ),
            RiskQuestionV2(
                code = "management_involvement",
                title = "Какой формат управления портфелем кажется наиболее комфортным?",
                description = "Показывает комфортный уровень вовлеченности.",
                helpText = "Нужно для выбора стратегии, которую клиент сможет дисциплинированно удерживать.",
                sortOrder = 5,
                options = listOf(
                    RiskOptionV2("a1", "Активное участие, самостоятельные решения, готовность менять структуру портфеля.", 1),
                    RiskOptionV2("a2", "Периодический пересмотр и участие в ключевых решениях.", 2),
                    RiskOptionV2("a3", "Следование заранее согласованной стратегии с редкими корректировками.", 3),
                    RiskOptionV2("a4", "Максимально спокойный режим, где изменения происходят по заранее установленным правилам.", 4)
                )
            ),
            RiskQuestionV2(
                code = "calmness_tradeoff",
                title = "Готов ли клиент отказаться от части потенциальной доходности ради большей предсказуемости результата?",
                description = "Определяет ценность предсказуемости относительно доходности.",
                helpText = "Позволяет отстроить баланс доходности и стабильности.",
                sortOrder = 6,
                options = listOf(
                    RiskOptionV2("a1", "Нет, приоритет — использовать максимум возможностей роста.", 1),
                    RiskOptionV2("a2", "Лишь в ограниченной степени.", 2),
                    RiskOptionV2("a3", "Да, если это заметно снижает вероятность сильной просадки.", 3),
                    RiskOptionV2("a4", "Да, спокойствие и понятность структуры портфеля имеют высокий приоритет.", 4)
                )
            ),
            RiskQuestionV2(
                code = "post_loss_behavior",
                title = "Если выбранная инвестиционная идея оказывается неудачной, какая реакция ближе всего клиенту?",
                description = "Показывает поведение после ошибки или убытка.",
                helpText = "Критично для оценки устойчивости стратегии в стресс-сценариях.",
                sortOrder = 7,
                options = listOf(
                    RiskOptionV2("a1", "Готовность быстро принять новый риск и компенсировать потери.", 1),
                    RiskOptionV2("a2", "Анализ ошибки и поиск нового решения с сохранением общей склонности к риску.", 2),
                    RiskOptionV2("a3", "После ошибки хочется действовать осторожнее и снижать риск.", 3),
                    RiskOptionV2("a4", "После ошибки надолго пропадает готовность принимать существенные колебания капитала.", 4)
                )
            ),
            RiskQuestionV2(
                code = "investment_experience",
                title = "Какой у клиента опыт инвестирования?",
                description = "Оценивает практический опыт инвестирования клиента.",
                helpText = "Низкий опыт усиливает потребность в защите и снижает допустимый риск портфеля.",
                sortOrder = 8,
                options = listOf(
                    RiskOptionV2("a1", "Продвинутый: есть самостоятельный опыт инвестиций в разные инструменты и понимание рыночных рисков.", 1),
                    RiskOptionV2("a2", "Средний: есть практика инвестиций, но без глубокого опыта сложных инструментов.", 2),
                    RiskOptionV2("a3", "Небольшой: ограниченный опыт с базовыми инструментами (депозит, фонды, ИИС).", 3),
                    RiskOptionV2("a4", "Нет опыта: ранее почти не инвестировал или только начинает.", 4)
                )
            )
        )
    )

    fun orderedQuestions(questionnaire: RiskQuestionnaireV2?): List<RiskQuestionV2> {
        val base = questionnaire?.questions?.takeIf { it.isNotEmpty() }
            ?: FINAM_RISK_V1_QUESTIONNAIRE.questions
        return base.sortedBy { it.sortOrder ?: 0 }
    }

    fun isQuestionnaireComplete(
        questionnaire: RiskQuestionnaireV2?,
        answers: Map<String, String>
    ): Boolean {
        val questions = orderedQuestions(questionnaire)
        if (questions.isEmpty()) return false
        return questions.all { q -> !answers[q.code].isNullOrBlank() }
    }

    fun firstUnansweredIndex(
        questionnaire: RiskQuestionnaireV2?,
        answers: Map<String, String>
    ): Int {
        val questions = orderedQuestions(questionnaire)
        val idx = questions.indexOfFirst { answers[it.code].isNullOrBlank() }
        return if (idx >= 0) idx else 0
    }

    fun foldToThreeLevels(extended: String?): String = when (extended?.uppercase()) {
        "CONSERVATIVE", "MODERATELY_CONSERVATIVE" -> "CONSERVATIVE"
        "AGGRESSIVE", "MODERATELY_AGGRESSIVE" -> "AGGRESSIVE"
        else -> "BALANCED"
    }

    fun labelRu(code: String?): String = when (code?.uppercase()) {
        "CONSERVATIVE" -> "Консервативный"
        "MODERATELY_CONSERVATIVE" -> "Умеренно-консервативный"
        "BALANCED" -> "Сбалансированный"
        "MODERATELY_AGGRESSIVE" -> "Умеренно-агрессивный"
        "AGGRESSIVE" -> "Агрессивный"
        else -> "Сбалансированный"
    }

    fun descriptionRu(code: String?): String = when (code?.uppercase()) {
        "CONSERVATIVE" -> "Минимальная волатильность, приоритет сохранности капитала, депозитов и защитных облигаций."
        "MODERATELY_CONSERVATIVE" -> "Защита капитала с умеренной долей доходных облигаций и дивидендных инструментов."
        "BALANCED" -> "Оптимальный баланс роста и умеренных колебаний на средне- и долгосрочном горизонте."
        "MODERATELY_AGGRESSIVE" -> "Повышенная доля акций и стратегий роста при готовности спокойно пережидать просадки."
        "AGGRESSIVE" -> "Максимальный потенциал долгосрочного роста капитала за счёт высокой доли акций и рыночных активов."
        else -> "Оптимальное соотношение доходности и риска для долгосрочных целей."
    }

    /**
     * Resolves goal_type_id dynamically from GET /api/pfp/portfolios/classes when available,
     * preserving documented fixed IDs (2 PASSIVE_INCOME, 3 INVESTMENT, 5 LIFE, 7 FIN_RESERVE,
     * 8 RENT, 11 INHERITANCE).
     */
    fun resolveGoalTypeId(
        category: GoalCategoryType,
        portfolioClasses: List<PortfolioClassDto>,
        fallbackId: Int = category.backendPortfolioClassId
    ): Int {
        if (portfolioClasses.isEmpty()) return fallbackId
        val byCode = portfolioClasses.associateBy { it.code.orEmpty().trim().uppercase() }
        val matchByCode: Int? = when (category) {
            GoalCategoryType.RETIREMENT ->
                byCode["PENSION"]?.id ?: byCode["PASSIVE_INCOME"]?.id
            GoalCategoryType.PASSIVE_INCOME ->
                byCode["PASSIVE_INCOME"]?.id
            GoalCategoryType.LEGACY ->
                byCode["INHERITANCE"]?.id
            GoalCategoryType.APARTMENT,
            GoalCategoryType.COUNTRY_HOUSE,
            GoalCategoryType.MORTGAGE_DOWN_PAYMENT,
            GoalCategoryType.RENOVATION ->
                byCode["REAL_ESTATE"]?.id ?: byCode["HOUSING"]?.id ?: byCode["INVESTMENT"]?.id
            GoalCategoryType.CHILD_EDUCATION ->
                byCode["EDUCATION"]?.id ?: byCode["INVESTMENT"]?.id
            GoalCategoryType.CAPITAL_PRESERVE,
            GoalCategoryType.TRAVEL,
            GoalCategoryType.CAR,
            GoalCategoryType.WEDDING_EVENT,
            GoalCategoryType.CAPITAL,
            GoalCategoryType.BUSINESS,
            GoalCategoryType.CUSTOM ->
                byCode["OTHER"]?.id ?: byCode["INVESTMENT"]?.id
        }
        return matchByCode ?: fallbackId
    }

    /**
     * Local capacity + behavior preview matching experimental BankFuture PFP spec §3.
     * Used exclusively in offline local preview mode or if network evaluate fails.
     */
    fun evaluateLocalFallback(
        state: OnboardingFormState,
        answers: Map<String, String>,
        isGuestCapped: Boolean = false
    ): Pair<RiskProfileResultDto, RiskProfileExplanationDto> {
        val questions = orderedQuestions(state.questionnaire)
        val scores = questions.mapNotNull { q ->
            optionScore(answers[q.code])
        }
        val behaviorScore = if (scores.isNotEmpty()) scores.average() else 2.5
        val behaviorCoef = (1.45 - 0.2 * behaviorScore).coerceIn(0.65, 1.25)

        val primaryGoal = state.goals.firstOrNull { it.goalTypeId != 7 && it.goalTypeId != 5 }
            ?: state.goals.firstOrNull()
        val termMonths = primaryGoal?.termMonths ?: 60

        val termScore = when {
            termMonths <= 12 -> 1.95
            termMonths <= 36 -> 2.25
            termMonths <= 84 -> 2.55
            termMonths <= 180 -> 2.85
            else -> 3.15
        }

        val hasFinancials = state.householdMonthlyIncome > 0.0 || state.assetsTotal > 0.0
        val baseScore = if (!hasFinancials) {
            termScore
        } else {
            val debtRatio = if (state.householdMonthlyIncome > 0.0) {
                (state.creditMonthlyTotal / state.householdMonthlyIncome).coerceIn(0.0, 1.0)
            } else 0.0
            val debtScore = when {
                debtRatio <= 0.1 -> 4.0
                debtRatio <= 0.25 -> 3.3
                debtRatio <= 0.4 -> 2.5
                else -> 1.6
            }
            val freeFlowRatio = if (state.householdMonthlyIncome > 0.0) {
                (state.freeMonthlyCashflow / state.householdMonthlyIncome).coerceIn(-0.5, 1.0)
            } else 0.0
            val flowScore = when {
                freeFlowRatio >= 0.35 -> 4.0
                freeFlowRatio >= 0.20 -> 3.4
                freeFlowRatio >= 0.05 -> 2.6
                else -> 1.6
            }
            val reserveMonths = if (state.totalMonthlyExpenses > 0.0) {
                state.liquidCapitalTotal / state.totalMonthlyExpenses
            } else 0.0
            val reserveScore = when {
                reserveMonths >= 6.0 -> 4.0
                reserveMonths >= 3.0 -> 3.2
                reserveMonths >= 1.0 -> 2.4
                else -> 1.8
            }
            val housingScore = if (state.assets.any { it.amount > 0.0 && it.ownershipType != "PLEDGED" }) 3.8 else 2.6
            val dependentsScore = when (state.children.size) {
                0 -> 3.8
                1 -> 3.1
                else -> 2.5
            }
            val incomeStabilityScore = when (state.employmentType) {
                "employed" -> 3.6
                "business" -> 3.0
                else -> 3.2
            }
            (termScore * 0.30 +
                debtScore * 0.20 +
                flowScore * 0.15 +
                reserveScore * 0.15 +
                housingScore * 0.10 +
                dependentsScore * 0.05 +
                incomeStabilityScore * 0.05)
                .coerceIn(1.2, 4.3)
        }

        val cap = if (isGuestCapped) 2.6 else Double.MAX_VALUE
        val rawProduct = baseScore * behaviorCoef
        val finalScore = minOf(rawProduct, cap) + 0.10

        val extended = when {
            finalScore <= 1.45 -> "CONSERVATIVE"
            finalScore <= 2.46 -> "MODERATELY_CONSERVATIVE"
            finalScore <= 3.15 -> "BALANCED"
            finalScore <= 3.75 -> "MODERATELY_AGGRESSIVE"
            else -> "AGGRESSIVE"
        }
        val threeLevel = foldToThreeLevels(extended)

        val baseRounded = (baseScore * 100.0).roundToInt() / 100.0
        val behaviorRounded = (behaviorScore * 100.0).roundToInt() / 100.0
        val coefRounded = (behaviorCoef * 100.0).roundToInt() / 100.0
        val finalRounded = (finalScore * 100.0).roundToInt() / 100.0

        val firstQ = questions.firstOrNull()
        val q1AnswerCode = firstQ?.let { answers[it.code] }
        val q1Label = firstQ?.options?.firstOrNull { it.code == q1AnswerCode }?.label

        val factors = buildList {
            add("Базовая финансовая ёмкость риска: $baseRounded по внутренней шкале")
            add("Поведенческий блок: $behaviorRounded (коэф. $coefRounded) — учитывает реакцию на просадки и неопределённость")
            add("Итоговый скоринг после корректировки: $finalRounded")
            if (!q1Label.isNullOrBlank()) {
                add("Ключевой поведенческий сигнал: «$q1Label»")
            }
        }
        val recs = listOf(
            "Поддерживайте ликвидный финансовый резерв в консервативных инструментах отдельно от долгосрочных целей.",
            "Регулярные ежемесячные пополнения сглаживают рыночную волатильность на выбранном горизонте.",
            "Пересматривайте риск-профиль раз в год или при изменении дохода, состава семьи и крупных обязательств."
        )
        val explanation = RiskProfileExplanationDto(
            version = "v2",
            title = "Пояснение по риск-профилю клиента",
            summary = "Итоговый риск-профиль (опорная цель) определён как ${labelRu(extended)} с учётом финансовой ёмкости и ответов на 8 вопросов анкеты.",
            keyFactors = factors,
            recommendations = recs,
            caution = "Пояснение носит информационный характер и не является гарантией доходности."
        )
        val resultDto = RiskProfileResultDto(
            riskProfile = threeLevel,
            riskProfileExtended = extended,
            questionnaireVersionId = state.questionnaire?.id ?: QUESTIONNAIRE_ID,
            questionnaireVersionCode = state.questionnaire?.code ?: QUESTIONNAIRE_CODE,
            baseScore = baseRounded,
            behaviorScore = behaviorRounded,
            behaviorCoefficient = coefRounded,
            finalScore = finalRounded,
            maxFinalScoreByCapacity = if (isGuestCapped) 2.6 else null,
            explanation = explanation
        )
        return resultDto to explanation
    }

    private fun optionScore(code: String?): Double? = when (code?.trim()?.lowercase()) {
        "a1" -> 1.0
        "a2" -> 2.0
        "a3" -> 3.0
        "a4" -> 4.0
        else -> null
    }
}
