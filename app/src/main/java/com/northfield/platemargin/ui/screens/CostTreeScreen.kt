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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.northfield.platemargin.ui.state.PlateMarginUiState
import com.northfield.platemargin.ui.state.PlateMarginViewModel
import com.northfield.platemargin.ui.theme.TabularCostStyle
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

@Composable
fun CostTreeScreen(
    state: PlateMarginUiState,
    viewModel: PlateMarginViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val selectedSummary = state.selectedDishSummary

    if (selectedSummary != null) {
        DishDrillDownView(
            summary = selectedSummary,
            currencySymbol = state.preferences.currencySymbol,
            onBack = { viewModel.closeDishTree() },
            onUpdateTargetFoodCost = { nextTarget ->
                viewModel.saveDish(selectedSummary.dish.copy(targetFoodCostPercent = nextTarget))
            },
            onApplySuggestedPrice = { suggestedCents ->
                viewModel.saveDish(selectedSummary.dish.copy(menuPriceCents = suggestedCents))
                viewModel.postMessage("Updated menu price for ${selectedSummary.dish.name}")
            },
            onShareTicket = {
                ExportHelper.sharePrepTicket(context, selectedSummary, state.preferences.currencySymbol)
                    .onFailure { viewModel.postMessage("Unable to open share sheet.") }
            },
            onDeleteDish = { viewModel.deleteDish(selectedSummary.dish.id) },
            modifier = modifier,
        )
    } else {
        DishTicketListView(
            state = state,
            onSelectDish = { viewModel.openDishTree(it) },
            onFilterCategory = { viewModel.setCategoryFilter(it) },
            onSearchChange = { viewModel.setSearchQuery(it) },
            onOpenNewDish = { viewModel.setShowNewDishDialog(true) },
            onExportCsv = {
                val csv = CsvAndReportCodec.exportMatrixCsv(
                    analysis = state.matrixAnalysis,
                    currencySymbol = state.preferences.currencySymbol,
                )
                ExportHelper.shareTextFile(
                    context = context,
                    fileName = "platemargin-menu-costs.csv",
                    mimeType = "text/csv",
                    content = csv,
                    chooserTitle = "Export Menu Cost CSV",
                ).onFailure { viewModel.postMessage("Export failed.") }
            },
            onExportPdf = {
                if (state.entitlement.isPro) {
                    ExportHelper.shareBrandedPdfReport(
                        context = context,
                        analysis = state.matrixAnalysis,
                        currencySymbol = state.preferences.currencySymbol,
                        kitchenName = state.preferences.kitchenName,
                    ).onSuccess {
                        viewModel.postMessage("Generated branded PDF menu report.")
                    }.onFailure {
                        viewModel.postMessage("PDF generation failed.")
                    }
                } else {
                    viewModel.setShowPaywall(true)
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
            onDismiss = { viewModel.setShowNewDishDialog(false) },
            onSave = { viewModel.saveDish(it) },
        )
    }
}

@Composable
private fun DishDrillDownView(
    summary: DishCostSummary,
    currencySymbol: String,
    onBack: () -> Unit,
    onUpdateTargetFoodCost: (Double) -> Unit,
    onApplySuggestedPrice: (Long) -> Unit,
    onShareTicket: () -> Unit,
    onDeleteDish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("btn_back_cost_tree"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
                Text(
                    text = "Dish Cost Ticket",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        item {
            DishCostTreeDetailCard(
                summary = summary,
                currencySymbol = currencySymbol,
                onUpdateTargetFoodCost = onUpdateTargetFoodCost,
                onApplySuggestedPrice = onApplySuggestedPrice,
                onShareTicket = onShareTicket,
                onDeleteDish = onDeleteDish,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DishTicketListView(
    state: PlateMarginUiState,
    onSelectDish: (String) -> Unit,
    onFilterCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenNewDish: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = remember(state.matrixAnalysis.summaries) {
        listOf("All") + state.matrixAnalysis.summaries.map { it.dish.menuCategory }.distinct().sorted()
    }
    val symbol = state.preferences.currencySymbol

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BistroKpiHeaderCard(
                kitchenName = state.preferences.kitchenName,
                avgFoodCostPct = state.matrixAnalysis.averageFoodCostPercent,
                weeklyProfitCents = state.matrixAnalysis.totalWeeklyProfitCents,
                dishCount = state.matrixAnalysis.summaries.size,
                currencySymbol = symbol,
                isPro = state.entitlement.isPro,
                onAddDish = onOpenNewDish,
                onExportCsv = onExportCsv,
                onExportPdf = onExportPdf,
            )
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                label = { Text("Search dishes or categories") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_search_dishes"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategoryFilter == cat,
                        onClick = { onFilterCategory(cat) },
                        label = { Text(cat) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        if (state.filteredSummaries.isEmpty()) {
            item {
                EmptyDishesCard(onAddDish = onOpenNewDish)
            }
        } else {
            items(state.filteredSummaries, key = { it.dish.id }) { summary ->
                DishTicketCard(
                    summary = summary,
                    currencySymbol = symbol,
                    onClick = { onSelectDish(summary.dish.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BistroKpiHeaderCard(
    kitchenName: String,
    avgFoodCostPct: Double,
    weeklyProfitCents: Long,
    dishCount: Int,
    currencySymbol: String,
    isPro: Boolean,
    onAddDish: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = kitchenName,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column {
                    Text("Avg Food Cost", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = String.format(Locale.US, "%.1f%%", avgFoodCostPct),
                        style = TabularCostStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Column {
                    Text("Weekly Gross Profit", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "$currencySymbol${CsvAndReportCodec.formatMoneyValue(weeklyProfitCents)}",
                        style = TabularCostStyle,
                    )
                }
                Column {
                    Text("Dishes", style = MaterialTheme.typography.bodySmall)
                    Text(text = dishCount.toString(), style = TabularCostStyle)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onAddDish,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_add_dish"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(" Add Dish")
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_export_csv"),
                ) {
                    Text("CSV")
                }
                OutlinedButton(
                    onClick = onExportPdf,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_export_pdf"),
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Text(if (isPro) " PDF" else " PDF (Pro)")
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
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.dish.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "${summary.dish.menuCategory} · ${summary.dish.weeklyUnitsSold}/wk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                QuadrantBadge(quadrant = summary.quadrant)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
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
        Text(
            text = stringResource(R.string.empty_dishes_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.empty_dishes_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onAddDish,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.action_add_dish))
        }
    }
}

@Composable
private fun NewDishDialog(
    ingredients: List<VendorIngredient>,
    subRecipes: List<SubRecipe>,
    defaultTargetFoodCost: Double,
    defaultQFactor: Double,
    onDismiss: () -> Unit,
    onSave: (MenuDish) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Mains") }
    var priceText by remember { mutableStateOf("24.00") }
    var weeklySoldText by remember { mutableStateOf("55") }
    var qtyText by remember { mutableStateOf("180") }
    val defaultIng = ingredients.firstOrNull()
    val defaultSub = subRecipes.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Dish Cost Ticket") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dish name") },
                    singleLine = true,
                    modifier = Modifier.testTag("input_new_dish_name"),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Menu price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.testTag("input_new_dish_price"),
                )
                OutlinedTextField(
                    value = weeklySoldText,
                    onValueChange = { weeklySoldText = it },
                    label = { Text("Weekly units sold") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                if (defaultIng != null) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("${defaultIng.name} portion (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val priceCents = ((priceText.toDoubleOrNull() ?: 20.0) * 100.0).roundToLong().coerceAtLeast(100L)
                    val sold = (weeklySoldText.toIntOrNull() ?: 40).coerceAtLeast(1)
                    val qty = (qtyText.toDoubleOrNull() ?: 150.0).coerceAtLeast(1.0)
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
                    onSave(
                        MenuDish(
                            id = "dish_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim().ifBlank { "Chef Special" },
                            menuCategory = category.trim().ifBlank { "Mains" },
                            menuPriceCents = priceCents,
                            targetFoodCostPercent = defaultTargetFoodCost,
                            weeklyUnitsSold = sold,
                            qFactorPercent = defaultQFactor,
                            components = comps,
                        ),
                    )
                },
                modifier = Modifier.testTag("btn_confirm_new_dish"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
