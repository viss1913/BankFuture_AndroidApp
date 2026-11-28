package com.example.ui.dashboard.review

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuthMeResponse
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PartnerReferralLinkBuilder
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.CharcoalOnBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintSageContainer
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.ParchmentGoldContainer
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
import com.example.util.OnboardingFormatters

/**
 * Dedicated page following the Final Cheat-Sheet: Athena walks the client step-by-step
 * through concrete real-world execution:
 *   Stage 1: Bank Deposit / Financial Reserve (no referral link + AI Deposit Selector Agent)
 *   Stage 2: Life & Health Insurance (persuasive Athena message + tracked Sber Life link)
 *   Stage 3: Risk Profile, Asset Class Explainer (Bonds/Equities/Cash/IIS-PDS), Brokerage Account,
 *            and Finam Autofollow Strategies parsed from the fast HTML report.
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
    val lifeGoal = remember(goals) { goals.firstOrNull(PortfolioAnalytics::isLifeGoal) }

    val reserveAmount = remember(reserveGoal, dashboard) {
        val fromGoal = reserveGoal?.let {
            PortfolioAnalytics.effectiveInitialCapital(it).takeIf { a -> a > 0.0 }
                ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(it).takeIf { a -> a > 0.0 }
        }
        fromGoal ?: ((dashboard.avgMonthlyIncome ?: 100_000.0) * 3.0)
    }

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

    val sberLifeLink = remember(agentProfile) {
        PartnerReferralLinkBuilder.buildDirectSberLifeUrl(agentProfile)
    }
    val finamBrokerLink = remember(agentProfile) {
        PartnerReferralLinkBuilder.buildDirectFinamUrl(agentProfile, contentTag = "wizard_action_steps_broker")
    }

    val displayedStrategies = remember(wizardState.autofollowStrategies, riskCode) {
        wizardState.autofollowStrategies.ifEmpty {
            ReportHtmlStrategyParser.buildGuidanceArchetypes(riskCode)
        }
    }

    var activeStage by remember(dashboard.clientId) { mutableIntStateOf(0) }
    var completedStages by remember(dashboard.clientId) { mutableStateOf(emptySet<Int>()) }
    var lifeLinkOpened by remember(dashboard.clientId) { mutableStateOf(false) }
    var contentVisible by remember(animateTyping) { mutableStateOf(!animateTyping) }

    fun openExternalUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_action_steps_body"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AthenaStepSpeechCard(
            transitionKey = "step_action_steps_${dashboard.clientId}",
            tag = "КОНКРЕТНЫЕ ШАГИ",
            title = "Как запустить план без лишней суеты",
            message = "План работает только тогда, когда переходит в конкретные действия. Я разбила запуск на 3 спокойных этапа: резерв в вашем банке, защита семьи и инвестиции через брокерский счёт. Пройдём их по очереди — это займёт пару минут.",
            secondaryIsWarning = false,
            animateTyping = animateTyping,
            onRevealReady = {
                contentVisible = true
                onStepRevealed()
            }
        )

        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(240)) + expandVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Stage switcher pills
                ActionStageProgressBar(
                    activeStage = activeStage,
                    completedStages = completedStages,
                    onSelectStage = { activeStage = it }
                )

                // STAGE 1: Deposit / Reserve
                ActionStageCard(
                    stageNumber = 1,
                    title = "Финансовый резерв на депозите",
                    subtitle = "Ориентир: ${OnboardingFormatters.formatRub(reserveAmount)}",
                    isExpanded = activeStage == 0,
                    isCompleted = 0 in completedStages,
                    onHeaderClick = { activeStage = 0 },
                    testTag = "action_step_deposit_card"
                ) {
                    Text(
                        text = "По депозитам и накопительным счетам доходности сейчас плюс-минус одинаковые почти во всех крупных банках — нет смысла терять время на гонку за десятыми долями процента.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.5.sp
                        ),
                        color = CharcoalOnBackground
                    )
                    Text(
                        text = "Просто разместите финансовый резерв (${OnboardingFormatters.formatRub(reserveAmount)}) в вашем привычном банке с защитой АСВ до 1,4 млн ₽. А если хотите сравнить банки и подобрать лучший вклад под срок — запустите нашего ИИ-агента по подбору депозитов.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.5.sp
                        ),
                        color = CharcoalOnBackground.copy(alpha = 0.88f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                completedStages = completedStages + 0
                                activeStage = 1
                            },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("action_step_deposit_ok_btn")
                        ) {
                            Text(
                                text = "Ок, понятно",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenDepositAgent,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("action_step_deposit_agent_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = BrassSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ИИ-агент по подбору депозитов",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // STAGE 2: Life & Health Insurance (Persuasive + mandatory tracked link)
                ActionStageCard(
                    stageNumber = 2,
                    title = "Защита жизни и здоровья семьи",
                    subtitle = "Страховой щит ${OnboardingFormatters.formatRub(lifeCoverage)} с 1-го дня",
                    isExpanded = activeStage == 1,
                    isCompleted = 1 in completedStages,
                    onHeaderClick = { activeStage = 1 },
                    testTag = "action_step_life_card"
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ParchmentGoldContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.45f)),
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
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Главный актив вашей семьи — не депозит и не недвижимость, а ваше здоровье и способность зарабатывать. Без страхового щита одна серьёзная ситуация может за неделю остановить весь финансовый план.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CharcoalOnBackground
                            )
                        }
                    }

                    Text(
                        text = "Накопительное страхование жизни (НСЖ) решает сразу две задачи: с первого же дня оплаты ваша семья защищена на ${OnboardingFormatters.formatRub(lifeCoverage)}, а сами взносы (${OnboardingFormatters.formatRub(lifeMonthly)}/мес) не сгорают — они копятся к концу срока и дают право на налоговый вычет.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.5.sp
                        ),
                        color = CharcoalOnBackground
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniMetricPill(
                            label = "Защита сразу",
                            value = OnboardingFormatters.formatRub(lifeCoverage),
                            modifier = Modifier.weight(1f)
                        )
                        MiniMetricPill(
                            label = if (lifeTaxBenefit > 0.0) "Налоговый вычет" else "Взнос в плане",
                            value = if (lifeTaxBenefit > 0.0) {
                                "+${OnboardingFormatters.formatRub(lifeTaxBenefit)}"
                            } else {
                                "${OnboardingFormatters.formatRub(lifeMonthly)}/мес"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Не откладывайте на «потом» — откройте страницу программы на 2 минуты прямо сейчас, посмотрите условия и проверьте персональный расчёт защиты.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = EmeraldPrimary
                    )

                    Button(
                        onClick = {
                            lifeLinkOpened = true
                            completedStages = completedStages + 1
                            openExternalUrl(sberLifeLink.url)
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = PureCardSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("action_step_life_open_link_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Посмотреть условия защиты",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (lifeLinkOpened) {
                        Text(
                            text = "Отлично! Условия открыты (${sberLifeLink.attributionBadge}).",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            completedStages = completedStages + 1
                            activeStage = 2
                        },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("action_step_life_next_btn")
                    ) {
                        Text(
                            text = "Далее: инвестиции и брокерский счёт",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // STAGE 3: Investment Profile + Asset Classes + Brokerage Account + Finam Autofollow
                ActionStageCard(
                    stageNumber = 3,
                    title = "Инвестиции, брокерский счёт и автоследования",
                    subtitle = "Профиль: $riskLabel",
                    isExpanded = activeStage == 2,
                    isCompleted = 2 in completedStages,
                    onHeaderClick = { activeStage = 2 },
                    testTag = "action_step_investments_card"
                ) {
                    // 3A. Risk Profile & Target Bonds / Equities balance
                    InvestmentProfileBalanceBlock(
                        riskLabel = riskLabel,
                        assetMix = assetMix
                    )

                    // 3B. Plain-language explainer: Bonds, Equities, Money Market, IIS/PDS
                    AssetClassesExplainerBlock()

                    // 3C. Why a brokerage account + Self-trading vs Finam Autofollow + Diversification advice
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmStoneSurfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, SubtleHairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalance,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Зачем нужен брокерский счёт",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CharcoalOnBackground
                                )
                            }
                            Text(
                                text = "Обычный банковский вклад не даёт доступа к облигациям, акциям и налоговым льготам ИИС-3. На брокерском счёте все бумаги учитываются на ваше имя в депозитарии, и вы сами выбираете комфортный режим работы:",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                ),
                                color = CharcoalOnBackground
                            )
                            Text(
                                text = "• Торговать самостоятельно — покупайте бумаги под ваши цели, но обязательно соблюдайте баланс между облигациями (стабильность) и акциями (рост).\n• Или подключить автоследования Финам — вы выбираете готовые стратегии, и сделки управляющих повторяются на вашем счёте автоматически.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.5.sp
                                ),
                                color = CharcoalOnBackground.copy(alpha = 0.9f)
                            )
                        }
                    }

                    // Athena's diversification highlight
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ParchmentGoldContainer.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, BrassSecondary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = BrassSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Совет Афины: лучше выбирать 2–3 разные стратегии",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldPrimary
                                )
                                Text(
                                    text = "Не складывайте весь капитал в одну стратегию. Сочетайте спокойную облигационную основу с умеренной или дивидендной стратегией акций — так портфель устойчивее в любой фазе рынка.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 18.5.sp
                                    ),
                                    color = CharcoalOnBackground
                                )
                            }
                        }
                    }

                    // 3D. Live Finam Autofollow strategies parsed from fast HTML report
                    AutofollowStrategiesSection(
                        strategies = displayedStrategies,
                        isLoading = wizardState.isLoadingAutofollowHtml,
                        hasServerStrategies = wizardState.autofollowStrategies.isNotEmpty(),
                        onOpenStrategyUrl = { url -> openExternalUrl(url) },
                        onOpenHtmlReport = onOpenHtmlReport
                    )

                    // 3E. Primary Brokerage CTA
                    Button(
                        onClick = {
                            completedStages = completedStages + 2
                            openExternalUrl(finamBrokerLink.url)
                        },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("action_step_finam_broker_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ShowChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Открыть брокерский счёт в Финам",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionStageProgressBar(
    activeStage: Int,
    completedStages: Set<Int>,
    onSelectStage: (Int) -> Unit
) {
    val titles = listOf("1. Депозит", "2. Страховка", "3. Брокер")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        titles.forEachIndexed { idx, label ->
            val isActive = idx == activeStage
            val isDone = idx in completedStages
            val bg = when {
                isActive -> EmeraldPrimary
                isDone -> MintSageContainer
                else -> PureCardSurface
            }
            val fg = when {
                isActive -> PureCardSurface
                isDone -> EmeraldPrimary
                else -> MutedSageOnSurfaceVariant
            }
            val border = when {
                isActive -> EmeraldPrimary
                isDone -> EmeraldPrimary.copy(alpha = 0.4f)
                else -> SubtleHairlineOutline
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clickable { onSelectStage(idx) }
                    .testTag("action_stage_pill_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isDone && !isActive) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionStageCard(
    stageNumber: Int,
    title: String,
    subtitle: String,
    isExpanded: Boolean,
    isCompleted: Boolean,
    onHeaderClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val borderColor = when {
        isExpanded -> EmeraldPrimary.copy(alpha = 0.45f)
        isCompleted -> EmeraldPrimary.copy(alpha = 0.25f)
        else -> SubtleHairlineOutline
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureCardSurface,
        border = BorderStroke(if (isExpanded) 1.4.dp else 1.dp, borderColor),
        shadowElevation = if (isExpanded) 2.dp else 0.dp,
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
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCompleted -> EmeraldPrimary
                                isExpanded -> ParchmentGoldContainer
                                else -> WarmStoneSurfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Выполнено",
                            tint = PureCardSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = stageNumber.toString(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isExpanded) EmeraldPrimary else CharcoalOnBackground
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = CharcoalOnBackground
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCompleted) EmeraldPrimary else MutedSageOnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                    HorizontalDivider(color = SubtleHairlineOutline.copy(alpha = 0.7f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun InvestmentProfileBalanceBlock(
    riskLabel: String,
    assetMix: AssetClassMixBreakdown
) {
    val bondColor = EmeraldPrimary
    val equityColor = BrassSecondary
    val protectiveColor = Color(0xFF7B9B8C)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MintSageContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ВАШ ИНВЕСТИЦИОННЫЙ ПРОФИЛЬ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BrassSecondary
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PureCardSurface,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = riskLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Visual segmented bar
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
                LegendDotItem(color = bondColor, label = "Облигации ${assetMix.bondsPct}%")
                LegendDotItem(color = equityColor, label = "Акции ${assetMix.equitiesPct}%")
                LegendDotItem(color = protectiveColor, label = "Защита ${assetMix.protectivePct}%")
            }
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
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
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = CharcoalOnBackground
        )
    }
}

@Composable
private fun AssetClassesExplainerBlock() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Как работают активы в портфеле — простым языком",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = CharcoalOnBackground
        )
        AssetExplainerRow(
            badge = "ОБЛИГАЦИИ",
            badgeColor = EmeraldPrimary,
            title = "Спокойный якорь и регулярный купон",
            body = "Вы даёте в долг государству (ОФЗ) или крупным компаниям под понятный процент. Они гасят колебания рынка и защищают капитал."
        )
        AssetExplainerRow(
            badge = "АКЦИИ",
            badgeColor = BrassSecondary,
            title = "Двигатель роста выше инфляции",
            body = "Доля в реальном бизнесе. На горизонте от 3–5 лет именно акции и дивиденды позволяют капиталу заметно обгонять инфляцию."
        )
        AssetExplainerRow(
            badge = "ДЕНЕЖНЫЙ РЫНОК • ВКЛАДЫ",
            badgeColor = Color(0xFF4F7A6A),
            title = "Ликвидность на каждый день",
            body = "Подушка безопасности и деньги под ближайшие цели — работают с ежедневным приростом и доступны в любой момент."
        )
        AssetExplainerRow(
            badge = "ИИС-3 И ПДС",
            badgeColor = Color(0xFF8C6B2F),
            title = "Налоговые ускорители от государства",
            body = "Возврат НДФЛ до 52–88 тыс. ₽/год и софинансирование ПДС добавляют к вашему портфелю гарантированный бонус."
        )
    }
}

@Composable
private fun AssetExplainerRow(
    badge: String,
    badgeColor: Color,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureCardSurface,
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    fontSize = 10.5.sp
                ),
                color = badgeColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = CharcoalOnBackground
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.5.sp
                ),
                color = MutedSageOnSurfaceVariant
            )
        }
    }
}

@Composable
private fun AutofollowStrategiesSection(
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
                    "Ориентиры по автоследованиям Финам"
                },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = CharcoalOnBackground,
                modifier = Modifier.weight(1f)
            )
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = EmeraldPrimary
                )
            }
        }

        if (isLoading && !hasServerStrategies) {
            Text(
                text = "Подгружаем актуальные доходности и описания стратегий из HTML-отчёта…",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSageOnSurfaceVariant
            )
        }

        strategies.forEachIndexed { idx, strat ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureCardSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (strat.isFromReportHtml) EmeraldPrimary.copy(alpha = 0.25f) else SubtleHairlineOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("autofollow_strategy_card_$idx")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (strat.isFromReportHtml) {
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MintSageContainer.copy(alpha = 0.26f),
                                        PureCardSurface
                                    )
                                )
                            } else {
                                Brush.horizontalGradient(listOf(PureCardSurface, PureCardSurface))
                            }
                        )
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = WarmStoneSurfaceVariant
                        ) {
                            Text(
                                text = strat.categoryTag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        strat.yieldText?.takeIf { it.isNotBlank() }?.let { y ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ParchmentGoldContainer.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = y,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = strat.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = CharcoalOnBackground
                    )
                    Text(
                        text = strat.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = MutedSageOnSurfaceVariant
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
                                color = EmeraldPrimary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = EmeraldPrimary,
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
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("action_step_open_html_report_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = BrassSecondary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Открыть полный HTML-отчёт с автоследованиями",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun MiniMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WarmStoneSurfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, SubtleHairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSageOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = EmeraldPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
