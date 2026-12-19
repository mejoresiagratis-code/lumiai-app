package com.mejoresiagratis.lumiai.ui.pro

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.R
import com.mejoresiagratis.lumiai.ads.BatchState
import com.mejoresiagratis.lumiai.core.designsystem.ExpressiveBlob
import com.mejoresiagratis.lumiai.monetization.PurchaseResult
import com.mejoresiagratis.lumiai.monetization.REWARDED_BATCH
import com.mejoresiagratis.lumiai.monetization.TEMP_PRO_MS
import com.mejoresiagratis.lumiai.ui.common.ModeHeader
import com.mejoresiagratis.lumiai.ui.common.OptionSection
import com.mejoresiagratis.lumiai.ui.common.findActivity

/** Formatea milisegundos restantes como m:ss. */
/** Minutos de Pro temporal, como Int para los plurales. */
private val TEMP_MIN: Int = (TEMP_PRO_MS / 60_000).toInt()

fun formatLeft(ms: Long): String {
    val s = (ms + 999) / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun ProScreen(onBack: () -> Unit, vm: ProViewModel = hiltViewModel()) {
    val ent by vm.entitlement.collectAsStateWithLifecycle()
    val price by vm.price.collectAsStateWithLifecycle()
    val purchase by vm.purchase.collectAsStateWithLifecycle()
    val batch by vm.batch.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    var disclose by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    BackHandler { vm.clearBatch(); onBack() }

    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeHeader(stringResource(R.string.pro_title), onBack = { vm.clearBatch(); onBack() })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                ExpressiveBlob(lobes = 8, depth = .16f, color = cs.tertiary, size = 120.dp, active = ent.proModes)
            }

            // Pro para siempre
            OptionSection(stringResource(R.string.pro_lifetime_title)) {
                if (ent.lifetime) {
                    Text(stringResource(R.string.pro_lifetime_owned), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                } else {
                    Text(stringResource(R.string.pro_lifetime_body), style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = { activity?.let(vm::buy) },
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    ) { Text(stringResource(R.string.pro_buy, price ?: "2,99 €")) }
                    TextButton(onClick = vm::restore, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.pro_restore))
                    }
                }
            }

            // Pro temporal
            if (!ent.lifetime) {
                OptionSection(pluralStringResource(R.plurals.pro_temp_title, TEMP_MIN, TEMP_MIN)) {
                    Text(pluralStringResource(R.plurals.pro_temp_body, TEMP_MIN, REWARDED_BATCH, TEMP_MIN), style = MaterialTheme.typography.bodyMedium)
                    if (ent.tempLeftMs > 0) {
                        Text(
                            stringResource(R.string.pro_temp_left, formatLeft(ent.tempLeftMs)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (ent.batchDone > 0) {
                        Text(
                            stringResource(R.string.pro_batch_progress, ent.batchDone, REWARDED_BATCH),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    val playing = batch as? BatchState.Playing
                    FilledTonalButton(
                        onClick = { disclose = true },
                        enabled = playing == null,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    ) {
                        Text(
                            if (playing != null) stringResource(R.string.pro_batch_playing, playing.n, REWARDED_BATCH)
                            else pluralStringResource(R.plurals.pro_batch_start, REWARDED_BATCH - ent.batchDone, REWARDED_BATCH - ent.batchDone)
                        )
                    }
                    when (batch) {
                        BatchState.Unlocked -> Text(stringResource(R.string.pro_batch_unlocked), color = cs.primary, modifier = Modifier.padding(top = 6.dp))
                        BatchState.Unavailable -> Text(stringResource(R.string.pro_batch_unavailable), color = cs.error, modifier = Modifier.padding(top = 6.dp))
                        else -> Unit
                    }
                }
            }
            Text(stringResource(R.string.pro_note_ads), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }

    if (disclose) {
        AlertDialog(
            onDismissRequest = { disclose = false },
            title = { Text(pluralStringResource(R.plurals.pro_disclose_title, REWARDED_BATCH - ent.batchDone, REWARDED_BATCH - ent.batchDone)) },
            text = { Text(pluralStringResource(R.plurals.pro_disclose_body, REWARDED_BATCH - ent.batchDone, REWARDED_BATCH - ent.batchDone, TEMP_MIN)) },
            confirmButton = {
                TextButton(onClick = { disclose = false; activity?.let(vm::watchBatch) }) { Text(stringResource(R.string.pro_disclose_go)) }
            },
            dismissButton = { TextButton(onClick = { disclose = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    purchase?.let { r ->
        val msg = when (r) {
            PurchaseResult.Success -> stringResource(R.string.pro_buy_ok)
            PurchaseResult.Pending -> stringResource(R.string.pro_buy_pending)
            PurchaseResult.Cancelled -> null
            is PurchaseResult.Error -> stringResource(R.string.pro_buy_error)
        }
        if (msg == null) vm.consumePurchase() else AlertDialog(
            onDismissRequest = vm::consumePurchase,
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = vm::consumePurchase) { Text(stringResource(R.string.ok)) } },
        )
    }
}
