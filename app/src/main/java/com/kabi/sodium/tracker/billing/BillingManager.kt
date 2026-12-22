package com.kabi.sodium.tracker.billing

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.kabi.sodium.tracker.data.PlusPlan

class BillingManager(context: Context) : PurchasesUpdatedListener {
    companion object {
        const val PLUS_PRODUCT_ID = "pinch_plus"
        const val YEARLY_BASE_PLAN_ID = "yearly"
        const val WEEKLY_BASE_PLAN_ID = "weekly"
    }

    private val billingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    var isPremium by mutableStateOf(false)
        private set
    var isReady by mutableStateOf(false)
        private set
    var isPurchasing by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    private var productDetails by mutableStateOf<ProductDetails?>(null)

    var loadingPlans by mutableStateOf(false)
        private set
    private var connecting = false

    fun start() {
        if (connecting) return
        if (billingClient.isReady) {
            isReady = true
            if (productDetails == null) queryProduct()
            refresh()
            return
        }
        connecting = true
        loadingPlans = true
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                connecting = false
                isReady = result.responseCode == BillingClient.BillingResponseCode.OK
                if (isReady) {
                    queryProduct()
                    refresh()
                } else {
                    loadingPlans = false
                    errorMessage = "Plans could not be loaded. Check Google Play and try again."
                }
            }

            override fun onBillingServiceDisconnected() {
                connecting = false
                loadingPlans = false
                isReady = false
            }
        })
    }

    fun stop() = billingClient.endConnection()

    fun refresh(userRequested: Boolean = false, onFinished: (() -> Unit)? = null) {
        if (!billingClient.isReady) {
            start()
            onFinished?.invoke()
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) processPurchases(purchases)
            else if (userRequested) errorMessage = "Purchases could not be restored. Please try again."
            onFinished?.invoke()
        }
    }

    fun availableOffers(): List<PlanOffer> {
        val candidates = productDetails?.subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
            val plan = when (offer.basePlanId) {
                YEARLY_BASE_PLAN_ID -> PlusPlan.YEARLY
                WEEKLY_BASE_PLAN_ID -> PlusPlan.WEEKLY
                else -> return@mapNotNull null
            }
            if (offer.installmentPlanDetails != null) return@mapNotNull null
            val phases = offer.pricingPhases.pricingPhaseList.map { phase ->
                PricePhase(
                    phase.billingPeriod, phase.formattedPrice, phase.priceAmountMicros,
                    phase.billingCycleCount,
                    phase.recurrenceMode == ProductDetails.RecurrenceMode.INFINITE_RECURRING,
                    phase.priceCurrencyCode,
                )
            }
            OfferCandidate(plan, offer.offerId.orEmpty(), offer.offerToken, phases)
        }
        return selectPlanOffers(candidates)
    }

    fun reloadPlans() {
        if (loadingPlans || isPurchasing) return
        if (billingClient.isReady) queryProduct() else start()
    }

    fun purchase(activity: Activity, offer: PlanOffer) {
        if (isPurchasing || isPremium) return
        val details = productDetails
        if (details == null || offer !in availableOffers()) {
            errorMessage = "Plans changed. Check the latest price and try again."
            reloadPlans()
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offer.token)
            .build()
        isPurchasing = true
        errorMessage = null
        val result = billingClient.launchBillingFlow(
            activity,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(productParams)).build(),
        )
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            isPurchasing = false
            errorMessage = result.debugMessage.ifBlank { "The purchase could not be started." }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        isPurchasing = false
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> processPurchases(purchases.orEmpty())
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> errorMessage = result.debugMessage.ifBlank { "The purchase could not be completed." }
        }
    }

    private fun queryProduct() {
        loadingPlans = true
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PLUS_PRODUCT_ID)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build(),
        ) { result, detailsResult ->
            loadingPlans = false
            productDetails = detailsResult.productDetailsList.firstOrNull {
                result.responseCode == BillingClient.BillingResponseCode.OK && it.productId == PLUS_PRODUCT_ID
            }
            if (android.util.Log.isLoggable("PinchBilling", android.util.Log.DEBUG)) {
                android.util.Log.d("PinchBilling", "Query code=${result.responseCode}, plans=${availableOffers().size}, unfetched=${detailsResult.unfetchedProductList.map { it.statusCode }}")
            }
            if (result.responseCode != BillingClient.BillingResponseCode.OK || availableOffers().isEmpty()) {
                errorMessage = "Plans unavailable. Check your Google Play sign-in and connection, then try again."
            } else if (errorMessage?.startsWith("Plans") == true) {
                errorMessage = null
            }
        }
    }

    private fun processPurchases(purchases: List<Purchase>) {
        val active = purchases.filter {
            it.products.contains(PLUS_PRODUCT_ID) && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        isPremium = active.isNotEmpty()
        active.filterNot { it.isAcknowledged }.forEach { purchase ->
            val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
            billingClient.acknowledgePurchase(params) { result ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    errorMessage = "Your purchase is active, but Google Play acknowledgement is pending."
                }
            }
        }
    }
}
