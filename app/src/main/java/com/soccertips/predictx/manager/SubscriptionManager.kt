package com.soccertips.predictx.manager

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
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

enum class BillingErrorReason {
    BILLING_UNAVAILABLE,
    NETWORK_ERROR,
    NO_PLANS_AVAILABLE,
    UNKNOWN
}

sealed class BillingPlansState {
    data object Loading : BillingPlansState()
    data class Loaded(val products: List<ProductDetails>) : BillingPlansState()
    data class Error(val reason: BillingErrorReason, val debugMessage: String = "") : BillingPlansState()
}

@Singleton
class SubscriptionManager @Inject constructor(
    private val context: Context
) : PurchasesUpdatedListener {

    companion object {
        const val PRODUCT_ID_MONTHLY = "remove_ads_monthly"
        const val PRODUCT_ID_YEARLY = "remove_ads_yearly"
        private const val TAG = "SubscriptionManager"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var billingClient: BillingClient? = null
    private var isConnecting = false

    private val _productDetails = MutableStateFlow<List<ProductDetails>>(emptyList())
    val productDetails: StateFlow<List<ProductDetails>> = _productDetails.asStateFlow()

    private val _plansState = MutableStateFlow<BillingPlansState>(BillingPlansState.Loading)
    val plansState: StateFlow<BillingPlansState> = _plansState.asStateFlow()

    private val _purchases = MutableStateFlow<List<Purchase>>(emptyList())
    val purchases: StateFlow<List<Purchase>> = _purchases.asStateFlow()

    private val _isSubscribed = MutableStateFlow(false)
    val isSubscribed: StateFlow<Boolean> = _isSubscribed.asStateFlow()

    private val _billingConnectionState = MutableStateFlow(false)
    val billingConnectionState: StateFlow<Boolean> = _billingConnectionState.asStateFlow()

    private var onPurchaseComplete: ((Boolean) -> Unit)? = null

    fun initialize(forceRetry: Boolean = false) {
        if (billingClient?.isReady == true) {
            scope.launch {
                if (_productDetails.value.isEmpty() || forceRetry) {
                    _plansState.value = BillingPlansState.Loading
                    queryProductDetailsInternal()
                }
                queryPurchasesInternal()
            }
            return
        }
        if (isConnecting && !forceRetry) return

        // Release any previous disconnected/failed BillingClient before rebuilding
        billingClient?.endConnection()
        billingClient = null
        isConnecting = false
        _plansState.value = BillingPlansState.Loading

        billingClient = BillingClient.newBuilder(context)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build()
            )
            .enableAutoServiceReconnection()
            .build()

        startConnection()
    }

    fun retryLoadPlans() {
        initialize(forceRetry = true)
    }

    private fun startConnection() {
        isConnecting = true
        _plansState.value = BillingPlansState.Loading
        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                isConnecting = false
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    Timber.tag(TAG).d("Billing client connected")
                    _billingConnectionState.value = true
                    scope.launch {
                        queryProductDetailsInternal()
                        queryPurchasesInternal()
                    }
                } else {
                    Timber.tag(TAG).e(
                        "Billing setup failed (code=${billingResult.responseCode}): ${billingResult.debugMessage}"
                    )
                    _billingConnectionState.value = false
                    _plansState.value = BillingPlansState.Error(
                        reason = mapErrorReason(billingResult.responseCode),
                        debugMessage = billingResult.debugMessage
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                isConnecting = false
                _billingConnectionState.value = false
                if (_productDetails.value.isEmpty()) {
                    _plansState.value = BillingPlansState.Error(
                        reason = BillingErrorReason.NETWORK_ERROR,
                        debugMessage = "Billing service disconnected"
                    )
                }
                Timber.tag(TAG).w("Billing service disconnected")
            }
        })
    }

    private fun mapErrorReason(responseCode: Int): BillingErrorReason = when (responseCode) {
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
        BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED -> BillingErrorReason.BILLING_UNAVAILABLE

        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
        BillingClient.BillingResponseCode.NETWORK_ERROR -> BillingErrorReason.NETWORK_ERROR

        else -> BillingErrorReason.UNKNOWN
    }

    private fun ensureConnected(action: () -> Unit) {
        if (billingClient?.isReady == true) {
            action()
        } else {
            initialize(forceRetry = true)
        }
    }

    private suspend fun queryProductDetailsInternal() {
        val client = billingClient ?: return

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID_MONTHLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID_YEARLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val result = client.queryProductDetails(params)
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            val loaded = result.productDetailsList.orEmpty()
            _productDetails.value = loaded
            Timber.tag(TAG).d("Product details loaded: ${loaded.size} products")
            if (loaded.isNotEmpty()) {
                _plansState.value = BillingPlansState.Loaded(loaded)
            } else {
                Timber.tag(TAG).w(
                    "Billing connected but returned 0 products for [$PRODUCT_ID_MONTHLY, $PRODUCT_ID_YEARLY]"
                )
                _plansState.value = BillingPlansState.Error(
                    reason = BillingErrorReason.NO_PLANS_AVAILABLE,
                    debugMessage = "No active subscription plans returned by Google Play"
                )
            }
        } else {
            Timber.tag(TAG).e(
                "Failed to query product details (code=${result.billingResult.responseCode}): ${result.billingResult.debugMessage}"
            )
            _plansState.value = BillingPlansState.Error(
                reason = mapErrorReason(result.billingResult.responseCode),
                debugMessage = result.billingResult.debugMessage
            )
        }
    }

    private suspend fun queryPurchasesInternal() {
        val client = billingClient ?: return

        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )

        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            _purchases.value = result.purchasesList
            val hasActiveSubscription = result.purchasesList.any { purchase ->
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED
            }
            _isSubscribed.value = hasActiveSubscription
            Timber.tag(TAG).d("Purchases queried: subscribed=$hasActiveSubscription")

            // Acknowledge any unacknowledged purchases
            result.purchasesList.filter {
                it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged
            }.forEach { acknowledgePurchase(it) }
        } else {
            Timber.tag(TAG).e("Failed to query purchases: ${result.billingResult.debugMessage}")
        }
    }

    fun queryPurchases() {
        ensureConnected {
            scope.launch { queryPurchasesInternal() }
        }
    }

    fun launchBillingFlow(activity: Activity, productDetails: ProductDetails, offerToken: String) {
        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .setOfferToken(offerToken)
                .build()
        )

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        billingClient?.launchBillingFlow(activity, billingFlowParams)
    }

    fun launchBillingFlow(
        activity: Activity,
        productDetails: ProductDetails,
        offerToken: String,
        onComplete: (Boolean) -> Unit
    ) {
        onPurchaseComplete = onComplete
        launchBillingFlow(activity, productDetails, offerToken)
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.let { purchaseList ->
                    _purchases.value = purchaseList
                    val hasActive = purchaseList.any {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                    }
                    _isSubscribed.value = hasActive

                    purchaseList.filter {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged
                    }.forEach { acknowledgePurchase(it) }

                    onPurchaseComplete?.invoke(hasActive)
                    onPurchaseComplete = null
                }
                Timber.tag(TAG).d("Purchase updated successfully")
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Timber.tag(TAG).d("User cancelled purchase")
                onPurchaseComplete?.invoke(false)
                onPurchaseComplete = null
            }

            else -> {
                Timber.tag(TAG).e("Purchase failed: ${billingResult.debugMessage}")
                onPurchaseComplete?.invoke(false)
                onPurchaseComplete = null
            }
        }
    }

    private fun acknowledgePurchase(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingClient?.acknowledgePurchase(params) { billingResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                Timber.tag(TAG).d("Purchase acknowledged")
            } else {
                Timber.tag(TAG).e("Failed to acknowledge purchase: ${billingResult.debugMessage}")
            }
        }
    }

    fun destroy() {
        billingClient?.endConnection()
        billingClient = null
    }
}
