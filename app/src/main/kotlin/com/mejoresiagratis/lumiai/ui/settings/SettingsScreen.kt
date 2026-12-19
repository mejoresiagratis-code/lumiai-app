package com.mejoresiagratis.lumiai.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.remember
import androidx.core.content.pm.PackageInfoCompat
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.BuildConfig
import com.mejoresiagratis.lumiai.FREE_ACCENTS
import com.mejoresiagratis.lumiai.MainViewModel
import com.mejoresiagratis.lumiai.ui.common.findActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.mejoresiagratis.lumiai.R
import com.mejoresiagratis.lumiai.data.TORCH_TIMERS_MIN
import com.mejoresiagratis.lumiai.core.designsystem.Accent
import com.mejoresiagratis.lumiai.core.designsystem.ConnectedChoice
import com.mejoresiagratis.lumiai.core.designsystem.ThemeMode

private fun accentName(a: Accent) = when (a) {
    Accent.AMBER -> R.string.accent_amber
    Accent.CYAN -> R.string.accent_cyan
    Accent.CORAL -> R.string.accent_coral
    Accent.LIME -> R.string.accent_lime
    Accent.VIOLET -> R.string.accent_violet
    Accent.DYNAMIC -> R.string.accent_dynamic
}

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, onPro: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    val ent by vm.entitlement.collectAsStateWithLifecycle()
    val privacyOptions by vm.ads.privacyOptionsRequired.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val accents = Accent.entries.filter { it != Accent.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }

    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← " + stringResource(R.string.back)) }
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }
            Section(stringResource(R.string.torch_auto_off)) {
                Column {
                    ConnectedChoice(
                        options = TORCH_TIMERS_MIN.map {
                            if (it == 0) stringResource(R.string.screen_timer_never) else stringResource(R.string.minutes_short, it)
                        },
                        selected = s.torchAutoOff,
                        onSelect = vm::setTorchAutoOff,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.torch_auto_off_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
            Section(stringResource(R.string.theme)) {
                ConnectedChoice(
                    options = listOf(
                        stringResource(R.string.theme_light),
                        stringResource(R.string.theme_dark),
                        stringResource(R.string.theme_system),
                    ),
                    selected = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM).indexOf(s.themeMode),
                    onSelect = { vm.setThemeMode(listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)[it]) },
                )
            }
            Section(stringResource(R.string.accent) + " · " + stringResource(accentName(s.accent))) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    accents.forEach { a ->
                        val name = stringResource(accentName(a))
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .then(if (a == s.accent) Modifier.border(3.dp, cs.onSurface, CircleShape) else Modifier)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(a.seed)
                                .clickable(role = Role.RadioButton) { if (!vm.setAccent(a)) onPro() }
                                .semantics {
                                    contentDescription = if (a in FREE_ACCENTS || ent.lifetime) name else "$name, Pro"
                                    selected = a == s.accent
                                }
                        )
                    }
                }
            }
            if (!ent.lifetime) {
                Text(stringResource(R.string.accent_pro_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Section(stringResource(R.string.pro_title)) {
                TextButton(onClick = onPro) {
                    Text(stringResource(if (ent.lifetime) R.string.pro_lifetime_owned else R.string.get_pro))
                }
            }
            Section(stringResource(R.string.privacy)) {
                Column {
                    if (privacyOptions) {
                        TextButton(onClick = { context.findActivity()?.let(vm.ads::showPrivacyOptions) }) {
                            Text(stringResource(R.string.privacy_options))
                        }
                    }
                    if (BuildConfig.PRIVACY_URL.isNotEmpty()) {
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_URL)))
                        }) { Text(stringResource(R.string.privacy_policy)) }
                    }
                    Text(
                        stringResource(R.string.version_label, remember(context) { installedVersion(context) }),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }
}

/**
 * Versión real de la app instalada, leída del sistema (versionName y versionCode con los que se
 * compiló este paquete), p. ej. "2.1.0 (507990)". Si el sistema no responde, la de BuildConfig.
 */
internal fun installedVersion(context: Context): String = runCatching {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION") pm.getPackageInfo(context.packageName, 0)
    }
    "${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})"
}.getOrElse { "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})" }

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(color = cs.surfaceContainer, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
