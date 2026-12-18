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
 * Apagado automático de la linterna (roadmap 1.1). Sin servicio en primer plano (ADR-002): una alarma
 * inexacta de AlarmManager despierta a [AutoOffReceiver], que apaga el LED si sigue encendido.
 * Inexacta a propósito: no pide SCHEDULE_EXACT_ALARM; en reposo profundo puede retrasarse unos minutos.
 */
object AutoOff {
    private const val ACTION = "com.mejoresiagratis.lumiai.action.AUTO_OFF"
    const val EXTRA_MIN = "min"

    private fun intent(context: Context, minutes: Int) = PendingIntent.getBroadcast(
        context, 1,
        Intent(context, AutoOffReceiver::class.java).setAction(ACTION).putExtra(EXTRA_MIN, minutes),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(context: Context, minutes: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + minutes * 60_000L,
            intent(context, minutes),
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(intent(context, 0))
    }
}

@AndroidEntryPoint
class AutoOffReceiver : BroadcastReceiver() {
    @Inject lateinit var torch: TorchController

    override fun onReceive(context: Context, intent: Intent) {
        val minutes = intent.getIntExtra(AutoOff.EXTRA_MIN, 0)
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
