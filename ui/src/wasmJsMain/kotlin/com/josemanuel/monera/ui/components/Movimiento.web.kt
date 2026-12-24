@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private fun prefiereMenosMovimiento(): Boolean = js("window.matchMedia('(prefers-reduced-motion: reduce)').matches")

@Composable
actual fun movimientoReducido(): Boolean = remember { prefiereMenosMovimiento() }
