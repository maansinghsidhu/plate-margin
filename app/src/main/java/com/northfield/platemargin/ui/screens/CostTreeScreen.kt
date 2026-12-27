package com.northfield.platemargin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.platemargin.R
import com.northfield.platemargin.domain.codec.CsvAndReportCodec
import com.northfield.platemargin.domain.model.ComponentTargetType
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.PurchaseUnit
import com.northfield.platemargin.domain.model.RecipeComponent
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import com.northfield.platemargin.ui.components.DishCostTreeDetailCard
import com.northfield.platemargin.ui.components.ExportHelper
import com.northfield.platemargin.ui.components.QuadrantBadge
import com.northfield.platemargin.ui.state.KitchenAction
import com.northfield.platemargin.ui.state.PlateMarginUiState
import com.northfield.platemargin.ui.theme.TabularCostStyle
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

@Composable
fun CostTreeScreen(
    state: PlateMarginUiState,
    onAction: (KitchenAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val selectedSummary = state.selectedDishSummary

    if (selectedSummary != null) {
        DishDrillDownView(
            summary = selectedSummary,
            currencySymbol = state.preferences.currencySymbol,
            onAction = onAction,
            onShareTicket = {
                ExportHelper.sharePrepTicket(context, selectedSummary, state.preferences.currencySymbol)
                    .onFailure { onAction(KitchenAction.PostMessage("Unable to open share sheet.")) }
            },
            modifier = modifier,
        )
    } else {
        DishTicketListView(
            state = state,
            onAction = onAction,
            onExportCsv = {
                val csv = CsvAndReportCodec.exportMatrixCsv(state.matrixAnalysis, state.preferences.currencySymbol)
                ExportHelper.shareTextFile(
                    context = context,
                    fileName = "platemargin-menu-costs.csv",
                    mimeType = "text/csv",
                    content = csv,
                    chooserTitle = "Export Menu Cost CSV",
                ).onFailure { onAction(KitchenAction.PostMessage("Export failed.")) }
            },
            onExportPdf = {
                if (state.entitlement.isPro) {
                    ExportHelper.shareBrandedPdfReport(
                        context = context,
                        analysis = state.matrixAnalysis,
                        currencySymbol = state.preferences.currencySymbol,
                        kitchenName = state.preferences.kitchenName,
                    ).onSuccess {
                        onAction(KitchenAction.PostMessage("Generated branded PDF menu report."))
                    }.onFailure {
                        onAction(KitchenAction.PostMessage("PDF generation failed."))
                    }
                } else {
                    onAction(KitchenAction.ShowPaywall(true))
                }
            },
            modifier = modifier,
        )
    }

    if (state.showNewDishDialog) {
        NewDishDialog(
            ingredients = state.ingredients,
            subRecipes = state.subRecipes,
            defaultTargetFoodCost = state.preferences.defaultTargetFoodCostPercent,
            defaultQFactor = state.preferences.defaultQFactorPercent,
            onDismiss = { onAction(KitchenAction.ShowNewDishDialog(false)) },
            onSave = { onAction(KitchenAction.SaveDish(it)) },
        )
    }
}

@Composable
private fun DishDrillDownView(
    summary: DishCostSummary,
    currencySymbol: String,
    onAction: (KitchenAction) -> Unit,
    onShareTicket: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("list_cost_tree_dishes"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { onAction(KitchenAction.CloseDishTree) },
                    modifier = Modifier.testTag("btn_back_cost_tree"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(
                    text = stringResource(R.string.title_dish_cost_ticket),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        item {
            DishCostTreeDetailCard(
                summary = summary,
                currencySymbol = currencySymbol,
                onUpdateTargetFoodCost = {
                    onAction(KitchenAction.SaveDish(summary.dish.copy(targetFoodCostPercent = it)))
                },
                onApplySuggestedPrice = { suggested ->
                    onAction(KitchenAction.SaveDish(summary.dish.copy(menuPriceCents = suggested)))
                    onAction(KitchenAction.PostMessage("Updated menu price for ${summary.dish.name}"))
                },
                onShareTicket = onShareTicket,
                onDeleteDish = { onAction(KitchenAction.DeleteDish(summary.dish.id)) },
            )
        }
    }
}

@Composable
private fun DishTicketListView(
    state: PlateMarginUiState,
    onAction: (KitchenAction) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = remember(state.matrixAnalysis.summaries) {
        listOf("All") + state.matrixAnalysis.summaries.map { it.dish.menuCategory }.distinct().sorted()
    }
    val symbol = state.preferences.currencySymbol

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("list_cost_tree_dishes"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BistroKpiHeaderCard(
                state = state,
                onAddDish = { onAction(KitchenAction.ShowNewDishDialog(true)) },
                onExportCsv = onExportCsv,
                onExportPdf = onExportPdf,
            )
        }
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { onAction(KitchenAction.SearchQuery(it)) },
                label = { Text(stringResource(R.string.field_search_dishes)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_search_dishes"),
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategoryFilter == cat,
                        onClick = { onAction(KitchenAction.FilterCategory(cat)) },
                        label = { Text(cat) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
        if (state.filteredSummaries.isEmpty()) {
            item { EmptyDishesCard(onAddDish = { onAction(KitchenAction.ShowNewDishDialog(true)) }) }
        } else {
            items(state.filteredSummaries, key = { it.dish.id }) { summary ->
                DishTicketCard(
                    summary = summary,
                    currencySymbol = symbol,
                    onClick = { onAction(KitchenAction.OpenDishTree(summary.dish.id)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BistroKpiHeaderCard(
    state: PlateMarginUiState,
    onAddDish: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val symbol = state.preferences.currencySymbol
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = state.preferences.kitchenName,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column {
                    Text(stringResource(R.string.kpi_avg_food_cost), style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = String.format(Locale.US, "%.1f%%", state.matrixAnalysis.averageFoodCostPercent),
                        style = TabularCostStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Column {
                    Text(stringResource(R.string.kpi_weekly_gross_profit), style = MaterialTheme.typography.bodySmall)
                    val profitFormatted = CsvAndReportCodec.formatMoneyValue(
                        state.matrixAnalysis.totalWeeklyProfitCents,
                    )
                    Text(
                        text = "$symbol$profitFormatted",
                        style = TabularCostStyle,
                    )
                }
                Column {
                    Text(stringResource(R.string.kpi_dishes_count), style = MaterialTheme.typography.bodySmall)
                    Text(text = state.matrixAnalysis.summaries.size.toString(), style = TabularCostStyle)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onAddDish, modifier = Modifier.heightIn(min = 48.dp).testTag("btn_add_dish")) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(" ${stringResource(R.string.action_add_dish)}")
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_csv"),
                ) {
                    Text(stringResource(R.string.action_csv_short))
                }
                OutlinedButton(
                    onClick = onExportPdf,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_pdf"),
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    val pdfLabel = if (state.entitlement.isPro) {
                        stringResource(R.string.action_pdf_short)
                    } else {
                        stringResource(R.string.action_pdf_pro_short)
                    }
                    Text(" $pdfLabel")
                }
            }
        }
    }
}

@Composable
private fun DishTicketCard(
    summary: DishCostSummary,
    currencySymbol: String,
    onClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("card_dish_${summary.dish.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(summary.dish.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${summary.dish.menuCategory} · ${summary.dish.weeklyUnitsSold}/wk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                QuadrantBadge(quadrant = summary.quadrant)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Cost $currencySymbol${CsvAndReportCodec.formatMoneyValue(summary.totalPlateCostCents)}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = "Price $currencySymbol${CsvAndReportCodec.formatMoneyValue(summary.dish.menuPriceCents)}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = String.format(Locale.US, "%.1f%% FC", summary.actualFoodCostPercent),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (summary.actualFoodCostPercent <= summary.dish.targetFoodCostPercent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                )
            }
        }
    }
}

@Composable
private fun EmptyDishesCard(onAddDish: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.empty_dishes_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.empty_dishes_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onAddDish, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.action_add_dish))
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun NewDishDialog(
    ingredients: List<VendorIngredient>,
    subRecipes: List<SubRecipe>,
    defaultTargetFoodCost: Double,
    defaultQFactor: Double,
    onDismiss: () -> Unit,
    onSave: (MenuDish) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Mains") }
    var priceText by rememberSaveable { mutableStateOf("24.00") }
    var weeklySoldText by rememberSaveable { mutableStateOf("55") }
    var qtyText by rememberSaveable { mutableStateOf("180") }
    val defaultIng = ingredients.firstOrNull()
    val defaultSub = subRecipes.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.shortcut_new_dish_long)) },
        text = {
            NewDishFields(
                name = name,
                onNameChange = { name = it },
                category = category,
                onCategoryChange = { category = it },
                priceText = priceText,
                onPriceChange = { priceText = it },
                weeklySoldText = weeklySoldText,
                onWeeklySoldChange = { weeklySoldText = it },
                defaultIngName = defaultIng?.name,
                qtyText = qtyText,
                onQtyChange = { qtyText = it },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val dish = buildNewDish(
                        draft = NewDishDraft(name, category, priceText, weeklySoldText, qtyText),
                        defaultIng = defaultIng,
                        defaultSub = defaultSub,
                        defaultTargetFoodCost = defaultTargetFoodCost,
                        defaultQFactor = defaultQFactor,
                    )
                    onSave(dish)
                },
                modifier = Modifier.testTag("btn_confirm_new_dish"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun NewDishFields(
    name: String,
    onNameChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    priceText: String,
    onPriceChange: (String) -> Unit,
    weeklySoldText: String,
    onWeeklySoldChange: (String) -> Unit,
    defaultIngName: String?,
    qtyText: String,
    onQtyChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.field_dish_name)) },
            singleLine = true,
            modifier = Modifier.testTag("input_new_dish_name"),
        )
        OutlinedTextField(
            value = category,
            onValueChange = onCategoryChange,
            label = { Text(stringResource(R.string.field_category)) },
            singleLine = true,
        )
        OutlinedTextField(
            value = priceText,
            onValueChange = onPriceChange,
            label = { Text(stringResource(R.string.field_menu_price)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.testTag("input_new_dish_price"),
        )
        OutlinedTextField(
            value = weeklySoldText,
            onValueChange = onWeeklySoldChange,
            label = { Text(stringResource(R.string.field_weekly_units_sold)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
        if (defaultIngName != null) {
            OutlinedTextField(
                value = qtyText,
                onValueChange = onQtyChange,
                label = { Text("$defaultIngName portion (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
        }
    }
}

private data class NewDishDraft(
    val name: String,
    val category: String,
    val priceText: String,
    val weeklySoldText: String,
    val qtyText: String,
)

private fun buildNewDish(
    draft: NewDishDraft,
    defaultIng: VendorIngredient?,
    defaultSub: SubRecipe?,
    defaultTargetFoodCost: Double,
    defaultQFactor: Double,
): MenuDish {
    val priceCents = ((draft.priceText.toDoubleOrNull() ?: 20.0) * 100.0).roundToLong().coerceAtLeast(100L)
    val sold = (draft.weeklySoldText.toIntOrNull() ?: 40).coerceAtLeast(1)
    val qty = (draft.qtyText.toDoubleOrNull() ?: 150.0).coerceAtLeast(1.0)
    val comps = buildList {
        if (defaultIng != null) {
            add(
                RecipeComponent(
                    id = "rc_${UUID.randomUUID().toString().take(6)}",
                    targetType = ComponentTargetType.INGREDIENT,
                    targetId = defaultIng.id,
                    quantity = qty,
                    unit = PurchaseUnit.G,
                ),
            )
        }
        if (defaultSub != null) {
            add(
                RecipeComponent(
                    id = "rc_${UUID.randomUUID().toString().take(6)}",
                    targetType = ComponentTargetType.SUB_RECIPE,
                    targetId = defaultSub.id,
                    quantity = 1.0,
                    unit = defaultSub.yieldUnit,
                ),
            )
        }
    }
    return MenuDish(
        id = "dish_${UUID.randomUUID().toString().take(8)}",
        name = draft.name.trim().ifBlank { "Chef Special" },
        menuCategory = draft.category.trim().ifBlank { "Mains" },
        menuPriceCents = priceCents,
        targetFoodCostPercent = defaultTargetFoodCost,
        weeklyUnitsSold = sold,
        qFactorPercent = defaultQFactor,
        components = comps,
    )
}
