package com.josemanuel.monera.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.Criptomoneda

/** [LogoActivo] para el enum de Android: el logo y el dibujo están en el módulo común :ui. */
@Composable
fun LogoActivo(cripto: Criptomoneda?, tamano: Dp = 36.dp) = LogoActivo(cripto?.ficha, tamano)
