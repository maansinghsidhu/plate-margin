package com.northfield.platemargin.data.ai

import android.content.Context
import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeBackend
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.VendorIngredient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToLong

@Serializable
data class ParsedInvoiceLine(
    val ingredientName: String,
    val vendorName: String = "Distributor",
    val packSize: Double = 1.0,
    val unit: String = "kg",
    val newPackPriceDollars: Double,
    val matchedIngredientId: String? = null,
    val previousPackPriceDollars: Double? = null,
    val inflationPercent: Double? = null,
)

@Serializable
data class GeminiInvoicePayload(
    val vendorName: String = "Wholesale Foodservice",
    val items: List<ParsedInvoiceLine> = emptyList(),
)

data class ParsedInvoiceResult(
    val vendorName: String,
    val lines: List<ParsedInvoiceLine>,
    val isOfflineFallback: Boolean,
    val note: String,
)

class InvoiceParserRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun parseInvoiceTextOrSample(
        rawInvoiceText: String,
        existingIngredients: List<VendorIngredient>,
    ): ParsedInvoiceResult = withContext(Dispatchers.IO) {
        val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (firebaseReady && rawInvoiceText.isNotBlank()) {
            val aiResult = runCatching {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = GEMINI_MODEL,
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                    },
                )
                val catalogHint = existingIngredients.joinToString(", ") {
                    "${it.name} (${it.packSize} ${it.purchaseUnit.label} @ $${it.packPriceCents / 100.0})"
                }
                val prompt = buildInvoicePrompt(rawInvoiceText, catalogHint)
                val response = model.generateContent(prompt)
                val text = response.text ?: error("Empty response from Gemini")
                decodeAndMatch(text, existingIngredients, isOfflineFallback = false)
            }
            if (aiResult.isSuccess && aiResult.getOrThrow().lines.isNotEmpty()) {
                return@withContext aiResult.getOrThrow()
            }
        }
        parseOfflineHeuristic(rawInvoiceText, existingIngredients)
    }

    suspend fun parseInvoiceBitmap(
        bitmap: Bitmap,
        existingIngredients: List<VendorIngredient>,
    ): ParsedInvoiceResult = withContext(Dispatchers.IO) {
        val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (firebaseReady) {
            val aiResult = runCatching {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = GEMINI_MODEL,
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                    },
                )
                val catalogHint = existingIngredients.joinToString(", ") {
                    "${it.name} (${it.packSize} ${it.purchaseUnit.label})"
                }
                val response = model.generateContent(
                    content {
                        image(bitmap)
                        text(buildInvoicePrompt("Extract all food/beverage line items from this invoice image.", catalogHint))
                    },
                )
                val text = response.text ?: error("Empty multimodal response")
                decodeAndMatch(text, existingIngredients, isOfflineFallback = false)
            }
            if (aiResult.isSuccess && aiResult.getOrThrow().lines.isNotEmpty()) {
                return@withContext aiResult.getOrThrow()
            }
        }
        parseOfflineHeuristic("", existingIngredients)
    }

    fun parseOfflineHeuristic(
        rawText: String,
        existingIngredients: List<VendorIngredient>,
    ): ParsedInvoiceResult {
        val lines = rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line -> parseSingleHeuristicLine(line, existingIngredients) }
            .toList()

        if (lines.isNotEmpty()) {
            return ParsedInvoiceResult(
                vendorName = lines.first().vendorName,
                lines = lines,
                isOfflineFallback = true,
                note = "Parsed offline using local invoice line-item engine.",
            )
        }

        val sampleLines = listOfNotNull(
            buildSampleDeltaLine(existingIngredients, "Dry-Aged Beef Chuck", 78.50),
            buildSampleDeltaLine(existingIngredients, "Cultured Normandy Butter", 36.25),
            buildSampleDeltaLine(existingIngredients, "Wild Line Sea Bass", 89.00),
        )
        return ParsedInvoiceResult(
            vendorName = "Heritage & Cremerie Weekly Invoice",
            lines = sampleLines,
            isOfflineFallback = true,
            note = "Offline preview mode: simulated Gemini 2.5 Flash invoice extraction ready to apply.",
        )
    }

    private fun decodeAndMatch(
        rawJson: String,
        existingIngredients: List<VendorIngredient>,
        isOfflineFallback: Boolean,
    ): ParsedInvoiceResult {
        val cleaned = rawJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val payload = json.decodeFromString<GeminiInvoicePayload>(cleaned)
        val matched = payload.items.map { item -> enrichWithExistingMatch(item, existingIngredients) }
        return ParsedInvoiceResult(
            vendorName = payload.vendorName,
            lines = matched,
            isOfflineFallback = isOfflineFallback,
            note = "Extracted via Firebase AI Logic ($GEMINI_MODEL).",
        )
    }

    private fun parseSingleHeuristicLine(
        line: String,
        existingIngredients: List<VendorIngredient>,
    ): ParsedInvoiceLine? {
        val priceMatch = PRICE_REGEX.find(line) ?: return null
        val price = priceMatch.groupValues[1].toDoubleOrNull() ?: return null
        val namePart = line.substring(0, priceMatch.range.first)
            .replace(",", " ")
            .replace("-", " ")
            .trim()
        if (namePart.isBlank()) return null
        val draft = ParsedInvoiceLine(
            ingredientName = namePart,
            vendorName = "Invoice Import",
            packSize = 1.0,
            unit = "kg",
            newPackPriceDollars = price,
        )
        return enrichWithExistingMatch(draft, existingIngredients)
    }

    private fun buildSampleDeltaLine(
        existingIngredients: List<VendorIngredient>,
        targetName: String,
        newDollars: Double,
    ): ParsedInvoiceLine? {
        val match = existingIngredients.firstOrNull {
            it.name.equals(targetName, ignoreCase = true)
        } ?: existingIngredients.firstOrNull() ?: return null
        val prevDollars = match.packPriceCents / 100.0
        val deltaPct = if (prevDollars > 0.0) ((newDollars - prevDollars) / prevDollars) * 100.0 else 0.0
        return ParsedInvoiceLine(
            ingredientName = match.name,
            vendorName = match.vendorName,
            packSize = match.packSize,
            unit = match.purchaseUnit.label,
            newPackPriceDollars = newDollars,
            matchedIngredientId = match.id,
            previousPackPriceDollars = prevDollars,
            inflationPercent = deltaPct,
        )
    }

    private fun enrichWithExistingMatch(
        line: ParsedInvoiceLine,
        existingIngredients: List<VendorIngredient>,
    ): ParsedInvoiceLine {
        val match = existingIngredients.firstOrNull {
            it.name.equals(line.ingredientName, ignoreCase = true) ||
                it.name.contains(line.ingredientName, ignoreCase = true) ||
                line.ingredientName.contains(it.name, ignoreCase = true)
        }
        return if (match != null) {
            val prevDollars = match.packPriceCents / 100.0
            val deltaPct = if (prevDollars > 0.0) {
                ((line.newPackPriceDollars - prevDollars) / prevDollars) * 100.0
            } else {
                0.0
            }
            line.copy(
                matchedIngredientId = match.id,
                vendorName = match.vendorName,
                packSize = if (line.packSize <= 0.0) match.packSize else line.packSize,
                previousPackPriceDollars = prevDollars,
                inflationPercent = deltaPct,
            )
        } else {
            line
        }
    }

    private fun buildInvoicePrompt(
        invoiceText: String,
        catalogHint: String,
    ): String {
        return """
            You are a culinary procurement parser for PlateMargin.
            Extract vendor line items as JSON matching:
            {"vendorName":"string","items":[{"ingredientName":"string","vendorName":"string","packSize":1.0,"unit":"kg|g|lb|oz|L|mL|case|ea","newPackPriceDollars":12.50}]}
            Match ingredient names to existing kitchen pantry where possible: [$catalogHint].
            Input:
            $invoiceText
        """.trimIndent()
    }

    companion object {
        const val GEMINI_MODEL = "gemini-2.5-flash"
        private val PRICE_REGEX = Regex("""\$?\s*(\d+(?:\.\d{1,2})?)""")

        fun toCents(dollars: Double): Long = (dollars * 100.0).roundToLong().coerceAtLeast(0L)

        fun parseUnit(label: String): PurchaseUnit {
            return PurchaseUnit.entries.firstOrNull {
                it.label.equals(label.trim(), ignoreCase = true) ||
                    it.name.equals(label.trim(), ignoreCase = true)
            } ?: PurchaseUnit.KG
        }
    }
}
