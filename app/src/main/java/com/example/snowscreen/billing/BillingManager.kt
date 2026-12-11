package com.hoangbinhan.snowscreen.billing

import android.app.Activity
import android.content.Context
import android.widget.Toast
import com.android.billingclient.api.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BillingManager(
    private val context: Context,
    private val proPreferences: ProPreferences
) : PurchasesUpdatedListener {

    companion object {
        const val PRODUCT_ID_PRO = "snow_screen_pro"
    }

    /** Outcome of a Restore / Play query, reported back to the UI. */
    enum class RestoreResult { RESTORED, NOT_FOUND, UNAVAILABLE }

    private val scope = CoroutineScope(Dispatchers.Main)

    private val _isProUnlocked = MutableStateFlow(proPreferences.isProUnlocked)
    val isProUnlocked: StateFlow<Boolean> = _isProUnlocked.asStateFlow()

    private val _productDetails = MutableStateFlow<ProductDetails?>(null)
    val productDetails: StateFlow<ProductDetails?> = _productDetails.asStateFlow()

    private var connecting = false
    private var pendingRestore: ((RestoreResult) -> Unit)? = null

    private var billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady || connecting) return
        connecting = true
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                connecting = false
                val callback = pendingRestore
                pendingRestore = null
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProductDetails()
                    queryPurchases(callback)
                } else {
                    callback?.invoke(RestoreResult.UNAVAILABLE)
                }
            }

            override fun onBillingServiceDisconnected() {
                // Auto-reconnection is enabled; the next startConnection()/queryPurchases() call reconnects.
                connecting = false
            }
        })
    }

    private fun queryProductDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID_PRO)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        scope.launch {
            val result = billingClient.queryProductDetails(params)
            if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val list = result.productDetailsList
                if (!list.isNullOrEmpty()) {
                    _productDetails.value = list.first()
                }
            }
        }
    }

    /**
     * Asks Play which Pro purchases this Google account owns (survives reinstall).
     * [onResult] is called once with the outcome; if Play is not connected yet, it connects first.
     */
    fun queryPurchases(onResult: ((RestoreResult) -> Unit)? = null) {
        if (!billingClient.isReady) {
            pendingRestore = onResult
            startConnection()
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val owned = purchases.filter { isProPurchase(it) }
                owned.forEach { acknowledgeIfNeeded(it) }
                updateProState(owned.isNotEmpty())
                onResult?.invoke(
                    if (owned.isNotEmpty()) RestoreResult.RESTORED else RestoreResult.NOT_FOUND
                )
            } else {
                // Keep the cached state on error; do not revoke Pro because Play was unreachable.
                onResult?.invoke(RestoreResult.UNAVAILABLE)
            }
        }
    }

    fun launchPurchaseFlow(activity: Activity) {
        val details = _productDetails.value
        if (details != null) {
            val productDetailsParamsList = listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)
                    .build()
            )

            val billingFlowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(productDetailsParamsList)
                .build()

            val result = billingClient.launchBillingFlow(activity, billingFlowParams)
            if (result.responseCode != BillingClient.BillingResponseCode.OK &&
                result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
            ) {
                Toast.makeText(activity, "Purchase could not start. Please try again.", Toast.LENGTH_LONG).show()
            }
        } else {
            queryProductDetails()
            Toast.makeText(
                activity,
                "Google Play Store connecting or product 'snow_screen_pro' is pending setup on Play Console.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val pro = purchases.orEmpty().filter { isProPurchase(it) }
                if (pro.isNotEmpty()) {
                    pro.forEach { acknowledgeIfNeeded(it) }
                    updateProState(true)
                }
            }
            // Already bought (e.g. after reinstall): the purchase sheet will not return it, so restore from Play.
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> queryPurchases()
            else -> Unit
        }
    }

    private fun isProPurchase(purchase: Purchase): Boolean =
        purchase.products.contains(PRODUCT_ID_PRO) &&
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED

    /** Unacknowledged purchases are refunded by Google after 3 days, so acknowledge every Pro purchase we see. */
    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        // On failure the purchase stays unacknowledged and is retried on the next launch or restore.
        billingClient.acknowledgePurchase(params) { _ -> }
    }

    fun updateProState(unlocked: Boolean) {
        proPreferences.isProUnlocked = unlocked
        _isProUnlocked.value = unlocked
    }

    fun destroy() {
        billingClient.endConnection()
        scope.cancel()
    }
}
