package com.example.game.manager

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Play Console In-App Product catalog for Mega Fusion.
 * Create matching Product IDs in Google Play Console -> Monetize -> Products -> In-app products.
 */
enum class InAppProduct(
    val productId: String,
    val title: String,
    val subtitle: String,
    val coinAmount: Int,
    val isConsumable: Boolean,
    val removesAds: Boolean,
    val badge: String? = null
) {
    REMOVE_ADS(
        productId = "remove_ads_forever",
        title = "Remove Ads Forever",
        subtitle = "No banner or interstitial ads + 250 bonus coins!",
        coinAmount = 250,
        isConsumable = false,
        removesAds = true,
        badge = "BEST VALUE"
    ),
    COINS_SMALL(
        productId = "coins_pack_small",
        title = "Starter Coin Pouch",
        subtitle = "500 Coins for Arena Moods, Skins & Power-Ups",
        coinAmount = 500,
        isConsumable = true,
        removesAds = false
    ),
    COINS_MEDIUM(
        productId = "coins_pack_medium",
        title = "Fusion Treasure Chest",
        subtitle = "1,500 Coins to unlock themes & smash harder!",
        coinAmount = 1500,
        isConsumable = true,
        removesAds = false,
        badge = "POPULAR"
    ),
    COINS_MEGA(
        productId = "coins_pack_mega",
        title = "Supernova Mega Vault",
        subtitle = "5,000 Coins for ultimate collection mastery",
        coinAmount = 5000,
        isConsumable = true,
        removesAds = false,
        badge = "MEGA PACK"
    );

    companion object {
        fun byId(productId: String): InAppProduct? = entries.firstOrNull { it.productId == productId }
    }
}

data class StoreProductUi(
    val item: InAppProduct,
    val formattedPrice: String,
    val isAvailableInPlayStore: Boolean
)

/**
 * BillingManager: Full Google Play Billing Library (v9) client handling:
 * - Auto-reconnecting BillingClient with pending-purchase support
 * - Live Play Store localized pricing via queryProductDetailsAsync
 * - Consumable coin packs (consumeAsync) & non-consumable Remove Ads (acknowledgePurchase)
 * - Automatic purchase restoration on startup and onResume
 */
class BillingManager(
    appContext: Context,
    private val isPurchaseProcessed: (String) -> Boolean,
    private val onGrantPurchase: (product: InAppProduct, quantity: Int, purchaseToken: String) -> Unit,
    private val onRestoreRemoveAds: () -> Unit,
    private val onStatusMessage: (String) -> Unit
) {

    private val productDetailsMap = ConcurrentHashMap<String, ProductDetails>()
    private val inFlightTokens = ConcurrentHashMap.newKeySet<String>()

    private val _isStoreReady = MutableStateFlow(false)
    val isStoreReady: StateFlow<Boolean> = _isStoreReady.asStateFlow()

    private val _storeProducts = MutableStateFlow(defaultCatalogUi())
    val storeProducts: StateFlow<List<StoreProductUi>> = _storeProducts.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                purchases?.forEach { handlePurchase(it, fromRestore = false) }
            }
            BillingResponseCode.USER_CANCELED -> {
                onStatusMessage("Purchase cancelled.")
            }
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restorePurchases(userInitiated = true)
            }
            else -> {
                onStatusMessage("Store busy (${billingResult.responseCode}) — please try again.")
            }
        }
    }

    private var billingClient: BillingClient? = null

    init {
        try {
            billingClient = BillingClient.newBuilder(appContext)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .build()
                )
                .enableAutoServiceReconnection()
                .build()
        } catch (_: Throwable) {
            billingClient = null
        }
    }

    fun startConnection() {
        val client = billingClient ?: return
        if (client.isReady) {
            queryCatalog()
            restorePurchases(userInitiated = false)
            return
        }
        try {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingResponseCode.OK) {
                        _isStoreReady.value = true
                        queryCatalog()
                        restorePurchases(userInitiated = false)
                    } else {
                        _isStoreReady.value = false
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isStoreReady.value = false
                }
            })
        } catch (_: Throwable) {
            _isStoreReady.value = false
        }
    }

    fun onResume() {
        if (billingClient?.isReady == true) {
            restorePurchases(userInitiated = false)
        } else {
            startConnection()
        }
    }

    fun queryCatalog() {
        val client = billingClient ?: return
        val productList = InAppProduct.entries.map { item ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(item.productId)
                .setProductType(ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        try {
            client.queryProductDetailsAsync(params) { billingResult, queryResult ->
                if (billingResult.responseCode == BillingResponseCode.OK) {
                    for (details in queryResult.productDetailsList) {
                        productDetailsMap[details.productId] = details
                    }
                    refreshStoreProductsUi()
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun launchPurchase(activity: Activity?, productId: String) {
        if (activity == null) return
        val client = billingClient
        if (client == null || !client.isReady) {
            startConnection()
            onStatusMessage("Connecting to Google Play Store — please try again.")
            return
        }

        val details = productDetailsMap[productId]
        if (details == null) {
            queryCatalog()
            onStatusMessage("Product not yet active in Play Console ($productId).")
            return
        }

        val offerDetailsList = details.oneTimePurchaseOfferDetailsList
        val firstOffer = offerDetailsList?.firstOrNull()
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        val offerToken = firstOffer?.offerToken
        if (!offerToken.isNullOrBlank()) {
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        try {
            val result = client.launchBillingFlow(activity, flowParams)
            if (result.responseCode != BillingResponseCode.OK) {
                onStatusMessage("Unable to open Play Store checkout (${result.responseCode}).")
            }
        } catch (_: Throwable) {
            onStatusMessage("Google Play Billing is unavailable on this device.")
        }
    }

    fun restorePurchases(userInitiated: Boolean) {
        val client = billingClient
        if (client == null || !client.isReady) {
            if (userInitiated) {
                startConnection()
                onStatusMessage("Connecting to Google Play to restore purchases...")
            }
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(ProductType.INAPP)
            .build()

        try {
            client.queryPurchasesAsync(params) { billingResult, purchases ->
                if (billingResult.responseCode != BillingResponseCode.OK) {
                    if (userInitiated) {
                        onStatusMessage("Could not restore purchases (${billingResult.responseCode}).")
                    }
                    return@queryPurchasesAsync
                }

                var restoredAny = false
                for (purchase in purchases) {
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        restoredAny = true
                    }
                    handlePurchase(purchase, fromRestore = true)
                }

                if (userInitiated) {
                    onStatusMessage(
                        if (restoredAny) "Purchases restored from Google Play!"
                        else "No previous purchases found on this Google account."
                    )
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            billingClient?.endConnection()
        } catch (_: Throwable) {
        }
        billingClient = null
        _isStoreReady.value = false
    }

    private fun handlePurchase(purchase: Purchase, fromRestore: Boolean) {
        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            onStatusMessage("Purchase pending confirmation — coins unlock once payment clears.")
            return
        }
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return

        val client = billingClient ?: return
        val token = purchase.purchaseToken
        if (!inFlightTokens.add(token)) return

        val matchingProducts = purchase.products.mapNotNull { InAppProduct.byId(it) }
        if (matchingProducts.isEmpty()) {
            inFlightTokens.remove(token)
            return
        }

        val hasConsumable = matchingProducts.any { it.isConsumable }
        if (hasConsumable) {
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(token)
                .build()
            client.consumeAsync(consumeParams) { result, _ ->
                inFlightTokens.remove(token)
                if (result.responseCode == BillingResponseCode.OK) {
                    if (!isPurchaseProcessed(token)) {
                        val qty = purchase.quantity.coerceAtLeast(1)
                        matchingProducts.forEach { product ->
                            onGrantPurchase(product, qty, token)
                        }
                    }
                } else if (!fromRestore) {
                    onStatusMessage("Verification pending (${result.responseCode}) — tap Restore later if needed.")
                }
            }
        } else {
            // Non-consumable (Remove Ads)
            val deliverNonConsumable = {
                if (!isPurchaseProcessed(token)) {
                    matchingProducts.forEach { product ->
                        onGrantPurchase(product, 1, token)
                    }
                } else if (matchingProducts.any { it.removesAds }) {
                    onRestoreRemoveAds()
                }
            }

            if (purchase.isAcknowledged) {
                inFlightTokens.remove(token)
                deliverNonConsumable()
            } else {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(token)
                    .build()
                client.acknowledgePurchase(ackParams) { result ->
                    inFlightTokens.remove(token)
                    if (result.responseCode == BillingResponseCode.OK) {
                        deliverNonConsumable()
                    }
                }
            }
        }
    }

    private fun refreshStoreProductsUi() {
        _storeProducts.value = InAppProduct.entries.map { item ->
            val details = productDetailsMap[item.productId]
            val price = details?.oneTimePurchaseOfferDetailsList
                ?.firstOrNull()
                ?.formattedPrice
            StoreProductUi(
                item = item,
                formattedPrice = price ?: "Configure in Play Console",
                isAvailableInPlayStore = details != null && !price.isNullOrBlank()
            )
        }
    }

    private fun defaultCatalogUi(): List<StoreProductUi> =
        InAppProduct.entries.map { item ->
            StoreProductUi(
                item = item,
                formattedPrice = "Play Store",
                isAvailableInPlayStore = false
            )
        }
}
