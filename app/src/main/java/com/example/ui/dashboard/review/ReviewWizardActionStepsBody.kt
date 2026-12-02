package com.example.ui.dashboard.review

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuthMeResponse
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.dashboard.PartnerReferralLinkBuilder
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.components.AthenaStepUiReveal
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.util.OnboardingFormatters

private val StageCardBg = Color(0xFF141A24)
private val StageCardExpandedBg = Color(0xFF171E2B)
private val StageInsetBg = Color(0xFF0E131B)
private val StageBorder = Color(0xFF283142)
private val StageTextPrimary = Color(0xFFF6F1E6)
private val StageTextSecondary = Color(0xFFA6B0BE)
private val StageChampagne = Color(0xFFE5C478)
private val StageChampagneInk = Color(0xFF14110A)
private val StageEmerald = Color(0xFF34C78E)

private enum class LaunchStageId(val pillLabel: String) {
    BROKER("Брокер"),
    PDS("ПДС"),
    LIFE("Защита"),
    RESERVE("Резерв")
}

/**
 * Conversion-first «Запуск плана» screen following the Final Cheat-Sheet:
 *   1. Brokerage Account / IIS-3 (Finam referral link + QR + Share) — lowest friction anchor
 *   2. PDS (NPF referral link + QR + Share) — state co-financing & tax bonus (when pension goal exists)
 *   3. Life & Health Protection (NSJ referral link + QR + Share) — protect the launched capital
 *   4. Financial Reserve — compact reminder using the EXACT instrument names returned by the server
 *      (e.g. money-market funds purchased on the brokerage account, never hardcoded deposits).
 */
@Composable
fun WizardActionStepsBody(
    dashboard: ClientDashboardData,
    calculation: CalculationResponse?,
    wizardState: ReviewWizardState,
    agentProfile: AuthMeResponse?,
    animateTyping: Boolean,
    onStepRevealed: () -> Unit,
    onOpenDepositAgent: () -> Unit,
    onOpenHtmlReport: () -> Unit
) {
    val context = LocalContext.current
    val goals = calculation?.goals.orEmpty()

    val reserveGoal = remember(goals) { goals.firstOrNull(PortfolioAnalytics::isReserveGoal) }
    val pensionGoal = remember(goals) { goals.firstOrNull(PortfolioAnalytics::isPensionGoal) }
    val lifeGoal = remember(goals) { goals.firstOrNull(PortfolioAnalytics::isLifeGoal) }

    // Real reserve instruments directly from the server calculation
    val reserveInstruments = remember(reserveGoal) {
        reserveGoal?.let { dto ->
            PortfolioAnalytics.resolveGoalInitialInstruments(dto)
                .ifEmpty { PortfolioAnalytics.resolveGoalMonthlyInstruments(dto) }
        }.orEmpty()
    }
    val reserveInstrumentNames = remember(reserveInstruments) {
        reserveInstruments.mapNotNull { inst ->
            PortfolioAnalytics.sanitizeStrategyText(inst.name)?.takeIf { it.isNotBlank() }
                ?: PortfolioAnalytics.sanitizeStrategyText(inst.productType)?.takeIf { it.isNotBlank() }
        }.distinct()
    }
    val isReserveBankDeposit = remember(reserveInstruments) {
        if (reserveInstruments.isEmpty()) return@remember false
        val combined = reserveInstruments.joinToString(" ") {
            "${it.name.orEmpty()} ${it.productType.orEmpty()}"
        }.lowercase()
        ("вклад" in combined || "депозит" in combined || "накопит" in combined) &&
            !("денежн" in combined || "lqdt" in combined || "sbmm" in combined || "money_market" in combined || "liquidity" in combined || "фонд" in combined)
    }

    val reserveAmount = remember(reserveGoal, dashboard) {
        val fromGoal = reserveGoal?.let {
            PortfolioAnalytics.effectiveInitialCapital(it).takeIf { a -> a > 0.0 }
                ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(it).takeIf { a -> a > 0.0 }
        }
        fromGoal ?: ((dashboard.avgMonthlyIncome ?: 100_000.0) * 3.0)
    }
    val reserveMonthly = remember(reserveGoal) {
        reserveGoal?.let(PortfolioAnalytics::effectiveMonthlyReplenishment)?.coerceAtLeast(0.0) ?: 0.0
    }

    // Total brokerage contour figures (investment goals + money-market reserve if applicable)
    val brokerInitialAmount = remember(goals, isReserveBankDeposit) {
        goals.filter { g ->
            !PortfolioAnalytics.isLifeGoal(g) &&
                !PortfolioAnalytics.isPensionGoal(g) &&
                (!PortfolioAnalytics.isReserveGoal(g) || !isReserveBankDeposit)
        }.sumOf { PortfolioAnalytics.effectiveInitialCapital(it).coerceAtLeast(0.0) }
    }
    val brokerMonthlyAmount = remember(goals, isReserveBankDeposit) {
        goals.filter { g ->
            !PortfolioAnalytics.isLifeGoal(g) &&
                !PortfolioAnalytics.isPensionGoal(g) &&
                (!PortfolioAnalytics.isReserveGoal(g) || !isReserveBankDeposit)
        }.sumOf { PortfolioAnalytics.effectiveMonthlyReplenishment(it).coerceAtLeast(0.0) }
    }

    // Pension / PDS figures
    val hasPdsStep = pensionGoal != null
    val pdsInitial = remember(pensionGoal) {
        pensionGoal?.let(PortfolioAnalytics::effectiveInitialCapital)?.coerceAtLeast(0.0) ?: 0.0
    }
    val pdsMonthly = remember(pensionGoal) {
        pensionGoal?.let(PortfolioAnalytics::effectiveMonthlyReplenishment)?.coerceAtLeast(0.0) ?: 0.0
    }
    val pdsStateBenefit = remember(pensionGoal) {
        pensionGoal?.let { g ->
            PortfolioAnalytics.effectiveTaxAndCofinancing(g).coerceAtLeast(0.0)
        } ?: 0.0
    }

    // Life protection figures
    val lifeCoverage = remember(lifeGoal, wizardState.draftsByStep) {
        lifeGoal?.summary?.targetCoverage
            ?: lifeGoal?.nsjCalculation?.totalLimit
            ?: wizardState.draftsByStep[ReviewWizardStep.LIFE]?.computedInsuranceLimit
            ?: 2_500_000.0
    }
    val lifeMonthly = remember(lifeGoal, wizardState.draftsByStep) {
        lifeGoal?.let(PortfolioAnalytics::effectiveMonthlyReplenishment)?.takeIf { it > 0.0 }
            ?: wizardState.draftsByStep[ReviewWizardStep.LIFE]?.monthlyReplenishment
            ?: 3_500.0
    }
    val lifeTaxBenefit = remember(lifeGoal, wizardState.draftsByStep) {
        lifeGoal?.let(PortfolioAnalytics::effectiveTaxDeduction)?.takeIf { it > 0.0 }
            ?: wizardState.draftsByStep[ReviewWizardStep.LIFE]?.computedTaxBenefit
            ?: 0.0
    }

    // Risk profile & asset mix
    val riskCode = remember(dashboard, goals) {
        dashboard.riskProfileResult?.riskProfileExtended
            ?: dashboard.riskProfileResult?.riskProfile
            ?: goals.firstOrNull { !it.riskProfileExtended.isNullOrBlank() || !it.riskProfile.isNullOrBlank() }
                ?.let { it.riskProfileExtended ?: it.riskProfile }
            ?: "BALANCED"
    }
    val riskLabel = remember(riskCode) { RiskProfileAdvisor.labelRu(riskCode) }
    val assetMix = remember(calculation, riskCode) {
        ReportHtmlStrategyParser.computeAssetClassMix(
            summary = calculation?.summary,
            goals = goals,
            riskProfileCode = riskCode
        )
    }

    // Tracked referral links with agent attribution
    val finamBrokerLink = remember(agentProfile) {
        PartnerReferralLinkBuilder.buildDirectFinamUrl(agentProfile, contentTag = "wizard_launch_broker")
    }
    val npfPdsLink = remember(agentProfile) {
        PartnerReferralLinkBuilder.buildDirectNpfPdsUrl(agentProfile, contentTag = "wizard_launch_pds")
    }
    val sberLifeLink = remember(agentProfile) {
        PartnerReferralLinkBuilder.buildDirectSberLifeUrl(agentProfile)
    }

    val displayedStrategies = remember(wizardState.autofollowStrategies, riskCode) {
        wizardState.autofollowStrategies.ifEmpty {
            ReportHtmlStrategyParser.buildGuidanceArchetypes(riskCode)
        }
    }

    val stages = remember(hasPdsStep) {
        buildList {
            add(LaunchStageId.BROKER)
            if (hasPdsStep) add(LaunchStageId.PDS)
            add(LaunchStageId.LIFE)
            add(LaunchStageId.RESERVE)
        }
    }

    var activeStageIdx by remember(dashboard.clientId) { mutableIntStateOf(0) }
    var statuses by remember(dashboard.clientId) {
        mutableStateOf<Map<LaunchStageId, LaunchStepStatus>>(emptyMap())
    }
    var contentVisible by remember(animateTyping) { mutableStateOf(!animateTyping) }

    fun statusOf(id: LaunchStageId): LaunchStepStatus = statuses[id] ?: LaunchStepStatus.PENDING

    fun setStatus(id: LaunchStageId, next: LaunchStepStatus) {
        statuses = statuses + (id to next)
    }

    fun toggleOpened(id: LaunchStageId) {
        val curr = statusOf(id)
        setStatus(id, if (curr == LaunchStepStatus.OPENED) LaunchStepStatus.PENDING else LaunchStepStatus.OPENED)
    }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun shareReferralToClient(subject: String, message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Отправить ссылку клиенту"))
        }
    }

    val openedCount = stages.count { statusOf(it) == LaunchStepStatus.OPENED }
    val reservePrimaryLabel = reserveInstrumentNames.take(2).joinToString(" + ")
        .ifBlank { if (isReserveBankDeposit) "Накопительный счёт / вклад" else "Фонды денежного рынка" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_action_steps_body"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AthenaStepSpeechCard(
            transitionKey = "step_action_steps_${dashboard.clientId}",
            tag = "ЗАПУСК ПЛАНА",
            title = "Запускаем план с самого простого шага",
            message = "План начинает приносить деньги с момента открытия счёта. Начнём с брокерского счёта — это бесплатно и занимает 3 минуты через Госуслуги. Дальше закрепим налоговые льготы и защиту семьи. Для встречи вживую на каждом шаге есть QR-код и кнопка отправки ссылки клиенту.",
            secondaryIsWarning = false,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AthenaStepUiReveal(visible = contentVisible) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Progress summary & interactive stage switcher
                LaunchStageHeaderBar(
                    stages = stages,
                    activeIdx = activeStageIdx,
                    statuses = statuses,
                    openedCount = openedCount,
                    onSelectIdx = { activeStageIdx = it }
                )

                stages.forEachIndexed { idx, stageId ->
                    val stageNumber = idx + 1
                    val isExpanded = activeStageIdx == idx
                    val stageStatus = statusOf(stageId)

                    when (stageId) {
                        LaunchStageId.BROKER -> {
                            LaunchStageCard(
                                stageNumber = stageNumber,
                                eyebrow = "ШАГ $stageNumber • ТОЧКА ВХОДА ЗА 3 МИНУТЫ",
                                title = "Брокерский счёт и ИИС-3 в Финам",
                                subtitle = buildBrokerSubtitle(brokerInitialAmount, brokerMonthlyAmount, riskLabel),
                                status = stageStatus,
                                isExpanded = isExpanded,
                                isPrimaryHighlight = true,
                                onHeaderClick = { activeStageIdx = idx },
                                testTag = "action_step_investments_card"
                            ) {
                                // Exact plan investment figures
                                if (brokerInitialAmount > 0.0 || brokerMonthlyAmount > 0.0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (brokerInitialAmount > 0.0) {
                                            DarkMetricTile(
                                                label = "Стартовый капитал",
                                                value = OnboardingFormatters.formatRub(brokerInitialAmount),
                                                accent = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (brokerMonthlyAmount > 0.0) {
                                            DarkMetricTile(
                                                label = "Пополнение в план",
                                                value = "${OnboardingFormatters.formatRub(brokerMonthlyAmount)}/мес",
                                                accent = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Открытие счёта бесплатно и занимает 3 минуты онлайн через Госуслуги. Вы не покупаете активы вслепую — вы создаёте личный инвестиционный контур, где все бумаги учитываются на ваше имя в депозитарии.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    ),
                                    color = StageTextPrimary
                                )

                                // If reserve is in money-market funds (not bank deposit), highlight 1-account synergy!
                                if (!isReserveBankDeposit && reserveGoal != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = StageEmerald.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, StageEmerald.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = StageEmerald,
                                                modifier = Modifier
                                                    .padding(top = 1.dp)
                                                    .size(16.dp)
                                            )
                                            Text(
                                                text = "Ваш финансовый резерв ($reservePrimaryLabel) тоже покупается прямо на этом брокерском счёте — отдельный счёт открывать не нужно.",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 12.5.sp,
                                                    lineHeight = 18.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = StageTextPrimary
                                            )
                                        }
                                    }
                                }

                                // Primary Referral CTA + QR + Share to Client + Status Checklist
                                ReferralActionControlsBlock(
                                    referralLink = finamBrokerLink,
                                    primaryButtonLabel = "Открыть счёт в Финам за 3 мин",
                                    primaryIcon = Icons.AutoMirrored.Outlined.ShowChart,
                                    qrTitle = "QR-код на открытие счёта в Финам",
                                    qrSubtitle = "Наведите камеру телефона клиента — откроется официальная страница Финам с вашей партнёрской привязкой.",
                                    status = stageStatus,
                                    onOpenLink = {
                                        setStatus(LaunchStageId.BROKER, LaunchStepStatus.OPENED)
                                        openExternalUrl(finamBrokerLink.url)
                                    },
                                    onShareToClient = {
                                        if (statusOf(LaunchStageId.BROKER) == LaunchStepStatus.PENDING) {
                                            setStatus(LaunchStageId.BROKER, LaunchStepStatus.LINK_SENT)
                                        }
                                        val amtPart = buildString {
                                            if (brokerInitialAmount > 0.0) {
                                                append("Стартовый капитал по плану: ${OnboardingFormatters.formatRub(brokerInitialAmount)}.\n")
                                            }
                                            if (brokerMonthlyAmount > 0.0) {
                                                append("Ежемесячное пополнение: ${OnboardingFormatters.formatRub(brokerMonthlyAmount)}/мес.\n")
                                            }
                                        }
                                        shareReferralToClient(
                                            subject = "Открытие брокерского счёта по финансовому плану",
                                            message = "Здравствуйте! Отправляю персональную ссылку для открытия брокерского счёта / ИИС-3 в Финам по вашему финансовому плану (бесплатно, 3 минуты через Госуслуги):\n\n${finamBrokerLink.url}\n\n$amtPart"
                                        )
                                    },
                                    onToggleOpened = { toggleOpened(LaunchStageId.BROKER) },
                                    testTagPrefix = "action_step_finam_broker"
                                )

                                HorizontalDivider(color = StageBorder.copy(alpha = 0.7f))

                                // Risk Profile & Target Asset Mix
                                DarkInvestmentProfileBlock(
                                    riskLabel = riskLabel,
                                    assetMix = assetMix
                                )

                                // Finam Autofollow strategies parsed from HTML report
                                DarkAutofollowStrategiesSection(
                                    strategies = displayedStrategies,
                                    isLoading = wizardState.isLoadingAutofollowHtml,
                                    hasServerStrategies = wizardState.autofollowStrategies.isNotEmpty(),
                                    onOpenStrategyUrl = { openExternalUrl(it) },
                                    onOpenHtmlReport = onOpenHtmlReport
                                )

                                NextStageInlineButton(
                                    label = "Перейти к шагу ${stageNumber + 1}",
                                    onClick = { activeStageIdx = (idx + 1).coerceAtMost(stages.lastIndex) },
                                    testTag = "action_step_broker_next_btn"
                                )
                            }
                        }

                        LaunchStageId.PDS -> {
                            LaunchStageCard(
                                stageNumber = stageNumber,
                                eyebrow = "ШАГ $stageNumber • СОФИНАНСИРОВАНИЕ И ВЫЧЕТ",
                                title = "Программа долгосрочных сбережений (ПДС)",
                                subtitle = if (pdsStateBenefit > 0.0) {
                                    "Госбонус по плану: +${OnboardingFormatters.formatRub(pdsStateBenefit)}"
                                } else {
                                    "Софинансирование до 360 000 ₽ и налоговый вычет"
                                },
                                status = stageStatus,
                                isExpanded = isExpanded,
                                isPrimaryHighlight = false,
                                onHeaderClick = { activeStageIdx = idx },
                                testTag = "action_step_pds_card"
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DarkMetricTile(
                                        label = if (pdsMonthly > 0.0) "Взнос в ПДС" else "Старт в ПДС",
                                        value = if (pdsMonthly > 0.0) {
                                            "${OnboardingFormatters.formatRub(pdsMonthly)}/мес"
                                        } else {
                                            OnboardingFormatters.formatRub(pdsInitial)
                                        },
                                        accent = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (pdsStateBenefit > 0.0) {
                                        DarkMetricTile(
                                            label = "Поддержка государства",
                                            value = "+${OnboardingFormatters.formatRub(pdsStateBenefit)}",
                                            accent = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Text(
                                    text = "Программа долгосрочных сбережений добавляет к вашему пенсионному капиталу софинансирование от государства (до 360 000 ₽) и ежегодный налоговый вычет, а капитал застрахован АСВ до 2,8 млн ₽.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    ),
                                    color = StageTextPrimary
                                )

                                ReferralActionControlsBlock(
                                    referralLink = npfPdsLink,
                                    primaryButtonLabel = "Оформить ПДС по ссылке",
                                    primaryIcon = Icons.Outlined.Savings,
                                    qrTitle = "QR-код на оформление ПДС",
                                    qrSubtitle = "Клиент сканирует QR-код камерой телефона и закрепляет договор ПДС с вашей партнёрской привязкой.",
                                    status = stageStatus,
                                    onOpenLink = {
                                        setStatus(LaunchStageId.PDS, LaunchStepStatus.OPENED)
                                        openExternalUrl(npfPdsLink.url)
                                    },
                                    onShareToClient = {
                                        if (statusOf(LaunchStageId.PDS) == LaunchStepStatus.PENDING) {
                                            setStatus(LaunchStageId.PDS, LaunchStepStatus.LINK_SENT)
                                        }
                                        val bonusLine = if (pdsStateBenefit > 0.0) {
                                            "Расчётная поддержка государства и вычеты: +${OnboardingFormatters.formatRub(pdsStateBenefit)}.\n"
                                        } else ""
                                        shareReferralToClient(
                                            subject = "Оформление ПДС по финансовому плану",
                                            message = "Здравствуйте! Персональная ссылка для оформления Программы долгосрочных сбережений (ПДС) по вашему финансовому плану:\n\n${npfPdsLink.url}\n\n$bonusLine"
                                        )
                                    },
                                    onToggleOpened = { toggleOpened(LaunchStageId.PDS) },
                                    testTagPrefix = "action_step_pds"
                                )

                                NextStageInlineButton(
                                    label = "Перейти к шагу ${stageNumber + 1}",
                                    onClick = { activeStageIdx = (idx + 1).coerceAtMost(stages.lastIndex) },
                                    testTag = "action_step_pds_next_btn"
                                )
                            }
                        }

                        LaunchStageId.LIFE -> {
                            LaunchStageCard(
                                stageNumber = stageNumber,
                                eyebrow = "ШАГ $stageNumber • ЩИТ ДЛЯ ЗАПУЩЕННОГО ПЛАНА",
                                title = "Защита жизни и здоровья семьи",
                                subtitle = "Страховой щит ${OnboardingFormatters.formatRub(lifeCoverage)} с 1-го дня",
                                status = stageStatus,
                                isExpanded = isExpanded,
                                isPrimaryHighlight = false,
                                onHeaderClick = { activeStageIdx = idx },
                                testTag = "action_step_life_card"
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = StageChampagne.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, StageChampagne.copy(alpha = 0.36f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.HealthAndSafety,
                                            contentDescription = null,
                                            tint = StageChampagne,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Мы только что запустили ваш инвестиционный контур — теперь закроем единственный риск, который способен остановить финансовый план: потерю дохода из-за здоровья.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 13.sp,
                                                lineHeight = 19.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = StageTextPrimary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DarkMetricTile(
                                        label = "Защита с 1-го дня",
                                        value = OnboardingFormatters.formatRub(lifeCoverage),
                                        accent = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    DarkMetricTile(
                                        label = if (lifeTaxBenefit > 0.0) "Налоговый вычет" else "Взнос в плане",
                                        value = if (lifeTaxBenefit > 0.0) {
                                            "+${OnboardingFormatters.formatRub(lifeTaxBenefit)}"
                                        } else {
                                            "${OnboardingFormatters.formatRub(lifeMonthly)}/мес"
                                        },
                                        accent = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text(
                                    text = "Взносы (${OnboardingFormatters.formatRub(lifeMonthly)}/мес) не сгорают: с первого дня семья защищена на ${OnboardingFormatters.formatRub(lifeCoverage)}, а сам капитал сохраняется к концу срока с правом на социальный налоговый вычет 13%.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    ),
                                    color = StageTextSecondary
                                )

                                ReferralActionControlsBlock(
                                    referralLink = sberLifeLink,
                                    primaryButtonLabel = "Посмотреть условия защиты",
                                    primaryIcon = Icons.Outlined.Shield,
                                    qrTitle = "QR-код на программу защиты жизни",
                                    qrSubtitle = "Клиент сканирует QR-код и сразу видит персональные условия защиты с вашей партнёрской привязкой.",
                                    status = stageStatus,
                                    onOpenLink = {
                                        setStatus(LaunchStageId.LIFE, LaunchStepStatus.OPENED)
                                        openExternalUrl(sberLifeLink.url)
                                    },
                                    onShareToClient = {
                                        if (statusOf(LaunchStageId.LIFE) == LaunchStepStatus.PENDING) {
                                            setStatus(LaunchStageId.LIFE, LaunchStepStatus.LINK_SENT)
                                        }
                                        shareReferralToClient(
                                            subject = "Программа защиты жизни по финансовому плану",
                                            message = "Здравствуйте! Персональная ссылка на программу защиты жизни и здоровья (защита ${OnboardingFormatters.formatRub(lifeCoverage)}, ориентир взноса ${OnboardingFormatters.formatRub(lifeMonthly)}/мес):\n\n${sberLifeLink.url}"
                                        )
                                    },
                                    onToggleOpened = { toggleOpened(LaunchStageId.LIFE) },
                                    testTagPrefix = "action_step_life"
                                )

                                NextStageInlineButton(
                                    label = "Перейти к памятке по резерву",
                                    onClick = { activeStageIdx = (idx + 1).coerceAtMost(stages.lastIndex) },
                                    testTag = "action_step_life_next_btn"
                                )
                            }
                        }

                        LaunchStageId.RESERVE -> {
                            LaunchStageCard(
                                stageNumber = stageNumber,
                                eyebrow = "ШАГ $stageNumber • ПАМЯТКА ПО ЛИКВИДНОСТИ",
                                title = "Финансовый резерв",
                                subtitle = "$reservePrimaryLabel • ${OnboardingFormatters.formatRub(reserveAmount)}",
                                status = stageStatus,
                                isExpanded = isExpanded,
                                isPrimaryHighlight = false,
                                onHeaderClick = { activeStageIdx = idx },
                                testTag = "action_step_deposit_card"
                            ) {
                                // Show EXACT instruments from server calculation
                                if (reserveInstruments.isNotEmpty()) {
                                    ReserveInstrumentsBreakdownBox(
                                        instruments = reserveInstruments,
                                        reserveAmount = reserveAmount,
                                        reserveMonthly = reserveMonthly
                                    )
                                }

                                Text(
                                    text = if (isReserveBankDeposit) {
                                        "Разместите резерв (${OnboardingFormatters.formatRub(reserveAmount)}) в выбранном банковском инструменте со свободным снятием без потери процентов."
                                    } else {
                                        "В вашем расчёте финансовый резерв формируется через «$reservePrimaryLabel». Купите этот инструмент прямо на брокерском счёте из Шага 1 — доход начисляется ежедневно, а вывести деньги можно за 1 рабочий день без потери накопленных процентов."
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp
                                    ),
                                    color = StageTextPrimary
                                )

                                Button(
                                    onClick = { setStatus(LaunchStageId.RESERVE, LaunchStepStatus.OPENED) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (stageStatus == LaunchStepStatus.OPENED) {
                                            StageEmerald.copy(alpha = 0.2f)
                                        } else {
                                            StageChampagne
                                        },
                                        contentColor = if (stageStatus == LaunchStepStatus.OPENED) {
                                            StageEmerald
                                        } else {
                                            StageChampagneInk
                                        }
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("action_step_deposit_ok_btn")
                                ) {
                                    Text(
                                        text = if (stageStatus == LaunchStepStatus.OPENED) {
                                            "Отмечено как готово ✓"
                                        } else {
                                            "Понятно, резерв учтён"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                // Only show Deposit Selector Agent if the backend actually prescribed a bank deposit!
                                if (isReserveBankDeposit) {
                                    OutlinedButton(
                                        onClick = onOpenDepositAgent,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, StageBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StageTextPrimary),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("action_step_deposit_agent_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = StageChampagne,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Подобрать вклад с ИИ-агентом",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildBrokerSubtitle(initial: Double, monthly: Double, riskLabel: String): String {
    val parts = buildList {
        if (initial > 0.0) add("старт ${OnboardingFormatters.formatRub(initial)}")
        if (monthly > 0.0) add("${OnboardingFormatters.formatRub(monthly)}/мес")
        if (isEmpty()) add("профиль: $riskLabel")
    }
    return parts.joinToString(" • ")
}

@Composable
private fun LaunchStageHeaderBar(
    stages: List<LaunchStageId>,
    activeIdx: Int,
    statuses: Map<LaunchStageId, LaunchStepStatus>,
    openedCount: Int,
    onSelectIdx: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ПОРЯДОК ЗАПУСКА ПЛАНА",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.0.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = StageChampagne
            )
            Text(
                text = "Готово: $openedCount из ${stages.size}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = if (openedCount > 0) StageEmerald else StageTextSecondary,
                modifier = Modifier.testTag("launch_progress_counter")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stages.forEachIndexed { idx, stageId ->
                val isActive = idx == activeIdx
                val st = statuses[stageId] ?: LaunchStepStatus.PENDING
                val isDone = st == LaunchStepStatus.OPENED
                val bg = when {
                    isActive -> StageChampagne
                    isDone -> StageEmerald.copy(alpha = 0.16f)
                    else -> StageCardBg
                }
                val fg = when {
                    isActive -> StageChampagneInk
                    isDone -> StageEmerald
                    else -> StageTextSecondary
                }
                val border = when {
                    isActive -> StageChampagne
                    isDone -> StageEmerald.copy(alpha = 0.48f)
                    else -> StageBorder
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectIdx(idx) }
                        .testTag("action_stage_pill_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isDone && !isActive) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StageEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = "${idx + 1}. ${stageId.pillLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp
                            ),
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchStageCard(
    stageNumber: Int,
    eyebrow: String,
    title: String,
    subtitle: String,
    status: LaunchStepStatus,
    isExpanded: Boolean,
    isPrimaryHighlight: Boolean,
    onHeaderClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val isDone = status == LaunchStepStatus.OPENED
    val borderColor = when {
        isDone -> StageEmerald.copy(alpha = 0.55f)
        isExpanded && isPrimaryHighlight -> StageChampagne.copy(alpha = 0.70f)
        isExpanded -> StageChampagne.copy(alpha = 0.45f)
        else -> StageBorder
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isExpanded) StageCardExpandedBg else StageCardBg,
        border = BorderStroke(if (isExpanded) 1.3.dp else 1.dp, borderColor),
        shadowElevation = if (isExpanded) 4.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHeaderClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> StageEmerald
                                isExpanded -> StageChampagne
                                else -> StageInsetBg
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Выполнено",
                            tint = StageChampagneInk,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = stageNumber.toString(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isExpanded) StageChampagneInk else StageChampagne
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            letterSpacing = 0.75.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isDone) StageEmerald else StageChampagne
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            lineHeight = 20.sp
                        ),
                        color = StageTextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        ),
                        color = if (isDone) StageEmerald else StageTextSecondary,
                        maxLines = 2
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = StageBorder.copy(alpha = 0.75f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun DarkMetricTile(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StageInsetBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (accent) StageChampagne.copy(alpha = 0.35f) else StageBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = StageTextSecondary,
                maxLines = 2
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp
                ),
                color = if (accent) StageChampagne else StageTextPrimary,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ReserveInstrumentsBreakdownBox(
    instruments: List<PortfolioInstrumentLine>,
    reserveAmount: Double,
    reserveMonthly: Double
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StageInsetBg,
        border = BorderStroke(1.dp, StageBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "ИНСТРУМЕНТЫ РЕЗЕРВА ИЗ ВАШЕГО РАСЧЁТА",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = StageChampagne
            )
            instruments.forEachIndexed { idx, inst ->
                if (idx > 0) {
                    HorizontalDivider(color = StageBorder.copy(alpha = 0.55f))
                }
                val name = PortfolioAnalytics.sanitizeStrategyText(inst.name)?.takeIf { it.isNotBlank() }
                    ?: PortfolioAnalytics.sanitizeStrategyText(inst.productType)?.takeIf { it.isNotBlank() }
                    ?: "Ликвидный инструмент"
                val share = inst.share?.takeIf { it > 0.0 }
                val amount = inst.amount?.takeIf { it > 0.0 }
                    ?: if (share != null && reserveAmount > 0.0) reserveAmount * share / 100.0 else null

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            lineHeight = 18.5.sp
                        ),
                        color = StageTextPrimary,
                        maxLines = 3
                    )
                    val meta = buildList {
                        if (amount != null && amount > 0.0) {
                            add(OnboardingFormatters.formatRub(amount))
                        } else if (reserveMonthly > 0.0 && share != null) {
                            add("${OnboardingFormatters.formatRub(reserveMonthly * share / 100.0)}/мес")
                        }
                        if (share != null) {
                            add("доля ${share.toInt()}%")
                        }
                        inst.yield?.takeIf { it > 0.0 }?.let { y ->
                            add("~${OnboardingFormatters.formatPercent(y)} год.")
                        }
                    }
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = StageEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkInvestmentProfileBlock(
    riskLabel: String,
    assetMix: AssetClassMixBreakdown
) {
    val bondColor = StageEmerald
    val equityColor = StageChampagne
    val protectiveColor = Color(0xFF6B8FD4)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StageInsetBg,
        border = BorderStroke(1.dp, StageBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ИНВЕСТИЦИОННЫЙ ПРОФИЛЬ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = StageTextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StageChampagne.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StageChampagne.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = riskLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StageChampagne,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (assetMix.bondsPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(assetMix.bondsPct.toFloat())
                            .height(10.dp)
                            .background(bondColor)
                    )
                }
                if (assetMix.equitiesPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(assetMix.equitiesPct.toFloat())
                            .height(10.dp)
                            .background(equityColor)
                    )
                }
                if (assetMix.protectivePct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(assetMix.protectivePct.toFloat())
                            .height(10.dp)
                            .background(protectiveColor)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DarkLegendDot(color = bondColor, label = "Облигации ${assetMix.bondsPct}%")
                DarkLegendDot(color = equityColor, label = "Акции ${assetMix.equitiesPct}%")
                DarkLegendDot(color = protectiveColor, label = "Защита ${assetMix.protectivePct}%")
            }
        }
    }
}

@Composable
private fun DarkLegendDot(color: Color, label: String) {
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
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp
            ),
            color = StageTextPrimary
        )
    }
}

@Composable
private fun DarkAutofollowStrategiesSection(
    strategies: List<ReportHtmlAutofollowStrategy>,
    isLoading: Boolean,
    hasServerStrategies: Boolean,
    onOpenStrategyUrl: (String) -> Unit,
    onOpenHtmlReport: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (hasServerStrategies) {
                    "Автоследования Финам из вашего отчёта"
                } else {
                    "Подходящие стратегии автоследования Финам"
                },
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = StageTextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = StageChampagne
                )
            }
        }

        strategies.forEachIndexed { idx, strat ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StageInsetBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (strat.isFromReportHtml) StageChampagne.copy(alpha = 0.35f) else StageBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("autofollow_strategy_card_$idx")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StageCardBg
                        ) {
                            Text(
                                text = strat.categoryTag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = StageTextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        strat.yieldText?.takeIf { it.isNotBlank() }?.let { y ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = StageChampagne.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = y,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = StageChampagne,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = strat.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 19.sp
                        ),
                        color = StageTextPrimary
                    )
                    Text(
                        text = strat.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = StageTextSecondary
                    )
                    strat.url?.takeIf { it.startsWith("http", ignoreCase = true) }?.let { url ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenStrategyUrl(url) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Посмотреть стратегию в Финам",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = StageChampagne
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = StageChampagne,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenHtmlReport,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, StageBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = StageTextPrimary),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("action_step_open_html_report_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = StageChampagne,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Открыть полный HTML-отчёт со стратегиями",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun NextStageInlineButton(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, StageBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = StageTextPrimary),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = StageChampagne,
            modifier = Modifier.size(16.dp)
        )
    }
}
