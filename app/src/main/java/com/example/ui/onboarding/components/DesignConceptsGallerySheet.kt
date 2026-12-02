package com.example.ui.onboarding.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.QuestionnaireStyleTokens
import com.example.ui.theme.QuestionnaireVisualStyle
import kotlinx.coroutines.launch

/**
 * Compact header pill button to open the 4-concept visual gallery from any primary screen.
 */
@Composable
fun DesignConceptsEntryPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ParchmentGoldContainer.copy(alpha = 0.85f),
    contentColor: Color = EmeraldPrimary,
    borderColor: Color = BrassSecondary.copy(alpha = 0.45f),
    testTag: String = "open_design_concepts_btn"
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = stringResource(R.string.design_gallery_cd),
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = stringResource(R.string.design_gallery_pill_label),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Full-screen interactive gallery showing all 4 generated UI concept mockups in high resolution,
 * allowing the user to swipe, inspect fullscreen, and apply any style live to the questionnaire.
 */
@Composable
fun DesignConceptsGalleryOverlay(
    currentStyle: QuestionnaireVisualStyle,
    showOpenQuestionnaireAction: Boolean,
    onApplyStyle: (QuestionnaireVisualStyle, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val styles = remember { QuestionnaireVisualStyle.entries }
    val initialPage = remember(currentStyle) {
        styles.indexOf(currentStyle).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { styles.size })
    val scope = rememberCoroutineScope()
    var isFullScreenImage by remember { mutableStateOf(false) }

    val focusedStyle = styles[pagerState.currentPage]
    val focusedTokens = remember(focusedStyle) { QuestionnaireStyleTokens.forStyle(focusedStyle) }

    val ambientGlow by animateColorAsState(
        targetValue = focusedTokens.stageAuroraPrimary.copy(alpha = 0.24f),
        animationSpec = tween(durationMillis = 420),
        label = "gallery_ambient_glow"
    )
    val accentBorder by animateColorAsState(
        targetValue = focusedTokens.primaryAccent.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = 360),
        label = "gallery_accent_border"
    )

    BackHandler(enabled = true) {
        if (isFullScreenImage) {
            isFullScreenImage = false
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF07090D),
                        Color(0xFF0C1017),
                        Color(0xFF07090D)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Consume background taps
            }
            .testTag("design_concepts_gallery_overlay")
    ) {
        // Subtle ambient color halo behind the showcased mockup
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ambientGlow, Color.Transparent),
                        radius = 860f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.design_gallery_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        ),
                        color = Color(0xFFF6F2EA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Вариант ${pagerState.currentPage + 1} из ${styles.size} • свайп влево/вправо",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp
                        ),
                        color = Color(0xFF9EA6B3)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("design_gallery_close_btn")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x26FFFFFF),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = Color(0xFFF6F2EA),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 4 concept selector pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                styles.forEachIndexed { index, style ->
                    val isSelected = pagerState.currentPage == index
                    val styleTokens = remember(style) { QuestionnaireStyleTokens.forStyle(style) }
                    Surface(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) Color(0x2EFFFFFF) else Color(0x12FFFFFF),
                        border = BorderStroke(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) styleTokens.primaryAccent else Color(0x24FFFFFF)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("design_gallery_tab_${style.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // Mini palette swatch dots
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                styleTokens.swatchColors.forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                }
                            }
                            Text(
                                text = "${index + 1}. ${style.shortTabLabel}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp
                                ),
                                color = if (isSelected) Color.White else Color(0xFFC2C8D4),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // High-resolution swipeable concept mockup pager
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 24.dp),
                pageSpacing = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIndex ->
                val style = styles[pageIndex]
                val styleTokens = remember(style) { QuestionnaireStyleTokens.forStyle(style) }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = { isFullScreenImage = true },
                        shape = RoundedCornerShape(26.dp),
                        color = Color(0xFF0E1218),
                        border = BorderStroke(1.2.dp, styleTokens.primaryAccent.copy(alpha = 0.45f)),
                        shadowElevation = 14.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("design_gallery_mockup_${style.id}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = style.conceptDrawableRes),
                                contentDescription = style.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF0C1016))
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0x88080B10),
                                border = BorderStroke(1.dp, Color(0x38FFFFFF)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Fullscreen,
                                        contentDescription = stringResource(R.string.design_gallery_zoom_hint),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom details & live apply dock
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, accentBorder.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = focusedStyle.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = Color(0xFFF7F4EC),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (focusedStyle == currentStyle) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = focusedTokens.primaryAccent.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, focusedTokens.primaryAccent.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFFF7F4EC),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.design_gallery_applied_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp
                                        ),
                                        color = Color(0xFFF7F4EC)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = focusedStyle.athenaDescription,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = Color(0xFFC7CDD8),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Button(
                        onClick = { onApplyStyle(focusedStyle, showOpenQuestionnaireAction) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = focusedTokens.ctaContainer,
                            contentColor = focusedTokens.ctaContent
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("design_gallery_apply_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (showOpenQuestionnaireAction) {
                                stringResource(R.string.design_gallery_apply_and_open)
                            } else {
                                stringResource(R.string.design_gallery_apply)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }

        // Pure fullscreen image inspection mode when user taps a concept mockup
        AnimatedVisibility(
            visible = isFullScreenImage,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040507))
                    .clickable { isFullScreenImage = false }
                    .testTag("design_gallery_fullscreen_view")
            ) {
                Image(
                    painter = painterResource(id = focusedStyle.conceptDrawableRes),
                    contentDescription = focusedStyle.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(8.dp)
                )
                IconButton(
                    onClick = { isFullScreenImage = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("design_gallery_fullscreen_close_btn")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xAA0A0D12),
                        border = BorderStroke(1.dp, Color(0x4DFFFFFF)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
