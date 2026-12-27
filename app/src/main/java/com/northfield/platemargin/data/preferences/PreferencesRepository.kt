package com.northfield.platemargin.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.plateMarginDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "platemargin_preferences",
)

data class KitchenPreferences(
    val useDynamicColor: Boolean = false,
    val currencySymbol: String = "$",
    val kitchenName: String = "Bistro Northfield",
    val defaultTargetFoodCostPercent: Double = 28.0,
    val defaultQFactorPercent: Double = 4.0,
    val proPreviewEnabled: Boolean = false,
    val hasSeededCatalog: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
)

class PreferencesRepository(private val context: Context) {
    private val store: DataStore<Preferences> get() = context.plateMarginDataStore

    val preferencesFlow: Flow<KitchenPreferences> = store.data.map { prefs ->
        KitchenPreferences(
            useDynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
            currencySymbol = prefs[KEY_CURRENCY_SYMBOL] ?: "$",
            kitchenName = prefs[KEY_KITCHEN_NAME] ?: "Bistro Northfield",
            defaultTargetFoodCostPercent = prefs[KEY_TARGET_FOOD_COST] ?: 28.0,
            defaultQFactorPercent = prefs[KEY_Q_FACTOR] ?: 4.0,
            proPreviewEnabled = prefs[KEY_PRO_PREVIEW] ?: false,
            hasSeededCatalog = prefs[KEY_HAS_SEEDED] ?: false,
            lastSyncEpochMs = prefs[KEY_LAST_SYNC] ?: 0L,
        )
    }

    suspend fun getSnapshot(): KitchenPreferences {
        return withContext(Dispatchers.IO) {
            preferencesFlow.first()
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            store.edit { it[KEY_DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        withContext(Dispatchers.IO) {
            store.edit { it[KEY_CURRENCY_SYMBOL] = symbol }
        }
    }

    suspend fun setKitchenName(name: String) {
        withContext(Dispatchers.IO) {
            store.edit { it[KEY_KITCHEN_NAME] = name.ifBlank { "Bistro Northfield" } }
        }
    }

    suspend fun setDefaultTargets(
        foodCostPercent: Double,
        qFactorPercent: Double,
    ) {
        withContext(Dispatchers.IO) {
            store.edit {
                it[KEY_TARGET_FOOD_COST] = foodCostPercent.coerceIn(10.0, 60.0)
                it[KEY_Q_FACTOR] = qFactorPercent.coerceIn(0.0, 25.0)
            }
        }
    }

    suspend fun setProPreviewEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            store.edit { it[KEY_PRO_PREVIEW] = enabled }
        }
    }

    suspend fun markCatalogSeeded(seeded: Boolean) {
        withContext(Dispatchers.IO) {
            store.edit { it[KEY_HAS_SEEDED] = seeded }
        }
    }

    suspend fun updateLastSyncEpochMs(epochMs: Long) {
        withContext(Dispatchers.IO) {
            store.edit { it[KEY_LAST_SYNC] = epochMs }
        }
    }

    companion object {
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        private val KEY_CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        private val KEY_KITCHEN_NAME = stringPreferencesKey("kitchen_name")
        private val KEY_TARGET_FOOD_COST = doublePreferencesKey("default_target_food_cost")
        private val KEY_Q_FACTOR = doublePreferencesKey("default_q_factor")
        private val KEY_PRO_PREVIEW = booleanPreferencesKey("pro_preview_enabled")
        private val KEY_HAS_SEEDED = booleanPreferencesKey("has_seeded_catalog")
        private val KEY_LAST_SYNC = longPreferencesKey("last_sync_epoch_ms")
    }
}
