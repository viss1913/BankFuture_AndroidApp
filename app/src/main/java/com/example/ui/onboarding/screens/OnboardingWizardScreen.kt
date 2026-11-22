package com.example.ui.onboarding.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FirstRunResponse
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.auth.components.ServerStatusPill
import com.example.ui.onboarding.DraftAsset
import com.example.ui.onboarding.DraftChild
import com.example.ui.onboarding.DraftCredit
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaAdvisorCard
import com.example.ui.onboarding.components.AthenaScripts
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import com.example.util.OnboardingFormatters

@Composable
fun OnboardingWizardScreen(
    state: OnboardingFormState,
    serverConfig: ServerConfigUiState,
    onUpdateForm: ((OnboardingFormState) -> OnboardingFormState) -> Unit,
    onFillSelf: () -> Unit,
    onBirthDateInputChange: (String) -> Unit,
    onAddChild: () -> Unit,
    onUpdateChild: (Long, (DraftChild) -> DraftChild) -> Unit,
    onChildBirthDateChange: (Long, String) -> Unit,
    onRemoveChild: (Long) -> Unit,
    onAddAsset: (String, String, String) -> Unit,
    onUpdateAsset: (Long, (DraftAsset) -> DraftAsset) -> Unit,
    onRemoveAsset: (Long) -> Unit,
    onAddCredit: (String, String, String) -> Unit,
    onUpdateCredit: (Long, (DraftCredit) -> DraftCredit) -> Unit,
    onRemoveCredit: (Long) -> Unit,
    goalsCallbacks: GoalsFlowCallbacks,
    reserveCallbacks: ReserveStepCallbacks,
    lifeProtectionCallbacks: LifeProtectionStepCallbacks,
    onSelectQuestionnaireOption: (String, String) -> Unit,
    onSelectRiskLevel: (String) -> Unit,
    onPrevStep: () -> Unit,
    onSkipStep: () -> Unit,
    onNextStep: () -> Unit,
    onSubmitFirstRun: () -> Unit,
    onFinishResult: () -> Unit,
    onCancelVoluntary: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenServerConfig: () -> Unit
) {
    val result = state.firstRunResult
    if (result != null) {
        FirstRunResultScreen(
            result = result,
            clientName = "${state.firstName} ${state.lastName}".trim().ifBlank { "Новый клиент" },
            onContinueToWorkspace = onFinishResult
        )
        return
    }

    BackHandler(enabled = state.step > 1 || state.isVoluntaryLaunch) {
        if (state.step > 1) {
            onPrevStep()
        } else if (state.isVoluntaryLaunch) {
            onCancelVoluntary()
        }
    }

    val step1Subtitle = when {
        !state.isVoluntaryLaunch && state.knowledgeStatus?.hasName == true && state.knowledgeStatus.hasGender ->
            "Уточним возраст и дату рождения"
        !state.isVoluntaryLaunch && state.knowledgeStatus?.hasName == true ->
            "Пол и возраст"
        else -> "Имя, пол и возраст"
    }

    val partnerGenitive = when (state.gender) {
        "male" -> "супруги"
        "female" -> "супруга"
        else -> "супруга / партнёра"
    }

    val stepMetadata = when (state.step) {
        1 -> "АНКЕТА • 1 ИЗ 6" to ("Знакомство" to step1Subtitle)
        2 -> "АНКЕТА • 2 ИЗ 6" to ("Семья и дети" to "Семейное положение и состав семьи")
        3 -> "АНКЕТА • 3 ИЗ 6" to (
            "Доходы семьи" to if (state.hasSpouse) {
                "Ваш ежемесячный доход и доход $partnerGenitive"
            } else {
                "Ваш среднемесячный доход"
            }
        )
        4 -> "АНКЕТА • 4 ИЗ 6" to ("Расходы семьи" to "Категории трат • можно пропустить")
        5 -> "АНКЕТА • 5 ИЗ 6" to ("Кредиты" to "Текущие обязательства • можно пропустить")
        6 -> "АНКЕТА • 6 ИЗ 6" to ("Недвижимость" to "Квартиры, дома и земельные участки • можно пропустить")
        7 -> {
            val subSubtitle = when (state.goalFlowSubStep) {
                GoalFlowSubStep.AI_SUGGESTIONS -> "Умный подбор целей по вашей анкете"
                GoalFlowSubStep.CATALOG -> "Выбор дополнительных целей из каталога"
                GoalFlowSubStep.EDIT_GOAL -> "Настройка параметров выбранной цели"
                GoalFlowSubStep.SUMMARY -> "Приоритизация и проверка списка целей"
            }
            "ЦЕЛИ СЕМЬИ" to ("Финансовые цели" to subSubtitle)
        }
        8 -> "КАПИТАЛ СЕМЬИ" to ("Денежный капитал" to "Кэш, вклады, накопительные счета и инвестиции • можно пропустить")
        9 -> "ФИНРЕЗЕРВ" to ("Финансовый резерв" to "Ликвидная подушка безопасности по вашему капиталу")
        10 -> "ЗАЩИТА СЕМЬИ" to ("Защита жизни и здоровья" to "Страховой лимит от профицита семьи • можно пропустить")
        else -> "РАСЧЁТ ПФП" to ("Риск-профиль" to "Комфортная стратегия инвестирования")
    }

    val progress by animateFloatAsState(
        targetValue = if (state.step <= 6) {
            state.step.toFloat() / 6f
        } else {
            state.step.toFloat() / state.totalSteps.toFloat()
        },
        animationSpec = tween(durationMillis = 280),
        label = "onboarding_progress"
    )

    val canSkipCurrentStep = state.step in setOf(4, 5, 6, 8, 9, 10)
    val athenaMessage = AthenaScripts.messageForStep(state)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.step > 1 || state.isVoluntaryLaunch) {
                        OutlinedButton(
                            onClick = {
                                if (state.step > 1) onPrevStep() else onCancelVoluntary()
                            },
                            enabled = !state.isSubmitting,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("onboarding_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Назад",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.step > 1) "Назад" else "Отмена")
                        }
                    }

                    if (canSkipCurrentStep) {
                        TextButton(
                            onClick = onSkipStep,
                            enabled = !state.isSubmitting,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("onboarding_skip_btn")
                        ) {
                            Text("Пропустить")
                        }
                    }

                    Button(
                        onClick = {
                            if (state.step < state.totalSteps) onNextStep() else onSubmitFirstRun()
                        },
                        enabled = !state.isSubmitting,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("onboarding_next_or_submit_btn")
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else if (state.step < state.totalSteps) {
                            val nextLabel = when {
                                state.step == 6 -> "К целям"
                                state.step == 7 -> when (state.goalFlowSubStep) {
                                    GoalFlowSubStep.AI_SUGGESTIONS -> if (state.goals.isNotEmpty()) "К списку (${state.goals.size})" else "Каталог"
                                    GoalFlowSubStep.CATALOG -> "К списку (${state.goals.size})"
                                    GoalFlowSubStep.EDIT_GOAL -> "Сохранить цель"
                                    GoalFlowSubStep.SUMMARY -> if (state.hasCapitalPreserveGoal) "К финрезерву" else "К капиталу"
                                }
                                state.step == 8 -> "К финрезерву"
                                state.step == 9 -> {
                                    if (LifeProtectionAdvisor.calculateRecommendation(state).isEligible) {
                                        "К защите жизни"
                                    } else {
                                        "К риск-профилю"
                                    }
                                }
                                state.step == 10 -> "К риск-профилю"
                                else -> "Далее"
                            }
                            Text(
                                text = nextLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Рассчитать ПФП",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Emerald Executive Top Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0A3025), Color(0xFF0E3B2E))
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FAMILY OFFICE • ${stepMetadata.first}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE5BE6D)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ServerStatusPill(
                                serverConfig = serverConfig,
                                onClick = onOpenServerConfig
                            )
                            Surface(
                                onClick = onOpenProfile,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_open_profile_btn")
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "Профиль кабинета",
                                        tint = Color(0xFFFAF9F5)
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stepMetadata.second.first,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color(0xFFFAF9F5)
                        )
                        Text(
                            text = stepMetadata.second.second,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD5DFDA)
                        )
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Color(0xFFE5BE6D),
                        trackColor = Color.White.copy(alpha = 0.18f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AthenaAdvisorCard(
                        step = state.step,
                        message = athenaMessage
                    )

                    InlineFeedbackBanner(message = state.errorMessage)

                    AnimatedContent(
                        targetState = state.step,
                        label = "onboarding_step_content"
                    ) { currentStep ->
                        when (currentStep) {
                            1 -> OnboardingStep1IntroScreen(
                                state = state,
                                onUpdateForm = onUpdateForm,
                                onBirthDateInputChange = onBirthDateInputChange
                            )
                            2 -> OnboardingStep2FamilyScreen(
                                state = state,
                                onUpdateForm = onUpdateForm,
                                onAddChild = onAddChild,
                                onUpdateChild = onUpdateChild,
                                onChildBirthDateChange = onChildBirthDateChange,
                                onRemoveChild = onRemoveChild
                            )
                            3 -> OnboardingStep3BudgetScreen(
                                state = state,
                                onUpdateForm = onUpdateForm
                            )
                            4 -> OnboardingStep4ExpensesScreen(
                                state = state,
                                onUpdateForm = onUpdateForm
                            )
                            5 -> OnboardingStep4CreditsScreen(
                                state = state,
                                onAddCredit = onAddCredit,
                                onUpdateCredit = onUpdateCredit,
                                onRemoveCredit = onRemoveCredit
                            )
                            6 -> OnboardingStep5RealEstateScreen(
                                state = state,
                                onAddAsset = onAddAsset,
                                onUpdateAsset = onUpdateAsset,
                                onRemoveAsset = onRemoveAsset
                            )
                            7 -> OnboardingStep6GoalsScreen(
                                state = state,
                                callbacks = goalsCallbacks
                            )
                            8 -> OnboardingStep8CapitalScreen(
                                state = state,
                                onUpdateForm = onUpdateForm
                            )
                            9 -> OnboardingStep9ReserveScreen(
                                state = state,
                                callbacks = reserveCallbacks
                            )
                            10 -> OnboardingStep10LifeProtectionScreen(
                                state = state,
                                callbacks = lifeProtectionCallbacks
                            )
                            else -> OnboardingStep5RiskAndRun(
                                state = state,
                                onSelectQuestionnaireOption = onSelectQuestionnaireOption,
                                onSelectRiskLevel = onSelectRiskLevel
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FirstRunResultScreen(
    result: FirstRunResponse,
    clientName: String,
    onContinueToWorkspace: () -> Unit
) {
    val calc = result.calculation
    val totalCapital = calc?.summary?.totalCapital ?: 0.0
    val totalBenefit = calc?.summary?.totalStateBenefit
        ?: calc?.summary?.taxBenefitsSummary?.totals?.totalStateBenefits
        ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A3025), Color(0xFF0E3B2E))
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF9DF0D4),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "ПЕРСОНАЛЬНЫЙ ФИНАНСОВЫЙ ПЛАН ГОТОВ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE5BE6D)
                    )
                }
                Text(
                    text = clientName,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color(0xFFFAF9F5)
                )
                Text(
                    text = "Карточка клиента #${result.clientId ?: "—"} сохранена на платформе Family Office.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD5DFDA)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "СОВОКУПНЫЙ ПРОГНОЗНЫЙ КАПИТАЛ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        )
                        Text(
                            text = OnboardingFormatters.formatRub(totalCapital),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        if (totalBenefit > 0.0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
                            Text(
                                text = "Налоговые вычеты и господдержка: +${OnboardingFormatters.formatRub(totalBenefit)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFF6D58E)
                            )
                        }
                    }
                }

                calc?.goals.orEmpty().forEachIndexed { idx, goal ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = goal.goalName ?: "Цель #${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                goal.summary?.status?.let { status ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (status.equals("OK", ignoreCase = true)) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (status.equals("OK", ignoreCase = true)) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            val endCap = goal.summary?.projectedCapitalAtEnd
                                ?: goal.summary?.totalCapitalAtEnd
                                ?: goal.passiveIncomeCalculation?.requiredCapital
                            if (endCap != null) {
                                ResultMetricRow("Капитал к концу срока", OnboardingFormatters.formatRub(endCap))
                            }
                            goal.summary?.monthlyReplenishment?.let { monthly ->
                                ResultMetricRow("Рекомендуемый взнос/мес", OnboardingFormatters.formatRub(monthly))
                            }
                            val yieldPct = goal.summary?.accumulationYieldPercent
                                ?: goal.summary?.portfolioYieldAnnual
                                ?: goal.passiveIncomeCalculation?.yieldPercent
                            if (yieldPct != null) {
                                ResultMetricRow("Доходность портфеля", OnboardingFormatters.formatPercent(yieldPct))
                            }
                            goal.details?.portfolioName?.let { pName ->
                                ResultMetricRow("Портфель", pName)
                            }
                            if (!goal.error.isNullOrBlank()) {
                                InlineFeedbackBanner(message = goal.error)
                            }
                        }
                    }
                }

                Button(
                    onClick = onContinueToWorkspace,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("first_run_continue_btn")
                ) {
                    Text(
                        text = "Перейти в кабинет Family Office",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
