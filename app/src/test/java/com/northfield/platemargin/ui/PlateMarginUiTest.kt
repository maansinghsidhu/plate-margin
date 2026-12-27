package com.northfield.platemargin.ui

import android.app.Activity
import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.northfield.platemargin.data.ai.InvoiceParserRepository
import com.northfield.platemargin.data.billing.EntitlementRepository
import com.northfield.platemargin.data.billing.EntitlementState
import com.northfield.platemargin.data.billing.ProCatalog
import com.northfield.platemargin.data.local.PlateMarginDatabase
import com.northfield.platemargin.data.preferences.PreferencesRepository
import com.northfield.platemargin.data.repository.KitchenRepository
import com.northfield.platemargin.data.sync.CloudSyncRepository
import com.northfield.platemargin.ui.state.PlateMarginViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlateMarginUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: PlateMarginDatabase
    private lateinit var fakeEntitlement: FakeEntitlementRepository
    private lateinit var viewModel: PlateMarginViewModel

    @Before
    fun setup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(app, PlateMarginDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = PreferencesRepository(app)
        val kitchenRepo = KitchenRepository(
            ingredientDao = db.ingredientDao(),
            recipeDao = db.recipeDao(),
            preferencesRepository = prefs,
        )
        fakeEntitlement = FakeEntitlementRepository()
        val invoiceRepo = InvoiceParserRepository(app)
        val syncRepo = CloudSyncRepository(app, prefs)
        viewModel = PlateMarginViewModel(
            kitchenRepository = kitchenRepo,
            preferencesRepository = prefs,
            entitlementRepository = fakeEntitlement,
            invoiceParserRepository = invoiceRepo,
            cloudSyncRepository = syncRepo,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `cold start renders cost tree drills into dish and switches tabs`() {
        composeRule.setContent {
            PlateMarginRoot(viewModel = viewModel)
        }

        composeRule.waitUntil(timeoutMillis = 15_000) {
            viewModel.uiState.value.matrixAnalysis.summaries.isNotEmpty()
        }

        composeRule.onNodeWithTag("list_cost_tree_dishes")
            .performScrollToNode(hasTestTag("card_dish_dish_brioche_burger"))
        composeRule.onNodeWithTag("card_dish_dish_brioche_burger").performClick()
        composeRule.onNodeWithTag("slider_target_food_cost").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_apply_suggested_price").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_matrix").performClick()
        composeRule.onNodeWithTag("canvas_menu_matrix").assertIsDisplayed()
        composeRule.onNodeWithTag("list_menu_matrix")
            .performScrollToNode(hasTestTag("btn_drill_into_tree"))
        composeRule.onNodeWithTag("btn_drill_into_tree").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_pantry").performClick()
        composeRule.onNodeWithTag("btn_open_csv_import").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_studio").performClick()
        composeRule.onNodeWithTag("list_studio_settings")
            .performScrollToNode(hasTestTag("switch_pro_preview"))
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.onNodeWithTag("list_studio_settings")
            .performScrollToNode(hasTestTag("btn_open_paywall"))
        composeRule.onNodeWithTag("btn_open_paywall").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("plan_${ProCatalog.PRO_YEARLY_ID}").assertExists()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("plan_${ProCatalog.PRO_YEARLY_ID}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pro Monthly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lifetime Kitchen License").performScrollTo().assertIsDisplayed()
    }

    private class FakeEntitlementRepository : EntitlementRepository {
        private val _state = MutableStateFlow(EntitlementState())
        override val state: StateFlow<EntitlementState> = _state.asStateFlow()

        override fun startBillingConnection() = Unit
        override fun refreshPurchases() = Unit
        override fun launchPurchase(activity: Activity, productId: String) = Unit
        override fun restorePurchases() = Unit

        override suspend fun setProPreviewEnabled(enabled: Boolean) {
            _state.update { it.copy(isProPreviewEnabled = enabled) }
        }

        override fun clearStatusMessage() {
            _state.update { it.copy(statusMessage = null) }
        }
    }
}
