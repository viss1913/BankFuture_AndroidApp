package com.example.ui.dashboard.review

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.util.OnboardingFormatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class StoryBudgetSplit(
    val goalsAmount: Double,
    val goalsPct: Int,
    val lifeAmount: Double,
    val lifePct: Int,
    val hasIncome: Boolean
)

data class StoryStepDownInsight(
    val text: String,
    val highlightAmount: String?,
    val isDeficitWarning: Boolean = false
)

/**
 * Pure-JVM dynamic narrative & metric builder for Screen 0 (Story Intro of the Financial Plan).
 */
object StoryIntroFormatter {

    fun buildHeadline(overview: PlanMonthlyOverview): String {
        if (overview.budgetStatus == BudgetHealthStatus.DEFICIT) {
            return "План вырастит капитал до ${OnboardingFormatters.formatRub(overview.totalTargetCapital)} — осталось мягко выровнять платёж."
        }
        val init = overview.totalInitialCapital
        val target = overview.totalTargetCapital
        if (init > 0.0 && target / init >= 2.0) {
            val multiplier = (target / init).roundToInt().coerceAtLeast(2)
            return "Ваш капитал вырастет в $multiplier ${timesWord(multiplier)}, а привычный образ жизни не изменится."
        }
        if (target > 0.0) {
            return "Вы соберёте ${OnboardingFormatters.formatRub(target)}, а привычный образ жизни не изменится."
        }
        return "Ваш персональный финансовый план готов — и комфортно ложится в бюджет."
    }

    fun buildSubtitle(
        overview: PlanMonthlyOverview,
        presentationGoals: List<PresentationGoalStep>
    ): String {
        val count = overview.goalsCount.coerceAtLeast(presentationGoals.size)
        val highlights = buildGoalRangePhrase(presentationGoals)
        val goalsClause = if (highlights != null) {
            "Я просчитала все $count ${yourGoalsPhrase(count)}: $highlights."
        } else {
            "Я просчитала все $count ${yourGoalsPhrase(count)} с учётом инфляции и доходности."
        }
        return if (overview.budgetStatus == BudgetHealthStatus.DEFICIT) {
            "$goalsClause Сейчас платёж чуть выше свободного остатка — давайте покажу, как это устроено и как сделать нагрузку комфортной."
        } else {
            "$goalsClause Нам не придётся урезать ваши текущие расходы — давайте покажу, как это сработает."
        }
    }

    fun computeBudgetSplit(overview: PlanMonthlyOverview): StoryBudgetSplit {
        val income = overview.householdIncome
        val monthly = overview.totalMonthlyPayment.coerceAtLeast(0.0)
        if (income != null && income > 0.0) {
            val goalsPct = ((monthly / income) * 100.0).roundToInt().coerceIn(1, 99)
            val lifePct = (100 - goalsPct).coerceAtLeast(1)
            val lifeAmount = (income - monthly).coerceAtLeast(0.0)
            return StoryBudgetSplit(
                goalsAmount = monthly,
                goalsPct = goalsPct,
                lifeAmount = lifeAmount,
                lifePct = lifePct,
                hasIncome = true
            )
        }
        return StoryBudgetSplit(
            goalsAmount = monthly,
            goalsPct = 15,
            lifeAmount = 0.0,
            lifePct = 85,
            hasIncome = false
        )
    }

    fun buildPeakDropInsight(overview: PlanMonthlyOverview): StoryStepDownInsight {
        if (overview.budgetStatus == BudgetHealthStatus.DEFICIT) {
            val deficit = abs(overview.cashflowBalanceAfterPlan ?: 0.0)
            return StoryStepDownInsight(
                text = "Сейчас не хватает ${OnboardingFormatters.formatRub(deficit)}/мес после всех расходов. Нажмите здесь, чтобы сразу подобрать комфортный вариант.",
                highlightAmount = null,
                isDeficitWarning = true
            )
        }

        val payingGoals = overview.goalShares.filter { it.monthlyAmount > 1.0 }
        if (payingGoals.size >= 2 && overview.totalMonthlyPayment > 0.0) {
            val minTerm = payingGoals.minOf { it.termMonths }
            val longerGoals = payingGoals.filter { it.termMonths > minTerm }
            if (longerGoals.isNotEmpty()) {
                val closingBatch = payingGoals.filter { it.termMonths == minTerm }
                val primaryClosing = closingBatch.maxByOrNull { it.monthlyAmount }!!
                val remainingMonthly = longerGoals.sumOf { it.monthlyAmount }
                val savings = overview.totalMonthlyPayment - remainingMonthly
                if (savings >= 1_000.0 && remainingMonthly > 0.0) {
                    val years = (minTerm / 12.0).roundToInt().coerceAtLeast(1)
                    val ratio = overview.totalMonthlyPayment / remainingMonthly
                    val dropWord = when {
                        ratio >= 2.6 -> "втрое"
                        ratio >= 1.8 -> "вдвое"
                        ratio >= 1.35 -> "почти в полтора раза"
                        else -> "заметно"
                    }
                    val amountText = "${OnboardingFormatters.formatRub(remainingMonthly)}/мес"
                    return StoryStepDownInsight(
                        text = "И это пик: через ${yearsPhrase(years)}, когда закроем цель «${primaryClosing.goalName}», платёж снизится $dropWord — до ",
                        highlightAmount = amountText,
                        isDeficitWarning = false
                    )
                }
            }
        }

        val rest = overview.cashflowBalanceAfterPlan
        return if (rest != null && rest > 0.0) {
            StoryStepDownInsight(
                text = "Комфортный темп: после всех расходов и взносов на руках остаётся свободный запас ",
                highlightAmount = "${OnboardingFormatters.formatRub(rest)}/мес",
                isDeficitWarning = false
            )
        } else {
            StoryStepDownInsight(
                text = "Платёж распределён по всем целям с учётом их сроков и инфляции.",
                highlightAmount = null,
                isDeficitWarning = false
            )
        }
    }

    private fun buildGoalRangePhrase(goals: List<PresentationGoalStep>): String? {
        if (goals.isEmpty()) return null
        val hasReserve = goals.any { it.stepKind == ReviewWizardStep.RESERVE }
        val mainGoal = goals.firstOrNull { it.stepKind == ReviewWizardStep.MAIN_GOAL }
        val pensionGoal = goals.firstOrNull { it.stepKind == ReviewWizardStep.PENSION }

        val mainName = mainGoal?.draft?.goalName?.lowercase()
        val hasPension = pensionGoal != null

        return when {
            hasReserve && mainName != null && hasPension ->
                "от финансовой подушки до «${mainGoal.draft.goalName}» и пенсии"
            hasReserve && hasPension ->
                "от финансовой подушки до достойной пенсии"
            hasReserve && mainName != null ->
                "от финансовой подушки до цели «${mainGoal.draft.goalName}»"
            mainName != null && hasPension ->
                "от цели «${mainGoal.draft.goalName}» до пенсионного капитала"
            else -> null
        }
    }

    private fun timesWord(n: Int): String = when {
        n % 100 in 11..14 -> "раз"
        n % 10 in 2..4 -> "раза"
        else -> "раз"
    }

    private fun yourGoalsPhrase(count: Int): String = when {
        count % 100 in 11..14 -> "ваших целей"
        count % 10 == 1 -> "вашу цель"
        count % 10 in 2..4 -> "ваши цели"
        else -> "ваших целей"
    }

    private fun yearsPhrase(years: Int): String = when {
        years % 100 in 11..14 -> "$years лет"
        years % 10 == 1 -> "$years год"
        years % 10 in 2..4 -> "$years года"
        else -> "$years лет"
    }
}

/**
 * Screen 0 — Full-viewport (100vh) Apple/Stories-inspired opening of the Financial Plan presentation.
 * Zero bureaucratic headers, zero progress bars, zero "Skip / Dashboard" escape hatches:
 *   Block 1: Athena's confident summary headline + 2-3 line narrative
 *   Block 2: Deep Forest Emerald Hero Capital card (with 800ms count-up animation)
 *   Block 3: Budget Comfort card (2-segment visual bar + peak step-down insight)
 *   Block 4: Single bold bottom CTA "Посмотреть, как это устроено →" (plus swipe left/up support)
 */
@Composable
fun WizardStoryIntroScreen(
    overview: PlanMonthlyOverview,
    presentationGoals: List<PresentationGoalStep>,
    animateEntrance: Boolean,
    onStepRevealed: () -> Unit,
    onStartStory: () -> Unit,
    onOpenBudgetBalancer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headline = remember(overview) { StoryIntroFormatter.buildHeadline(overview) }
    val subtitle = remember(overview, presentationGoals) {
        StoryIntroFormatter.buildSubtitle(overview, presentationGoals)
    }
    val subtitleAnnotated = remember(subtitle) { AnnotatedString(subtitle) }
    val budgetSplit = remember(overview) { StoryIntroFormatter.computeBudgetSplit(overview) }
    val peakInsight = remember(overview) { StoryIntroFormatter.buildPeakDropInsight(overview) }

    val reveal = rememberAthenaPresentationChoreography(
        transitionKey = "story_intro_${overview.goalsCount}_${overview.totalTargetCapital.roundToLong()}",
        messageLength = subtitleAnnotated.length,
        animateEntrance = animateEntrance,
        thinkingDurationMs = 640L,
        pauseAfterTextMs = 220L
    )

    val easeOut = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val block2Progress = remember { Animatable(if (animateEntrance) 0f else 1f) }
    val block3Progress = remember { Animatable(if (animateEntrance) 0f else 1f) }
    val block4Progress = remember { Animatable(if (animateEntrance) 0f else 1f) }
    val heroCountFraction = remember { Animatable(if (animateEntrance) 0f else 1f) }

    LaunchedEffect(reveal.isUiVisible, animateEntrance, overview.totalTargetCapital) {
        if (!reveal.isUiVisible) return@LaunchedEffect
        onStepRevealed()
        if (animateEntrance) {
            launch { block2Progress.animateTo(1f, tween(380, easing = easeOut)) }
            launch {
                delay(60)
                heroCountFraction.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
            }
            launch {
                delay(120)
                block3Progress.animateTo(1f, tween(380, easing = easeOut))
            }
            launch {
                delay(210)
                block4Progress.animateTo(1f, tween(360, easing = easeOut))
            }
        } else {
            block2Progress.snapTo(1f)
            block3Progress.snapTo(1f)
            block4Progress.snapTo(1f)
            heroCountFraction.snapTo(1f)
        }
    }

    val displayedHeroCapital = (overview.totalTargetCapital * heroCountFraction.value.toDouble())
        .roundToLong()
        .toDouble()

    val density = LocalDensity.current
    val slideOffsetPx = with(density) { 14.dp.toPx() }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(reveal.isUiVisible) {
                detectDragGestures(
                    onDragStart = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                    onDragEnd = {
                        if (reveal.isUiVisible &&
                            (dragAccumX < -90f || (dragAccumY < -110f && abs(dragAccumY) > abs(dragAccumX)))
                        ) {
                            onStartStory()
                        }
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        dragAccumX += dragAmount.x
                        dragAccumY += dragAmount.y
                    }
                )
            }
            .testTag("wizard_story_intro_screen"),
        contentAlignment = Alignment.Center
    ) {
        val needsFallbackScroll = maxHeight < 630.dp || density.fontScale >= 1.25f
        val compactSpacing = maxHeight < 710.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .then(if (needsFallbackScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(
                    horizontal = 20.dp,
                    vertical = if (compactSpacing) 12.dp else 18.dp
                ),
            verticalArrangement = if (needsFallbackScroll) {
                Arrangement.spacedBy(12.dp)
            } else {
                Arrangement.SpaceBetween
            }
        ) {
            // Content stack (Block 1 always AI-first, Blocks 2 & 3 appear smoothly once Athena finishes)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compactSpacing) 10.dp else 14.dp)
            ) {
                // BLOCK 1: Athena Consultant Intro Card (AI-first)
                AthenaPresentationVoiceCard(
                    badgeTag = "АФИНА • ВАШ ФИНАНСОВЫЙ ПЛАН",
                    headline = headline,
                    body = subtitleAnnotated,
                    revealState = reveal,
                    thinkingLabel = "Афина подводит главный итог вашего плана",
                    compact = compactSpacing,
                    cardTestTag = "story_intro_athena_card"
                )

                AnimatedVisibility(
                    visible = reveal.isUiVisible,
                    enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 16 }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (compactSpacing) 10.dp else 14.dp)
                    ) {
                        // BLOCK 2: Deep Forest Emerald Hero Scale Card
                        StoryIntroHeroCapitalCard(
                            animatedHeroCapital = displayedHeroCapital,
                            totalInitialCapital = overview.totalInitialCapital,
                            totalMonthlyPayment = overview.totalMonthlyPayment,
                            totalStateBenefit = overview.totalStateBenefit,
                            compact = compactSpacing,
                            modifier = Modifier.graphicsLayer {
                                alpha = block2Progress.value
                                translationY = (1f - block2Progress.value) * slideOffsetPx
                            }
                        )

                        // BLOCK 3: Budget Comfort Card
                        StoryIntroBudgetComfortCard(
                            split = budgetSplit,
                            insight = peakInsight,
                            compact = compactSpacing,
                            onInsightClick = if (peakInsight.isDeficitWarning) onOpenBudgetBalancer else null,
                            modifier = Modifier.graphicsLayer {
                                alpha = block3Progress.value
                                translationY = (1f - block3Progress.value) * slideOffsetPx
                            }
                        )
                    }
                }
            }

            if (needsFallbackScroll) {
                Spacer(modifier = Modifier.height(6.dp))
            }

            // BLOCK 4: Single Full-Width Emerald Continue CTA (56dp, 28dp radius)
            AnimatedVisibility(
                visible = reveal.isUiVisible,
                enter = fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 4 }
            ) {
                Button(
                    onClick = onStartStory,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE5C478),
                        contentColor = Color(0xFF14110A)
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .graphicsLayer {
                            alpha = block4Progress.value
                            translationY = (1f - block4Progress.value) * slideOffsetPx
                        }
                        .testTag("wizard_start_btn")
                ) {
                    Text(
                        text = "Посмотреть цели и портфели",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryIntroAthenaCard(
    headline: String,
    subtitle: String,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("story_intro_athena_card")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 18.dp,
                vertical = if (compact) 14.dp else 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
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
                    text = "АФИНА • ВАШ ФИНАНСОВЫЙ ПЛАН",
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
                    fontSize = if (compact) 20.sp else 22.sp,
                    lineHeight = if (compact) 25.sp else 28.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (compact) 13.5.sp else 14.5.sp,
                    lineHeight = if (compact) 19.sp else 20.5.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = CharcoalOnBackground.copy(alpha = 0.86f)
            )
        }
    }
}

@Composable
private fun StoryIntroHeroCapitalCard(
    animatedHeroCapital: Double,
    totalInitialCapital: Double,
    totalMonthlyPayment: Double,
    totalStateBenefit: Double,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF141B26),
        border = BorderStroke(1.dp, Color(0xFFE5C478).copy(alpha = 0.45f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("story_intro_hero_capital_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A2231),
                            Color(0xFF101620)
                        )
                    )
                )
                .padding(
                    horizontal = 20.dp,
                    vertical = if (compact) 16.dp else 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ВАШ КАПИТАЛ ПО ИТОГАМ ВСЕХ ЦЕЛЕЙ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        letterSpacing = 0.75.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFE5C478)
                )
                Text(
                    text = OnboardingFormatters.formatRub(animatedHeroCapital),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if (compact) 30.sp else 34.sp,
                        lineHeight = if (compact) 35.sp else 39.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFF6F1E6),
                    maxLines = 2,
                    modifier = Modifier.testTag("story_intro_hero_amount")
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = Color(0xFFE5C478).copy(alpha = 0.22f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "На старте",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = Color(0xFFA6B0BE)
                    )
                    Text(
                        text = OnboardingFormatters.formatRub(totalInitialCapital),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFFF6F1E6),
                        maxLines = 2
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Инвестиции в цели",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = Color(0xFFA6B0BE)
                    )
                    Text(
                        text = "${OnboardingFormatters.formatRub(totalMonthlyPayment)} / мес",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFFE5C478),
                        maxLines = 2
                    )
                }
            }

            if (totalStateBenefit > 0.0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF285540).copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color(0xFFE6CE98).copy(alpha = 0.32f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFEBD08B),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Включая +${OnboardingFormatters.formatRub(totalStateBenefit)} от государства (вычеты и софинансирование)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 16.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFFF6E7BE)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryIntroBudgetComfortCard(
    split: StoryBudgetSplit,
    insight: StoryStepDownInsight,
    compact: Boolean,
    onInsightClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("story_intro_budget_card")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 18.dp,
                vertical = if (compact) 13.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 11.dp)
        ) {
            Text(
                text = "Баланс вашего бюджета",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = CharcoalOnBackground
            )

            // 8dp horizontal 2-segment bar (4dp radius)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(split.goalsPct.coerceAtLeast(4).toFloat())
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (insight.isDeficitWarning) TerracottaError else EmeraldPrimary)
                )
                Box(
                    modifier = Modifier
                        .weight(split.lifePct.coerceAtLeast(4).toFloat())
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFDDE7DF))
                )
            }

            // Edge-aligned single-row captions
            if (split.hasIncome) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CharcoalOnBackground)) {
                                append(OnboardingFormatters.formatRub(split.goalsAmount))
                            }
                            withStyle(SpanStyle(color = MutedSageOnSurfaceVariant)) {
                                append(" (${split.goalsPct}% на цели)")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CharcoalOnBackground)) {
                                append(OnboardingFormatters.formatRub(split.lifeAmount))
                            }
                            withStyle(SpanStyle(color = MutedSageOnSurfaceVariant)) {
                                append(" (${split.lifePct}% на жизнь)")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "Взнос на цели: ${OnboardingFormatters.formatRub(split.goalsAmount)}/мес",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    color = CharcoalOnBackground
                )
            }

            // Soft mint/beige insight pill inside card
            val pillBg = if (insight.isDeficitWarning) {
                TerracottaError.copy(alpha = 0.10f)
            } else {
                MintSageContainer.copy(alpha = 0.62f)
            }
            val pillBorder = if (insight.isDeficitWarning) {
                TerracottaError.copy(alpha = 0.30f)
            } else {
                EmeraldPrimary.copy(alpha = 0.15f)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onInsightClick != null) {
                            Modifier.clickable(onClick = onInsightClick)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = if (insight.isDeficitWarning) TerracottaError else BrassSecondary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            append(insight.text)
                            if (!insight.highlightAmount.isNullOrBlank()) {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                                    append(insight.highlightAmount)
                                }
                                append(".")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}
