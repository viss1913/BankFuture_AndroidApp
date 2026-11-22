package com.example.ui.dashboard.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.ui.auth.components.InlineFeedbackBanner
import com.example.ui.dashboard.ReportUiState
import com.example.ui.dashboard.ReportViewerMode
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReportViewerDialog(
    clientName: String,
    reportState: ReportUiState,
    onDismiss: () -> Unit,
    onToggleIncludeCover: (Boolean) -> Unit,
    onToggleIncludeSummary: (Boolean) -> Unit,
    onReloadHtml: () -> Unit,
    onReloadPdf: () -> Unit
) {
    val mode = reportState.activeViewerMode ?: return
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                // Emerald top bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A3025))
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("report_viewer_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Закрыть отчёт",
                                    tint = Color(0xFFFAF9F5)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (mode == ReportViewerMode.HTML) {
                                        "HTML-отчёт ПФП"
                                    } else {
                                        "PDF-отчёт ПФП"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFFAF9F5)
                                )
                                Text(
                                    text = clientName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD5DFDA)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (mode == ReportViewerMode.HTML) onReloadHtml() else onReloadPdf()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("report_viewer_reload_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Обновить отчёт",
                                    tint = Color(0xFFE5BE6D)
                                )
                            }
                            if (mode == ReportViewerMode.HTML && webViewRef != null && reportState.htmlContent != null) {
                                IconButton(
                                    onClick = {
                                        printWebViewHtml(
                                            context = context,
                                            webView = webViewRef,
                                            jobName = "ПФП — $clientName"
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("report_viewer_print_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Print,
                                        contentDescription = "Печать или сохранить PDF",
                                        tint = Color(0xFFFAF9F5)
                                    )
                                }
                            }
                            if (mode == ReportViewerMode.PDF && reportState.pdfFile != null) {
                                IconButton(
                                    onClick = {
                                        sharePdfFile(context, reportState.pdfFile, clientName)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("report_viewer_share_pdf_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Поделиться PDF",
                                        tint = Color(0xFFFAF9F5)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = reportState.includeCover,
                            onClick = {
                                onToggleIncludeCover(!reportState.includeCover)
                                if (mode == ReportViewerMode.HTML) onReloadHtml() else onReloadPdf()
                            },
                            label = { Text("Обложка") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFE5BE6D),
                                selectedLabelColor = Color(0xFF0A3025),
                                containerColor = Color.White.copy(alpha = 0.12f),
                                labelColor = Color(0xFFFAF9F5)
                            )
                        )
                        FilterChip(
                            selected = reportState.includeSummary,
                            onClick = {
                                onToggleIncludeSummary(!reportState.includeSummary)
                                if (mode == ReportViewerMode.HTML) onReloadHtml() else onReloadPdf()
                            },
                            label = { Text("Сводная страница") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFE5BE6D),
                                selectedLabelColor = Color(0xFF0A3025),
                                containerColor = Color.White.copy(alpha = 0.12f),
                                labelColor = Color(0xFFFAF9F5)
                            )
                        )
                    }
                }

                // Body
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isLoading = (mode == ReportViewerMode.HTML && reportState.isLoadingHtml) ||
                        (mode == ReportViewerMode.PDF && reportState.isLoadingPdf)

                    when {
                        isLoading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (mode == ReportViewerMode.HTML) {
                                        "Загружаем интерактивный HTML-отчёт с сервера..."
                                    } else {
                                        "Генерируем и загружаем PDF-отчёт с сервера..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        !reportState.errorMessage.isNullOrBlank() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                InlineFeedbackBanner(message = reportState.errorMessage)
                                Spacer(modifier = Modifier.size(14.dp))
                                Button(
                                    onClick = {
                                        if (mode == ReportViewerMode.HTML) onReloadHtml() else onReloadPdf()
                                    }
                                ) {
                                    Text("Повторить загрузку")
                                }
                            }
                        }

                        mode == ReportViewerMode.HTML && !reportState.htmlContent.isNullOrBlank() -> {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        settings.useWideViewPort = true
                                        settings.loadWithOverviewMode = true
                                        settings.builtInZoomControls = true
                                        settings.displayZoomControls = false
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                view: WebView?,
                                                request: WebResourceRequest?
                                            ): Boolean {
                                                val url = request?.url?.toString() ?: return false
                                                if (url.startsWith("http://") || url.startsWith("https://")) {
                                                    runCatching {
                                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, request.url))
                                                    }
                                                    return true
                                                }
                                                return false
                                            }
                                        }
                                        webViewRef = this
                                    }
                                },
                                update = { webView ->
                                    webViewRef = webView
                                    val base = reportState.htmlBaseUrl ?: "https://pfp-api.bank-future.com/"
                                    if (webView.tag != reportState.htmlContent.hashCode()) {
                                        webView.tag = reportState.htmlContent.hashCode()
                                        webView.loadDataWithBaseURL(
                                            base,
                                            reportState.htmlContent,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        mode == ReportViewerMode.PDF && reportState.pdfFile != null -> {
                            PdfPagesPreview(
                                pdfFile = reportState.pdfFile,
                                onSharePdf = { sharePdfFile(context, reportState.pdfFile, clientName) },
                                onOpenExternal = { openPdfExternal(context, reportState.pdfFile) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPagesPreview(
    pdfFile: File,
    onSharePdf: () -> Unit,
    onOpenExternal: () -> Unit
) {
    var pages by remember(pdfFile) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var renderError by remember(pdfFile) { mutableStateOf<String?>(null) }

    LaunchedEffect(pdfFile) {
        renderError = null
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val count = renderer.pageCount.coerceAtMost(24)
                        List(count) { idx ->
                            renderer.openPage(idx).use { page ->
                                val targetW = 1120
                                val ratio = targetW.toFloat() / page.width.coerceAtLeast(1).toFloat()
                                val targetH = (page.height * ratio).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp
                            }
                        }
                    }
                }
            }
        }
        rendered.onSuccess { pages = it }
            .onFailure { renderError = it.localizedMessage ?: "Не удалось отобразить страницы PDF" }
    }

    DisposableEffect(pdfFile) {
        onDispose {
            pages.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (pages.isNotEmpty()) "${pages.size} стр. • ${pdfFile.name}" else pdfFile.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onOpenExternal,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("Открыть")
                }
                Button(
                    onClick = onSharePdf,
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Поделиться")
                }
            }
        }

        if (renderError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                InlineFeedbackBanner(message = renderError)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(pages) { idx, bitmap ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = Color.White,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Страница отчёта ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Страница ${idx + 1} из ${pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun printWebViewHtml(context: Context, webView: WebView?, jobName: String) {
    if (webView == null) return
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val printAdapter = webView.createPrintDocumentAdapter(jobName)
    printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
}

private fun sharePdfFile(context: Context, file: File, clientName: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Персональный финансовый план — $clientName")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Отправить PDF-отчёт"))
    }
}

private fun openPdfExternal(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Открыть PDF"))
    }
}
