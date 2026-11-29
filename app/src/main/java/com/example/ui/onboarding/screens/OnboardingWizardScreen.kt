package com.example.ui.onboarding.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FirstRunResponse
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.DraftAsset
import com.example.ui.onboarding.DraftChild
import com.example.ui.onboarding.DraftCredit
import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.components.AthenaAdvisorCard
import com.example.ui.onboarding.components.AthenaPlanCalculationLoader
import com.example.ui.onboarding.components.AthenaScripts
import com.example.ui.onboarding.components.rememberAthenaChoreography
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.theme.AlabasterBackground
import com.example.ui.theme.BrassSecondary
import com.example.ui.theme.EditorialBotanicalCanvas
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IvoryOnPrimary
import com.example.ui.theme.MutedSageOnSurfaceVariant
import com.example.ui.theme.PureCardSurface
import com.example.ui.theme.SubtleHairlineOutline
import com.example.ui.theme.WarmStoneSurfaceVariant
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
    onSelectRiskQuestionIndex: (Int) -> Unit = {},
    onReopenRiskQuestionnaire: (Int) -> Unit = {},
    onFinishRiskReview: () -> Unit = {},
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

    val partnerGenitive = when (state.gender) {
        "male" -> "супруги"
        "female" -> "супруга"
        else -> "супруга / партнёра"
    }

    val stepMetadata = when (state.step) {
        1 -> "АНКЕТА • 1 ИЗ 6" to ("Знакомство" to "Имя, пол и возраст")
        2 -> "АНКЕТА • 2 ИЗ 6" to ("Семья и дети" to "Семейное положение и состав семьи")
        3 -> "АНКЕТА • 3 ИЗ 6" to (
            "Доходы семьи" to if (state.hasSpouse) {
                "Ваш ежемесячный доход и доход $partnerGenitive"
            } else {
                "Ваш среднемесячный доход"
            }
        )
        4 -> "АНКЕТА • 4 ИЗ 6" to ("Расходы семьи" to "Регулярные траты семьи")
        5 -> "АНКЕТА • 5 ИЗ 6" to ("Кредиты" to "Текущие обязательства")
        6 -> "АНКЕТА • 6 ИЗ 6" to ("Недвижимость" to "Квартиры, дома и земельные участки")
        7 -> {
            val subSubtitle = when (state.goalFlowSubStep) {
                GoalFlowSubStep.AI_SUGGESTIONS -> "Умный подбор целей"
                GoalFlowSubStep.CATALOG -> "Главные цели"
                GoalFlowSubStep.EDIT_GOAL -> "Параметры цели"
                GoalFlowSubStep.SUMMARY -> "Список целей"
            }
            "ЦЕЛИ СЕМЬИ" to ("Финансовые цели" to subSubtitle)
        }
        8 -> "КАПИТАЛ СЕМЬИ" to ("Денежный капитал" to "Кэш, вклады и инвестиции")
        9 -> "ФИНРЕЗЕРВ" to ("Финансовый резерв" to "Ликвидная подушка безопасности")
        10 -> "ЗАЩИТА СЕМЬИ" to ("Защита жизни" to "Финансовая опора вашей семьи")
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

    val step1ShowsNameInputs = state.isVoluntaryLaunch || state.knowledgeStatus?.hasName != true
    val athenaBody = if (state.step == 1) {
        if (step1ShowsNameInputs) {
            "Подскажите ваше имя, пол и дату рождения — это поможет рассчитать горизонт накоплений и подобрать стратегию для вашей семьи."
        } else {
            "Это поможет рассчитать горизонт накоплений, пенсионные цели и подобрать комфортную стратегию для вашей семьи."
        }
    } else {
        AthenaScripts.conciseBodyForStep(state)
    }
    val choreographyKey = if (state.step == 7) {
        if (state.goalFlowSubStep == GoalFlowSubStep.AI_SUGGESTIONS) {
            "7:AI:${state.currentSuggestionIndex}"
        } else {
            "7:${state.goalFlowSubStep}"
        }
    } else {
        state.step.toString()
    }
    val choreography = rememberAthenaChoreography(
        transitionKey = choreographyKey,
        message = athenaBody,
        isExternalThinking = state.isSubmitting || state.isLoadingQuestionnaire,
        thinkingDurationMs = if (state.step == 11) 550L else 750L,
        pauseAfterTextMs = 260L
    )
    val isStep1 = state.step == 1
    val isStep2 = state.step == 2
    val isStep3 = state.step == 3
    val isStep4 = state.step == 4
    val isStep5 = state.step == 5
    val isStep6 = state.step == 6
    val isStep7 = state.step == 7
    val isStep8 = state.step == 8
    var showZeroExpensesConfirmDialog by remember { mutableStateOf(false) }
    val ctaRevealAlpha by animateFloatAsState(
        targetValue = if (choreography.isUiVisible || state.isSubmitting) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "bottom_cta_reveal"
    )
    val isPrimaryButtonVisuallyActive = when {
        !choreography.isUiVisible -> false
        isStep1 -> state.isStep1Ready && !state.isSubmitting
        isStep2 -> state.isStep2Ready && !state.isSubmitting
        isStep3 -> state.isStep3Ready && !state.isSubmitting
        isStep4 || isStep5 || isStep6 || isStep7 || isStep8 -> !state.isSubmitting
        else -> !state.isSubmitting
    }
    val isPrimaryButtonEnabled = if (isStep3 || isStep4 || isStep5 || isStep6 || isStep7 || isStep8) {
        choreography.isUiVisible && !state.isSubmitting
    } else {
        isPrimaryButtonVisuallyActive
    }

    EditorialBotanicalCanvas(
        modifier = Modifier.fillMaxSize(),
        showLeaf = isStep1
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                Surface(
                    color = AlabasterBackground.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                    shadowElevation = 6.dp
                ) {
                    val hideBottomNextOnGoalSuggestion = state.step == 7 &&
                        state.goalFlowSubStep == GoalFlowSubStep.AI_SUGGESTIONS &&
                        state.goalSuggestions.getOrNull(state.currentSuggestionIndex) != null
                    val hideBottomPrimaryAction = hideBottomNextOnGoalSuggestion ||
                        state.step == 9 ||
                        state.step == 10 ||
                        state.step == 11

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        AnimatedVisibility(
                            visible = isStep4 && choreography.isUiVisible,
                            enter = fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                                expandVertically(tween(320, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(120))
                        ) {
                            PinnedExpensesTotalBar(state = state)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        val compactBackBtn = LocalDensity.current.fontScale >= 1.3f
                        if (state.step > 1 || state.isVoluntaryLaunch) {
                            OutlinedButton(
                                onClick = {
                                    if (state.step > 1) onPrevStep() else onCancelVoluntary()
                                },
                                enabled = !state.isSubmitting,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = PureCardSurface,
                                    contentColor = EmeraldPrimary
                                ),
                                border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                                contentPadding = PaddingValues(
                                    horizontal = if (compactBackBtn) 16.dp else 18.dp,
                                    vertical = 10.dp
                                ),
                                modifier = Modifier
                                    .heightIn(min = 54.dp)
                                    .testTag("onboarding_prev_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (state.step > 1) "Назад" else "Отмена",
                                    modifier = Modifier.size(18.dp)
                                )
                                if (!compactBackBtn) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (state.step > 1) "Назад" else "Отмена",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (!hideBottomPrimaryAction) {
                            Button(
                                onClick = {
                                    if (isStep4 && state.expenseCategoriesTotal <= 0.0) {
                                        showZeroExpensesConfirmDialog = true
                                    } else if (state.step < state.totalSteps) {
                                        onNextStep()
                                    } else {
                                        onSubmitFirstRun()
                                    }
                                },
                                enabled = isPrimaryButtonEnabled,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPrimaryButtonVisuallyActive) {
                                        EmeraldPrimary
                                    } else {
                                        EmeraldPrimary.copy(alpha = 0.22f)
                                    },
                                    contentColor = if (isPrimaryButtonVisuallyActive) {
                                        IvoryOnPrimary
                                    } else {
                                        EmeraldPrimary.copy(alpha = 0.50f)
                                    },
                                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.22f),
                                    disabledContentColor = EmeraldPrimary.copy(alpha = 0.50f)
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = if (isPrimaryButtonVisuallyActive) 4.dp else 0.dp,
                                    pressedElevation = if (isPrimaryButtonVisuallyActive) 1.dp else 0.dp,
                                    disabledElevation = 0.dp
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .graphicsLayer {
                                        alpha = ctaRevealAlpha
                                        translationY = (1f - ctaRevealAlpha) * 18f
                                    }
                                    .testTag("onboarding_next_or_submit_btn")
                            ) {
                                if (state.isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = IvoryOnPrimary
                                    )
                                } else if (state.step < state.totalSteps) {
                                    Text(
                                        text = "Далее",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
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
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        ) { innerPadding ->
            val wizardScrollState = rememberScrollState()
            var scrollContentCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
            LaunchedEffect(state.step) {
                wizardScrollState.scrollTo(0)
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(wizardScrollState)
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .onGloballyPositioned { coords ->
                                scrollContentCoords = coords
                            }
                            .then(
                                if (isStep1) {
                                    Modifier.heightIn(min = viewportHeight)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(top = 6.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(if (state.step == 11) 8.dp else 12.dp)
                    ) {
                        // Clean header: empty left on Steps 1-8 (no duplicate back button), profile icon on right
                        val showHeaderBack = !isStep2 && !isStep3 && !isStep4 && !isStep5 && !isStep6 && !isStep7 && !isStep8 && (state.step > 1 || state.isVoluntaryLaunch)
                        val showTopProgress = !isStep1 && !isStep2 && !isStep3 && !isStep4 && !isStep5 && !isStep6 && !isStep7 && !isStep8
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showHeaderBack) {
                                Surface(
                                    onClick = {
                                        if (state.step > 1) onPrevStep() else onCancelVoluntary()
                                    },
                                    enabled = !state.isSubmitting,
                                    shape = CircleShape,
                                    color = WarmStoneSurfaceVariant.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, SubtleHairlineOutline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("onboarding_header_back_btn")
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Назад",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.size(36.dp))
                            }

                            if (showTopProgress) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = EmeraldPrimary,
                                    trackColor = SubtleHairlineOutline
                                )
                            }

                            Surface(
                                onClick = onOpenProfile,
                                shape = CircleShape,
                                color = WarmStoneSurfaceVariant.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, SubtleHairlineOutline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_open_profile_btn")
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "Профиль кабинета",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (isStep1) {
                            val topStep1Space = ((viewportHeight - 430.dp) * 0.20f).coerceIn(12.dp, 44.dp)
                            val cardGap = ((viewportHeight - 430.dp) * 0.26f).coerceIn(24.dp, 56.dp)
                            Spacer(modifier = Modifier.height(topStep1Space))
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep1IntroScreen(
                                state = state,
                                onUpdateForm = onUpdateForm,
                                onBirthDateInputChange = onBirthDateInputChange,
                                onSubmitNext = onNextStep,
                                questionToCardSpacing = cardGap,
                                choreography = choreography
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        } else if (isStep2) {
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep2FamilyScreen(
                                state = state,
                                onUpdateForm = onUpdateForm,
                                onAddChild = onAddChild,
                                onUpdateChild = onUpdateChild,
                                onChildBirthDateChange = onChildBirthDateChange,
                                onRemoveChild = onRemoveChild,
                                scrollState = wizardScrollState,
                                scrollContentCoords = scrollContentCoords,
                                choreography = choreography
                            )
                        } else if (isStep3) {
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep3BudgetScreen(
                                state = state,
                                onUpdateForm = onUpdateForm,
                                onSubmitNext = onNextStep,
                                scrollState = wizardScrollState,
                                scrollContentCoords = scrollContentCoords,
                                choreography = choreography
                            )
                        } else if (isStep4) {
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep4ExpensesScreen(
                                state = state,
                                onUpdateForm = onUpdateForm,
                                scrollState = wizardScrollState,
                                scrollContentCoords = scrollContentCoords,
                                choreography = choreography
                            )
                        } else if (isStep5) {
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep4CreditsScreen(
                                state = state,
                                onAddCredit = onAddCredit,
                                onUpdateCredit = onUpdateCredit,
                                onRemoveCredit = onRemoveCredit,
                                choreography = choreography
                            )
                        } else if (isStep6) {
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep5RealEstateScreen(
                                state = state,
                                onAddAsset = onAddAsset,
                                onUpdateAsset = onUpdateAsset,
                                onRemoveAsset = onRemoveAsset,
                                choreography = choreography
                            )
                        } else if (isStep7) {
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep6GoalsScreen(
                                state = state,
                                callbacks = goalsCallbacks,
                                choreography = choreography
                            )
                        } else if (isStep8) {
                            InlineFeedbackBanner(message = state.errorMessage)
                            OnboardingStep8CapitalScreen(
                                state = state,
                                onUpdateForm = onUpdateForm,
                                choreography = choreography
                            )
                        } else {
                            // Athena message positioned cleanly at the top for steps 2..11
                            val externalThinkingLabel = when {
                                state.isSubmitting -> "Афина рассчитывает финансовый план"
                                state.isLoadingQuestionnaire -> "Афина загружает риск-анкету"
                                else -> null
                            }
                            AthenaAdvisorCard(
                                step = state.step,
                                message = athenaBody,
                                displayHeadline = stepMetadata.second.first,
                                displayLead = null,
                                isIntroStep = false,
                                compact = state.step == 11,
                                isExternalThinking = state.isSubmitting || state.isLoadingQuestionnaire,
                                thinkingLabel = externalThinkingLabel,
                                choreographyState = choreography
                            )

                            InlineFeedbackBanner(message = state.errorMessage)
                            if (state.step == 11 && !state.errorMessage.isNullOrBlank() && !state.isSubmitting) {
                                Button(
                                    onClick = onSubmitFirstRun,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = IvoryOnPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("risk_retry_submit_btn")
                                ) {
                                    Text(
                                        text = "Повторить расчёт плана",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = choreography.isUiVisible,
                                enter = fadeIn(
                                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                                ) + slideInVertically(
                                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                                    initialOffsetY = { fullHeight -> (fullHeight / 10).coerceAtLeast(32) }
                                ) + expandVertically(
                                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                                    expandFrom = Alignment.Top
                                ),
                                exit = fadeOut(animationSpec = tween(durationMillis = 150))
                            ) {
                                AnimatedContent(
                                    targetState = state.step,
                                    label = "onboarding_step_content"
                                ) { currentStep ->
                                    when (currentStep) {
                                        1 -> Spacer(modifier = Modifier.height(0.dp))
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
                                    onSelectRiskQuestionIndex = onSelectRiskQuestionIndex,
                                    onReopenRiskQuestionnaire = onReopenRiskQuestionnaire,
                                    onFinishRiskReview = onFinishRiskReview
                                )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (showZeroExpensesConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showZeroExpensesConfirmDialog = false },
                containerColor = PureCardSurface,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.ui.onboarding.components.AthenaLeafSeal(size = 24.dp)
                        Text(
                            text = "Расходы не указаны",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldPrimary
                        )
                    }
                },
                text = {
                    Text(
                        text = "Расходы не указаны — учтём их как 0 ₽ при расчёте плана. Продолжить?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                dismissButton = {
                    TextButton(
                        onClick = { showZeroExpensesConfirmDialog = false },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("zero_expenses_fill_btn")
                    ) {
                        Text(
                            text = "Указать расходы",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showZeroExpensesConfirmDialog = false
                            onNextStep()
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = IvoryOnPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("zero_expenses_continue_btn")
                    ) {
                        Text(
                            text = "Продолжить",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = state.isSubmitting,
            enter = fadeIn(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize()
        ) {
            AthenaPlanCalculationLoader(
                firstName = state.greetingFirstName.orEmpty(),
                goalsCount = state.goals.size,
                hasReserve = !state.reserveDeclined && state.reserveAmount > 0.0,
                hasLifeProtection = !state.lifeProtectionDeclined && state.lifeProtectionAmount > 0.0,
                expectedDurationMs = state.submittingDurationMs
            )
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

    val resultChoreography = rememberAthenaChoreography(
        transitionKey = "result_${result.clientId ?: clientName}",
        message = "Ваш персональный финансовый план готов. Проверьте прогноз капитала, налоговые льготы и параметры каждой цели.",
        thinkingDurationMs = 900L,
        pauseAfterTextMs = 1000L
    )

    EditorialBotanicalCanvas(
        modifier = Modifier.fillMaxSize(),
        showLeaf = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "ПЕРСОНАЛЬНЫЙ ФИНАНСОВЫЙ ПЛАН ГОТОВ",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassSecondary
                    )
                }

                AthenaAdvisorCard(
                    step = 12,
                    message = "Ваш персональный финансовый план готов. Карточка клиента #${result.clientId ?: "—"} сохранена на платформе Family Office.",
                    displayHeadline = clientName,
                    thinkingLabel = "Афина формирует итоговый отчёт",
                    choreographyState = resultChoreography
                )

                AnimatedVisibility(
                    visible = resultChoreography.isUiVisible,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                    ) + slideInVertically(
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                        initialOffsetY = { (it / 10).coerceAtLeast(32) }
                    ) + expandVertically(
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.Top
                    )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = EmeraldPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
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
                                    color = IvoryOnPrimary
                                )
                                if (totalBenefit > 0.0) {
                                    HorizontalDivider(color = IvoryOnPrimary.copy(alpha = 0.2f))
                                    Text(
                                        text = "Налоговые вычеты и господдержка: +${OnboardingFormatters.formatRub(totalBenefit)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFFF6D58E)
                                    )
                                }
                            }
                        }

                        val resolvedRisk = result.riskProfileResult
                        val resolvedExplanation = result.riskProfileExplanation ?: resolvedRisk?.explanation
                        if (resolvedRisk != null || resolvedExplanation != null) {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = PureCardSurface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, SubtleHairlineOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("first_run_risk_summary_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "ИТОГОВЫЙ РИСК-ПРОФИЛЬ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassSecondary
                                    )
                                    val riskCode = resolvedRisk?.riskProfileExtended ?: resolvedRisk?.riskProfile
                                    if (!riskCode.isNullOrBlank()) {
                                        Text(
                                            text = com.example.ui.onboarding.risk.RiskProfileAdvisor.labelRu(riskCode),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = EmeraldPrimary
                                        )
                                    }
                                    val scoreParts = buildList {
                                        resolvedRisk?.baseScore?.let { add("Ёмкость: ${String.format(java.util.Locale.US, "%.2f", it)}") }
                                        resolvedRisk?.behaviorScore?.let { add("Поведение: ${String.format(java.util.Locale.US, "%.2f", it)}") }
                                        resolvedRisk?.finalScore?.let { add("Итог: ${String.format(java.util.Locale.US, "%.2f", it)}") }
                                    }
                                    if (scoreParts.isNotEmpty()) {
                                        Text(
                                            text = scoreParts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    resolvedExplanation?.summary?.takeIf { it.isNotBlank() }?.let { summaryTxt ->
                                        Text(
                                            text = summaryTxt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (resolvedExplanation?.keyFactors?.isNotEmpty() == true) {
                                        resolvedExplanation.keyFactors.forEach { factor ->
                                            Text(
                                                text = "• $factor",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    resolvedExplanation?.caution?.takeIf { it.isNotBlank() }?.let { caution ->
                                        Text(
                                            text = caution,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        calc?.goals.orEmpty().forEachIndexed { idx, goal ->
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = PureCardSurface.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, SubtleHairlineOutline),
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
                                                shape = RoundedCornerShape(999.dp),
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
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    val isIncomeGoal = PortfolioAnalytics.isIncomeStreamGoal(goal)
                                    if (isIncomeGoal) {
                                        val futureIncome = PortfolioAnalytics.effectiveDesiredMonthlyIncomeFuture(goal)
                                        if (futureIncome != null && futureIncome > 0.0) {
                                            ResultMetricRow("Доход с инфляцией", "${OnboardingFormatters.formatRub(futureIncome)}/мес")
                                        }
                                    } else {
                                        val costWithInfl = goal.financials?.costWithInflation
                                            ?: goal.summary?.targetAmountFuture
                                        if (costWithInfl != null && costWithInfl > 0.0) {
                                            ResultMetricRow("Стоимость с инфляцией", OnboardingFormatters.formatRub(costWithInfl))
                                        }
                                    }
                                    val endCap = PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)
                                    if (endCap > 0.0) {
                                        ResultMetricRow("Капитал к концу срока", OnboardingFormatters.formatRub(endCap))
                                    }
                                    val monthly = goal.financials?.recommendedReplenishment
                                        ?: goal.summary?.monthlyReplenishment
                                    if (monthly != null) {
                                        ResultMetricRow("Рекомендуемый взнос/мес", OnboardingFormatters.formatRub(monthly))
                                    }
                                    val gap = goal.financials?.capitalGap
                                    if (gap != null && gap > 0.0) {
                                        ResultMetricRow("Нехватка капитала (GAP)", OnboardingFormatters.formatRub(gap))
                                    }
                                    val yieldPct = goal.financials?.portfolioYieldAnnualPercent
                                        ?: goal.summary?.accumulationYieldPercent
                                        ?: goal.summary?.portfolioYieldAnnual
                                        ?: goal.passiveIncomeCalculation?.yieldPercent
                                    if (yieldPct != null) {
                                        ResultMetricRow("Доходность портфеля", OnboardingFormatters.formatPercent(yieldPct))
                                    }
                                    val pdsTotal = goal.pdsCofinancing?.totalCofinancingWithInvestment
                                    if (pdsTotal != null && pdsTotal > 0.0) {
                                        ResultMetricRow("Софинансирование ПДС (с инвест.)", "+${OnboardingFormatters.formatRub(pdsTotal)}")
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
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = IvoryOnPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("first_run_continue_btn")
                        ) {
                            Text(
                                text = "Перейти в кабинет Family Office",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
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
