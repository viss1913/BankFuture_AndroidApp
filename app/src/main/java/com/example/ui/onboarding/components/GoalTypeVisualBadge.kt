package com.example.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.theme.SubtleHairlineOutline

@DrawableRes
fun goalHeroDrawableRes(type: GoalCategoryType): Int {
    return when (type) {
        GoalCategoryType.PASSIVE_INCOME -> R.drawable.img_goal_passive_income_1795361118546
        GoalCategoryType.RETIREMENT -> R.drawable.img_goal_retirement_1795361119371
        GoalCategoryType.CAPITAL_PRESERVE -> R.drawable.img_goal_capital_preserve_1795361118079
        GoalCategoryType.LEGACY -> R.drawable.img_goal_legacy_1795361119788
        GoalCategoryType.CHILD_EDUCATION -> R.drawable.img_goal_child_education_1795361119610
        GoalCategoryType.APARTMENT -> R.drawable.img_goal_apartment_1795361136640
        GoalCategoryType.COUNTRY_HOUSE -> R.drawable.img_goal_country_house_1795361138236
        GoalCategoryType.MORTGAGE_DOWN_PAYMENT -> R.drawable.img_goal_mortgage_down_payment_1795361137820
        GoalCategoryType.RELOCATION -> R.drawable.img_goal_relocation_1795590396392
        GoalCategoryType.RENOVATION -> R.drawable.img_goal_renovation_1795361137888
        GoalCategoryType.TRAVEL -> R.drawable.img_goal_travel_1795361137819
        GoalCategoryType.CAR -> R.drawable.img_goal_car_1795361190343
        GoalCategoryType.WEDDING_EVENT -> R.drawable.img_goal_wedding_event_1795361194256
        GoalCategoryType.CAPITAL -> R.drawable.img_goal_capital_1795361194487
        GoalCategoryType.BUSINESS -> R.drawable.img_goal_business_1795361193651
        GoalCategoryType.CUSTOM -> R.drawable.img_goal_custom_1795361195075
    }
}

@Composable
fun GoalTypeVisualBadge(
    type: GoalCategoryType,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.dp, SubtleHairlineOutline, shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = goalHeroDrawableRes(type)),
            contentDescription = type.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun GoalHeroBanner(
    type: GoalCategoryType,
    headline: String,
    subtitle: String? = null,
    badgeText: String? = null,
    height: Dp = 204.dp,
    contentBottomPadding: Dp = 16.dp,
    @DrawableRes drawableResOverride: Int? = null,
    enhancedContrast: Boolean = false,
    subtitleMaxLines: Int = 2,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Image(
            painter = painterResource(id = drawableResOverride ?: goalHeroDrawableRes(type)),
            contentDescription = headline,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (enhancedContrast) {
            // Stronger bottom + right-edge scrim for high white-text legibility on bright right regions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xFF0B1410).copy(alpha = 0.08f),
                            0.32f to Color(0xFF0B1410).copy(alpha = 0.28f),
                            0.62f to Color(0xFF0B1410).copy(alpha = 0.66f),
                            1.0f to Color(0xFF0B1410).copy(alpha = 0.86f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color(0xFF0B1410).copy(alpha = 0.14f),
                            1.0f to Color(0xFF0B1410).copy(alpha = 0.42f)
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.34f to Color(0xFF0B1410).copy(alpha = 0.08f),
                            0.58f to Color(0xFF0B1410).copy(alpha = 0.50f),
                            0.82f to Color(0xFF0B1410).copy(alpha = 0.80f),
                            1.0f to Color(0xFF0B1410).copy(alpha = 0.90f)
                        )
                    )
            )
        }

        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0E1411).copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color.White.copy(alpha = 0.96f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = contentBottomPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    lineHeight = 27.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    ),
                    color = Color.White.copy(alpha = if (enhancedContrast) 0.96f else 0.92f),
                    maxLines = subtitleMaxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
