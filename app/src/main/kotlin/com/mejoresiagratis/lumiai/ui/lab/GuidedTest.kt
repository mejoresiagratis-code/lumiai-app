package com.mejoresiagratis.lumiai.ui.lab

import com.mejoresiagratis.lumiai.Route

/** Resultado de un paso de la prueba guiada. */
enum class Verdict(val icon: String) { PASS("✅"), FAIL("❌"), WARN("⚠️"), INFO("ℹ️"), SKIP("⏭") }

data class StepResult(val verdict: Verdict, val detail: String)

/**
 * Un paso: automático ([auto] mide y devuelve el resultado) o manual (pregunta Sí/No a quien prueba).
 * [expectYes] = respuesta esperada en los manuales; null = solo informativo.
 * [goTo] = vista a abrir para hacer el paso a mano (vuelve al laboratorio con Atrás).
 */
data class GuidedStep(
    val id: String,
    val title: String,
    val instruction: String,
    val auto: (suspend GuidedTestViewModel.() -> StepResult)? = null,
    val expectYes: Boolean? = true,
    val goTo: Route? = null,
    /** Paso automático que además necesita que la persona haga algo (p. ej. pulsar "Desactivar"). */
    val needsAction: Boolean = false,
)
