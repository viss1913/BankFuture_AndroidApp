package com.example.ui.dashboard.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuthMeResponse
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.PartnerReferralLinkBuilder
import com.example.ui.dashboard.review.PartnerProductOffer
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

data class PartnerCheckoutDispatchState(
    val isSendingEmail: Boolean = false,
    val sentEmailMessage: String? = null,
    val serverTrackedUrl: String? = null,
    val promoBonusUrl: String? = null,
    val promoTransferUrl: String? = null,
    val errorMessage: String? = null
)

@Composable
fun ReferralPartnerCheckoutDialog(
    offer: PartnerProductOffer,
    agentProfile: AuthMeResponse?,
    clientEmail: String?,
    canSendPartnerEmail: Boolean,
    isAlreadySubmitted: Boolean,
    dispatchState: PartnerCheckoutDispatchState,
    onOpenReferralConfirmed: () -> Unit,
    onSendPartnerEmail: (PartnerProductOffer) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedLink by remember(offer.id, dispatchState.serverTrackedUrl) { mutableStateOf(false) }

    val resolvedLink = remember(offer, agentProfile, dispatchState.serverTrackedUrl) {
        PartnerReferralLinkBuilder.buildOfferReferralLink(
            offer = offer,
            profile = agentProfile,
            serverOverrideUrl = dispatchState.serverTrackedUrl
        )
    }
    val amountText = if (offer.isMonthlyAmount) {
        "${OnboardingFormatters.formatRub(offer.amount)} в месяц"
    } else {
        OnboardingFormatters.formatRub(offer.amount)
    }

    AlertDialog(
        onDismissRequest = { if (!dispatchState.isSendingEmail) onDismiss() },
        containerColor = PureCardSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = offer.provider.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary
                )
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = offer.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CharcoalOnBackground
                )

                // Plan amount summary
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Сумма по плану: $amountText",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Ориентир: ${offer.highlightBadge}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalOnBackground
                        )
                        offer.secondaryBenefit?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                    }
                }

                // Referral link card with attribution badge
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (resolvedLink.hasReferralAttribution) {
                        MintSageContainer.copy(alpha = 0.55f)
                    } else {
                        ParchmentGoldContainer.copy(alpha = 0.50f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (resolvedLink.hasReferralAttribution) EmeraldPrimary.copy(alpha = 0.30f)
                        else BrassSecondary.copy(alpha = 0.40f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_referral_link_box")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = resolvedLink.attributionBadge,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldPrimary
                            )
                        }
                        Text(
                            text = resolvedLink.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSageOnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(resolvedLink.url))
                                    copiedLink = true
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("checkout_copy_referral_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (copiedLink) "Скопировано" else "Копировать",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(resolvedLink.url))
                                        context.startActivity(intent)
                                    }
                                    onOpenReferralConfirmed()
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = IvoryOnPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("checkout_open_referral_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Открыть", maxLines = 1)
                            }
                        }
                    }
                }

                // Real backend partner email dispatch (Finam / Sber Life) with server-side UTM tracking
                if (canSendPartnerEmail && resolvedLink.supportsServerEmailDispatch) {
                    val hasEmail = !clientEmail.isNullOrBlank()
                    OutlinedButton(
                        onClick = { onSendPartnerEmail(offer) },
                        enabled = !dispatchState.isSendingEmail && hasEmail,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("checkout_send_partner_email_btn")
                    ) {
                        if (dispatchState.isSendingEmail) {
                            CircularProgressIndicator(
                                color = EmeraldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Отправляем письмо с реф. ссылкой...")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasEmail) {
                                    "Отправить ссылку на $clientEmail"
                                } else {
                                    "У клиента не указан email"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                dispatchState.sentEmailMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MintSageContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary
                                )
                            }
                            val bonusUrl = dispatchState.promoBonusUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
                            val transferUrl = dispatchState.promoTransferUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
                            if (bonusUrl != null || transferUrl != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    bonusUrl?.let { url ->
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                        ) {
                                            Text("Бонус Финам", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    transferUrl?.let { url ->
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                        ) {
                                            Text("Перевод активов", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                InlineFeedbackBanner(message = dispatchState.errorMessage)

                if (isAlreadySubmitted && dispatchState.sentEmailMessage == null) {
                    Text(
                        text = "Переход по реферальной ссылке зафиксирован в плане.",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !dispatchState.isSendingEmail,
                modifier = Modifier.testTag("checkout_close_btn")
            ) {
                Text("Готово")
            }
        }
    )
}
