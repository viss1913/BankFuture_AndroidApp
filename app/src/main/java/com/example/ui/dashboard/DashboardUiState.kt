package com.example.ui.dashboard

import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.components.PartnerCheckoutDispatchState
import com.example.ui.dashboard.review.ReviewWizardState
import java.io.File

enum class DashboardBottomTab(
    val label: String,
    val title: String
) {
    HOME(label = "Главная", title = "Главная"),
    PFP(label = "ПФП", title = "Финансовый план"),
    PORTFOLIO(label = "Портфель", title = "Портфель"),
    BUDGET(label = "Бюджет", title = "Семейный бюджет"),
    MORE(label = "Ещё", title = "Ещё")
}

enum class PortfolioSubTab(val title: String) {
    STRUCTURE("Состав и рост"),
    PRODUCTS("Продукты и счета")
}

enum class MoreSubScreen(val title: String) {
    PORTFOLIO_AUDIT("Аудит портфеля"),
    DEPOSITS("Подобрать депозит"),
    CREDITS("Кредиты"),
    TAXES("Налоги и вычеты")
}

enum class ReportViewerMode {
    HTML,
    PDF
}

data class ReportUiState(
    val includeCover: Boolean = true,
    val includeSummary: Boolean = true,
    val isLoadingHtml: Boolean = false,
    val isLoadingPdf: Boolean = false,
    val isSendingEmail: Boolean = false,
    val activeViewerMode: ReportViewerMode? = null,
    val htmlContent: String? = null,
    val htmlBaseUrl: String? = null,
    val pdfFile: File? = null,
    val pdfFileName: String? = null,
    val emailSuccessMessage: String? = null,
    val errorMessage: String? = null
)

data class DashboardUiState(
    val isOpen: Boolean = false,
    val openedFromFirstRun: Boolean = false,
    val openedAutoForClient: Boolean = false,
    val isLoading: Boolean = false,
    val selectedTab: DashboardBottomTab = DashboardBottomTab.HOME,
    val selectedPortfolioTab: PortfolioSubTab = PortfolioSubTab.STRUCTURE,
    val activeMoreSubScreen: MoreSubScreen? = null,
    val clientId: Int? = null,
    val dashboard: ClientDashboardData? = null,
    val errorMessage: String? = null,
    val editingGoalIndex: Int? = null,
    val isAddingGoal: Boolean = false,
    val isRecalculatingGoal: Boolean = false,
    val goalEditError: String? = null,
    val goalEditSuccessMessage: String? = null,
    val isRunningAutoRollover: Boolean = false,
    val autoRolloverSummaryBanner: String? = null,
    val rebalancePrompt: RebalancePromptState? = null,
    val isRebalanceDialogOpen: Boolean = false,
    val isApplyingRebalance: Boolean = false,
    val rebalanceError: String? = null,
    val checkoutDispatch: PartnerCheckoutDispatchState = PartnerCheckoutDispatchState(),
    val report: ReportUiState = ReportUiState(),
    val reviewWizard: ReviewWizardState = ReviewWizardState()
)
