package com.mejoresiagratis.lumiai.ui.lab

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mejoresiagratis.lumiai.BuildConfig
import com.mejoresiagratis.lumiai.Route
import com.mejoresiagratis.lumiai.ads.AdsManager
import com.mejoresiagratis.lumiai.core.torch.FlashPattern
import com.mejoresiagratis.lumiai.core.torch.LevelScale
import com.mejoresiagratis.lumiai.core.torch.PatternRunner
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.core.torch.TorchEvent
import com.mejoresiagratis.lumiai.monetization.BillingRepository
import com.mejoresiagratis.lumiai.monetization.Entitlements
import com.mejoresiagratis.lumiai.widget.TorchWidget
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

data class GuidedState(
    val running: Boolean = false,
    val index: Int = 0,
    /** El paso automático actual está midiendo. */
    val busy: Boolean = false,
    val results: Map<String, StepResult> = emptyMap(),
    val finished: Boolean = false,
    val savedTo: String? = null,
)

/**
 * Prueba guiada de la 1.0 (solo APK de laboratorio). Ejecuta solos los pasos medibles y pregunta Sí/No
 * en los que hace falta mirar el móvil. Al acabar genera un informe con resultados + registro completo.
 */
@HiltViewModel
class GuidedTestViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    val torch: TorchController,
    private val runner: PatternRunner,
    private val ads: AdsManager,
    private val billing: BillingRepository,
    private val entitlements: Entitlements,
) : ViewModel() {

    private val _state = MutableStateFlow(GuidedState())
    val state: StateFlow<GuidedState> = _state.asStateFlow()

    private val events = mutableListOf<TorchEvent>()
    private var startedAt = 0L
    private var job: Job? = null

    init {
        viewModelScope.launch { torch.events.collect { e -> synchronized(events) { events += e } } }
    }

    val steps: List<GuidedStep> = buildSteps()

    fun start() {
        job?.cancel()
        startedAt = System.currentTimeMillis()
        torch.note("══ Prueba guiada 1.0: inicio ══")
        _state.value = GuidedState(running = true)
        runCurrent()
    }

    fun answer(yes: Boolean?, note: String) {
        val st = _state.value
        val step = steps.getOrNull(st.index) ?: return
        val verdict = when {
            yes == null -> Verdict.SKIP
            step.expectYes == null -> Verdict.INFO
            yes == step.expectYes -> Verdict.PASS
            else -> Verdict.FAIL
        }
        val detail = (if (yes == null) "saltado" else if (yes) "Sí" else "No") + (if (note.isNotBlank()) " · nota: $note" else "")
        record(step, StepResult(verdict, detail))
        next()
    }

    fun skipAuto() {
        job?.cancel()
        steps.getOrNull(_state.value.index)?.let { record(it, StepResult(Verdict.SKIP, "saltado")) }
        _state.update { it.copy(busy = false) }
        next()
    }

    fun abort() {
        job?.cancel()
        runner.stop()
        torch.note("══ Prueba guiada: cancelada ══")
        _state.update { it.copy(running = false, busy = false, finished = true) }
    }

    private fun record(step: GuidedStep, r: StepResult) {
        torch.note("Paso ${step.id} ${r.verdict.icon} ${step.title}: ${r.detail}")
        _state.update { it.copy(results = it.results + (step.id to r)) }
    }

    private fun next() {
        val i = _state.value.index + 1
        if (i >= steps.size) {
            torch.note("══ Prueba guiada 1.0: fin ══")
            _state.update { it.copy(index = i, running = false, finished = true) }
        } else {
            _state.update { it.copy(index = i) }
            runCurrent()
        }
    }

    private fun runCurrent() {
        val step = steps[_state.value.index]
        val auto = step.auto ?: return
        job = viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val r = try {
                auto(this@GuidedTestViewModel)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                StepResult(Verdict.FAIL, "excepción ${e.javaClass.simpleName}: ${e.message}")
            }
            _state.update { it.copy(busy = false) }
            record(step, r)
            delay(400)
            next()
        }
    }

    // ---------- Medidas ----------

    /** Espera a que el estado del LED sea [on]; devuelve ms o null si no llega en [timeoutMs]. */
    private suspend fun waitTorch(on: Boolean, timeoutMs: Long = 1500): Long? {
        val t = SystemClock.elapsedRealtime()
        return withTimeoutOrNull(timeoutMs) { torch.state.first { it.isOn == on }; SystemClock.elapsedRealtime() - t }
    }

    /** Ejecuta [pattern] [ms] y mide el ritmo real contra el esperado. */
    private suspend fun measurePattern(pattern: FlashPattern, ms: Long): StepResult {
        val stamps = mutableListOf<Pair<Long, Long>>() // (momento, duración esperada del paso anterior)
        var last: FlashPattern.Step? = null
        runner.start(pattern, level = 100) { step ->
            val now = SystemClock.elapsedRealtime()
            last?.let { stamps += now to it.ms }
            last = step
        }
        val route = if (runner.prefersCameraSession && runner.hasCameraPermission()) "sesión de cámara" else "API de linterna"
        delay(ms)
        runner.stop()
        val freed = withTimeoutOrNull(2500) { torch.state.first { it.available && !it.isOn } } != null
        if (stamps.size < 4) return StepResult(Verdict.FAIL, "vía $route: solo ${stamps.size} pasos en ${ms} ms")
        val errors = stamps.zipWithNext { a, b -> abs((b.first - a.first) - b.second) }
        val avg = errors.average().toInt()
        val max = errors.maxOrNull() ?: 0
        val verdict = when {
            !freed -> Verdict.FAIL
            avg > 25 || max > 80 -> Verdict.WARN
            else -> Verdict.PASS
        }
        return StepResult(
            verdict,
            "vía $route · ${stamps.size} pasos · error medio ${avg} ms, máx ${max} ms · " +
                (if (freed) "linterna libre y apagada al parar" else "la linterna NO quedó libre/apagada tras 2,5 s"),
        )
    }

    private fun buildSteps(): List<GuidedStep> = listOf(
        GuidedStep("A1", "Dispositivo y flash", "Comprobando el hardware…", auto = {
            val s = torch.state.value
            StepResult(
                if (s.hasFlash) Verdict.PASS else Verdict.FAIL,
                "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), " +
                    "flash=${s.hasFlash}, niveles=${s.maxLevel}, patrones por " +
                    (if (runner.prefersCameraSession) "sesión de cámara (Samsung)" else "API de linterna"),
            )
        }),
        GuidedStep("A2", "Encender (API de linterna)", "Encendiendo la linterna…", auto = {
            if (torch.state.value.isOn) { torch.off(); waitTorch(false) }
            torch.on(100)
            val ms = waitTorch(true)
            if (ms == null) StepResult(Verdict.FAIL, "el sistema no confirmó el encendido en 1,5 s")
            else StepResult(Verdict.PASS, "confirmado por el sistema en $ms ms")
        }),
        GuidedStep("M1", "Una sola notificación",
            "La linterna está encendida. Baja la cortina de notificaciones: ¿ves SOLO la de Samsung (o la tarjeta de la Now Bar) y ninguna de LumiAI?"),
        GuidedStep("A3", "Apagar", "Apagando…", auto = {
            torch.off()
            val ms = waitTorch(false)
            if (ms == null) StepResult(Verdict.FAIL, "el sistema no confirmó el apagado") else StepResult(Verdict.PASS, "confirmado en $ms ms")
        }),
        GuidedStep("A4", "Intensidad", "Apunta el LED a una pared blanca a 1 m (no lo mires directo): cada nivel dura 1,5 s y al final alterna mínimo ↔ máximo 3 veces…", auto = {
            val max = torch.state.value.maxLevel
            if (max <= 1 || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                StepResult(Verdict.INFO, "este móvil no permite intensidad")
            } else {
                val ok = mutableListOf<Int>()
                torch.on(1)
                waitTorch(true)
                for (lvl in 1..max) {
                    torch.setLevel(LevelScale.toLogical(lvl, max))
                    val got = withTimeoutOrNull(1200) { torch.state.first { it.level == lvl } } != null
                    if (got) ok += lvl
                    delay(1_500)
                }
                repeat(3) {
                    torch.setLevel(LevelScale.toLogical(1, max)); delay(1_000)
                    torch.setLevel(100); delay(1_000)
                }
                torch.off()
                waitTorch(false)
                StepResult(if (ok.size == max) Verdict.PASS else Verdict.WARN, "niveles confirmados ${ok.joinToString()} de $max")
            }
        }),
        GuidedStep("M2", "Intensidad visible", "En la pared, ¿se notó la diferencia entre mínimo y máximo al alternar? (Entre niveles seguidos la diferencia puede ser pequeña: es el hardware.)"),
        GuidedStep("A5", "Permiso de cámara", "Comprobando…", auto = {
            when {
                !runner.prefersCameraSession -> StepResult(Verdict.INFO, "no es Samsung: patrones por API de linterna")
                runner.hasCameraPermission() -> StepResult(Verdict.PASS, "concedido: patrones por sesión de cámara")
                else -> StepResult(Verdict.WARN, "sin permiso: los patrones irán por API de linterna (la notificación parpadeará). Concédelo desde SOS")
            }
        }),
        GuidedStep("A6", "SOS medido (6 s)", "Mira la notificación de Samsung mientras dura el SOS…", auto = {
            measurePattern(FlashPattern.sos(200), 6_000)
        }),
        GuidedStep("M3", "Sin parpadeo de Samsung", "Durante el SOS, ¿la notificación/tarjeta de linterna de Samsung parpadeó?", expectYes = false),
        GuidedStep("M4", "Punto verde", "¿Viste el punto verde de cámara durante el SOS? (solo informativo)", expectYes = null),
        GuidedStep("A7", "Estrobo 8 Hz medido (4 s)", "Mira el LED…", auto = {
            measurePattern(FlashPattern.strobe(8f), 4_000)
        }),
        GuidedStep("M5", "Estrobo regular", "¿El estrobo fue regular, sin saltos ni pausas?"),
        GuidedStep("A8", "Desactivar de Samsung", "Ahora enciendo la linterna. Baja la cortina y pulsa \"Desactivar\" en la notificación de Samsung (tienes 30 s).",
            needsAction = true, auto = {
                if (!runner.prefersCameraSession) return@GuidedStep StepResult(Verdict.INFO, "no es Samsung: no hay botón Desactivar que probar")
                torch.on(100)
                waitTorch(true)
                val ms = waitTorch(false, 30_000)
                if (ms == null) { torch.off(); StepResult(Verdict.FAIL, "no se detectó el apagado desde Samsung en 30 s") }
                else StepResult(Verdict.PASS, "la app lo detectó (${ms / 1000.0} s desde que se encendió)")
            }),
        GuidedStep("A9", "Accesos directos", "Comprobando…", auto = {
            val n = ShortcutManagerCompat.getDynamicShortcuts(context).size
            StepResult(if (n == 3) Verdict.PASS else Verdict.FAIL, "$n accesos directos publicados (esperados 3)")
        }),
        GuidedStep("A10", "Widget", "Si no lo tienes, añade el widget \"LumiAI\" al escritorio y vuelve (espero 60 s).",
            needsAction = true, auto = {
                val cn = ComponentName(context, TorchWidget::class.java)
                val mgr = AppWidgetManager.getInstance(context)
                val n = withTimeoutOrNull(60_000) {
                    var c = mgr.getAppWidgetIds(cn).size
                    while (c == 0) { delay(1_000); c = mgr.getAppWidgetIds(cn).size }
                    c
                } ?: 0
                StepResult(if (n > 0) Verdict.PASS else Verdict.WARN, if (n > 0) "$n widget(s) en el escritorio" else "no se añadió ningún widget en 60 s")
            }),
        GuidedStep("M6", "Widget funciona", "Sal al escritorio, toca el widget de LumiAI dos veces y vuelve. ¿Encendió y apagó, y cambió de color?"),
        GuidedStep("M7", "Tile de ajustes rápidos", "Añade el acceso \"LumiAI\" al panel rápido y úsalo junto al de Samsung. ¿Los dos marcan siempre lo mismo?"),
        GuidedStep("A11", "Anuncios", "Esperando a que carguen los anuncios (hasta 20 s)…", auto = {
            withTimeoutOrNull(20_000) { while (!(ads.rewardedLoaded && (ads.interstitialLoaded || BuildConfig.ADMOB_INTERSTITIAL.isEmpty()))) delay(500) }
            val e = entitlements.state.value
            val d = ads.diagnostics()
            when {
                !e.showAds -> StepResult(Verdict.INFO, "Pro para siempre: sin anuncios · $d")
                ads.rewardedLoaded -> StepResult(Verdict.PASS, d)
                else -> StepResult(Verdict.FAIL, d)
            }
        }),
        GuidedStep("A12", "Compras (Play Billing)", "Conectando con Google Play…", auto = {
            withTimeoutOrNull(10_000) { billing.setupCode.first { it != null } }
            withTimeoutOrNull(5_000) { billing.price.first { it != null } }
            val code = billing.setupCode.value
            val price = billing.price.value
            val owned = billing.owned.value
            val installer = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
                else @Suppress("DEPRECATION") context.packageManager.getInstallerPackageName(context.packageName)
            }.getOrNull() ?: "desconocido"
            StepResult(
                when { code != 0 -> Verdict.FAIL; price == null -> Verdict.WARN; else -> Verdict.PASS },
                "conexión=$code · pro_lifetime " + (price?.let { "encontrado a $it" } ?: "NO encontrado (¿creado en Play Console y app instalada desde Play/tester?)") +
                    " · comprado=$owned · instalada desde=$installer",
            )
        }),
        GuidedStep("A13", "Estado Pro", "Leyendo…", auto = {
            val e = entitlements.state.value
            StepResult(Verdict.INFO, "paraSiempre=${e.lifetime} · temporal=${e.tempLeftMs / 1000} s · vídeos de la tanda=${e.batchDone}")
        }),
        GuidedStep("M8", "Tanda de 3 vídeos", "Pulsa Ir: en Pro toca \"Ver 3 vídeos\" y deja que terminen sin tocar nada. Vuelve con Atrás. ¿Se desbloqueó con cuenta atrás de 5:00?", goTo = Route.PRO),
        GuidedStep("M9", "Estrobo con Pro", "Pulsa Ir y prueba Estrobo (flash y pantalla). ¿Funciona y se ve el tiempo que queda?", goTo = Route.STROBE),
        GuidedStep("M10", "Pantalla", "Pulsa Ir: cambia tono, temperatura, brillo; espera 4 s a que se oculten los controles y toca para verlos. ¿Todo bien?", goTo = Route.SCREEN),
        GuidedStep("M11", "SOS por pantalla", "Pulsa Ir: SOS con fuente Pantalla y luego Ambos, con vibración. ¿Pantalla roja intermitente, vibración, y se para al tocar?", goTo = Route.SOS),
        GuidedStep("M12", "Colores Pro", "Pulsa Ir: en Ajustes toca Cian (sin Pro). ¿Te lleva a Pro? ¿Ámbar y Dinámico sí se aplican?", goTo = Route.SETTINGS),
        GuidedStep("M13", "Banners", "En la pantalla principal, ¿ves banners de prueba cada 3 tarjetas y abajo en SOS/Estrobo?"),
        GuidedStep("M14", "Accesos del icono", "Mantén pulsado el icono de LumiAI v2 lab. ¿Salen Linterna, SOS y Pantalla y abren lo que dicen?"),
    )

    // ---------- Informe ----------

    fun report(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
        val clock = SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT)
        val r = _state.value.results
        val count = Verdict.entries.associateWith { v -> r.values.count { it.verdict == v } }
        return buildString {
            appendLine("# Informe prueba guiada LumiAI ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${fmt.format(Date(startedAt))}")
            appendLine()
            appendLine(Verdict.entries.joinToString("  ") { "${it.icon} ${count[it]}" })
            appendLine()
            appendLine("| Paso | Prueba | Resultado | Detalle |")
            appendLine("|---|---|---|---|")
            steps.forEach { s ->
                val res = r[s.id]
                appendLine("| ${s.id} | ${s.title} | ${res?.verdict?.icon ?: "—"} | ${res?.detail?.replace("|", "/") ?: "no hecho"} |")
            }
            appendLine()
            appendLine("## Registro completo")
            appendLine("```")
            val now = System.currentTimeMillis()
            val el = SystemClock.elapsedRealtime()
            synchronized(events) { events.toList() }.forEach { e ->
                appendLine(clock.format(Date(now - (el - e.atMs))) + "  " + e.text)
            }
            appendLine("```")
        }
    }

    /** Guarda el informe en Descargas (Android 10+, sin permisos). Devuelve la ruta visible o null. */
    fun saveToDownloads(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val name = "LumiAI-prueba-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date()) + ".md"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/markdown")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { it.write(report().toByteArray()) } ?: return null
        val path = "Descargas/$name"
        _state.update { it.copy(savedTo = path) }
        torch.note("Informe guardado en $path")
        return path
    }

    override fun onCleared() {
        runner.stop()
    }
}
