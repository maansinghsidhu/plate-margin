package com.northfield.platemargin.ui.components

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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

@Composable
fun IngredientEditDialog(
    initial: VendorIngredient?,
    onDismiss: () -> Unit,
    onSave: (VendorIngredient) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Protein") }
    var vendor by remember { mutableStateOf(initial?.vendorName ?: "Local Distributor") }
    var packSizeText by remember { mutableStateOf((initial?.packSize ?: 5.0).toString()) }
    var selectedUnit by remember { mutableStateOf(initial?.purchaseUnit ?: PurchaseUnit.KG) }
    var priceText by remember {
        mutableStateOf(
            String.format(Locale.US, "%.2f", (initial?.packPriceCents ?: 4200L) / 100.0),
        )
    }
    var yieldText by remember { mutableStateOf((initial?.yieldPercent ?: 85.0).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Vendor Ingredient" else "Edit Ingredient") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ingredient name") },
                    singleLine = true,
                    modifier = Modifier.testTag("input_ingredient_name"),
                )
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it },
                    label = { Text("Vendor") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = packSizeText,
                    onValueChange = { packSizeText = it },
                    label = { Text("AP Pack Size") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PurchaseUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = unit == selectedUnit,
                            onClick = { selectedUnit = unit },
                            label = { Text(unit.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Pack Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.testTag("input_ingredient_price"),
                )
                OutlinedTextField(
                    value = yieldText,
                    onValueChange = { yieldText = it },
                    label = { Text("EP Trim/Cook Yield % (1–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.testTag("input_ingredient_yield"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pack = (packSizeText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.01)
                    val priceCents = ((priceText.toDoubleOrNull() ?: 10.0) * 100.0).roundToLong().coerceAtLeast(1L)
                    val yieldPct = (yieldText.toDoubleOrNull() ?: 90.0).coerceIn(1.0, 100.0)
                    onSave(
                        VendorIngredient(
                            id = initial?.id ?: "ing_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim().ifBlank { "New Ingredient" },
                            category = category.trim().ifBlank { "Pantry" },
                            vendorName = vendor.trim().ifBlank { "Distributor" },
                            packSize = pack,
                            purchaseUnit = selectedUnit,
                            packPriceCents = priceCents,
                            yieldPercent = yieldPct,
                            lastPackPriceCents = initial?.lastPackPriceCents,
                        ),
                    )
                },
                modifier = Modifier.testTag("btn_save_ingredient"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
fun SubRecipeDialog(
    ingredients: List<VendorIngredient>,
    onDismiss: () -> Unit,
    onSave: (SubRecipe) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var yieldQtyText by remember { mutableStateOf("1.0") }
    var qFactorText by remember { mutableStateOf("4.0") }
    val firstIng = ingredients.firstOrNull()
    var firstIngQtyText by remember { mutableStateOf("400") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Prep Sub-Recipe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Sub-recipe name") },
                    singleLine = true,
                    modifier = Modifier.testTag("input_subrecipe_name"),
                )
                OutlinedTextField(
                    value = yieldQtyText,
                    onValueChange = { yieldQtyText = it },
                    label = { Text("Batch yield (L)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = qFactorText,
                    onValueChange = { qFactorText = it },
                    label = { Text("Q-Factor spice/waste %") },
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
                    val comps = if (firstIng != null) {
                        listOf(
                            RecipeComponent(
                                id = "sc_${UUID.randomUUID().toString().take(6)}",
                                targetType = ComponentTargetType.INGREDIENT,
                                targetId = firstIng.id,
                                quantity = (firstIngQtyText.toDoubleOrNull() ?: 250.0).coerceAtLeast(1.0),
                                unit = PurchaseUnit.G,
                            ),
                        )
                    } else {
                        emptyList()
                    }
                    onSave(
                        SubRecipe(
                            id = "sub_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim().ifBlank { "House Prep Batch" },
                            prepCategory = "Prep",
                            yieldQuantity = (yieldQtyText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1),
                            yieldUnit = PurchaseUnit.L,
                            qFactorPercent = (qFactorText.toDoubleOrNull() ?: 4.0).coerceIn(0.0, 25.0),
                            components = comps,
                        ),
                    )
                },
                modifier = Modifier.testTag("btn_save_subrecipe"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorCsvImportSheet(
    initialText: String,
    onDismiss: () -> Unit,
    onImportCsv: (String) -> Unit,
) {
    var csvText by remember(initialText) {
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Vendor Price CSV Import", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Paste or share a vendor CSV to update ingredient pack costs across all recipes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = csvText,
                onValueChange = { csvText = it },
                label = { Text("Vendor CSV data") },
                minLines = 5,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_csv_import"),
            )
            Button(
                onClick = { onImportCsv(csvText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_apply_csv_import"),
            ) {
                Text("Apply Vendor Prices")
            }
        }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvoiceParserSheet(
    isParsing: Boolean,
    parsedResult: ParsedInvoiceResult?,
    onDismiss: () -> Unit,
    onParseTextOrSample: (String) -> Unit,
    onParseBitmap: (android.graphics.Bitmap) -> Unit,
    onApplyParsedInvoice: () -> Unit,
) {
    val context = LocalContext.current
    var invoiceSnippet by remember {
        mutableStateOf(
            "Dry-Aged Beef Chuck 5kg - \$78.50\nCultured Normandy Butter 2.5kg - \$36.25\nWild Line Sea Bass 3kg - \$89.00",
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src)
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Gemini 2.5 Flash Invoice OCR", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Pick a distributor invoice photo or parse line items to detect price spikes automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = invoiceSnippet,
                onValueChange = { invoiceSnippet = it },
                label = { Text("Invoice line items or paste OCR text") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_invoice_text"),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Pick Invoice Photo")
                }
                Button(
                    onClick = { onParseTextOrSample(invoiceSnippet) },
                    enabled = !isParsing,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_run_invoice_parse"),
                ) {
                    Text("Extract Line Items")
                }
            }

            if (isParsing) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator()
                    Text("Analyzing distributor invoice...")
                }
            }

            if (parsedResult != null) {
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
                        val deltaStr = line.inflationPercent?.let {
                            String.format(Locale.US, " (%+.1f%%)", it)
                        }.orEmpty()
                        Text(
                            text = "• ${line.ingredientName}: $${String.format(Locale.US, "%.2f", line.newPackPriceDollars)}$deltaStr",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Button(
                        onClick = onApplyParsedInvoice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_apply_invoice_updates"),
                    ) {
                        Text("Apply Price Updates")
                    }
                }
            }
        }
    }
}
