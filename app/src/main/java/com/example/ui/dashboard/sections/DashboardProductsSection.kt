package com.example.ui.dashboard.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuthMeResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PartnerReferralLinkBuilder
import com.example.ui.dashboard.review.PartnerProductOffer
import com.example.ui.dashboard.review.PartnerProvider
import com.example.ui.dashboard.review.ReviewWizardCalculator
import com.example.ui.dashboard.review.ReviewWizardState
import com.example.ui.theme.ObsidianPalette
import com.example.util.OnboardingFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardProductsSection(
    dashboard: ClientDashboardData,
    wizardState: ReviewWizardState,
    agentProfile: AuthMeResponse? = null,
    onToggleProduct: (PartnerProductOffer) -> Unit,
    onOpenCheckout: (PartnerProductOffer) -> Unit,
    onOpenReviewWizard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val offers = remember(dashboard, wizardState.draftsByStep) {
        ReviewWizardCalculator.buildPartnerOffers(dashboard, wizardState.draftsByStep)
    }
    val selectedCount = offers.count { it.id in wizardState.selectedProductIds }
    val partnerAgentId = remember(agentProfile) {
        PartnerReferralLinkBuilder.resolvePartnerAgentId(agentProfile)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_products_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header summary card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianPalette.CardSurfaceElevated,
            border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBag,
                            contentDescription = null,
                            tint = ObsidianPalette.Gold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Продукты плана",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.TextPrimary,
                            maxLines = 2
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianPalette.GoldSoft,
                        border = BorderStroke(0.8.dp, ObsidianPalette.BorderGold)
                    ) {
                        Text(
                            text = "Выбрано: $selectedCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ObsidianPalette.Gold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "Продукты партнёров под инструменты вашего портфеля. Все ссылки содержат реферальную привязку.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = ObsidianPalette.TextSecondary
                )
                if (!partnerAgentId.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianPalette.EmeraldSoft,
                        border = BorderStroke(0.8.dp, ObsidianPalette.BorderEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("products_referral_attribution_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = ObsidianPalette.Emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Реферальная привязка активна • ID $partnerAgentId",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = ObsidianPalette.TextPrimary
                            )
                        }
                    }
                }
                if (wizardState.activePyramidSteps.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onOpenReviewWizard,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ObsidianPalette.Gold
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("products_relaunch_wizard_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = ObsidianPalette.Gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Открыть пошаговый запуск с Афиной",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Offers
        offers.forEach { offer ->
            val isSelected = offer.id in wizardState.selectedProductIds
            val isSubmitted = offer.id in wizardState.submittedCheckoutIds
            val icon = when (offer.provider) {
                PartnerProvider.SBER_LIFE -> Icons.Outlined.Shield
                PartnerProvider.DEPOSIT -> Icons.Outlined.AccountBalance
                else -> Icons.Outlined.TrendingUp
            }
            val amountLabel = if (offer.isMonthlyAmount) {
                "${OnboardingFormatters.formatRub(offer.amount)}/мес"
            } else {
                OnboardingFormatters.formatRub(offer.amount)
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isSelected) ObsidianPalette.CardSurfaceElevated else ObsidianPalette.CardSurface,
                border = BorderStroke(
                    width = if (isSelected) 1.3.dp else 1.dp,
                    color = if (isSelected) ObsidianPalette.BorderGoldStrong else ObsidianPalette.BorderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_product_card_${offer.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) ObsidianPalette.GoldSoft else ObsidianPalette.InsetSurface,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isSelected) ObsidianPalette.BorderGold else ObsidianPalette.BorderSubtle
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) ObsidianPalette.Gold else ObsidianPalette.TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = offer.provider.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.7.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = ObsidianPalette.Gold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = offer.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ObsidianPalette.TextPrimary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ObsidianPalette.GoldSoft,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                text = offer.highlightBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.Gold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = offer.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = ObsidianPalette.TextSecondary
                    )

                    offer.secondaryBenefit?.let { benefit ->
                        Text(
                            text = benefit,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = ObsidianPalette.Emerald
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onToggleProduct(offer) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ObsidianPalette.Gold,
                                    uncheckedColor = ObsidianPalette.TextMuted,
                                    checkmarkColor = ObsidianPalette.GoldInk
                                )
                            )
                            Column {
                                Text(
                                    text = "Сумма по плану",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianPalette.TextMuted
                                )
                                Text(
                                    text = amountLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ObsidianPalette.TextPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = { onOpenCheckout(offer) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSubmitted) ObsidianPalette.EmeraldSoft else ObsidianPalette.Gold,
                                contentColor = if (isSubmitted) ObsidianPalette.Emerald else ObsidianPalette.GoldInk
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_product_checkout_${offer.id}")
                        ) {
                            if (isSubmitted) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Открыто ✓", maxLines = 1, softWrap = false)
                            } else {
                                Text("${offer.ctaLabel} →", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
