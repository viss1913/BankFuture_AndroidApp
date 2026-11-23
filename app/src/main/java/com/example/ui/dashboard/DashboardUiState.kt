package com.example.ui.dashboard

import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.review.ReviewWizardState
import java.io.File

enum class DashboardTab(val title: String) {
    OVERVIEW("Обзор"),
    GOALS("Цели"),
    PRODUCTS("Продукты"),
    BENEFITS("Вычеты")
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
    val selectedTab: DashboardTab = DashboardTab.OVERVIEW,
    val clientId: Int? = null,
    val dashboard: ClientDashboardData? = null,
    val errorMessage: String? = null,
    val report: ReportUiState = ReportUiState(),
    val reviewWizard: ReviewWizardState = ReviewWizardState()
)
