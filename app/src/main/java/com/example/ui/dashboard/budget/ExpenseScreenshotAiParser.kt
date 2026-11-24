package com.example.ui.dashboard.budget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlin.math.max
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ExpenseScreenshotAi"
private const val MAX_INLINE_BYTES = 18 * 1024 * 1024
private const val MAX_IMAGE_DIMENSION = 1600

/**
 * Multimodal Gemini parser (via Firebase AI Logic) that extracts monthly household expenses
 * from mobile banking screenshots, PDF statements, or arbitrary text/document files into
 * the app's 8 structured budget categories.
 */
object ExpenseScreenshotAiParser {

    private val expenseSchema = Schema.obj(
        properties = mapOf(
            "housing" to Schema.double(description = "Жильё, ЖКХ, аренда, ипотека, интернет, ремонт (в рублях)"),
            "groceries" to Schema.double(description = "Продукты, супермаркеты, доставка еды домой (в рублях)"),
            "dining" to Schema.double(description = "Кафе, рестораны, фастфуд, кофейни (в рублях)"),
            "transport" to Schema.double(description = "Транспорт, такси, топливо, авто, каршеринг, парковки (в рублях)"),
            "shopping_leisure" to Schema.double(description = "Одежда, маркетплейсы, техника, развлечения, подписки, путешествия, красота (в рублях)"),
            "children_health" to Schema.double(description = "Здоровье, аптеки, клиники, спорт, дети, образование (в рублях)"),
            "credits" to Schema.double(description = "Погашение кредитов, кредитных карт, займов (в рублях)"),
            "other" to Schema.double(description = "Прочие расходы, которые не попали в категории выше (в рублях)"),
            "bank_name" to Schema.string(description = "Название банка или источника, если видно на скриншоте или в документе", nullable = true),
            "note" to Schema.string(description = "Краткий итог на русском (1 короткая фраза), что именно распознано", nullable = true)
        ),
        optionalProperties = listOf("bank_name", "note")
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = expenseSchema
            }
        )
    }

    private const val EXTRACTION_PROMPT = """
Ты финансовый аналитик семейного бюджета. Перед тобой скриншот из мобильного банка, чек, PDF-выписка или документ с расходами клиента за месяц.
Извлеки ТОЛЬКО фактические траты (расходы) в рублях и распредели их по 8 категориям:
- housing: жильё, ЖКХ, аренда, связь, интернет, дом и ремонт
- groceries: супермаркеты, продукты, доставка продуктов
- dining: кафе, рестораны, кофейни, фастфуд
- transport: такси, общественный транспорт, АЗС, топливо, авто, парковки
- shopping_leisure: маркетплейсы (Wildberries, Ozon и др.), одежда, электроника, развлечения, кино, путешествия, красота, подписки
- children_health: аптеки, врачи, медицина, спорт/фитнес, дети, кружки, образование
- credits: платежи по кредитам и кредитным картам
- other: остальные расходы (переводы между своими счетами, пополнения вкладов и входящие зачисления НЕ включай в расходы!)

Если на скриншоте показан график/список категорий расходов с суммами — возьми суммы категорий без двойного учёта строки «Всего».
Если по какой-то категории расходов нет — верни 0.
Ответь строго в JSON по схеме.
"""

    suspend fun parseImageUri(context: Context, uri: Uri, displayName: String?): BankImportResult {
        val bitmap = decodeScaledBitmap(context, uri)
            ?: throw IllegalStateException("Не удалось открыть выбранное изображение.")
        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(EXTRACTION_PROMPT)
                    }
                )
            }
            parseJsonResult(
                rawJson = response.text,
                fallbackSource = displayName?.takeIf { it.isNotBlank() }?.let { "Скриншот: $it" }
                    ?: "Распознано со скриншота"
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Screenshot recognition timed out", e)
            throw IllegalStateException("Распознавание скриншота заняло слишком много времени. Попробуйте ещё раз.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to recognize screenshot with Firebase AI", e)
            throw IllegalStateException(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Не удалось распознать скриншот. Проверьте подключение к сети."
            )
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun parseDocumentBytes(
        bytes: ByteArray,
        mimeType: String,
        displayName: String?
    ): BankImportResult {
        if (bytes.isEmpty()) {
            throw IllegalStateException("Выбранный файл пустой.")
        }
        if (bytes.size > MAX_INLINE_BYTES) {
            throw IllegalStateException("Файл больше 18 МБ. Выберите скриншот или более компактную выписку.")
        }
        val normalizedMime = mimeType.ifBlank { "application/octet-stream" }
        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        inlineData(bytes, normalizedMime)
                        text(EXTRACTION_PROMPT)
                    }
                )
            }
            parseJsonResult(
                rawJson = response.text,
                fallbackSource = displayName?.takeIf { it.isNotBlank() }?.let { "Файл: $it" }
                    ?: "Распознано из файла"
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Document recognition timed out", e)
            throw IllegalStateException("Анализ файла занял слишком много времени. Попробуйте ещё раз.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse document with Firebase AI", e)
            throw IllegalStateException(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Не удалось распознать файл. Попробуйте скриншот или CSV-выписку."
            )
        }
    }

    suspend fun parseTextFallback(rawText: String, displayName: String?): BankImportResult {
        val snippet = rawText.trim().take(24_000)
        if (snippet.isBlank()) {
            throw IllegalStateException("В файле не найдено текста с расходами.")
        }
        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        text("$EXTRACTION_PROMPT\n\nДанные файла:\n$snippet")
                    }
                )
            }
            parseJsonResult(
                rawJson = response.text,
                fallbackSource = displayName?.takeIf { it.isNotBlank() }?.let { "Файл: $it" }
                    ?: "Распознано из файла"
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Text fallback timed out", e)
            throw IllegalStateException("Анализ файла занял слишком много времени. Попробуйте ещё раз.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse text fallback with Firebase AI", e)
            throw IllegalStateException(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Не удалось распознать содержимое файла."
            )
        }
    }

    private fun parseJsonResult(rawJson: String?, fallbackSource: String): BankImportResult {
        val jsonText = rawJson?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("Модель вернула пустой ответ.")
        val obj = JSONObject(jsonText)

        val totals = linkedMapOf<ExpenseCategoryKey, Double>()
        fun addIfPositive(key: ExpenseCategoryKey, field: String) {
            val value = obj.optDouble(field, 0.0)
            if (value.isFinite() && value > 0.0) {
                totals[key] = value.roundToLong().toDouble()
            }
        }

        addIfPositive(ExpenseCategoryKey.HOUSING, "housing")
        addIfPositive(ExpenseCategoryKey.FOOD, "groceries")
        addIfPositive(ExpenseCategoryKey.DINING, "dining")
        addIfPositive(ExpenseCategoryKey.TRANSPORT, "transport")
        addIfPositive(ExpenseCategoryKey.LIFESTYLE, "shopping_leisure")
        addIfPositive(ExpenseCategoryKey.CHILDREN_HEALTH, "children_health")
        addIfPositive(ExpenseCategoryKey.CREDITS, "credits")
        addIfPositive(ExpenseCategoryKey.OTHER, "other")

        val bankName = obj.optString("bank_name", "").takeIf { it.isNotBlank() && it != "null" }
        val note = obj.optString("note", "").takeIf { it.isNotBlank() && it != "null" }
        val summary = buildString {
            if (!bankName.isNullOrBlank()) {
                append("Афина распознала расходы ($bankName)")
            } else {
                append(fallbackSource)
            }
            if (!note.isNullOrBlank()) {
                append(" • ")
                append(note)
            }
        }

        return BankImportResult(
            totalsByCategory = totals,
            parsedItemsCount = totals.size,
            skippedItemsCount = 0,
            sourceSummary = summary
        )
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) {
            return context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }

        var sampleSize = 1
        while (max(origW / sampleSize, origH / sampleSize) > MAX_IMAGE_DIMENSION * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide <= MAX_IMAGE_DIMENSION) {
            return decoded
        }
        val scale = MAX_IMAGE_DIMENSION.toFloat() / maxSide.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }
}
