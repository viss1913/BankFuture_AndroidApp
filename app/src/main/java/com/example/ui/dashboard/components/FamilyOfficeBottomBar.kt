package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.DashboardBottomTab
import com.example.ui.theme.ObsidianPalette

private data class BottomNavSpec(
    val tab: DashboardBottomTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomNavSpecs = listOf(
    BottomNavSpec(
        tab = DashboardBottomTab.HOME,
        label = "Главная",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "bottom_nav_home"
    ),
    BottomNavSpec(
        tab = DashboardBottomTab.PFP,
        label = "План",
        selectedIcon = Icons.Filled.Flag,
        unselectedIcon = Icons.Outlined.Flag,
        testTag = "bottom_nav_pfp"
    ),
    BottomNavSpec(
        tab = DashboardBottomTab.PORTFOLIO,
        label = "Портфель",
        selectedIcon = Icons.Filled.PieChart,
        unselectedIcon = Icons.Outlined.PieChart,
        testTag = "bottom_nav_portfolio"
    ),
    BottomNavSpec(
        tab = DashboardBottomTab.BUDGET,
        label = "Бюджет",
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "bottom_nav_budget"
    ),
    BottomNavSpec(
        tab = DashboardBottomTab.MORE,
        label = "Ещё",
        selectedIcon = Icons.Filled.MoreHoriz,
        unselectedIcon = Icons.Outlined.MoreHoriz,
        testTag = "bottom_nav_more"
    )
)

/**
 * Obsidian & Champagne 5-tab bottom navigation bar for the main dashboard.
 */
@Composable
fun FamilyOfficeBottomBar(
    selectedTab: DashboardBottomTab,
    showBudgetAttentionDot: Boolean = false,
    onSelectTab: (DashboardBottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianPalette.BarSurface,
        border = BorderStroke(0.8.dp, ObsidianPalette.BorderSubtle),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("family_office_bottom_bar")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                bottomNavSpecs.forEach { spec ->
                    val isSelected = spec.tab == selectedTab
                    val activeColor = ObsidianPalette.Gold
                    val inactiveColor = ObsidianPalette.TextMuted

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                role = Role.Tab,
                                onClickLabel = spec.label,
                                onClick = { onSelectTab(spec.tab) }
                            )
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag(spec.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isSelected) ObsidianPalette.GoldSoft else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) spec.selectedIcon else spec.unselectedIcon,
                                contentDescription = spec.label,
                                tint = if (isSelected) activeColor else inactiveColor,
                                modifier = Modifier.size(21.dp)
                            )
                            if (spec.tab == DashboardBottomTab.BUDGET && showBudgetAttentionDot && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-1).dp)
                                        .clip(CircleShape)
                                        .background(ObsidianPalette.Gold)
                                )
                            }
                        }
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) activeColor else inactiveColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
