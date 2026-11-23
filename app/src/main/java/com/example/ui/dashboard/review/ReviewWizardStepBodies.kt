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
    animateTyping: Boolean = true,
    onRevealReady: () -> Unit = {}
) {
    val choreography = if (animateTyping) {
        rememberAthenaChoreography(
            transitionKey = transitionKey,
            message = message,
            thinkingDurationMs = 340L,
            pauseAfterTextMs = 150L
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
                    AthenaThinkingLoader(label = "Афина готовит пояснение по вашему плану")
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
                        color = MintSageContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = EmeraldPrimary,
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
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val metrics = remember(dashboard, draft) {
        PresentationInsightsEngine.computeReserveComparison(dashboard, draft)
    }
    val questions = remember(dashboard, draft, allDrafts) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.RESERVE,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts
        )
    }
    val coverageNote = metrics.coverageMonths?.let {
        val rounded = (it * 10.0).roundToInt() / 10.0
        val monthsStr = String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')
        "По вашим расходам подушка ${OnboardingFormatters.formatRub(draft.initialCapital)} закрывает около $monthsStr мес. спокойной жизни семьи без продажи инвестиций."
    } ?: "Такой запас даёт семье финансовую устойчивость и позволяет не трогать долгосрочные портфели при срочных расходах."

    val instruments = goalDto?.let { PortfolioAnalytics.resolveGoalInitialInstruments(it) }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Ликвидный резервный портфель"

    var contentVisible by remember(draft.step, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "step_reserve_${draft.initialCapital.toLong()}_${draft.termMonths}",
            tag = "ШАГ 1 • ФУНДАМЕНТ",
            title = "Зачем мы начинаем с финансового резерва",
            message = "Устойчивый план всегда начинается с подушки безопасности. Она страхует вас от неожиданных трат и защищает долгосрочные портфели от срочной продажи в просадке — при этом деньги резерва продолжают приносить процент и доступны за один день.",
            secondaryNote = coverageNote,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(260)) + expandVertically(tween(280))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PresentationKpiBanner(
                    leftLabel = "Резерв к концу срока (${termLabelRu(draft.termMonths)})",
                    leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
                    rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
                    subtitle = "Стартовая сумма в плане: ${OnboardingFormatters.formatRub(draft.initialCapital)}"
                )

                ReserveSafetyGaugeCard(metrics = metrics)

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Инструменты резерва в плане",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments
                    )
                }

                AthenaQuickQaSection(
                    stepKey = ReviewWizardStep.RESERVE.analyticsKey,
                    questions = questions
                )
            }
        }
    }
}

@Composable
fun LifePresentationStepBody(
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val leverage = remember(draft) { PresentationInsightsEngine.computeLifeLeverage(draft) }
    val questions = remember(dashboard, draft, allDrafts) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.LIFE,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts
        )
    }
    val instruments = goalDto?.let {
        PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
            .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
    }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Накопительное страхование жизни (НСЖ)"

    var contentVisible by remember(draft.step, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "step_life_${draft.monthlyReplenishment.toLong()}_${draft.termMonths}",
            tag = "ШАГ 2 • СТРАХОВОЙ ЩИТ",
            title = "Как работает защита жизни и здоровья",
            message = "Пока инвестиционный капитал только формируется, главный актив семьи — ваша способность зарабатывать. Программа защиты создаёт страховой щит с первого дня: даже после первого взноса семья и обязательства защищены на весь лимит, а не только на накопленную сумму.",
            secondaryNote = if (draft.computedTaxBenefit > 0.0) {
                "Дополнительный бонус: по долгосрочным программам государство возвращает 13% через социальный налоговый вычет — около +${OnboardingFormatters.formatRub(draft.computedTaxBenefit)} за срок."
            } else {
                "Защита действует все ${termLabelRu(draft.termMonths)} и страхует реализацию остальных целей плана."
            },
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(260)) + expandVertically(tween(280))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                LifeLeverageShieldCard(metrics = leverage)

                PlanParametersCard(
                    title = "Параметры защиты в вашем плане",
                    rows = buildList {
                        add("Ежемесячный взнос" to "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес")
                        add("Срок действия защиты" to termLabelRu(draft.termMonths))
                        add("Страховой лимит" to OnboardingFormatters.formatRub(draft.computedInsuranceLimit))
                        if (draft.computedTaxBenefit > 0.0) {
                            add("Социальный налоговый вычет" to "+${OnboardingFormatters.formatRub(draft.computedTaxBenefit)}")
                        }
                    }
                )

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Инструмент в вашем плане",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments
                    )
                }

                AthenaQuickQaSection(
                    stepKey = ReviewWizardStep.LIFE.analyticsKey,
                    questions = questions
                )
            }
        }
    }
}

@Composable
fun PensionPresentationStepBody(
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val breakdown = remember(draft) { PresentationInsightsEngine.computeCompoundBreakdown(draft) }
    val questions = remember(dashboard, draft, allDrafts) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.PENSION,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts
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
        ?: "Долгосрочный пенсионный портфель"

    var contentVisible by remember(draft.step, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "step_pension_${draft.monthlyReplenishment.toLong()}_${draft.termMonths}",
            tag = "ШАГ 3 • ДОЛГИЙ ГОРИЗОНТ",
            title = "Как формируется «${draft.goalName}»",
            message = "На горизонте ${termLabelRu(draft.termMonths)} включаются два главных союзника вашего капитала: сложный процент — когда прибыль приносит новую прибыль — и государственная поддержка. Посмотрите ниже, какую большую часть итога создают рынок и государство вместо вашего кошелька.",
            secondaryNote = if (breakdown.stateSupport > 0.0) {
                "Софинансирование ПДС и налоговые вычеты добавляют к вашему капиталу около +${OnboardingFormatters.formatRub(breakdown.stateSupport)}."
            } else {
                "Портфель собран под ваш профиль «$riskLabel» для баланса доходности и спокойствия на длинной дистанции."
            },
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(260)) + expandVertically(tween(280))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PresentationKpiBanner(
                    leftLabel = "Прогноз капитала через ${termLabelRu(draft.termMonths)}",
                    leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
                    rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
                    subtitle = "Взнос ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес • профиль: $riskLabel"
                )

                CompoundGrowth3LayerCard(
                    breakdown = breakdown,
                    termMonths = draft.termMonths
                )

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Из чего состоит портфель цели",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments
                    )
                }

                AthenaQuickQaSection(
                    stepKey = ReviewWizardStep.PENSION.analyticsKey,
                    questions = questions
                )
            }
        }
    }
}

@Composable
fun MainGoalPresentationStepBody(
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit
) {
    val budget = remember(dashboard, allDrafts) {
        PresentationInsightsEngine.computeMonthlyBudgetBreakdown(dashboard, allDrafts)
    }
    val questions = remember(dashboard, draft, allDrafts) {
        PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.MAIN_GOAL,
            dashboard = dashboard,
            draft = draft,
            allDrafts = allDrafts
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
        ?: "Целевой инвестиционный портфель"

    val inflationNote = if (draft.targetAmountInitial > 0.0 && draft.projectedCapital > draft.targetAmountInitial * 1.05) {
        "Сегодняшняя цена — ${OnboardingFormatters.formatRub(draft.targetAmountInitial)}, а через ${termLabelRu(draft.termMonths)} с учётом инфляции потребуется ${OnboardingFormatters.formatRub(draft.projectedCapital)}. Взносы уже рассчитаны на будущую стоимость."
    } else {
        "Свободный денежный поток после обязательных расходов и базовых уровней пирамиды работает на достижение вашей главной цели."
    }

    var contentVisible by remember(draft.step, animateTyping) { mutableStateOf(!animateTyping) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            transitionKey = "step_main_${draft.goalName}_${draft.termMonths}",
            tag = "ШАГ 4 • ГЛАВНАЯ ЦЕЛЬ",
            title = "Как мы придём к цели «${draft.goalName}»",
            message = "Это вершина вашей финансовой пирамиды. Подушка, защита семьи и пенсионный контур уже учтены — теперь целевые взносы спокойно ведут вас к главной мечте за ${termLabelRu(draft.termMonths)} без перегрузки повседневного бюджета.",
            secondaryNote = inflationNote,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(260)) + expandVertically(tween(280))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PresentationKpiBanner(
                    leftLabel = "Целевой капитал через ${termLabelRu(draft.termMonths)}",
                    leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
                    rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
                    subtitle = "Ежемесячный взнос по плану: ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес • $riskLabel"
                )

                MainGoalInflationAndBudgetCard(
                    draft = draft,
                    budget = budget
                )

                if (instruments.isNotEmpty()) {
                    GoalInstrumentsExplainerCard(
                        header = "Структура портфеля цели",
                        portfolioTitle = portfolioTitle,
                        instruments = instruments
                    )
                }

                AthenaQuickQaSection(
                    stepKey = ReviewWizardStep.MAIN_GOAL.analyticsKey,
                    questions = questions
                )
            }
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

@Composable
private fun PlanParametersCard(
    title: String,
    rows: List<Pair<String, String>>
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary
            )
            rows.forEachIndexed { idx, (label, value) ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalInstrumentsExplainerCard(
    header: String,
    portfolioTitle: String,
    instruments: List<PortfolioInstrumentLine>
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
                    maxLines = 1,
                    softWrap = false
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
                val name = PortfolioAnalytics.sanitizeStrategyText(item.name)
                    ?.takeIf { it.isNotBlank() }
                    ?: item.productType?.takeIf { it.isNotBlank() }
                    ?: "Финансовый инструмент"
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
                            item.yield?.takeIf { it > 0.0 }?.let {
                                add("~${OnboardingFormatters.formatPercent(it)} год.")
                            }
                            item.amount?.takeIf { it > 0.0 }?.let {
                                add(OnboardingFormatters.formatRub(it))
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
                    item.share?.takeIf { it > 0.0 }?.let { share ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ParchmentGoldContainer
                        ) {
                            Text(
                                text = "${share.roundToInt()}%",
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
