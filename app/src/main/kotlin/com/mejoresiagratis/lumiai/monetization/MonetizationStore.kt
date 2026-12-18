package com.mejoresiagratis.lumiai.monetization

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class MonetizationPrefs(
    /** Copia local de "tiene Pro para siempre" para pintar bien al arrancar; Play manda. */
    val lifetimeCache: Boolean = false,
    /** Fin del Pro temporal (reloj de pared, ms). */
    val tempUntil: Long = 0,
    /** Vídeos ya vistos de la tanda en curso (0..[REWARDED_BATCH]). */
    val batchDone: Int = 0,
    /** Cuándo se vio el último vídeo de la tanda: el progreso caduca a los [BATCH_PROGRESS_TTL_MS]. */
    val batchAt: Long = 0,
    /** Número de arranques de la app: sin intersticiales en la primera sesión. */
    val launches: Int = 0,
)

/** Una tanda = 3 vídeos recompensados seguidos con un toque; da [TEMP_PRO_MS] de modos Pro. */
const val REWARDED_BATCH = 3
const val TEMP_PRO_MS = 5 * 60_000L
const val BATCH_PROGRESS_TTL_MS = 30 * 60_000L

@Singleton
class MonetizationStore @Inject constructor(private val store: DataStore<Preferences>) {
    private val kLifetime = booleanPreferencesKey("pro_lifetime_cache")
    private val kTempUntil = longPreferencesKey("pro_temp_until")
    private val kBatchDone = intPreferencesKey("rewarded_batch_done")
    private val kBatchAt = longPreferencesKey("rewarded_batch_at")
    private val kLaunches = intPreferencesKey("launches")

    val prefs: Flow<MonetizationPrefs> = store.data.map { p ->
        MonetizationPrefs(
            lifetimeCache = p[kLifetime] ?: false,
            tempUntil = p[kTempUntil] ?: 0,
            batchDone = p[kBatchDone] ?: 0,
            batchAt = p[kBatchAt] ?: 0,
            launches = p[kLaunches] ?: 0,
        )
    }

    suspend fun setLifetimeCache(v: Boolean) = store.edit { it[kLifetime] = v }

    suspend fun countLaunch() = store.edit { it[kLaunches] = (it[kLaunches] ?: 0) + 1 }

    /** Suma un vídeo a la tanda. Al completar [REWARDED_BATCH], concede el Pro temporal y reinicia. */
    suspend fun addRewardedView(now: Long): Boolean {
        var unlocked = false
        store.edit {
            val fresh = now - (it[kBatchAt] ?: 0) < BATCH_PROGRESS_TTL_MS
            val done = (if (fresh) it[kBatchDone] ?: 0 else 0) + 1
            if (done >= REWARDED_BATCH) {
                it[kTempUntil] = now + TEMP_PRO_MS
                it[kBatchDone] = 0
                unlocked = true
            } else {
                it[kBatchDone] = done
            }
            it[kBatchAt] = now
        }
        return unlocked
    }
}
