package com.mejoresiagratis.lumiai

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.mejoresiagratis.lumiai.autooff.AutoOff
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.data.SettingsRepository
import com.mejoresiagratis.lumiai.data.TORCH_TIMERS_MIN
import com.mejoresiagratis.lumiai.widget.TorchWidget
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class LumiApp : Application() {
    @Inject lateinit var torch: TorchController
    @Inject lateinit var settings: SettingsRepository

    private var autoOffArmed = false

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        // El widget sigue al LED real (incluido "Desactivar" de Samsung) mientras vive el proceso.
        appScope.launch {
            torch.state.map { it.isOn }.distinctUntilChanged().collect { TorchWidget.updateAll(this@LumiApp, it) }
        }
        // Apagado automático: se arma cuando el LED lleva 2 s encendido (así los patrones por API, que
        // encienden y apagan muchas veces por segundo, no programan alarmas) y se cancela al apagarse.
        appScope.launch {
            combine(
                torch.state.map { it.isOn }.distinctUntilChanged(),
                settings.settings.map { TORCH_TIMERS_MIN[it.torchAutoOff] }.distinctUntilChanged(),
            ) { on, min -> on to min }.collectLatest { (on, min) ->
                if (on && min > 0) {
                    delay(2_000)
                    AutoOff.schedule(this@LumiApp, min)
                    autoOffArmed = true
                    torch.note("Apagado automático programado: $min min")
                } else if (autoOffArmed) {
                    AutoOff.cancel(this@LumiApp)
                    autoOffArmed = false
                    torch.note("Apagado automático cancelado")
                }
            }
        }
        publishShortcuts()
    }

    /** Accesos directos del icono. Dinámicos para que valgan también con el sufijo .v2dev. */
    private fun publishShortcuts() {
        fun shortcut(id: String, label: Int, extra: String) = ShortcutInfoCompat.Builder(this, id)
            .setShortLabel(getString(label))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut))
            .setIntent(
                Intent(this, MainActivity::class.java)
                    .setAction(Intent.ACTION_VIEW)
                    .putExtra(MainActivity.EXTRA_SHORTCUT, extra)
            )
            .build()
        runCatching {
            ShortcutManagerCompat.setDynamicShortcuts(
                this,
                listOf(
                    shortcut("torch", R.string.shortcut_torch, MainActivity.SHORTCUT_TORCH),
                    shortcut("sos", R.string.mode_sos, MainActivity.SHORTCUT_SOS),
                    shortcut("screen", R.string.mode_screen, MainActivity.SHORTCUT_SCREEN),
                ),
            )
        }
    }
}
