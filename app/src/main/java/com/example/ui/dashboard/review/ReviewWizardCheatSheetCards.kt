package com.example.ui.dashboard.review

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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Repeat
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.util.OnboardingFormatters
import java.util.Locale

private data class GoalMoneyLine(
    val title: String,
    val typeSubtitle: String?,
    val amount: Double
)

private data class AssetAllocationLine(
    val name: String,
    val amount: Double,
    val sharePercent: Double?,
    val yieldPercent: Double?
)

/**
 * Concise 4-block «Коротко» summary shown on the Final Cheat-Sheet screen:
 * 1. Первоначальный капитал распределяем вот так
 * 2. Пополнение
 * 3. Портфель первоначального капитала
 * 4. Портфель пополнения на ближайший месяц
 */
@Composable
fun WizardSummaryCheatSheetCards(
    calculation: CalculationResponse?,
    modifier: Modifier = Modifier
) {
    val summary = calculation?.summary
    val goals = calculation?.goals.orEmpty()

    val initialGoalLines = remember(goals) {
        goals.mapNotNull { goal ->
            val amt = PortfolioAnalytics.effectiveInitialCapital(goal)
            if (amt <= 0.0) return@mapNotNull null
            buildGoalMoneyLine(goal, amt)
        }.sortedByDescending { it.amount }
    }

    val monthlyGoalLines = remember(goals) {
        goals.mapNotNull { goal ->
            val amt = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
            if (amt <= 0.0) return@mapNotNull null
            buildGoalMoneyLine(goal, amt)
        }.sortedByDescending { it.amount }
    }

    val initialPortfolioLines = remember(summary, goals) {
        val totalInit = summary?.consolidatedPortfolio?.totalInitialCapital
            ?: goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
        val raw = PortfolioAnalytics.buildConsolidatedInitialAllocation(summary, goals)
        mapInstrumentLines(raw, totalAmount = totalInit)
    }

    val monthlyPortfolioLines = remember(summary, goals) {
        val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
            ?: goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val raw = PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary, goals)
        mapInstrumentLines(raw, totalAmount = totalMonthly)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_final_cheatsheet_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "КОРОТКО ПО ВАШЕМУ ПЛАНУ",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.Bold
            ),
            color = androidx.compose.ui.graphics.Color(0xFFE5C478),
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // 1. Первоначальный капитал по целям
        CheatSheetCardContainer(
            icon = Icons.Outlined.AccountBalanceWallet,
            title = "Первоначальный капитал распределяем вот так",
            emptyText = "Стартовый капитал не требуется — план запускается с ежемесячных пополнений.",
            isEmpty = initialGoalLines.isEmpty(),
            testTag = "cheatsheet_initial_goals_card"
        ) {
            initialGoalLines.forEachIndexed { idx, line ->
                if (idx > 0) {
                    HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.65f))
                }
                CheatSheetSimpleRow(
                    title = line.title,
                    subtitle = line.typeSubtitle,
                    value = OnboardingFormatters.formatRub(line.amount),
                    badge = null
                )
            }
            if (initialGoalLines.size > 1) {
                HorizontalDivider(color = EmeraldPrimary.copy(alpha = 0.22f))
                CheatSheetTotalRow(
                    label = "Итого на старте",
                    value = OnboardingFormatters.formatRub(initialGoalLines.sumOf { it.amount })
                )
            }
        }

        // 2. Пополнение по целям
        CheatSheetCardContainer(
            icon = Icons.Outlined.Repeat,
            title = "Пополнение",
            emptyText = "Ежемесячные пополнения по целям не требуются.",
            isEmpty = monthlyGoalLines.isEmpty(),
            testTag = "cheatsheet_monthly_goals_card"
        ) {
            monthlyGoalLines.forEachIndexed { idx, line ->
                if (idx > 0) {
                    HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.65f))
                }
                CheatSheetSimpleRow(
                    title = line.title,
                    subtitle = line.typeSubtitle,
                    value = "${OnboardingFormatters.formatRub(line.amount)}/мес",
                    badge = null
                )
            }
            if (monthlyGoalLines.size > 1) {
                HorizontalDivider(color = EmeraldPrimary.copy(alpha = 0.22f))
                CheatSheetTotalRow(
                    label = "Итого в месяц",
                    value = "${OnboardingFormatters.formatRub(monthlyGoalLines.sumOf { it.amount })}/мес"
                )
            }
        }

        // 3. Портфель первоначального капитала
        CheatSheetCardContainer(
            icon = Icons.Outlined.PieChart,
            title = "Портфель первоначального капитала",
            emptyText = "Стартовый портфель формируется, как только вы добавите первоначальный капитал.",
            isEmpty = initialPortfolioLines.isEmpty(),
            testTag = "cheatsheet_initial_portfolio_card"
        ) {
            val initialSlices = remember(initialPortfolioLines) {
                initialPortfolioLines.map { line ->
                    PortfolioSliceItem(
                        name = line.name,
                        sharePercent = line.sharePercent ?: 0.0,
                        amountRub = line.amount.takeIf { it > 0.0 },
                        amountSuffix = "",
                        yieldPercent = line.yieldPercent
                    )
                }
            }
            val totalInitSum = initialPortfolioLines.sumOf { it.amount }
            PortfolioCompositionDiagramBlock(
                slices = initialSlices,
                sectionLabel = "РАСПРЕДЕЛЕНИЕ СТАРТОВОГО КАПИТАЛА",
                centerValue = if (totalInitSum > 0.0) {
                    OnboardingFormatters.formatRub(totalInitSum)
                } else {
                    "${initialSlices.size}"
                },
                centerCaption = if (totalInitSum > 0.0) "на старте" else "активов",
                testTagPrefix = "cheatsheet_initial_portfolio"
            )
        }

        // 4. Портфель пополнения на ближайший месяц
        CheatSheetCardContainer(
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            title = "Портфель пополнения на ближайший месяц",
            emptyText = "В ближайшем месяце регулярных покупок активов не требуется.",
            isEmpty = monthlyPortfolioLines.isEmpty(),
            testTag = "cheatsheet_monthly_portfolio_card"
        ) {
            val monthlySlices = remember(monthlyPortfolioLines) {
                monthlyPortfolioLines.map { line ->
                    PortfolioSliceItem(
                        name = line.name,
                        sharePercent = line.sharePercent ?: 0.0,
                        amountRub = line.amount.takeIf { it > 0.0 },
                        amountSuffix = "/мес",
                        yieldPercent = line.yieldPercent
                    )
                }
            }
            val totalMonthlySum = monthlyPortfolioLines.sumOf { it.amount }
            PortfolioCompositionDiagramBlock(
                slices = monthlySlices,
                sectionLabel = "ЕЖЕМЕСЯЧНЫЕ ПОКУПКИ ПО ПОРТФЕЛЮ",
                centerValue = if (totalMonthlySum > 0.0) {
                    OnboardingFormatters.formatRub(totalMonthlySum)
                } else {
                    "${monthlySlices.size}"
                },
                centerCaption = if (totalMonthlySum > 0.0) "в месяц" else "активов",
                testTagPrefix = "cheatsheet_monthly_portfolio"
            )
        }
    }
}

@Composable
private fun CheatSheetCardContainer(
    icon: ImageVector,
    title: String,
    emptyText: String,
    isEmpty: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MintSageContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp
                    ),
                    color = CharcoalOnBackground,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isEmpty) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MutedSageOnSurfaceVariant
                )
            } else {
                content()
            }
        }
    }
}

@Composable
private fun CheatSheetSimpleRow(
    title: String,
    subtitle: String?,
    value: String,
    badge: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                ),
                color = CharcoalOnBackground,
                maxLines = 4
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                    color = MutedSageOnSurfaceVariant,
                    maxLines = 2
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = EmeraldPrimary,
                maxLines = 1,
                softWrap = false
            )
            if (!badge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = EmeraldPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CheatSheetTotalRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MutedSageOnSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = EmeraldPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun buildGoalMoneyLine(goal: CalculatedGoalResultDto, amount: Double): GoalMoneyLine {
    val typeLabel = PortfolioAnalytics.goalTypeLabelRu(goal.goalType, goal.goalTypeId)
    val cleanName = goal.goalName?.trim()?.takeIf { it.isNotBlank() } ?: typeLabel
    val showTypeSubtitle = !cleanName.equals(typeLabel, ignoreCase = true)
    return GoalMoneyLine(
        title = cleanName,
        typeSubtitle = if (showTypeSubtitle) typeLabel else null,
        amount = amount
    )
}

private fun mapInstrumentLines(
    raw: List<PortfolioInstrumentLine>,
    totalAmount: Double
): List<AssetAllocationLine> {
    if (raw.isEmpty()) return emptyList()
    return raw.mapNotNull { inst ->
        val title = PortfolioAnalytics.sanitizeStrategyText(inst.name)?.takeIf { it.isNotBlank() }
            ?: PortfolioAnalytics.sanitizeStrategyText(inst.productType)?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val share = inst.share?.takeIf { it > 0.0 }
        val amt = inst.amount?.takeIf { it > 0.0 }
            ?: if (totalAmount > 0.0 && share != null) totalAmount * share / 100.0 else 0.0
        if (amt <= 0.0 && (share == null || share <= 0.0)) return@mapNotNull null
        AssetAllocationLine(
            name = title,
            amount = amt,
            sharePercent = share,
            yieldPercent = inst.yield?.takeIf { it > 0.0 }
        )
    }.sortedByDescending { it.amount.takeIf { a -> a > 0.0 } ?: (it.sharePercent ?: 0.0) }
}

private fun formatPercent(value: Double): String {
    val formatted = if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value).replace('.', ',')
    }
    return "$formatted%"
}
