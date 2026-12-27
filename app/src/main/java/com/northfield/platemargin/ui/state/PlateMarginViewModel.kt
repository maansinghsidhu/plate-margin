package com.northfield.platemargin.ui.state

import android.app.Activity
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.northfield.platemargin.data.ai.InvoiceParserRepository
import com.northfield.platemargin.data.ai.ParsedInvoiceResult
import com.northfield.platemargin.data.billing.EntitlementRepository
import com.northfield.platemargin.data.billing.EntitlementState
import com.northfield.platemargin.data.preferences.KitchenPreferences
import com.northfield.platemargin.data.preferences.PreferencesRepository
import com.northfield.platemargin.data.repository.KitchenRepository
import com.northfield.platemargin.data.sync.CloudSyncRepository
import com.northfield.platemargin.data.sync.CloudSyncState
import com.northfield.platemargin.domain.codec.CsvAndReportCodec
import com.northfield.platemargin.domain.engine.CostingEngine
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.MenuDish
import com.northfield.platemargin.domain.model.MenuMatrixAnalysis
import com.northfield.platemargin.domain.model.PriceHistoryEntry
import com.northfield.platemargin.domain.model.QuadrantClass
import com.northfield.platemargin.domain.model.SubRecipe
import com.northfield.platemargin.domain.model.VendorIngredient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KitchenDestination {
    COST_TREE,
    MATRIX,
    PANTRY,
    STUDIO,
}

data class PlateMarginUiState(
    val isLoading: Boolean = true,
    val activeDestination: KitchenDestination = KitchenDestination.COST_TREE,
    val selectedDishId: String? = null,
    val selectedMatrixDishId: String? = null,
    val selectedCategoryFilter: String = "All",
    val searchQuery: String = "",
    val matrixAnalysis: MenuMatrixAnalysis = MenuMatrixAnalysis(
        summaries = emptyList(),
        popularityThresholdPercent = 0.0,
        contributionThresholdCents = 0L,
        averageFoodCostPercent = 0.0,
        totalWeeklyRevenueCents = 0L,
        totalWeeklyProfitCents = 0L,
    ),
    val subRecipes: List<SubRecipe> = emptyList(),
    val ingredients: List<VendorIngredient> = emptyList(),
    val priceHistory: List<PriceHistoryEntry> = emptyList(),
    val preferences: KitchenPreferences = KitchenPreferences(),
    val entitlement: EntitlementState = EntitlementState(),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val parsedInvoice: ParsedInvoiceResult? = null,
    val isParsingInvoice: Boolean = false,
    val showPaywall: Boolean = false,
    val showNewDishDialog: Boolean = false,
    val showCsvImportSheet: Boolean = false,
    val showInvoiceParserSheet: Boolean = false,
    val pendingSharedCsvText: String = "",
    val snackbarMessage: String? = null,
) {
    val selectedDishSummary: DishCostSummary?
        get() = matrixAnalysis.summaries.firstOrNull { it.dish.id == selectedDishId }

    val selectedMatrixSummary: DishCostSummary?
        get() = matrixAnalysis.summaries.firstOrNull { it.dish.id == selectedMatrixDishId }
            ?: matrixAnalysis.summaries.firstOrNull()

    val filteredSummaries: List<DishCostSummary>
        get() = matrixAnalysis.summaries.filter { summary ->
            val matchesCategory = selectedCategoryFilter == "All" ||
                summary.dish.menuCategory.equals(selectedCategoryFilter, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                summary.dish.name.contains(searchQuery, ignoreCase = true) ||
                summary.dish.menuCategory.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }

    val quadrantCounts: Map<QuadrantClass, Int>
        get() = QuadrantClass.entries.associateWith { q ->
            matrixAnalysis.summaries.count { it.quadrant == q }
        }
}

private data class LocalUiFlags(
    val activeDestination: KitchenDestination = KitchenDestination.COST_TREE,
    val selectedDishId: String? = null,
    val selectedMatrixDishId: String? = null,
    val selectedCategoryFilter: String = "All",
    val searchQuery: String = "",
    val parsedInvoice: ParsedInvoiceResult? = null,
    val isParsingInvoice: Boolean = false,
    val showPaywall: Boolean = false,
    val showNewDishDialog: Boolean = false,
    val showCsvImportSheet: Boolean = false,
    val showInvoiceParserSheet: Boolean = false,
    val pendingSharedCsvText: String = "",
    val snackbarMessage: String? = null,
    val seeded: Boolean = false,
)

class PlateMarginViewModel(
    private val kitchenRepository: KitchenRepository,
    private val preferencesRepository: PreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val invoiceParserRepository: InvoiceParserRepository,
    private val cloudSyncRepository: CloudSyncRepository,
) : ViewModel() {

    private val localFlags = MutableStateFlow(LocalUiFlags())

    private val kitchenFlows = combine(
        kitchenRepository.dishesFlow,
        kitchenRepository.subRecipesFlow,
        kitchenRepository.ingredientsFlow,
        kitchenRepository.priceHistoryFlow,
    ) { dishes, subs, ings, history ->
        KitchenSnapshot(dishes, subs, ings, history)
    }

    private val serviceFlows = combine(
        preferencesRepository.preferencesFlow,
        entitlementRepository.state,
        cloudSyncRepository.state,
    ) { prefs, entitlement, sync ->
        ServiceSnapshot(prefs, entitlement, sync)
    }

    val uiState: StateFlow<PlateMarginUiState> = combine(
        kitchenFlows,
        serviceFlows,
        localFlags,
    ) { kitchen, services, flags ->
        val analysis = CostingEngine.analyzeMenu(
            dishes = kitchen.dishes,
            subRecipes = kitchen.subRecipes,
            ingredients = kitchen.ingredients,
        )
        PlateMarginUiState(
            isLoading = !flags.seeded && kitchen.dishes.isEmpty() && kitchen.ingredients.isEmpty(),
            activeDestination = flags.activeDestination,
            selectedDishId = flags.selectedDishId,
            selectedMatrixDishId = flags.selectedMatrixDishId ?: analysis.summaries.firstOrNull()?.dish?.id,
            selectedCategoryFilter = flags.selectedCategoryFilter,
            searchQuery = flags.searchQuery,
            matrixAnalysis = analysis,
            subRecipes = kitchen.subRecipes,
            ingredients = kitchen.ingredients,
            priceHistory = kitchen.priceHistory,
            preferences = services.prefs,
            entitlement = services.entitlement,
            cloudSync = services.sync,
            parsedInvoice = flags.parsedInvoice,
            isParsingInvoice = flags.isParsingInvoice,
            showPaywall = flags.showPaywall,
            showNewDishDialog = flags.showNewDishDialog,
            showCsvImportSheet = flags.showCsvImportSheet,
            showInvoiceParserSheet = flags.showInvoiceParserSheet,
            pendingSharedCsvText = flags.pendingSharedCsvText,
            snackbarMessage = flags.snackbarMessage ?: services.entitlement.statusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlateMarginUiState(),
    )

    init {
        viewModelScope.launch {
            kitchenRepository.ensureSeededIfFirstLaunch()
            localFlags.update { it.copy(seeded = true) }
        }
        entitlementRepository.startBillingConnection()
        cloudSyncRepository.refreshAuthState()
    }

    fun onResume() {
        entitlementRepository.refreshPurchases()
        cloudSyncRepository.refreshAuthState()
    }

    fun navigateTo(destination: KitchenDestination) {
        localFlags.update { it.copy(activeDestination = destination, selectedDishId = null) }
    }

    fun openDishTree(dishId: String) {
        localFlags.update {
            it.copy(
                activeDestination = KitchenDestination.COST_TREE,
                selectedDishId = dishId,
            )
        }
    }

    fun closeDishTree() {
        localFlags.update { it.copy(selectedDishId = null) }
    }

    fun selectMatrixDish(dishId: String) {
        localFlags.update { it.copy(selectedMatrixDishId = dishId) }
    }

    fun setCategoryFilter(category: String) {
        localFlags.update { it.copy(selectedCategoryFilter = category) }
    }

    fun setSearchQuery(query: String) {
        localFlags.update { it.copy(searchQuery = query) }
    }

    fun setShowPaywall(show: Boolean) {
        localFlags.update { it.copy(showPaywall = show) }
    }

    fun setShowNewDishDialog(show: Boolean) {
        localFlags.update { it.copy(showNewDishDialog = show) }
    }

    fun setShowCsvImportSheet(show: Boolean, prefillText: String = "") {
        localFlags.update {
            it.copy(
                showCsvImportSheet = show,
                pendingSharedCsvText = if (prefillText.isNotEmpty()) prefillText else it.pendingSharedCsvText,
            )
        }
    }

    fun setShowInvoiceParserSheet(show: Boolean) {
        localFlags.update { it.copy(showInvoiceParserSheet = show) }
    }

    fun handleIncomingShareCsv(csvText: String) {
        localFlags.update {
            it.copy(
                activeDestination = KitchenDestination.PANTRY,
                showCsvImportSheet = true,
                pendingSharedCsvText = csvText,
            )
        }
    }

    fun handleIncomingInvoiceImage(bitmap: Bitmap) {
        localFlags.update {
            it.copy(
                activeDestination = KitchenDestination.PANTRY,
                showInvoiceParserSheet = true,
            )
        }
        parseInvoiceBitmap(bitmap)
    }

    fun saveDish(dish: MenuDish) {
        viewModelScope.launch {
            kitchenRepository.saveDish(dish)
            localFlags.update {
                it.copy(
                    showNewDishDialog = false,
                    snackbarMessage = "Saved ${dish.name}",
                )
            }
        }
    }

    fun deleteDish(dishId: String) {
        viewModelScope.launch {
            kitchenRepository.deleteDish(dishId)
            localFlags.update {
                it.copy(
                    selectedDishId = if (it.selectedDishId == dishId) null else it.selectedDishId,
                    snackbarMessage = "Dish removed from menu.",
                )
            }
        }
    }

    fun saveIngredient(ingredient: VendorIngredient) {
        viewModelScope.launch {
            kitchenRepository.saveIngredient(ingredient)
            localFlags.update { it.copy(snackbarMessage = "Updated ${ingredient.name}") }
        }
    }

    fun deleteIngredient(ingredientId: String) {
        viewModelScope.launch {
            kitchenRepository.deleteIngredient(ingredientId)
            localFlags.update { it.copy(snackbarMessage = "Ingredient deleted.") }
        }
    }

    fun saveSubRecipe(subRecipe: SubRecipe) {
        viewModelScope.launch {
            kitchenRepository.saveSubRecipe(subRecipe)
            localFlags.update { it.copy(snackbarMessage = "Saved ${subRecipe.name}") }
        }
    }

    fun deleteSubRecipe(subRecipeId: String) {
        viewModelScope.launch {
            kitchenRepository.deleteSubRecipe(subRecipeId)
            localFlags.update { it.copy(snackbarMessage = "Sub-recipe deleted.") }
        }
    }

    fun importVendorCsv(rawCsv: String) {
        viewModelScope.launch {
            val parsed = CsvAndReportCodec.parseVendorCsv(rawCsv)
            parsed.onSuccess { rows ->
                val count = kitchenRepository.applyCsvVendorImport(rows)
                localFlags.update {
                    it.copy(
                        showCsvImportSheet = false,
                        pendingSharedCsvText = "",
                        snackbarMessage = "Updated $count vendor ingredient prices.",
                    )
                }
            }.onFailure { err ->
                localFlags.update {
                    it.copy(snackbarMessage = err.message ?: "Could not parse CSV.")
                }
            }
        }
    }

    fun parseInvoiceText(rawText: String) {
        viewModelScope.launch {
            localFlags.update { it.copy(isParsingInvoice = true) }
            val result = invoiceParserRepository.parseInvoiceTextOrSample(
                rawInvoiceText = rawText,
                existingIngredients = uiState.value.ingredients,
            )
            localFlags.update {
                it.copy(
                    isParsingInvoice = false,
                    parsedInvoice = result,
                )
            }
        }
    }

    fun parseInvoiceBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            localFlags.update { it.copy(isParsingInvoice = true) }
            val result = invoiceParserRepository.parseInvoiceBitmap(
                bitmap = bitmap,
                existingIngredients = uiState.value.ingredients,
            )
            localFlags.update {
                it.copy(
                    isParsingInvoice = false,
                    parsedInvoice = result,
                )
            }
        }
    }

    fun applyParsedInvoice() {
        val parsed = uiState.value.parsedInvoice ?: return
        viewModelScope.launch {
            val count = kitchenRepository.applyInvoiceLines(
                lines = parsed.lines,
                sourceLabel = if (parsed.isOfflineFallback) "Invoice Parser (Preview)" else "Gemini 2.5 Flash OCR",
            )
            localFlags.update {
                it.copy(
                    parsedInvoice = null,
                    showInvoiceParserSheet = false,
                    snackbarMessage = "Applied $count invoice price updates across recipes.",
                )
            }
        }
    }

    fun purchaseProPlan(activity: Activity, productId: String) {
        entitlementRepository.launchPurchase(activity, productId)
    }

    fun restorePurchases() {
        entitlementRepository.restorePurchases()
    }

    fun setProPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setProPreviewEnabled(enabled)
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { preferencesRepository.setCurrencySymbol(symbol) }
    }

    fun setKitchenName(name: String) {
        viewModelScope.launch { preferencesRepository.setKitchenName(name) }
    }

    fun setDefaultTargets(foodCostPct: Double, qFactorPct: Double) {
        viewModelScope.launch { preferencesRepository.setDefaultTargets(foodCostPct, qFactorPct) }
    }

    fun resetSampleCatalog() {
        viewModelScope.launch {
            kitchenRepository.resetToSampleCatalog()
            localFlags.update { it.copy(selectedDishId = null, snackbarMessage = "Restored Bistro sample catalog.") }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            val res = cloudSyncRepository.signInWithGoogle(activity)
            res.onFailure { err ->
                localFlags.update { it.copy(snackbarMessage = err.message ?: "Sign-in unavailable.") }
            }
        }
    }

    fun signOut() {
        cloudSyncRepository.signOut()
    }

    fun syncNow() {
        if (!uiState.value.entitlement.isPro) {
            setShowPaywall(true)
            return
        }
        viewModelScope.launch {
            val current = uiState.value
            val dishes = current.matrixAnalysis.summaries.map { it.dish }
            val result = cloudSyncRepository.syncToCloud(
                dishes = dishes,
                subRecipes = current.subRecipes,
                ingredients = current.ingredients,
                prefs = current.preferences,
            )
            result.onFailure { err ->
                localFlags.update { it.copy(snackbarMessage = err.message ?: "Cloud sync offline.") }
            }
        }
    }

    fun postMessage(message: String) {
        localFlags.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        entitlementRepository.clearStatusMessage()
        localFlags.update { it.copy(snackbarMessage = null) }
    }

    private data class KitchenSnapshot(
        val dishes: List<MenuDish>,
        val subRecipes: List<SubRecipe>,
        val ingredients: List<VendorIngredient>,
        val priceHistory: List<PriceHistoryEntry>,
    )

    private data class ServiceSnapshot(
        val prefs: KitchenPreferences,
        val entitlement: EntitlementState,
        val sync: CloudSyncState,
    )

    class Factory(
        private val kitchenRepository: KitchenRepository,
        private val preferencesRepository: PreferencesRepository,
        private val entitlementRepository: EntitlementRepository,
        private val invoiceParserRepository: InvoiceParserRepository,
        private val cloudSyncRepository: CloudSyncRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlateMarginViewModel(
                kitchenRepository = kitchenRepository,
                preferencesRepository = preferencesRepository,
                entitlementRepository = entitlementRepository,
                invoiceParserRepository = invoiceParserRepository,
                cloudSyncRepository = cloudSyncRepository,
            ) as T
        }
    }
}
