package com.example.ui.dashboard.review

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import com.example.R
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaRevealPhase
import com.example.ui.onboarding.components.AthenaThinkingLoader
import com.example.ui.onboarding.components.rememberAthenaChoreography
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.util.OnboardingFormatters
import kotlinx.coroutines.delay
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Stable
class AthenaPresentationRevealState(
    val phase: AthenaRevealPhase,
    val visibleChars: Int,
    val isThinking: Boolean,
    val isTyping: Boolean,
    val isUiVisible: Boolean,
    val skipToReady: () -> Unit
) {
    fun sliceAnnotated(full: AnnotatedString): AnnotatedString {
        if (!isTyping) return full
        val safeLen = visibleChars.coerceIn(0, full.length)
        return buildAnnotatedString {
            append(full.subSequence(0, safeLen))
            append("▍")
        }
    }

    fun slicePlain(full: String): String {
        if (!isTyping) return full
        val safeLen = visibleChars.coerceIn(0, full.length)
        return "${full.take(safeLen)}▍"
    }
}

@Composable
fun rememberAthenaPresentationChoreography(
    transitionKey: Any,
    messageLength: Int,
    animateEntrance: Boolean,
    thinkingDurationMs: Long = 620L,
    pauseAfterTextMs: Long = 220L,
    charsPerTick: Int = 3,
    tickDelayMs: Long = 14L
): AthenaPresentationRevealState {
    val latestLen = rememberUpdatedState(messageLength)
    var phase by remember(transitionKey) {
        mutableStateOf(if (animateEntrance) AthenaRevealPhase.THINKING else AthenaRevealPhase.READY)
    }
    var visibleChars by remember(transitionKey) {
        mutableIntStateOf(if (animateEntrance) 0 else messageLength)
    }
    var isSkipped by remember(transitionKey) { mutableStateOf(!animateEntrance) }

    LaunchedEffect(transitionKey, isSkipped, animateEntrance) {
        if (!animateEntrance || isSkipped) {
            visibleChars = latestLen.value
            phase = AthenaRevealPhase.READY
            return@LaunchedEffect
        }

        phase = AthenaRevealPhase.THINKING
        visibleChars = 0
        delay(thinkingDurationMs)

        phase = AthenaRevealPhase.TYPING
        while (visibleChars < latestLen.value) {
            visibleChars = (visibleChars + charsPerTick).coerceAtMost(latestLen.value)
            delay(tickDelayMs)
        }

        phase = AthenaRevealPhase.PAUSE_BEFORE_UI
        delay(pauseAfterTextMs)

        phase = AthenaRevealPhase.READY
    }

    val isThinking = phase == AthenaRevealPhase.THINKING
    val isTyping = phase == AthenaRevealPhase.TYPING
    val isUiVisible = phase == AthenaRevealPhase.READY

    return remember(phase, visibleChars, isThinking, isTyping, isUiVisible) {
        AthenaPresentationRevealState(
            phase = phase,
            visibleChars = visibleChars,
            isThinking = isThinking,
            isTyping = isTyping,
            isUiVisible = isUiVisible,
            skipToReady = { isSkipped = true }
        )
    }
}

@Composable
fun AthenaPresentationVoiceCard(
    badgeTag: String,
    headline: String,
    body: AnnotatedString,
    revealState: AthenaPresentationRevealState,
    thinkingLabel: String = "Афина готовит разбор этого раздела",
    compact: Boolean = false,
    accentBorder: Boolean = false,
    cardTestTag: String = "presentation_athena_voice_card",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(
            width = if (accentBorder) 1.2.dp else 1.dp,
            color = if (accentBorder) BrassSecondary.copy(alpha = 0.42f) else SubtleHairlineOutline
        ),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                revealState.skipToReady()
            }
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 18.dp,
                vertical = if (compact) 14.dp else 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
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
                        text = if (revealState.isThinking) "АФИНА • АНАЛИЗИРУЕТ" else badgeTag,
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
                if (revealState.isThinking || revealState.isTyping) {
                    Text(
                        text = "Показать всё",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = if (compact) 20.sp else 21.sp,
                    lineHeight = if (compact) 25.sp else 27.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            AnimatedContent(
                targetState = revealState.isThinking,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(150))
                },
                label = "presentation_athena_thinking_switch"
            ) { thinking ->
                if (thinking) {
                    AthenaThinkingLoader(label = thinkingLabel)
                } else {
                    Text(
                        text = revealState.sliceAnnotated(body),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (compact) 13.5.sp else 14.5.sp,
                            lineHeight = if (compact) 19.sp else 21.sp
                        ),
                        color = CharcoalOnBackground.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

/**
 * Editorial Athena speech card placed at the very top of every presentation screen.
 * Plays the signature onboarding live-typing choreography on first visit to a step
 * (tap anywhere on the card to reveal immediately) and displays instantly on revisited steps.
 */
@Composable
fun AthenaStepSpeechCard(
    transitionKey: Any,
    tag: String,
    title: String,
    message: String,
    secondaryNote: String? = null,
    secondaryIsWarning: Boolean = false,
    animateTyping: Boolean = true,
    onRevealReady: () -> Unit = {}
) {
    val choreography = if (animateTyping) {
        rememberAthenaChoreography(
            transitionKey = transitionKey,
            message = message,
            thinkingDurationMs = 620L,
            pauseAfterTextMs = 220L
        )
    } else {
        null
    }

    val isThinking = choreography?.isThinking == true
    val isTyping = choreography?.isTyping == true
    val isReady = choreography?.isUiVisible ?: true
    val visibleText = choreography?.displayedText ?: message

    LaunchedEffect(transitionKey, isReady) {
        if (isReady) {
            onRevealReady()
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.2.dp, BrassSecondary.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                choreography?.skipToReady?.invoke()
            }
            .testTag("wizard_athena_speech_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AthenaLeafSeal(size = 26.dp)
                    Text(
                        text = if (isThinking) "АФИНА • АНАЛИЗИРУЕТ" else "АФИНА • $tag",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.6.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 14.sp
                        ),
                        color = BrassSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isThinking || isTyping) {
                    Text(
                        text = "Показать всё",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 2
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            AnimatedContent(
                targetState = isThinking,
                transitionSpec = {
                    fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "athena_step_typing_state"
            ) { thinking ->
                if (thinking) {
                    AthenaThinkingLoader(label = "Афина объясняет цифры по этой цели")
                } else {
                    Text(
                        text = if (isTyping) "$visibleText▍" else visibleText,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        color = CharcoalOnBackground.copy(alpha = 0.90f)
                    )
                }
            }

            AnimatedVisibility(
                visible = isReady && !secondaryNote.isNullOrBlank(),
                enter = fadeIn(tween(220)) + expandVertically(tween(240))
            ) {
                secondaryNote?.let { note ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (secondaryIsWarning) TerracottaError.copy(alpha = 0.10f) else MintSageContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = if (secondaryIsWarning) Color(0xFF7D2D1E) else EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReservePresentationStepBody(
    stepNumber: Int,
    totalSteps: Int,
    dashboard: ClientDashboardData,
    goalStep: PresentationGoalStep,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    overview: PlanMonthlyOverview,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val draft = goalStep.draft
    val targetYear = PresentationInsightsEngine.targetYearForMonths(draft.termMonths)
    val metrics = remember(dashboard, draft) {
        PresentationInsightsEngine.computeReserveComparison(dashboard, draft)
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
    val isThinReserve = metrics.coverageMonths != null && metrics.coverageMonths < 3.0
    val coverageNote = metrics.coverageMonths?.let {
        val rounded = (it * 10.0).roundToInt() / 10.0
        val monthsStr = String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')
        if (isThinReserve) {
            if (draft.monthlyReplenishment <= 0.0) {
                "Обратите внимание: сейчас подушка покрывает ~$monthsStr мес. расходов при комфортном ориентире 3–4 мес. В базовом расчёте обязательная доплата не заложена (0 ₽/мес), чтобы не перегружать бюджет — но при появлении свободных средств лучше добровольно усилить резерв."
            } else {
                "Обратите внимание: сейчас подушка покрывает ~$monthsStr мес. расходов, а комфортный ориентир — 3–4 мес. Регулярные пополнения постепенно доведут резерв до безопасного уровня."
            }
        } else {
            "Отлично: подушка ${OnboardingFormatters.formatRub(draft.initialCapital)} закрывает ~$monthsStr мес. расходов — можно спокойно инвестировать без риска срочных продаж."
        }
    } ?: "Эти деньги лежат отдельно от инвестиций и доступны за 1 рабочий день без потери процентов."

    val speech = if (draft.monthlyReplenishment <= 0.0) {
        "Подушка безопасности — ваш фундамент. В этом плане вам не нужно доплачивать за неё каждый месяц: стартовые ${OnboardingFormatters.formatRub(draft.initialCapital)} сразу работают под ~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} годовых и за ${termLabelRu(draft.termMonths)} вырастут до ${OnboardingFormatters.formatRub(draft.projectedCapital)}."
    } else {
        "Подушка безопасности защищает вас от непредвиденных трат, чтобы не трогать долгосрочные инвестиции. Вы вкладываете ${OnboardingFormatters.formatRub(draft.initialCapital)} на старте и по ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес — к $targetYear году резерв вырастет до ${OnboardingFormatters.formatRub(draft.projectedCapital)}."
    }

    val instruments = goalDto?.let { PortfolioAnalytics.resolveGoalInitialInstruments(it) }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Ликвидный резервный портфель"
    val hasMoneyMarketInstrument = instruments.any { inst ->
        val raw = "${inst.name.orEmpty()} ${inst.productType.orEmpty()}".lowercase()
        "денежн" in raw || "lqdt" in raw || "sbmm" in raw || "money_market" in raw || "liquidity" in raw
    }
    val reserveInstrumentFootnote = if (hasMoneyMarketInstrument) {
        "Что такое фонды денежного рынка: биржевой аналог накопительного счёта, где доход начисляется ежедневно по ставке, близкой к ключевой ставке ЦБ. Деньги можно вывести за 1 рабочий день без потери накопленных процентов."
    } else {
        "Резерв хранится в ликвидных инструментах с предсказуемой доходностью и свободным доступом без потери процентов."
    }

    var contentVisible by remember(goalStep.id, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "${goalStep.id}_${draft.initialCapital.toLong()}",
            tag = "ШАГ $stepNumber ИЗ $totalSteps • ПОДУШКА",
            title = draft.goalName,
            message = speech,
            secondaryNote = coverageNote,
            secondaryIsWarning = isThinReserve,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(240)) + expandVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GoalFourKeyNumbersGrid(
                    monthlyAmount = draft.monthlyReplenishment,
                    initialAmount = draft.initialCapital,
                    termMonths = draft.termMonths,
                    targetYear = targetYear,
                    projectedCapital = draft.projectedCapital,
                    yieldPercent = draft.effectiveYieldPercent,
                    monthlyLabel = "Доплата в месяц",
                    endLabel = "Резерв к $targetYear г.",
                    monthlySubtext = if (draft.monthlyReplenishment <= 0.0 && isThinReserve) {
                        "в базе; можно пополнять"
                    } else if (draft.monthlyReplenishment <= 0.0) {
                        "сформирован на старте"
                    } else {
                        null
                    }
                )

                ReserveSafetyGaugeCard(metrics = metrics)

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Куда разместить стартовую сумму",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments,
                        baseRubAmount = draft.initialCapital,
                        isMonthlyFlow = false,
                        stepKind = ReviewWizardStep.RESERVE,
                        footnote = reserveInstrumentFootnote
                    )
                }

                AthenaQuickQaSection(
                    stepKey = goalStep.id,
                    questions = questions
                )
            }
        }
    }
}

@Composable
fun LifePresentationStepBody(
    stepNumber: Int,
    totalSteps: Int,
    dashboard: ClientDashboardData,
    goalStep: PresentationGoalStep,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    overview: PlanMonthlyOverview,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val draft = goalStep.draft
    val targetYear = PresentationInsightsEngine.targetYearForMonths(draft.termMonths)
    val leverage = remember(draft) { PresentationInsightsEngine.computeLifeLeverage(draft) }
    val questions = remember(dashboard, draft, allDrafts, overview) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.LIFE,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts,
            overview = overview
        )
    }
    val instruments = goalDto?.let {
        PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
            .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
    }.orEmpty()
    val rawPortfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Накопительное страхование жизни (НСЖ)"
    val portfolioTitle = if (rawPortfolioTitle.contains("подушка безопасности", ignoreCase = true) ||
        rawPortfolioTitle.equals("Инструмент защиты в плане", ignoreCase = true)
    ) {
        "Накопительное страхование жизни (НСЖ)"
    } else {
        rawPortfolioTitle
    }

    val lifeInstrumentFootnote = buildString {
        append("В полисе НСЖ главная задача — страховой щит на ${OnboardingFormatters.formatRub(draft.computedInsuranceLimit)} с 1-го дня, а ~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год. — консервативный гарантированный доход на накопленные взносы.")
        if (draft.initialCapital > 0.0) {
            append(" Стартовая сумма ${OnboardingFormatters.formatRub(draft.initialCapital)} выделена из стартового капитала как первый годовой взнос по программе.")
        }
    }

    var contentVisible by remember(goalStep.id, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "${goalStep.id}_${draft.monthlyReplenishment.toLong()}",
            tag = "ШАГ $stepNumber ИЗ $totalSteps • ЗАЩИТА",
            title = draft.goalName,
            message = "Пока вы копите капитал, главный актив — ваша способность зарабатывать. За ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес программа сразу открывает страховой щит на ${OnboardingFormatters.formatRub(draft.computedInsuranceLimit)} на все ${termLabelRu(draft.termMonths)}, чтобы цели семьи не сорвались при форс-мажоре.",
            secondaryNote = if (draft.computedTaxBenefit > 0.0) {
                "Приятный бонус: по долгосрочным полисам государство возвращает 13% через налоговый вычет — около +${OnboardingFormatters.formatRub(draft.computedTaxBenefit)} за срок."
            } else {
                "В отличие от обычной страховки, в накопительной программе взносы не сгорают — по окончании срока капитал возвращается вам."
            },
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(240)) + expandVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GoalFourKeyNumbersGrid(
                    monthlyAmount = draft.monthlyReplenishment,
                    initialAmount = draft.initialCapital,
                    termMonths = draft.termMonths,
                    targetYear = targetYear,
                    projectedCapital = draft.computedInsuranceLimit,
                    yieldPercent = draft.effectiveYieldPercent,
                    monthlyLabel = "Взнос за защиту",
                    endLabel = "Страховой щит",
                    initialSubtext = if (draft.initialCapital > 0.0) "первый взнос из старта" else "без стартового взноса",
                    endSubtext = if (draft.effectiveYieldPercent > 0.0) {
                        "гарант. доход ~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год."
                    } else {
                        "покрытие с 1-го дня"
                    }
                )

                LifeLeverageShieldCard(metrics = leverage)

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Программа защиты в плане",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments,
                        baseRubAmount = draft.monthlyReplenishment,
                        isMonthlyFlow = true,
                        stepKind = ReviewWizardStep.LIFE,
                        footnote = lifeInstrumentFootnote
                    )
                }

                AthenaQuickQaSection(
                    stepKey = goalStep.id,
                    questions = questions
                )
            }
        }
    }
}

@Composable
fun PensionPresentationStepBody(
    stepNumber: Int,
    totalSteps: Int,
    dashboard: ClientDashboardData,
    goalStep: PresentationGoalStep,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    overview: PlanMonthlyOverview,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val draft = goalStep.draft
    val targetYear = PresentationInsightsEngine.targetYearForMonths(draft.termMonths)
    val horizonLabel = termLabelRu(draft.termMonths)
    val horizonYears = (draft.termMonths / 12.0).coerceAtLeast(1.0)
    val breakdown = remember(draft) { PresentationInsightsEngine.computeCompoundBreakdown(draft) }
    val questions = remember(dashboard, draft, allDrafts, overview) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.PENSION,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts,
            overview = overview
        )
    }
    val riskLabel = RiskProfileAdvisor.labelRu(
        goalDto?.riskProfileExtended ?: goalDto?.riskProfile ?: draft.riskProfile
    )
    val instruments = goalDto?.let {
        PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
            .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
    }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Основной инвестиционный счёт"

    val isPension = goalDto?.let { PortfolioAnalytics.isPensionGoal(it) }
        ?: (draft.goalTypeId == 1 || draft.goalName.contains("пенси", ignoreCase = true))

    val desiredNow = goalStep.desiredMonthlyIncomeInitial
    val rawDesiredFuture = goalStep.desiredMonthlyIncomeWithInflation
    val impliedInfl = if (desiredNow != null && rawDesiredFuture != null && rawDesiredFuture > desiredNow * 1.02) {
        ((rawDesiredFuture / desiredNow).pow(1.0 / horizonYears) - 1.0) * 100.0
    } else {
        null
    }
    val inflationPct = (goalStep.inflationRatePercent ?: impliedInfl)?.takeIf { it in 0.5..30.0 } ?: 5.6
    val inflationFactor = (1.0 + inflationPct / 100.0).pow(horizonYears)
    val desiredFuture = rawDesiredFuture ?: desiredNow?.let { (it * inflationFactor).roundToLong().toDouble() }

    val payoutIncomeBasis = if (isPension) {
        goalStep.pensionGapFuture
            ?: goalStep.pensionGapToday?.let { it * inflationFactor }
            ?: run {
                val spToday = goalStep.statePensionMonthlyToday
                if (desiredNow != null && spToday != null && desiredNow > spToday) {
                    (desiredNow - spToday) * inflationFactor
                } else null
            }
            ?: desiredFuture
    } else {
        desiredFuture
    }
    val impliedPayoutYield = if (payoutIncomeBasis != null && draft.projectedCapital > 0.0) {
        ((payoutIncomeBasis * 12.0 / draft.projectedCapital) * 100.0).takeIf { it in 4.0..25.0 }
    } else {
        null
    }
    val payoutYieldPct = goalStep.payoutYieldPercent
        ?: goalDto?.summary?.payoutYieldPercent
        ?: goalDto?.passiveIncomeCalculation?.yieldPercent
        ?: impliedPayoutYield
        ?: 10.0

    val pensionModel = remember(
        isPension,
        desiredNow,
        desiredFuture,
        inflationPct,
        payoutYieldPct,
        draft.projectedCapital,
        goalStep.statePensionMonthlyToday,
        goalStep.statePensionMonthlyFuture,
        goalStep.pensionGapToday,
        goalStep.pensionGapFuture,
        dashboard.avgMonthlyIncome
    ) {
        if (isPension && desiredNow != null) {
            computePensionPresentationModel(
                desiredNow = desiredNow,
                desiredFuture = desiredFuture,
                inflationFactor = inflationFactor,
                requiredCapital = draft.projectedCapital,
                payoutYieldPct = payoutYieldPct,
                backendStatePensionToday = goalStep.statePensionMonthlyToday,
                backendStatePensionFuture = goalStep.statePensionMonthlyFuture,
                backendGapToday = goalStep.pensionGapToday,
                backendGapFuture = goalStep.pensionGapFuture,
                clientMonthlyIncome = dashboard.avgMonthlyIncome
            )
        } else {
            null
        }
    }

    val marketAndStatePct = breakdown.marketPct + breakdown.statePct
    val incomeSourcePhrase = if (breakdown.stateSupport > 0.0) {
        "доход портфеля и налоговые льготы"
    } else {
        "инвестиционный доход портфеля"
    }

    val speech = when {
        isPension && pensionModel != null -> buildString {
            append("Ваш ориентир по пенсии — ${OnboardingFormatters.formatRub(pensionModel.desiredNow)}/мес в сегодняшних деньгах. ")
            append("Прогноз государственной пенсии — около ${OnboardingFormatters.formatRub(pensionModel.statePensionToday)}/мес, значит не хватает ${OnboardingFormatters.formatRub(pensionModel.gapToday)}/мес. ")
            append("С учётом инфляции ~${OnboardingFormatters.formatPercent(inflationPct)} в год к $targetYear году это уже ${OnboardingFormatters.formatRub(pensionModel.gapFuture)}/мес. ")
            append("Чтобы получать эту прибавку за счёт процентов, понадобится капитал ${OnboardingFormatters.formatRub(draft.projectedCapital)} под ~${OnboardingFormatters.formatPercent(payoutYieldPct)} годовых — для этого план закладывает ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес.")
        }
        !isPension && desiredNow != null && desiredFuture != null -> buildString {
            append("Желаемый пассивный доход в сегодняшних деньгах — ${OnboardingFormatters.formatRub(desiredNow)}/мес, а с учётом инфляции ~${OnboardingFormatters.formatPercent(inflationPct)} в год к $targetYear году это уже ${OnboardingFormatters.formatRub(desiredFuture)}/мес. ")
            append("Для получения ${OnboardingFormatters.formatRub(desiredFuture)}/мес понадобится капитал ${OnboardingFormatters.formatRub(draft.projectedCapital)} под доходность ~${OnboardingFormatters.formatPercent(payoutYieldPct)} годовых — именно эти проценты и будут давать пассивный доход. ")
            append("Для накопления достаточно откладывать ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес.")
        }
        else -> {
            "На горизонте $horizonLabel (до $targetYear г.) работает главный секрет инвестиций — сложный процент. Вы откладываете ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес, а к финалу получаете ${OnboardingFormatters.formatRub(draft.projectedCapital)}, из которых $marketAndStatePct% приносит $incomeSourcePhrase."
        }
    }

    val compoundFootnote = "Расчётные допущения: показана ожидаемая номинальная доходность портфеля (~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.) с реинвестированием дохода${if (breakdown.stateSupport > 0.0) " и учётом налоговых льгот/господдержки" else ""}. Итоговые цифры не являются гарантией — мы пересматриваем план и параметры на ребалансировке каждые 3 месяца."

    var contentVisible by remember(goalStep.id, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "${goalStep.id}_${draft.monthlyReplenishment.toLong()}",
            tag = if (isPension) "ШАГ $stepNumber ИЗ $totalSteps • ПЕНСИЯ" else "ШАГ $stepNumber ИЗ $totalSteps • ПАССИВНЫЙ ДОХОД",
            title = draft.goalName,
            message = speech,
            secondaryNote = if (breakdown.stateSupport > 0.0) {
                "Дополнительный плюс: налоговые вычеты и господдержка добавляют к этой цели около +${OnboardingFormatters.formatRub(breakdown.stateSupport)}."
            } else {
                "Портфель собран под профиль «$riskLabel» — на длинном сроке это помогает обгонять инфляцию."
            },
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(240)) + expandVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GoalFourKeyNumbersGrid(
                    monthlyAmount = draft.monthlyReplenishment,
                    initialAmount = draft.initialCapital,
                    termMonths = draft.termMonths,
                    targetYear = targetYear,
                    projectedCapital = draft.projectedCapital,
                    yieldPercent = draft.effectiveYieldPercent,
                    monthlyLabel = "Откладывать в месяц",
                    endLabel = "Капитал к $targetYear г."
                )

                if (isPension && pensionModel != null) {
                    PensionTargetCard(
                        model = pensionModel,
                        targetYear = targetYear,
                        horizonLabel = horizonLabel,
                        inflationPct = inflationPct,
                        requiredCapital = draft.projectedCapital,
                        payoutYieldPct = payoutYieldPct
                    )
                } else if (desiredNow != null) {
                    PassiveIncomeTargetCard(
                        desiredNow = desiredNow,
                        desiredFuture = desiredFuture,
                        targetYear = targetYear,
                        horizonLabel = horizonLabel,
                        requiredCapital = draft.projectedCapital,
                        inflationPct = inflationPct,
                        payoutYieldPct = payoutYieldPct
                    )
                }

                CompoundGrowth3LayerCard(
                    breakdown = breakdown,
                    termMonths = draft.termMonths,
                    footnote = compoundFootnote
                )

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Куда направлять ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)} каждый месяц",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments,
                        baseRubAmount = draft.monthlyReplenishment.takeIf { it > 0.0 } ?: draft.initialCapital,
                        isMonthlyFlow = draft.monthlyReplenishment > 0.0,
                        stepKind = ReviewWizardStep.PENSION
                    )
                }

                AthenaQuickQaSection(
                    stepKey = goalStep.id,
                    questions = questions
                )
            }
        }
    }
}

@Composable
fun MainGoalPresentationStepBody(
    stepNumber: Int,
    totalSteps: Int,
    dashboard: ClientDashboardData,
    goalStep: PresentationGoalStep,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    overview: PlanMonthlyOverview,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val draft = goalStep.draft
    val targetYear = PresentationInsightsEngine.targetYearForMonths(draft.termMonths)
    val capitalBuild = remember(draft) {
        PresentationInsightsEngine.computeGoalCapitalBuildBreakdown(draft)
    }
    val questions = remember(dashboard, draft, allDrafts, overview) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.MAIN_GOAL,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts,
            overview = overview
        )
    }
    val riskLabel = RiskProfileAdvisor.labelRu(
        goalDto?.riskProfileExtended ?: goalDto?.riskProfile ?: draft.riskProfile
    )
    val instruments = goalDto?.let {
        PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
            .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
    }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Основной инвестиционный счёт"

    val goalShare = overview.goalShares.firstOrNull { it.goalIndex == draft.goalIndex }
    val sharePct = goalShare?.shareOfMonthlyPct ?: 0
    val isHeaviestDeficit = goalShare?.isHeaviestBurden == true && overview.budgetStatus == BudgetHealthStatus.DEFICIT

    val equitySharePct = instruments
        .filter { inst ->
            val raw = "${inst.name.orEmpty()} ${inst.productType.orEmpty()}".lowercase()
            "акци" in raw || "stock" in raw || "equit" in raw
        }
        .sumOf { it.share ?: 0.0 }
        .roundToInt()

    val shortTermEquityFootnote = if (draft.termMonths <= 36 && equitySharePct >= 15) {
        "Почему на горизонте ${termLabelRu(draft.termMonths)} в портфеле есть акции (~$equitySharePct%): умеренная доля акций помогает обгонять инфляцию и снижать ежемесячный взнос, а облигации сглаживают колебания. За 6–12 месяцев до покупки долю акций рекомендуется плавно перевести в вклады и фонды денежного рынка — отслеживаем это на ребалансировке каждые 3 месяца."
    } else {
        null
    }

    val capitalBuildFootnote = "Расчётные допущения: показана ожидаемая номинальная доходность портфеля (~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.) с реинвестированием дохода; итоговая цель приведена в будущих ценах с учётом инфляции и уточняется на ребалансировке каждые 3 месяца."

    val speech = buildString {
        append("Чтобы реализовать цель «${draft.goalName}» через ${termLabelRu(draft.termMonths)} (в $targetYear г.), понадобится ${OnboardingFormatters.formatRub(draft.projectedCapital)} с учётом инфляции. ")
        if (draft.monthlyReplenishment > 0.0) {
            append("План закладывает ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес")
            if (draft.initialCapital > 0.0) {
                append(" плюс ${OnboardingFormatters.formatRub(draft.initialCapital)} на старте")
            }
            append(".")
        } else {
            append("Цель закрывается стартовым капиталом ${OnboardingFormatters.formatRub(draft.initialCapital)} без доплат.")
        }
        if (sharePct >= 30 && overview.goalsCount >= 2) {
            append(" Это $sharePct% от всего вашего ежемесячного платежа.")
        }
    }

    val advisorNote = when {
        isHeaviestDeficit ->
            "Эта цель создаёт основную нагрузку на бюджет. Если платёж ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес сейчас велик — после презентации в дашборде стоит увеличить её срок или уменьшить бюджет покупки."
        draft.targetAmountInitial > 0.0 && draft.projectedCapital > draft.targetAmountInitial * 1.04 ->
            "Цена сегодня — ${OnboardingFormatters.formatRub(draft.targetAmountInitial)}, а к $targetYear г. с базовой инфляцией ориентир ${OnboardingFormatters.formatRub(draft.projectedCapital)}. Взнос уже посчитан на будущую цену и будет актуализироваться каждые 3 месяца."
        else ->
            "Чем ближе $targetYear год, тем выше доля защитных инструментов (вклады и облигации), чтобы к дате покупки деньги не просели."
    }

    var contentVisible by remember(goalStep.id, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "${goalStep.id}_${draft.monthlyReplenishment.toLong()}",
            tag = "ШАГ $stepNumber ИЗ $totalSteps • ЦЕЛЬ",
            title = draft.goalName,
            message = speech,
            secondaryNote = advisorNote,
            secondaryIsWarning = isHeaviestDeficit,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(240)) + expandVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GoalFourKeyNumbersGrid(
                    monthlyAmount = draft.monthlyReplenishment,
                    initialAmount = draft.initialCapital,
                    termMonths = draft.termMonths,
                    targetYear = targetYear,
                    projectedCapital = draft.projectedCapital,
                    yieldPercent = draft.effectiveYieldPercent,
                    monthlyLabel = "Откладывать в месяц",
                    endLabel = "Нужно к $targetYear г."
                )

                // Inflation bridge (Today's cost -> Future target)
                if (draft.targetAmountInitial > 0.0 && draft.projectedCapital > draft.targetAmountInitial * 1.02) {
                    MainGoalInflationAndBudgetCard(
                        draft = draft,
                        budget = null,
                        inflationPct = goalStep.inflationRatePercent
                    )
                }

                // Clear breakdown: Start capital + Your monthly deposits + Investment income
                GoalCapitalBuildBreakdownCard(
                    breakdown = capitalBuild,
                    footnote = capitalBuildFootnote
                )

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = if (draft.monthlyReplenishment > 0.0) {
                            "Куда направлять ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)} каждый месяц"
                        } else {
                            "Куда разместить стартовый капитал"
                        },
                        portfolioTitle = portfolioTitle,
                        instruments = instruments,
                        baseRubAmount = draft.monthlyReplenishment.takeIf { it > 0.0 } ?: draft.initialCapital,
                        isMonthlyFlow = draft.monthlyReplenishment > 0.0,
                        stepKind = ReviewWizardStep.MAIN_GOAL,
                        footnote = shortTermEquityFootnote
                    )
                }

                AthenaQuickQaSection(
                    stepKey = goalStep.id,
                    questions = questions
                )
            }
        }
    }
}

private data class PensionPresentationModel(
    val desiredNow: Double,
    val statePensionToday: Double,
    val gapToday: Double,
    val gapFuture: Double,
    val isEstimatedStatePension: Boolean,
    val capitalCoversFullDesired: Boolean
)

private fun computePensionPresentationModel(
    desiredNow: Double,
    desiredFuture: Double?,
    inflationFactor: Double,
    requiredCapital: Double,
    payoutYieldPct: Double,
    backendStatePensionToday: Double?,
    backendStatePensionFuture: Double?,
    backendGapToday: Double?,
    backendGapFuture: Double?,
    clientMonthlyIncome: Double?
): PensionPresentationModel {
    val safeFactor = inflationFactor.coerceAtLeast(1.0)
    val capitalMonthlyFuture = if (requiredCapital > 0.0 && payoutYieldPct > 0.0) {
        (requiredCapital * (payoutYieldPct / 100.0) / 12.0)
    } else {
        desiredFuture ?: (desiredNow * safeFactor)
    }
    val capitalMonthlyToday = capitalMonthlyFuture / safeFactor

    if (backendStatePensionToday != null || backendGapToday != null || backendGapFuture != null) {
        val stateToday = backendStatePensionToday
            ?: backendStatePensionFuture?.let { it / safeFactor }
            ?: backendGapToday?.let { (desiredNow - it).coerceAtLeast(0.0) }
            ?: 0.0
        val gapToday = backendGapToday ?: (desiredNow - stateToday).coerceAtLeast(0.0)
        val gapFuture = backendGapFuture ?: (gapToday * safeFactor).roundToLong().toDouble()
        return PensionPresentationModel(
            desiredNow = desiredNow,
            statePensionToday = stateToday.roundToLong().toDouble(),
            gapToday = gapToday.roundToLong().toDouble(),
            gapFuture = gapFuture.roundToLong().toDouble(),
            isEstimatedStatePension = false,
            capitalCoversFullDesired = false
        )
    }

    // Check whether backend already deducted state pension when computing requiredCapital
    if (capitalMonthlyToday < desiredNow * 0.90 && (desiredNow - capitalMonthlyToday) >= 4_000.0) {
        val inferredStateToday = (desiredNow - capitalMonthlyToday).coerceAtLeast(0.0)
        return PensionPresentationModel(
            desiredNow = desiredNow,
            statePensionToday = inferredStateToday.roundToLong().toDouble(),
            gapToday = capitalMonthlyToday.roundToLong().toDouble(),
            gapFuture = capitalMonthlyFuture.roundToLong().toDouble(),
            isEstimatedStatePension = false,
            capitalCoversFullDesired = false
        )
    }

    // Indicative Russian SFR state pension estimate based on client's monthly income
    val indicativeStateToday = estimateRussianStatePensionToday(clientMonthlyIncome)
    val gapToday = (desiredNow - indicativeStateToday).coerceAtLeast(0.0)
    val gapFuture = (gapToday * safeFactor).roundToLong().toDouble()
    return PensionPresentationModel(
        desiredNow = desiredNow,
        statePensionToday = indicativeStateToday,
        gapToday = gapToday.roundToLong().toDouble(),
        gapFuture = gapFuture,
        isEstimatedStatePension = true,
        capitalCoversFullDesired = true
    )
}

private fun estimateRussianStatePensionToday(clientMonthlyIncome: Double?): Double {
    val income = (clientMonthlyIncome ?: 120_000.0).coerceAtLeast(25_000.0)
    // Russian SFR 2026 baseline: fixed payment (~8 907 RUB) + accrued IPK (capped at 10 pts/yr * ~30 yrs * ~146 RUB)
    val annualContributionBase = (income * 12.0).coerceAtMost(2_759_000.0)
    val ipkPerYear = ((annualContributionBase / 2_759_000.0) * 10.0).coerceIn(1.2, 10.0)
    val estimatedTotalIpk = (ipkPerYear * 25.0).coerceIn(30.0, 210.0)
    val rawPension = 8_907.0 + estimatedTotalIpk * 145.69
    return ((rawPension / 1_000.0).roundToLong() * 1_000.0).coerceIn(18_000.0, 39_000.0)
}

/**
 * Plain-language passive income card:
 * Desired monthly income in today's money -> future inflation-adjusted income ->
 * honest inflation & 3-month rebalancing note -> required capital & capital yield.
 */
@Composable
private fun PassiveIncomeTargetCard(
    desiredNow: Double,
    desiredFuture: Double?,
    targetYear: Int,
    horizonLabel: String,
    requiredCapital: Double,
    inflationPct: Double,
    payoutYieldPct: Double
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MintSageContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("presentation_passive_income_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "КАК ПОЛУЧИТСЯ ВАШ ПАССИВНЫЙ ДОХОД",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            val largeFont = LocalDensity.current.fontScale >= 1.25f
            if (largeFont) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PensionBreakdownRow(
                        label = "В сегодняшних деньгах",
                        value = "${OnboardingFormatters.formatRub(desiredNow)}/мес",
                        valueColor = CharcoalOnBackground
                    )
                    if (desiredFuture != null && desiredFuture > desiredNow * 1.03) {
                        PensionBreakdownRow(
                            label = "С инфляцией ~${OnboardingFormatters.formatPercent(inflationPct)} в $targetYear г.",
                            value = "${OnboardingFormatters.formatRub(desiredFuture)}/мес",
                            valueColor = EmeraldPrimary,
                            bold = true
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "В сегодняшних деньгах",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 2
                        )
                        Text(
                            text = "${OnboardingFormatters.formatRub(desiredNow)}/мес",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (desiredFuture != null && desiredFuture > desiredNow * 1.03) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "С инфляцией ~${OnboardingFormatters.formatPercent(inflationPct)} в $targetYear г.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSageOnSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 2
                            )
                            Text(
                                text = "${OnboardingFormatters.formatRub(desiredFuture)}/мес",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                                textAlign = TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = EmeraldPrimary.copy(alpha = 0.16f))

            val targetIncomeStr = OnboardingFormatters.formatRub(desiredFuture ?: desiredNow)
            Text(
                text = "Для получения $targetIncomeStr/мес нам понадобится капитал ${OnboardingFormatters.formatRub(requiredCapital)}. Мы заложили доходность капитала ~${OnboardingFormatters.formatPercent(payoutYieldPct)} годовых — именно эти проценты и будут давать пассивный доход, не проедая сам капитал.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.5.sp),
                color = CharcoalOnBackground
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureCardSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Понимаю, инфляция (~${OnboardingFormatters.formatPercent(inflationPct)} в год) заложена ниже, чем мы сейчас наблюдаем, но на горизонте $horizonLabel рассчитываем, что она снизится. В любом случае мы будем следить за ситуацией и через 3 месяца сделаем ребалансировку плана — обновим стоимость, инфляцию, доходность и другие параметры.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.5.sp
                    ),
                    color = EmeraldPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/**
 * Dedicated Pension target card:
 * Desired pension today -> State pension forecast -> Monthly shortfall today & inflation-adjusted ->
 * Required capital & yield generating the pension supplement -> Honest inflation & 3-month rebalancing note.
 */
@Composable
private fun PensionTargetCard(
    model: PensionPresentationModel,
    targetYear: Int,
    horizonLabel: String,
    inflationPct: Double,
    requiredCapital: Double,
    payoutYieldPct: Double
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MintSageContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("presentation_pension_target_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "РАСЧЁТ ВАШЕЙ ПЕНСИИ",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PensionBreakdownRow(
                    label = "Желаемая пенсия сегодня",
                    value = "${OnboardingFormatters.formatRub(model.desiredNow)}/мес",
                    valueColor = CharcoalOnBackground
                )
                PensionBreakdownRow(
                    label = if (model.isEstimatedStatePension) {
                        "Прогноз госпенсии (ориентир СФР)"
                    } else {
                        "Прогноз государственной пенсии"
                    },
                    value = "~${OnboardingFormatters.formatRub(model.statePensionToday)}/мес",
                    valueColor = MutedSageOnSurfaceVariant
                )
                PensionBreakdownRow(
                    label = "Не хватает сегодня",
                    value = "${OnboardingFormatters.formatRub(model.gapToday)}/мес",
                    valueColor = BrassSecondary
                )
                PensionBreakdownRow(
                    label = "Не хватает в $targetYear г. (инфляция ~${OnboardingFormatters.formatPercent(inflationPct)})",
                    value = "${OnboardingFormatters.formatRub(model.gapFuture)}/мес",
                    valueColor = EmeraldPrimary,
                    bold = true
                )
            }

            HorizontalDivider(color = EmeraldPrimary.copy(alpha = 0.16f))

            val capitalExplanation = if (model.capitalCoversFullDesired) {
                "Чтобы закрыть нехватку и сохранить привычный уровень жизни, план формирует капитал ${OnboardingFormatters.formatRub(requiredCapital)} под доходность ~${OnboardingFormatters.formatPercent(payoutYieldPct)} годовых (с запасом поверх госпенсии). Именно эти проценты будут давать ежемесячную прибавку к пенсии."
            } else {
                "Для получения недостающих ${OnboardingFormatters.formatRub(model.gapFuture)}/мес понадобится капитал ${OnboardingFormatters.formatRub(requiredCapital)}. Мы заложили доходность капитала ~${OnboardingFormatters.formatPercent(payoutYieldPct)} годовых — именно эти проценты и будут доплачивать нужную сумму к государственной пенсии."
            }
            Text(
                text = capitalExplanation,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.5.sp),
                color = CharcoalOnBackground
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureCardSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Понимаю, инфляция (~${OnboardingFormatters.formatPercent(inflationPct)} в год) заложена ниже, чем мы сейчас наблюдаем, но на горизонте $horizonLabel рассчитываем, что она снизится. В любом случае мы будем следить за ситуацией и через 3 месяца сделаем ребалансировку плана — обновим прогноз, инфляцию, доходность и другие параметры.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.5.sp
                    ),
                    color = EmeraldPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun PensionBreakdownRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = CharcoalOnBackground,
            maxLines = 3,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 2
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PresentationKpiBanner(
    leftLabel: String,
    leftValue: String,
    rightBadge: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = EmeraldPrimary,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFDCE6E0)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFF6D58E).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = rightBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF6D58E),
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = leftValue,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp
                ),
                color = IvoryOnPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC8D7D0)
            )
        }
    }
}

/**
 * Actionable instrument split card: translates abstract portfolio percentages into concrete rubles
 * so the client sees EXACTLY how their monthly transfer (or starting capital) is split.
 */
@Composable
private fun GoalInstrumentsExplainerCard(
    header: String,
    portfolioTitle: String,
    instruments: List<PortfolioInstrumentLine>,
    baseRubAmount: Double,
    isMonthlyFlow: Boolean,
    stepKind: ReviewWizardStep = ReviewWizardStep.MAIN_GOAL,
    footnote: String? = null
) {
    val cleanTitle = portfolioTitle.trim()
    val showSubtitle = cleanTitle.isNotBlank() && !cleanTitle.equals(header.trim(), ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = header.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary,
                    maxLines = 2
                )
                if (showSubtitle) {
                    Text(
                        text = cleanTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary,
                        maxLines = 2
                    )
                }
            }

            instruments.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                val name = humanInstrumentName(item, stepKind)
                val sharePct = item.share?.takeIf { it > 0.0 }
                val rubForLine = item.amount?.takeIf { it > 0.0 }
                    ?: if (baseRubAmount > 0.0 && sharePct != null) baseRubAmount * (sharePct / 100.0) else null
                val suffix = if (isMonthlyFlow) "/мес" else ""

                val stackBadgeBelow = LocalDensity.current.fontScale >= 1.3f
                val meta = buildList {
                    sharePct?.let { pct ->
                        if (instruments.size == 1 && pct >= 99.5) {
                            add(if (isMonthlyFlow) "весь взнос цели" else "вся сумма цели")
                        } else {
                            add("доля ${pct.roundToInt()}%")
                        }
                    }
                    item.yield?.takeIf { it > 0.0 }?.let {
                        add("~${OnboardingFormatters.formatPercent(it)} год.")
                    }
                }.joinToString(" • ")

                val badgeContent: @Composable () -> Unit = {
                    if (rubForLine != null && rubForLine >= 100.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ParchmentGoldContainer
                        ) {
                            Text(
                                text = "${OnboardingFormatters.formatRub(rubForLine)}$suffix",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else if (sharePct != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ParchmentGoldContainer
                        ) {
                            Text(
                                text = "${sharePct.roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BrassSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (stackBadgeBelow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = CharcoalOnBackground,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                        badgeContent()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = CharcoalOnBackground,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSageOnSurfaceVariant
                                )
                            }
                        }
                        badgeContent()
                    }
                }
            }

            if (!footnote.isNullOrBlank()) {
                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = MutedSageOnSurfaceVariant
                )
            }
        }
    }
}

private fun humanInstrumentName(
    item: PortfolioInstrumentLine,
    stepKind: ReviewWizardStep = ReviewWizardStep.MAIN_GOAL
): String {
    val cleanName = PortfolioAnalytics.sanitizeStrategyText(item.name)
        ?.takeIf { it.isNotBlank() && !it.equals("OTHER", ignoreCase = true) }
    if (cleanName != null) {
        val isLifeContext = stepKind == ReviewWizardStep.LIFE ||
            item.productType.equals("NSJ", ignoreCase = true) ||
            item.productType.equals("LIFE", ignoreCase = true) ||
            cleanName.contains("страхован", ignoreCase = true)
        if (isLifeContext && cleanName.contains("подушка безопасности", ignoreCase = true)) {
            return cleanName.replace(
                Regex("подушка безопасности", RegexOption.IGNORE_CASE),
                "Накопительное страхование жизни"
            )
        }
        return cleanName
    }
    return when (item.productType?.uppercase()) {
        "DEPOSIT", "SAVINGS" -> "Банковский вклад / накопительный счёт"
        "BONDS", "OFZ" -> "Портфель облигаций"
        "STOCKS", "EQUITIES" -> "Портфель акций"
        "MONEY_MARKET", "LIQUIDITY" -> "Фонды денежного рынка"
        "PDS" -> "Программа долгосрочных сбережений (ПДС)"
        "IIS", "IIS3" -> "Индивидуальный инвестиционный счёт (ИИС-3)"
        "NSJ", "LIFE" -> "Накопительное страхование жизни (НСЖ)"
        else -> "Финансовый инструмент"
    }
}

fun termLabelRu(months: Int): String {
    return if (months < 12) {
        "$months мес"
    } else {
        val y = (months + 5) / 12
        "$y ${yearsWord(y)}"
    }
}

private fun yearsWord(years: Int): String {
    val mod100 = years % 100
    val mod10 = years % 10
    return when {
        mod100 in 11..14 -> "лет"
        mod10 == 1 -> "год"
        mod10 in 2..4 -> "года"
        else -> "лет"
    }
}
