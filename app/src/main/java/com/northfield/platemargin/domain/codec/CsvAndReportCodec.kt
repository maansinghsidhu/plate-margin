package com.northfield.platemargin.domain.codec

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.northfield.platemargin.domain.model.CostTreeNode
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.MenuMatrixAnalysis
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.VendorIngredient
import java.io.OutputStream
import java.util.Locale
import kotlin.math.roundToLong

data class VendorPriceImportRow(
    val ingredientName: String,
    val vendorName: String,
    val packSize: Double,
    val unit: PurchaseUnit,
    val packPriceCents: Long,
    val yieldPercent: Double?,
)

object CsvAndReportCodec {
    private const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    private const val MAX_IMPORT_ROWS = 5_000
    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeCsvCell(raw: String): String {
        val trimmedLeading = raw.trimStart()
        val needsNeutralize =
            (raw.isNotEmpty() && raw[0] in FORMULA_PREFIXES) ||
                (trimmedLeading.isNotEmpty() && trimmedLeading[0] in FORMULA_PREFIXES)
        val neutralized = if (needsNeutralize) "'$raw" else raw
        val escaped = neutralized.replace("\"", "\"\"")
        val needsQuotes = needsNeutralize ||
            escaped.contains(',') ||
            escaped.contains('"') ||
            escaped.contains('\n') ||
            escaped.contains('\r')
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun exportMatrixCsv(
        analysis: MenuMatrixAnalysis,
        currencySymbol: String,
    ): String {
        val builder = StringBuilder()
        builder.appendLine(
            "Dish,Category,Plate Cost ($currencySymbol),Menu Price ($currencySymbol)," +
                "Food Cost %,Suggested Price ($currencySymbol),Contribution Margin ($currencySymbol)," +
                "Weekly Sold,Quadrant",
        )
        for (summary in analysis.summaries) {
            val cells = listOf(
                summary.dish.name,
                summary.dish.menuCategory,
                formatMoneyValue(summary.totalPlateCostCents),
                formatMoneyValue(summary.dish.menuPriceCents),
                String.format(Locale.US, "%.1f", summary.actualFoodCostPercent),
                formatMoneyValue(summary.suggestedMenuPriceCents),
                formatMoneyValue(summary.contributionMarginCents),
                summary.dish.weeklyUnitsSold.toString(),
                summary.quadrant.displayName,
            )
            builder.appendLine(cells.joinToString(",") { sanitizeCsvCell(it) })
        }
        return builder.toString()
    }

    fun exportPrepTicketText(
        summary: DishCostSummary,
        currencySymbol: String,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("=== PLATEMARGIN KITCHEN TICKET ===")
        sb.appendLine("Dish: ${summary.dish.name} (${summary.dish.menuCategory})")
        sb.appendLine(
            "Menu Price: $currencySymbol${formatMoneyValue(summary.dish.menuPriceCents)} | " +
                "Plate Cost: $currencySymbol${formatMoneyValue(summary.totalPlateCostCents)} | " +
                "Food Cost: ${String.format(Locale.US, "%.1f", summary.actualFoodCostPercent)}%",
        )
        sb.appendLine("Quadrant: ${summary.quadrant.displayName} — ${summary.quadrant.chefAdvice}")
        sb.appendLine("--- Cost Tree ---")
        appendTreeLines(sb, summary.rootTree.children, currencySymbol, indent = 0)
        sb.appendLine(
            "Q-Factor (${String.format(Locale.US, "%.1f", summary.dish.qFactorPercent)}%): " +
                "$currencySymbol${formatMoneyValue(summary.qFactorCostCents)}",
        )
        sb.appendLine(
            "Labor & Overhead: $currencySymbol" +
                formatMoneyValue(summary.laborCostCents + summary.overheadCostCents),
        )
        return sb.toString()
    }

    fun exportIngredientsCsv(
        ingredients: List<VendorIngredient>,
        currencySymbol: String,
    ): String {
        val builder = StringBuilder()
        builder.appendLine("Ingredient,Category,Vendor,Pack Size,Unit,Pack Price ($currencySymbol),EP Yield %")
        for (item in ingredients) {
            val cells = listOf(
                item.name,
                item.category,
                item.vendorName,
                String.format(Locale.US, "%.2f", item.packSize),
                item.purchaseUnit.label,
                formatMoneyValue(item.packPriceCents),
                String.format(Locale.US, "%.1f", item.yieldPercent),
            )
            builder.appendLine(cells.joinToString(",") { sanitizeCsvCell(it) })
        }
        return builder.toString()
    }

    fun parseVendorCsv(rawCsv: String): Result<List<VendorPriceImportRow>> {
        val byteLen = rawCsv.toByteArray(Charsets.UTF_8).size
        if (byteLen > MAX_IMPORT_BYTES) {
            return Result.failure(IllegalArgumentException("CSV exceeds 2 MB safety limit."))
        }
        val lines = rawCsv.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MAX_IMPORT_ROWS + 2)
            .toList()
        if (lines.isEmpty()) {
            return Result.failure(IllegalArgumentException("CSV is empty."))
        }
        if (lines.size > MAX_IMPORT_ROWS + 1) {
            return Result.failure(IllegalArgumentException("CSV exceeds $MAX_IMPORT_ROWS row safety limit."))
        }

        val parsedRows = mutableListOf<VendorPriceImportRow>()
        val startIndex = if (lines.first().lowercase(Locale.US).contains("ingredient")) 1 else 0

        for (i in startIndex until lines.size) {
            val cols = splitCsvLine(lines[i])
            if (cols.size < 4) continue
            val name = cols[0].trim().removePrefix("'")
            if (name.isBlank()) continue
            val vendor = if (cols.size >= 6) cols[2].trim().removePrefix("'") else "Imported Vendor"
            val packSize = (if (cols.size >= 6) cols[3] else cols[1]).toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.0
            val unitStr = (if (cols.size >= 6) cols[4] else cols[2]).trim()
            val unit = parsePurchaseUnit(unitStr)
            val priceStr = (if (cols.size >= 6) cols[5] else cols[3])
                .replace("$", "")
                .replace("£", "")
                .replace("€", "")
                .trim()
            val priceDouble = priceStr.toDoubleOrNull() ?: continue
            val priceCents = (priceDouble * 100.0).roundToLong().coerceAtLeast(0L)
            val yieldPct = if (cols.size >= 7) cols[6].toDoubleOrNull()?.coerceIn(1.0, 100.0) else null
            parsedRows += VendorPriceImportRow(
                ingredientName = name,
                vendorName = vendor.ifBlank { "Imported Vendor" },
                packSize = packSize,
                unit = unit,
                packPriceCents = priceCents,
                yieldPercent = yieldPct,
            )
        }

        return if (parsedRows.isEmpty()) {
            Result.failure(
                IllegalArgumentException(
                    "No valid rows found. Expected columns: Ingredient,Category,Vendor,PackSize,Unit,Price",
                ),
            )
        } else {
            Result.success(parsedRows)
        }
    }

    fun writeBrandedMenuReportPdf(
        analysis: MenuMatrixAnalysis,
        currencySymbol: String,
        kitchenName: String,
        outputStream: OutputStream,
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        drawMenuReportPage(page.canvas, analysis, currencySymbol, kitchenName)
        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    private fun drawMenuReportPage(
        canvas: Canvas,
        analysis: MenuMatrixAnalysis,
        currencySymbol: String,
        kitchenName: String,
    ) {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F5E4B")
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14171A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14171A")
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
        }

        var y = 48f
        canvas.drawText("PlateMargin — Menu Engineering & Quote Report", 40f, y, titlePaint)
        y += 20f
        canvas.drawText(
            "$kitchenName | Avg Food Cost: ${String.format(Locale.US, "%.1f%%", analysis.averageFoodCostPercent)} | " +
                "Weekly Profit: $currencySymbol${formatMoneyValue(analysis.totalWeeklyProfitCents)}",
            40f,
            y,
            bodyPaint,
        )
        y += 24f
        canvas.drawText("Dish                         Cost       Price      FC%    Quadrant", 40f, y, monoPaint)
        y += 14f

        for (summary in analysis.summaries.take(32)) {
            val row = String.format(
                Locale.US,
                "%-26s %8s %10s %6.1f%%  %s",
                summary.dish.name.take(26),
                "$currencySymbol${formatMoneyValue(summary.totalPlateCostCents)}",
                "$currencySymbol${formatMoneyValue(summary.dish.menuPriceCents)}",
                summary.actualFoodCostPercent,
                summary.quadrant.displayName,
            )
            canvas.drawText(row, 40f, y, monoPaint)
            y += 18f
        }
    }

    private fun appendTreeLines(
        sb: StringBuilder,
        nodes: List<CostTreeNode>,
        currencySymbol: String,
        indent: Int,
    ) {
        val prefix = "  ".repeat(indent)
        for (node in nodes) {
            sb.appendLine(
                "$prefix• ${node.name}: ${String.format(Locale.US, "%.1f", node.epQuantity)} ${node.unitLabel} EP " +
                    "(${String.format(Locale.US, "%.0f", node.yieldPercent)}% yield) = " +
                    "$currencySymbol${formatMoneyValue(node.yieldAdjustedCostCents)}",
            )
            if (node.children.isNotEmpty()) {
                appendTreeLines(sb, node.children, currencySymbol, indent + 1)
            }
        }
    }

    private fun parsePurchaseUnit(raw: String): PurchaseUnit {
        return when (raw.lowercase(Locale.US)) {
            "kg" -> PurchaseUnit.KG
            "g" -> PurchaseUnit.G
            "lb", "lbs" -> PurchaseUnit.LB
            "oz" -> PurchaseUnit.OZ
            "l" -> PurchaseUnit.L
            "ml" -> PurchaseUnit.ML
            "fl oz", "floz" -> PurchaseUnit.FL_OZ
            "case", "cs" -> PurchaseUnit.CASE
            else -> PurchaseUnit.EACH
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var idx = 0
        while (idx < line.length) {
            val ch = line[idx]
            when {
                ch == '"' -> {
                    if (inQuotes && idx + 1 < line.length && line[idx + 1] == '"') {
                        current.append('"')
                        idx++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
            idx++
        }
        result += current.toString()
        return result
    }

    fun formatMoneyValue(cents: Long): String {
        val negative = cents < 0L
        val absCents = kotlin.math.abs(cents)
        val whole = absCents / 100L
        val frac = absCents % 100L
        val prefix = if (negative) "-" else ""
        return String.format(Locale.US, "%s%d.%02d", prefix, whole, frac)
    }
}
