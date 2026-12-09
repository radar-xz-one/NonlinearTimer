package com.nonlinear.timer

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

const val PRODUCT_REMOVE_ADS = "remove_ads"

class Billing(context: Context) : PurchasesUpdatedListener {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private var purchased by mutableStateOf(prefs.getBoolean(KEY_PREMIUM, false))
    private var debugPremium by mutableStateOf(BuildConfig.DEBUG && prefs.getBoolean(KEY_DEBUG_PREMIUM, false))
    var price by mutableStateOf<String?>(null)
        private set
    val premium get() = purchased || debugPremium
    private var details: ProductDetails? = null

    private val client = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun connect() = client.startConnection(object : BillingClientStateListener {
        override fun onBillingSetupFinished(result: BillingResult) {
            if (result.responseCode == BillingResponseCode.OK) refresh()
        }

        override fun onBillingServiceDisconnected() {}
    })

    fun end() = client.endConnection()

    private fun refresh() {
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()) { r, list ->
            if (r.responseCode == BillingResponseCode.OK) handle(list, authoritative = true)
        }
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_REMOVE_ADS).setProductType(ProductType.INAPP).build()
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()) { r, res ->
            if (r.responseCode != BillingResponseCode.OK) return@queryProductDetailsAsync
            details = res.productDetailsList.firstOrNull()
            price = details?.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
        }
    }

    private fun handle(purchases: List<Purchase>, authoritative: Boolean) {
        val owned = purchases.filter { PRODUCT_REMOVE_ADS in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
        owned.filterNot { it.isAcknowledged }.forEach {
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build()) {}
        }
        if (owned.isNotEmpty() || authoritative) {
            purchased = owned.isNotEmpty()
            prefs.edit().putBoolean(KEY_PREMIUM, purchased).apply()
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingResponseCode.OK -> purchases?.let { handle(it, authoritative = false) }
            BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
        }
    }

    fun buy(activity: Activity) {
        val d = details ?: return
        val params = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken?.let { params.setOfferToken(it) }
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params.build())).build())
    }

    fun toggleDebugPremium() {
        if (!BuildConfig.DEBUG) return
        debugPremium = !debugPremium
        prefs.edit().putBoolean(KEY_DEBUG_PREMIUM, debugPremium).apply()
    }
}
