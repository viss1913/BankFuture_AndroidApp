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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.components.AthenaLeafSeal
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
import kotlin.math.roundToInt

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
            thinkingDurationMs = 300L,
            pauseAfterTextMs = 130L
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
                horizontalArrangement = Arrangement.SpaceBetween,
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
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BrassSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isThinking || isTyping) {
                    Text(
                        text = "Показать всё",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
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
            "Обратите внимание: сейчас подушка покрывает ~$monthsStr мес. ваших расходов, а комфортный ориентир — 3–4 мес. По возможности лучше постепенно усилить резерв."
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
                    endLabel = "Резерв к $targetYear г."
                )

                ReserveSafetyGaugeCard(metrics = metrics)

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Куда разместить стартовую сумму",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments,
                        baseRubAmount = draft.initialCapital,
                        isMonthlyFlow = false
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
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Накопительное страхование жизни (НСЖ)"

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
                    endLabel = "Страховой щит"
                )

                LifeLeverageShieldCard(metrics = leverage)

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Инструмент защиты в плане",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments,
                        baseRubAmount = draft.monthlyReplenishment,
                        isMonthlyFlow = true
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
        ?: "Долгосрочный портфель ($riskLabel)"

    val desiredNow = goalStep.desiredMonthlyIncomeInitial
    val desiredFuture = goalStep.desiredMonthlyIncomeWithInflation
    val marketAndStatePct = breakdown.marketPct + breakdown.statePct

    val incomeSourcePhrase = if (breakdown.stateSupport > 0.0) {
        "доход портфеля и налоговые льготы"
    } else {
        "инвестиционный доход портфеля"
    }
    val speech = if (desiredNow != null && desiredFuture != null) {
        "Чтобы с $targetYear года получать пассивный доход ${OnboardingFormatters.formatRub(desiredNow)}/мес в сегодняшних ценах (с учётом инфляции это ${OnboardingFormatters.formatRub(desiredFuture)}/мес), нужен капитал ${OnboardingFormatters.formatRub(draft.projectedCapital)}. Для этого достаточно откладывать ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес — около $marketAndStatePct% суммы заработает время и рынок."
    } else {
        "На горизонте ${termLabelRu(draft.termMonths)} (до $targetYear г.) работает главный секрет инвестиций — сложный процент. Вы откладываете ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес, а к финалу получаете ${OnboardingFormatters.formatRub(draft.projectedCapital)}, из которых $marketAndStatePct% приносит $incomeSourcePhrase."
    }

    var contentVisible by remember(goalStep.id, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "${goalStep.id}_${draft.monthlyReplenishment.toLong()}",
            tag = "ШАГ $stepNumber ИЗ $totalSteps • ДОЛГИЙ ГОРИЗОНТ",
            title = draft.goalName,
            message = speech,
            secondaryNote = if (breakdown.stateSupport > 0.0) {
                "Дополнительный плюс: налоговые вычеты и льготы добавляют к этой цели около +${OnboardingFormatters.formatRub(breakdown.stateSupport)}."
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

                // Crystal-clear passive income target banner (mirrors Page 7 of the PDF!)
                if (desiredNow != null) {
                    PassiveIncomeTargetCard(
                        desiredNow = desiredNow,
                        desiredFuture = desiredFuture,
                        targetYear = targetYear,
                        requiredCapital = draft.projectedCapital,
                        inflationPct = goalStep.inflationRatePercent
                    )
                }

                CompoundGrowth3LayerCard(
                    breakdown = breakdown,
                    termMonths = draft.termMonths
                )

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Куда направлять ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)} каждый месяц",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments,
                        baseRubAmount = draft.monthlyReplenishment.takeIf { it > 0.0 } ?: draft.initialCapital,
                        isMonthlyFlow = draft.monthlyReplenishment > 0.0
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
        ?: "Портфель цели ($riskLabel)"

    val goalShare = overview.goalShares.firstOrNull { it.goalIndex == draft.goalIndex }
    val sharePct = goalShare?.shareOfMonthlyPct ?: 0
    val isHeaviestDeficit = goalShare?.isHeaviestBurden == true && overview.budgetStatus == BudgetHealthStatus.DEFICIT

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
            "Цена сегодня — ${OnboardingFormatters.formatRub(draft.targetAmountInitial)}, а к $targetYear г. с инфляцией ориентир ${OnboardingFormatters.formatRub(draft.projectedCapital)}. Взнос уже посчитан на будущую цену."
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
                        budget = null
                    )
                }

                // Clear breakdown: Start capital + Your monthly deposits + Investment income (Pages 10 & 12 of PDF)
                GoalCapitalBuildBreakdownCard(breakdown = capitalBuild)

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
                        isMonthlyFlow = draft.monthlyReplenishment > 0.0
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

/**
 * Plain-language passive income card (mirrors Page 7 of the PDF):
 * Desired monthly income in today's money -> future inflation-adjusted income -> required capital.
 */
@Composable
private fun PassiveIncomeTargetCard(
    desiredNow: Double,
    desiredFuture: Double?,
    targetYear: Int,
    requiredCapital: Double,
    inflationPct: Double?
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "КАКОЙ ПАССИВНЫЙ ДОХОД ВЫ ПОЛУЧИТЕ",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "В сегодняшних рублях",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                    Text(
                        text = "${OnboardingFormatters.formatRub(desiredNow)}/мес",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (desiredFuture != null && desiredFuture > desiredNow * 1.03) {
                    Column(
                        modifier = Modifier.weight(1.1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "В $targetYear г. с инфляцией",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant
                        )
                        Text(
                            text = "${OnboardingFormatters.formatRub(desiredFuture)}/мес",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            val inflNote = inflationPct?.let {
                " (при инфляции ~${OnboardingFormatters.formatPercent(it)} в год)"
            }.orEmpty()
            Text(
                text = "Чтобы капитал сам приносил этот доход каждый месяц без проедания, к $targetYear году нужно накопить ${OnboardingFormatters.formatRub(requiredCapital)}$inflNote.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = EmeraldPrimary
            )
        }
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
                        maxLines = 1,
                        softWrap = false,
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
                maxLines = 1,
                softWrap = false,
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
    isMonthlyFlow: Boolean
) {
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
                Text(
                    text = portfolioTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary,
                    maxLines = 2
                )
            }

            instruments.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                val name = humanInstrumentName(item)
                val sharePct = item.share?.takeIf { it > 0.0 }
                val rubForLine = item.amount?.takeIf { it > 0.0 }
                    ?: if (baseRubAmount > 0.0 && sharePct != null) baseRubAmount * (sharePct / 100.0) else null
                val suffix = if (isMonthlyFlow) "/мес" else ""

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
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildList {
                            sharePct?.let { add("доля ${it.roundToInt()}%") }
                            item.yield?.takeIf { it > 0.0 }?.let {
                                add("~${OnboardingFormatters.formatPercent(it)} год.")
                            }
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                    }

                    if (rubForLine != null && rubForLine >= 100.0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ParchmentGoldContainer
                        ) {
                            Text(
                                text = "${OnboardingFormatters.formatRub(rubForLine)}$suffix",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                softWrap = false,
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
            }
        }
    }
}

private fun humanInstrumentName(item: PortfolioInstrumentLine): String {
    val cleanName = PortfolioAnalytics.sanitizeStrategyText(item.name)
        ?.takeIf { it.isNotBlank() && !it.equals("OTHER", ignoreCase = true) }
    if (cleanName != null) return cleanName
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
