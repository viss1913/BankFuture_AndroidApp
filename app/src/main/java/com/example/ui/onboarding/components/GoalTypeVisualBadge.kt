package com.example.ui.onboarding.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Elderly
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.onboarding.goals.GoalCategoryType

private data class GoalVisualStyle(
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val accentColor: Color
)

@Composable
fun GoalTypeVisualBadge(
    type: GoalCategoryType,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val style = visualStyleFor(type)
    val shape = RoundedCornerShape(size * 0.28f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(style.startColor, style.endColor)
                )
            )
            .border(1.dp, style.accentColor.copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = style.accentColor.copy(alpha = 0.16f),
                radius = this.size.minDimension * 0.56f,
                center = Offset(this.size.width * 0.85f, this.size.height * 0.15f)
            )
            drawCircle(
                color = style.accentColor.copy(alpha = 0.24f),
                radius = this.size.minDimension * 0.38f,
                center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
                style = Stroke(width = 1.5f)
            )
        }
        Icon(
            imageVector = style.icon,
            contentDescription = type.title,
            tint = style.accentColor,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

private fun visualStyleFor(type: GoalCategoryType): GoalVisualStyle {
    return when (type) {
        GoalCategoryType.PASSIVE_INCOME -> GoalVisualStyle(
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            startColor = Color(0xFF0E4A39),
            endColor = Color(0xFF1A6D53),
            accentColor = Color(0xFF8EF0CA)
        )
        GoalCategoryType.RETIREMENT -> GoalVisualStyle(
            icon = Icons.Outlined.Elderly,
            startColor = Color(0xFF1E3E4F),
            endColor = Color(0xFF2B5D73),
            accentColor = Color(0xFFA7E3F5)
        )
        GoalCategoryType.CAPITAL_PRESERVE -> GoalVisualStyle(
            icon = Icons.Outlined.Shield,
            startColor = Color(0xFF423416),
            endColor = Color(0xFF675021),
            accentColor = Color(0xFFF6D58E)
        )
        GoalCategoryType.LEGACY -> GoalVisualStyle(
            icon = Icons.Outlined.FamilyRestroom,
            startColor = Color(0xFF3E2949),
            endColor = Color(0xFF5E3C6F),
            accentColor = Color(0xFFE7C7F7)
        )
        GoalCategoryType.CHILD_EDUCATION -> GoalVisualStyle(
            icon = Icons.Outlined.School,
            startColor = Color(0xFF173D5C),
            endColor = Color(0xFF255C88),
            accentColor = Color(0xFF9AD3FF)
        )
        GoalCategoryType.APARTMENT -> GoalVisualStyle(
            icon = Icons.Outlined.Apartment,
            startColor = Color(0xFF13483B),
            endColor = Color(0xFF216E5A),
            accentColor = Color(0xFF9DF0D4)
        )
        GoalCategoryType.COUNTRY_HOUSE -> GoalVisualStyle(
            icon = Icons.Outlined.Home,
            startColor = Color(0xFF2B4A23),
            endColor = Color(0xFF416F35),
            accentColor = Color(0xFFC4F0AE)
        )
        GoalCategoryType.MORTGAGE_DOWN_PAYMENT -> GoalVisualStyle(
            icon = Icons.Outlined.Key,
            startColor = Color(0xFF463517),
            endColor = Color(0xFF6B5222),
            accentColor = Color(0xFFFFDF94)
        )
        GoalCategoryType.RENOVATION -> GoalVisualStyle(
            icon = Icons.Outlined.FormatPaint,
            startColor = Color(0xFF3C324B),
            endColor = Color(0xFF5B4C72),
            accentColor = Color(0xFFD6C4F5)
        )
        GoalCategoryType.TRAVEL -> GoalVisualStyle(
            icon = Icons.Outlined.FlightTakeoff,
            startColor = Color(0xFF14424E),
            endColor = Color(0xFF1D6477),
            accentColor = Color(0xFF98EEFF)
        )
        GoalCategoryType.CAR -> GoalVisualStyle(
            icon = Icons.Outlined.DirectionsCar,
            startColor = Color(0xFF492929),
            endColor = Color(0xFF703B3B),
            accentColor = Color(0xFFFFC0BA)
        )
        GoalCategoryType.WEDDING_EVENT -> GoalVisualStyle(
            icon = Icons.Outlined.Celebration,
            startColor = Color(0xFF4F283D),
            endColor = Color(0xFF783D5C),
            accentColor = Color(0xFFFFBDE0)
        )
        GoalCategoryType.CAPITAL -> GoalVisualStyle(
            icon = Icons.Outlined.Savings,
            startColor = Color(0xFF3E3415),
            endColor = Color(0xFF625222),
            accentColor = Color(0xFFF6D58E)
        )
        GoalCategoryType.BUSINESS -> GoalVisualStyle(
            icon = Icons.Outlined.Storefront,
            startColor = Color(0xFF1F3B4A),
            endColor = Color(0xFF315B70),
            accentColor = Color(0xFFAADDF5)
        )
        GoalCategoryType.CUSTOM -> GoalVisualStyle(
            icon = Icons.Outlined.AutoAwesome,
            startColor = Color(0xFF283E35),
            endColor = Color(0xFF3C5E50),
            accentColor = Color(0xFFB5F2D8)
        )
    }
}
