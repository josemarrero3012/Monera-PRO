package com.josemanuel.monera.app

import androidx.compose.runtime.Composable

@Composable
actual fun AtrasDelSistema(profundidad: Int, onIrA: (Int) -> Boolean) = Unit

internal actual fun vigilarEscriturasPendientes() = Unit

internal actual fun enlacePideRegistro(): Boolean = false
