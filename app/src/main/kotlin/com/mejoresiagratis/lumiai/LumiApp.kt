package com.mejoresiagratis.lumiai

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.widget.TorchWidget
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class LumiApp : Application() {
    @Inject lateinit var torch: TorchController

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        // El widget sigue al LED real (incluido "Desactivar" de Samsung) mientras vive el proceso.
        appScope.launch {
            torch.state.map { it.isOn }.distinctUntilChanged().collect { TorchWidget.updateAll(this@LumiApp, it) }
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
