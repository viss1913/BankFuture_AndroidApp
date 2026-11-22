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
    val shape = RoundedCornerShape(size * 0.30f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(style.startColor, style.endColor)
                )
            )
            .border(1.dp, style.accentColor.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = style.accentColor.copy(alpha = 0.08f),
                radius = this.size.minDimension * 0.56f,
                center = Offset(this.size.width * 0.85f, this.size.height * 0.15f)
            )
            drawCircle(
                color = style.accentColor.copy(alpha = 0.12f),
                radius = this.size.minDimension * 0.38f,
                center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
                style = Stroke(width = 1.2f)
            )
        }
        Icon(
            imageVector = style.icon,
            contentDescription = type.title,
            tint = style.accentColor,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

private fun visualStyleFor(type: GoalCategoryType): GoalVisualStyle {
    return when (type) {
        GoalCategoryType.PASSIVE_INCOME -> GoalVisualStyle(
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            startColor = Color(0xFFDCE8DF),
            endColor = Color(0xFFEBF2EC),
            accentColor = Color(0xFF0D3B2B)
        )
        GoalCategoryType.RETIREMENT -> GoalVisualStyle(
            icon = Icons.Outlined.Elderly,
            startColor = Color(0xFFDCE7EC),
            endColor = Color(0xFFEBF2F5),
            accentColor = Color(0xFF1A4658)
        )
        GoalCategoryType.CAPITAL_PRESERVE -> GoalVisualStyle(
            icon = Icons.Outlined.Shield,
            startColor = Color(0xFFF2E8D0),
            endColor = Color(0xFFF8F2E2),
            accentColor = Color(0xFF6B4E16)
        )
        GoalCategoryType.LEGACY -> GoalVisualStyle(
            icon = Icons.Outlined.FamilyRestroom,
            startColor = Color(0xFFEAE1EE),
            endColor = Color(0xFFF3EEF6),
            accentColor = Color(0xFF4D2E5E)
        )
        GoalCategoryType.CHILD_EDUCATION -> GoalVisualStyle(
            icon = Icons.Outlined.School,
            startColor = Color(0xFFDDE7F2),
            endColor = Color(0xFFECF2F8),
            accentColor = Color(0xFF1A4570)
        )
        GoalCategoryType.APARTMENT -> GoalVisualStyle(
            icon = Icons.Outlined.Apartment,
            startColor = Color(0xFFDCE8E2),
            endColor = Color(0xFFEAF2EE),
            accentColor = Color(0xFF114434)
        )
        GoalCategoryType.COUNTRY_HOUSE -> GoalVisualStyle(
            icon = Icons.Outlined.Home,
            startColor = Color(0xFFE0EAD8),
            endColor = Color(0xFFEEF4E8),
            accentColor = Color(0xFF2B4D21)
        )
        GoalCategoryType.MORTGAGE_DOWN_PAYMENT -> GoalVisualStyle(
            icon = Icons.Outlined.Key,
            startColor = Color(0xFFF1E6CF),
            endColor = Color(0xFFF8F1E1),
            accentColor = Color(0xFF6A4D18)
        )
        GoalCategoryType.RENOVATION -> GoalVisualStyle(
            icon = Icons.Outlined.FormatPaint,
            startColor = Color(0xFFE7E2EE),
            endColor = Color(0xFFF2EEF6),
            accentColor = Color(0xFF463960)
        )
        GoalCategoryType.TRAVEL -> GoalVisualStyle(
            icon = Icons.Outlined.FlightTakeoff,
            startColor = Color(0xFFD9EAEF),
            endColor = Color(0xFFE9F4F7),
            accentColor = Color(0xFF154E5E)
        )
        GoalCategoryType.CAR -> GoalVisualStyle(
            icon = Icons.Outlined.DirectionsCar,
            startColor = Color(0xFFF0E0DE),
            endColor = Color(0xFFF7ECEA),
            accentColor = Color(0xFF692D2D)
        )
        GoalCategoryType.WEDDING_EVENT -> GoalVisualStyle(
            icon = Icons.Outlined.Celebration,
            startColor = Color(0xFFF0DFEA),
            endColor = Color(0xFFF7ECF3),
            accentColor = Color(0xFF642B4F)
        )
        GoalCategoryType.CAPITAL -> GoalVisualStyle(
            icon = Icons.Outlined.Savings,
            startColor = Color(0xFFEFE6D1),
            endColor = Color(0xFFF6F0E3),
            accentColor = Color(0xFF5D4B19)
        )
        GoalCategoryType.BUSINESS -> GoalVisualStyle(
            icon = Icons.Outlined.Storefront,
            startColor = Color(0xFFDDE7EC),
            endColor = Color(0xFFECF2F5),
            accentColor = Color(0xFF1F4558)
        )
        GoalCategoryType.CUSTOM -> GoalVisualStyle(
            icon = Icons.Outlined.AutoAwesome,
            startColor = Color(0xFFDDE9E2),
            endColor = Color(0xFFECF4EF),
            accentColor = Color(0xFF1E4B3B)
        )
    }
}
