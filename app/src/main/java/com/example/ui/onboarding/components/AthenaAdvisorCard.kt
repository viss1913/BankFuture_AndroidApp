package com.example.ui.onboarding.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.goals.FinancialReserveAdvisor
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import kotlinx.coroutines.delay

object AthenaScripts {

    fun messageForStep(state: OnboardingFormState): String {
        val name = state.firstName.trim()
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
                    "Отлично, двигаемся дальше! "
                }
                lead + "Капитал всегда строится вокруг реальной жизни. Расскажите о вашей семье и детях — я сразу учту общий бюджет семьи, защиту близких и доступные налоговые вычеты."
            }
            3 -> {
                if (state.hasSpouse) {
                    val partnerWord = when (state.gender) {
                        "male" -> "супруги"
                        "female" -> "супруга"
                        else -> "партнёра"
                    }
                    "Прекрасно$greetingName! Теперь уточним доходы вашей семьи — укажите ваш среднемесячный доход и доход $partnerWord, чтобы мы понимали масштаб семейного бюджета."
                } else {
                    "Отлично$greetingName! Теперь уточним ваш среднемесячный доход — это отправная точка для расчёта финансового плана и комфортных накоплений."
                }
            }
            4 -> {
                "Спасибо$greetingName! Теперь оценим регулярные расходы семьи по категориям — так мы точнее рассчитаем свободный резерв и подушку безопасности. Если не хотите заполнять подробно, шаг можно пропустить."
            }
            5 -> {
                "Идём дальше$greetingName. Есть ли сейчас кредиты, ипотека или рассрочки? В Family Office важно сбалансировать долги и доходность портфеля. Если обязательств нет или пока не хотите вносить — смело пропускайте этот шаг."
            }
            6 -> {
                if (state.assets.any { it.linkedCreditId != null }) {
                    "Последний штрих анкеты$greetingName — недвижимость. Я уже добавила объект по вашей ипотеке со статусом «В залоге» — укажите его стоимость и при необходимости добавьте другую недвижимость."
                } else {
                    "Последний штрих анкеты$greetingName — недвижимость. Добавьте квартиру, дом или участок и укажите стоимость. Если хотите пропустить — можно сразу перейти к финансовым целям."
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
                "Отлично$greetingName! Теперь уточним ваш текущий денежный капитал — сколько сейчас на руках и на картах, во вкладах и накопительных счетах, а также в инвестициях. Если капитала пока нет, шаг можно пропустить."
            }
            9 -> {
                FinancialReserveAdvisor.buildAthenaPrompt(state)
            }
            10 -> {
                LifeProtectionAdvisor.buildAthenaPrompt(state)
            }
            else -> {
                "Финальный шаг перед расчётом ПФП. Выберите комфортный уровень риска, чтобы ваш капитал рос предсказуемо и спокойно при любой ситуации на рынке."
            }
        }
    }
}

@Composable
fun AthenaAdvisorCard(
    step: Int,
    message: String,
    modifier: Modifier = Modifier
) {
    var isThinking by remember(step, message) { mutableStateOf(true) }
    var visibleChars by remember(step, message) { mutableIntStateOf(0) }

    LaunchedEffect(step, message) {
        isThinking = true
        visibleChars = 0
        delay(280L)
        isThinking = false
        while (visibleChars < message.length) {
            visibleChars = (visibleChars + 2).coerceAtMost(message.length)
            delay(16L)
        }
    }

    val isTyping = isThinking || visibleChars < message.length
    val displayedText = remember(message, visibleChars) {
        message.take(visibleChars)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "athena_typing")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "athena_cursor_alpha"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "athena_avatar_pulse"
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color(0xFF0E3B2E),
        border = BorderStroke(1.dp, Color(0xFFE5BE6D).copy(alpha = 0.55f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                isThinking = false
                visibleChars = message.length
            }
            .testTag("athena_advisor_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A3025),
                            Color(0xFF134838)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Athena Avatar with gold rim & live online/typing indicator
                Box(
                    modifier = Modifier.size(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFFE5BE6D), CircleShape)
                            .padding(2.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_athena_avatar),
                            contentDescription = "Афина — ваш финансовый советник",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(14.dp)
                            .graphicsLayer {
                                val s = if (isTyping) pulseScale else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(Color(0xFF0E3B2E))
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(if (isTyping) Color(0xFFE5BE6D) else Color(0xFF56DBA7))
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Афина",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFFAF9F5)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFE5BE6D).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFFE5BE6D).copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Советник FO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF6D58E),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (isTyping) {
                            TypingIndicatorPill()
                        }
                    }

                    if (isThinking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = "Афина формулирует вопрос",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5DFDA)
                            )
                            TypingDots()
                        }
                    } else {
                        Text(
                            text = if (isTyping) "$displayedText▍" else displayedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFF3F6F4),
                            modifier = Modifier.graphicsLayer {
                                // Smooth steady text rendering
                                alpha = 1f
                            }
                        )
                        if (isTyping) {
                            Text(
                                text = "Нажмите, чтобы показать сразу",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE5BE6D).copy(alpha = 0.6f + 0.3f * cursorAlpha)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorPill() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "печатает",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF9DF0D4)
        )
        TypingDots()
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
                targetValue = -3.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 420,
                        delayMillis = i * 110,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$i"
            )
            Spacer(modifier = Modifier.width(0.5.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .graphicsLayer { translationY = offset }
                    .clip(CircleShape)
                    .background(Color(0xFF9DF0D4))
            )
        }
    }
}
