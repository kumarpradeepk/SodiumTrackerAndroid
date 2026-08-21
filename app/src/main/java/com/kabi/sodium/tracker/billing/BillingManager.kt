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
        const val MONTHLY_BASE_PLAN_ID = "monthly"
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
    var productDetails by mutableStateOf<ProductDetails?>(null)
        private set

    fun start() {
        if (billingClient.isReady) {
            isReady = true
            refresh()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                isReady = result.responseCode == BillingClient.BillingResponseCode.OK
                if (isReady) {
                    queryProduct()
                    refresh()
                } else {
                    errorMessage = "Plans could not be loaded. Check Google Play and try again."
                }
            }

            override fun onBillingServiceDisconnected() {
                isReady = false
            }
        })
    }

    fun stop() = billingClient.endConnection()

    fun refresh(onFinished: (() -> Unit)? = null) {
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
            else errorMessage = "Purchases could not be restored. Please try again."
            onFinished?.invoke()
        }
    }

    fun purchase(activity: Activity, plan: PlusPlan) {
        val details = productDetails ?: run {
            errorMessage = "Subscriptions are unavailable right now. Please try again shortly."
            queryProduct()
            return
        }
        val basePlan = if (plan == PlusPlan.YEARLY) YEARLY_BASE_PLAN_ID else MONTHLY_BASE_PLAN_ID
        val offer = details.subscriptionOfferDetails?.firstOrNull { it.basePlanId == basePlan }
            ?: run {
                errorMessage = "That subscription plan is not available for this account."
                return
            }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offer.offerToken)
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

    fun price(plan: PlusPlan): String? {
        val basePlan = if (plan == PlusPlan.YEARLY) YEARLY_BASE_PLAN_ID else MONTHLY_BASE_PLAN_ID
        val offer = productDetails?.subscriptionOfferDetails?.firstOrNull { it.basePlanId == basePlan } ?: return null
        return offer.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice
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
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PLUS_PRODUCT_ID)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build(),
        ) { result, detailsResult ->
            productDetails = detailsResult.productDetailsList.firstOrNull()
            if (result.responseCode != BillingClient.BillingResponseCode.OK || productDetails == null) {
                errorMessage = "Plans could not be loaded. Check your connection and try again."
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
