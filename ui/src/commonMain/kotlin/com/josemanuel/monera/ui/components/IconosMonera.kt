package com.josemanuel.monera.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Iconos de línea del rediseño que no trae material-icons-core (ojo, historial, brote de Earn…).
 * Se dibujan aquí, en una cuadrícula de 24 x 24 con trazo de 1,9, para no añadir la librería
 * de iconos extendida (pesa varios MB). Icon() los tiñe con el color que se le pase.
 */
object IconosMonera {

    private fun icono(nombre: String, vararg trazos: String): ImageVector =
        ImageVector.Builder(name = nombre, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply {
                trazos.forEach { d ->
                    addPath(
                        pathData = addPathNodes(d),
                        fill = null,
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 1.9f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round
                    )
                }
            }
            .build()

    private const val OJO = "M2.06 12.35a1 1 0 0 1 0-.7 10.75 10.75 0 0 1 19.88 0 1 1 0 0 1 0 .7 10.75 10.75 0 0 1-19.88 0"
    private const val PUPILA = "M9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0"

    val Ojo: ImageVector by lazy { icono("ojo", OJO, PUPILA) }
    val OjoTachado: ImageVector by lazy { icono("ojo_tachado", OJO, PUPILA, "M3 3l18 18") }
    val Historial: ImageVector by lazy { icono("historial", "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8", "M3 3v5h5", "M12 7v5l4 2") }
    val Filtros: ImageVector by lazy {
        icono("filtros", "M21 4h-7", "M10 4H3", "M21 12h-9", "M8 12H3", "M21 20h-5", "M12 20H3", "M14 2v4", "M8 10v4", "M16 18v4")
    }
    val Descargar: ImageVector by lazy { icono("descargar", "M12 15V3", "M7 10l5 5 5-5", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4") }
    val Brote: ImageVector by lazy {
        icono(
            "brote", "M7 20h10", "M10 20c5.5-2.5.8-6.4 3-10",
            "M9.5 9.4c1.1.8 1.8 2.2 2.3 3.7-2 .4-3.5.4-4.8-.3-1.2-.6-2.3-1.9-3-4.2 2.8-.5 4.4 0 5.5.8z",
            "M14.1 6a7 7 0 0 0-1.1 4c1.9-.1 3.3-.6 4.3-1.4 1-1 1.6-2.3 1.7-4.6-2.7.1-4 1-4.9 2z"
        )
    }
    val Cartera: ImageVector by lazy {
        icono("cartera", "M19 7V5a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H5a2 2 0 0 1-2-2V6", "M17 14h.01")
    }
    val Mercado: ImageVector by lazy { icono("mercado", "M7 4v3", "M7 15v5", "M5 7h4v8H5z", "M17 4v5", "M17 17v3", "M15 9h4v8h-4z") }
    val Sube: ImageVector by lazy { icono("sube", "M22 7l-8.5 8.5-5-5L2 17", "M16 7h6v6") }
    val Baja: ImageVector by lazy { icono("baja", "M22 17l-8.5-8.5-5 5L2 7", "M16 17h6v-6") }
    /** Ver de cerca lo elegido, y quitarlo. */
    val Ampliar: ImageVector by lazy { icono("ampliar", "M14 4h6v6", "M20 4l-7 7", "M10 20H4v-6", "M4 20l7-7") }
    val Cerrar: ImageVector by lazy { icono("cerrar", "M6 6l12 12", "M18 6L6 18") }
    val Operaciones: ImageVector by lazy { icono("operaciones", "M8 6h12", "M8 12h12", "M8 18h12", "M3.5 6h.01", "M3.5 12h.01", "M3.5 18h.01") }
    val Alternar: ImageVector by lazy { icono("alternar", "M3 16l4 4 4-4", "M7 20V4", "M21 8l-4-4-4 4", "M17 4v16") }
    val Paleta: ImageVector by lazy {
        icono(
            "paleta",
            "M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z",
            "M13.5 6.5h.01", "M17.5 10.5h.01", "M8.5 7.5h.01", "M6.5 12.5h.01"
        )
    }
    val Calendario: ImageVector by lazy {
        icono(
            "calendario",
            "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
            "M16 2v4", "M8 2v4", "M3 10h18", "M8 14h.01", "M12 14h.01", "M16 14h.01", "M8 18h.01", "M12 18h.01"
        )
    }
    val Campana: ImageVector by lazy { icono("campana", "M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9", "M13.73 21a2 2 0 0 1-3.46 0") }
    val Info: ImageVector by lazy { icono("info", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0", "M12 16v-4", "M12 8h.01") }
    val Usuarios: ImageVector by lazy {
        icono(
            "usuarios", "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "M5 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0",
            "M22 21v-2a4 4 0 0 0-3-3.87", "M16 3.13a4 4 0 0 1 0 7.75"
        )
    }
    val Usuario: ImageVector by lazy { icono("usuario", "M7 8a5 5 0 1 0 10 0a5 5 0 1 0-10 0", "M20 21a8 8 0 0 0-16 0") }
    val Escudo: ImageVector by lazy {
        icono("escudo", "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z")
    }
    val Mensaje: ImageVector by lazy { icono("mensaje", "M7.9 20A9 9 0 1 0 4 16.1L2 22z") }
    val Ajustes: ImageVector by lazy {
        icono(
            "ajustes",
            "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
            "M9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0"
        )
    }
    val Lapiz: ImageVector by lazy { icono("lapiz", "M21.17 6.81a1 1 0 0 0-3.99-3.99L3.84 16.17a2 2 0 0 0-.5.83l-1.32 4.35a.5.5 0 0 0 .62.62l4.35-1.32a2 2 0 0 0 .83-.5z", "M15 5l4 4") }
    val Camara: ImageVector by lazy { icono("camara", "M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3z", "M9 13a3 3 0 1 0 6 0a3 3 0 1 0-6 0") }
    val Imagen: ImageVector by lazy { icono("imagen", "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M7 9a2 2 0 1 0 4 0a2 2 0 1 0-4 0", "M21 15l-3.09-3.09a2 2 0 0 0-2.82 0L6 21") }
    val Salir: ImageVector by lazy { icono("salir", "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4", "M16 17l5-5-5-5", "M21 12H9") }
    val Estrella: ImageVector by lazy {
        icono("estrella", "M11.53 2.3a.53.53 0 0 1 .95 0l2.31 4.68a2.12 2.12 0 0 0 1.6 1.16l5.16.76a.53.53 0 0 1 .3.9l-3.74 3.64a2.12 2.12 0 0 0-.61 1.88l.88 5.14a.53.53 0 0 1-.77.56l-4.62-2.43a2.12 2.12 0 0 0-1.97 0L6.4 21.01a.53.53 0 0 1-.77-.56l.88-5.14a2.12 2.12 0 0 0-.61-1.88L2.16 9.8a.53.53 0 0 1 .29-.9l5.17-.76a2.12 2.12 0 0 0 1.6-1.16z")
    }
}
