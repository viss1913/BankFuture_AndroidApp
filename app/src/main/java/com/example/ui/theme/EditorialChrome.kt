package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Full-bleed warm alabaster background with an optional narrow botanical & gold hairline artwork
 * softly blended along the right edge, leaving crisp readable space on the left.
 */
@Composable
fun EditorialBotanicalCanvas(
    modifier: Modifier = Modifier,
    leafAlpha: Float = 0.78f,
    showLeaf: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(WarmCreamTop, AlabasterBackground, WarmCreamBottom)
                )
            )
    ) {
        if (showLeaf) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 52.dp)
                    .fillMaxWidth(0.35f)
                    .widthIn(max = 148.dp)
                    .fillMaxHeight(0.44f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_editorial_leaf_1795352649745),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterStart,
                    alpha = leafAlpha,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to WarmCreamTop,
                                0.36f to AlabasterBackground.copy(alpha = 0.45f),
                                1.0f to Color.Transparent
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to WarmCreamTop.copy(alpha = 0.85f),
                                0.14f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to AlabasterBackground
                            )
                        )
                )
            }
        }
        content()
    }
}

/**
 * Style-aware full-bleed canvas for the onboarding questionnaire that transforms seamlessly
 * across all 4 design concepts (Obsidian Gold, Swiss Cobalt, Warm Terracotta, Emerald Stage).
 */
@Composable
fun QuestionnaireStageCanvas(
    modifier: Modifier = Modifier,
    tokens: QuestionnaireStyleTokens = LocalQuestionnaireTokens.current,
    content: @Composable BoxScope.() -> Unit
) {
    val backgroundBrush = when (tokens.style) {
        QuestionnaireVisualStyle.EMERALD_STAGE -> Brush.verticalGradient(
            0.0f to Color(0xFF062119),
            0.22f to Color(0xFF0B3528),
            0.34f to Color(0xFFF6F3EB),
            1.0f to Color(0xFFFAF9F5)
        )
        else -> Brush.verticalGradient(
            colors = listOf(tokens.canvasTop, tokens.canvasMid, tokens.canvasBottom)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (tokens.style) {
                QuestionnaireVisualStyle.OBSIDIAN_GOLD -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.stageAuroraPrimary.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.52f, size.height * 0.14f),
                            radius = size.width * 0.75f
                        ),
                        center = Offset(size.width * 0.52f, size.height * 0.14f),
                        radius = size.width * 0.75f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.stageAuroraSecondary.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.12f, size.height * 0.65f),
                            radius = size.width * 0.6f
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.65f),
                        radius = size.width * 0.6f
                    )
                }
                QuestionnaireVisualStyle.SWISS_COBALT -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.stageAuroraPrimary.copy(alpha = 0.11f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.08f),
                            radius = size.width * 0.65f
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.width * 0.65f
                    )
                }
                QuestionnaireVisualStyle.WARM_TERRACOTTA -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.stageAuroraPrimary.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.82f, size.height * 0.10f),
                            radius = size.width * 0.7f
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.10f),
                        radius = size.width * 0.7f
                    )
                }
                QuestionnaireVisualStyle.EMERALD_STAGE -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.stageAuroraPrimary.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.76f, size.height * 0.08f),
                            radius = size.width * 0.62f
                        ),
                        center = Offset(size.width * 0.76f, size.height * 0.08f),
                        radius = size.width * 0.62f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.stageAuroraSecondary.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.20f, size.height * 0.16f),
                            radius = size.width * 0.55f
                        ),
                        center = Offset(size.width * 0.20f, size.height * 0.16f),
                        radius = size.width * 0.55f
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun EditorialSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MutedSageOnSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun EditorialChoicePill(
    selected: Boolean,
    label: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useQuestionnaireTheme: Boolean = false
) {
    val tokens = LocalQuestionnaireTokens.current
    val containerColor = if (useQuestionnaireTheme) {
        if (selected) tokens.accentContainer else tokens.recessedSurface.copy(alpha = 0.88f)
    } else {
        if (selected) MintSageContainer else WarmStoneSurfaceVariant.copy(alpha = 0.72f)
    }
    val borderColor = if (useQuestionnaireTheme) {
        if (selected) tokens.primaryAccent.copy(alpha = 0.72f) else tokens.cardBorder
    } else {
        if (selected) EmeraldPrimary.copy(alpha = 0.52f) else SubtleHairlineOutline
    }
    val activeContentColor = if (useQuestionnaireTheme) tokens.accentOnContainer else EmeraldPrimary
    val inactiveContentColor = if (useQuestionnaireTheme) {
        if (tokens.isDarkCanvas) tokens.bodyColor.copy(alpha = 0.85f) else tokens.inputPlaceholder
    } else {
        MutedSageOnSurfaceVariant.copy(alpha = 0.85f)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) activeContentColor else inactiveContentColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) activeContentColor else inactiveContentColor
            )
        }
    }
}
