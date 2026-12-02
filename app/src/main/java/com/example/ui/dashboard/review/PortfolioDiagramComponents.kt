package com.example.ui.dashboard.review

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import java.util.Locale
import kotlin.math.max

data class PortfolioSliceItem(
    val name: String,
    val sharePercent: Double,
    val amountRub: Double? = null,
    val amountSuffix: String = "",
    val yieldPercent: Double? = null
)

private val PortfolioSlicePalette = listOf(
    Color(0xFF157A5B), // Deep Emerald Jade
    Color(0xFFC59638), // Warm Champagne Gold
    Color(0xFF2D66B2), // Private-Bank Sapphire
    Color(0xFFC77234), // Burnished Amber
    Color(0xFF6B53B3), // Royal Amethyst
    Color(0xFF2E8B97), // Deep Teal
    Color(0xFFB55652)  // Terracotta Rose
)

/**
 * Flagship animated multi-segment Donut Chart + 100% readable non-truncating instrument legend.
 *
 * Design guarantees:
 * - Animated proportional donut chart with crisp segment gaps and center hero metric.
 * - Interactive tap-to-highlight on any instrument row to spotlight its slice.
 * - Full-width instrument titles (up to 4 lines, NEVER truncated to 1 line) with dedicated
 *   proportion bar + ruble amount + yield badge row below so text is never hidden or clipped.
 */
@Composable
fun PortfolioCompositionDiagramBlock(
    slices: List<PortfolioSliceItem>,
    sectionLabel: String,
    centerValue: String,
    centerCaption: String,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    if (slices.isEmpty()) return

    val normalizedSlices = remember(slices) {
        val positive = slices.filter { it.sharePercent > 0.0 || (it.amountRub ?: 0.0) > 0.0 }
        val shareSum = positive.sumOf { it.sharePercent.coerceAtLeast(0.0) }
        val amountSum = positive.sumOf { (it.amountRub ?: 0.0).coerceAtLeast(0.0) }
        positive.map { item ->
            val resolvedShare = when {
                shareSum > 0.0 -> (item.sharePercent.coerceAtLeast(0.0) / shareSum) * 100.0
                amountSum > 0.0 -> ((item.amountRub ?: 0.0).coerceAtLeast(0.0) / amountSum) * 100.0
                else -> 100.0 / max(1, positive.size)
            }
            item.copy(sharePercent = resolvedShare)
        }
    }

    var revealed by remember(normalizedSlices) { mutableStateOf(false) }
    LaunchedEffect(normalizedSlices) { revealed = true }

    val sweepProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "portfolio_donut_sweep"
    )

    var selectedIndex by remember(normalizedSlices) { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_diagram_block"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (sectionLabel.isNotBlank()) {
            Text(
                text = sectionLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = MutedSageOnSurfaceVariant
            )
        }

        // Centered Donut Chart with hero readout in the middle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(164.dp)
                        .testTag("${testTagPrefix}_donut_canvas")
                ) {
                    val baseStroke = 22.dp.toPx()
                    val selectedStroke = 27.dp.toPx()
                    val inset = selectedStroke / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)

                    // Subtle base track ring
                    drawArc(
                        color = Color(0xFFE7E2D7),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = baseStroke)
                    )

                    val gapDeg = if (normalizedSlices.size > 1) 3.2f else 0f
                    var startAngle = -90f

                    normalizedSlices.forEachIndexed { idx, slice ->
                        val rawSweep = ((slice.sharePercent / 100.0) * 360.0).toFloat() * sweepProgress
                        val effectiveSweep = (rawSweep - gapDeg).coerceAtLeast(if (rawSweep > 1f) 1.5f else 0f)
                        val sliceColor = PortfolioSlicePalette[idx % PortfolioSlicePalette.size]
                        val isSelected = selectedIndex == idx
                        val isDimmed = selectedIndex != null && !isSelected

                        drawArc(
                            color = if (isDimmed) sliceColor.copy(alpha = 0.28f) else sliceColor,
                            startAngle = startAngle + gapDeg / 2f,
                            sweepAngle = effectiveSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) selectedStroke else baseStroke,
                                cap = StrokeCap.Butt
                            )
                        )
                        startAngle += rawSweep
                    }
                }

                // Center hero metric (shows tapped instrument share or overall portfolio highlight)
                val activeSlice = selectedIndex?.let { normalizedSlices.getOrNull(it) }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = activeSlice?.let { formatSharePct(it.sharePercent) } ?: centerValue,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CharcoalOnBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (activeSlice != null) "доля актива" else centerCaption,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 13.sp
                        ),
                        color = MutedSageOnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }

        // Readable Full-Width Instrument Breakdown Cards (ZERO single-line clipping!)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            normalizedSlices.forEachIndexed { idx, slice ->
                val sliceColor = PortfolioSlicePalette[idx % PortfolioSlicePalette.size]
                val isSelected = selectedIndex == idx
                val barFraction = (slice.sharePercent / 100.0).toFloat().coerceIn(0.03f, 1f) * sweepProgress

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        sliceColor.copy(alpha = 0.09f)
                    } else {
                        WarmStoneSurfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.3.dp else 1.dp,
                        color = if (isSelected) sliceColor.copy(alpha = 0.55f) else SubtleHairlineOutline.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                        .testTag("${testTagPrefix}_slice_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Top Row: Color dot + Full Multi-line Instrument Name + Crisp Percentage Badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(sliceColor)
                                )
                                Text(
                                    text = slice.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = CharcoalOnBackground,
                                    maxLines = 4
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = sliceColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = formatSharePct(slice.sharePercent),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    ),
                                    color = sliceColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Proportion bar (visual weight at a glance)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFE5E0D4))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(barFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(sliceColor)
                            )
                        }

                        // Optional Amount & Yield metadata row (full width, never cramped!)
                        val hasAmount = (slice.amountRub ?: 0.0) > 0.0
                        val hasYield = (slice.yieldPercent ?: 0.0) > 0.0
                        if (hasAmount || hasYield) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasAmount) {
                                    Text(
                                        text = "${OnboardingFormatters.formatRub(slice.amountRub!!)}${slice.amountSuffix}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        ),
                                        color = EmeraldPrimary
                                    )
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                if (hasYield) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ParchmentGoldContainer.copy(alpha = 0.8f)
                                    ) {
                                        Text(
                                            text = "~${formatSharePct(slice.yieldPercent!!)} год.",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = CharcoalOnBackground,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSharePct(value: Double): String {
    val rounded = if (value >= 10.0 || value % 1.0 == 0.0) {
        kotlin.math.round(value).toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value).replace('.', ',')
    }
    return "$rounded%"
}
