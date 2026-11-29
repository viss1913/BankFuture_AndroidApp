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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

data class PensionStoryLadder(
    val desiredNow: Double,
    val statePensionToday: Double?,
    val gapToday: Double,
    val gapFuture: Double
)

data class PensionStoryDetails(
    val isPension: Boolean,
    val horizonYears: Int,
    val horizonPhrase: String,
    val targetYear: Int,
    val inflationPct: Double,
    val accumulationYieldPct: Double,
    val payoutYieldPct: Double,
    val initialCapital: Double,
    val monthlyReplenishment: Double,
    val requiredCapital: Double,
    val ladder: PensionStoryLadder?,
    val breakdown: CompoundGrowthBreakdown,
    val nonWalletPct: Int,
    val partnerInstrumentTitle: String,
    val usesPdsPartnerCard: Boolean,
    val riskProfileCode: String = "BALANCED",
    val riskProfileLabel: String = "Сбалансированный",
    val portfolioInstruments: List<Pair<String, Int>> = emptyList()
)

/**
 * Pure-JVM calculator & copy formatter for the redesigned "Достойная пенсия" slide.
 * Synchronizes accumulation (~11%) and payout (~10%) rates and derives every figure dynamically from the plan.
 */
object PensionStoryFormatter {

    fun resolveDetails(
        dashboard: ClientDashboardData,
        goalStep: PresentationGoalStep,
        goalDto: CalculatedGoalResultDto?
    ): PensionStoryDetails {
        val draft = goalStep.draft
        val isPension = goalDto?.let { PortfolioAnalytics.isPensionGoal(it) }
            ?: (draft.goalTypeId == 1 || draft.goalName.contains("пенси", ignoreCase = true))

        val horizonYears = (draft.termMonths / 12.0).roundToInt().coerceAtLeast(1)
        val horizonPhrase = yearsPhrase(horizonYears)
        val targetYear = PresentationInsightsEngine.targetYearForMonths(draft.termMonths)
        val requiredCapital = draft.projectedCapital.coerceAtLeast(0.0)

        val desiredNow = goalStep.desiredMonthlyIncomeInitial
            ?: goalDto?.summary?.desiredMonthlyIncome
            ?: goalDto?.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
        val rawDesiredFuture = goalStep.desiredMonthlyIncomeWithInflation
            ?: goalDto?.summary?.projectedMonthlyIncome
            ?: goalDto?.passiveIncomeCalculation?.desiredMonthlyIncomeWithInflation

        val impliedInfl = if (desiredNow != null && rawDesiredFuture != null && rawDesiredFuture > desiredNow * 1.02) {
            ((rawDesiredFuture / desiredNow).pow(1.0 / horizonYears.toDouble()) - 1.0) * 100.0
        } else {
            null
        }
        val inflationPct = (goalStep.inflationRatePercent
            ?: goalDto?.summary?.inflationRate
            ?: impliedInfl)?.takeIf { it in 0.5..30.0 } ?: 4.0
        val inflationFactor = (1.0 + inflationPct / 100.0).pow(horizonYears.toDouble())

        val payoutIncomeBasis = if (isPension) {
            goalStep.pensionGapFuture
                ?: goalDto?.summary?.pensionGapFuture
                ?: goalStep.pensionGapToday?.let { it * inflationFactor }
                ?: goalDto?.summary?.pensionGapToday?.let { it * inflationFactor }
                ?: run {
                    val sp = goalStep.statePensionMonthlyToday ?: goalDto?.summary?.statePensionMonthlyToday
                    if (desiredNow != null && sp != null && desiredNow > sp) {
                        (desiredNow - sp) * inflationFactor
                    } else null
                }
                ?: rawDesiredFuture
        } else {
            rawDesiredFuture ?: desiredNow?.let { it * inflationFactor }
        }

        val impliedPayoutYield = if (payoutIncomeBasis != null && requiredCapital > 0.0) {
            ((payoutIncomeBasis * 12.0 / requiredCapital) * 100.0).takeIf { it in 4.0..25.0 }
        } else {
            null
        }
        val payoutYieldPct = (goalStep.payoutYieldPercent
            ?: goalDto?.summary?.payoutYieldPercent
            ?: goalDto?.passiveIncomeCalculation?.yieldPercent
            ?: impliedPayoutYield)?.takeIf { it in 2.0..25.0 } ?: 10.0

        val accumulationYieldPct = (goalDto?.summary?.accumulationYieldPercent
            ?: draft.effectiveYieldPercent.takeIf { it > 0.0 })
            ?.takeIf { it in 2.0..35.0 } ?: 11.0

        val ladder = if (desiredNow != null && desiredNow > 0.0) {
            computeLadder(
                isPension = isPension,
                desiredNow = desiredNow,
                desiredFuture = rawDesiredFuture,
                inflationFactor = inflationFactor,
                requiredCapital = requiredCapital,
                payoutYieldPct = payoutYieldPct,
                backendStateToday = goalStep.statePensionMonthlyToday ?: goalDto?.summary?.statePensionMonthlyToday,
                backendStateFuture = goalStep.statePensionMonthlyFuture ?: goalDto?.summary?.statePensionMonthlyFuture,
                backendGapToday = goalStep.pensionGapToday ?: goalDto?.summary?.pensionGapToday,
                backendGapFuture = goalStep.pensionGapFuture ?: goalDto?.summary?.pensionGapFuture,
                clientMonthlyIncome = dashboard.avgMonthlyIncome
            )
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

        val usesPdsPartnerCard = isPension
        val partnerInstrumentTitle = if (usesPdsPartnerCard) {
            "ПДС • НПФ «Ренессанс Накопления»"
        } else {
            goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
                ?.takeIf { it.isNotBlank() && !it.equals("Основной инвестиционный счёт", ignoreCase = true) }
                ?: "Инвестиционный портфель «$riskProfileLabel»"
        }

        val rawInstruments = if (!isPension && goalDto != null) {
            PortfolioAnalytics.resolveGoalMonthlyInstruments(goalDto)
                .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(goalDto) }
        } else {
            emptyList()
        }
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

        return PensionStoryDetails(
            isPension = isPension,
            horizonYears = horizonYears,
            horizonPhrase = horizonPhrase,
            targetYear = targetYear,
            inflationPct = inflationPct,
            accumulationYieldPct = accumulationYieldPct,
            payoutYieldPct = payoutYieldPct,
            initialCapital = draft.initialCapital.coerceAtLeast(0.0),
            monthlyReplenishment = draft.monthlyReplenishment.coerceAtLeast(0.0),
            requiredCapital = requiredCapital,
            ladder = ladder,
            breakdown = breakdown,
            nonWalletPct = nonWalletPct,
            partnerInstrumentTitle = partnerInstrumentTitle,
            usesPdsPartnerCard = usesPdsPartnerCard,
            riskProfileCode = riskProfileCode,
            riskProfileLabel = riskProfileLabel,
            portfolioInstruments = portfolioInstruments
        )
    }

    private fun computeLadder(
        isPension: Boolean,
        desiredNow: Double,
        desiredFuture: Double?,
        inflationFactor: Double,
        requiredCapital: Double,
        payoutYieldPct: Double,
        backendStateToday: Double?,
        backendStateFuture: Double?,
        backendGapToday: Double?,
        backendGapFuture: Double?,
        clientMonthlyIncome: Double?
    ): PensionStoryLadder {
        val safeFactor = inflationFactor.coerceAtLeast(1.0)
        if (!isPension) {
            val fut = desiredFuture ?: (desiredNow * safeFactor)
            return PensionStoryLadder(
                desiredNow = desiredNow.roundToLong().toDouble(),
                statePensionToday = null,
                gapToday = desiredNow.roundToLong().toDouble(),
                gapFuture = fut.roundToLong().toDouble()
            )
        }

        if (backendStateToday != null || backendGapToday != null || backendGapFuture != null) {
            val stateToday = backendStateToday
                ?: backendStateFuture?.let { it / safeFactor }
                ?: backendGapToday?.let { (desiredNow - it).coerceAtLeast(0.0) }
                ?: 0.0
            val gapToday = backendGapToday ?: (desiredNow - stateToday).coerceAtLeast(0.0)
            val gapFuture = backendGapFuture ?: (gapToday * safeFactor)
            return PensionStoryLadder(
                desiredNow = desiredNow.roundToLong().toDouble(),
                statePensionToday = stateToday.roundToLong().toDouble(),
                gapToday = gapToday.roundToLong().toDouble(),
                gapFuture = gapFuture.roundToLong().toDouble()
            )
        }

        val capitalMonthlyFuture = if (requiredCapital > 0.0 && payoutYieldPct > 0.0) {
            requiredCapital * (payoutYieldPct / 100.0) / 12.0
        } else {
            desiredFuture ?: (desiredNow * safeFactor)
        }
        val capitalMonthlyToday = capitalMonthlyFuture / safeFactor
        if (capitalMonthlyToday < desiredNow * 0.92 && (desiredNow - capitalMonthlyToday) >= 4_000.0) {
            val inferredStateToday = (desiredNow - capitalMonthlyToday).coerceAtLeast(0.0)
            return PensionStoryLadder(
                desiredNow = desiredNow.roundToLong().toDouble(),
                statePensionToday = inferredStateToday.roundToLong().toDouble(),
                gapToday = capitalMonthlyToday.roundToLong().toDouble(),
                gapFuture = capitalMonthlyFuture.roundToLong().toDouble()
            )
        }

        val estState = estimateStatePensionToday(clientMonthlyIncome)
        val gapToday = (desiredNow - estState).coerceAtLeast(0.0)
        val gapFuture = (gapToday * safeFactor)
        return PensionStoryLadder(
            desiredNow = desiredNow.roundToLong().toDouble(),
            statePensionToday = estState,
            gapToday = gapToday.roundToLong().toDouble(),
            gapFuture = gapFuture.roundToLong().toDouble()
        )
    }

    private fun estimateStatePensionToday(clientMonthlyIncome: Double?): Double {
        val income = (clientMonthlyIncome ?: 120_000.0).coerceAtLeast(25_000.0)
        val annualBase = (income * 12.0).coerceAtMost(2_759_000.0)
        val ipkPerYear = ((annualBase / 2_759_000.0) * 10.0).coerceIn(1.2, 10.0)
        val totalIpk = (ipkPerYear * 25.0).coerceIn(30.0, 210.0)
        val raw = 8_907.0 + totalIpk * 145.69
        return ((raw / 1_000.0).roundToLong() * 1_000.0).coerceIn(18_000.0, 45_000.0)
    }

    fun buildHeadline(isPension: Boolean): String = if (isPension) {
        "Ваша пенсия — это продолжение привычной жизни, а не режим экономии."
    } else {
        "Ваша финансовая свобода — без привязки к пенсионному возрасту и законам."
    }

    fun buildPassiveIncomeRiskNarrative(
        riskProfileCode: String,
        riskProfileLabel: String,
        horizonPhrase: String
    ): String = when (riskProfileCode.uppercase()) {
        "CONSERVATIVE", "MODERATELY_CONSERVATIVE" ->
            "Портфель собран под ваш спокойный риск-профиль «$riskProfileLabel»: основу составляют надёжные облигации и защитные инструменты с минимумом колебаний и предсказуемым потоком купонов."
        "AGGRESSIVE", "MODERATELY_AGGRESSIVE" ->
            "Портфель собран под ваш риск-профиль «$riskProfileLabel»: повышенная доля акций и стратегий роста работает на максимальный разгон капитала за $horizonPhrase, чтобы быстрее выйти на личный доход."
        else ->
            "Портфель собран под ваш риск-профиль «$riskProfileLabel»: акции отвечают за обгон инфляции и рост капитала, а облигации сглаживают колебания рынка на дистанции $horizonPhrase."
    }

    fun formatCleanPercent(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.roundToInt()) < 0.05) {
            "${rounded.roundToInt()}%"
        } else {
            "${String.format(Locale.US, "%.1f", rounded).replace('.', ',')}%"
        }
    }

    fun yearsPhrase(years: Int): String = when {
        years % 100 in 11..14 -> "$years лет"
        years % 10 == 1 -> "$years год"
        years % 10 in 2..4 -> "$years года"
        else -> "$years лет"
    }
}

/**
 * Redesigned "Достойная пенсия" slide following the final 4-block storytelling specification:
 *  - Block 1: Athena voice card (lifestyle focus, zero monthly payment mention, transparent today->future bridge)
 *  - Block 2: 4-step capital formula ladder + compact 3-column accumulation parameters strip
 *  - Block 3: 3-color compound growth bar (personal / PDS+tax / compound %) + 3-month Athena control + static PDF note
 *  - Block 4: Conservative PDS Partner Card (НПФ «Ренессанс Накопления») + 3 Quick Questions
 */
@Composable
fun PensionStoryScreen(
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
    val details = remember(dashboard, goalStep, goalDto) {
        PensionStoryFormatter.resolveDetails(dashboard, goalStep, goalDto)
    }
    val questions = remember(dashboard, draft, allDrafts, overview) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.PENSION,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts,
            overview = overview
        )
    }

    val bodyAnnotated = remember(details) {
        val ladder = details.ladder
        val payoutStr = PensionStoryFormatter.formatCleanPercent(details.payoutYieldPct)
        buildAnnotatedString {
            if (details.isPension && ladder != null && ladder.statePensionToday != null) {
                append("Чтобы жить на привычные ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append("${OnboardingFormatters.formatRub(ladder.desiredNow)}/мес")
                }
                append(", одной государственной пенсии (~${OnboardingFormatters.formatRub(ladder.statePensionToday)}) не хватит — разрыв составит ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append("${OnboardingFormatters.formatRub(ladder.gapToday)}/мес")
                }
                append(" — это я считаю в сегодняшних деньгах. А с учётом инфляции к ${details.targetYear} году эта нехватка вырастет до ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append("${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес")
                }
                append(". Чтобы закрывать её каждый месяц за счёт процентов (под прогнозные ~$payoutStr годовых), нам нужно сформировать личный капитал ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                    append(OnboardingFormatters.formatRub(details.requiredCapital))
                }
                append(".")
            } else if (!details.isPension && ladder != null) {
                append("В отличие от госпенсии, здесь правила задаёте только вы — можно выйти на свободный график, как только соберётся капитал. Чтобы получать привычные ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append("${OnboardingFormatters.formatRub(ladder.desiredNow)}/мес")
                }
                append(" в сегодняшних деньгах, с учётом инфляции к ${details.targetYear} году это будет ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append("${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес")
                }
                append(". Чтобы проценты (под прогнозные ~$payoutStr годовых) выплачивали эту сумму без проедания основного тела, нам нужен личный капитал ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                    append(OnboardingFormatters.formatRub(details.requiredCapital))
                }
                append(".")
            } else {
                append("Здесь вы не зависите от пенсионного возраста и законов — на горизонте ${details.horizonPhrase} (до ${details.targetYear} г.) мы формируем личный капитал ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                    append(OnboardingFormatters.formatRub(details.requiredCapital))
                }
                append(", проценты с которого (под прогнозные ~$payoutStr годовых) обеспечат свободный доход без проедания основной суммы.")
            }
        }
    }

    val reveal = rememberAthenaPresentationChoreography(
        transitionKey = "pension_story_${goalStep.id}",
        messageLength = bodyAnnotated.length,
        animateEntrance = animateEntrance,
        thinkingDurationMs = 620L,
        pauseAfterTextMs = 220L,
        charsPerTick = 4
    )

    val easeOut = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val b2 = remember(goalStep.id) { Animatable(if (animateEntrance) 0f else 1f) }
    val b3 = remember(goalStep.id) { Animatable(if (animateEntrance) 0f else 1f) }
    val b4 = remember(goalStep.id) { Animatable(if (animateEntrance) 0f else 1f) }

    LaunchedEffect(goalStep.id, reveal.isUiVisible, animateEntrance) {
        if (!reveal.isUiVisible) return@LaunchedEffect
        onStepRevealed()
        if (animateEntrance) {
            launch { b2.animateTo(1f, tween(360, easing = easeOut)) }
            launch { delay(95); b3.animateTo(1f, tween(360, easing = easeOut)) }
            launch { delay(185); b4.animateTo(1f, tween(360, easing = easeOut)) }
        } else {
            b2.snapTo(1f)
            b3.snapTo(1f)
            b4.snapTo(1f)
        }
    }

    val slidePx = with(LocalDensity.current) { 14.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_pension_story_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // BLOCK 1: Athena voice card (AI-first)
        AthenaPresentationVoiceCard(
            badgeTag = if (details.isPension) {
                "АФИНА • БАЗОВЫЙ КАПИТАЛ БУДУЩЕГО"
            } else {
                "АФИНА • ЛИЧНАЯ ФИНАНСОВАЯ СВОБОДА"
            },
            headline = PensionStoryFormatter.buildHeadline(details.isPension),
            body = bodyAnnotated,
            revealState = reveal,
            thinkingLabel = if (details.isPension) {
                "Афина раскладывает формулу вашей пенсии"
            } else {
                "Афина раскладывает формулу пассивного дохода"
            },
            cardTestTag = "pension_athena_voice_card"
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
                // BLOCK 2: 4-step capital formula ladder + compact 3-column parameters strip
                PensionFormulaLadderCard(
                    details = details,
                    modifier = Modifier.graphicsLayer {
                        alpha = b2.value
                        translationY = (1f - b2.value) * slidePx
                    }
                )

                // BLOCK 3: Power of compound interest & PDS + Athena 3-month active control + static PDF note
                PensionCompoundAndControlCard(
                    details = details,
                    modifier = Modifier.graphicsLayer {
                        alpha = b3.value
                        translationY = (1f - b3.value) * slidePx
                    }
                )

                // BLOCK 4A: Recommended conservative partner instrument (PDS)
                PensionPartnerInstrumentCard(
                    details = details,
                    modifier = Modifier.graphicsLayer {
                        alpha = b4.value
                        translationY = (1f - b4.value) * slidePx
                    }
                )

                // BLOCK 4B: Quick Questions to Athena
                AthenaQuickQaSection(
                    stepKey = goalStep.id,
                    questions = questions,
                    headerTitle = "Частые вопросы к Афине по этому этапу",
                    modifier = Modifier.graphicsLayer {
                        alpha = b4.value
                        translationY = (1f - b4.value) * slidePx
                    }
                )
            }
        }
    }
}

@Composable
private fun PensionAthenaVoiceCard(
    details: PensionStoryDetails,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pension_athena_voice_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_athena_avatar),
                    contentDescription = "Афина",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, BrassSecondary.copy(alpha = 0.7f), CircleShape)
                )
                Text(
                    text = if (details.isPension) {
                        "АФИНА • БАЗОВЫЙ КАПИТАЛ БУДУЩЕГО"
                    } else {
                        "АФИНА • ЛИЧНАЯ ФИНАНСОВАЯ СВОБОДА"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.75.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = PensionStoryFormatter.buildHeadline(details.isPension),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            val ladder = details.ladder
            val payoutStr = PensionStoryFormatter.formatCleanPercent(details.payoutYieldPct)
            Text(
                text = buildAnnotatedString {
                    if (details.isPension && ladder != null && ladder.statePensionToday != null) {
                        append("Чтобы жить на привычные ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                            append("${OnboardingFormatters.formatRub(ladder.desiredNow)}/мес")
                        }
                        append(", одной государственной пенсии (~${OnboardingFormatters.formatRub(ladder.statePensionToday)}) не хватит — разрыв составит ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                            append("${OnboardingFormatters.formatRub(ladder.gapToday)}/мес")
                        }
                        append(" — это я считаю в сегодняшних деньгах. А с учётом инфляции к ${details.targetYear} году эта нехватка вырастет до ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                            append("${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес")
                        }
                        append(". Чтобы закрывать её каждый месяц за счёт процентов (под прогнозные ~$payoutStr годовых), нам нужно сформировать личный капитал ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                            append(OnboardingFormatters.formatRub(details.requiredCapital))
                        }
                        append(".")
                    } else if (!details.isPension && ladder != null) {
                        append("В отличие от госпенсии, здесь правила задаёте только вы — можно выйти на свободный график хоть в 40 лет, как только соберётся капитал. Чтобы получать привычные ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                            append("${OnboardingFormatters.formatRub(ladder.desiredNow)}/мес")
                        }
                        append(" в сегодняшних деньгах, с учётом инфляции к ${details.targetYear} году это будет ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                            append("${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес")
                        }
                        append(". Чтобы проценты (под прогнозные ~$payoutStr годовых) выплачивали эту сумму без проедания основного тела, нам нужен личный капитал ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                            append(OnboardingFormatters.formatRub(details.requiredCapital))
                        }
                        append(".")
                    } else {
                        append("Здесь вы не зависите от пенсионного возраста и законов — на горизонте ${details.horizonPhrase} (до ${details.targetYear} г.) мы формируем личный капитал ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                            append(OnboardingFormatters.formatRub(details.requiredCapital))
                        }
                        append(", проценты с которого (под прогнозные ~$payoutStr годовых) обеспечат свободный доход без проедания основной суммы.")
                    }
                },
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
private fun PensionFormulaLadderCard(
    details: PensionStoryDetails,
    modifier: Modifier = Modifier
) {
    val ladder = details.ladder
    val inflStr = PensionStoryFormatter.formatCleanPercent(details.inflationPct)
    val payoutStr = PensionStoryFormatter.formatCleanPercent(details.payoutYieldPct)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pension_formula_ladder_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (details.isPension) {
                    "КАК МЫ РАССЧИТАЛИ НУЖНЫЙ КАПИТАЛ"
                } else {
                    "КАК МЫ РАССЧИТАЛИ КАПИТАЛ СВОБОДЫ"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = BrassSecondary
            )

            if (ladder != null) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (details.isPension && ladder.statePensionToday != null) {
                        PensionLadderStepRow(
                            stepNumber = "1",
                            label = "Государственная пенсия (в сегодняшних деньгах)",
                            subLabel = "при желаемой ${OnboardingFormatters.formatRub(ladder.desiredNow)}/мес",
                            value = "~${OnboardingFormatters.formatRub(ladder.statePensionToday)}/мес",
                            boldValue = false
                        )
                        PensionLadderStepRow(
                            stepNumber = "2",
                            label = "Нехватка в сегодняшних деньгах",
                            subLabel = null,
                            value = "${OnboardingFormatters.formatRub(ladder.gapToday)}/мес",
                            boldValue = false
                        )
                        PensionLadderStepRow(
                            stepNumber = "3",
                            label = "Нехватка в ${details.targetYear} г. (с учётом инфляции ~$inflStr)",
                            subLabel = null,
                            value = "${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес",
                            boldValue = true
                        )
                    } else {
                        PensionLadderStepRow(
                            stepNumber = "1",
                            label = "Желаемый пассивный доход (в сегодняшних деньгах)",
                            subLabel = "полностью личный доход — без расчёта на госпенсию",
                            value = "${OnboardingFormatters.formatRub(ladder.desiredNow)}/мес",
                            boldValue = false
                        )
                        PensionLadderStepRow(
                            stepNumber = "2",
                            label = "Этот же уровень жизни в ${details.targetYear} г. (с инфляцией ~$inflStr)",
                            subLabel = null,
                            value = "${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес",
                            boldValue = true
                        )
                    }

                    // Final step connector arrow
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MintSageContainer.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Highlighted final required capital block
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintSageContainer.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pension_required_capital_box")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Необходимый капитал (под ~$payoutStr год.)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldPrimary
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(details.requiredCapital),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (details.isPension) {
                                    "Проценты с этого капитала будут выплачивать недостающие ${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес без проедания основной суммы."
                                } else {
                                    "Проценты с этого капитала будут приносить ${OnboardingFormatters.formatRub(ladder.gapFuture)}/мес каждый месяц, а сама сумма останется вашей навсегда."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                ),
                                color = CharcoalOnBackground.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintSageContainer.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Необходимый капитал (под ~$payoutStr год.)",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = EmeraldPrimary
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(details.requiredCapital),
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp, fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            // Bottom 3-column accumulation parameters strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmStoneSurfaceVariant.copy(alpha = 0.62f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PensionParamColumn(
                        label = "Старт",
                        value = OnboardingFormatters.formatRub(details.initialCapital),
                        subValue = null,
                        align = Alignment.Start,
                        modifier = Modifier.weight(1f)
                    )
                    PensionParamColumn(
                        label = "В месяц",
                        value = OnboardingFormatters.formatRub(details.monthlyReplenishment),
                        subValue = null,
                        align = Alignment.CenterHorizontally,
                        valueColor = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    PensionParamColumn(
                        label = "Горизонт",
                        value = details.horizonPhrase,
                        subValue = "(до ${details.targetYear} г.)",
                        align = Alignment.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PensionLadderStepRow(
    stepNumber: String,
    label: String,
    subLabel: String?,
    value: String,
    boldValue: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(WarmStoneSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.5.sp
                    ),
                    color = CharcoalOnBackground
                )
                if (!subLabel.isNullOrBlank()) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        ),
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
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
private fun PensionParamColumn(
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
private fun PensionCompoundAndControlCard(
    details: PensionStoryDetails,
    modifier: Modifier = Modifier
) {
    val breakdown = details.breakdown
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val animProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "pension_compound_bar_reveal"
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
            .testTag("pension_compound_control_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "ИЗ ЧЕГО ВЫРАСТЕТ КАПИТАЛ ЗА ${details.horizonPhrase.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = when {
                        details.usesPdsPartnerCard -> "Сила сложного процента и ПДС"
                        breakdown.stateSupport > 0.0 -> "Сила сложного процента и льгот"
                        else -> "Сила сложного процента"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = EmeraldPrimary
                )
            }

            // 3-color horizontal bar (personal / PDS+deductions / compound interest)
            val pWeight = breakdown.personalPct.coerceAtLeast(3).toFloat()
            val sWeight = if (breakdown.stateSupport > 0.0) breakdown.statePct.coerceAtLeast(3).toFloat() else 0f
            val mWeight = breakdown.marketPct.coerceAtLeast(4).toFloat()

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
                Box(
                    modifier = Modifier
                        .weight(mWeight)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(marketColor)
                )
            }

            // Legend rows
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                PensionBreakdownLegendRow(
                    dotColor = personalColor,
                    label = "Ваши личные взносы (${breakdown.personalPct}%)",
                    amount = OnboardingFormatters.formatRub(breakdown.personalContributions),
                    amountColor = CharcoalOnBackground,
                    boldAmount = false
                )
                if (breakdown.stateSupport > 0.0) {
                    PensionBreakdownLegendRow(
                        dotColor = stateColor,
                        label = if (details.usesPdsPartnerCard) {
                            "Поддержка государства: ПДС и вычеты (${breakdown.statePct}%)"
                        } else {
                            "Налоговые вычеты и льготы (${breakdown.statePct}%)"
                        },
                        amount = "+${OnboardingFormatters.formatRub(breakdown.stateSupport)}",
                        amountColor = BrassSecondary,
                        boldAmount = true
                    )
                }
                PensionBreakdownLegendRow(
                    dotColor = marketColor,
                    label = "Инвестиционный доход — сложный % (${breakdown.marketPct}%)",
                    amount = "+${OnboardingFormatters.formatRub(breakdown.investmentIncome)}",
                    amountColor = EmeraldPrimary,
                    boldAmount = true
                )
            }

            // Green insight pill: 88% created by market and state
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
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                                append("${details.nonWalletPct}% итогового капитала")
                            }
                            if (breakdown.stateSupport > 0.0) {
                                append(" создают рынок и государство, а не ваш кошелёк.")
                            } else {
                                append(" создаёт сложный процент, а не ваш кошелёк.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CharcoalOnBackground
                    )
                }
            }

            // Warm Athena Active Control pill (replaces apology disclaimer)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ParchmentGoldContainer.copy(alpha = 0.52f),
                border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Autorenew,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                                append("План под постоянным контролем: ")
                            }
                            append("за ${details.horizonPhrase} ставки и инфляция будут меняться, поэтому каждые ")
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)) {
                                append("3 месяца")
                            }
                            append(" я провожу ребалансировку — проверяю фактическую доходность портфеля и при необходимости мягко корректирую маршрут.")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.5.sp
                        ),
                        color = CharcoalOnBackground.copy(alpha = 0.9f)
                    )
                }
            }

            // Static calm PDF methodology note (zero clickable links/popups)
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    text = "Подробная методика расчёта инфляции и доходности будет доступна в вашем PDF-отчёте в конце презентации.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PensionBreakdownLegendRow(
    dotColor: Color,
    label: String,
    amount: String,
    amountColor: Color,
    boldAmount: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                ),
                color = CharcoalOnBackground
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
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
private fun PensionPartnerInstrumentCard(
    details: PensionStoryDetails,
    modifier: Modifier = Modifier
) {
    val accumStr = PensionStoryFormatter.formatCleanPercent(details.accumulationYieldPct)
    val payoutStr = PensionStoryFormatter.formatCleanPercent(details.payoutYieldPct)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pension_partner_instrument_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(
                text = if (details.usesPdsPartnerCard) {
                    "РЕКОМЕНДУЕМЫЙ ИНСТРУМЕНТ ДЛЯ ЦЕЛИ"
                } else {
                    "ПОРТФЕЛЬ ПОД ВАШ РИСК-ПРОФИЛЬ"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = BrassSecondary
            )

            // Header row: partner/portfolio title left, monthly pill right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = details.partnerInstrumentTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.5.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MintSageContainer.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "${OnboardingFormatters.formatRub(details.monthlyReplenishment)}/мес",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = EmeraldPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (details.usesPdsPartnerCard) {
                Text(
                    text = "Для базовой пенсии я подобрала программу долгосрочных сбережений у нашего проверенного партнёра — одного из крупнейших и самых надёжных НПФ России. Это спокойная, консервативная основа вашего будущего с тройным усилением:",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp
                    ),
                    color = CharcoalOnBackground.copy(alpha = 0.88f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PensionBenefitCheckItem(
                        lead = "Деньги от государства в работу: ",
                        body = "софинансирование до 360 000 ₽ и налоговые вычеты каждый год сразу реинвестируются в ваш капитал."
                    )
                    PensionBenefitCheckItem(
                        lead = "Двойная госгарантия: ",
                        body = "капитал застрахован государством (АСВ) на сумму до 2,8 млн ₽ — вдвое выше обычного банковского вклада."
                    )
                    PensionBenefitCheckItem(
                        lead = "Неприкосновенность резерва: ",
                        body = "средства на счёте ПДС защищены законом от судебных взысканий и имущественных споров."
                    )
                }
            } else {
                Text(
                    text = PensionStoryFormatter.buildPassiveIncomeRiskNarrative(
                        riskProfileCode = details.riskProfileCode,
                        riskProfileLabel = details.riskProfileLabel,
                        horizonPhrase = details.horizonPhrase
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp
                    ),
                    color = CharcoalOnBackground.copy(alpha = 0.88f)
                )

                if (details.portfolioInstruments.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmStoneSurfaceVariant.copy(alpha = 0.62f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Состав портфеля на этапе накопления:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MutedSageOnSurfaceVariant
                            )
                            details.portfolioInstruments.forEach { (instrumentName, sharePct) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = instrumentName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                        color = CharcoalOnBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$sharePct%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PensionBenefitCheckItem(
                        lead = "Свобода без возрастных рамок: ",
                        body = "деньгами управляете только вы — не нужно ждать пенсионного возраста или изменений в законах."
                    )
                    PensionBenefitCheckItem(
                        lead = "Баланс под профиль «${details.riskProfileLabel}»: ",
                        body = "соотношение доходности и спокойствия подобрано именно под ваш комфорт к колебаниям рынка."
                    )
                    PensionBenefitCheckItem(
                        lead = "Плавный выход на ренту: ",
                        body = "к ${details.targetYear} году мы переведём капитал в доходные облигации и дивидендные бумаги (~$payoutStr год.), чтобы жить на проценты."
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = SubtleHairlineOutline
            )

            Text(
                text = if (details.usesPdsPartnerCard) {
                    "Стратегия: Консервативная с защитой капитала • Прогнозная доходность ~$accumStr год."
                } else {
                    "Риск-профиль: ${details.riskProfileLabel} • Прогнозная доходность накопления ~$accumStr год."
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp
                ),
                color = MutedSageOnSurfaceVariant
            )
        }
    }
}

@Composable
private fun PensionBenefitCheckItem(
    lead: String,
    body: String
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
                .padding(top = 1.dp)
                .size(16.dp)
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append(lead)
                }
                append(body)
            },
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                lineHeight = 18.5.sp
            ),
            color = CharcoalOnBackground.copy(alpha = 0.9f)
        )
    }
}
