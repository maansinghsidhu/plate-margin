package com.northfield.platemargin.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.platemargin.R
import com.northfield.platemargin.data.ai.ParsedInvoiceResult
import com.northfield.platemargin.domain.model.ComponentTargetType
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.RecipeComponent
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun IngredientEditDialog(
    initial: VendorIngredient?,
    onDismiss: () -> Unit,
    onSave: (VendorIngredient) -> Unit,
) {
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var vendor by rememberSaveable(initial?.id) { mutableStateOf(initial?.vendorName ?: "Local Distributor") }
    var packSizeText by rememberSaveable(initial?.id) { mutableStateOf((initial?.packSize ?: 5.0).toString()) }
    var selectedUnitName by rememberSaveable(initial?.id) {
        mutableStateOf((initial?.purchaseUnit ?: PurchaseUnit.KG).name)
    }
    val selectedUnit = PurchaseUnit.entries.firstOrNull { it.name == selectedUnitName } ?: PurchaseUnit.KG
    var priceText by rememberSaveable(initial?.id) {
        mutableStateOf(String.format(Locale.US, "%.2f", (initial?.packPriceCents ?: 4200L) / 100.0))
    }
    var yieldText by rememberSaveable(initial?.id) { mutableStateOf((initial?.yieldPercent ?: 85.0).toString()) }

    val titleRes = if (initial == null) R.string.title_add_vendor_ingredient else R.string.title_edit_ingredient
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_ingredient_name)) },
                    singleLine = true,
                    modifier = Modifier.testTag("input_ingredient_name"),
                )
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it },
                    label = { Text(stringResource(R.string.field_vendor)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = packSizeText,
                    onValueChange = { packSizeText = it },
                    label = { Text(stringResource(R.string.field_ap_pack_size)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                UnitChipStrip(selectedUnit = selectedUnit, onSelect = { selectedUnitName = it.name })
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.field_pack_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.testTag("input_ingredient_price"),
                )
                OutlinedTextField(
                    value = yieldText,
                    onValueChange = { yieldText = it },
                    label = { Text(stringResource(R.string.field_ep_yield_range)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.testTag("input_ingredient_yield"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val draft = IngredientDraft(name, vendor, packSizeText, selectedUnit, priceText, yieldText)
                    onSave(buildEditedIngredient(initial, draft))
                },
                modifier = Modifier.testTag("btn_save_ingredient"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private data class IngredientDraft(
    val name: String,
    val vendor: String,
    val packSizeText: String,
    val selectedUnit: PurchaseUnit,
    val priceText: String,
    val yieldText: String,
)

private fun buildEditedIngredient(
    initial: VendorIngredient?,
    draft: IngredientDraft,
): VendorIngredient {
    val pack = (draft.packSizeText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.01)
    val priceCents = ((draft.priceText.toDoubleOrNull() ?: 10.0) * 100.0).roundToLong().coerceAtLeast(1L)
    val yieldPct = (draft.yieldText.toDoubleOrNull() ?: 90.0).coerceIn(1.0, 100.0)
    return VendorIngredient(
        id = initial?.id ?: "ing_${UUID.randomUUID().toString().take(8)}",
        name = draft.name.trim().ifBlank { "New Ingredient" },
        category = initial?.category ?: "Pantry",
        vendorName = draft.vendor.trim().ifBlank { "Distributor" },
        packSize = pack,
        purchaseUnit = draft.selectedUnit,
        packPriceCents = priceCents,
        yieldPercent = yieldPct,
        lastPackPriceCents = initial?.lastPackPriceCents,
    )
}

@Composable
private fun UnitChipStrip(
    selectedUnit: PurchaseUnit,
    onSelect: (PurchaseUnit) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PurchaseUnit.entries.forEach { unit ->
            FilterChip(
                selected = unit == selectedUnit,
                onClick = { onSelect(unit) },
                label = { Text(unit.label) },
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SubRecipeDialog(
    ingredients: List<VendorIngredient>,
    onDismiss: () -> Unit,
    onSave: (SubRecipe) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var yieldQtyText by rememberSaveable { mutableStateOf("1.0") }
    var qFactorText by rememberSaveable { mutableStateOf("4.0") }
    val firstIng = ingredients.firstOrNull()
    var firstIngQtyText by rememberSaveable { mutableStateOf("400") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.title_new_subrecipe)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_subrecipe_name)) },
                    singleLine = true,
                    modifier = Modifier.testTag("input_subrecipe_name"),
                )
                OutlinedTextField(
                    value = yieldQtyText,
                    onValueChange = { yieldQtyText = it },
                    label = { Text(stringResource(R.string.field_batch_yield_liters)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = qFactorText,
                    onValueChange = { qFactorText = it },
                    label = { Text(stringResource(R.string.field_q_factor_waste)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                if (firstIng != null) {
                    OutlinedTextField(
                        value = firstIngQtyText,
                        onValueChange = { firstIngQtyText = it },
                        label = { Text("${firstIng.name} (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(buildSubRecipe(name, yieldQtyText, qFactorText, firstIng, firstIngQtyText))
                },
                modifier = Modifier.testTag("btn_save_subrecipe"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private fun buildSubRecipe(
    name: String,
    yieldQtyText: String,
    qFactorText: String,
    firstIng: VendorIngredient?,
    firstIngQtyText: String,
): SubRecipe {
    val comps = firstIng?.let {
        listOf(
            RecipeComponent(
                id = "sc_${UUID.randomUUID().toString().take(6)}",
                targetType = ComponentTargetType.INGREDIENT,
                targetId = it.id,
                quantity = (firstIngQtyText.toDoubleOrNull() ?: 250.0).coerceAtLeast(1.0),
                unit = PurchaseUnit.G,
            ),
        )
    }.orEmpty()
    return SubRecipe(
        id = "sub_${UUID.randomUUID().toString().take(8)}",
        name = name.trim().ifBlank { "House Prep Batch" },
        prepCategory = "Prep",
        yieldQuantity = (yieldQtyText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1),
        yieldUnit = PurchaseUnit.L,
        qFactorPercent = (qFactorText.toDoubleOrNull() ?: 4.0).coerceIn(0.0, 25.0),
        components = comps,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun VendorCsvImportSheet(
    initialText: String,
    onDismiss: () -> Unit,
    onImportCsv: (String) -> Unit,
) {
    var csvText by rememberSaveable(initialText) {
        mutableStateOf(
            initialText.ifBlank {
                "Ingredient,Category,Vendor,PackSize,Unit,Price,Yield\n" +
                    "Dry-Aged Beef Chuck,Protein,Heritage Meats,5.0,kg,76.00,82\n" +
                    "Echalion Shallots,Produce,Valley Produce,5.0,kg,21.00,76"
            },
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.title_csv_import), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.subtitle_csv_import),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = csvText,
                onValueChange = { csvText = it },
                label = { Text(stringResource(R.string.field_vendor_csv_data)) },
                minLines = 5,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth().testTag("input_csv_import"),
            )
            Button(
                onClick = { onImportCsv(csvText) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_apply_csv_import"),
            ) {
                Text(stringResource(R.string.action_apply_vendor_prices))
            }
        }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun InvoiceParserSheet(
    isParsing: Boolean,
    parsedResult: ParsedInvoiceResult?,
    onDismiss: () -> Unit,
    onParseTextOrSample: (String) -> Unit,
    onParseBitmap: (Bitmap) -> Unit,
    onApplyParsedInvoice: () -> Unit,
) {
    val context = LocalContext.current
    var invoiceSnippet by rememberSaveable {
        mutableStateOf(
            "Dry-Aged Beef Chuck 5kg - \$78.50\n" +
                "Cultured Normandy Butter 2.5kg - \$36.25\n" +
                "Wild Line Sea Bass 3kg - \$89.00",
        )
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.onSuccess { bmp -> onParseBitmap(bmp) }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.title_invoice_ocr), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.subtitle_invoice_ocr),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = invoiceSnippet,
                onValueChange = { invoiceSnippet = it },
                label = { Text(stringResource(R.string.field_invoice_ocr_text)) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("input_invoice_text"),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_pick_invoice_photo))
                }
                Button(
                    onClick = { onParseTextOrSample(invoiceSnippet) },
                    enabled = !isParsing,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_run_invoice_parse"),
                ) {
                    Text(stringResource(R.string.action_extract_line_items))
                }
            }
            if (isParsing) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.status_analyzing_invoice))
                }
            }
            if (parsedResult != null) {
                ParsedInvoicePreviewCard(parsedResult = parsedResult, onApply = onApplyParsedInvoice)
            }
        }
    }
}

@Composable
private fun ParsedInvoicePreviewCard(
    parsedResult: ParsedInvoiceResult,
    onApply: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(parsedResult.vendorName, style = MaterialTheme.typography.titleMedium)
        Text(
            text = parsedResult.note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        parsedResult.lines.forEach { line ->
            val deltaStr = line.inflationPercent?.let { String.format(Locale.US, " (%+.1f%%)", it) }.orEmpty()
            val priceStr = String.format(Locale.US, "%.2f", line.newPackPriceDollars)
            Text("• ${line.ingredientName}: $$priceStr$deltaStr", style = MaterialTheme.typography.labelMedium)
        }
        Button(
            onClick = onApply,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_apply_invoice_updates"),
        ) {
            Text(stringResource(R.string.action_apply_price_updates))
        }
    }
}
