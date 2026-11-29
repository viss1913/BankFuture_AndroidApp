package com.example.ui.onboarding.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EditorialBotanicalCanvas
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class AthenaCalcPhase(
    val shortLabel: String,
    val title: String,
    val narration: String
)

object AthenaPlanCalculationPhases {

    fun buildPhases(
        firstName: String?,
        goalsCount: Int,
        hasReserve: Boolean,
        hasLifeProtection: Boolean
    ): List<AthenaCalcPhase> {
        val cleanName = com.example.util.ClientNameResolver.extractFirstName(firstName = firstName)
        val greetingPrefix = if (cleanName != null) "$cleanName, уже " else "Уже "
        val goalsPhrase = when {
            goalsCount <= 0 -> "ваши финансовые ориентиры"
            goalsCount == 1 -> "вашу финансовую цель"
            goalsCount in 2..4 -> "все $goalsCount ваши цели"
            else -> "все $goalsCount ваших целей"
        }
        val protectionNote = when {
            hasReserve && hasLifeProtection -> " и проверяю финансовый резерв со страховой защитой"
            hasReserve -> " и закладываю ликвидный финансовый резерв"
            hasLifeProtection -> " и учитываю защиту жизни и здоровья"
            else -> ""
        }

        return listOf(
            AthenaCalcPhase(
                shortLabel = "Анализ доходов и целей",
                title = "Изучаю бюджет и сроки целей",
                narration = "${greetingPrefix}сверяю $goalsPhrase с вашим доходом, свободным остатком и инфляцией$protectionNote."
            ),
            AthenaCalcPhase(
                shortLabel = "Подбор портфелей и доходности",
                title = "Подбираю стратегию инвестиций",
                narration = "Соотношу ваш риск-профиль с инструментами, чтобы капитал рос прогнозируемо и без лишних просадок."
            ),
            AthenaCalcPhase(
                shortLabel = "Расчёт вычетов и софинансирования",
                title = "Считаю налоговые льготы и вычеты",
                narration = "Проверяю, сколько можно вернуть через ИИС, ПДС и государственное софинансирование по вашему плану."
            ),
            AthenaCalcPhase(
                shortLabel = "Сборка персонального финансового плана",
                title = "Формирую ваш финансовый план",
                narration = "Свожу графики пополнений, прогноз капитала и ключевые рекомендации — всё почти готово."
            )
        )
    }
}

/**
 * Full-screen Private Banking calculation overlay displayed while submitting a new PFP.
 * Runs smoothly across 4 narrated Athena phases synchronized with the randomized 4–6s duration.
 */
@Composable
fun AthenaPlanCalculationLoader(
    firstName: String?,
    goalsCount: Int,
    hasReserve: Boolean,
    hasLifeProtection: Boolean,
    expectedDurationMs: Long = 5000L,
    modifier: Modifier = Modifier
) {
    // Prevent accidental back press while plan calculation is actively running
    BackHandler(enabled = true) {}

    val phases = remember(firstName, goalsCount, hasReserve, hasLifeProtection) {
        AthenaPlanCalculationPhases.buildPhases(
            firstName = firstName,
            goalsCount = goalsCount,
            hasReserve = hasReserve,
            hasLifeProtection = hasLifeProtection
        )
    }

    var activePhaseIndex by remember { mutableIntStateOf(0) }
    var targetProgress by remember { mutableStateOf(0.08f) }

    LaunchedEffect(expectedDurationMs, phases.size) {
        val safeTotal = expectedDurationMs.coerceIn(3800L, 6500L)
        val stepInterval = safeTotal / phases.size
        activePhaseIndex = 0
        targetProgress = 0.22f
        for (i in 1 until phases.size) {
            delay(stepInterval)
            activePhaseIndex = i
            targetProgress = when (i) {
                1 -> 0.52f
                2 -> 0.80f
                else -> 0.96f
            }
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "athena_calc_progress"
    )

    val activePhase = phases[activePhaseIndex.coerceIn(0, phases.lastIndex)]

    EditorialBotanicalCanvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("athena_plan_calculation_loader"),
        showLeaf = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Editorial pill header
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "АФИНА РАССЧИТЫВАЕТ ВАШ ПФП",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = EmeraldPrimary
                        )
                    }
                }

                // Animated orbital medallion with Athena's portrait
                AthenaOrbitalMedallion()

                // Athena live narrated speech card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PureCardSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.32f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ParchmentGoldContainer.copy(alpha = 0.32f),
                                        PureCardSurface
                                    )
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedContent(
                            targetState = activePhase,
                            transitionSpec = {
                                (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 5 }) togetherWith
                                    (fadeOut(tween(220)) +
                                        slideOutVertically(tween(220)) { -it / 6 })
                            },
                            label = "athena_calc_narration"
                        ) { phase ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = phase.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    ),
                                    color = EmeraldPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = phase.narration,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 20.5.sp
                                    ),
                                    color = CharcoalOnBackground.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Smooth Private Banking progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(WarmStoneSurfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress.coerceIn(0.06f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(EmeraldPrimary, BrassSecondary)
                                        )
                                    )
                            )
                        }
                    }
                }

                // 4-step live checklist
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PureCardSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        phases.forEachIndexed { idx, phase ->
                            val isDone = idx < activePhaseIndex
                            val isCurrent = idx == activePhaseIndex
                            val textColor by animateColorAsState(
                                targetValue = when {
                                    isDone -> EmeraldPrimary
                                    isCurrent -> CharcoalOnBackground
                                    else -> MutedSageOnSurfaceVariant.copy(alpha = 0.65f)
                                },
                                animationSpec = tween(280),
                                label = "phase_text_color_$idx"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when {
                                    isDone -> {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Готово",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    isCurrent -> {
                                        PulsingBrassIndicatorDot()
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = "Ожидает",
                                            tint = SubtleHairlineOutline,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = phase.shortLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrent || isDone) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthenaOrbitalMedallion() {
    val infiniteTransition = rememberInfiniteTransition(label = "athena_orbital_loader")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_orbit_angle"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_orbit_angle"
    )
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    Box(
        modifier = Modifier.size(142.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Soft radial botanical aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ParchmentGoldContainer.copy(alpha = 0.55f),
                        MintSageContainer.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * haloScale
                ),
                radius = maxRadius * haloScale,
                center = center
            )

            // Outer subtle guide track
            val outerRadius = maxRadius - 6.dp.toPx()
            drawCircle(
                color = SubtleHairlineOutline.copy(alpha = 0.65f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Outer rotating emerald arc
            val outerTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val outerSize = Size(outerRadius * 2f, outerRadius * 2f)
            drawArc(
                color = EmeraldPrimary,
                startAngle = outerAngle,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = outerTopLeft,
                size = outerSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Orbital brass beacon dot at the leading edge of outer arc
            val beaconRad = ((outerAngle + 115f) * PI / 180.0)
            val beaconOffset = Offset(
                x = center.x + (outerRadius * cos(beaconRad)).toFloat(),
                y = center.y + (outerRadius * sin(beaconRad)).toFloat()
            )
            drawCircle(
                color = BrassSecondary,
                radius = 4.dp.toPx(),
                center = beaconOffset
            )

            // Inner counter-rotating brushed brass arc
            val innerRadius = outerRadius - 10.dp.toPx()
            val innerTopLeft = Offset(center.x - innerRadius, center.y - innerRadius)
            val innerSize = Size(innerRadius * 2f, innerRadius * 2f)
            drawArc(
                color = BrassSecondary.copy(alpha = 0.85f),
                startAngle = innerAngle,
                sweepAngle = 82f,
                useCenter = false,
                topLeft = innerTopLeft,
                size = innerSize,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Portrait of Athena centered inside the orbital rings
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(PureCardSurface)
                .border(2.dp, BrassSecondary.copy(alpha = 0.7f), CircleShape)
                .padding(3.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_athena_avatar),
                contentDescription = "Афина рассчитывает финансовый план",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun PulsingBrassIndicatorDot() {
    val infinite = rememberInfiniteTransition(label = "phase_active_dot")
    val alpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phase_dot_alpha"
    )
    Box(
        modifier = Modifier.size(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(BrassSecondary.copy(alpha = alpha * 0.25f))
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(BrassSecondary.copy(alpha = alpha))
        )
    }
}
