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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.onboarding.OnboardingFormState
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
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Денежный капитал сейчас",
                style = MaterialTheme.typography.titleMedium,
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

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmStoneSurfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, SubtleHairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Итого капитал",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = MutedSageOnSurfaceVariant
                    )
                    Text(
                        text = OnboardingFormatters.formatRub(state.monetaryCapitalTotal),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldPrimary,
                        modifier = Modifier.testTag("onboarding_capital_total_text")
                    )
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
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    if (hasValue) MintSageContainer else WarmStoneSurfaceVariant.copy(alpha = 0.65f)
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
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = CharcoalOnBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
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
