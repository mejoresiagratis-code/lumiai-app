package com.mejoresiagratis.lumiai.autooff

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.mejoresiagratis.lumiai.core.torch.TorchController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Apagado automático de la linterna (roadmap 1.1). Sin servicio en primer plano (ADR-002) y sin
 * SCHEDULE_EXACT_ALARM: alarmas inexactas que se acercan al objetivo por mitades. Android puede retrasar
 * una alarma inexacta hasta el 75 % de su espera (visto en el emulador: 5 min → hasta 8 min 45 s), así que
 * cada salto pide el 55 % de lo que falta y nunca se pasa; cuando faltan menos de 30 s, [AutoOffReceiver]
 * apaga el LED. En Doze profundo el sistema limita estas alarmas y puede llegar algo tarde.
 */
object AutoOff {
    private const val ACTION = "com.mejoresiagratis.lumiai.action.AUTO_OFF"
    const val EXTRA_MIN = "min"
    const val EXTRA_TARGET = "target"
    const val FINAL_MS = 30_000L

    private fun intent(context: Context, minutes: Int, target: Long) = PendingIntent.getBroadcast(
        context, 1,
        Intent(context, AutoOffReceiver::class.java).setAction(ACTION)
            .putExtra(EXTRA_MIN, minutes).putExtra(EXTRA_TARGET, target),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Programa el apagado dentro de [minutes] minutos. */
    fun schedule(context: Context, minutes: Int) =
        scheduleStep(context, minutes, SystemClock.elapsedRealtime() + minutes * 60_000L)

    /** Siguiente salto hacia [target] (elapsedRealtime). */
    fun scheduleStep(context: Context, minutes: Int, target: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = SystemClock.elapsedRealtime()
        am.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            now + nextDelay(target - now),
            intent(context, minutes, target),
        )
    }

    /** Espera del siguiente salto: 55 % de lo que falta (con el retraso máximo del 75 % llega al 96 %). */
    fun nextDelay(remainingMs: Long): Long = (remainingMs * 0.55).toLong().coerceAtLeast(1_000)

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(intent(context, 0, 0))
    }
}

@AndroidEntryPoint
class AutoOffReceiver : BroadcastReceiver() {
    @Inject lateinit var torch: TorchController

    override fun onReceive(context: Context, intent: Intent) {
        val minutes = intent.getIntExtra(AutoOff.EXTRA_MIN, 0)
        val remaining = intent.getLongExtra(AutoOff.EXTRA_TARGET, 0) - SystemClock.elapsedRealtime()
        if (remaining > AutoOff.FINAL_MS) {
            AutoOff.scheduleStep(context, minutes, SystemClock.elapsedRealtime() + remaining)
            return
        }
        val pending = goAsync()
        scope.launch {
            try {
                // Con el proceso recién arrancado, TorchCallback tarda unos ms en dar el estado real.
                val on = withTimeoutOrNull(1_500) { torch.state.first { it.isOn } } != null
                if (on) {
                    torch.note("Apagado automático: $minutes min")
                    torch.off()
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
}
