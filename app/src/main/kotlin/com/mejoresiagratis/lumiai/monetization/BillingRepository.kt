package com.mejoresiagratis.lumiai.monetization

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
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.mejoresiagratis.lumiai.core.torch.TorchController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Producto de pago único: Pro para siempre, 2,99 € (plan §4). Crear con este id en Play Console. */
const val PRO_LIFETIME_ID = "pro_lifetime"

sealed interface PurchaseResult {
    data object Success : PurchaseResult
    data object Pending : PurchaseResult
    data object Cancelled : PurchaseResult
    data class Error(val message: String) : PurchaseResult
}

/**
 * Play Billing 9: un único cliente para toda la app. La autoridad es lo que Google Play devuelve
 * en queryPurchasesAsync; la app solo guarda una copia en caché para arrancar sin parpadeos.
 * Las compras se reconocen antes de conceder Pro (Play reembolsa las no reconocidas en 3 días).
 */
@Singleton
class BillingRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val store: MonetizationStore,
    private val diag: TorchController,
) : PurchasesUpdatedListener {

    private fun note(text: String) = diag.note("Compras: $text")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutex = Mutex()

    private val _owned = MutableStateFlow<Boolean?>(null)
    /** null mientras no se sabe; true/false según Google Play. */
    val owned: StateFlow<Boolean?> = _owned.asStateFlow()

    private val _price = MutableStateFlow<String?>(null)
    /** Precio localizado que da Play (p. ej. "2,99 €"). */
    val price: StateFlow<String?> = _price.asStateFlow()

    private var details: ProductDetails? = null

    private val _setupCode = MutableStateFlow<Int?>(null)
    /** Código de conexión con Play (0 = OK); null mientras conecta. Para el laboratorio. */
    val setupCode: StateFlow<Int?> = _setupCode.asStateFlow()

    private val _purchaseEvents = MutableStateFlow<PurchaseResult?>(null)
    val purchaseEvents: StateFlow<PurchaseResult?> = _purchaseEvents.asStateFlow()

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    init {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                note("conexión ${result.responseCode} ${result.debugMessage}")
                _setupCode.value = result.responseCode
                if (result.responseCode == BillingClient.BillingResponseCode.OK) refresh()
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    /** Vuelve a preguntar a Play qué posee el usuario y el precio. También sirve de "Restaurar compra". */
    fun refresh() {
        scope.launch {
            try {
                restore()
                loadDetails()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun restore() = mutex.withLock {
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return@withLock
        var ok = false
        for (p in result.purchasesList) {
            if (PRO_LIFETIME_ID in p.products && p.purchaseState == Purchase.PurchaseState.PURCHASED && acknowledge(p)) ok = true
        }
        note("Pro para siempre = $ok")
        setOwned(ok)
    }

    private suspend fun loadDetails() {
        val result = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(PRO_LIFETIME_ID)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build()
                    )
                )
                .build()
        )
        val d = result.productDetailsList?.firstOrNull()
        if (d == null) { note("producto $PRO_LIFETIME_ID no encontrado (${result.billingResult.responseCode})"); return }
        details = d
        _price.value = d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
    }

    fun purchase(activity: Activity) {
        val d = details
        if (d == null) {
            _purchaseEvents.value = PurchaseResult.Error("")
            refresh()
            return
        }
        val params = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken?.let { params.setOfferToken(it) }
        val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params.build())).build()
        val r = client.launchBillingFlow(activity, flow)
        if (r.responseCode != BillingClient.BillingResponseCode.OK) _purchaseEvents.value = PurchaseResult.Error(r.debugMessage)
    }

    fun consumeEvent() { _purchaseEvents.value = null }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        scope.launch {
            val outcome = when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    val p = purchases?.firstOrNull { PRO_LIFETIME_ID in it.products }
                    when {
                        p == null -> PurchaseResult.Error("")
                        p.purchaseState == Purchase.PurchaseState.PENDING -> PurchaseResult.Pending
                        p.purchaseState == Purchase.PurchaseState.PURCHASED -> mutex.withLock {
                            if (acknowledge(p)) { setOwned(true); PurchaseResult.Success } else PurchaseResult.Error("")
                        }
                        else -> PurchaseResult.Error("")
                    }
                }
                BillingClient.BillingResponseCode.USER_CANCELED -> PurchaseResult.Cancelled
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> { restore(); PurchaseResult.Success }
                else -> PurchaseResult.Error(result.debugMessage)
            }
            note("resultado de compra: $outcome")
            _purchaseEvents.value = outcome
        }
    }

    private suspend fun setOwned(v: Boolean) {
        _owned.value = v
        store.setLifetimeCache(v)
    }

    private suspend fun acknowledge(p: Purchase): Boolean {
        if (p.isAcknowledged) return true
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
        return client.acknowledgePurchase(params).responseCode == BillingClient.BillingResponseCode.OK
    }
}
