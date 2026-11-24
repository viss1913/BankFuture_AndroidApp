package com.example.ui.dashboard.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary

/**
 * Compact circular AI Athena avatar button displayed in the header of every screen
 * so clients can open Live Chat with Athena from anywhere in one tap.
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
