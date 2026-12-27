package com.northfield.platemargin.data

import androidx.test.core.app.ApplicationProvider
import com.northfield.platemargin.data.ai.InvoiceParserRepository
import com.northfield.platemargin.data.billing.BillingPurchaseEvaluator
import com.northfield.platemargin.data.billing.EntitlementState
import com.northfield.platemargin.data.billing.ProCatalog
import com.northfield.platemargin.data.local.SeedKitchenCatalog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BillingAndInvoiceFallbackTest {

    @Test
    fun `entitlement state unlocks pro on preview or play purchase`() {
        val free = EntitlementState()
        assertFalse(free.isPro)
        assertEquals(3, free.plans.size)

        val preview = free.copy(isProPreviewEnabled = true)
        assertTrue(preview.isPro)

        val playPro = free.copy(hasPlayPro = true, activeProductId = ProCatalog.PRO_YEARLY_ID)
        assertTrue(playPro.isPro)
    }

    @Test
    fun `empty purchase evaluation leaves pro disabled`() {
        val outcome = BillingPurchaseEvaluator.evaluate(emptyList())
        assertFalse(outcome.hasActivePro)
        assertFalse(outcome.hasPendingPurchase)
        assertTrue(outcome.tokensToAcknowledge.isEmpty())
    }

    @Test
    fun `offline invoice parser matches catalog items and computes inflation`() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = InvoiceParserRepository(context)
        val result = repo.parseInvoiceTextOrSample(
            rawInvoiceText = "Dry-Aged Beef Chuck 5kg - \$79.20\nEchalion Shallots 5kg - \$21.45",
            existingIngredients = SeedKitchenCatalog.ingredients,
        )
        assertTrue(result.isOfflineFallback)
        assertEquals(2, result.lines.size)
        assertEquals("ing_beef_chuck", result.lines[0].matchedIngredientId)
        assertTrue((result.lines[0].inflationPercent ?: 0.0) > 0.0)
    }
}
