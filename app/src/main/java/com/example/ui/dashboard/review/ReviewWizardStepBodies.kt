package com.example.ui.dashboard.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClientDashboardData
import com.example.ui.onboarding.components.AthenaLeafSeal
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
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun AthenaStepSpeechCard(
    tag: String,
    title: String,
    message: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AthenaLeafSeal(size = 24.dp)
                Text(
                    text = "АФИНА • $tag",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = CharcoalOnBackground.copy(alpha = 0.88f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReserveReviewStepBody(
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    selectedProductIds: Set<String>,
    offers: List<PartnerProductOffer>,
    onUpdateDraft: (GoalTuningDraft) -> Unit,
    onSelectReserveChoice: (ReserveInstrumentChoice) -> Unit
) {
    val coverageMonths = ReviewWizardCalculator.reserveCoverageMonths(dashboard, draft.initialCapital)
    val coveragePhrase = coverageMonths?.let {
        val rounded = (it * 10.0).roundToInt() / 10.0
        "Сейчас подушка покрывает примерно ${String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')} мес. обязательных расходов семьи."
    } ?: "Ликвидный резерв защищает инвестиционный портфель от досрочной продажи активов в просадке."

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 1 • БАЗА",
            title = "Ликвидный финансовый резерв",
            message = "Начинаем с фундамента. Деньги подушки должны работать под высокий процент, но оставаться доступными за 1 день. $coveragePhrase"
        )

        // Live Forecast KPI Strip
        LiveForecastBanner(
            leftLabel = "Прогноз к концу срока",
            leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
            rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
            subtitle = "Стартовая сумма ${OnboardingFormatters.formatRub(draft.initialCapital)} на ${termLabelRu(draft.termMonths)}"
        )

        // Sliders card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val maxInit = maxOf(1_500_000.0, draft.originalInitialCapital * 2.5, draft.initialCapital * 1.2)
                    .coerceAtMost(10_000_000.0)
                SliderMetricBlock(
                    label = "Стартовая сумма резерва",
                    valueText = OnboardingFormatters.formatRub(draft.initialCapital),
                    value = draft.initialCapital.toFloat().coerceIn(50_000f, maxInit.toFloat()),
                    valueRange = 50_000f..maxInit.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 10_000f).roundToLong() * 10_000L).toDouble()
                        onUpdateDraft(draft.copy(initialCapital = snapped, modified = true))
                    },
                    testTag = "wizard_reserve_amount_slider"
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Срок размещения",
                        style = MaterialTheme.typography.labelLarge,
                        color = CharcoalOnBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(6 to "6 мес", 12 to "1 год", 24 to "2 года").forEach { (months, label) ->
                            val selected = draft.termMonths == months
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateDraft(draft.copy(termMonths = months, modified = true))
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = IvoryOnPrimary
                                ),
                                modifier = Modifier.testTag("wizard_reserve_term_$months")
                            )
                        }
                    }
                }
            }
        }

        // Product selection radio cards
        Text(
            text = "Инструмент размещения резерва",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary
        )

        offers.filter { it.step == ReviewWizardStep.RESERVE }.forEach { offer ->
            val choice = if (offer.id == ReviewWizardCalculator.PRODUCT_RESERVE_DEPOSIT) {
                ReserveInstrumentChoice.DEPOSIT
            } else {
                ReserveInstrumentChoice.MONEY_MARKET_FINAM
            }
            val isSelected = draft.reserveChoice == choice || offer.id in selectedProductIds
            PartnerRadioOfferCard(
                offer = offer,
                selected = isSelected,
                onSelect = { onSelectReserveChoice(choice) }
            )
        }
    }
}

@Composable
fun LifeReviewStepBody(
    draft: GoalTuningDraft,
    selectedProductIds: Set<String>,
    offers: List<PartnerProductOffer>,
    onUpdateDraft: (GoalTuningDraft) -> Unit,
    onToggleProduct: (PartnerProductOffer) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 2 • СТРАХОВОЙ ЩИТ",
            title = "Защита жизни и здоровья",
            message = "Пока вы формируете капитал, страховой полис защищает семью от непредвиденных рисков с первого дня и позволяет ежегодно возвращать 13% через социальный налоговый вычет."
        )

        LiveForecastBanner(
            leftLabel = "Страховой лимит защиты",
            leftValue = OnboardingFormatters.formatRub(draft.computedInsuranceLimit),
            rightBadge = "+${OnboardingFormatters.formatRub(draft.computedTaxBenefit)} вычет",
            subtitle = "Срок программы ${termLabelRu(draft.termMonths)} • взнос ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес"
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val maxMonthly = maxOf(25_000.0, draft.originalMonthlyReplenishment * 2.5)
                    .coerceAtMost(100_000.0)
                SliderMetricBlock(
                    label = "Ежемесячный взнос (шаг 500 ₽)",
                    valueText = "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес",
                    value = draft.monthlyReplenishment.toFloat().coerceIn(1_000f, maxMonthly.toFloat()),
                    valueRange = 1_000f..maxMonthly.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 500f).roundToLong() * 500L).toDouble().coerceAtLeast(1_000.0)
                        onUpdateDraft(draft.copy(monthlyReplenishment = snapped, modified = true))
                    },
                    testTag = "wizard_life_monthly_slider"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniHighlightTile(
                        label = "Страховая защита",
                        value = OnboardingFormatters.formatRub(draft.computedInsuranceLimit),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    MiniHighlightTile(
                        label = "Вычет за весь срок",
                        value = "+${OnboardingFormatters.formatRub(draft.computedTaxBenefit)}",
                        accent = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Text(
            text = "Рекомендуемая программа защиты",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary
        )

        offers.filter { it.step == ReviewWizardStep.LIFE }.forEach { offer ->
            PartnerCheckboxOfferCard(
                offer = offer,
                checked = offer.id in selectedProductIds,
                checkboxLabel = "Добавить в список оформления",
                onToggle = { onToggleProduct(offer) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PensionReviewStepBody(
    draft: GoalTuningDraft,
    selectedProductIds: Set<String>,
    offers: List<PartnerProductOffer>,
    onUpdateDraft: (GoalTuningDraft) -> Unit,
    onToggleProduct: (PartnerProductOffer) -> Unit
) {
    val (stocksPct, bondsPct, reservePct) = ReviewWizardCalculator.pensionStructureMix(draft.riskProfile)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 3 • ДОЛГИЙ ГОРИЗОНТ",
            title = draft.goalName,
            message = "На длинном горизонте главный двигатель роста — сложный процент и максимальная господдержка: сочетание софинансирования ПДС (до 36 000 ₽/год) и вычета ИИС-3 (до 52 000 ₽/год)."
        )

        LiveForecastBanner(
            leftLabel = "Прогноз капитала через ${termLabelRu(draft.termMonths)}",
            leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
            rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
            subtitle = "Господдержка и вычеты: +${OnboardingFormatters.formatRub(draft.computedPdsCofinancing + draft.computedTaxBenefit)}"
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val maxMonthly = maxOf(100_000.0, draft.originalMonthlyReplenishment * 2.5)
                    .coerceAtMost(500_000.0)
                SliderMetricBlock(
                    label = "Ежемесячное пополнение",
                    valueText = "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес",
                    value = draft.monthlyReplenishment.toFloat().coerceIn(2_000f, maxMonthly.toFloat()),
                    valueRange = 2_000f..maxMonthly.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 1_000f).roundToLong() * 1_000L).toDouble().coerceAtLeast(2_000.0)
                        onUpdateDraft(draft.copy(monthlyReplenishment = snapped, modified = true))
                    },
                    testTag = "wizard_pension_monthly_slider"
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Риск-профиль стратегии",
                        style = MaterialTheme.typography.labelLarge,
                        color = CharcoalOnBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "CONSERVATIVE" to "Консервативный",
                            "BALANCED" to "Сбалансированный",
                            "AGGRESSIVE" to "Агрессивный"
                        ).forEach { (code, title) ->
                            val selected = draft.riskProfile.equals(code, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateDraft(draft.copy(riskProfile = code, modified = true))
                                },
                                label = {
                                    Text(text = title, maxLines = 1, softWrap = false)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = IvoryOnPrimary
                                ),
                                modifier = Modifier.testTag("wizard_pension_risk_${code.lowercase()}")
                            )
                        }
                    }

                    // Visual allocation structure bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(modifier = Modifier.weight(stocksPct.toFloat()).height(8.dp).background(EmeraldPrimary))
                        Box(modifier = Modifier.weight(bondsPct.toFloat()).height(8.dp).background(BrassSecondary))
                        Box(modifier = Modifier.weight(reservePct.toFloat()).height(8.dp).background(Color(0xFF4A8B73)))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MixLegendDot("Акции $stocksPct%", EmeraldPrimary)
                        MixLegendDot("Облигации $bondsPct%", BrassSecondary)
                        MixLegendDot("ПДС / резерв $reservePct%", Color(0xFF4A8B73))
                    }
                }
            }
        }

        Text(
            text = "Инструменты с максимальной господдержкой",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary
        )

        offers.filter { it.step == ReviewWizardStep.PENSION }.forEach { offer ->
            val label = if (offer.id == ReviewWizardCalculator.PRODUCT_NPF_PDS) {
                "Оформить ПДС"
            } else {
                "Открыть ИИС в Финам"
            }
            PartnerCheckboxOfferCard(
                offer = offer,
                checked = offer.id in selectedProductIds,
                checkboxLabel = label,
                onToggle = { onToggleProduct(offer) }
            )
        }
    }
}

@Composable
fun MainGoalReviewStepBody(
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
    selectedProductIds: Set<String>,
    offers: List<PartnerProductOffer>,
    onUpdateDraft: (GoalTuningDraft) -> Unit,
    onToggleProduct: (PartnerProductOffer) -> Unit
) {
    val freeCashflow = ReviewWizardCalculator.computeFreeCashflowMonthly(dashboard)
    val loadPct = ReviewWizardCalculator.computeFreeCashflowLoadPercent(dashboard, allDrafts)
    val overloaded = (loadPct ?: 0) > 100
    val years = (draft.termMonths / 12).coerceIn(1, 25)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 4 • ГЛАВНАЯ ЦЕЛЬ",
            title = draft.goalName,
            message = "Когда база и пенсионный контур закрыты, весь оставшийся свободный денежный поток работает на вашу главную мечту. Подберите комфортный баланс между взносом и сроком."
        )

        LiveForecastBanner(
            leftLabel = "Прогноз к концу срока ($years ${yearsWord(years)})",
            leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
            rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
            subtitle = "Ежемесячный взнос: ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес"
        )

        // Free cashflow load indicator
        if (loadPct != null && freeCashflow > 0.0) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (overloaded) Color(0xFFFFF3EF) else MintSageContainer.copy(alpha = 0.7f),
                border = BorderStroke(
                    1.dp,
                    if (overloaded) TerracottaError.copy(alpha = 0.45f) else EmeraldPrimary.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Нагрузка на свободный остаток",
                            style = MaterialTheme.typography.labelMedium,
                            color = CharcoalOnBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Использовано $loadPct%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (overloaded) TerracottaError else EmeraldPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (loadPct / 100f).coerceIn(0f, 1f) },
                        color = if (overloaded) TerracottaError else EmeraldPrimary,
                        trackColor = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = if (overloaded) {
                            "Взносы превышают свободный денежный поток (${OnboardingFormatters.formatRub(freeCashflow)}/мес). Увеличьте срок или снизьте взнос."
                        } else {
                            "Свободный денежный поток после обязательных расходов: ${OnboardingFormatters.formatRub(freeCashflow)}/мес."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }
        }

        // Interactive coupled sliders
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureCardSurface,
            border = BorderStroke(1.dp, SubtleHairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val maxMonthly = maxOf(
                    150_000.0,
                    draft.originalMonthlyReplenishment * 2.5,
                    freeCashflow * 1.2
                ).coerceAtMost(1_000_000.0)
                SliderMetricBlock(
                    label = "Ежемесячный взнос",
                    valueText = "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес",
                    value = draft.monthlyReplenishment.toFloat().coerceIn(2_000f, maxMonthly.toFloat()),
                    valueRange = 2_000f..maxMonthly.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 1_000f).roundToLong() * 1_000L).toDouble().coerceAtLeast(2_000.0)
                        onUpdateDraft(draft.copy(monthlyReplenishment = snapped, modified = true))
                    },
                    testTag = "wizard_main_goal_monthly_slider"
                )

                SliderMetricBlock(
                    label = "Срок достижения цели",
                    valueText = "$years ${yearsWord(years)}",
                    value = years.toFloat(),
                    valueRange = 1f..20f,
                    steps = 18,
                    onValueChange = { rawYears ->
                        val newYears = rawYears.roundToInt().coerceIn(1, 20)
                        val newMonths = newYears * 12
                        val recalculatedMonthly = ReviewWizardCalculator.recalculateMonthlyForTerm(draft, newMonths)
                        onUpdateDraft(
                            draft.copy(
                                termMonths = newMonths,
                                monthlyReplenishment = recalculatedMonthly,
                                modified = true
                            )
                        )
                    },
                    testTag = "wizard_main_goal_term_slider"
                )
            }
        }

        Text(
            text = "Инвестиционный портфель для реализации",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary
        )

        offers.filter { it.step == ReviewWizardStep.MAIN_GOAL }.forEach { offer ->
            PartnerCheckboxOfferCard(
                offer = offer,
                checked = offer.id in selectedProductIds,
                checkboxLabel = "Добавить в оформление",
                onToggle = { onToggleProduct(offer) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveForecastBanner(
    leftLabel: String,
    leftValue: String,
    rightBadge: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = EmeraldPrimary,
        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFDCE6E0)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFF6D58E).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = rightBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF6D58E),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = leftValue,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp
                ),
                color = IvoryOnPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC8D7D0)
            )
        }
    }
}

@Composable
private fun SliderMetricBlock(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
    steps: Int = 0
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = CharcoalOnBackground,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = EmeraldPrimary,
                activeTrackColor = EmeraldPrimary,
                inactiveTrackColor = WarmStoneSurfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun MiniHighlightTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (accent) ParchmentGoldContainer.copy(alpha = 0.65f) else WarmStoneSurfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSageOnSurfaceVariant,
                maxLines = 2
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (accent) BrassSecondary else EmeraldPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun MixLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSageOnSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerRadioOfferCard(
    offer: PartnerProductOffer,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MintSageContainer.copy(alpha = 0.55f) else PureCardSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) EmeraldPrimary else SubtleHairlineOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("wizard_offer_${offer.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Icon(
                        imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) EmeraldPrimary else MutedSageOnSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = offer.provider.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = BrassSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = offer.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = offer.highlightBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = BrassSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = offer.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSageOnSurfaceVariant
            )
            offer.secondaryBenefit?.let { benefit ->
                Text(
                    text = benefit,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary
                )
            }
        }
    }
}

@Composable
fun PartnerCheckboxOfferCard(
    offer: PartnerProductOffer,
    checked: Boolean,
    checkboxLabel: String,
    onToggle: () -> Unit
) {
    val icon = when (offer.provider) {
        PartnerProvider.SBER_LIFE -> Icons.Outlined.Shield
        PartnerProvider.DEPOSIT -> Icons.Outlined.AccountBalance
        else -> Icons.Outlined.TrendingUp
    }
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = if (checked) MintSageContainer.copy(alpha = 0.45f) else PureCardSurface,
        border = BorderStroke(
            width = if (checked) 1.5.dp else 1.dp,
            color = if (checked) EmeraldPrimary else SubtleHairlineOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("wizard_offer_${offer.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        color = if (checked) EmeraldPrimary else WarmStoneSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (checked) IvoryOnPrimary else EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = offer.provider.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = BrassSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = offer.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ParchmentGoldContainer,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = offer.highlightBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = BrassSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = offer.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSageOnSurfaceVariant
            )

            offer.secondaryBenefit?.let { benefit ->
                Text(
                    text = benefit,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                )
                Text(
                    text = checkboxLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (checked) EmeraldPrimary else CharcoalOnBackground
                )
            }
        }
    }
}

private fun termLabelRu(months: Int): String {
    return if (months < 12) {
        "$months мес"
    } else {
        val y = (months + 5) / 12
        "$y ${yearsWord(y)}"
    }
}

private fun yearsWord(years: Int): String {
    val mod100 = years % 100
    val mod10 = years % 10
    return when {
        mod100 in 11..14 -> "лет"
        mod10 == 1 -> "год"
        mod10 in 2..4 -> "года"
        else -> "лет"
    }
}
