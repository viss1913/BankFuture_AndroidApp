package com.example.ui.onboarding.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.goals.FinancialReserveAdvisor
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.WarmStoneSurfaceVariant
import kotlinx.coroutines.delay

object AthenaScripts {

    fun messageForStep(state: OnboardingFormState): String {
        val name = state.greetingFirstName.orEmpty()
        val greetingName = if (name.isNotBlank()) ", $name" else ""

        return when (state.step) {
            1 -> {
                val knowsName = !state.isVoluntaryLaunch && state.knowledgeStatus?.hasName == true
                val knowsGender = !state.isVoluntaryLaunch && state.knowledgeStatus?.hasGender == true
                val knowsBirth = !state.isVoluntaryLaunch && state.knowledgeStatus?.hasBirthDate == true

                when {
                    knowsName && knowsGender && !knowsBirth ->
                        "Привет$greetingName! Я Афина — ваш персональный финансовый советник Family Office. Осталось уточнить только дату рождения или возраст, чтобы точно рассчитать горизонт планирования."
                    knowsName && !knowsGender && !knowsBirth ->
                        "Привет$greetingName! Я Афина — ваш персональный финансовый советник Family Office. Имя уже в профиле — подскажите ваш пол и возраст, чтобы задать точный старт для вашей стратегии."
                    knowsName && knowsGender && knowsBirth ->
                        "Привет$greetingName! Я Афина — ваш персональный финансовый советник Family Office. Базовые данные профиля уже готовы — переходим к структуре вашей семьи."
                    else ->
                        "Привет$greetingName! Я Афина — ваш персональный финансовый советник Family Office. Давайте для начала познакомимся: как к вам обращаться, ваш пол и возраст. Это задаст горизонт планирования и точный старт для нашей стратегии."
                }
            }
            2 -> {
                val lead = if (name.isNotBlank()) {
                    "Приятно познакомиться, $name! "
                } else {
                    ""
                }
                lead + "Расскажите о вашей семье — я сразу учту общий бюджет, защиту близких и налоговые вычеты."
            }
            3 -> {
                if (state.hasSpouse) {
                    val partnerWord = when (com.example.ui.onboarding.screens.normalizeOnboardingGender(state.gender)) {
                        "male" -> "супруги"
                        "female" -> "супруга"
                        else -> "супруга или супруги"
                    }
                    "Прекрасно$greetingName! Уточните ваш среднемесячный доход и доход $partnerWord — так я пойму масштаб семейного бюджета"
                } else {
                    "Прекрасно$greetingName! Укажите ваш среднемесячный доход — так я пойму масштаб бюджета и комфортных накоплений"
                }
            }
            4 -> {
                "Спасибо$greetingName! Укажите регулярные расходы семьи по категориям — так мы точнее рассчитаем свободный резерв и подушку безопасности"
            }
            5 -> {
                "Идём дальше$greetingName. Есть ли сейчас кредиты, ипотека или рассрочки? В Family Office важно сбалансировать долги и доходность портфеля. Если обязательств нет — сразу нажимайте «Далее»."
            }
            6 -> {
                if (state.assets.any { it.linkedCreditId != null }) {
                    "Последний штрих анкеты$greetingName — недвижимость. Я уже добавила объект по вашей ипотеке со статусом «В залоге» — укажите его стоимость и при необходимости добавьте другую недвижимость."
                } else {
                    "Последний штрих анкеты$greetingName — недвижимость. Добавьте квартиру, дом или участок и укажите стоимость — либо сразу нажмите «Далее», чтобы перейти к финансовым целям."
                }
            }
            7 -> {
                val activeSuggestion = state.goalSuggestions.getOrNull(state.currentSuggestionIndex)
                val editingGoal = state.goals.firstOrNull { it.id == state.editingGoalId }
                SmartGoalAdvisorEngine.buildAthenaPromptForSubStep(
                    subStep = state.goalFlowSubStep,
                    activeSuggestion = activeSuggestion,
                    editingGoal = editingGoal,
                    state = state
                )
            }
            8 -> {
                "Отлично$greetingName! Теперь уточним ваш текущий денежный капитал — сколько сейчас на руках и на картах, во вкладах и накопительных счетах, а также в инвестициях. Если капитала пока нет, просто нажмите «Далее»."
            }
            9 -> {
                FinancialReserveAdvisor.buildAthenaPrompt(state)
            }
            10 -> {
                LifeProtectionAdvisor.buildAthenaPrompt(state)
            }
            else -> {
                "Ответьте на 8 вопросов — после последнего ответа сразу рассчитаем ваш финансовый план."
            }
        }
    }

    /**
     * Strips redundant greeting prefix on Step 1 when shown right below the editorial serif headline.
     */
    fun conciseBodyForStep(state: OnboardingFormState): String {
        val raw = messageForStep(state)
        if (state.step != 1) return raw
        val splitIndex = raw.indexOf("Family Office.")
        return if (splitIndex >= 0) {
            raw.substring(splitIndex + "Family Office.".length).trim().ifBlank { raw }
        } else {
            raw
        }
    }
}

enum class AthenaRevealPhase {
    THINKING,
    TYPING,
    PAUSE_BEFORE_UI,
    READY
}

@Stable
class AthenaChoreographyState(
    val phase: AthenaRevealPhase,
    val displayedText: String,
    val isThinking: Boolean,
    val isTyping: Boolean,
    val isUiVisible: Boolean,
    val skipToReady: () -> Unit
)

@Composable
fun rememberAthenaChoreography(
    transitionKey: Any,
    message: String,
    isExternalThinking: Boolean = false,
    thinkingDurationMs: Long = 750L,
    pauseAfterTextMs: Long = 260L
): AthenaChoreographyState {
    val latestMessage: State<String> = rememberUpdatedState(message)
    val latestExternalThinking: State<Boolean> = rememberUpdatedState(isExternalThinking)

    var phase by remember(transitionKey) { mutableStateOf(AthenaRevealPhase.THINKING) }
    var visibleChars by remember(transitionKey) { mutableIntStateOf(0) }
    var isSkipped by remember(transitionKey) { mutableStateOf(false) }

    LaunchedEffect(transitionKey, isSkipped) {
        if (isSkipped) {
            visibleChars = latestMessage.value.length
            phase = AthenaRevealPhase.READY
            return@LaunchedEffect
        }

        phase = AthenaRevealPhase.THINKING
        visibleChars = 0
        delay(thinkingDurationMs)
        while (latestExternalThinking.value) {
            delay(60L)
        }

        phase = AthenaRevealPhase.TYPING
        while (visibleChars < latestMessage.value.length) {
            visibleChars = (visibleChars + 2).coerceAtMost(latestMessage.value.length)
            delay(14L)
        }

        phase = AthenaRevealPhase.PAUSE_BEFORE_UI
        delay(pauseAfterTextMs)

        phase = AthenaRevealPhase.READY
    }

    val effectiveIsThinking = isExternalThinking || phase == AthenaRevealPhase.THINKING
    val effectiveIsTyping = !effectiveIsThinking && phase == AthenaRevealPhase.TYPING
    val effectiveUiVisible = !isExternalThinking && phase == AthenaRevealPhase.READY

    val displayedText = remember(message, visibleChars, phase) {
        when {
            phase == AthenaRevealPhase.READY || phase == AthenaRevealPhase.PAUSE_BEFORE_UI -> message
            else -> message.take(visibleChars)
        }
    }

    return remember(phase, displayedText, effectiveIsThinking, effectiveIsTyping, effectiveUiVisible) {
        AthenaChoreographyState(
            phase = phase,
            displayedText = displayedText,
            isThinking = effectiveIsThinking,
            isTyping = effectiveIsTyping,
            isUiVisible = effectiveUiVisible,
            skipToReady = { isSkipped = true }
        )
    }
}

/**
 * Editorial avatar-free advisor header block placed directly at the top of the canvas.
 * Includes the custom brass-leaf AI seal, Step 1 right-edge leaf clearance, and an animated
 * "AI is thinking" loader during step analysis and async requests.
 */
@Composable
fun AthenaAdvisorCard(
    step: Int,
    message: String,
    displayHeadline: String = "",
    displayLead: String? = null,
    isIntroStep: Boolean = false,
    compact: Boolean = false,
    isExternalThinking: Boolean = false,
    thinkingLabel: String? = null,
    choreographyState: AthenaChoreographyState? = null,
    modifier: Modifier = Modifier
) {
    val activeChoreography = choreographyState ?: rememberAthenaChoreography(
        transitionKey = step,
        message = message,
        isExternalThinking = isExternalThinking
    )

    val isThinking = activeChoreography.isThinking
    val isTyping = activeChoreography.isTyping
    val displayedText = activeChoreography.displayedText

    val rightClearance = if (isIntroStep) 104.dp else 0.dp
    val headlineStyle = when {
        isIntroStep -> MaterialTheme.typography.displayLarge.copy(
            fontSize = if (displayHeadline.length > 22) 28.sp else 31.sp,
            lineHeight = if (displayHeadline.length > 22) 33.sp else 36.sp
        )
        compact -> MaterialTheme.typography.titleLarge.copy(
            fontSize = 21.sp,
            lineHeight = 25.sp
        )
        else -> MaterialTheme.typography.displaySmall
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = rightClearance)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                activeChoreography.skipToReady()
            }
            .testTag("athena_advisor_card"),
        verticalArrangement = Arrangement.spacedBy(
            when {
                isIntroStep -> 8.dp
                compact -> 4.dp
                else -> 6.dp
            }
        )
    ) {
        if (displayHeadline.isNotBlank()) {
            Text(
                text = displayHeadline,
                style = headlineStyle,
                color = EmeraldPrimary
            )
        }

        if (!displayLead.isNullOrBlank()) {
            Text(
                text = displayLead,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    lineHeight = 23.sp
                ),
                color = CharcoalOnBackground,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AthenaLeafSeal(size = if (compact) 20.dp else 24.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "АФИНА",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = EmeraldPrimary
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassSecondary
                )
                Text(
                    text = if (isThinking) "ДУМАЕТ" else "ФИНАНСОВЫЙ СОВЕТНИК",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp
                    ),
                    color = if (isThinking) BrassSecondary else MutedSageOnSurfaceVariant
                )
            }
            if (isTyping || isThinking) {
                TypingDots()
            }
        }

        AnimatedContent(
            targetState = isThinking,
            transitionSpec = {
                fadeIn(animationSpec = tween(260)) togetherWith fadeOut(animationSpec = tween(180))
            },
            label = "athena_thinking_transition"
        ) { thinking ->
            if (thinking) {
                AthenaThinkingLoader(
                    label = thinkingLabel ?: defaultThinkingPhraseForStep(step)
                )
            } else {
                Text(
                    text = if (isTyping) "$displayedText▍" else displayedText,
                    style = if (compact) {
                        MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp
                        )
                    } else {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp
                        )
                    },
                    color = CharcoalOnBackground.copy(alpha = 0.88f)
                )
            }
        }
    }
}

/**
 * Unified editorial step header for Steps 2-8 with full AI choreography:
 * thinking loader -> character-by-character streaming text -> tap-to-skip.
 */
@Composable
fun AthenaEditorialStepHeader(
    step: Int,
    title: String,
    message: String,
    choreography: AthenaChoreographyState?,
    headerTestTag: String,
    headlineTestTag: String,
    thinkingLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val isThinking = choreography?.isThinking == true
    val isTyping = choreography?.isTyping == true
    val displayedText = choreography?.displayedText ?: message

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                choreography?.skipToReady()
            }
            .testTag(headerTestTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 29.sp,
                lineHeight = 35.sp
            ),
            color = EmeraldPrimary,
            modifier = Modifier.testTag(headlineTestTag)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AthenaLeafSeal(size = 22.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "АФИНА",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = EmeraldPrimary
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassSecondary
                )
                Text(
                    text = if (isThinking) "ДУМАЕТ" else "ФИНАНСОВЫЙ СОВЕТНИК",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp
                    ),
                    color = if (isThinking) BrassSecondary else MutedSageOnSurfaceVariant
                )
            }
            if (isThinking || isTyping) {
                TypingDots()
            }
        }

        AnimatedContent(
            targetState = isThinking,
            transitionSpec = {
                fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "athena_editorial_thinking_$step"
        ) { thinking ->
            if (thinking) {
                AthenaThinkingLoader(
                    label = thinkingLabel ?: defaultThinkingPhraseForStep(step)
                )
            } else {
                Text(
                    text = if (isTyping) "$displayedText▍" else displayedText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = CharcoalOnBackground.copy(alpha = 0.82f)
                )
            }
        }
    }
}

/**
 * Smooth, graceful reveal of the step form/cards once Athena finishes typing her message.
 */
@Composable
fun AthenaStepUiReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing),
            initialOffsetY = { fullHeight -> (fullHeight / 10).coerceIn(24, 52) }
        ) + expandVertically(
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            expandFrom = Alignment.Top
        ),
        exit = fadeOut(animationSpec = tween(durationMillis = 140)),
        modifier = modifier
    ) {
        content()
    }
}

internal fun defaultThinkingPhraseForStep(step: Int): String = when (step) {
    1 -> "Афина готовит персональный старт"
    2 -> "Афина анализирует профиль"
    3 -> "Афина учитывает состав семьи"
    4 -> "Афина оценивает масштаб бюджета"
    5 -> "Афина анализирует обязательства"
    6 -> "Афина формирует баланс активов"
    7 -> "Афина подбирает финансовые цели"
    8 -> "Афина оценивает структуру капитала"
    9 -> "Афина рассчитывает ликвидный резерв"
    10 -> "Афина оценивает защиту капитала"
    11 -> "Афина настраивает риск-профиль"
    else -> "Афина анализирует ответ"
}

@Composable
fun AthenaLeafSeal(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = ParchmentGoldContainer,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.55f)),
        modifier = modifier.size(size)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_athena_leaf_mark),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .graphicsLayer {
                    scaleX = 1.42f
                    scaleY = 1.42f
                }
        )
    }
}

@Composable
fun AthenaThinkingLoader(
    label: String = "Афина думает",
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "athena_ai_thinking")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val sealBreath by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "seal_breath"
    )
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureCardSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.30f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.dp.toPx()
                    drawArc(
                        color = BrassSecondary.copy(alpha = 0.22f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx)
                    )
                    drawArc(
                        color = BrassSecondary,
                        startAngle = orbitAngle,
                        sweepAngle = 115f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = EmeraldPrimary.copy(alpha = 0.72f),
                        startAngle = orbitAngle + 180f,
                        sweepAngle = 65f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                AthenaLeafSeal(
                    size = 24.dp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = sealBreath
                        scaleY = sealBreath
                    }
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = EmeraldPrimary
                    )
                    TypingDots()
                }

                ShimmerEditorialLine(
                    progress = shimmerProgress,
                    widthFraction = 0.94f
                )
                ShimmerEditorialLine(
                    progress = shimmerProgress,
                    widthFraction = 0.64f
                )
            }
        }
    }
}

@Composable
private fun ShimmerEditorialLine(
    progress: Float,
    widthFraction: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(WarmStoneSurfaceVariant.copy(alpha = 0.72f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bandWidth = size.width * 0.45f
            val startX = (size.width + bandWidth) * progress - bandWidth
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        WarmStoneSurfaceVariant.copy(alpha = 0.0f),
                        ParchmentGoldContainer.copy(alpha = 0.95f),
                        BrassSecondary.copy(alpha = 0.25f),
                        WarmStoneSurfaceVariant.copy(alpha = 0.0f)
                    ),
                    startX = startX,
                    endX = startX + bandWidth
                ),
                topLeft = Offset.Zero,
                size = size
            )
        }
    }
}

@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (i in 0 until 3) {
            val offset by transition.animateFloat(
                initialValue = 0f,
                targetValue = -2.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 400,
                        delayMillis = i * 100,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$i"
            )
            Spacer(modifier = Modifier.width(0.5.dp))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .graphicsLayer { translationY = offset }
                    .clip(CircleShape)
                    .background(BrassSecondary)
            )
        }
    }
}
