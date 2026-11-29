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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import kotlin.math.roundToInt

data class LifeStoryDetails(
    val monthlyPremium: Double,
    val annualPremium: Double,
    val paidFromStart: Boolean,
    val insuranceLimit: Double,
    val leverageMultiplier: Int,
    val termYears: Int,
    val targetYear: Int,
    val taxBenefitTotal: Double,
    val insurerName: String,
    val programTitle: String,
    val coveredRisks: List<String>
)

/**
 * Pure-JVM formatter for the redesigned "Защита жизни и здоровья" (Risk Life Protection) slide.
 * All premiums, limits, leverage ratios, term years, and tax benefits come directly from the client's plan.
 */
object LifeStoryFormatter {

    val defaultCoveredRisks: List<String> = listOf(
        "Уход из жизни по любой причине (включая болезни) — выплата семье в обход 6-месячного срока наследства",
        "Несчастный случай и тяжёлые травмы",
        "Инвалидность I и II группы — деньги на лечение и реабилитацию, если вы не сможете работать"
    )

    fun resolveDetails(
        draft: GoalTuningDraft,
        goalDto: CalculatedGoalResultDto?
    ): LifeStoryDetails {
        val leverage = PresentationInsightsEngine.computeLifeLeverage(draft)
        val paidFromStart = draft.initialCapital > 0.0
        val annualPremium = goalDto?.summary?.annualPremium?.takeIf { it > 0.0 }
            ?: goalDto?.details?.annualPremium?.takeIf { it > 0.0 }
            ?: draft.initialCapital.takeIf { it > 0.0 }
            ?: leverage.annualPremium

        val termYears = (goalDto?.nsjCalculation?.termYears?.takeIf { it > 0 }
            ?: (draft.termMonths / 12.0).roundToInt()).coerceAtLeast(1)
        val targetYear = PresentationInsightsEngine.targetYearForMonths(termYears * 12)

        val insurerName = goalDto?.details?.insurerName?.takeIf { it.isNotBlank() }
            ?: goalDto?.details?.companyName?.takeIf { it.isNotBlank() }
            ?: "СберСтрахование жизни"

        val leverageMultiplier = if (leverage.monthlyPremium > 0.0) {
            (leverage.insuranceLimit / leverage.monthlyPremium).roundToInt().coerceAtLeast(1)
        } else {
            0
        }

        return LifeStoryDetails(
            monthlyPremium = leverage.monthlyPremium,
            annualPremium = annualPremium,
            paidFromStart = paidFromStart,
            insuranceLimit = leverage.insuranceLimit,
            leverageMultiplier = leverageMultiplier,
            termYears = termYears,
            targetYear = targetYear,
            taxBenefitTotal = leverage.taxBenefitTotal,
            insurerName = insurerName,
            programTitle = "Рисковое страхование жизни",
            coveredRisks = defaultCoveredRisks
        )
    }

    fun buildHeadline(): String =
        "Пока вы создаёте капитал, ваш главный актив — вы сами."

    fun buildContributionSubcaption(details: LifeStoryDetails): String {
        val annualStr = "${OnboardingFormatters.formatRub(details.annualPremium)}/год"
        return if (details.paidFromStart) {
            "или $annualStr (оплачено из старта)"
        } else {
            "или $annualStr"
        }
    }

    fun buildShieldDurationCaption(details: LifeStoryDetails): String =
        "на все ${yearsPhrase(details.termYears)} (до ${details.targetYear} г.)"

    fun buildProgramSubtitle(details: LifeStoryDetails): String {
        val annualStr = OnboardingFormatters.formatRub(details.annualPremium)
        return if (details.paidFromStart) {
            "${details.insurerName} • Годовой взнос $annualStr (выделен из стартового капитала)"
        } else {
            "${details.insurerName} • Годовой взнос $annualStr"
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
 * Redesigned "Защита жизни и здоровья" slide:
 *  - Block 1: Athena voice card ("АФИНА • ЗАЩИТА ПЛАНА И СЕМЬИ", no step count, no duplicate tax badge)
 *  - Block 2: Protective Leverage Hero Card (Contribution -> ×N -> Family Capital + 3 human-readable risks)
 *  - Block 3: Compact Program & Tax Deduction Card (Risk Life Insurance, zero invented 5% yield, single 13% tax badge)
 *  - Block 4: Live Quick Questions to Athena
 */
@Composable
fun LifeStoryScreen(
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
    val details = remember(draft, goalDto) {
        LifeStoryFormatter.resolveDetails(draft, goalDto)
    }
    val questions = remember(dashboard, draft, allDrafts, overview) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.LIFE,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts,
            overview = overview
        )
    }

    val bodyAnnotated = remember(details) {
        buildAnnotatedString {
            append("Резерв защитит от мелких штормов, но при серьёзной беде нужна тяжёлая артиллерия. За ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                append("${OnboardingFormatters.formatRub(details.monthlyPremium)}/мес")
            }
            append(" мы с первого дня создаём для вашей семьи гарантированный капитал ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)) {
                append(OnboardingFormatters.formatRub(details.insuranceLimit))
            }
            append(" — быстрое финансовое плечо и дополнительное наследство.")
        }
    }

    val reveal = rememberAthenaPresentationChoreography(
        transitionKey = "life_story_${goalStep.id}",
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
            .testTag("wizard_life_story_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // BLOCK 1: Athena's voice (AI-first)
        AthenaPresentationVoiceCard(
            badgeTag = "АФИНА • ЗАЩИТА ПЛАНА И СЕМЬИ",
            headline = LifeStoryFormatter.buildHeadline(),
            body = bodyAnnotated,
            revealState = reveal,
            thinkingLabel = "Афина рассчитывает защитное плечо для семьи",
            cardTestTag = "life_athena_voice_card"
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
                // BLOCK 2: Protective Leverage Hero Card + 3 human-readable risks
                LifeLeverageHeroCard(
                    details = details,
                    modifier = Modifier.graphicsLayer {
                        alpha = b2.value
                        translationY = (1f - b2.value) * slidePx
                    }
                )

                // BLOCK 3: Compact Program & Tax Bonus Card (single tax badge on screen, zero fake 5% yield)
                LifeProgramAndTaxCard(
                    details = details,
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
private fun LifeAthenaVoiceCard(
    details: LifeStoryDetails,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("life_athena_voice_card")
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
                    text = "АФИНА • ЗАЩИТА ПЛАНА И СЕМЬИ",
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
                text = LifeStoryFormatter.buildHeadline(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            Text(
                text = buildAnnotatedString {
                    append("Резерв защитит от мелких штормов, но при серьёзной беде нужна тяжёлая артиллерия. За ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = CharcoalOnBackground)) {
                        append("${OnboardingFormatters.formatRub(details.monthlyPremium)}/мес")
                    }
                    append(" мы с первого дня создаём для вашей семьи гарантированный капитал ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)) {
                        append(OnboardingFormatters.formatRub(details.insuranceLimit))
                    }
                    append(" — быстрое финансовое плечо и дополнительное наследство.")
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
private fun LifeLeverageHeroCard(
    details: LifeStoryDetails,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("life_leverage_hero_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "КАК РАБОТАЕТ ЗАЩИТНОЕ ПЛЕЧО (С 1-ГО ДНЯ)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 0.65.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = BrassSecondary
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 280.dp && fontScale < 1.2f
                if (sideBySide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LifeContributionTile(
                            details = details,
                            modifier = Modifier
                                .weight(0.92f)
                                .fillMaxHeight()
                        )
                        LifeMultiplierConnector(
                            multiplier = details.leverageMultiplier,
                            vertical = false
                        )
                        LifeShieldCapitalTile(
                            details = details,
                            modifier = Modifier
                                .weight(1.08f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifeContributionTile(
                            details = details,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LifeMultiplierConnector(
                            multiplier = details.leverageMultiplier,
                            vertical = true
                        )
                        LifeShieldCapitalTile(
                            details = details,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = SubtleHairlineOutline
            )

            // 3 human-readable covered risks
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    text = "Что закрывает полис:",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MutedSageOnSurfaceVariant
                )
                details.coveredRisks.forEach { riskText ->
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
                            text = riskText,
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
}

@Composable
private fun LifeContributionTile(
    details: LifeStoryDetails,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Ваш взнос",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = MutedSageOnSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "${OnboardingFormatters.formatRub(details.monthlyPremium)}/мес",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = CharcoalOnBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = LifeStoryFormatter.buildContributionSubcaption(details),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.5.sp
                ),
                color = MutedSageOnSurfaceVariant
            )
        }
    }
}

@Composable
private fun LifeShieldCapitalTile(
    details: LifeStoryDetails,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EmeraldPrimary,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0E4536), EmeraldPrimary)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = Color(0xFFF6D58E),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Капитал для семьи сразу",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFF6D58E),
                    maxLines = 2
                )
            }
            Text(
                text = OnboardingFormatters.formatRub(details.insuranceLimit),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = LifeStoryFormatter.buildShieldDurationCaption(details),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.5.sp
                ),
                color = Color(0xFFCAE0D6)
            )
        }
    }
}

@Composable
private fun LifeMultiplierConnector(
    multiplier: Int,
    vertical: Boolean
) {
    if (vertical) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ParchmentGoldContainer,
            border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (multiplier > 1) {
                    Text(
                        text = "×$multiplier",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldPrimary
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = BrassSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (multiplier > 1) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer,
                    border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "×$multiplier",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MintSageContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun LifeProgramAndTaxCard(
    details: LifeStoryDetails,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("life_program_and_tax_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ИНСТРУМЕНТ В ПЛАНЕ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = details.programTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = EmeraldPrimary
                )
                Text(
                    text = LifeStoryFormatter.buildProgramSubtitle(details),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }

            Text(
                text = "Это чистая защита без переплаты за инвестиционную оболочку: максимум страхового покрытия за минимальный взнос.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp
                ),
                color = CharcoalOnBackground.copy(alpha = 0.88f)
            )

            // Single tax deduction pill on the entire screen
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MintSageContainer.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.16f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("life_tax_bonus_pill")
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
                            if (details.taxBenefitTotal > 0.0) {
                                append("Государство вернёт 13% по социальному вычету — около ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EmeraldPrimary)) {
                                    append("+${OnboardingFormatters.formatRub(details.taxBenefitTotal)}")
                                }
                                append(" за срок программы.")
                            } else {
                                append("Государство вернёт 13% от годовых взносов по социальному налоговому вычету (при сроке договора от 5 лет).")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = CharcoalOnBackground
                    )
                }
            }
        }
    }
}
