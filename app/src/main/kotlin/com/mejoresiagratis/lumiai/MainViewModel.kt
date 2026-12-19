package com.mejoresiagratis.lumiai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mejoresiagratis.lumiai.core.designsystem.Accent
import com.mejoresiagratis.lumiai.core.designsystem.ThemeMode
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.core.torch.TorchState
import com.mejoresiagratis.lumiai.data.Settings
import com.mejoresiagratis.lumiai.data.SettingsRepository
import com.mejoresiagratis.lumiai.ads.AdsManager
import com.mejoresiagratis.lumiai.monetization.Entitlement
import com.mejoresiagratis.lumiai.monetization.Entitlements
import com.mejoresiagratis.lumiai.monetization.MonetizationStore
import kotlinx.coroutines.flow.combine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

val FREE_ACCENTS = setOf(Accent.AMBER, Accent.DYNAMIC)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repo: SettingsRepository,
    private val torch: TorchController,
    entitlements: Entitlements,
    val ads: AdsManager,
    monetization: MonetizationStore,
) : ViewModel() {

    val entitlement: StateFlow<Entitlement> = entitlements.state

    /** Banners: AdMob listo (consentimiento dado) y sin Pro para siempre. */
    val showBanners: StateFlow<Boolean> = combine(ads.ready, entitlements.state) { r, e -> r && e.showAds }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch { monetization.countLaunch() }
    }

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

    fun setTorchAutoOff(index: Int) {
        viewModelScope.launch { repo.setTorchAutoOff(index) }
    }

    fun setStrobe(hz: Int, duty: Int, source: Int) {
        viewModelScope.launch { repo.setStrobe(hz, duty, source) }
    }

    fun setMorse(text: String, wpm: Int, repeat: Boolean, source: Int) {
        viewModelScope.launch { repo.setMorse(text, wpm, repeat, source) }
    }

    fun setStrobeWarned() {
        viewModelScope.launch { repo.setStrobeWarned() }
    }

    /** Ámbar y Dinámico son gratis; el resto de acentos, con Pro para siempre (plan §4). */
    fun setAccent(a: Accent): Boolean {
        if (a !in FREE_ACCENTS && !entitlement.value.lifetime) return false
        viewModelScope.launch { repo.setAccent(a) }
        return true
    }
    fun setThemeMode(m: ThemeMode) { viewModelScope.launch { repo.setThemeMode(m) } }
}
