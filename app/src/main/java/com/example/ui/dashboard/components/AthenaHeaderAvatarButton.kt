package com.example.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ObsidianPalette

/**
 * Compact circular AI Athena avatar button for optional header placement.
 */
@Composable
fun AthenaHeaderAvatarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "header_athena_avatar_btn"
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = "Открыть чат с Афиной",
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(38.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_athena_avatar),
                contentDescription = "Открыть чат с Афиной",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(1.5.dp, ObsidianPalette.Gold, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(ObsidianPalette.CanvasTop)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(ObsidianPalette.Emerald)
            )
        }
    }
}

/**
 * Floating bottom-right AI Athena pill button anchored above the bottom bar on every tab
 * styled in Obsidian & Champagne Gold.
 */
@Composable
fun AthenaFloatingChatFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "athena_floating_fab"
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = ObsidianPalette.CardSurfaceElevated,
        shadowElevation = 10.dp,
        border = BorderStroke(1.2.dp, ObsidianPalette.BorderGoldStrong),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(38.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_athena_avatar),
                    contentDescription = "Спросить Афину",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(1.5.dp, ObsidianPalette.Gold, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(ObsidianPalette.CardSurfaceElevated)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(ObsidianPalette.Emerald)
                )
            }

            Text(
                text = "Афина",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = ObsidianPalette.TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
