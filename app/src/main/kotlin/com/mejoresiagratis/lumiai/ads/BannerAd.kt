package com.mejoresiagratis.lumiai.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.mejoresiagratis.lumiai.BuildConfig

/**
 * Banner adaptativo anclado. Solo se pinta si AdMob está listo (consentimiento) y el usuario no
 * tiene Pro para siempre; si no, no ocupa espacio.
 */
@Composable
fun BannerAd(visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible || BuildConfig.ADMOB_BANNER.isEmpty()) return
    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp - 32
    val view = remember(widthDp) {
        AdView(context).apply {
            adUnitId = BuildConfig.ADMOB_BANNER
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
            loadAd(AdRequest.Builder().build())
        }
    }
    DisposableEffect(view) { onDispose { view.destroy() } }
    AndroidView(factory = { view }, modifier = modifier.fillMaxWidth())
}
