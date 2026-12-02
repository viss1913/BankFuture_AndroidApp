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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.ui.theme.LocalQuestionnaireTokens
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.QuestionnaireStyleTokens
import com.example.ui.theme.QuestionnaireVisualStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
    thinkingDurationMs: Long = 1450L,
    pauseAfterTextMs: Long = 360L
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
            delay(16L)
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
 * Bespoke animated Athena AI emblem that adopts the signature visual language of the active
 * design concept (Liquid Gold Orbit, Iridescent Cobalt Wave, Sunlit Ceramic Medallion, or
 * Glowing Golden-Jade Faceted Prism).
 */
@Composable
fun AthenaHeroEmblem(
    size: Dp = 44.dp,
    isThinking: Boolean = false,
    tokens: QuestionnaireStyleTokens = LocalQuestionnaireTokens.current,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "athena_hero_emblem")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking) 2200 else 6400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "emblem_spin"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking) 950 else 2100,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_pulse"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        when (tokens.style) {
            QuestionnaireVisualStyle.OBSIDIAN_GOLD -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = center
                    val r = this.size.minDimension / 2f
                    // Warm champagne aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFE7C77D).copy(alpha = 0.42f * pulse),
                                Color(0xFFC59B49).copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        ),
                        radius = r
                    )
                    // Tilted liquid-gold orbital rings
                    val ringRectSize = Size(r * 1.66f, r * 0.72f)
                    val topLeft = Offset(c.x - ringRectSize.width / 2f, c.y - ringRectSize.height / 2f)
                    rotate(degrees = spinAngle, pivot = c) {
                        drawOval(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFF9E5AD),
                                    Color(0xFFC59643),
                                    Color(0x33E7C77D),
                                    Color(0xFFF9E5AD)
                                ),
                                center = c
                            ),
                            topLeft = topLeft,
                            size = ringRectSize,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }
                    rotate(degrees = -spinAngle * 0.7f + 58f, pivot = c) {
                        drawOval(
                            color = Color(0xFFE5C478).copy(alpha = 0.62f),
                            topLeft = topLeft,
                            size = ringRectSize,
                            style = Stroke(width = 1.3.dp.toPx())
                        )
                    }
                    // Core liquid-gold sphere
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF5D4),
                                Color(0xFFE2BA67),
                                Color(0xFF8A6522)
                            ),
                            center = Offset(c.x - r * 0.10f, c.y - r * 0.12f),
                            radius = r * 0.46f
                        ),
                        radius = r * 0.34f * pulse,
                        center = c
                    )
                    // Orbiting spark
                    val rad = spinAngle * (PI / 180.0)
                    val sparkX = c.x + (r * 0.76f * cos(rad)).toFloat()
                    val sparkY = c.y + (r * 0.34f * sin(rad)).toFloat()
                    drawCircle(
                        color = Color(0xFFFFF3C7),
                        radius = 2.4.dp.toPx(),
                        center = Offset(sparkX, sparkY)
                    )
                }
            }

            QuestionnaireVisualStyle.SWISS_COBALT -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = center
                    val r = this.size.minDimension / 2f
                    // Soft glacial cobalt glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF3B82F6).copy(alpha = 0.28f * pulse),
                                Color(0xFF93C5FD).copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        ),
                        radius = r
                    )
                    // Crisp iridescent silver-cobalt outer ring
                    rotate(degrees = spinAngle, pivot = c) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF1D4ED8),
                                    Color(0xFF60A5FA),
                                    Color(0xFFE0ECFF),
                                    Color(0xFF2563EB),
                                    Color(0xFF1D4ED8)
                                ),
                                center = c
                            ),
                            radius = r * 0.72f,
                            center = c,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // Inner translucent wave ring
                    rotate(degrees = -spinAngle * 0.8f, pivot = c) {
                        drawArc(
                            color = Color(0xFF1D4ED8).copy(alpha = 0.75f),
                            startAngle = 0f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(c.x - r * 0.48f, c.y - r * 0.48f),
                            size = Size(r * 0.96f, r * 0.96f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // Precision sapphire center dot
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF1D4ED8), Color(0xFF60A5FA))
                        ),
                        radius = r * 0.24f * pulse,
                        center = c
                    )
                }
            }

            QuestionnaireVisualStyle.WARM_TERRACOTTA -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = center
                    val r = this.size.minDimension / 2f
                    // Sunlit warm amber glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFD99A6C).copy(alpha = 0.32f * pulse),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        ),
                        radius = r
                    )
                    // Ceramic outer ring
                    drawCircle(
                        color = Color(0xFFC85A32).copy(alpha = 0.28f),
                        radius = r * 0.84f,
                        center = c,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    rotate(degrees = spinAngle, pivot = c) {
                        drawArc(
                            color = Color(0xFFC85A32),
                            startAngle = 0f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(c.x - r * 0.84f, c.y - r * 0.84f),
                            size = Size(r * 1.68f, r * 1.68f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFAF3EA),
                    border = BorderStroke(1.2.dp, Color(0xFFC85A32).copy(alpha = 0.55f)),
                    modifier = Modifier.size(size * 0.66f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_athena_leaf_mark),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .graphicsLayer {
                                scaleX = 1.38f * pulse.coerceAtMost(1.04f)
                                scaleY = 1.38f * pulse.coerceAtMost(1.04f)
                            }
                    )
                }
            }

            QuestionnaireVisualStyle.EMERALD_STAGE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = center
                    val r = this.size.minDimension / 2f
                    // Aurora jade + champagne glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF4BE0A8).copy(alpha = 0.36f * pulse),
                                Color(0xFFE6C57B).copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        ),
                        radius = r
                    )
                    // Outer gold-jade halo arc
                    rotate(degrees = spinAngle, pivot = c) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFE6C57B),
                                    Color(0xFF56D1A2),
                                    Color(0x22E6C57B),
                                    Color(0xFFE6C57B)
                                ),
                                center = c
                            ),
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            topLeft = Offset(c.x - r * 0.80f, c.y - r * 0.80f),
                            size = Size(r * 1.60f, r * 1.60f),
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // Faceted golden-jade diamond prism
                    val prismR = r * 0.52f * pulse
                    val prismPath = Path().apply {
                        moveTo(c.x, c.y - prismR)
                        lineTo(c.x + prismR * 0.78f, c.y)
                        lineTo(c.x, c.y + prismR)
                        lineTo(c.x - prismR * 0.78f, c.y)
                        close()
                    }
                    drawPath(
                        path = prismPath,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFF1C4),
                                Color(0xFFE0B963),
                                Color(0xFF39B888)
                            ),
                            start = Offset(c.x - prismR, c.y - prismR),
                            end = Offset(c.x + prismR, c.y + prismR)
                        )
                    )
                    drawPath(
                        path = prismPath,
                        color = Color(0xFFFFF6DB).copy(alpha = 0.9f),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                    // Inner specular facet line
                    drawLine(
                        color = Color(0xB3FFF9E6),
                        start = Offset(c.x, c.y - prismR),
                        end = Offset(c.x, c.y + prismR),
                        strokeWidth = 0.9.dp.toPx()
                    )
                }
            }
        }
    }
}

/**
 * Wraps the Athena header inside a dramatic velvet forest-emerald stage card when
 * EMERALD_STAGE is active, or renders seamlessly on the styled canvas for the other 3 themes.
 */
@Composable
fun AthenaStageHeaderContainer(
    tokens: QuestionnaireStyleTokens = LocalQuestionnaireTokens.current,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (tokens.style == QuestionnaireVisualStyle.EMERALD_STAGE) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, tokens.badgePrimaryColor.copy(alpha = 0.30f)),
            shadowElevation = 10.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF06231B),
                                Color(0xFF0C3B2D),
                                Color(0xFF082A20)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF37C993).copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.12f),
                            radius = size.width * 0.58f
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.12f),
                        radius = size.width * 0.58f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFE6C57B).copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.12f, size.height * 0.85f),
                            radius = size.width * 0.45f
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.85f),
                        radius = size.width * 0.45f
                    )
                }
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    content()
                }
            }
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }
}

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
    val tokens = LocalQuestionnaireTokens.current
    val activeChoreography = choreographyState ?: rememberAthenaChoreography(
        transitionKey = step,
        message = message,
        isExternalThinking = isExternalThinking
    )

    val isThinking = activeChoreography.isThinking
    val isTyping = activeChoreography.isTyping
    val displayedText = activeChoreography.displayedText

    val headlineStyle = when {
        isIntroStep -> MaterialTheme.typography.displayLarge.copy(
            fontSize = if (displayHeadline.length > 22) 27.sp else 30.sp,
            lineHeight = if (displayHeadline.length > 22) 32.sp else 35.sp
        )
        compact -> MaterialTheme.typography.titleLarge.copy(
            fontSize = 21.sp,
            lineHeight = 25.sp
        )
        else -> MaterialTheme.typography.displaySmall
    }

    AthenaStageHeaderContainer(
        tokens = tokens,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    activeChoreography.skipToReady()
                }
                .testTag("athena_advisor_card"),
            verticalArrangement = Arrangement.spacedBy(
                when {
                    isIntroStep -> 10.dp
                    compact -> 6.dp
                    else -> 8.dp
                }
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AthenaHeroEmblem(
                    size = if (compact) 30.dp else 38.dp,
                    isThinking = isThinking,
                    tokens = tokens
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "АФИНА",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            ),
                            color = tokens.badgePrimaryColor
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.badgeSecondaryColor
                        )
                        Text(
                            text = if (isThinking) "ДУМАЕТ" else "ФИНАНСОВЫЙ СОВЕТНИК",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.8.sp
                            ),
                            color = if (isThinking) tokens.badgePrimaryColor else tokens.badgeMutedColor
                        )
                        if (isTyping || isThinking) {
                            TypingDots(dotColor = tokens.badgePrimaryColor)
                        }
                    }
                }
            }

            if (displayHeadline.isNotBlank()) {
                Text(
                    text = displayHeadline,
                    style = headlineStyle,
                    color = tokens.headlineColor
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
                    color = tokens.bodyColor,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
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
                        label = thinkingLabel ?: defaultThinkingPhraseForStep(step),
                        tokens = tokens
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
                        color = tokens.bodyColor
                    )
                }
            }
        }
    }
}

/**
 * Unified editorial step header for Steps 2-8 with full AI choreography and 4-style visual polish.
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
    val tokens = LocalQuestionnaireTokens.current
    val isThinking = choreography?.isThinking == true
    val isTyping = choreography?.isTyping == true
    val displayedText = choreography?.displayedText ?: message

    AthenaStageHeaderContainer(
        tokens = tokens,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AthenaHeroEmblem(
                    size = 38.dp,
                    isThinking = isThinking,
                    tokens = tokens
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "АФИНА",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = tokens.badgePrimaryColor
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.badgeSecondaryColor
                    )
                    Text(
                        text = if (isThinking) "ДУМАЕТ" else "ФИНАНСОВЫЙ СОВЕТНИК",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp
                        ),
                        color = if (isThinking) tokens.badgePrimaryColor else tokens.badgeMutedColor
                    )
                }
                if (isThinking || isTyping) {
                    TypingDots(dotColor = tokens.badgePrimaryColor)
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 28.sp,
                    lineHeight = 34.sp
                ),
                color = tokens.headlineColor,
                modifier = Modifier.testTag(headlineTestTag)
            )

            AnimatedContent(
                targetState = isThinking,
                transitionSpec = {
                    fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(160))
                },
                label = "athena_editorial_thinking_$step"
            ) { thinking ->
                if (thinking) {
                    AthenaThinkingLoader(
                        label = thinkingLabel ?: defaultThinkingPhraseForStep(step),
                        tokens = tokens
                    )
                } else {
                    Text(
                        text = if (isTyping) "$displayedText▍" else displayedText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        color = tokens.bodyColor
                    )
                }
            }
        }
    }
}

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
    tokens: QuestionnaireStyleTokens = LocalQuestionnaireTokens.current,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "athena_ai_thinking")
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
        color = tokens.thinkingCardSurface,
        border = BorderStroke(1.dp, tokens.thinkingCardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AthenaHeroEmblem(
                size = 38.dp,
                isThinking = true,
                tokens = tokens
            )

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
                        color = tokens.headlineColor
                    )
                    TypingDots(dotColor = tokens.badgePrimaryColor)
                }

                ShimmerEditorialLine(
                    progress = shimmerProgress,
                    widthFraction = 0.94f,
                    trackColor = tokens.thinkingTrack,
                    highlightColor = tokens.thinkingHighlight
                )
                ShimmerEditorialLine(
                    progress = shimmerProgress,
                    widthFraction = 0.64f,
                    trackColor = tokens.thinkingTrack,
                    highlightColor = tokens.thinkingHighlight
                )
            }
        }
    }
}

@Composable
private fun ShimmerEditorialLine(
    progress: Float,
    widthFraction: Float,
    trackColor: Color,
    highlightColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bandWidth = size.width * 0.48f
            val startX = (size.width + bandWidth) * progress - bandWidth
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        highlightColor.copy(alpha = 0.85f),
                        Color.Transparent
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
private fun TypingDots(
    dotColor: Color = BrassSecondary
) {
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
                    .background(dotColor)
            )
        }
    }
}
