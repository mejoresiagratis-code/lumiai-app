package com.mejoresiagratis.lumiai.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.BuildConfig
import com.mejoresiagratis.lumiai.MainViewModel
import com.mejoresiagratis.lumiai.R
import com.mejoresiagratis.lumiai.ads.BannerAd
import com.mejoresiagratis.lumiai.ui.pro.formatLeft
import com.mejoresiagratis.lumiai.Route
import com.mejoresiagratis.lumiai.core.designsystem.ExpressiveBlob
import com.mejoresiagratis.lumiai.core.designsystem.WavySlider
import com.mejoresiagratis.lumiai.core.torch.TorchFailure
import kotlin.math.roundToInt

private data class ModeCard(
    val lobes: Int,
    /** Profundidad de los lóbulos, la misma del mockup elegido. */
    val depth: Float,
    @StringRes val title: Int,
    @StringRes val desc: Int,
    val pro: Boolean,
    /** null = aún no disponible (llega en una actualización, docs/PLAN.md §6). */
    val route: Route? = null,
    /** Modo de la última actualización: lleva la etiqueta "Nuevo" (docs/MODOS.md). */
    val isNew: Boolean = false,
)

private val modes = listOf(
    ModeCard(4, .18f, R.string.mode_screen, R.string.mode_screen_desc, false, Route.SCREEN),
    ModeCard(3, .20f, R.string.mode_sos, R.string.mode_sos_desc, false, Route.SOS),
    ModeCard(12, .10f, R.string.mode_strobe, R.string.mode_strobe_desc, true, Route.STROBE),
    ModeCard(6, .14f, R.string.mode_morse, R.string.mode_morse_desc, true, Route.MORSE, isNew = true),
    ModeCard(5, .22f, R.string.mode_beacon, R.string.mode_beacon_desc, true),
    ModeCard(2, .12f, R.string.mode_led, R.string.mode_led_desc, true),
    ModeCard(10, .08f, R.string.mode_music, R.string.mode_music_desc, true),
    ModeCard(7, .12f, R.string.mode_sound, R.string.mode_sound_desc, true),
)

/** Una fila del listado: tarjeta de modo o hueco de banner (cada 3 tarjetas, docs/MODOS.md). */
private sealed interface HomeItem {
    data class Mode(val card: ModeCard) : HomeItem
    data class Ad(val n: Int) : HomeItem
}

private val rows: List<HomeItem> = buildList {
    modes.forEachIndexed { i, m ->
        add(HomeItem.Mode(m))
        if ((i + 1) % 3 == 0 && i != modes.lastIndex) add(HomeItem.Ad(i))
    }
}

@Composable
fun HomeScreen(vm: MainViewModel, onOpen: (Route) -> Unit) {
    val torch by vm.torchState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val savedLevel = settings?.level ?: 100
    var dragLevel by remember(savedLevel) { mutableFloatStateOf(savedLevel / 100f) }
    val ent by vm.entitlement.collectAsStateWithLifecycle()
    val banners by vm.showBanners.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme

    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                top = WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 8.dp,
                bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 16.dp,
                start = 16.dp, end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("LumiAI", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onOpen(Route.PRO) }) {
                        Text(
                            when {
                                ent.lifetime -> stringResource(R.string.pro)
                                ent.tempLeftMs > 0 -> stringResource(R.string.pro) + " · " + formatLeft(ent.tempLeftMs)
                                else -> stringResource(R.string.get_pro)
                            },
                            color = cs.tertiary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(onClick = { onOpen(Route.SETTINGS) }) { Text(stringResource(R.string.settings)) }
                }
            }
            item {
                val stateText = when {
                    !torch.hasFlash || torch.failure == TorchFailure.NO_FLASH -> stringResource(R.string.torch_no_flash)
                    !torch.available -> stringResource(R.string.torch_unavailable)
                    torch.failure != null -> stringResource(R.string.torch_error)
                    torch.isOn -> stringResource(R.string.torch_on)
                    else -> stringResource(R.string.torch_off)
                }
                val title = stringResource(R.string.torch)
                Surface(
                    color = if (torch.isOn) cs.primary else cs.surfaceContainerHigh,
                    contentColor = if (torch.isOn) cs.onPrimary else cs.onSurface,
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Switch) { vm.toggleTorch() }
                                .semantics { contentDescription = title; stateDescription = stateText },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExpressiveBlob(
                                lobes = 9,
                                depth = .12f,
                                color = if (torch.isOn) cs.onPrimary else cs.primary,
                                size = 64.dp,
                                active = torch.isOn,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(title, style = MaterialTheme.typography.labelLarge)
                                Text(stateText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (torch.supportsStrength) {
                            val shown = pct(dragLevel)
                            Text(
                                stringResource(R.string.intensity) + " · " + stringResource(R.string.intensity_value, shown),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            WavySlider(
                                value = dragLevel,
                                onValueChange = { dragLevel = it.coerceAtLeast(0.01f); vm.previewLevel(pct(dragLevel)) },
                                onValueChangeFinished = { vm.commitLevel(pct(dragLevel)) },
                                activeColor = if (torch.isOn) cs.onPrimary else cs.primary,
                                inactiveColor = (if (torch.isOn) cs.onPrimary else cs.onSurface).copy(alpha = 0.25f),
                                thumbColor = if (torch.isOn) cs.onPrimary else cs.onSurface,
                                label = stringResource(R.string.intensity),
                            )
                        } else {
                            Text(stringResource(R.string.intensity_not_supported), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            items(rows) { row ->
                when (row) {
                    is HomeItem.Mode -> ModeRow(row.card, locked = row.card.pro && !ent.proModes, onOpen = onOpen)
                    is HomeItem.Ad -> BannerAd(visible = banners)
                }
            }
            if (BuildConfig.DEBUG) {
                item { LabRow { onOpen(Route.LAB) } }
            }
        }
    }
}

private fun pct(f: Float) = (f * 100).roundToInt().coerceIn(1, 100)

@Composable
private fun ModeRow(card: ModeCard, locked: Boolean, onOpen: (Route) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val route = card.route
    Surface(
        color = cs.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (route != null) Modifier.clickable { onOpen(route) } else Modifier),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ExpressiveBlob(lobes = card.lobes, depth = card.depth, color = cs.primary, size = 44.dp, active = false)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(card.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (card.pro) Badge(stringResource(R.string.pro), cs.tertiary, cs.onTertiary)
                    if (card.isNew) Badge(stringResource(R.string.badge_new), cs.primary, cs.onPrimary)
                }
                Text(stringResource(card.desc), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            if (route == null) {
                Text(stringResource(R.string.coming_soon), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            } else {
                Text(
                    if (locked) stringResource(R.string.unlock) else "›",
                    style = if (locked) MaterialTheme.typography.labelMedium else MaterialTheme.typography.headlineSmall,
                    color = if (locked) cs.tertiary else cs.primary,
                )
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
    Spacer(Modifier.width(6.dp))
    Surface(color = color, contentColor = content, shape = RoundedCornerShape(6.dp)) {
        Text(text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
    }
}

@Composable
private fun LabRow(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.secondaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.lab), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.lab_desc), style = MaterialTheme.typography.bodySmall)
        }
    }
}
