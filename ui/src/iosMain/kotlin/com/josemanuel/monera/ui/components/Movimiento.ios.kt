package com.josemanuel.monera.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

/** Ajustes › Accesibilidad › Movimiento › Reducir movimiento. */
@Composable
actual fun movimientoReducido(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }
