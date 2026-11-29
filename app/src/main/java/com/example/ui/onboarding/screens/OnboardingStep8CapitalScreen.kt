package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.components.AthenaScripts
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

@Composable
fun OnboardingStep8CapitalScreen(
    state: OnboardingFormState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit
) {
    val athenaMessage = remember(
        state.firstName,
        state.lastName,
        state.currentAgentProfile?.displayName,
        state.isVoluntaryLaunch
    ) {
        AthenaScripts.messageForStep(state)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Unified Athena Header Block (matching Steps 1-7)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("athena_step8_header_block"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Денежный капитал",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                color = EmeraldPrimary,
                modifier = Modifier.testTag("onboarding_step8_headline")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AthenaLeafSeal(size = 22.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "АФИНА",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassSecondary
                    )
                    Text(
                        text = "ФИНАНСОВЫЙ СОВЕТНИК",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp
                        ),
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }

            Text(
                text = athenaMessage,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = CharcoalOnBackground.copy(alpha = 0.82f)
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_capital_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Денежный капитал сейчас",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = CharcoalOnBackground
                )

                CapitalCategoryRow(
                    icon = Icons.Outlined.Payments,
                    title = "Кэш",
                    subtitle = "Наличные и карты",
                    value = state.capitalCashText,
                    onValueChange = { digits -> onUpdateForm { it.copy(capitalCashText = digits) } },
                    imeAction = ImeAction.Next,
                    testTag = "onboarding_capital_cash_input"
                )

                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                CapitalCategoryRow(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Вклады и депозиты",
                    subtitle = "Накопительные счета",
                    value = state.capitalDepositsText,
                    onValueChange = { digits -> onUpdateForm { it.copy(capitalDepositsText = digits) } },
                    imeAction = ImeAction.Next,
                    testTag = "onboarding_capital_deposits_input"
                )

                HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                CapitalCategoryRow(
                    icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    title = "Инвестиции",
                    subtitle = "Акции, облигации, ИИС, ПДС",
                    value = state.capitalInvestmentsText,
                    onValueChange = { digits -> onUpdateForm { it.copy(capitalInvestmentsText = digits) } },
                    imeAction = ImeAction.Done,
                    testTag = "onboarding_capital_investments_input"
                )

                // Unified real-time total footer (matching Step 4 Expenses)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MintSageContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("onboarding_capital_total_summary")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Итого капитал",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = CharcoalOnBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(state.monetaryCapitalTotal),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            ),
                            color = EmeraldPrimary,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                            modifier = Modifier.testTag("onboarding_capital_total_text")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapitalCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    testTag: String
) {
    val hasValue = (value.toLongOrNull() ?: 0L) > 0L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (hasValue) MintSageContainer else WarmStoneSurfaceVariant.copy(alpha = 0.7f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (hasValue) EmeraldPrimary else MutedSageOnSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = CharcoalOnBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = MutedSageOnSurfaceVariant
            )
        }

        EditorialCompactAmountField(
            value = value,
            onValueChange = onValueChange,
            imeAction = imeAction,
            testTag = testTag
        )
    }
}
