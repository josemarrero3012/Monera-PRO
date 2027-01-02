package com.josemanuel.monera.ui.components

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/** Lo máximo que la pantalla se separa de su borde por mucho que se siga tirando de ella. */
val TOPE_REBOTE = 56.dp

/** Parte del dedo que sigue la pantalla al empezar a pasarse del borde: la misma que en el resto del iPhone. */
private const val ROCE = 0.55f
private const val RIGIDEZ = 300f

/** Cuánto se mueve la pantalla si el dedo se pasa [arrastre] del borde: cada vez menos y nunca más de [tope]. */
fun rebote(arrastre: Float, tope: Float): Float {
    val fuerza = abs(arrastre) * ROCE
    return sign(arrastre) * tope * fuerza / (fuerza + tope)
}

/** Lo contrario de [rebote]: el arrastre que deja la pantalla en [visto]. */
fun arrastreDeRebote(visto: Float, tope: Float): Float {
    val hueco = abs(visto).coerceAtMost(tope * 0.99f)
    return sign(visto) * tope * hueco / (ROCE * (tope - hueco))
}

/**
 * El rebote del iPhone, con un tope. El que trae Compose no lo tiene: la pantalla baja con el dedo hasta un tercio de
 * su alto y deja un hueco vacío encima. [tope], en píxeles.
 */
class Rebote(private val tope: Float) : OverscrollEffect {
    /** Lo que el dedo se ha pasado del borde. Hacia abajo y hacia la derecha, positivo. */
    private var arrastre by mutableStateOf(Offset.Zero)
    private var vertical = true
    private var sobrante = Offset.Zero
    private var vuelta: Job? = null

    /** Lo que se ve separada la pantalla de su borde. */
    val visto: Offset get() = Offset(rebote(arrastre.x, tope), rebote(arrastre.y, tope))

    override val isInProgress: Boolean get() = visto.getDistance() > 0.5f

    private val nodo = Nodo()
    override val node: DelegatableNode get() = nodo

    override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
        vuelta?.cancel()
        vuelta = null
        if (delta.x != 0f || delta.y != 0f) vertical = abs(delta.y) >= abs(delta.x)

        if (source != NestedScrollSource.UserInput) {
            val usado = performScroll(delta)
            sobrante = delta - usado
            return usado
        }
        // Primero se recoge lo que ya estaba pasado; con lo que queda se mueve la lista
        val libre = Offset(libre(arrastre.x, delta.x), libre(arrastre.y, delta.y))
        arrastre += delta - libre
        val pasado = libre - performScroll(libre)
        arrastre += pasado
        sobrante = Offset.Zero
        return delta - pasado
    }

    /** Parte de [delta] que no se gasta en deshacer (o aumentar) un [pasado] del borde. */
    private fun libre(pasado: Float, delta: Float): Float = when {
        pasado == 0f -> delta
        sign(pasado + delta) == sign(pasado) -> 0f
        else -> pasado + delta
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        var impulso = velocity.eje()
        val hueco = visto.eje()
        // Con la pantalla pasada, soltar hacia dentro primero la recoge y después sigue con la lista
        if (hueco != 0f && impulso * hueco <= 0f) impulso = volver(impulso, hastaElBorde = true)
        sobrante = Offset.Zero
        val resto = impulso - performFling(impulso.velocidad()).eje()
        if (sobrante != Offset.Zero || arrastre != Offset.Zero) volver(resto, hastaElBorde = false)
    }

    /** Lleva la pantalla a su sitio. Con [hastaElBorde] se detiene al llegar y devuelve la velocidad que le queda. */
    private suspend fun volver(velocidad: Float, hastaElBorde: Boolean): Float {
        val trabajo = currentCoroutineContext().job
        vuelta = trabajo
        val inicio = visto.eje()
        // Un lanzamiento fuerte contra el borde no puede pasar del tope
        val salida = if (hastaElBorde) velocidad else velocidad.coerceIn(-tope * 24f, tope * 24f)
        var queda = salida
        AnimationState(inicio, salida).animateTo(0f, spring(stiffness = RIGIDEZ, visibilityThreshold = 0.5f)) {
            queda = this.velocity
            if (hastaElBorde && sign(value) != sign(inicio)) cancelAnimation() else poner(value)
        }
        arrastre = Offset.Zero
        if (vuelta === trabajo) vuelta = null
        return if (hastaElBorde) queda else 0f
    }

    private fun poner(hueco: Float) {
        val dedo = arrastreDeRebote(hueco, tope)
        arrastre = if (vertical) Offset(0f, dedo) else Offset(dedo, 0f)
    }

    private fun Offset.eje() = if (vertical) y else x
    private fun Velocity.eje() = if (vertical) y else x
    private fun Float.velocidad() = if (vertical) Velocity(0f, this) else Velocity(this, 0f)

    private inner class Nodo : Modifier.Node(), LayoutModifierNode, PointerInputModifierNode {
        private var tocando = false

        override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
            val contenido = measurable.measure(constraints)
            return layout(contenido.width, contenido.height) { contenido.placeWithLayer(visto.round()) }
        }

        override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
            if (pass != PointerEventPass.Initial) return
            val antes = tocando
            tocando = pointerEvent.changes.any { it.pressed }
            if (antes && !tocando) recogerSiSeQueda()
        }

        override fun onCancelPointerInput() {
            tocando = false
            recogerSiSeQueda()
        }

        /** Si otro gesto interrumpe el arrastre, nadie avisa de que ha terminado: sin esto, la pantalla se queda pasada. */
        private fun recogerSiSeQueda() {
            coroutineScope.launch {
                delay(120)
                if (!tocando && vuelta == null && arrastre != Offset.Zero) volver(0f, hastaElBorde = false)
            }
        }
    }
}

data class FabricaRebote(private val densidad: Float) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = Rebote(TOPE_REBOTE.value * densidad)
}
