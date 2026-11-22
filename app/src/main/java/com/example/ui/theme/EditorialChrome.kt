package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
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
                // Soft left fade so text on the left never visually collides with the leaf edge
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
                // Soft vertical top/bottom fade so the leaf tapers naturally into the cream canvas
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
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MintSageContainer
        } else {
            WarmStoneSurfaceVariant.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                EmeraldPrimary.copy(alpha = 0.52f)
            } else {
                SubtleHairlineOutline
            }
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
                    tint = if (selected) EmeraldPrimary else MutedSageOnSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) EmeraldPrimary else MutedSageOnSurfaceVariant.copy(alpha = 0.85f)
            )
        }
    }
}
