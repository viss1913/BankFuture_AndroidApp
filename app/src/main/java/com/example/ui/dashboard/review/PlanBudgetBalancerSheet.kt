package com.example.ui.dashboard.review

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.TerracottaError
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanBudgetBalancerSheet(
    state: BudgetBalancerUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onApplyScenario: (BudgetBalancerScenario) -> Unit
) {
    if (!state.isOpen) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val assessment = state.assessment
    val isDeficit = assessment?.mode == BudgetBalanceMode.DEFICIT

    ModalBottomSheet(
        onDismissRequest = { if (!state.isApplying) onDismiss() },
        sheetState = sheetState,
        containerColor = AlabasterBackground,
        contentColor = CharcoalOnBackground,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("budget_balancer_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isDeficit) "БАЛАНСИРОВКА ПЛАНА" else "УСИЛЕНИЕ ПЛАНА",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrassSecondary
                    )
                    Text(
                        text = if (isDeficit) {
                            "Подгоним план под ваш бюджет"
                        } else {
                            "Куда направить свободный остаток"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 26.sp
                        ),
                        color = EmeraldPrimary
                    )
                }
                IconButton(
                    onClick = { if (!state.isApplying) onDismiss() },
                    enabled = !state.isApplying,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("balancer_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Закрыть",
                        tint = MutedSageOnSurfaceVariant
                    )
                }
            }

            if (assessment != null) {
                val targetNote = if (isDeficit) {
                    "Ориентир расчёта: уложить суммарный платёж в ${OnboardingFormatters.formatRub(assessment.freeBeforePlan)}/мес без дефицита."
                } else {
                    "Ориентир расчёта: задействовать до 80% свободного остатка (${OnboardingFormatters.formatRub(assessment.targetTotalMonthly)}/мес), сохранив 20% запаса на жизнь."
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ParchmentGoldContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = targetNote,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = CharcoalOnBackground
                        )
                        if (assessment.hasLifeGoalsExcluded) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = BrassSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Полис НСЖ (${OnboardingFormatters.formatRub(assessment.excludedLifeMonthly)}/мес) не меняем и уже учли в итоге.",
                                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                    color = MutedSageOnSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Content body: Loading / Error / Empty / Exact Server Scenarios
            when {
                state.isLoading -> {
                    BalancerLoadingCard()
                }
                !state.errorMessage.isNullOrBlank() && state.scenarios.isEmpty() -> {
                    BalancerErrorCard(
                        message = state.errorMessage,
                        onRetry = onRetry
                    )
                }
                state.scenarios.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PureCardSurface,
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = BrassSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Не удалось подобрать автоматический вариант",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CharcoalOnBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Похоже, текущие цели уже на пределе гибкости по срокам и суммам. Можно вручную настроить параметры отдельных целей в дашборде.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = MutedSageOnSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("balancer_empty_close_btn")
                            ) {
                                Text("Понятно")
                            }
                        }
                    }
                }
                else -> {
                    if (!state.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TerracottaError.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = TerracottaError,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    state.scenarios.forEach { scenario ->
                        BalancerScenarioCard(
                            scenario = scenario,
                            isDeficitMode = isDeficit,
                            isApplyingThis = state.isApplying && state.applyingScenarioId == scenario.id,
                            anyApplying = state.isApplying,
                            onApply = { onApplyScenario(scenario) }
                        )
                    }

                    Text(
                        text = "Все цифры рассчитаны на сервере без изменения сохранённого плана. План обновится только после нажатия «Применить».",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = MutedSageOnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BalancerLoadingCard() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("balancer_loading_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = EmeraldPrimary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Считаем точные варианты на сервере…",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Проверяем реальные параметры доходности, инфляции и налоговых вычетов без приблизительных оценок",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MutedSageOnSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BalancerErrorCard(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFFF6F3),
        border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("balancer_error_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = TerracottaError,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "Не удалось получить точный расчёт",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TerracottaError,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = CharcoalOnBackground,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("balancer_retry_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Повторить расчёт")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BalancerScenarioCard(
    scenario: BudgetBalancerScenario,
    isDeficitMode: Boolean,
    isApplyingThis: Boolean,
    anyApplying: Boolean,
    onApply: () -> Unit
) {
    val borderColor = if (scenario.recommended) {
        EmeraldPrimary.copy(alpha = 0.65f)
    } else {
        SubtleHairlineOutline
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(if (scenario.recommended) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (scenario.recommended) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("balancer_scenario_card_${scenario.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title + Recommended Badge
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 22.sp
                    ),
                    color = CharcoalOnBackground,
                    modifier = Modifier.padding(end = 8.dp)
                )
                if (scenario.recommended) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MintSageContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Рекомендуем",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text(
                text = scenario.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MutedSageOnSurfaceVariant
            )

            // Exact server Before -> After summary block
            val deltaRub = scenario.monthlyDelta
            val deltaPrefix = if (deltaRub < 0.0) "−" else "+"
            val deltaBadgeBg = if (isDeficitMode) {
                MintSageContainer
            } else {
                ParchmentGoldContainer
            }
            val deltaBadgeFg = if (isDeficitMode) EmeraldPrimary else Color(0xFF7A5A1A)
            val afterBalanceColor = if (scenario.afterBalance >= -500.0) EmeraldPrimary else TerracottaError

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmStoneSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Платёж по плану",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSageOnSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = deltaBadgeBg
                        ) {
                            Text(
                                text = "$deltaPrefix${OnboardingFormatters.formatRub(abs(deltaRub))}/мес",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = deltaBadgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "${OnboardingFormatters.formatRub(scenario.beforeTotalMonthly)} → ${OnboardingFormatters.formatRub(scenario.afterTotalMonthly)} / мес",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 21.sp
                        ),
                        color = CharcoalOnBackground
                    )

                    HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (scenario.afterBalance >= -500.0) {
                                "Свободно на жизнь"
                            } else {
                                "Остаток дефицита"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSageOnSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        val beforeSign = if (scenario.beforeBalance < -1.0) "−" else "+"
                        val afterSign = if (scenario.afterBalance < -1.0) "−" else "+"
                        Text(
                            text = "$beforeSign${OnboardingFormatters.formatRub(abs(scenario.beforeBalance))} → $afterSign${OnboardingFormatters.formatRub(abs(scenario.afterBalance))}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = afterBalanceColor,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                    }

                    Text(
                        text = "Нагрузка на свободный остаток: ${scenario.afterLoadPct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }

            // Per-goal exact changes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ЧТО ИЗМЕНИТСЯ ПО ЦЕЛЯМ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary
                )

                scenario.diffs.forEachIndexed { idx, diff ->
                    if (idx > 0) {
                        HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.55f))
                    }
                    GoalDiffRow(diff = diff)
                }
            }

            // Apply CTA
            if (scenario.recommended) {
                Button(
                    onClick = onApply,
                    enabled = !anyApplying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = IvoryOnPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("balancer_apply_${scenario.id}")
                ) {
                    if (isApplyingThis) {
                        CircularProgressIndicator(
                            color = IvoryOnPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Применяем и пересчитываем…",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Применить этот вариант",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onApply,
                    enabled = !anyApplying,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("balancer_apply_${scenario.id}")
                ) {
                    if (isApplyingThis) {
                        CircularProgressIndicator(
                            color = EmeraldPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Применяем и пересчитываем…",
                            color = EmeraldPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Применить этот вариант",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalDiffRow(diff: GoalAdjustmentDiff) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = diff.goalName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = CharcoalOnBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
            if (diff.isNewGoal) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MintSageContainer
                ) {
                    Text(
                        text = "Новая цель",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        val changeLines = buildList {
            if (diff.isNewGoal) {
                add("Срок: ${termLabelRu(diff.afterTermMonths)} • пополнение +${OnboardingFormatters.formatRub(diff.afterMonthly)}/мес")
                if (diff.afterProjectedCapital > 0.0) {
                    add("Накопится резерв: ${OnboardingFormatters.formatRub(diff.afterProjectedCapital)}")
                }
            } else {
                if (diff.termChanged) {
                    add("Срок: ${termLabelRu(diff.beforeTermMonths)} → ${termLabelRu(diff.afterTermMonths)}")
                }
                if (diff.targetChanged && diff.beforeTargetAmount != null && diff.afterTargetAmount != null) {
                    val label = when {
                        diff.isIncomeGoal -> "Желаемый доход: ${OnboardingFormatters.formatRub(diff.beforeTargetAmount)} → ${OnboardingFormatters.formatRub(diff.afterTargetAmount)}/мес"
                        diff.isInvestmentGrowthGoal -> "Пополнение: ${OnboardingFormatters.formatRub(diff.beforeTargetAmount)} → ${OnboardingFormatters.formatRub(diff.afterTargetAmount)}/мес"
                        else -> "Стоимость цели: ${OnboardingFormatters.formatRub(diff.beforeTargetAmount)} → ${OnboardingFormatters.formatRub(diff.afterTargetAmount)}"
                    }
                    add(label)
                }
                if (abs(diff.monthlyDelta) >= 100.0 && !diff.isInvestmentGrowthGoal) {
                    add("Платёж: ${OnboardingFormatters.formatRub(diff.beforeMonthly)} → ${OnboardingFormatters.formatRub(diff.afterMonthly)}/мес")
                }
            }
        }

        changeLines.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = MutedSageOnSurfaceVariant
            )
        }
    }
}
