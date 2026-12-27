package com.northfield.platemargin.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.platemargin.R
import com.northfield.platemargin.domain.codec.CsvAndReportCodec
import com.northfield.platemargin.domain.engine.CostingEngine
import com.northfield.platemargin.domain.model.PriceHistoryEntry
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import com.northfield.platemargin.ui.components.IngredientEditDialog
import com.northfield.platemargin.ui.components.InvoiceParserSheet
import com.northfield.platemargin.ui.components.SubRecipeDialog
import com.northfield.platemargin.ui.components.VendorCsvImportSheet
import com.northfield.platemargin.ui.state.KitchenAction
import com.northfield.platemargin.ui.state.PlateMarginUiState
import java.util.Locale

private enum class PantrySection(val labelRes: Int) {
    INGREDIENTS(R.string.pantry_tab_ingredients),
    SUB_RECIPES(R.string.pantry_tab_subrecipes),
    PRICE_LOG(R.string.pantry_tab_price_log),
}

@Composable
fun VendorPantryScreen(
    state: PlateMarginUiState,
    onAction: (KitchenAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSectionName by rememberSaveable { mutableStateOf(PantrySection.INGREDIENTS.name) }
    val activeSection = PantrySection.entries.firstOrNull { it.name == activeSectionName }
        ?: PantrySection.INGREDIENTS
    var editingIngredientId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingIngredient = state.ingredients.firstOrNull { it.id == editingIngredientId }
    var showAddIngredient by rememberSaveable { mutableStateOf(false) }
    var showAddSubRecipe by rememberSaveable { mutableStateOf(false) }
    val symbol = state.preferences.currencySymbol
    val subMap = remember(state.subRecipes) { state.subRecipes.associateBy { it.id } }
    val ingMap = remember(state.ingredients) { state.ingredients.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PantryActionsHeader(
                isPro = state.entitlement.isPro,
                onAddIngredient = { showAddIngredient = true },
                onAddSubRecipe = { showAddSubRecipe = true },
                onOpenCsvImport = { onAction(KitchenAction.ShowCsvImport(true)) },
                onOpenInvoiceOcr = {
                    if (state.entitlement.isPro) {
                        onAction(KitchenAction.ShowInvoiceParser(true))
                    } else {
                        onAction(KitchenAction.ShowPaywall(true))
                    }
                },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PantrySection.entries.forEach { sec ->
                    FilterChip(
                        selected = activeSection == sec,
                        onClick = { activeSectionName = sec.name },
                        label = { Text(stringResource(sec.labelRes)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
        when (activeSection) {
            PantrySection.INGREDIENTS -> items(state.ingredients, key = { it.id }) { ing ->
                IngredientRowCard(
                    ingredient = ing,
                    currencySymbol = symbol,
                    onClick = { editingIngredientId = ing.id },
                    onDelete = { onAction(KitchenAction.DeleteIngredient(ing.id)) },
                )
            }
            PantrySection.SUB_RECIPES -> items(state.subRecipes, key = { it.id }) { sub ->
                val batchCost = CostingEngine.computeSubRecipeBatchCostCents(sub, subMap, ingMap).batchCostCents
                SubRecipeRowCard(
                    subRecipe = sub,
                    batchCostCents = batchCost,
                    currencySymbol = symbol,
                    onDelete = { onAction(KitchenAction.DeleteSubRecipe(sub.id)) },
                )
            }
            PantrySection.PRICE_LOG -> items(state.priceHistory, key = { it.id }) { entry ->
                PriceHistoryRowCard(entry = entry, currencySymbol = symbol)
            }
        }
    }

    PantryModalOverlays(
        state = state,
        showAddIngredient = showAddIngredient,
        editingIngredient = editingIngredient,
        showAddSubRecipe = showAddSubRecipe,
        onDismissIngredient = {
            showAddIngredient = false
            editingIngredientId = null
        },
        onDismissSubRecipe = { showAddSubRecipe = false },
        onAction = onAction,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantryActionsHeader(
    isPro: Boolean,
    onAddIngredient: () -> Unit,
    onAddSubRecipe: () -> Unit,
    onOpenCsvImport: () -> Unit,
    onOpenInvoiceOcr: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.title_vendor_pantry),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onAddIngredient,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_add_ingredient"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" ${stringResource(R.string.action_ingredient_short)}")
            }
            OutlinedButton(onClick = onAddSubRecipe, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_subrecipe_plus))
            }
            OutlinedButton(
                onClick = onOpenCsvImport,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_open_csv_import"),
            ) {
                Text(stringResource(R.string.shortcut_import_csv_short))
            }
            OutlinedButton(
                onClick = onOpenInvoiceOcr,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_invoice_parser"),
            ) {
                Icon(Icons.Default.DocumentScanner, contentDescription = null)
                val ocrLabel = stringResource(
                    if (isPro) R.string.action_invoice_ocr else R.string.action_invoice_ocr_pro,
                )
                Text(" $ocrLabel")
            }
        }
    }
}

@Composable
private fun PantryModalOverlays(
    state: PlateMarginUiState,
    showAddIngredient: Boolean,
    editingIngredient: VendorIngredient?,
    showAddSubRecipe: Boolean,
    onDismissIngredient: () -> Unit,
    onDismissSubRecipe: () -> Unit,
    onAction: (KitchenAction) -> Unit,
) {
    if (showAddIngredient || editingIngredient != null) {
        IngredientEditDialog(
            initial = editingIngredient,
            onDismiss = onDismissIngredient,
            onSave = { ing ->
                onAction(KitchenAction.SaveIngredient(ing))
                onDismissIngredient()
            },
        )
    }
    if (showAddSubRecipe) {
        SubRecipeDialog(
            ingredients = state.ingredients,
            onDismiss = onDismissSubRecipe,
            onSave = { sub ->
                onAction(KitchenAction.SaveSubRecipe(sub))
                onDismissSubRecipe()
            },
        )
    }
    if (state.showCsvImportSheet) {
        VendorCsvImportSheet(
            initialText = state.pendingSharedCsvText,
            onDismiss = { onAction(KitchenAction.ShowCsvImport(false)) },
            onImportCsv = { onAction(KitchenAction.ImportVendorCsv(it)) },
        )
    }
    if (state.showInvoiceParserSheet) {
        InvoiceParserSheet(
            isParsing = state.isParsingInvoice,
            parsedResult = state.parsedInvoice,
            onDismiss = { onAction(KitchenAction.ShowInvoiceParser(false)) },
            onParseTextOrSample = { onAction(KitchenAction.ParseInvoiceText(it)) },
            onParseBitmap = { onAction(KitchenAction.ParseInvoiceBitmap(it)) },
            onApplyParsedInvoice = { onAction(KitchenAction.ApplyParsedInvoice) },
        )
    }
}

@Composable
private fun IngredientRowCard(
    ingredient: VendorIngredient,
    currencySymbol: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val epPerBase = CostingEngine.computeEdiblePortionCostPerBaseUnitCents(ingredient)
    val per100Cents = (epPerBase * 100.0).toLong()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(ingredient.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${ingredient.vendorName} · ${ingredient.packSize} ${ingredient.purchaseUnit.label} @ " +
                        "$currencySymbol${CsvAndReportCodec.formatMoneyValue(ingredient.packPriceCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "EP Yield ${String.format(Locale.US, "%.0f", ingredient.yieldPercent)}% · " +
                        "$currencySymbol${CsvAndReportCodec.formatMoneyValue(per100Cents)} / 100 base",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
            }
        }
    }
}

@Composable
private fun SubRecipeRowCard(
    subRecipe: SubRecipe,
    batchCostCents: Long,
    currencySymbol: String,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(subRecipe.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Yield ${subRecipe.yieldQuantity} ${subRecipe.yieldUnit.label} · " +
                        "${subRecipe.components.size} items · Batch $currencySymbol" +
                        CsvAndReportCodec.formatMoneyValue(batchCostCents),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
            }
        }
    }
}

@Composable
private fun PriceHistoryRowCard(
    entry: PriceHistoryEntry,
    currencySymbol: String,
) {
    val delta = entry.newPriceCents - entry.oldPriceCents
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.ingredientName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${entry.vendorName} · ${entry.source}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "$currencySymbol${CsvAndReportCodec.formatMoneyValue(entry.oldPriceCents)} -> " +
                    "$currencySymbol${CsvAndReportCodec.formatMoneyValue(entry.newPriceCents)} " +
                    "(${if (delta >= 0) "+" else ""}${CsvAndReportCodec.formatMoneyValue(delta)})",
                style = MaterialTheme.typography.labelSmall,
                color = if (delta > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            )
        }
    }
}
