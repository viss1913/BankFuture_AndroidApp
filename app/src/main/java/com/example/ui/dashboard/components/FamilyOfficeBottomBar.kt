package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.DashboardBottomTab
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline

@Composable
fun FamilyOfficeBottomBar(
    selectedTab: DashboardBottomTab,
    showBudgetAttentionDot: Boolean,
    onSelectTab: (DashboardBottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PureCardSurface.copy(alpha = 0.98f),
        border = BorderStroke(0.8.dp, SubtleHairlineOutline),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("family_office_bottom_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DashboardBottomTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val (filledIcon, outlinedIcon) = tabIcons(tab)
                BottomBarTabItem(
                    label = tab.label,
                    icon = if (isSelected) filledIcon else outlinedIcon,
                    selected = isSelected,
                    showBadgeDot = tab == DashboardBottomTab.BUDGET && showBudgetAttentionDot && !isSelected,
                    testTag = "bottom_nav_${tab.name.lowercase()}",
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomBarTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    showBadgeDot: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = EmeraldPrimary),
                onClick = onClick
            )
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) MintSageContainer.copy(alpha = 0.72f) else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) EmeraldPrimary else MutedSageOnSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp)
            )
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-1).dp)
                        .clip(CircleShape)
                        .background(BrassSecondary)
                )
            }
        }
        val densityFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val cappedSp = (10.5f * densityFontScale.coerceAtMost(1.16f) / densityFontScale).sp
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = cappedSp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) EmeraldPrimary else MutedSageOnSurfaceVariant.copy(alpha = 0.88f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun tabIcons(tab: DashboardBottomTab): Pair<ImageVector, ImageVector> = when (tab) {
    DashboardBottomTab.HOME -> Icons.Rounded.Home to Icons.Outlined.Home
    DashboardBottomTab.PFP -> Icons.Rounded.Flag to Icons.Outlined.Flag
    DashboardBottomTab.PORTFOLIO -> Icons.Rounded.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet
    DashboardBottomTab.BUDGET -> Icons.Rounded.PieChart to Icons.Outlined.PieChart
    DashboardBottomTab.MORE -> Icons.Rounded.GridView to Icons.Outlined.GridView
}
