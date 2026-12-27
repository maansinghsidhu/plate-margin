package com.northfield.platemargin.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.northfield.platemargin.domain.codec.CsvAndReportCodec
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.MenuMatrixAnalysis
import java.io.File

object ExportHelper {
    fun shareTextFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        chooserTitle: String,
    ): Result<Unit> {
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(content, Charsets.UTF_8)
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, fileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun shareBrandedPdfReport(
        context: Context,
        analysis: MenuMatrixAnalysis,
        currencySymbol: String,
        kitchenName: String,
    ): Result<File> {
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(dir, "platemargin-menu-engineering.pdf")
            pdfFile.outputStream().use { out ->
                CsvAndReportCodec.writeBrandedMenuReportPdf(
                    analysis = analysis,
                    currencySymbol = currencySymbol,
                    kitchenName = kitchenName,
                    outputStream = out,
                )
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "PlateMargin Menu Engineering Report")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Branded PDF Report").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            pdfFile
        }
    }

    fun sharePrepTicket(
        context: Context,
        summary: DishCostSummary,
        currencySymbol: String,
    ): Result<Unit> {
        val ticket = CsvAndReportCodec.exportPrepTicketText(summary, currencySymbol)
        val safeName = summary.dish.name
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "dish" }
        return shareTextFile(
            context = context,
            fileName = "ticket-$safeName.txt",
            mimeType = "text/plain",
            content = ticket,
            chooserTitle = "Share Kitchen Prep Ticket",
        )
    }
}
