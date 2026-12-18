package com.mejoresiagratis.lumiai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mejoresiagratis.lumiai.core.designsystem.Accent
import com.mejoresiagratis.lumiai.core.designsystem.ThemeMode
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.core.torch.TorchState
import com.mejoresiagratis.lumiai.data.Settings
import com.mejoresiagratis.lumiai.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repo: SettingsRepository,
    private val torch: TorchController,
) : ViewModel() {

    val settings: StateFlow<Settings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val torchState: StateFlow<TorchState> = torch.state

    fun toggleTorch() = torch.toggle(settings.value?.level ?: 100)

    /** Mientras se arrastra: cambia el LED en vivo. Al soltar: [commitLevel] lo guarda. */
    fun previewLevel(level: Int) = torch.setLevel(level)

    fun commitLevel(level: Int) {
        viewModelScope.launch { repo.setLevel(level) }
    }

    fun setScreen(kelvin: Int, brightness: Float, timer: Int) {
        viewModelScope.launch { repo.setScreen(kelvin, brightness, timer) }
    }

    fun setAccent(a: Accent) { viewModelScope.launch { repo.setAccent(a) } }
    fun setThemeMode(m: ThemeMode) { viewModelScope.launch { repo.setThemeMode(m) } }
}
