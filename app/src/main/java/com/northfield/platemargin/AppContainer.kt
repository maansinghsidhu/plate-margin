package com.northfield.platemargin

import android.content.Context
import com.northfield.platemargin.data.ai.InvoiceParserRepository
import com.northfield.platemargin.data.billing.EntitlementRepository
import com.northfield.platemargin.data.billing.PlayBillingEntitlementRepository
import com.northfield.platemargin.data.local.PlateMarginDatabase
import com.northfield.platemargin.data.preferences.PreferencesRepository
import com.northfield.platemargin.data.repository.KitchenRepository
import com.northfield.platemargin.data.sync.CloudSyncRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(appContext)
    }

    val database: PlateMarginDatabase by lazy {
        PlateMarginDatabase.build(appContext)
    }

    val kitchenRepository: KitchenRepository by lazy {
        KitchenRepository(
            ingredientDao = database.ingredientDao(),
            recipeDao = database.recipeDao(),
            preferencesRepository = preferencesRepository,
        )
    }

    val entitlementRepository: EntitlementRepository by lazy {
        PlayBillingEntitlementRepository(appContext, preferencesRepository)
    }

    val invoiceParserRepository: InvoiceParserRepository by lazy {
        InvoiceParserRepository(appContext)
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        CloudSyncRepository(appContext, preferencesRepository)
    }
}
