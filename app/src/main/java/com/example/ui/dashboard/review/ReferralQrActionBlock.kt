package com.example.ui.dashboard.review

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.ResolvedReferralLink
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

enum class LaunchStepStatus(val labelRu: String) {
    PENDING("Не начато"),
    LINK_SENT("Ссылка отправлена"),
    OPENED("Счёт открыт")
}

private val LaunchChampagne = Color(0xFFE5C478)
private val LaunchChampagneInk = Color(0xFF14110A)
private val LaunchEmerald = Color(0xFF34C78E)
private val LaunchCardInsetBg = Color(0xFF0E131B)
private val LaunchBorderSubtle = Color(0xFF283142)
private val LaunchTextPrimary = Color(0xFFF6F1E6)
private val LaunchTextSecondary = Color(0xFFA6B0BE)

/**
 * Conversion-ready referral action block for every product step on the "Запуск плана" screen:
 * 1. Primary CTA button (direct referral link opening)
 * 2. Two side-by-side agent/client tools: "QR-код клиенту" (live scannable QR) + "Отправить клиенту" (Share sheet)
 * 3. Status checklist toggle ("Не начато" -> "Ссылка отправлена" -> "Открыто ✓")
 */
@Composable
fun ReferralActionControlsBlock(
    referralLink: ResolvedReferralLink,
    primaryButtonLabel: String,
    primaryIcon: ImageVector,
    qrTitle: String,
    qrSubtitle: String,
    status: LaunchStepStatus,
    onOpenLink: () -> Unit,
    onShareToClient: () -> Unit,
    onToggleOpened: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    var qrExpanded by remember(referralLink.url) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Primary luminous Champagne CTA: open direct referral link
        Button(
            onClick = onOpenLink,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LaunchChampagne,
                contentColor = LaunchChampagneInk
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("${testTagPrefix}_open_link_btn")
        ) {
            Icon(
                imageVector = primaryIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = primaryButtonLabel,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }

        // 2. Agent-friendly dual tools: inline QR code for in-person meeting + Share to messenger for remote meeting
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { qrExpanded = !qrExpanded },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (qrExpanded) LaunchChampagne.copy(alpha = 0.75f) else LaunchBorderSubtle
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (qrExpanded) LaunchChampagne.copy(alpha = 0.14f) else LaunchCardInsetBg,
                    contentColor = if (qrExpanded) LaunchChampagne else LaunchTextPrimary
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_qr_toggle_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.QrCode2,
                    contentDescription = "Показать QR-код",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (qrExpanded) "Скрыть QR" else "QR клиенту",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }

            OutlinedButton(
                onClick = onShareToClient,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LaunchBorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = LaunchCardInsetBg,
                    contentColor = LaunchTextPrimary
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_share_link_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Send,
                    contentDescription = "Отправить ссылку клиенту",
                    tint = LaunchChampagne,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Отправить",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 3. Expandable scannable QR code card
        AnimatedVisibility(
            visible = qrExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            ReferralQrCodeCard(
                url = referralLink.url,
                title = qrTitle,
                subtitle = qrSubtitle,
                attributionBadge = referralLink.attributionBadge,
                testTag = "${testTagPrefix}_qr_card"
            )
        }

        // 4. Compact status + partner attribution row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = referralLink.attributionBadge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = LaunchTextSecondary,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )

            val isOpened = status == LaunchStepStatus.OPENED
            val statusColor = when (status) {
                LaunchStepStatus.OPENED -> LaunchEmerald
                LaunchStepStatus.LINK_SENT -> LaunchChampagne
                LaunchStepStatus.PENDING -> LaunchTextSecondary
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = statusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onToggleOpened)
                    .minimumInteractiveComponentSize()
                    .testTag("${testTagPrefix}_status_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isOpened) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = LaunchEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (isOpened) "Открыто ✓" else "${status.labelRu} • отметить",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        ),
                        color = statusColor
                    )
                }
            }
        }
    }
}

@Composable
fun ReferralQrCodeCard(
    url: String,
    title: String,
    subtitle: String,
    attributionBadge: String,
    testTag: String,
    qrSize: Dp = 188.dp,
    modifier: Modifier = Modifier
) {
    val matrix: BitMatrix? = remember(url) {
        runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 0, 0, hints)
        }.getOrNull()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LaunchCardInsetBg,
        border = BorderStroke(1.dp, LaunchChampagne.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                ),
                color = LaunchTextPrimary,
                textAlign = TextAlign.Center
            )

            // Crisp pure-white quiet-zone container for guaranteed instant smartphone camera scanning
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .padding(12.dp)
                        .size(qrSize),
                    contentAlignment = Alignment.Center
                ) {
                    if (matrix != null) {
                        Canvas(modifier = Modifier.size(qrSize)) {
                            val cols = matrix.width
                            val rows = matrix.height
                            if (cols > 0 && rows > 0) {
                                val cellW = size.width / cols
                                val cellH = size.height / rows
                                for (y in 0 until rows) {
                                    for (x in 0 until cols) {
                                        if (matrix[x, y]) {
                                            drawRect(
                                                color = Color(0xFF0A0D12),
                                                topLeft = Offset(x * cellW, y * cellH),
                                                size = Size(cellW + 0.4f, cellH + 0.4f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "QR недоступен",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black
                        )
                    }
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.5.sp
                ),
                color = LaunchTextSecondary,
                textAlign = TextAlign.Center
            )

            Text(
                text = attributionBadge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = LaunchChampagne,
                textAlign = TextAlign.Center
            )
        }
    }
}
