package com.josemanuel.monera.ui.components

import androidx.compose.ui.Modifier

/**
 * Para lo que se arrastra junto al borde de la pantalla: en Android, el gesto de volver atrás no empieza ahí. En el
 * resto de la altura del borde sigue funcionando.
 */
internal expect fun Modifier.sinGestoAtras(): Modifier
