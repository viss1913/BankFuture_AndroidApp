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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary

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
                    .border(1.5.dp, BrassSecondary, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(AlabasterBackground)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E))
            )
        }
    }
}

/**
 * Floating bottom-right AI Athena pill button anchored above the bottom bar on every tab
 * so clients can summon Athena Live Chat with one thumb tap at any time.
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
        color = EmeraldPrimary,
        shadowElevation = 8.dp,
        border = BorderStroke(1.2.dp, Color(0xFFE6CA8B).copy(alpha = 0.72f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(40.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_athena_avatar),
                    contentDescription = "Спросить Афину",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(1.5.dp, Color(0xFFE6CA8B), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(EmeraldPrimary)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF34D399))
                )
            }

            Text(
                text = "Афина",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = IvoryOnPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
