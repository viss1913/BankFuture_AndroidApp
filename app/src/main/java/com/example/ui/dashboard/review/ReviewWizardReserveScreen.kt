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
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lightbulb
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class ReserveBodyCopy(
    val prefix: String,
    val boldHighlight: String?,
    val suffix: String
)

data class ReserveSafetyInsight(
    val prefix: String,
    val boldAmount: String?,
    val suffix: String
)

data class ReserveInstrumentCopy(
    val sectionLabel: String,
    val title: String,
    val description: String,
    val comparisonBarLabel: String
)

/**
 * Pure-JVM dynamic narrative formatter for the Liquid Reserve presentation slide.
 * Keeps every figure synchronized with the client's real financial plan calculation.
 */
object ReserveStoryFormatter {

    fun buildHeadline(draft: GoalTuningDraft): String {
        val init = draft.initialCapital.coerceAtLeast(0.0)
        val monthly = draft.monthlyReplenishment.coerceAtLeast(0.0)
        return when {
            monthly <= 0.0 && init > 0.0 ->
                "Ваш резерв ${OnboardingFormatters.formatRub(init)} уже закрыт на старте — пополнять его каждый месяц не нужно."
            monthly > 0.0 && init > 0.0 ->
                "Мы начнём с ${OnboardingFormatters.formatRub(init)} и мягко доведём резерв до нужного уровня без нагрузки на бюджет."
            monthly > 0.0 ->
                "Мы мягко соберём резерв по ${OnboardingFormatters.formatRub(monthly)}/мес — без лишней нагрузки на бюджет."
            else ->
                "Финансовый резерв — ваш спокойный фундамент на случай непредвиденных трат."
        }
    }

    fun buildBodyCopy(
        draft: GoalTuningDraft,
        metrics: ReserveComparisonMetrics
    ): ReserveBodyCopy {
        val months = metrics.coverageMonths
        if (months == null || months <= 0.0) {
            return ReserveBodyCopy(
                prefix = "Мы разместим резерв отдельно от долгосрочных инвестиций так, чтобы деньги не съедала инфляция, но при необходимости их можно было вывести за 1 рабочий день.",
                boldHighlight = null,
                suffix = ""
            )
        }
        val (prep, boldSpan) = formatCoverageHumanPhrase(months)
        return if (draft.monthlyReplenishment <= 0.0) {
            ReserveBodyCopy(
                prefix = "Вы выбрали комфортный старт: этих денег хватит $prep",
                boldHighlight = boldSpan,
                suffix = " привычной жизни семьи. Мы сразу разместим их так, чтобы резерв не съедала инфляция, но деньги оставались под рукой за 1 рабочий день."
            )
        } else {
            ReserveBodyCopy(
                prefix = "Стартовая сумма уже закрывает $prep",
                boldHighlight = boldSpan,
                suffix = " привычной жизни семьи, а плановые пополнения мягко усилят подушку. Деньги защищены от инфляции и доступны за 1 рабочий день."
            )
        }
    }

    fun formatCoverageHumanPhrase(months: Double): Pair<String, String> {
        val m = months.coerceAtLeast(0.1)
        if (m < 0.75) {
            return "на " to "${formatOneDecimal(m)} мес."
        }
        val nearest = m.roundToInt().coerceAtLeast(1)
        return when {
            m in (nearest - 0.25)..(nearest - 0.05) ->
                "почти на " to "$nearest ${monthsAccusative(nearest)}"
            abs(m - nearest) < 0.05 ->
                "на " to "$nearest ${monthsAccusative(nearest)}"
            else ->
                "на " to "${formatOneDecimal(m)} месяца"
        }
    }

    fun buildSafetyInsight(metrics: ReserveComparisonMetrics): ReserveSafetyInsight {
        val months = metrics.coverageMonths
        val gap = metrics.gapToThreeMonthsRub ?: 0.0
        if (months != null && months >= 3.0) {
            return ReserveSafetyInsight(
                prefix = "Отличный запас прочности: подушка уже соответствует золотому стандарту (3+ месяца расходов) — ваши крупные цели надёжно защищены от форс-мажоров.",
                boldAmount = null,
                suffix = ""
            )
        }
        if (gap >= 1_000.0) {
            return if (metrics.monthlyContribution <= 0.0) {
                ReserveSafetyInsight(
                    prefix = "Подушка уже защищает от большинства форс-мажоров. Когда закроем крупные цели или появятся свободные деньги, её легко дотянуть до 3 месяцев (ещё ",
                    boldAmount = "+${OnboardingFormatters.formatRub(gap)}",
                    suffix = ")."
                )
            } else {
                ReserveSafetyInsight(
                    prefix = "Подушка уже защищает от большинства форс-мажоров, а регулярные пополнения мягко приблизят её к золотому стандарту 3 месяцев (нужно ещё ",
                    boldAmount = "+${OnboardingFormatters.formatRub(gap)}",
                    suffix = ")."
                )
            }
        }
        return ReserveSafetyInsight(
            prefix = "Подушка уже защищает семью от большинства форс-мажоров и при этом работает на вас с ежедневным начислением дохода.",
            boldAmount = null,
            suffix = ""
        )
    }

    fun resolveInstrumentCopy(
        instruments: List<PortfolioInstrumentLine>,
        hasInitial: Boolean
    ): ReserveInstrumentCopy {
        val sectionLabel = if (hasInitial) {
            "ИНСТРУМЕНТЫ ДЛЯ СТАРТОВОГО РЕЗЕРВА"
        } else {
            "ИНСТРУМЕНТЫ ДЛЯ ФИНАНСОВОГО РЕЗЕРВА"
        }
        val cleanNames = instruments.mapNotNull { inst ->
            PortfolioAnalytics.sanitizeStrategyText(inst.name)?.takeIf { it.isNotBlank() }
                ?: PortfolioAnalytics.sanitizeStrategyText(inst.productType)?.takeIf { it.isNotBlank() }
        }.distinct()

        val combined = instruments.joinToString(" ") {
            "${it.name.orEmpty()} ${it.productType.orEmpty()}"
        }.lowercase()
        val isDepositOnly = instruments.isNotEmpty() &&
            ("вклад" in combined || "депозит" in combined || "накопит" in combined) &&
            !("денежн" in combined || "lqdt" in combined || "sbmm" in combined || "money_market" in combined || "liquidity" in combined || "фонд" in combined)

        val resolvedTitle = when {
            cleanNames.size == 1 -> cleanNames.first()
            cleanNames.size > 1 -> cleanNames.take(2).joinToString(" + ")
            isDepositOnly -> "Накопительный счёт и вклады"
            else -> "Фонды денежного рынка"
        }

        return if (isDepositOnly) {
            ReserveInstrumentCopy(
                sectionLabel = sectionLabel,
                title = resolvedTitle,
                description = "Ликвидный инструмент с предсказуемой доходностью и свободным доступом к деньгам в нужный момент.",
                comparisonBarLabel = resolvedTitle
            )
        } else {
            ReserveInstrumentCopy(
                sectionLabel = sectionLabel,
                title = resolvedTitle,
                description = "Ликвидный биржевой инструмент с ежедневным начислением дохода, близким к ключевой ставке. Деньги доступны за 1 рабочий день без потери накопленных процентов.",
                comparisonBarLabel = resolvedTitle
            )
        }
    }

    fun formatOneDecimal(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return String.format(Locale.US, "%.1f", rounded).replace('.', ',')
    }

    private fun monthsAccusative(n: Int): String = when {
        n % 100 in 11..14 -> "месяцев"
        n % 10 == 1 -> "месяц"
        n % 10 in 2..4 -> "месяца"
        else -> "месяцев"
    }
}

/**
 * Redesigned Slide 1 ("Ликвидный финансовый резерв") following the seamless storytelling spec:
 *  - Block 1: Athena's voice card (avatar + "АФИНА • ФУНДАМЕНТ ПЛАНА", no step count, no alarmist banner)
 *  - Block 2: Family safety margin card (0..6m scale with 3m Golden Standard marker + calm insight)
 *  - Block 3: Unified instrument, 3-column metrics strip, and simplified 1-year bank account comparison
 *  - Block 4: Quick Q&A chips with Athena
 */
@Composable
fun ReserveStoryScreen(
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
    val metrics = remember(dashboard, draft) {
        PresentationInsightsEngine.computeReserveComparison(dashboard, draft)
    }
    val instruments = remember(goalDto) {
        goalDto?.let { dto ->
            PortfolioAnalytics.resolveGoalInitialInstruments(dto)
                .ifEmpty { PortfolioAnalytics.resolveGoalMonthlyInstruments(dto) }
        }.orEmpty()
    }
    val headline = remember(draft) { ReserveStoryFormatter.buildHeadline(draft) }
    val bodyCopy = remember(draft, metrics) { ReserveStoryFormatter.buildBodyCopy(draft, metrics) }
    val safetyInsight = remember(metrics) { ReserveStoryFormatter.buildSafetyInsight(metrics) }
    val instrumentCopy = remember(instruments, draft.initialCapital) {
        ReserveStoryFormatter.resolveInstrumentCopy(instruments, draft.initialCapital > 0.0)
    }
    val questions = remember(dashboard, draft, allDrafts, overview) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.RESERVE,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts,
            overview = overview
        )
    }

    val bodyAnnotated = remember(bodyCopy) {
        buildAnnotatedString {
            append(bodyCopy.prefix)
            if (!bodyCopy.boldHighlight.isNullOrBlank()) {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                    append(bodyCopy.boldHighlight)
                }
            }
            append(bodyCopy.suffix)
        }
    }

    val reveal = rememberAthenaPresentationChoreography(
        transitionKey = "reserve_story_${goalStep.id}",
        messageLength = bodyAnnotated.length,
        animateEntrance = animateEntrance,
        thinkingDurationMs = 620L,
        pauseAfterTextMs = 220L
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
            .testTag("wizard_reserve_story_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // BLOCK 1: Athena's voice (AI-first)
        AthenaPresentationVoiceCard(
            badgeTag = "АФИНА • ФУНДАМЕНТ ПЛАНА",
            headline = headline,
            body = bodyAnnotated,
            revealState = reveal,
            thinkingLabel = "Афина оценивает запас прочности вашей подушки",
            cardTestTag = "reserve_athena_voice_card"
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
                // BLOCK 2: Family safety margin scale (0..6 months with 3m Golden Standard)
                ReserveSafetyMarginCard(
                    metrics = metrics,
                    insight = safetyInsight,
                    modifier = Modifier.graphicsLayer {
                        alpha = b2.value
                        translationY = (1f - b2.value) * slidePx
                    }
                )

                // BLOCK 3: Unified Money Work Card (exact server instruments + 3 key metrics + yield growth)
                ReserveMoneyWorkCard(
                    instrumentCopy = instrumentCopy,
                    instruments = instruments,
                    metrics = metrics,
                    modifier = Modifier.graphicsLayer {
                        alpha = b3.value
                        translationY = (1f - b3.value) * slidePx
                    }
                )

                // BLOCK 4: Quick Questions to Athena
                AthenaQuickQaSection(
                    stepKey = goalStep.id,
                    questions = questions,
                    headerTitle = "Хотите уточнить детали? Спросите Афину:",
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
private fun ReserveAthenaVoiceCard(
    headline: String,
    bodyCopy: ReserveBodyCopy,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("reserve_athena_voice_card")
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
                    text = "АФИНА • ФУНДАМЕНТ ПЛАНА",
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
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            Text(
                text = buildAnnotatedString {
                    append(bodyCopy.prefix)
                    if (!bodyCopy.boldHighlight.isNullOrBlank()) {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                            append(bodyCopy.boldHighlight)
                        }
                    }
                    append(bodyCopy.suffix)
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
private fun ReserveSafetyMarginCard(
    metrics: ReserveComparisonMetrics,
    insight: ReserveSafetyInsight,
    modifier: Modifier = Modifier
) {
    var animStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animStarted = true }

    val months = metrics.coverageMonths
    val fillTarget = ((months ?: 2.0) / 6.0).toFloat().coerceIn(0.05f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = if (animStarted) fillTarget else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "reserve_safety_bar"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("reserve_safety_margin_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Single-row header: title left, mint pill right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Запас прочности семьи",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CharcoalOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (months != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MintSageContainer.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "${ReserveStoryFormatter.formatOneDecimal(months)} мес. расходов",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = EmeraldPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Progress track 0..6 months with golden tick at 3 months (50%)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFE5EBE6))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFill)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(EmeraldPrimary)
                        )
                    }
                    // 3-month Golden Standard vertical milestone tick at 50%
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        val xMid = size.width * 0.5f
                        drawLine(
                            color = BrassSecondary,
                            start = Offset(xMid, 0f),
                            end = Offset(xMid, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "0 мес.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    Text(
                        text = "3 мес. (Золотой стандарт)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrassSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 46.dp)
                    )
                    Text(
                        text = "6 мес.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }

            // Caption beneath scale
            val threeMonthTarget = metrics.threeMonthsTargetRub
            if (threeMonthTarget != null && threeMonthTarget > 0.0) {
                Text(
                    text = "Сейчас: ${OnboardingFormatters.formatRub(metrics.initialAmount)} • Ориентир на 3 мес.: ~${OnboardingFormatters.formatRub(threeMonthTarget)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }

            // Calm supportive insight pill (replaces old alarming red/pink banner)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MintSageContainer.copy(alpha = 0.56f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = BrassSecondary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            append(insight.prefix)
                            if (!insight.boldAmount.isNullOrBlank()) {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                                    append(insight.boldAmount)
                                }
                            }
                            append(insight.suffix)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.5.sp
                        ),
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun ReserveMoneyWorkCard(
    instrumentCopy: ReserveInstrumentCopy,
    instruments: List<PortfolioInstrumentLine>,
    metrics: ReserveComparisonMetrics,
    modifier: Modifier = Modifier
) {
    val totalDeposited = (metrics.initialAmount + metrics.monthlyContribution * metrics.termMonths)
        .coerceAtLeast(0.0)
    val pureYieldGain = (metrics.projectedReserve - totalDeposited).coerceAtLeast(0.0)

    val reserveSlices = remember(instruments, metrics.initialAmount, metrics.monthlyContribution) {
        val baseAmount = if (metrics.initialAmount > 0.0) metrics.initialAmount else metrics.monthlyContribution
        val suffix = if (metrics.initialAmount > 0.0) "" else "/мес"
        instruments.mapNotNull { inst ->
            val name = PortfolioAnalytics.sanitizeStrategyText(inst.name)?.takeIf { it.isNotBlank() }
                ?: PortfolioAnalytics.sanitizeStrategyText(inst.productType)?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val share = inst.share?.takeIf { it > 0.0 } ?: (100.0 / instruments.size.coerceAtLeast(1))
            val amt = inst.amount?.takeIf { it > 0.0 }
                ?: if (baseAmount > 0.0) baseAmount * share / 100.0 else null
            PortfolioSliceItem(
                name = name,
                sharePercent = share,
                amountRub = amt,
                amountSuffix = suffix,
                yieldPercent = inst.yield?.takeIf { it > 0.0 }
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("reserve_money_work_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top: Exact instrument explanation from calculation
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = instrumentCopy.sectionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = instrumentCopy.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = EmeraldPrimary
                )
                Text(
                    text = instrumentCopy.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }

            // Middle: 3 compact columns in a single soft-tinted strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmStoneSurfaceVariant.copy(alpha = 0.62f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ReserveCompactMetricColumn(
                        label = "Старт",
                        value = OnboardingFormatters.formatRub(metrics.initialAmount),
                        subValue = null,
                        align = Alignment.Start,
                        modifier = Modifier.weight(1f)
                    )
                    ReserveCompactMetricColumn(
                        label = "В месяц",
                        value = OnboardingFormatters.formatRub(metrics.monthlyContribution),
                        subValue = null,
                        align = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(0.9f)
                    )
                    ReserveCompactMetricColumn(
                        label = "Через ${termLabelRu(metrics.termMonths)}",
                        value = OnboardingFormatters.formatRub(metrics.projectedReserve),
                        subValue = "~${OnboardingFormatters.formatPercent(metrics.yieldPercent)} год.",
                        align = Alignment.End,
                        valueColor = EmeraldPrimary,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }

            // Exact reserve portfolio instruments breakdown (with Donut diagram when 2+ instruments)
            if (reserveSlices.size >= 2) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = SubtleHairlineOutline
                )
                PortfolioCompositionDiagramBlock(
                    slices = reserveSlices,
                    sectionLabel = "СОСТАВ РЕЗЕРВА В ВАШЕМ РАСЧЁТЕ",
                    centerValue = "~${OnboardingFormatters.formatPercent(metrics.yieldPercent)}",
                    centerCaption = "ожид. доходность",
                    testTagPrefix = "reserve_portfolio"
                )
            } else if (reserveSlices.size == 1) {
                val single = reserveSlices.first()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintSageContainer.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ИНСТРУМЕНТ В РАСЧЁТЕ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BrassSecondary
                        )
                        Text(
                            text = single.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CharcoalOnBackground,
                            maxLines = 3
                        )
                        val metaParts = buildList {
                            single.amountRub?.takeIf { it > 0.0 }?.let {
                                add("${OnboardingFormatters.formatRub(it)}${single.amountSuffix}")
                            }
                            add("ориентир ~${OnboardingFormatters.formatPercent(single.yieldPercent ?: metrics.yieldPercent)} год.")
                        }
                        Text(
                            text = metaParts.joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp
                            ),
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            if (pureYieldGain >= 100.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                            append("За ${termLabelRu(metrics.termMonths)} резерв дополнительно принесёт около ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                                append("+${OnboardingFormatters.formatRub(pureYieldGain)}")
                            }
                            append(" процентного дохода при свободном доступе к деньгам.")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun ReserveCompactMetricColumn(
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
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 14.sp
            ),
            color = MutedSageOnSurfaceVariant,
            maxLines = 2
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor,
            maxLines = 2
        )
        if (!subValue.isNullOrBlank()) {
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = EmeraldPrimary.copy(alpha = 0.85f),
                maxLines = 2
            )
        }
    }
}
