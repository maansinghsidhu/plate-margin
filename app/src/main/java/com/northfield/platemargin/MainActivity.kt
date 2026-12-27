package com.northfield.platemargin

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.graphics.createBitmap
import com.northfield.platemargin.ui.PlateMarginRoot
import com.northfield.platemargin.ui.state.KitchenAction
import com.northfield.platemargin.ui.state.KitchenDestination
import com.northfield.platemargin.ui.state.PlateMarginViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PlateMarginViewModel by viewModels {
        val container = (application as PlateMarginApp).container
        PlateMarginViewModel.Factory(
            kitchenRepository = container.kitchenRepository,
            preferencesRepository = container.preferencesRepository,
            entitlementRepository = container.entitlementRepository,
            invoiceParserRepository = container.invoiceParserRepository,
            cloudSyncRepository = container.cloudSyncRepository,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleInboundIntent(intent)
        }
        setContent {
            PlateMarginRoot(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleInboundIntent(intent)
    }

    private fun handleInboundIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            PlateMarginApp.ACTION_NEW_DISH -> {
                viewModel.onAction(KitchenAction.Navigate(KitchenDestination.COST_TREE))
                viewModel.onAction(KitchenAction.ShowNewDishDialog(true))
            }
            PlateMarginApp.ACTION_IMPORT_VENDOR -> {
                viewModel.onAction(KitchenAction.Navigate(KitchenDestination.PANTRY))
                viewModel.onAction(KitchenAction.ShowCsvImport(true))
            }
            PlateMarginApp.ACTION_MATRIX -> {
                viewModel.onAction(KitchenAction.Navigate(KitchenDestination.MATRIX))
            }
            Intent.ACTION_SEND -> handleSendIntent(intent)
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                readTextFromUri(uri)?.let { viewModel.onAction(KitchenAction.HandleSharedCsv(it)) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun handleSendIntent(intent: Intent) {
        val mime = intent.type.orEmpty()
        val extraText = intent.getStringExtra(Intent.EXTRA_TEXT)
        val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

        when {
            mime.startsWith("image/") && streamUri != null -> {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, streamUri))
                    } else {
                        MediaStore.Images.Media.getBitmap(contentResolver, streamUri)
                    }
                }.onSuccess { bmp -> viewModel.onAction(KitchenAction.HandleSharedInvoiceImage(bmp)) }
            }

            mime == "application/pdf" && streamUri != null -> {
                val rendered = renderPdfFirstPage(streamUri)
                if (rendered != null) {
                    viewModel.onAction(KitchenAction.HandleSharedInvoiceImage(rendered))
                } else {
                    viewModel.onAction(KitchenAction.Navigate(KitchenDestination.PANTRY))
                    viewModel.onAction(KitchenAction.ShowInvoiceParser(true))
                    viewModel.onAction(KitchenAction.PostMessage("Could not decode PDF page; paste invoice text."))
                }
            }

            streamUri != null -> {
                readTextFromUri(streamUri)?.let { viewModel.onAction(KitchenAction.HandleSharedCsv(it)) }
            }

            !extraText.isNullOrBlank() -> {
                viewModel.onAction(KitchenAction.HandleSharedCsv(extraText))
            }
        }
    }

    private fun renderPdfFirstPage(uri: Uri): Bitmap? {
        return runCatching {
            contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@use null
                    renderer.openPage(0).use { page ->
                        val bitmap = createBitmap(page.width.coerceAtLeast(1), page.height.coerceAtLeast(1))
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }

    private fun readTextFromUri(uri: Uri): String? {
        return runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().readText()
            }
        }.getOrNull()
    }
}
