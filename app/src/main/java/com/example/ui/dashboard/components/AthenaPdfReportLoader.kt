package com.example.ui.dashboard.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

private data class PdfLoaderStage(
    val shortLabel: String,
    val title: String,
    val narration: String
)

/**
 * Polished Private Banking loader displayed inside ReportViewerDialog while the backend
 * renders a multi-page PDF (or HTML) report. Athena narrates each document assembly stage
 * smoothly until the file arrives.
 */
@Composable
fun AthenaPdfReportLoader(
    clientName: String,
    isPdfMode: Boolean,
    modifier: Modifier = Modifier,
    clientFirstName: String? = null
) {
    val cleanName = remember(clientName, clientFirstName) {
        com.example.util.ClientNameResolver.extractFirstName(
            firstName = clientFirstName,
            displayName = clientName
        )
    }
    val stages = remember(cleanName, isPdfMode) {
        if (isPdfMode) {
            listOf(
                PdfLoaderStage(
                    shortLabel = "Сборка обложки и резюме",
                    title = "Готовлю титульную страницу и итоги",
                    narration = if (cleanName != null) {
                        "$cleanName, оформляю ваш персональный отчёт Family Office — собираю цели, суммы и ключевые цифры."
                    } else {
                        "Оформляю ваш персональный отчёт Family Office — собираю цели, суммы и ключевые цифры."
                    }
                ),
                PdfLoaderStage(
                    shortLabel = "Графики роста и инфляции",
                    title = "Отрисовываю графики по каждой цели",
                    narration = "Строю траекторию накопления капитала, график пополнений и влияние сложного процента по годам."
                ),
                PdfLoaderStage(
                    shortLabel = "Портфели, вычеты и стратегии",
                    title = "Добавляю состав портфелей и льготы",
                    narration = "Свожу распределение стартового капитала, ежемесячных взносов, налоговые вычеты и подборку стратегий."
                ),
                PdfLoaderStage(
                    shortLabel = "Финальная вёрстка PDF",
                    title = "Компоную страницы PDF-документа",
                    narration = "Проверяю таблицы и качество графиков для печати и отправки. Осталось буквально несколько секунд…"
                )
            )
        } else {
            listOf(
                PdfLoaderStage(
                    shortLabel = "Загрузка интерактивного отчёта",
                    title = "Открываю полную HTML-версию плана",
                    narration = "Подгружаю актуальные расчёты, структуру портфелей и подборку стратегий автоследования с сервера."
                ),
                PdfLoaderStage(
                    shortLabel = "Подготовка разделов и графиков",
                    title = "Финализирую интерактивные таблицы",
                    narration = "Почти готово — сейчас откроется подробная веб-версия вашего финансового плана."
                )
            )
        }
    }

    var activeStageIdx by remember(isPdfMode) { mutableIntStateOf(0) }
    var progressTarget by remember(isPdfMode) { mutableStateOf(0.16f) }

    LaunchedEffect(isPdfMode, stages.size) {
        activeStageIdx = 0
        progressTarget = 0.18f
        val delays = if (isPdfMode) listOf(3200L, 4000L, 4500L) else listOf(1800L)
        for (i in 1 until stages.size) {
            delay(delays.getOrElse(i - 1) { 3500L })
            activeStageIdx = i
            progressTarget = when {
                i == stages.lastIndex -> 0.92f
                else -> (0.20f + (i.toFloat() / stages.size) * 0.72f).coerceAtMost(0.88f)
            }
        }
        // Subtle breathing crawl near completion if server PDF takes longer than 12s
        while (true) {
            delay(2500L)
            progressTarget = (progressTarget + 0.015f).coerceAtMost(0.97f)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "pdf_loader_progress"
    )
    val currentStage = stages[activeStageIdx.coerceIn(0, stages.lastIndex)]

    EditorialBotanicalCanvas(
        modifier = modifier
            .fillMaxSize()
            .testTag(if (isPdfMode) "athena_pdf_report_loader" else "athena_html_report_loader"),
        showLeaf = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer.copy(alpha = 0.78f),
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
                            text = if (isPdfMode) "АФИНА СОБИРАЕТ PDF-ОТЧЁТ" else "АФИНА ОТКРЫВАЕТ ОТЧЁТ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.85.sp
                            ),
                            color = EmeraldPrimary
                        )
                    }
                }

                AthenaPdfOrbitalAvatar()

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PureCardSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.32f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ParchmentGoldContainer.copy(alpha = 0.28f),
                                        PureCardSurface
                                    )
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedContent(
                            targetState = currentStage,
                            transitionSpec = {
                                (fadeIn(tween(320)) + slideInVertically(tween(320)) { it / 5 }) togetherWith
                                    (fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 6 })
                            },
                            label = "athena_pdf_narration"
                        ) { stage ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stage.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.5.sp
                                    ),
                                    color = EmeraldPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stage.narration,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.5.sp
                                    ),
                                    color = CharcoalOnBackground.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(WarmStoneSurfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress.coerceIn(0.08f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(EmeraldPrimary, BrassSecondary)
                                        )
                                    )
                            )
                        }

                        if (isPdfMode) {
                            Text(
                                text = "PDF с графиками обычно формируется 10–20 секунд",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSageOnSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureCardSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        stages.forEachIndexed { idx, stage ->
                            val isDone = idx < activeStageIdx
                            val isCurrent = idx == activeStageIdx
                            val rowColor by animateColorAsState(
                                targetValue = when {
                                    isDone -> EmeraldPrimary
                                    isCurrent -> CharcoalOnBackground
                                    else -> MutedSageOnSurfaceVariant.copy(alpha = 0.6f)
                                },
                                animationSpec = tween(260),
                                label = "pdf_stage_color_$idx"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when {
                                    isDone -> Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Готово",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    isCurrent -> PdfPulsingDot()
                                    else -> Icon(
                                        imageVector = Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = "Ожидает",
                                        tint = SubtleHairlineOutline,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = stage.shortLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isDone || isCurrent) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = rowColor,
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
private fun AthenaPdfOrbitalAvatar() {
    val infiniteTransition = rememberInfiniteTransition(label = "athena_pdf_orbit")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pdf_outer_angle"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pdf_inner_angle"
    )
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pdf_halo_scale"
    )

    Box(
        modifier = Modifier.size(130.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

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

            val outerRadius = maxRadius - 6.dp.toPx()
            drawCircle(
                color = SubtleHairlineOutline.copy(alpha = 0.65f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            drawArc(
                color = EmeraldPrimary,
                startAngle = outerAngle,
                sweepAngle = 112f,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )

            val beaconRad = ((outerAngle + 112f) * PI / 180.0)
            drawCircle(
                color = BrassSecondary,
                radius = 3.8.dp.toPx(),
                center = Offset(
                    x = center.x + (outerRadius * cos(beaconRad)).toFloat(),
                    y = center.y + (outerRadius * sin(beaconRad)).toFloat()
                )
            )

            val innerRadius = outerRadius - 9.dp.toPx()
            drawArc(
                color = BrassSecondary.copy(alpha = 0.85f),
                startAngle = innerAngle,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                size = Size(innerRadius * 2f, innerRadius * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(PureCardSurface)
                .border(2.dp, BrassSecondary.copy(alpha = 0.72f), CircleShape)
                .padding(3.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_athena_avatar),
                contentDescription = "Афина формирует PDF-отчёт",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun PdfPulsingDot() {
    val infinite = rememberInfiniteTransition(label = "pdf_pulse_dot")
    val alpha by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pdf_dot_alpha"
    )
    Box(
        modifier = Modifier.size(17.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(13.dp)
                .clip(CircleShape)
                .background(BrassSecondary.copy(alpha = alpha * 0.28f))
        )
        Box(
            modifier = Modifier
                .size(7.5.dp)
                .clip(CircleShape)
                .background(BrassSecondary.copy(alpha = alpha))
        )
    }
}
