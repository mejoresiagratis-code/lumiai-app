package com.mejoresiagratis.lumiai.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.mejoresiagratis.lumiai.R
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.core.torch.TorchState
import com.mejoresiagratis.lumiai.data.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Tile de ajustes rápidos. Refleja el estado REAL del LED (TorchCallback), así que se mantiene
 * coherente con el tile de linterna de Samsung y con su notificación/Now Bar.
 */
@AndroidEntryPoint
class TorchTileService : TileService() {
    @Inject lateinit var torch: TorchController
    @Inject lateinit var settings: SettingsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listening: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        listening?.cancel()
        listening = scope.launch { torch.state.collect { render(it) } }
    }

    override fun onStopListening() {
        listening?.cancel()
        listening = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val level = settings.settings.first().level
            torch.toggle(level)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun render(s: TorchState) {
        val tile = qsTile ?: return
        tile.state = when {
            !s.hasFlash || !s.available -> Tile.STATE_UNAVAILABLE
            s.isOn -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.label = getString(R.string.torch)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(if (s.isOn) R.string.torch_on else R.string.torch_off)
        }
        tile.updateTile()
    }
}
