package com.mejoresiagratis.lumiai.monetization

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/** Qué tiene desbloqueado el usuario ahora mismo. */
data class Entitlement(
    val lifetime: Boolean = false,
    /** Milisegundos que quedan de Pro temporal (0 si no hay). */
    val tempLeftMs: Long = 0,
    /** Vídeos vistos de la tanda en curso. */
    val batchDone: Int = 0,
) {
    /** Modos Pro abiertos: Pro para siempre o Pro temporal activo. */
    val proModes: Boolean get() = lifetime || tempLeftMs > 0
    /** Anuncios: siempre salvo con Pro para siempre (el temporal NO quita anuncios). */
    val showAds: Boolean get() = !lifetime
}

@Singleton
class Entitlements @Inject constructor(
    billing: BillingRepository,
    store: MonetizationStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000)
        }
    }

    val state: StateFlow<Entitlement> = combine(billing.owned, store.prefs, ticker) { owned, p, now ->
        val freshBatch = now - p.batchAt < BATCH_PROGRESS_TTL_MS
        Entitlement(
            lifetime = owned ?: p.lifetimeCache,
            tempLeftMs = (p.tempUntil - now).coerceAtLeast(0),
            batchDone = if (freshBatch) p.batchDone else 0,
        )
    }.stateIn(scope, SharingStarted.Eagerly, Entitlement())
}
