package com.northfield.platemargin.ui.state

import android.app.Activity
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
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

sealed interface KitchenAction {
    data class Navigate(val destination: KitchenDestination) : KitchenAction
    data class OpenDishTree(val dishId: String) : KitchenAction
    data object CloseDishTree : KitchenAction
    data class SelectMatrixDish(val dishId: String) : KitchenAction
    data class FilterCategory(val category: String) : KitchenAction
    data class SearchQuery(val query: String) : KitchenAction
    data class ShowPaywall(val show: Boolean) : KitchenAction
    data class ShowNewDishDialog(val show: Boolean) : KitchenAction
    data class ShowCsvImport(val show: Boolean, val prefillText: String = "") : KitchenAction
    data class ShowInvoiceParser(val show: Boolean) : KitchenAction
    data class HandleSharedCsv(val csvText: String) : KitchenAction
    data class HandleSharedInvoiceImage(val bitmap: Bitmap) : KitchenAction
    data class SaveDish(val dish: MenuDish) : KitchenAction
    data class DeleteDish(val dishId: String) : KitchenAction
    data class SaveIngredient(val ingredient: VendorIngredient) : KitchenAction
    data class DeleteIngredient(val ingredientId: String) : KitchenAction
    data class SaveSubRecipe(val subRecipe: SubRecipe) : KitchenAction
    data class DeleteSubRecipe(val subRecipeId: String) : KitchenAction
    data class ImportVendorCsv(val rawCsv: String) : KitchenAction
    data class ParseInvoiceText(val rawText: String) : KitchenAction
    data class ParseInvoiceBitmap(val bitmap: Bitmap) : KitchenAction
    data object ApplyParsedInvoice : KitchenAction
    data class PurchaseProPlan(val activity: Activity, val productId: String) : KitchenAction
    data object RestorePurchases : KitchenAction
    data class SetProPreview(val enabled: Boolean) : KitchenAction
    data class SetDynamicColor(val enabled: Boolean) : KitchenAction
    data class SetCurrencySymbol(val symbol: String) : KitchenAction
    data class SetKitchenName(val name: String) : KitchenAction
    data object ResetSampleCatalog : KitchenAction
    data class SignInGoogle(val activity: Activity) : KitchenAction
    data object SignOut : KitchenAction
    data object SyncNow : KitchenAction
    data class PostMessage(val message: String) : KitchenAction
    data object ClearMessage : KitchenAction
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
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val localFlags = MutableStateFlow(restoreLocalFlags(savedStateHandle))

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
            localFlags.collect { flags ->
                savedStateHandle[KEY_DEST] = flags.activeDestination.name
                savedStateHandle[KEY_DISH_ID] = flags.selectedDishId
                savedStateHandle[KEY_MATRIX_DISH_ID] = flags.selectedMatrixDishId
                savedStateHandle[KEY_CATEGORY] = flags.selectedCategoryFilter
                savedStateHandle[KEY_QUERY] = flags.searchQuery
            }
        }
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

    fun onAction(action: KitchenAction) {
        when (action) {
            is KitchenAction.Navigate,
            is KitchenAction.OpenDishTree,
            KitchenAction.CloseDishTree,
            is KitchenAction.SelectMatrixDish,
            is KitchenAction.FilterCategory,
            is KitchenAction.SearchQuery,
            -> ViewModelActionDelegate.handleNavAction(localFlags, action)
            is KitchenAction.ShowPaywall,
            is KitchenAction.ShowNewDishDialog,
            is KitchenAction.ShowCsvImport,
            is KitchenAction.ShowInvoiceParser,
            is KitchenAction.HandleSharedCsv,
            is KitchenAction.PostMessage,
            KitchenAction.ClearMessage,
            -> ViewModelActionDelegate.handleUiSheetAction(localFlags, entitlementRepository, action)
            is KitchenAction.HandleSharedInvoiceImage -> {
                localFlags.update {
                    it.copy(activeDestination = KitchenDestination.PANTRY, showInvoiceParserSheet = true)
                }
                viewModelScope.launch { runInvoiceBitmapParse(action.bitmap) }
            }
            is KitchenAction.PurchaseProPlan ->
                entitlementRepository.launchPurchase(action.activity, action.productId)
            KitchenAction.RestorePurchases -> entitlementRepository.restorePurchases()
            KitchenAction.SignOut -> cloudSyncRepository.signOut()
            else -> viewModelScope.launch { dispatchAsyncAction(action) }
        }
    }

    private suspend fun dispatchAsyncAction(action: KitchenAction) {
        when (action) {
            is KitchenAction.SaveDish,
            is KitchenAction.DeleteDish,
            is KitchenAction.SaveIngredient,
            is KitchenAction.DeleteIngredient,
            is KitchenAction.SaveSubRecipe,
            is KitchenAction.DeleteSubRecipe,
            -> ViewModelActionDelegate.handleCatalogCrud(kitchenRepository, localFlags, action)
            is KitchenAction.SetProPreview,
            is KitchenAction.SetDynamicColor,
            is KitchenAction.SetCurrencySymbol,
            is KitchenAction.SetKitchenName,
            KitchenAction.ResetSampleCatalog,
            -> ViewModelActionDelegate.handlePreferenceAction(
                preferencesRepository,
                entitlementRepository,
                kitchenRepository,
                localFlags,
                action,
            )
            is KitchenAction.ImportVendorCsv -> applyCsvImport(action.rawCsv)
            is KitchenAction.ParseInvoiceText -> runInvoiceTextParse(action.rawText)
            is KitchenAction.ParseInvoiceBitmap -> runInvoiceBitmapParse(action.bitmap)
            KitchenAction.ApplyParsedInvoice -> applyParsedInvoice()
            is KitchenAction.SignInGoogle -> {
                cloudSyncRepository.signInWithGoogle(action.activity).onFailure { err ->
                    localFlags.update { it.copy(snackbarMessage = err.message ?: "Sign-in unavailable.") }
                }
            }
            KitchenAction.SyncNow -> syncCatalogToCloud()
            else -> Unit
        }
    }

    private suspend fun applyCsvImport(rawCsv: String) {
        CsvAndReportCodec.parseVendorCsv(rawCsv).onSuccess { rows ->
            val count = kitchenRepository.applyCsvVendorImport(rows)
            localFlags.update {
                it.copy(
                    showCsvImportSheet = false,
                    pendingSharedCsvText = "",
                    snackbarMessage = "Updated $count vendor ingredient prices.",
                )
            }
        }.onFailure { err ->
            localFlags.update { it.copy(snackbarMessage = err.message ?: "Could not parse CSV.") }
        }
    }

    private suspend fun runInvoiceTextParse(rawText: String) {
        localFlags.update { it.copy(isParsingInvoice = true) }
        val result = invoiceParserRepository.parseInvoiceTextOrSample(rawText, uiState.value.ingredients)
        localFlags.update { it.copy(isParsingInvoice = false, parsedInvoice = result) }
    }

    private fun runInvoiceBitmapParse(bitmap: Bitmap) {
        viewModelScope.launch {
            localFlags.update { it.copy(isParsingInvoice = true) }
            val result = invoiceParserRepository.parseInvoiceBitmap(bitmap, uiState.value.ingredients)
            localFlags.update { it.copy(isParsingInvoice = false, parsedInvoice = result) }
        }
    }

    private suspend fun applyParsedInvoice() {
        val parsed = uiState.value.parsedInvoice ?: return
        val label = if (parsed.isOfflineFallback) "Invoice Parser (Preview)" else "Gemini 2.5 Flash OCR"
        val count = kitchenRepository.applyInvoiceLines(parsed.lines, label)
        localFlags.update {
            it.copy(
                parsedInvoice = null,
                showInvoiceParserSheet = false,
                snackbarMessage = "Applied $count invoice price updates across recipes.",
            )
        }
    }

    private suspend fun syncCatalogToCloud() {
        if (!uiState.value.entitlement.isPro) {
            localFlags.update { it.copy(showPaywall = true) }
            return
        }
        val current = uiState.value
        cloudSyncRepository.syncToCloud(
            dishes = current.matrixAnalysis.summaries.map { it.dish },
            subRecipes = current.subRecipes,
            ingredients = current.ingredients,
            prefs = current.preferences,
        ).onFailure { err ->
            localFlags.update { it.copy(snackbarMessage = err.message ?: "Cloud sync offline.") }
        }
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
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras,
        ): T {
            return PlateMarginViewModel(
                kitchenRepository = kitchenRepository,
                preferencesRepository = preferencesRepository,
                entitlementRepository = entitlementRepository,
                invoiceParserRepository = invoiceParserRepository,
                cloudSyncRepository = cloudSyncRepository,
                savedStateHandle = extras.createSavedStateHandle(),
            ) as T
        }
    }

    companion object {
        private const val KEY_DEST = "dest"
        private const val KEY_DISH_ID = "dish_id"
        private const val KEY_MATRIX_DISH_ID = "matrix_dish_id"
        private const val KEY_CATEGORY = "category"
        private const val KEY_QUERY = "query"

        private fun restoreLocalFlags(handle: SavedStateHandle): LocalUiFlags {
            val destName = handle.get<String>(KEY_DEST)
            val dest = KitchenDestination.entries.firstOrNull { it.name == destName }
                ?: KitchenDestination.COST_TREE
            return LocalUiFlags(
                activeDestination = dest,
                selectedDishId = handle.get<String>(KEY_DISH_ID),
                selectedMatrixDishId = handle.get<String>(KEY_MATRIX_DISH_ID),
                selectedCategoryFilter = handle.get<String>(KEY_CATEGORY) ?: "All",
                searchQuery = handle.get<String>(KEY_QUERY).orEmpty(),
            )
        }
    }
}

private object ViewModelActionDelegate {
    fun handleNavAction(
        localFlags: MutableStateFlow<LocalUiFlags>,
        action: KitchenAction,
    ) {
        when (action) {
            is KitchenAction.Navigate ->
                localFlags.update { it.copy(activeDestination = action.destination, selectedDishId = null) }
            is KitchenAction.OpenDishTree ->
                localFlags.update {
                    it.copy(activeDestination = KitchenDestination.COST_TREE, selectedDishId = action.dishId)
                }
            KitchenAction.CloseDishTree -> localFlags.update { it.copy(selectedDishId = null) }
            is KitchenAction.SelectMatrixDish -> localFlags.update { it.copy(selectedMatrixDishId = action.dishId) }
            is KitchenAction.FilterCategory -> localFlags.update { it.copy(selectedCategoryFilter = action.category) }
            is KitchenAction.SearchQuery -> localFlags.update { it.copy(searchQuery = action.query) }
            else -> Unit
        }
    }

    fun handleUiSheetAction(
        localFlags: MutableStateFlow<LocalUiFlags>,
        entitlementRepository: EntitlementRepository,
        action: KitchenAction,
    ) {
        when (action) {
            is KitchenAction.ShowPaywall -> localFlags.update { it.copy(showPaywall = action.show) }
            is KitchenAction.ShowNewDishDialog -> localFlags.update { it.copy(showNewDishDialog = action.show) }
            is KitchenAction.ShowCsvImport -> localFlags.update {
                it.copy(
                    showCsvImportSheet = action.show,
                    pendingSharedCsvText = action.prefillText.ifEmpty { it.pendingSharedCsvText },
                )
            }
            is KitchenAction.ShowInvoiceParser -> localFlags.update { it.copy(showInvoiceParserSheet = action.show) }
            is KitchenAction.HandleSharedCsv -> localFlags.update {
                it.copy(
                    activeDestination = KitchenDestination.PANTRY,
                    showCsvImportSheet = true,
                    pendingSharedCsvText = action.csvText,
                )
            }
            is KitchenAction.PostMessage -> localFlags.update { it.copy(snackbarMessage = action.message) }
            KitchenAction.ClearMessage -> {
                entitlementRepository.clearStatusMessage()
                localFlags.update { it.copy(snackbarMessage = null) }
            }
            else -> Unit
        }
    }

    suspend fun handleCatalogCrud(
        kitchenRepository: KitchenRepository,
        localFlags: MutableStateFlow<LocalUiFlags>,
        action: KitchenAction,
    ) {
        when (action) {
            is KitchenAction.SaveDish -> {
                kitchenRepository.saveDish(action.dish)
                localFlags.update {
                    it.copy(showNewDishDialog = false, snackbarMessage = "Saved ${action.dish.name}")
                }
            }
            is KitchenAction.DeleteDish -> {
                kitchenRepository.deleteDish(action.dishId)
                localFlags.update {
                    it.copy(
                        selectedDishId = if (it.selectedDishId == action.dishId) null else it.selectedDishId,
                        snackbarMessage = "Dish removed from menu.",
                    )
                }
            }
            is KitchenAction.SaveIngredient -> {
                kitchenRepository.saveIngredient(action.ingredient)
                localFlags.update { it.copy(snackbarMessage = "Updated ${action.ingredient.name}") }
            }
            is KitchenAction.DeleteIngredient -> {
                kitchenRepository.deleteIngredient(action.ingredientId)
                localFlags.update { it.copy(snackbarMessage = "Ingredient deleted.") }
            }
            is KitchenAction.SaveSubRecipe -> {
                kitchenRepository.saveSubRecipe(action.subRecipe)
                localFlags.update { it.copy(snackbarMessage = "Saved ${action.subRecipe.name}") }
            }
            is KitchenAction.DeleteSubRecipe -> {
                kitchenRepository.deleteSubRecipe(action.subRecipeId)
                localFlags.update { it.copy(snackbarMessage = "Sub-recipe deleted.") }
            }
            else -> Unit
        }
    }

    suspend fun handlePreferenceAction(
        preferencesRepository: PreferencesRepository,
        entitlementRepository: EntitlementRepository,
        kitchenRepository: KitchenRepository,
        localFlags: MutableStateFlow<LocalUiFlags>,
        action: KitchenAction,
    ) {
        when (action) {
            is KitchenAction.SetProPreview -> entitlementRepository.setProPreviewEnabled(action.enabled)
            is KitchenAction.SetDynamicColor -> preferencesRepository.setUseDynamicColor(action.enabled)
            is KitchenAction.SetCurrencySymbol -> preferencesRepository.setCurrencySymbol(action.symbol)
            is KitchenAction.SetKitchenName -> preferencesRepository.setKitchenName(action.name)
            KitchenAction.ResetSampleCatalog -> {
                kitchenRepository.resetToSampleCatalog()
                localFlags.update { it.copy(selectedDishId = null, snackbarMessage = "Restored sample catalog.") }
            }
            else -> Unit
        }
    }
}
