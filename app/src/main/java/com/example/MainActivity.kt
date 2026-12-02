package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.firebase.configureAppCheck
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.SessionState
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.auth.components.ServerConfigBottomSheet
import com.example.ui.auth.screens.AgentProfileScreen
import com.example.ui.auth.screens.AgentRegisterScreen
import com.example.ui.auth.screens.FamilyOfficeRegisterScreen
import com.example.ui.auth.screens.InviteActivationScreen
import com.example.ui.auth.screens.LoginScreen
import com.example.ui.auth.screens.PartnerWizardScreen
import com.example.notifications.MonthlyCheckInNotifier
import com.example.ui.dashboard.AthenaChatCallbacks
import com.example.ui.dashboard.ClientPfpDashboardScreen
import com.example.ui.dashboard.DashboardBottomTab
import com.example.ui.dashboard.MoreSubScreen
import com.example.ui.dashboard.PortfolioSubTab
import com.example.ui.dashboard.budget.MonthlyCheckInCallbacks
import com.example.ui.dashboard.budget.MonthlyCheckInStep
import com.example.ui.dashboard.budget.MonthlyCheckInViewModel
import com.example.ui.dashboard.chat.AthenaChatViewModel
import com.example.ui.dashboard.review.ReviewWizardCallbacks
import com.example.data.local.SessionPreferences
import com.example.ui.onboarding.OnboardingViewModel
import com.example.ui.onboarding.WorkspaceLoadState
import com.example.ui.onboarding.components.DesignConceptsGalleryOverlay
import com.example.ui.onboarding.screens.FamilyOfficeWorkspaceScreen
import com.example.ui.onboarding.screens.GoalsFlowCallbacks
import com.example.ui.onboarding.screens.OnboardingWizardScreen
import com.example.ui.onboarding.screens.ReserveStepCallbacks
import com.example.ui.theme.LocalQuestionnaireStyle
import com.example.ui.theme.LocalQuestionnaireTokens
import com.example.ui.theme.PfpAgentTheme
import com.example.ui.theme.QuestionnaireStyleTokens
import com.example.ui.theme.QuestionnaireVisualStyle
import kotlinx.coroutines.launch

object AuthRoutes {
    const val ROUTE_SPLASH = "splash"
    const val ROUTE_LOGIN = "login"
    const val ROUTE_REGISTER_AGENT = "register_agent"
    const val ROUTE_REGISTER_FO = "register_family_office"
    const val ROUTE_ACTIVATE_INVITE = "activate_invite"
    const val ROUTE_PARTNER_WIZARD = "partner_wizard"
    const val ROUTE_WORKSPACE_CHECK = "workspace_check"
    const val ROUTE_CLIENT_ONBOARDING = "client_onboarding"
    const val ROUTE_WORKSPACE = "workspace"
    const val ROUTE_CLIENT_DASHBOARD = "client_dashboard"
    const val ROUTE_AGENT_PROFILE = "agent_profile"
}

class MainActivity : ComponentActivity() {
    private val openMonthlyCheckInRequest = mutableStateOf(false)
    private val pendingInviteTokenRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        handleIncomingIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            PfpAgentTheme {
                PfpAgentApp(
                    pendingOpenMonthlyCheckIn = openMonthlyCheckInRequest.value,
                    onConsumeOpenMonthlyCheckIn = { openMonthlyCheckInRequest.value = false },
                    pendingInviteToken = pendingInviteTokenRequest.value,
                    onConsumePendingInviteToken = { pendingInviteTokenRequest.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(MonthlyCheckInNotifier.EXTRA_OPEN_MONTHLY_CHECKIN, false)) {
            openMonthlyCheckInRequest.value = true
        }
        val uri = intent.data
        val tokenFromUri = uri?.getQueryParameter("invite")?.takeIf { it.isNotBlank() }
            ?: uri?.getQueryParameter("token")?.takeIf { it.isNotBlank() }
        val tokenFromExtra = intent.getStringExtra("invite_token")?.takeIf { it.isNotBlank() }
        val resolvedToken = tokenFromUri ?: tokenFromExtra
        if (!resolvedToken.isNullOrBlank()) {
            pendingInviteTokenRequest.value = resolvedToken
        }
    }
}

@Composable
fun PfpAgentApp(
    pendingOpenMonthlyCheckIn: Boolean = false,
    onConsumeOpenMonthlyCheckIn: () -> Unit = {},
    pendingInviteToken: String? = null,
    onConsumePendingInviteToken: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(),
    onboardingViewModel: OnboardingViewModel = viewModel(),
    athenaChatViewModel: AthenaChatViewModel = viewModel(),
    monthlyCheckInViewModel: MonthlyCheckInViewModel = viewModel()
) {
    val navController = rememberNavController()
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val serverConfig by authViewModel.serverConfig.collectAsStateWithLifecycle()
    val loginForm by authViewModel.loginForm.collectAsStateWithLifecycle()
    val forgotPasswordForm by authViewModel.forgotPasswordForm.collectAsStateWithLifecycle()
    val agentRegForm by authViewModel.agentRegisterForm.collectAsStateWithLifecycle()
    val foRegForm by authViewModel.foRegisterForm.collectAsStateWithLifecycle()
    val inviteForm by authViewModel.inviteForm.collectAsStateWithLifecycle()
    val partnerWizardForm by authViewModel.partnerWizardForm.collectAsStateWithLifecycle()
    val isRefreshingProfile by authViewModel.isRefreshingProfile.collectAsStateWithLifecycle()

    val workspaceState by onboardingViewModel.workspaceState.collectAsStateWithLifecycle()
    val onboardingForm by onboardingViewModel.formState.collectAsStateWithLifecycle()
    val workspaceSearchQuery by onboardingViewModel.searchQuery.collectAsStateWithLifecycle()
    val dashboardState by onboardingViewModel.dashboardState.collectAsStateWithLifecycle()
    val chatState by athenaChatViewModel.uiState.collectAsStateWithLifecycle()
    val checkInState by monthlyCheckInViewModel.uiState.collectAsStateWithLifecycle()

    val appContext = LocalContext.current
    val styleScope = rememberCoroutineScope()
    val stylePreferences = remember(appContext) { SessionPreferences(appContext.applicationContext) }
    val savedStyleId by stylePreferences.questionnaireStyleFlow.collectAsStateWithLifecycle(initialValue = null)
    val activeQuestionnaireStyle = remember(savedStyleId) { QuestionnaireVisualStyle.fromId(savedStyleId) }
    val activeQuestionnaireTokens = remember(activeQuestionnaireStyle) {
        QuestionnaireStyleTokens.forStyle(activeQuestionnaireStyle)
    }
    var showDesignGallery by remember { mutableStateOf(false) }

    LaunchedEffect(dashboardState.dashboard) {
        dashboardState.dashboard?.let { dash ->
            monthlyCheckInViewModel.syncDashboardContext(dash)
        }
    }

    LaunchedEffect(pendingOpenMonthlyCheckIn, dashboardState.dashboard) {
        val dash = dashboardState.dashboard
        if (pendingOpenMonthlyCheckIn && dash != null) {
            athenaChatViewModel.closeChat()
            onboardingViewModel.selectBottomTab(DashboardBottomTab.BUDGET)
            monthlyCheckInViewModel.openCheckIn(dash, MonthlyCheckInStep.IMPORT_EXPENSES)
            onConsumeOpenMonthlyCheckIn()
        }
    }

    LaunchedEffect(sessionState) {
        when (val currentSession = sessionState) {
            is SessionState.Authenticated -> {
                onboardingViewModel.onAuthenticated(
                    profile = currentSession.profile,
                    isLocalPreview = currentSession.isLocalPreview
                )
            }
            SessionState.Unauthenticated -> {
                onboardingViewModel.reset()
            }
            else -> Unit
        }
    }

    LaunchedEffect(sessionState, workspaceState, dashboardState.isOpen, pendingInviteToken) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        when (sessionState) {
            SessionState.Loading,
            is SessionState.BootstrapError -> {
                if (currentRoute != AuthRoutes.ROUTE_SPLASH) {
                    navController.navigate(AuthRoutes.ROUTE_SPLASH) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            SessionState.Unauthenticated -> {
                if (!pendingInviteToken.isNullOrBlank()) {
                    authViewModel.applyIncomingInviteToken(pendingInviteToken)
                    onConsumePendingInviteToken()
                    navController.navigate(AuthRoutes.ROUTE_ACTIVATE_INVITE) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                } else {
                    val authFlowRoutes = setOf(
                        AuthRoutes.ROUTE_LOGIN,
                        AuthRoutes.ROUTE_REGISTER_AGENT,
                        AuthRoutes.ROUTE_REGISTER_FO,
                        AuthRoutes.ROUTE_ACTIVATE_INVITE
                    )
                    if (currentRoute !in authFlowRoutes) {
                        navController.navigate(AuthRoutes.ROUTE_LOGIN) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            }
            is SessionState.NeedsPartnerWizard -> {
                if (currentRoute != AuthRoutes.ROUTE_PARTNER_WIZARD) {
                    navController.navigate(AuthRoutes.ROUTE_PARTNER_WIZARD) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            is SessionState.Authenticated -> {
                val isViewingOverlayRoute = currentRoute == AuthRoutes.ROUTE_AGENT_PROFILE ||
                    currentRoute == AuthRoutes.ROUTE_PARTNER_WIZARD
                if (!isViewingOverlayRoute) {
                    val targetRoute = if (dashboardState.isOpen) {
                        AuthRoutes.ROUTE_CLIENT_DASHBOARD
                    } else {
                        when (workspaceState) {
                            WorkspaceLoadState.Idle,
                            WorkspaceLoadState.Loading,
                            is WorkspaceLoadState.Error -> AuthRoutes.ROUTE_WORKSPACE_CHECK
                            WorkspaceLoadState.NeedsOnboarding -> AuthRoutes.ROUTE_CLIENT_ONBOARDING
                            is WorkspaceLoadState.Ready -> AuthRoutes.ROUTE_WORKSPACE
                        }
                    }
                    if (currentRoute != targetRoute) {
                        navController.navigate(targetRoute) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalQuestionnaireStyle provides activeQuestionnaireStyle,
        LocalQuestionnaireTokens provides activeQuestionnaireTokens
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = AuthRoutes.ROUTE_SPLASH
            ) {
                composable(AuthRoutes.ROUTE_SPLASH) {
                    SessionBootstrapScreen(
                        sessionState = sessionState,
                        onRetry = authViewModel::bootstrapSession,
                        onOpenServerConfig = authViewModel::openServerConfigSheet,
                        onProceedToLogin = authViewModel::proceedToLoginFromBootstrapError
                    )
                }

                composable(AuthRoutes.ROUTE_LOGIN) {
                    LoginScreen(
                        loginState = loginForm,
                        forgotPasswordState = forgotPasswordForm,
                        serverConfig = serverConfig,
                        onEmailChange = authViewModel::onLoginEmailChanged,
                        onPasswordChange = authViewModel::onLoginPasswordChanged,
                        onTogglePasswordVisibility = authViewModel::toggleLoginPasswordVisibility,
                        onLoginClick = authViewModel::submitLogin,
                        onOpenForgotPassword = authViewModel::openForgotPasswordSheet,
                        onDismissForgotPassword = authViewModel::closeForgotPasswordSheet,
                        onForgotPasswordEmailChange = authViewModel::onForgotPasswordEmailChanged,
                        onSubmitForgotPassword = authViewModel::submitForgotPassword,
                        onOpenServerConfig = authViewModel::openServerConfigSheet,
                        onNavigateRegisterFamilyOffice = {
                            navController.navigate(AuthRoutes.ROUTE_REGISTER_FO)
                        },
                        onNavigateActivateInvite = {
                            navController.navigate(AuthRoutes.ROUTE_ACTIVATE_INVITE)
                        }
                    )
                }

                composable(AuthRoutes.ROUTE_REGISTER_AGENT) {
                    AgentRegisterScreen(
                        state = agentRegForm,
                        serverConfig = serverConfig,
                        onUpdateForm = authViewModel::updateAgentRegForm,
                        onParsePartnerClick = authViewModel::parseAgentPartnerLink,
                        onSubmitStep1 = authViewModel::submitAgentRegisterStep1,
                        onSubmitStep2 = authViewModel::submitAgentRegisterStep2,
                        onBackToStep1 = authViewModel::backToAgentStep1,
                        onOpenServerConfig = authViewModel::openServerConfigSheet,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AuthRoutes.ROUTE_REGISTER_FO) {
                    FamilyOfficeRegisterScreen(
                        state = foRegForm,
                        serverConfig = serverConfig,
                        onUpdateForm = authViewModel::updateFoRegForm,
                        onSubmitStep1 = authViewModel::submitFamilyOfficeStep1,
                        onSubmitStep2 = authViewModel::submitFamilyOfficeStep2,
                        onBackToStep1 = authViewModel::backToFoStep1,
                        onOpenServerConfig = authViewModel::openServerConfigSheet,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AuthRoutes.ROUTE_ACTIVATE_INVITE) {
                    InviteActivationScreen(
                        state = inviteForm,
                        serverConfig = serverConfig,
                        onUpdateForm = authViewModel::updateInviteForm,
                        onCheckInvite = authViewModel::checkInvitePreview,
                        onActivateInvite = authViewModel::activateInvite,
                        onOpenServerConfig = authViewModel::openServerConfigSheet,
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.navigate(AuthRoutes.ROUTE_LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }

                composable(AuthRoutes.ROUTE_PARTNER_WIZARD) {
                    val activeProfile = when (val state = sessionState) {
                        is SessionState.NeedsPartnerWizard -> state.profile
                        is SessionState.Authenticated -> state.profile
                        else -> null
                    }
                    val canNavigateBack = sessionState is SessionState.Authenticated &&
                        navController.previousBackStackEntry != null

                    if (activeProfile != null) {
                        PartnerWizardScreen(
                            profile = activeProfile,
                            state = partnerWizardForm,
                            serverConfig = serverConfig,
                            canNavigateBack = canNavigateBack,
                            onUpdateForm = authViewModel::updatePartnerWizardForm,
                            onSubmitSet = authViewModel::submitPartnerWizardSet,
                            onSubmitSkip = authViewModel::submitPartnerWizardSkip,
                            onLogout = {
                                monthlyCheckInViewModel.reset()
                                athenaChatViewModel.reset()
                                onboardingViewModel.reset()
                                authViewModel.logout()
                            },
                            onOpenServerConfig = authViewModel::openServerConfigSheet,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(AuthRoutes.ROUTE_WORKSPACE_CHECK) {
                    WorkspaceCheckScreen(
                        workspaceState = workspaceState,
                        serverConfig = serverConfig,
                        onRetry = {
                            onboardingViewModel.refreshWorkspace(autoOpenLatestPlan = true)
                        },
                        onEnterOnboarding = onboardingViewModel::forceEnterOnboardingFromError,
                        onOpenProfile = {
                            navController.navigate(AuthRoutes.ROUTE_AGENT_PROFILE)
                        },
                        onOpenServerConfig = authViewModel::openServerConfigSheet
                    )
                }

                composable(AuthRoutes.ROUTE_CLIENT_ONBOARDING) {
                    OnboardingWizardScreen(
                        state = onboardingForm,
                        serverConfig = serverConfig,
                        onUpdateForm = onboardingViewModel::updateForm,
                        onFillSelf = onboardingViewModel::fillFromAgentProfile,
                        onBirthDateInputChange = onboardingViewModel::onBirthDateInputChanged,
                        onAddChild = onboardingViewModel::addChild,
                        onUpdateChild = onboardingViewModel::updateChild,
                        onChildBirthDateChange = onboardingViewModel::onChildBirthDateChanged,
                        onRemoveChild = onboardingViewModel::removeChild,
                        onAddAsset = onboardingViewModel::addAsset,
                        onUpdateAsset = onboardingViewModel::updateAsset,
                        onRemoveAsset = onboardingViewModel::removeAsset,
                        onAddCredit = onboardingViewModel::addCredit,
                        onUpdateCredit = onboardingViewModel::updateCredit,
                        onRemoveCredit = onboardingViewModel::removeCredit,
                        goalsCallbacks = GoalsFlowCallbacks(
                            onToggleEditSuggestionInline = onboardingViewModel::toggleEditSuggestionInline,
                            onUpdateCurrentSuggestionGoal = onboardingViewModel::updateCurrentSuggestionGoal,
                            onUpdateCurrentSuggestionChildGoal = onboardingViewModel::updateCurrentSuggestionChildGoal,
                            onAcceptCurrentSuggestion = onboardingViewModel::acceptCurrentSuggestion,
                            onDeclineCurrentSuggestion = onboardingViewModel::declineCurrentSuggestion,
                            onJumpToCatalog = onboardingViewModel::jumpToGoalCatalog,
                            onOpenSubStep = onboardingViewModel::openGoalSubStep,
                            onFreeTextQueryChange = onboardingViewModel::updateFreeTextGoalQuery,
                            onAddFromFreeText = onboardingViewModel::addGoalFromFreeText,
                            onAddFromCatalog = { type ->
                                onboardingViewModel.addGoalFromCatalog(type = type, openEditor = true)
                            },
                            onAddConfiguredGoal = onboardingViewModel::addConfiguredGoal,
                            onOpenGoalEditor = onboardingViewModel::openGoalEditor,
                            onUpdateGoal = onboardingViewModel::updateGoal,
                            onFinishGoalEditor = onboardingViewModel::finishGoalEditor,
                            onRemoveGoal = onboardingViewModel::removeGoal,
                            onMoveGoalUp = onboardingViewModel::moveGoalPriorityUp,
                            onMoveGoalDown = onboardingViewModel::moveGoalPriorityDown,
                            onRestoreDeclinedSuggestion = onboardingViewModel::restoreDeclinedSuggestion
                        ),
                        reserveCallbacks = ReserveStepCallbacks(
                            onReserveAmountChange = onboardingViewModel::onReserveAmountChanged,
                            onReserveCommentChange = onboardingViewModel::onReserveCommentChanged,
                            onResetToRecommendation = onboardingViewModel::resetReserveToRecommendation,
                            onConfirmReserve = onboardingViewModel::confirmReserveAndAdvance,
                            onDeclineReserve = onboardingViewModel::declineReserve,
                            onRestoreReserve = onboardingViewModel::restoreReserve
                        ),
                        lifeProtectionCallbacks = com.example.ui.onboarding.screens.LifeProtectionStepCallbacks(
                            onAmountChange = onboardingViewModel::onLifeProtectionAmountChanged,
                            onTermChange = onboardingViewModel::onLifeProtectionTermChanged,
                            onResetToRecommendation = onboardingViewModel::resetLifeProtectionToRecommendation,
                            onConfirm = onboardingViewModel::confirmLifeProtectionAndAdvance,
                            onDecline = onboardingViewModel::declineLifeProtection,
                            onRestore = onboardingViewModel::restoreLifeProtection
                        ),
                        onSelectQuestionnaireOption = onboardingViewModel::selectQuestionnaireOption,
                        onSelectRiskQuestionIndex = onboardingViewModel::selectRiskQuestionIndex,
                        onReopenRiskQuestionnaire = onboardingViewModel::reopenRiskQuestionnaire,
                        onFinishRiskReview = onboardingViewModel::finishRiskQuestionReview,
                        onPrevStep = onboardingViewModel::goToPreviousStep,
                        onSkipStep = onboardingViewModel::skipCurrentStep,
                        onNextStep = onboardingViewModel::goToNextStep,
                        onSubmitFirstRun = onboardingViewModel::submitFirstRun,
                        onFinishResult = onboardingViewModel::finishResultAndOpenWorkspace,
                        onCancelVoluntary = onboardingViewModel::cancelVoluntaryOnboarding,
                        onOpenProfile = {
                            navController.navigate(AuthRoutes.ROUTE_AGENT_PROFILE)
                        },
                        onOpenServerConfig = authViewModel::openServerConfigSheet,
                        onOpenDesignConcepts = { showDesignGallery = true }
                    )
                }

                composable(AuthRoutes.ROUTE_WORKSPACE) {
                    val authenticated = sessionState as? SessionState.Authenticated
                    val readyState = workspaceState as? WorkspaceLoadState.Ready
                    if (authenticated != null && readyState != null) {
                        FamilyOfficeWorkspaceScreen(
                            agentProfile = authenticated.profile,
                            clients = readyState.clients,
                            searchQuery = workspaceSearchQuery,
                            serverConfig = serverConfig,
                            onSearchChange = onboardingViewModel::updateSearchQuery,
                            onRefresh = {
                                onboardingViewModel.refreshWorkspace(autoOpenLatestPlan = false)
                            },
                            onOpenClient = onboardingViewModel::openClientDashboard,
                            onStartNewOnboarding = {
                                onboardingViewModel.startNewClientOnboarding(voluntary = true)
                            },
                            onOpenProfile = {
                                navController.navigate(AuthRoutes.ROUTE_AGENT_PROFILE)
                            },
                            onOpenServerConfig = authViewModel::openServerConfigSheet,
                            onOpenDesignConcepts = { showDesignGallery = true }
                        )
                    }
                }

                composable(AuthRoutes.ROUTE_CLIENT_DASHBOARD) {
                    val authenticated = sessionState as? SessionState.Authenticated
                    val profile = authenticated?.profile
                    val role = profile?.role?.trim()?.lowercase()
                    val isClientRole = role == "client" ||
                        (profile != null && profile.agentId == null && role !in setOf("agent", "admin", "super_admin"))
                    val isLocalPreview = authenticated?.isLocalPreview == true
                    val canGoBack = !isClientRole || !dashboardState.openedAutoForClient
                    val homeBriefing by athenaChatViewModel.homeBriefing.collectAsStateWithLifecycle()

                    LaunchedEffect(
                        dashboardState.dashboard?.clientId,
                        dashboardState.dashboard?.calculation?.goals?.size,
                        isClientRole,
                        isLocalPreview
                    ) {
                        dashboardState.dashboard?.let { dash ->
                            athenaChatViewModel.ensureHomeBriefingLoaded(
                                dashboard = dash,
                                isClientRole = isClientRole,
                                isLocalPreviewMode = isLocalPreview
                            )
                        }
                    }

                    ClientPfpDashboardScreen(
                        state = dashboardState,
                        agentProfile = profile,
                        isClientRole = isClientRole,
                        canNavigateBack = canGoBack,
                        onBack = {
                            monthlyCheckInViewModel.closeCheckIn()
                            athenaChatViewModel.closeChat()
                            onboardingViewModel.closeDashboard()
                        },
                        onSelectBottomTab = { tab, portfolioTab, moreSubScreen ->
                            val dash = dashboardState.dashboard
                            athenaChatViewModel.closeChat()
                            if (tab == DashboardBottomTab.BUDGET && dash != null) {
                                val preferredStep = if (checkInState.hasLoggedExpenses) {
                                    MonthlyCheckInStep.BUDGET_REVIEW
                                } else {
                                    MonthlyCheckInStep.IMPORT_EXPENSES
                                }
                                monthlyCheckInViewModel.openCheckIn(dash, preferredStep)
                            } else {
                                monthlyCheckInViewModel.closeCheckIn()
                            }
                            onboardingViewModel.selectBottomTab(
                                tab = tab,
                                portfolioTab = portfolioTab,
                                moreSubScreen = moreSubScreen
                            )
                        },
                        onSelectPortfolioTab = onboardingViewModel::selectPortfolioSubTab,
                        onOpenMoreSubScreen = onboardingViewModel::openMoreSubScreen,
                        onRefreshDashboard = onboardingViewModel::refreshActiveDashboard,
                        onOpenProfile = {
                            navController.navigate(AuthRoutes.ROUTE_AGENT_PROFILE)
                        },
                        onRecalculateOrEdit = onboardingViewModel::recalculateFromDashboard,
                        onToggleIncludeCover = onboardingViewModel::setReportIncludeCover,
                        onToggleIncludeSummary = onboardingViewModel::setReportIncludeSummary,
                        onOpenHtmlReport = onboardingViewModel::openHtmlReport,
                        onOpenPdfReport = onboardingViewModel::openPdfReport,
                        onSendPdfEmail = onboardingViewModel::sendReportPdfEmail,
                        onDismissReportViewer = onboardingViewModel::dismissReportViewer,
                        onLaunchReviewWizard = onboardingViewModel::launchReviewWizard,
                        onEditGoal = onboardingViewModel::openGoalEditModal,
                        onAddGoal = onboardingViewModel::openAddGoalModal,
                        onDismissGoalEdit = onboardingViewModel::dismissGoalEditModal,
                        onSubmitGoalEdit = onboardingViewModel::submitGoalEditAndRecalculate,
                        onSubmitNewGoal = onboardingViewModel::submitNewGoalAndRecalculate,
                        onDeleteEditingGoal = onboardingViewModel::deleteEditingGoal,
                        onDismissGoalEditSuccess = onboardingViewModel::dismissGoalEditSuccess,
                        onDismissAutoRolloverBanner = onboardingViewModel::dismissAutoRolloverBanner,
                        onOpenRebalanceDialog = onboardingViewModel::openRebalanceDialog,
                        onDismissRebalanceDialog = onboardingViewModel::dismissRebalanceDialog,
                        onDismissRebalancePromptForNow = onboardingViewModel::dismissRebalancePromptForNow,
                        onKeepGoalsAsIsForRebalance = onboardingViewModel::keepGoalsAsIsForRebalance,
                        onApplySemiAnnualRebalance = onboardingViewModel::applySemiAnnualRebalance,
                        onEditGoalFromRebalance = onboardingViewModel::editGoalFromRebalance,
                        onSendPartnerEmail = onboardingViewModel::sendPartnerOfferEmail,
                        onSimulatePlusOneMonth = onboardingViewModel::simulateMonthlyRolloverOneMonth,
                        onSimulatePlusSixMonths = onboardingViewModel::simulateSixMonthRebalance,
                        onResetLifecycleMarks = onboardingViewModel::resetLifecycleMarksForActiveClient,
                        reviewCallbacks = ReviewWizardCallbacks(
                            onStartWizard = onboardingViewModel::startReviewWizardSteps,
                            onSkipToDashboard = onboardingViewModel::skipReviewWizardToDashboard,
                            onDownloadPdf = onboardingViewModel::downloadPdfFromWizard,
                            onSendEmail = onboardingViewModel::sendReportPdfEmail,
                            onUpdateDraft = onboardingViewModel::updateReviewDraft,
                            onSelectReserveChoice = onboardingViewModel::selectReserveInstrumentChoice,
                            onToggleProduct = onboardingViewModel::togglePartnerProduct,
                            onNextStep = onboardingViewModel::nextReviewWizardStep,
                            onPreviousStep = onboardingViewModel::previousReviewWizardStep,
                            onOpenCheckout = onboardingViewModel::openPartnerCheckout,
                            onConfirmCheckout = onboardingViewModel::confirmPartnerCheckout,
                            onDismissCheckout = onboardingViewModel::dismissPartnerCheckout,
                            onEnterFullDashboard = onboardingViewModel::finishReviewWizardToDashboard,
                            onOpenBudgetBalancer = onboardingViewModel::openBudgetBalancer,
                            onDismissBudgetBalancer = onboardingViewModel::dismissBudgetBalancer,
                            onRetryBudgetBalancer = onboardingViewModel::retryBudgetBalancer,
                            onApplyBudgetBalancerScenario = onboardingViewModel::applyBudgetBalancerScenario,
                            onOpenDepositAgent = onboardingViewModel::openDepositAgentFromWizard,
                            onOpenHtmlReport = onboardingViewModel::openHtmlReport,
                            postCalcBalancerCallbacks = com.example.ui.dashboard.review.PostCalcGoalBalancerCallbacks(
                                onEnterTuning = onboardingViewModel::enterPostCalcGoalTuning,
                                onKeepAsIs = onboardingViewModel::keepPlanAsIsAfterCalculation,
                                onBackToDecision = onboardingViewModel::backToPostCalcBalancerDecision,
                                onStepAmount = onboardingViewModel::stepPostCalcGoalAmount,
                                onEditAmount = onboardingViewModel::updatePostCalcGoalAmountInput,
                                onStepTerm = onboardingViewModel::stepPostCalcGoalTerm,
                                onEditTerm = onboardingViewModel::updatePostCalcGoalTermInput,
                                onRecalculate = onboardingViewModel::recalculatePostCalcGoals,
                                onProceedToPlan = onboardingViewModel::proceedToPlanFromPostCalcBalancer
                            )
                        ),
                        chatState = chatState,
                        chatCallbacks = AthenaChatCallbacks(
                            onOpenChat = {
                                dashboardState.dashboard?.let { dash ->
                                    val focusedGoal = resolveFocusedGoalForChat(dashboardState, dash)
                                    athenaChatViewModel.openChat(
                                        dashboard = dash,
                                        isClientRole = isClientRole,
                                        isLocalPreviewMode = isLocalPreview,
                                        activeGoalId = focusedGoal?.first,
                                        activeGoalName = focusedGoal?.second
                                    )
                                }
                            },
                            onOpenChatWithPrompt = { prompt ->
                                dashboardState.dashboard?.let { dash ->
                                    val focusedGoal = resolveFocusedGoalForChat(dashboardState, dash)
                                    athenaChatViewModel.openChat(
                                        dashboard = dash,
                                        isClientRole = isClientRole,
                                        isLocalPreviewMode = isLocalPreview,
                                        initialQuestion = prompt,
                                        activeGoalId = focusedGoal?.first,
                                        activeGoalName = focusedGoal?.second
                                    )
                                }
                            },
                            onOpenChatForGoal = { goalId, goalName, initialPrompt ->
                                dashboardState.dashboard?.let { dash ->
                                    athenaChatViewModel.openChat(
                                        dashboard = dash,
                                        isClientRole = isClientRole,
                                        isLocalPreviewMode = isLocalPreview,
                                        initialQuestion = initialPrompt,
                                        activeGoalId = goalId,
                                        activeGoalName = goalName
                                    )
                                }
                            },
                            onSelectGoalContext = athenaChatViewModel::selectGoalContext,
                            onExecuteUiAction = { action ->
                                val dash = dashboardState.dashboard
                                when (action.type) {
                                    com.example.data.model.AdvisorUiActionType.SEND_PROMPT -> {
                                        val promptText = action.prompt?.takeIf { it.isNotBlank() } ?: action.label
                                        athenaChatViewModel.sendMessage(promptText)
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_BUDGET_BALANCER -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.openBudgetBalancer()
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_GOAL_EDIT -> {
                                        athenaChatViewModel.closeChat()
                                        val goals = dash?.calculation?.goals.orEmpty()
                                        val targetGoalId = action.goalId ?: chatState.activeGoalId
                                        val goalIdx = targetGoalId?.let { id ->
                                            goals.indexOfFirst { it.goalId == id }
                                        }?.takeIf { it >= 0 }
                                        if (goalIdx != null) {
                                            onboardingViewModel.selectBottomTab(DashboardBottomTab.PFP)
                                            onboardingViewModel.openGoalEditModal(goalIdx)
                                        } else {
                                            onboardingViewModel.selectBottomTab(DashboardBottomTab.PFP)
                                        }
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_REVIEW_WIZARD -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.launchReviewWizard()
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_TAXES -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.selectBottomTab(
                                            tab = DashboardBottomTab.MORE,
                                            moreSubScreen = MoreSubScreen.TAXES
                                        )
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_DEPOSITS -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.selectBottomTab(
                                            tab = DashboardBottomTab.MORE,
                                            moreSubScreen = MoreSubScreen.DEPOSITS
                                        )
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_CREDITS -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.selectBottomTab(
                                            tab = DashboardBottomTab.MORE,
                                            moreSubScreen = MoreSubScreen.CREDITS
                                        )
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_PRODUCTS -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.selectBottomTab(
                                            tab = DashboardBottomTab.PORTFOLIO,
                                            portfolioTab = PortfolioSubTab.PRODUCTS
                                        )
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_PORTFOLIO -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.selectBottomTab(
                                            tab = DashboardBottomTab.PORTFOLIO,
                                            portfolioTab = PortfolioSubTab.STRUCTURE
                                        )
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_BUDGET_CHECKIN -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.selectBottomTab(DashboardBottomTab.BUDGET)
                                        if (dash != null) {
                                            val preferredStep = if (checkInState.hasLoggedExpenses) {
                                                MonthlyCheckInStep.BUDGET_REVIEW
                                            } else {
                                                MonthlyCheckInStep.IMPORT_EXPENSES
                                            }
                                            monthlyCheckInViewModel.openCheckIn(dash, preferredStep)
                                        }
                                    }
                                    com.example.data.model.AdvisorUiActionType.OPEN_PDF_REPORT -> {
                                        athenaChatViewModel.closeChat()
                                        onboardingViewModel.openPdfReport()
                                    }
                                }
                            },
                            onCloseChat = athenaChatViewModel::closeChat,
                            onInputChanged = athenaChatViewModel::onInputChanged,
                            onSendMessage = { athenaChatViewModel.sendMessage() },
                            onSendQuickPrompt = { prompt -> athenaChatViewModel.sendMessage(prompt) },
                            onStopStreaming = athenaChatViewModel::stopStreaming,
                            onRetryLastMessage = athenaChatViewModel::retryLastMessage,
                            onRefreshHistory = athenaChatViewModel::refreshHistory,
                            onClearHistory = athenaChatViewModel::clearHistory
                        ),
                        checkInState = checkInState,
                        checkInCallbacks = MonthlyCheckInCallbacks(
                            onOpenCheckIn = { step ->
                                athenaChatViewModel.closeChat()
                                onboardingViewModel.selectBottomTab(DashboardBottomTab.BUDGET)
                                dashboardState.dashboard?.let { dash ->
                                    monthlyCheckInViewModel.openCheckIn(dash, step)
                                }
                            },
                            onCloseCheckIn = {
                                monthlyCheckInViewModel.closeCheckIn()
                                onboardingViewModel.selectBottomTab(DashboardBottomTab.HOME)
                            },
                            onSelectStep = monthlyCheckInViewModel::selectStep,
                            onImportScreenshotUri = monthlyCheckInViewModel::importScreenshotFromUri,
                            onImportCsvUri = monthlyCheckInViewModel::importCsvFromUri,
                            onPastedTextChanged = monthlyCheckInViewModel::onPastedTextChanged,
                            onImportPastedText = monthlyCheckInViewModel::importFromPastedText,
                            onUpdateCategoryAmount = monthlyCheckInViewModel::updateCategoryAmountText,
                            onPrefillFromProfile = monthlyCheckInViewModel::prefillFromClientProfile,
                            onClearCategories = monthlyCheckInViewModel::clearAllCategories,
                            onToggleReplenishment = monthlyCheckInViewModel::toggleReplenishmentItem,
                            onMarkAllReplenishmentsDone = monthlyCheckInViewModel::markAllReplenishmentsDone,
                            onUpdateReminder = monthlyCheckInViewModel::updateReminderSettings,
                            onSendTestNotification = monthlyCheckInViewModel::sendTestNotificationNow,
                            onDiscussBudgetWithAthena = {
                                val prompt = monthlyCheckInViewModel.buildAthenaDiscussionPrompt()
                                dashboardState.dashboard?.let { dash ->
                                    athenaChatViewModel.openChat(
                                        dashboard = dash,
                                        isClientRole = isClientRole,
                                        isLocalPreviewMode = isLocalPreview,
                                        initialQuestion = prompt
                                    )
                                }
                            },
                            onOpenProductsTab = {
                                monthlyCheckInViewModel.closeCheckIn()
                                onboardingViewModel.selectBottomTab(
                                    tab = DashboardBottomTab.PORTFOLIO,
                                    portfolioTab = PortfolioSubTab.PRODUCTS
                                )
                            }
                        ),
                        homeBriefing = homeBriefing,
                        onRefreshHomeBriefing = {
                            dashboardState.dashboard?.let { dash ->
                                athenaChatViewModel.ensureHomeBriefingLoaded(
                                    dashboard = dash,
                                    isClientRole = isClientRole,
                                    isLocalPreviewMode = isLocalPreview,
                                    forceRefresh = true
                                )
                            }
                        },
                        onOpenDesignConcepts = { showDesignGallery = true }
                    )
                }

                composable(AuthRoutes.ROUTE_AGENT_PROFILE) {
                    val authenticated = sessionState as? SessionState.Authenticated
                    if (authenticated != null) {
                        val canGoBack = navController.previousBackStackEntry != null
                        AgentProfileScreen(
                            profile = authenticated.profile,
                            serverConfig = serverConfig,
                            isRefreshing = isRefreshingProfile,
                            onRefreshProfile = authViewModel::refreshProfile,
                            onOpenPartnerWizard = {
                                navController.navigate(AuthRoutes.ROUTE_PARTNER_WIZARD)
                            },
                            onOpenServerConfig = authViewModel::openServerConfigSheet,
                            onLogout = {
                                monthlyCheckInViewModel.reset()
                                athenaChatViewModel.reset()
                                onboardingViewModel.reset()
                                authViewModel.logout()
                            },
                            onBack = if (canGoBack) {
                                { navController.popBackStack() }
                            } else {
                                null
                            }
                        )
                    }
                }
            }

            ServerConfigBottomSheet(
                state = serverConfig,
                onUrlChange = authViewModel::onServerUrlChanged,
                onProjectKeyChange = authViewModel::onServerProjectKeyChanged,
                onSave = authViewModel::saveServerConfig,
                onDismiss = authViewModel::closeServerConfigSheet
            )

            AnimatedVisibility(
                visible = showDesignGallery,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val isCurrentlyInOnboarding = navController.currentBackStackEntry?.destination?.route == AuthRoutes.ROUTE_CLIENT_ONBOARDING
                DesignConceptsGalleryOverlay(
                    currentStyle = activeQuestionnaireStyle,
                    showOpenQuestionnaireAction = !isCurrentlyInOnboarding && sessionState is SessionState.Authenticated,
                    onApplyStyle = { selectedStyle, openQuestionnaire ->
                        styleScope.launch {
                            stylePreferences.saveQuestionnaireStyle(selectedStyle.id)
                        }
                        showDesignGallery = false
                        if (openQuestionnaire) {
                            monthlyCheckInViewModel.closeCheckIn()
                            athenaChatViewModel.closeChat()
                            onboardingViewModel.closeDashboard()
                            onboardingViewModel.startNewClientOnboarding(voluntary = true)
                        }
                    },
                    onDismiss = { showDesignGallery = false }
                )
            }
        }
    }
    }
}

@Composable
private fun WorkspaceCheckScreen(
    workspaceState: WorkspaceLoadState,
    serverConfig: ServerConfigUiState,
    onRetry: () -> Unit,
    onEnterOnboarding: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenServerConfig: () -> Unit
) {
    com.example.ui.theme.EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.CenterEnd
            ) {
                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("workspace_check_profile_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Профиль кабинета",
                        tint = com.example.ui.theme.EmeraldPrimary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_pfp_emblem_1795246804215),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                )

                Text(
                    text = if (workspaceState is WorkspaceLoadState.Error) {
                        "Не удалось проверить планы"
                    } else {
                        "Проверяем наличие ПФП"
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = com.example.ui.theme.EmeraldPrimary,
                    textAlign = TextAlign.Center
                )

                if (workspaceState is WorkspaceLoadState.Error) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = com.example.ui.theme.PureCardSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, com.example.ui.theme.SubtleHairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            InlineFeedbackBanner(message = workspaceState.message)

                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("workspace_check_retry_btn")
                            ) {
                                Text(stringResource(R.string.action_retry))
                            }

                            OutlinedButton(
                                onClick = onEnterOnboarding,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("workspace_check_onboarding_btn")
                            ) {
                                Text("Перейти к анкете нового клиента")
                            }

                            TextButton(
                                onClick = onOpenProfile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("workspace_check_open_profile_btn")
                            ) {
                                Text("Открыть профиль кабинета")
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Ищем действующие финансовые планы клиентов. Если планов ещё нет — сразу откроем анкету онбординга.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.theme.MutedSageOnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    CircularProgressIndicator(
                        color = com.example.ui.theme.EmeraldPrimary,
                        strokeWidth = 3.dp,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("workspace_check_loading")
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionBootstrapScreen(
    sessionState: SessionState,
    onRetry: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onProceedToLogin: () -> Unit
) {
    com.example.ui.theme.EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_pfp_emblem_1795246804215),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(22.dp))
                )

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = com.example.ui.theme.EmeraldPrimary,
                    textAlign = TextAlign.Center
                )

                if (sessionState is SessionState.BootstrapError) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = com.example.ui.theme.PureCardSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, com.example.ui.theme.SubtleHairlineOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            InlineFeedbackBanner(message = sessionState.message)

                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("bootstrap_retry_button")
                            ) {
                                Text(stringResource(R.string.action_retry))
                            }

                            OutlinedButton(
                                onClick = onOpenServerConfig,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("bootstrap_server_config_button")
                            ) {
                                Text(stringResource(R.string.server_config_title))
                            }

                            TextButton(
                                onClick = onProceedToLogin,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("bootstrap_to_login_button")
                            ) {
                                Text(stringResource(R.string.login_submit_button))
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    CircularProgressIndicator(
                        color = com.example.ui.theme.EmeraldPrimary,
                        strokeWidth = 3.dp,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("bootstrap_loading_indicator")
                    )
                }
            }
        }
    }
}

private fun resolveFocusedGoalForChat(
    dashboardState: com.example.ui.dashboard.DashboardUiState,
    dashboard: com.example.data.model.ClientDashboardData
): Pair<Int, String>? {
    val goals = dashboard.calculation?.goals.orEmpty()
    val focusedIndex = when {
        dashboardState.editingGoalIndex != null -> dashboardState.editingGoalIndex
        dashboardState.reviewWizard.isActive -> dashboardState.reviewWizard.currentPresentationGoal?.goalIndex
        else -> null
    } ?: return null
    val goal = goals.getOrNull(focusedIndex) ?: return null
    val goalId = goal.goalId?.takeIf { it > 0 } ?: return null
    val goalName = goal.goalName?.takeIf { it.isNotBlank() } ?: "Цель #$goalId"
    return goalId to goalName
}

