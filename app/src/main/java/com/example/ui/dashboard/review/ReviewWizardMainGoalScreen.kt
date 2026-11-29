package com.example.ui.dashboard.review

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class MainGoalStoryCategory {
    REAL_ESTATE,
    MORTGAGE_DOWN_PAYMENT,
    RENOVATION,
    AUTO,
    EDUCATION,
    TRAVEL,
    INVESTMENT,
    RENT,
    INHERITANCE,
    OTHER
}

data class MainGoalStoryDetails(
    val category: MainGoalStoryCategory,
    val goalName: String,
    val badgeTag: String,
    val headline: String,
    val horizonMonths: Int,
    val horizonYears: Int,
    val horizonPhrase: String,
    val targetYear: Int,
    val todayCost: Double,
    val futureTarget: Double,
    val inflationDelta: Double,
    val inflationPct: Double,
    val hasInflationBridge: Boolean,
    val initialCapital: Double,
    val monthlyReplenishment: Double,
    val totalPersonalDeposits: Double,
    val yieldPct: Double,
    val estimatedMonthlyRent: Double?,
    val growthMultiplier: Double?,
    val shareOfPlanMonthlyPct: Int,
    val showShareOfPlan: Boolean,
    val breakdown: CompoundGrowthBreakdown,
    val nonWalletPct: Int,
    val riskProfileCode: String,
    val riskProfileLabel: String,
    val portfolioTitle: String,
    val portfolioInstruments: List<Pair<String, Int>>,
    val equitySharePct: Int,
    val isShortHorizon: Boolean
)

/**
 * Pure-JVM classifier, calculator, and editorial copy formatter for all non-reserve, non-life,
 * non-pension/passive-income goals (Real Estate, Auto, Education, Travel, Investment Growth,
 * Rent Income, Inheritance, and custom dream goals).
 */
object MainGoalStoryFormatter {

    fun classifyCategory(
        goalName: String,
        goalTypeId: Int,
        goalType: String? = null
    ): MainGoalStoryCategory {
        val typeUpper = goalType.orEmpty().uppercase(Locale.ROOT)
        val lower = goalName.trim().lowercase(Locale.ROOT)
        return when {
            typeUpper == "RENT" || goalTypeId == 8 || "рент" in lower -> MainGoalStoryCategory.RENT
            typeUpper == "INHERITANCE" || goalTypeId == 11 || "наследств" in lower -> MainGoalStoryCategory.INHERITANCE
            typeUpper == "INVESTMENT" || goalTypeId == 3 ||
                "сохранить и приумнож" in lower || "приумнож" in lower ||
                "накопление капитала" in lower || lower == "инвестиции" -> MainGoalStoryCategory.INVESTMENT
            "первый взнос" in lower || "первоначальный взнос" in lower || "ипотек" in lower ->
                MainGoalStoryCategory.MORTGAGE_DOWN_PAYMENT
            "ремонт" in lower -> MainGoalStoryCategory.RENOVATION
            "квартир" in lower || "дом" in lower || "недвиж" in lower || "жиль" in lower || "участ" in lower || "дач" in lower ->
                MainGoalStoryCategory.REAL_ESTATE
            "авто" in lower || "машин" in lower || "мотоцикл" in lower -> MainGoalStoryCategory.AUTO
            "образов" in lower || "обучен" in lower || "вуз" in lower || "университ" in lower || "школ" in lower ->
                MainGoalStoryCategory.EDUCATION
            "путешеств" in lower || "отпуск" in lower || "поездк" in lower || "тур" in lower ->
                MainGoalStoryCategory.TRAVEL
            else -> MainGoalStoryCategory.OTHER
        }
    }

    fun resolveDetails(
        goalStep: PresentationGoalStep,
        goalDto: CalculatedGoalResultDto?,
        overview: PlanMonthlyOverview
    ): MainGoalStoryDetails {
        val draft = goalStep.draft
        val category = classifyCategory(
            goalName = draft.goalName,
            goalTypeId = goalDto?.goalTypeId ?: draft.goalTypeId,
            goalType = goalDto?.goalType
        )
        val horizonMonths = draft.termMonths.coerceAtLeast(6)
        val horizonYears = (horizonMonths / 12.0).roundToInt().coerceAtLeast(1)
        val horizonPhrase = formatTermPhrase(horizonMonths)
        val targetYear = PresentationInsightsEngine.targetYearForMonths(horizonMonths)

        val initialCapital = draft.initialCapital.coerceAtLeast(0.0)
        val monthlyReplenishment = draft.monthlyReplenishment.coerceAtLeast(0.0)
        val futureTarget = draft.projectedCapital.coerceAtLeast(0.0)
        val todayCost = (goalDto?.financials?.costInitial
            ?: goalDto?.summary?.targetAmountInitial
            ?: draft.targetAmountInitial.takeIf { it > 0.0 }
            ?: futureTarget).coerceAtLeast(0.0)

        val impliedInfl = if (todayCost > 0.0 && futureTarget > todayCost * 1.02 && horizonMonths >= 12) {
            ((futureTarget / todayCost).pow(12.0 / horizonMonths.toDouble()) - 1.0) * 100.0
        } else {
            null
        }
        val inflationPct = (goalStep.inflationRatePercent
            ?: goalDto?.summary?.inflationRate
            ?: goalDto?.financials?.inflationAnnualPercent
            ?: impliedInfl)?.takeIf { it in 0.5..30.0 } ?: 5.6

        val isPurchaseLike = category !in setOf(
            MainGoalStoryCategory.INVESTMENT,
            MainGoalStoryCategory.RENT
        )
        val inflationDelta = (futureTarget - todayCost).coerceAtLeast(0.0)
        val hasInflationBridge = isPurchaseLike && todayCost > 0.0 && futureTarget > todayCost * 1.025

        val yieldPct = (goalDto?.summary?.accumulationYieldPercent
            ?: goalDto?.summary?.portfolioYieldAnnual
            ?: draft.effectiveYieldPercent.takeIf { it > 0.0 })
            ?.takeIf { it in 1.0..40.0 } ?: 14.0

        val estimatedMonthlyRent = if (category == MainGoalStoryCategory.RENT) {
            goalDto?.summary?.projectedMonthlyIncome?.takeIf { it > 0.0 }
                ?: goalDto?.summary?.desiredMonthlyIncome?.takeIf { it > 0.0 }
                ?: goalStep.desiredMonthlyIncomeInitial?.takeIf { it > 0.0 }
                ?: ((futureTarget.takeIf { it > 0.0 } ?: initialCapital) * (yieldPct / 100.0) / 12.0)
                    .roundToLong()
                    .toDouble()
                    .takeIf { it > 0.0 }
        } else {
            null
        }

        val totalPersonalDeposits = (initialCapital + monthlyReplenishment * horizonMonths).coerceAtLeast(0.0)
        val growthMultiplier = if (totalPersonalDeposits > 0.0 && futureTarget > totalPersonalDeposits * 1.08) {
            futureTarget / totalPersonalDeposits
        } else {
            null
        }

        val breakdown = PresentationInsightsEngine.computeCompoundBreakdown(draft)
        val nonWalletPct = (breakdown.marketPct + breakdown.statePct).coerceIn(0, 100)

        val riskProfileCode = (goalDto?.riskProfileExtended
            ?: goalDto?.riskProfile
            ?: draft.riskProfile)
            .ifBlank { "BALANCED" }
        val riskProfileLabel = RiskProfileAdvisor.labelRu(riskProfileCode)

        val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
            ?.takeIf { it.isNotBlank() && !it.equals("Основной инвестиционный счёт", ignoreCase = true) }
            ?: "Инвестиционный портфель «$riskProfileLabel»"

        val rawInstruments = goalDto?.let {
            PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
                .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
        }.orEmpty()

        val equitySharePct = rawInstruments
            .filter { inst ->
                val raw = "${inst.name.orEmpty()} ${inst.productType.orEmpty()}".lowercase(Locale.ROOT)
                "акци" in raw || "stock" in raw || "equit" in raw
            }
            .sumOf { it.share ?: 0.0 }
            .roundToInt()

        val portfolioInstruments = rawInstruments
            .mapNotNull { line ->
                val title = line.name?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val share = line.share?.roundToInt()?.coerceIn(1, 100) ?: return@mapNotNull null
                title to share
            }
            .groupBy { it.first }
            .map { (name, items) -> name to items.sumOf { it.second }.coerceAtMost(100) }
            .sortedByDescending { it.second }
            .take(5)

        val goalShare = overview.goalShares.firstOrNull { it.goalIndex == draft.goalIndex }
        val sharePct = goalShare?.shareOfMonthlyPct ?: 0
        val showShareOfPlan = overview.goalsCount >= 2 && sharePct in 1..99 && monthlyReplenishment > 0.0

        val badgeTag = badgeFor(category)
        val headline = buildHeadline(
            category = category,
            goalName = draft.goalName,
            targetYear = targetYear,
            futureTarget = futureTarget,
            monthlyRent = estimatedMonthlyRent
        )

        return MainGoalStoryDetails(
            category = category,
            goalName = draft.goalName,
            badgeTag = badgeTag,
            headline = headline,
            horizonMonths = horizonMonths,
            horizonYears = horizonYears,
            horizonPhrase = horizonPhrase,
            targetYear = targetYear,
            todayCost = todayCost,
            futureTarget = futureTarget,
            inflationDelta = inflationDelta,
            inflationPct = inflationPct,
            hasInflationBridge = hasInflationBridge,
            initialCapital = initialCapital,
            monthlyReplenishment = monthlyReplenishment,
            totalPersonalDeposits = totalPersonalDeposits,
            yieldPct = yieldPct,
            estimatedMonthlyRent = estimatedMonthlyRent,
            growthMultiplier = growthMultiplier,
            shareOfPlanMonthlyPct = sharePct,
            showShareOfPlan = showShareOfPlan,
            breakdown = breakdown,
            nonWalletPct = nonWalletPct,
            riskProfileCode = riskProfileCode,
            riskProfileLabel = riskProfileLabel,
            portfolioTitle = portfolioTitle,
            portfolioInstruments = portfolioInstruments,
            equitySharePct = equitySharePct,
            isShortHorizon = horizonMonths <= 36
        )
    }

    fun badgeFor(category: MainGoalStoryCategory): String = when (category) {
        MainGoalStoryCategory.REAL_ESTATE -> "АФИНА • СВОЯ НЕДВИЖИМОСТЬ"
        MainGoalStoryCategory.MORTGAGE_DOWN_PAYMENT -> "АФИНА • ПЕРВЫЙ ВЗНОС"
        MainGoalStoryCategory.RENOVATION -> "АФИНА • ДОМ И УЮТ"
        MainGoalStoryCategory.AUTO -> "АФИНА • АВТО БЕЗ ПЕРЕПЛАТ"
        MainGoalStoryCategory.EDUCATION -> "АФИНА • БУДУЩЕЕ ДЕТЕЙ"
        MainGoalStoryCategory.TRAVEL -> "АФИНА • ПУТЕШЕСТВИЕ ПО ПЛАНУ"
        MainGoalStoryCategory.INVESTMENT -> "АФИНА • РОСТ КАПИТАЛА"
        MainGoalStoryCategory.RENT -> "АФИНА • РЕНТНЫЙ ПОТОК"
        MainGoalStoryCategory.INHERITANCE -> "АФИНА • СЕМЕЙНОЕ НАСЛЕДСТВО"
        MainGoalStoryCategory.OTHER -> "АФИНА • ВАША ФИНАНСОВАЯ ЦЕЛЬ"
    }

    fun buildHeadline(
        category: MainGoalStoryCategory,
        goalName: String,
        targetYear: Int,
        futureTarget: Double,
        monthlyRent: Double?
    ): String {
        val cleanName = goalName.trim().ifBlank { "Ваша цель" }
        return when (category) {
            MainGoalStoryCategory.REAL_ESTATE ->
                "$cleanName к $targetYear году — точный маршрут, а не «когда-нибудь»."
            MainGoalStoryCategory.MORTGAGE_DOWN_PAYMENT ->
                "Первый взнос к $targetYear году — чтобы зайти в ипотеку на сильных условиях."
            MainGoalStoryCategory.RENOVATION ->
                "$cleanName в $targetYear году — без кредиток и замороженной стройки."
            MainGoalStoryCategory.AUTO ->
                "$cleanName без переплат по автокредиту — за счёт работающего капитала."
            MainGoalStoryCategory.EDUCATION ->
                "$cleanName к $targetYear году — спокойный старт без срочного поиска денег."
            MainGoalStoryCategory.TRAVEL ->
                "$cleanName к $targetYear году — отдых, на который ваши деньги уже поработали."
            MainGoalStoryCategory.INVESTMENT ->
                "Приумножаем ваш капитал до ${OnboardingFormatters.formatRub(futureTarget)} к $targetYear году."
            MainGoalStoryCategory.RENT -> {
                if (monthlyRent != null && monthlyRent > 0.0) {
                    "Ваш капитал работает и приносит ${OnboardingFormatters.formatRub(monthlyRent)}/мес регулярной ренты."
                } else {
                    "Капитал, который приносит регулярную ренту без продажи активов."
                }
            }
            MainGoalStoryCategory.INHERITANCE ->
                "Семейный капитал ${OnboardingFormatters.formatRub(futureTarget)} — фундамент для следующего поколения."
            MainGoalStoryCategory.OTHER ->
                "«$cleanName» к $targetYear году — план превращает желание в точную дату."
        }
    }

    fun buildPortfolioRiskNarrative(details: MainGoalStoryDetails): String {
        val normalized = details.riskProfileCode.uppercase(Locale.ROOT)
        return when {
            details.category == MainGoalStoryCategory.RENT -> {
                "Рентный портфель собран с фокусом на стабильный денежный поток: облигации и доходные активы генерируют регулярные купоны и выплаты, сохраняя тело капитала."
            }
            details.isShortHorizon -> {
                val equityNote = if (details.equitySharePct >= 15) {
                    " Умеренная доля акций (~${details.equitySharePct}%) помогает обгонять инфляцию, а за 6–12 месяцев до ${details.targetYear} года мы плавно переведём сумму в защитные активы."
                } else {
                    " Основной упор сделан на предсказуемость и сохранность суммы к ${details.targetYear} году."
                }
                "Горизонт цели короткий (${details.horizonPhrase}), поэтому портфель под профиль «${details.riskProfileLabel}» защищает капитал от резких просадок.$equityNote"
            }
            normalized.contains("CONSERVATIVE") -> {
                "Ваш профиль «${details.riskProfileLabel}» ставит на первое место спокойствие: основа портфеля — надёжные облигации и защитные инструменты, чтобы капитал ровно рос к ${details.targetYear} году."
            }
            normalized.contains("AGGRESSIVE") -> {
                "Ваш профиль «${details.riskProfileLabel}» позволяет дать капиталу максимум роста на горизонте ${details.horizonPhrase}: высокая доля акций ускоряет накопление и снижает ежемесячную нагрузку на бюджет."
            }
            else -> {
                "Ваш профиль «${details.riskProfileLabel}» держит золотую середину: акции обгоняют инфляцию на дистанции ${details.horizonPhrase}, а облигации сглаживают рыночные колебания."
            }
        }
    }

    fun formatRate(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.roundToInt()) < 0.05) {
            "${rounded.roundToInt()}%"
        } else {
            "${String.format(Locale.US, "%.1f", rounded).replace('.', ',')}%"
        }
    }

    fun formatTermPhrase(months: Int): String {
        val safe = months.coerceAtLeast(1)
        if (safe < 12) return "$safe мес."
        val years = safe / 12
        val rem = safe % 12
        val yearWord = when {
            years % 100 in 11..14 -> "лет"
            years % 10 == 1 -> "год"
            years % 10 in 2..4 -> "года"
            else -> "лет"
        }
        return if (rem in 3..9) "$years $yearWord $rem мес." else "$years $yearWord"
    }
}

/**
 * Redesigned editorial storytelling screen for all custom & purchase/growth/rent/legacy goals
 * (Real Estate, Auto, Education, Travel, Investment Growth, Rent, Inheritance, Other).
 */
@Composable
fun MainGoalStoryScreen(
    dashboard: ClientDashboardData,
    goalStep: PresentationGoalStep,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    overview: PlanMonthlyOverview,
    animateEntrance: Boolean,
    onStepRevealed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val draft = goalStep.draft
    val details = remember(goalStep, goalDto, overview) {
        MainGoalStoryFormatter.resolveDetails(
            goalStep = goalStep,
            goalDto = goalDto,
            overview = overview
        )
    }
    val questions = remember(dashboard, draft, allDrafts, overview, goalDto) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.MAIN_GOAL,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts,
            overview = overview
        )
    }

    val openingCopy = buildMainGoalOpeningCopy(details)
    val reveal = rememberAthenaPresentationChoreography(
        transitionKey = "main_goal_story_${goalStep.id}",
        messageLength = openingCopy.length,
        animateEntrance = animateEntrance,
        thinkingDurationMs = 620L,
        pauseAfterTextMs = 220L,
        charsPerTick = 3
    )

    val block1Alpha = remember(goalStep.id) { Animatable(if (animateEntrance) 0f else 1f) }
    val block2Alpha = remember(goalStep.id) { Animatable(if (animateEntrance) 0f else 1f) }
    val block3Alpha = remember(goalStep.id) { Animatable(if (animateEntrance) 0f else 1f) }

    LaunchedEffect(goalStep.id, reveal.isUiVisible, animateEntrance) {
        if (!reveal.isUiVisible) return@LaunchedEffect
        onStepRevealed()
        if (!animateEntrance) {
            block1Alpha.snapTo(1f)
            block2Alpha.snapTo(1f)
            block3Alpha.snapTo(1f)
            return@LaunchedEffect
        }
        val easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        launch { block1Alpha.animateTo(1f, tween(380, easing = easing)) }
        delay(100)
        launch { block2Alpha.animateTo(1f, tween(380, easing = easing)) }
        delay(100)
        launch { block3Alpha.animateTo(1f, tween(380, easing = easing)) }
    }

    val slidePx = with(LocalDensity.current) { 14.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_goal_story_screen_${goalStep.id}"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // BLOCK 1: Голос Афины (AI-first opening editorial narrative)
        AthenaPresentationVoiceCard(
            badgeTag = details.badgeTag,
            headline = details.headline,
            body = openingCopy,
            revealState = reveal,
            thinkingLabel = "Афина готовит расчёт и портфель для этой цели",
            accentBorder = true,
            cardTestTag = "main_goal_athena_voice_card"
        )

        AnimatedVisibility(
            visible = reveal.isUiVisible,
            enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 18 }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // BLOCK 2: Главный визуал — Формула цели + 3-колоночные параметры
                MainGoalFormulaAndParamsCard(
                    details = details,
                    modifier = Modifier.graphicsLayer {
                        alpha = block1Alpha.value
                        translationY = (1f - block1Alpha.value) * slidePx
                    }
                )

                // BLOCK 3: Из чего соберётся капитал + Активный контроль Афины
                MainGoalCapitalBuildAndControlCard(
                    details = details,
                    modifier = Modifier.graphicsLayer {
                        alpha = block2Alpha.value
                        translationY = (1f - block2Alpha.value) * slidePx
                    }
                )

                // BLOCK 4: Портфель под цель и риск-профиль + Q&A Афины
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = block3Alpha.value
                        translationY = (1f - block3Alpha.value) * slidePx
                    },
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MainGoalPortfolioCard(details = details)

                    AthenaQuickQaSection(
                        stepKey = goalStep.id,
                        questions = questions
                    )
                }
            }
        }
    }
}

@Composable
private fun MainGoalAthenaVoiceCard(
    details: MainGoalStoryDetails,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.2.dp, BrassSecondary.copy(alpha = 0.42f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_goal_athena_voice_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, BrassSecondary.copy(alpha = 0.72f), CircleShape)
                        .background(ParchmentGoldContainer)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_athena_avatar),
                        contentDescription = "Афина",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Text(
                    text = details.badgeTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.75.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = details.headline,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            Text(
                text = buildMainGoalOpeningCopy(details),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp
                ),
                color = CharcoalOnBackground.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun buildMainGoalOpeningCopy(details: MainGoalStoryDetails) = buildAnnotatedString {
    val inflStr = MainGoalStoryFormatter.formatRate(details.inflationPct)
    val yieldStr = MainGoalStoryFormatter.formatRate(details.yieldPct)
    when {
        details.category == MainGoalStoryCategory.RENT -> {
            val baseCap = details.futureTarget.takeIf { it > 0.0 } ?: details.initialCapital
            append("Капитал ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                append(OnboardingFormatters.formatRub(baseCap))
            }
            append(" работает в доходном портфеле под прогноз ~")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                append("$yieldStr год.")
            }
            if (details.estimatedMonthlyRent != null && details.estimatedMonthlyRent > 0.0) {
                append(" и приносит около ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                    append("${OnboardingFormatters.formatRub(details.estimatedMonthlyRent)}/мес")
                }
                append(" без продажи самих активов.")
            } else {
                append(" — вы получаете регулярный денежный поток, сохраняя основу капитала.")
            }
        }

        details.category == MainGoalStoryCategory.INVESTMENT -> {
            append("На горизонте ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                append(details.horizonPhrase)
            }
            append(" ваши деньги не лежат без дела, а работают под прогнозную доходность ~")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                append("$yieldStr год.")
            }
            append(" К ${details.targetYear} году капитал вырастает до ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                append(OnboardingFormatters.formatRub(details.futureTarget))
            }
            append(" — сложный процент берёт на себя значительную часть работы.")
        }

        details.category == MainGoalStoryCategory.INHERITANCE -> {
            append("За ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                append(details.horizonPhrase)
            }
            append(" мы системно собираем целевой семейный капитал ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                append(OnboardingFormatters.formatRub(details.futureTarget))
            }
            append(" к ${details.targetYear} году. Активы защищены от инфляции и передаются наследникам без суеты и потерь.")
        }

        details.hasInflationBridge -> {
            append("Сегодня «${details.goalName}» оценивается в ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                append(OnboardingFormatters.formatRub(details.todayCost))
            }
            append(", а с учётом инфляции ~$inflStr/год к ${details.targetYear} году ориентир составит ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                append(OnboardingFormatters.formatRub(details.futureTarget))
            }
            append(". Мы заложили это сразу, чтобы в момент покупки у вас была вся нужная сумма без кредитов и доплат.")
        }

        else -> {
            append("На горизонте ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                append(details.horizonPhrase)
            }
            append(" план формирует ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                append(OnboardingFormatters.formatRub(details.futureTarget))
            }
            append(" к ${details.targetYear} году, чтобы вы реализовали «${details.goalName}» спокойно, в срок и без долговой нагрузки.")
        }
    }
}

@Composable
private fun MainGoalFormulaAndParamsCard(
    details: MainGoalStoryDetails,
    modifier: Modifier = Modifier
) {
    val headerLabel = when (details.category) {
        MainGoalStoryCategory.INVESTMENT -> "КАК ВЫРАСТЕТ ВАШ КАПИТАЛ"
        MainGoalStoryCategory.RENT -> "КАК РАБОТАЕТ РЕНТНЫЙ ПОТОК"
        MainGoalStoryCategory.INHERITANCE -> "КАК ФОРМИРУЕТСЯ СЕМЕЙНЫЙ КАПИТАЛ"
        else -> "КАК МЫ РАССЧИТАЛИ СУММУ ЦЕЛИ"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_goal_formula_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = headerLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.75.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = BrassSecondary
            )

            // Visual ladder tailored to goal category
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    details.category == MainGoalStoryCategory.RENT -> {
                        val baseCap = details.futureTarget.takeIf { it > 0.0 } ?: details.initialCapital
                        MainGoalLadderRow(
                            label = "Работающий капитал",
                            value = OnboardingFormatters.formatRub(baseCap),
                            containerColor = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
                            boldValue = true
                        )
                        MainGoalLadderRow(
                            label = "Прогнозная доходность портфеля",
                            value = "~${MainGoalStoryFormatter.formatRate(details.yieldPct)} год.",
                            containerColor = ParchmentGoldContainer.copy(alpha = 0.55f),
                            boldValue = true
                        )
                        LadderArrowDown()
                        val rentVal = details.estimatedMonthlyRent
                        MainGoalHighlightResultBox(
                            topLabel = "Ориентир рентного дохода",
                            heroValue = if (rentVal != null && rentVal > 0.0) {
                                "${OnboardingFormatters.formatRub(rentVal)}/мес"
                            } else {
                                OnboardingFormatters.formatRub(baseCap)
                            },
                            caption = "Вы получаете регулярный поток выплат, сохраняя сам капитал в работе."
                        )
                    }

                    details.category == MainGoalStoryCategory.INVESTMENT -> {
                        if (details.initialCapital > 0.0) {
                            MainGoalLadderRow(
                                label = "Стартовый капитал",
                                value = OnboardingFormatters.formatRub(details.initialCapital),
                                containerColor = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
                                boldValue = true
                            )
                        }
                        if (details.monthlyReplenishment > 0.0) {
                            val totalMonthly = details.monthlyReplenishment * details.horizonMonths
                            MainGoalLadderRow(
                                label = "Пополнения за ${details.horizonPhrase}",
                                value = "+${OnboardingFormatters.formatRub(totalMonthly)}",
                                containerColor = WarmStoneSurfaceVariant.copy(alpha = 0.45f),
                                boldValue = false
                            )
                        }
                        if (details.breakdown.investmentIncome > 0.0) {
                            MainGoalLadderRow(
                                label = "Доход портфеля (~${MainGoalStoryFormatter.formatRate(details.yieldPct)} год.)",
                                value = "+${OnboardingFormatters.formatRub(details.breakdown.investmentIncome)}",
                                containerColor = ParchmentGoldContainer.copy(alpha = 0.55f),
                                boldValue = true
                            )
                        }
                        LadderArrowDown()
                        val multText = details.growthMultiplier?.let { m ->
                            val formatted = String.format(Locale.US, "%.1f", m).replace('.', ',')
                            "Капитал вырастает в $formatted раза относительно ваших личных вложений."
                        } ?: "Прогнозная стоимость портфеля с реинвестированием дохода."
                        MainGoalHighlightResultBox(
                            topLabel = "Прогноз капитала к ${details.targetYear} году",
                            heroValue = OnboardingFormatters.formatRub(details.futureTarget),
                            caption = multText
                        )
                    }

                    details.hasInflationBridge -> {
                        MainGoalLadderRow(
                            label = "Стоимость в сегодняшних ценах",
                            value = OnboardingFormatters.formatRub(details.todayCost),
                            containerColor = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
                            boldValue = true
                        )
                        MainGoalLadderRow(
                            label = "Инфляция (~${MainGoalStoryFormatter.formatRate(details.inflationPct)}/год за ${details.horizonPhrase})",
                            value = "+${OnboardingFormatters.formatRub(details.inflationDelta)}",
                            containerColor = ParchmentGoldContainer.copy(alpha = 0.55f),
                            boldValue = false
                        )
                        LadderArrowDown()
                        MainGoalHighlightResultBox(
                            topLabel = "Нужная сумма к ${details.targetYear} году",
                            heroValue = OnboardingFormatters.formatRub(details.futureTarget),
                            caption = "Взнос уже рассчитан на реальную цену ${details.targetYear} года — без скрытой доплаты в конце."
                        )
                    }

                    else -> {
                        MainGoalHighlightResultBox(
                            topLabel = "Целевой капитал к ${details.targetYear} году",
                            heroValue = OnboardingFormatters.formatRub(details.futureTarget),
                            caption = if (details.monthlyReplenishment <= 0.0) {
                                "Цель закрывается стартовым капиталом и доходом портфеля — без ежемесячных доплат."
                            } else {
                                "Планомерное накопление за ${details.horizonPhrase} под прогноз ~${MainGoalStoryFormatter.formatRate(details.yieldPct)} год."
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = SubtleHairlineOutline, thickness = 1.dp)

            // Clean 3-column key parameters strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MainGoalParamColumn(
                    label = "Старт",
                    value = if (details.initialCapital > 0.0) {
                        OnboardingFormatters.formatRub(details.initialCapital)
                    } else {
                        "0 ₽"
                    },
                    subValue = if (details.initialCapital > 0.0) "из капитала" else "с нуля",
                    align = Alignment.Start,
                    modifier = Modifier.weight(1f)
                )
                MainGoalParamColumn(
                    label = "Взнос",
                    value = if (details.monthlyReplenishment > 0.0) {
                        "${OnboardingFormatters.formatRub(details.monthlyReplenishment)}/мес"
                    } else {
                        "0 ₽/мес"
                    },
                    subValue = when {
                        details.monthlyReplenishment <= 0.0 -> "без доплат"
                        details.showShareOfPlan -> "${details.shareOfPlanMonthlyPct}% плана"
                        else -> "в месяц"
                    },
                    align = Alignment.CenterHorizontally,
                    valueColor = EmeraldPrimary,
                    modifier = Modifier.weight(1.15f)
                )
                MainGoalParamColumn(
                    label = "Горизонт",
                    value = details.horizonPhrase,
                    subValue = "до ${details.targetYear} г.",
                    align = Alignment.End,
                    modifier = Modifier.weight(0.95f)
                )
            }
        }
    }
}

@Composable
private fun LadderArrowDown() {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.ArrowDownward,
            contentDescription = null,
            tint = BrassSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun MainGoalHighlightResultBox(
    topLabel: String,
    heroValue: String,
    caption: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MintSageContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = topLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary.copy(alpha = 0.85f)
            )
            Text(
                text = heroValue,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = EmeraldPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                ),
                color = CharcoalOnBackground.copy(alpha = 0.82f)
            )
        }
    }
}

@Composable
private fun MainGoalLadderRow(
    label: String,
    value: String,
    containerColor: Color,
    boldValue: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = CharcoalOnBackground.copy(alpha = 0.84f),
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.5.sp,
                fontWeight = if (boldValue) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (boldValue) CharcoalOnBackground else CharcoalOnBackground.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MainGoalParamColumn(
    label: String,
    value: String,
    subValue: String?,
    align: Alignment.Horizontal,
    valueColor: Color = CharcoalOnBackground,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = align,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = MutedSageOnSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (!subValue.isNullOrBlank()) {
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MutedSageOnSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun MainGoalCapitalBuildAndControlCard(
    details: MainGoalStoryDetails,
    modifier: Modifier = Modifier
) {
    val breakdown = details.breakdown
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val animProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "main_goal_compound_bar_reveal"
    )

    val personalColor = Color(0xFF7B8E85)
    val stateColor = BrassSecondary
    val marketColor = EmeraldPrimary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_goal_compound_control_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "ИЗ ЧЕГО СОБЕРЁТСЯ КАПИТАЛ ЗА ${details.horizonPhrase.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = when {
                        breakdown.stateSupport > 0.0 -> "Сила сложного процента и льгот"
                        details.nonWalletPct >= 15 -> "Как деньги работают на вашу цель"
                        else -> "Спокойное накопление точно к сроку"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = EmeraldPrimary
                )
            }

            val pWeight = breakdown.personalPct.coerceAtLeast(3).toFloat()
            val sWeight = if (breakdown.stateSupport > 0.0) breakdown.statePct.coerceAtLeast(3).toFloat() else 0f
            val mWeight = if (breakdown.investmentIncome > 0.0) breakdown.marketPct.coerceAtLeast(4).toFloat() else 0f

            Row(
                modifier = Modifier
                    .fillMaxWidth(animProgress.coerceIn(0.05f, 1f))
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(pWeight)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(personalColor)
                )
                if (sWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(sWeight)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(stateColor)
                    )
                }
                if (mWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(mWeight)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(marketColor)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                MainGoalLegendRow(
                    dotColor = personalColor,
                    label = if (details.monthlyReplenishment > 0.0 && details.initialCapital > 0.0) {
                        "Ваши вложения: старт и взносы (${breakdown.personalPct}%)"
                    } else if (details.monthlyReplenishment <= 0.0) {
                        "Ваш стартовый капитал (${breakdown.personalPct}%)"
                    } else {
                        "Ваши личные взносы (${breakdown.personalPct}%)"
                    },
                    amount = OnboardingFormatters.formatRub(breakdown.personalContributions),
                    amountColor = CharcoalOnBackground,
                    boldAmount = false
                )
                if (breakdown.stateSupport > 0.0) {
                    MainGoalLegendRow(
                        dotColor = stateColor,
                        label = "Налоговые вычеты и льготы (${breakdown.statePct}%)",
                        amount = "+${OnboardingFormatters.formatRub(breakdown.stateSupport)}",
                        amountColor = BrassSecondary,
                        boldAmount = true
                    )
                }
                if (breakdown.investmentIncome > 0.0) {
                    MainGoalLegendRow(
                        dotColor = marketColor,
                        label = "Инвестиционный доход портфеля (${breakdown.marketPct}%)",
                        amount = "+${OnboardingFormatters.formatRub(breakdown.investmentIncome)}",
                        amountColor = EmeraldPrimary,
                        boldAmount = true
                    )
                }
            }

            // Green insight pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MintSageContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(15.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            if (details.nonWalletPct >= 10) {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                                    append("${details.nonWalletPct}% итоговой суммы")
                                }
                                if (breakdown.stateSupport > 0.0) {
                                    append(" создают доходность портфеля и льготы — напрямую снижая ваш взнос.")
                                } else {
                                    append(" зарабатывает сам портфель, а не ваш кошелёк — это напрямую снижает платёж.")
                                }
                            } else {
                                append("На коротком сроке главная задача — надёжно сохранить капитал к ${details.targetYear} году, а доход портфеля дополнительно смягчает рост цен.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground.copy(alpha = 0.88f)
                    )
                }
            }

            // Athena active control block (every 3 months)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(PureCardSurface)
                            .border(1.dp, BrassSecondary.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Autorenew,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Афина держит руку на пульсе",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Цены и доходность на рынке меняются. Каждые 3 месяца я сверяю ваш маршрут с реальной ситуацией и при необходимости мягко корректирую план, чтобы к ${details.targetYear} году цель была закрыта точно в срок.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.5.sp
                            ),
                            color = CharcoalOnBackground.copy(alpha = 0.82f)
                        )
                    }
                }
            }

            // Static non-clickable PDF footnote
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MutedSageOnSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(14.dp)
                )
                Text(
                    text = "Подробный график накопления по годам и расчёт портфеля доступны в полном PDF-отчёте в конце презентации.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MainGoalLegendRow(
    dotColor: Color,
    label: String,
    amount: String,
    amountColor: Color,
    boldAmount: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                color = CharcoalOnBackground.copy(alpha = 0.84f)
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontWeight = if (boldAmount) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = amountColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MainGoalPortfolioCard(
    details: MainGoalStoryDetails,
    modifier: Modifier = Modifier
) {
    val yieldStr = MainGoalStoryFormatter.formatRate(details.yieldPct)
    val riskNarrative = remember(details) {
        MainGoalStoryFormatter.buildPortfolioRiskNarrative(details)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_goal_portfolio_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ПОРТФЕЛЬ ПОД ЦЕЛЬ И РИСК-ПРОФИЛЬ",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.75.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = BrassSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = details.portfolioTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.5.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = EmeraldPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MintSageContainer
                ) {
                    Text(
                        text = if (details.monthlyReplenishment > 0.0) {
                            "${OnboardingFormatters.formatRub(details.monthlyReplenishment)}/мес"
                        } else {
                            "Старт: ${OnboardingFormatters.formatRub(details.initialCapital)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = riskNarrative,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                ),
                color = CharcoalOnBackground.copy(alpha = 0.84f)
            )

            if (details.portfolioInstruments.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WarmStoneSurfaceVariant.copy(alpha = 0.50f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Состав портфеля в вашем расчёте",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MutedSageOnSurfaceVariant
                    )
                    details.portfolioInstruments.forEach { (name, sharePct) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp
                                ),
                                color = CharcoalOnBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = "$sharePct%",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (details.category == MainGoalStoryCategory.INVESTMENT ||
                    details.category == MainGoalStoryCategory.RENT
                ) {
                    MainGoalCheckItem(
                        title = "Структура под ваш риск-профиль:",
                        description = "состав активов настроен под профиль «${details.riskProfileLabel}» и регулярно ребалансируется."
                    )
                } else {
                    MainGoalCheckItem(
                        title = "Защита перед датой цели:",
                        description = "за 6–12 месяцев до ${details.targetYear} года капитал плавно переводится в спокойные ликвидные инструменты, чтобы рынок не помешал покупке."
                    )
                }
                MainGoalCheckItem(
                    title = "Гибкость условий:",
                    description = "срок, бюджет и взнос можно в любой момент скорректировать в дашборде — план сразу пересчитается."
                )
                MainGoalCheckItem(
                    title = "Прозрачный личный счёт:",
                    description = "все активы закреплены на вашем счёте без скрытых блокировок и штрафов."
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ParchmentGoldContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Риск-профиль: ${details.riskProfileLabel} • Прогнозная доходность ~$yieldStr год.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = CharcoalOnBackground.copy(alpha = 0.88f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun MainGoalCheckItem(
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append("$title ")
                }
                append(description)
            },
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                lineHeight = 18.sp
            ),
            color = CharcoalOnBackground.copy(alpha = 0.84f)
        )
    }
}
