package com.example.util

import android.util.Log
import java.util.concurrent.CopyOnWriteArrayList

data class PfpAnalyticsEvent(
    val name: String,
    val params: Map<String, String> = emptyMap(),
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Lightweight product analytics tracker for Review & Tune Wizard and Partner Showcase events.
 */
object PfpAnalyticsTracker {
    private const val TAG = "PfpAnalytics"
    private val history = CopyOnWriteArrayList<PfpAnalyticsEvent>()

    fun track(eventName: String, params: Map<String, Any?> = emptyMap()) {
        val cleanParams = params.entries
            .mapNotNull { (k, v) -> v?.let { k to it.toString() } }
            .toMap()
        val event = PfpAnalyticsEvent(name = eventName, params = cleanParams)
        history.add(event)
        if (history.size > 200) {
            history.removeAt(0)
        }
        runCatching {
            Log.i(TAG, "event=$eventName params=$cleanParams")
        }
    }

    fun trackWizardStarted(stepsCount: Int, goalsCount: Int) {
        track(
            "pfp_wizard_started",
            mapOf("steps_count" to stepsCount, "goals_count" to goalsCount)
        )
    }

    fun trackWizardSkipped(fromStep: String) {
        track("pfp_wizard_skipped", mapOf("from_step" to fromStep))
    }

    fun trackStepCompleted(stepName: String, wasModified: Boolean) {
        track(
            "pfp_step_completed",
            mapOf("step_name" to stepName, "was_modified" to wasModified)
        )
    }

    fun trackProductSelected(provider: String, productId: String, amount: Double, selected: Boolean) {
        track(
            "pfp_product_selected",
            mapOf(
                "provider" to provider,
                "product_id" to productId,
                "amount" to amount.toLong(),
                "selected" to selected
            )
        )
    }

    fun trackPdfDownloaded(source: String) {
        track("pfp_pdf_downloaded", mapOf("source" to source))
    }

    fun trackProductCheckoutClicked(provider: String, productId: String, amount: Double) {
        track(
            "pfp_product_checkout_clicked",
            mapOf(
                "provider" to provider,
                "product_id" to productId,
                "amount" to amount.toLong()
            )
        )
    }

    fun recordedEvents(): List<PfpAnalyticsEvent> = history.toList()

    fun clearForTests() {
        history.clear()
    }
}
