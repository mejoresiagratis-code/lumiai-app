package com.mejoresiagratis.lumiai.ui.pro

import android.app.Activity
import androidx.lifecycle.ViewModel
import com.mejoresiagratis.lumiai.ads.AdsManager
import com.mejoresiagratis.lumiai.ads.BatchState
import com.mejoresiagratis.lumiai.monetization.BillingRepository
import com.mejoresiagratis.lumiai.monetization.Entitlement
import com.mejoresiagratis.lumiai.monetization.Entitlements
import com.mejoresiagratis.lumiai.monetization.PurchaseResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ProViewModel @Inject constructor(
    private val billing: BillingRepository,
    private val ads: AdsManager,
    entitlements: Entitlements,
) : ViewModel() {
    val entitlement: StateFlow<Entitlement> = entitlements.state
    val price: StateFlow<String?> = billing.price
    val purchase: StateFlow<PurchaseResult?> = billing.purchaseEvents
    val batch: StateFlow<BatchState> = ads.batch
    val adsReady: StateFlow<Boolean> = ads.ready

    fun buy(activity: Activity) = billing.purchase(activity)
    fun restore() = billing.refresh()
    fun consumePurchase() = billing.consumeEvent()
    fun watchBatch(activity: Activity) = ads.startBatch(activity)
    fun clearBatch() = ads.clearBatchState()
}
