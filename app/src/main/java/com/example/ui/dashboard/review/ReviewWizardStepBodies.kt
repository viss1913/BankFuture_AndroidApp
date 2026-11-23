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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.components.AthenaLeafSeal
import com.example.ui.onboarding.risk.RiskProfileAdvisor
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

/**
 * Editorial Athena speech card placed at the very top of every presentation screen
 * so the client immediately reads Athena's explanation of the current pyramid level.
 */
@Composable
fun AthenaStepSpeechCard(
    tag: String,
    title: String,
    message: String,
    secondaryNote: String? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.2.dp, BrassSecondary.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_athena_speech_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AthenaLeafSeal(size = 26.dp)
                Text(
                    text = "АФИНА • $tag",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = EmeraldPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = CharcoalOnBackground.copy(alpha = 0.90f)
            )
            if (!secondaryNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintSageContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = secondaryNote,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ReservePresentationStepBody(
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?
) {
    val coverageMonths = ReviewWizardCalculator.reserveCoverageMonths(dashboard, draft.initialCapital)
    val coverageNote = coverageMonths?.let {
        val rounded = (it * 10.0).roundToInt() / 10.0
        val monthsStr = String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')
        "По вашим расходам резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} покрывает примерно $monthsStr мес. спокойной жизни семьи без продажи инвестиций."
    } ?: "Такой запас даёт семье финансовую устойчивость и позволяет не трогать долгосрочные инвестиции при неожиданных тратах."

    val instruments = goalDto?.let { PortfolioAnalytics.resolveGoalInitialInstruments(it) }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Ликвидный резервный портфель"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 1 • ФУНДАМЕНТ",
            title = "Зачем мы начинаем с финансового резерва",
            message = "Любой устойчивый финансовый план начинается не с акций, а с подушки безопасности. Её задача — защитить вас от непредвиденных расходов и не допустить ситуации, когда приходится экстренно продавать долгосрочные активы в неудачный момент. При этом деньги резерва не лежат без дела, а работают под процент и остаются доступными в любой день.",
            secondaryNote = coverageNote
        )

        PresentationKpiBanner(
            leftLabel = "Резерв к концу срока (${termLabelRu(draft.termMonths)})",
            leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
            rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
            subtitle = "Стартовая сумма в плане: ${OnboardingFormatters.formatRub(draft.initialCapital)}"
        )

        PlanParametersCard(
            title = "Как это рассчитано в вашем плане",
            rows = buildList {
                add("Стартовый капитал" to OnboardingFormatters.formatRub(draft.initialCapital))
                if (draft.monthlyReplenishment > 0.0) {
                    add("Ежемесячное пополнение" to "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес")
                }
                add("Горизонт расчёта" to termLabelRu(draft.termMonths))
                add("Ожидаемая доходность" to "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} годовых")
                add("Прогноз к концу срока" to OnboardingFormatters.formatRub(draft.projectedCapital))
            }
        )

        if (instruments.isNotEmpty()) {
            GoalInstrumentsExplainerCard(
                header = "Инструменты резерва в плане",
                portfolioTitle = portfolioTitle,
                instruments = instruments
            )
        }

        WhyThisStepMattersCard(
            title = "Главные принципы этого уровня",
            points = listOf(
                ExplainerPoint(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Доступность за 1 день",
                    body = "Деньги размещаются в высоколиквидных консервативных инструментах — без риска глубоких просадок."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.Shield,
                    title = "Защита остальных целей",
                    body = "Если возникнет срочная трата, вы закроете её из резерва, не разрушая сложный процент в портфелях."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.TrendingUp,
                    title = "Деньги продолжают работать",
                    body = "Даже краткосрочная подушка приносит процентный доход и не обесценивается на обычном счёте."
                )
            )
        )
    }
}

@Composable
fun LifePresentationStepBody(
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?
) {
    val instruments = goalDto?.let {
        PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
            .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
    }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Накопительное страхование жизни (НСЖ)"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 2 • СТРАХОВОЙ ЩИТ",
            title = "Как работает защита жизни и здоровья",
            message = "Пока капитал ещё только формируется, главный финансовый актив семьи — это ваша способность зарабатывать. Программа защиты жизни создаёт мгновенный страховой щит: уже с первого взноса семья и обязательства защищены на полную сумму лимита, а не только на размер успевших накопиться средств.",
            secondaryNote = if (draft.computedTaxBenefit > 0.0) {
                "Дополнительный плюс: по долгосрочным программам защиты государство возвращает 13% через социальный налоговый вычет — в вашем плане это около +${OnboardingFormatters.formatRub(draft.computedTaxBenefit)}."
            } else {
                "Страховая защита действует весь срок программы (${termLabelRu(draft.termMonths)}) и дополняет финансовую подушку."
            }
        )

        PresentationKpiBanner(
            leftLabel = "Страховой лимит защиты семьи",
            leftValue = OnboardingFormatters.formatRub(draft.computedInsuranceLimit),
            rightBadge = if (draft.computedTaxBenefit > 0.0) {
                "+${OnboardingFormatters.formatRub(draft.computedTaxBenefit)} вычет"
            } else {
                termLabelRu(draft.termMonths)
            },
            subtitle = "Взнос по плану: ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес • срок ${termLabelRu(draft.termMonths)}"
        )

        PlanParametersCard(
            title = "Параметры защиты в вашем плане",
            rows = buildList {
                add("Ежемесячный взнос" to "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес")
                add("Срок действия защиты" to termLabelRu(draft.termMonths))
                add("Страховой лимит" to OnboardingFormatters.formatRub(draft.computedInsuranceLimit))
                if (draft.computedTaxBenefit > 0.0) {
                    add("Социальный налоговый вычет" to "+${OnboardingFormatters.formatRub(draft.computedTaxBenefit)}")
                }
            }
        )

        if (instruments.isNotEmpty()) {
            GoalInstrumentsExplainerCard(
                header = "Инструмент в вашем плане",
                portfolioTitle = portfolioTitle,
                instruments = instruments
            )
        }

        WhyThisStepMattersCard(
            title = "Почему защита стоит вторым уровнем пирамиды",
            points = listOf(
                ExplainerPoint(
                    icon = Icons.Outlined.Shield,
                    title = "Мгновенное покрытие рисков",
                    body = "В отличие от обычного счёта, страховой лимит ${OnboardingFormatters.formatRub(draft.computedInsuranceLimit)} включается сразу, не требуя лет накоплений."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Спокойствие для долгосрочных целей",
                    body = "Семья и текущие кредитные обязательства защищены, пока вы строите капитал на пенсию и крупные покупки."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Налоговая эффективность",
                    body = "Закон позволяет возвращать часть взносов через ежегодный социальный налоговый вычет по НДФЛ."
                )
            )
        )
    }
}

@Composable
fun PensionPresentationStepBody(
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?
) {
    val riskLabel = RiskProfileAdvisor.labelRu(
        goalDto?.riskProfileExtended ?: goalDto?.riskProfile ?: draft.riskProfile
    )
    val instruments = goalDto?.let {
        PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
            .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
    }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Долгосрочный пенсионный портфель"
    val totalStateSupport = (draft.computedPdsCofinancing + draft.computedTaxBenefit).coerceAtLeast(0.0)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 3 • ДОЛГИЙ ГОРИЗОНТ",
            title = "Как формируется «${draft.goalName}»",
            message = "На длинном горизонте (${termLabelRu(draft.termMonths)}) на вас начинают работать два мощнейших рычага: сложный процент — когда доход начисляется уже на прошлые доходы, и государственная поддержка. Вместе они кратно снижают нагрузку на ваш ежемесячный бюджет.",
            secondaryNote = if (totalStateSupport > 0.0) {
                "За счёт софинансирования ПДС и налоговых вычетов государство добавляет к вашему плану около +${OnboardingFormatters.formatRub(totalStateSupport)}."
            } else {
                "Портфель собран под ваш риск-профиль «$riskLabel», чтобы сочетать рост капитала и комфортный уровень колебаний."
            }
        )

        PresentationKpiBanner(
            leftLabel = "Прогноз капитала через ${termLabelRu(draft.termMonths)}",
            leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
            rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
            subtitle = "Взнос ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес • профиль: $riskLabel"
        )

        PlanParametersCard(
            title = "Расчёт цели в вашем плане",
            rows = buildList {
                if (draft.initialCapital > 0.0) {
                    add("Стартовый капитал" to OnboardingFormatters.formatRub(draft.initialCapital))
                }
                add("Ежемесячное пополнение" to "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес")
                add("Горизонт накопления" to termLabelRu(draft.termMonths))
                add("Риск-профиль стратегии" to riskLabel)
                add("Ожидаемая доходность" to "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} годовых")
                if (draft.computedPdsCofinancing > 0.0) {
                    add("Софинансирование ПДС" to "+${OnboardingFormatters.formatRub(draft.computedPdsCofinancing)}")
                }
                if (draft.computedTaxBenefit > 0.0) {
                    add("Налоговые вычеты" to "+${OnboardingFormatters.formatRub(draft.computedTaxBenefit)}")
                }
            }
        )

        if (instruments.isNotEmpty()) {
            GoalInstrumentsExplainerCard(
                header = "Из чего состоит портфель цели",
                portfolioTitle = portfolioTitle,
                instruments = instruments
            )
        }

        WhyThisStepMattersCard(
            title = "За счёт чего растёт долгосрочный капитал",
            points = listOf(
                ExplainerPoint(
                    icon = Icons.Outlined.TrendingUp,
                    title = "Эффект сложного процента",
                    body = "Чем раньше стартуют регулярные взносы, тем большую часть итогового капитала создаёт инвестиционный доход, а не ваши собственные вложения."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.AccountBalance,
                    title = "Максимальные льготы от государства",
                    body = "План использует легальные налоговые вычеты и софинансирование ПДС, повышая реальную доходность без лишнего риска."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.Shield,
                    title = "Баланс под ваш риск-профиль",
                    body = "Профиль «$riskLabel» подбирает пропорцию облигаций, акций и защитных инструментов под ваш горизонт."
                )
            )
        )
    }
}

@Composable
fun MainGoalPresentationStepBody(
    dashboard: ClientDashboardData,
    draft: GoalTuningDraft,
    goalDto: CalculatedGoalResultDto?,
    allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
) {
    val freeCashflow = ReviewWizardCalculator.computeFreeCashflowMonthly(dashboard)
    val loadPct = ReviewWizardCalculator.computeFreeCashflowLoadPercent(dashboard, allDrafts)
    val overloaded = (loadPct ?: 0) > 100
    val riskLabel = RiskProfileAdvisor.labelRu(
        goalDto?.riskProfileExtended ?: goalDto?.riskProfile ?: draft.riskProfile
    )
    val instruments = goalDto?.let {
        PortfolioAnalytics.resolveGoalMonthlyInstruments(it)
            .ifEmpty { PortfolioAnalytics.resolveGoalInitialInstruments(it) }
    }.orEmpty()
    val portfolioTitle = goalDto?.let { PortfolioAnalytics.resolvePortfolioTitle(it) }
        ?: "Целевой инвестиционный портфель"

    val inflationNote = if (draft.targetAmountInitial > 0.0 && draft.projectedCapital > draft.targetAmountInitial * 1.05) {
        "Обратите внимание: сегодняшняя стоимость цели — ${OnboardingFormatters.formatRub(draft.targetAmountInitial)}, а с учётом инфляции через ${termLabelRu(draft.termMonths)} потребуется ${OnboardingFormatters.formatRub(draft.projectedCapital)}. План уже рассчитывает взносы именно на будущую цену."
    } else {
        "Когда базовый резерв, защита семьи и пенсионный контур учтены, свободный денежный поток работает на достижение вашей главной цели."
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AthenaStepSpeechCard(
            tag = "ШАГ 4 • ГЛАВНАЯ ЦЕЛЬ",
            title = "Как мы придём к цели «${draft.goalName}»",
            message = "Это вершина вашей финансовой пирамиды. Мы уже позаботились о подушке безопасности и базовой защите, поэтому теперь спокойно направляем целевые взносы на реализацию вашей главной задачи в понятный срок — ${termLabelRu(draft.termMonths)}.",
            secondaryNote = inflationNote
        )

        PresentationKpiBanner(
            leftLabel = "Целевой капитал через ${termLabelRu(draft.termMonths)}",
            leftValue = OnboardingFormatters.formatRub(draft.projectedCapital),
            rightBadge = "~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.",
            subtitle = "Ежемесячный взнос по плану: ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес"
        )

        // Read-only informative free cashflow load indicator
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
                            text = "Доля свободного денежного потока",
                            style = MaterialTheme.typography.labelMedium,
                            color = CharcoalOnBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$loadPct%",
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
                            "Суммарные взносы по всем целям выше текущего свободного остатка (${OnboardingFormatters.formatRub(freeCashflow)}/мес). В дашборде можно будет обсудить с советником пересчёт сроков или приоритетов."
                        } else {
                            "Все ежемесячные взносы плана составляют $loadPct% от свободного денежного потока (${OnboardingFormatters.formatRub(freeCashflow)}/мес — остатка после обязательных расходов и кредитов)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant
                    )
                }
            }
        }

        PlanParametersCard(
            title = "Параметры вашей цели",
            rows = buildList {
                if (draft.targetAmountInitial > 0.0) {
                    add("Стоимость в сегодняшних ценах" to OnboardingFormatters.formatRub(draft.targetAmountInitial))
                }
                add("Целевая сумма с учётом инфляции" to OnboardingFormatters.formatRub(draft.projectedCapital))
                if (draft.initialCapital > 0.0) {
                    add("Стартовый капитал" to OnboardingFormatters.formatRub(draft.initialCapital))
                }
                add("Ежемесячный взнос" to "${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес")
                add("Срок достижения" to termLabelRu(draft.termMonths))
                add("Риск-профиль цели" to riskLabel)
            }
        )

        if (instruments.isNotEmpty()) {
            GoalInstrumentsExplainerCard(
                header = "Структура портфеля цели",
                portfolioTitle = portfolioTitle,
                instruments = instruments
            )
        }

        WhyThisStepMattersCard(
            title = "Как этот этап доведёт вас до цели",
            points = listOf(
                ExplainerPoint(
                    icon = Icons.Outlined.Info,
                    title = "Инфляция уже учтена в расчёте",
                    body = "План копит не на вчерашний ценник, а на реальную стоимость цели к дате покупки."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.TrendingUp,
                    title = "Портфель подобран под срок",
                    body = "Инструменты соответствуют горизонту ${termLabelRu(draft.termMonths)} и профилю «$riskLabel»."
                ),
                ExplainerPoint(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Понятный ежемесячный шаг",
                    body = "Регулярное пополнение по графику снимает стресс от попыток угадать «лучший момент» на рынке."
                )
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PresentationKpiBanner(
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
                softWrap = false,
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
private fun PlanParametersCard(
    title: String,
    rows: List<Pair<String, String>>
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary
            )
            rows.forEachIndexed { idx, (label, value) ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSageOnSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CharcoalOnBackground,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalInstrumentsExplainerCard(
    header: String,
    portfolioTitle: String,
    instruments: List<PortfolioInstrumentLine>
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = header.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BrassSecondary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = portfolioTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = EmeraldPrimary,
                    maxLines = 2
                )
            }

            instruments.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                val name = PortfolioAnalytics.sanitizeStrategyText(item.name)
                    ?.takeIf { it.isNotBlank() }
                    ?: item.productType?.takeIf { it.isNotBlank() }
                    ?: "Финансовый инструмент"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = CharcoalOnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildList {
                            item.yield?.takeIf { it > 0.0 }?.let {
                                add("~${OnboardingFormatters.formatPercent(it)} год.")
                            }
                            item.amount?.takeIf { it > 0.0 }?.let {
                                add(OnboardingFormatters.formatRub(it))
                            }
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSageOnSurfaceVariant
                            )
                        }
                    }
                    item.share?.takeIf { it > 0.0 }?.let { share ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ParchmentGoldContainer
                        ) {
                            Text(
                                text = "${share.roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BrassSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ExplainerPoint(
    val icon: ImageVector,
    val title: String,
    val body: String
)

@Composable
private fun WhyThisStepMattersCard(
    title: String,
    points: List<ExplainerPoint>
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary
            )
            points.forEach { point ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MintSageContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = point.icon,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = point.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = CharcoalOnBackground
                        )
                        Text(
                            text = point.body,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MutedSageOnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

fun termLabelRu(months: Int): String {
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
