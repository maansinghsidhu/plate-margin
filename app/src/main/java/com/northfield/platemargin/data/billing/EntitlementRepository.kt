package com.northfield.platemargin.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.platemargin.BuildConfig
import com.northfield.platemargin.data.preferences.PreferencesRepository
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object ProCatalog {
    const val PRO_MONTHLY_ID = "platemargin_pro_monthly"
    const val PRO_YEARLY_ID = "platemargin_pro_yearly"
    const val PRO_LIFETIME_ID = "platemargin_pro_lifetime"

    val subscriptionIds = listOf(PRO_MONTHLY_ID, PRO_YEARLY_ID)
    val oneTimeIds = listOf(PRO_LIFETIME_ID)
    val allIds = setOf(PRO_MONTHLY_ID, PRO_YEARLY_ID, PRO_LIFETIME_ID)
}

data class BillingPlanOption(
    val productId: String,
    val title: String,
    val fallbackPrice: String,
    val liveFormattedPrice: String?,
    val billingPeriodLabel: String,
    val isBestValue: Boolean,
    val isOneTime: Boolean,
) {
    val displayPrice: String get() = liveFormattedPrice ?: fallbackPrice
}

data class EntitlementState(
    val hasPlayPro: Boolean = false,
    val isProPreviewEnabled: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val isBillingLive: Boolean = false,
    val activeProductId: String? = null,
    val statusMessage: String? = null,
    val plans: List<BillingPlanOption> = defaultPlans(),
) {
    val isPro: Boolean get() = hasPlayPro || (BuildConfig.DEBUG && isProPreviewEnabled)

    companion object {
        fun defaultPlans(): List<BillingPlanOption> = listOf(
            BillingPlanOption(
                productId = ProCatalog.PRO_YEARLY_ID,
                title = "Pro Annual",
                fallbackPrice = "$39.99 / yr",
                liveFormattedPrice = null,
                billingPeriodLabel = "Save 44% vs monthly",
                isBestValue = true,
                isOneTime = false,
            ),
            BillingPlanOption(
                productId = ProCatalog.PRO_MONTHLY_ID,
                title = "Pro Monthly",
                fallbackPrice = "$5.99 / mo",
                liveFormattedPrice = null,
                billingPeriodLabel = "Flexible month-to-month",
                isBestValue = false,
                isOneTime = false,
            ),
            BillingPlanOption(
                productId = ProCatalog.PRO_LIFETIME_ID,
                title = "Lifetime Kitchen License",
                fallbackPrice = "$69.99 once",
                liveFormattedPrice = null,
                billingPeriodLabel = "One-time purchase, all updates",
                isBestValue = false,
                isOneTime = true,
            ),
        )
    }
}

data class PurchaseEvalOutcome(
    val hasActivePro: Boolean,
    val hasPendingPurchase: Boolean,
    val activeProductId: String?,
    val tokensToAcknowledge: List<String>,
)

object BillingPurchaseEvaluator {
    fun evaluate(purchases: List<Purchase>): PurchaseEvalOutcome {
        var activePro = false
        var pending = false
        var activeId: String? = null
        val toAck = mutableListOf<String>()

        for (purchase in purchases) {
            val matchingId = purchase.products.firstOrNull { it in ProCatalog.allIds } ?: continue
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    activePro = true
                    if (activeId == null) activeId = matchingId
                    if (!purchase.isAcknowledged) {
                        toAck += purchase.purchaseToken
                    }
                }
                Purchase.PurchaseState.PENDING -> pending = true
                else -> Unit
            }
        }
        return PurchaseEvalOutcome(
            hasActivePro = activePro,
            hasPendingPurchase = pending,
            activeProductId = activeId,
            tokensToAcknowledge = toAck,
        )
    }
}

interface EntitlementRepository {
    val state: StateFlow<EntitlementState>
    fun startBillingConnection()
    fun refreshPurchases()
    fun launchPurchase(activity: Activity, productId: String)
    fun restorePurchases()
    suspend fun setProPreviewEnabled(enabled: Boolean)
    fun clearStatusMessage()
}

class PlayBillingEntitlementRepository(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
) : EntitlementRepository, PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(EntitlementState())
    override val state: StateFlow<EntitlementState> = _state.asStateFlow()

    private val productDetailsById = ConcurrentHashMap<String, ProductDetails>()
    private val subsPurchases = ConcurrentHashMap<String, Purchase>()
    private val inAppPurchases = ConcurrentHashMap<String, Purchase>()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _state.update { it.copy(isProPreviewEnabled = prefs.proPreviewEnabled) }
            }
        }
    }

    override fun startBillingConnection() {
        if (billingClient.isReady) {
            queryByType(ProCatalog.subscriptionIds, BillingClient.ProductType.SUBS)
            queryByType(ProCatalog.oneTimeIds, BillingClient.ProductType.INAPP)
            refreshPurchases()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            _state.update { it.copy(isBillingLive = true) }
                            queryByType(ProCatalog.subscriptionIds, BillingClient.ProductType.SUBS)
                            queryByType(ProCatalog.oneTimeIds, BillingClient.ProductType.INAPP)
                            refreshPurchases()
                        } else {
                            _state.update {
                                it.copy(
                                    isBillingLive = false,
                                    statusMessage = "Play Billing offline (${billingResult.responseCode}).",
                                )
                            }
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _state.update { it.copy(isBillingLive = false) }
                    }
                },
            )
        }.onFailure {
            _state.update { it.copy(isBillingLive = false) }
        }
    }

    override fun refreshPurchases() {
        if (!billingClient.isReady) return
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { subsResult, subsList ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                subsPurchases.clear()
                subsList.forEach { subsPurchases[it.purchaseToken] = it }
            }
            billingClient.queryPurchasesAsync(inAppParams) { inAppResult, inAppList ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    inAppPurchases.clear()
                    inAppList.forEach { inAppPurchases[it.purchaseToken] = it }
                }
                applyPurchaseList(subsPurchases.values.toList() + inAppPurchases.values.toList())
            }
        }
    }

    override fun launchPurchase(
        activity: Activity,
        productId: String,
    ) {
        val details = productDetailsById[productId]
        if (!billingClient.isReady || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Google Play unavailable offline. Use Pro Preview in Studio for QA.",
                )
            }
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (details.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) productParamsBuilder.setOfferToken(offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update { it.copy(statusMessage = "Purchase did not start (${result.debugMessage}).") }
        }
    }

    override fun restorePurchases() {
        if (!billingClient.isReady) {
            startBillingConnection()
            _state.update { it.copy(statusMessage = "Reconnecting to Google Play...") }
            return
        }
        subsPurchases.clear()
        inAppPurchases.clear()
        refreshPurchases()
        _state.update { it.copy(statusMessage = "Checked Google Play for existing purchases.") }
    }

    override suspend fun setProPreviewEnabled(enabled: Boolean) {
        preferencesRepository.setProPreviewEnabled(enabled)
        _state.update {
            it.copy(
                isProPreviewEnabled = enabled,
                statusMessage = if (enabled) "Pro Preview enabled." else "Pro Preview turned off.",
            )
        }
    }

    override fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    val isSub = purchase.products.any { it in ProCatalog.subscriptionIds }
                    if (isSub) {
                        subsPurchases[purchase.purchaseToken] = purchase
                    } else {
                        inAppPurchases[purchase.purchaseToken] = purchase
                    }
                }
                applyPurchaseList(subsPurchases.values.toList() + inAppPurchases.values.toList())
            }
            BillingClient.BillingResponseCode.USER_CANCELED ->
                _state.update { it.copy(statusMessage = "Purchase canceled.") }
            else ->
                _state.update {
                    it.copy(
                        statusMessage =
                        "Billing notice (${billingResult.responseCode}): ${billingResult.debugMessage}",
                    )
                }
        }
    }

    private fun queryByType(
        ids: List<String>,
        productType: String,
    ) {
        val productList = ids.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(productList).build()
        billingClient.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                for (details in queryResult.productDetailsList) {
                    productDetailsById[details.productId] = details
                }
                _state.update { current ->
                    current.copy(plans = BillingPlanFormatter.applyDetails(current.plans, productDetailsById))
                }
            }
        }
    }

    private fun applyPurchaseList(purchases: List<Purchase>) {
        val outcome = BillingPurchaseEvaluator.evaluate(purchases)
        outcome.tokensToAcknowledge.forEach { token ->
            val ackParams = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
            billingClient.acknowledgePurchase(ackParams) { }
        }
        _state.update { current ->
            current.copy(
                hasPlayPro = outcome.hasActivePro,
                isPendingPurchase = outcome.hasPendingPurchase,
                activeProductId = outcome.activeProductId,
                statusMessage = if (outcome.hasPendingPurchase) {
                    "Purchase pending confirmation. Pro unlocks once Play settles payment."
                } else {
                    current.statusMessage
                },
            )
        }
    }
}

private object BillingPlanFormatter {
    fun applyDetails(
        plans: List<BillingPlanOption>,
        detailsMap: Map<String, ProductDetails>,
    ): List<BillingPlanOption> = plans.map { plan ->
        val details = detailsMap[plan.productId] ?: return@map plan
        val formatted = if (plan.isOneTime) {
            details.oneTimePurchaseOfferDetails?.formattedPrice?.let { "$it once" }
        } else {
            details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.pricingPhases
                ?.pricingPhaseList
                ?.firstOrNull()
                ?.formattedPrice
        }
        plan.copy(liveFormattedPrice = formatted)
    }
}
