@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.app

private const val CLAVE_TEMA = "monera.tema"
private const val CLAVE_MODO_OSCURO = "monera.modoOscuro"
private const val CLAVE_OCULTAR = "monera.importesOcultos"
private const val CLAVE_VER_PESO = "monera.verPeso"

// Con las cookies bloqueadas el navegador ni deja mirar localStorage: la app funciona igual, pero no recuerda nada
private fun leer(clave: String): String? = js("{ try { return localStorage.getItem(clave); } catch (e) { return null; } }")
private fun escribir(clave: String, valor: String) { js("{ try { localStorage.setItem(clave, valor); } catch (e) {} }") }
private fun borrar(clave: String) { js("{ try { localStorage.removeItem(clave); } catch (e) {} }") }

actual fun temaGuardado(): String? = leer(CLAVE_TEMA)

actual fun guardarTema(id: String) = escribir(CLAVE_TEMA, id)

actual fun modoOscuroGuardado(): Boolean? = leer(CLAVE_MODO_OSCURO)?.toBooleanStrictOrNull()

actual fun guardarModoOscuro(activo: Boolean) = escribir(CLAVE_MODO_OSCURO, activo.toString())

actual fun importesOcultosGuardados(): Boolean = leer(CLAVE_OCULTAR) == "true"

actual fun guardarImportesOcultos(ocultos: Boolean) = escribir(CLAVE_OCULTAR, ocultos.toString())

actual fun verPesoGuardado(): Boolean = leer(CLAVE_VER_PESO) == "true"

actual fun guardarVerPeso(verPeso: Boolean) = escribir(CLAVE_VER_PESO, verPeso.toString())

actual fun alertasVistas(uid: String): Long? = leer("monera.alertasVistas.$uid")?.toLongOrNull()

actual fun guardarAlertasVistas(uid: String, hasta: Long) = escribir("monera.alertasVistas.$uid", hasta.toString())

actual fun olvidarAlertasVistas(uid: String) = borrar("monera.alertasVistas.$uid")

actual fun olvidarResumenes(uid: String) =
    listOf("resumenes_$uid", "ia_$uid", "precios_lunes_$uid", "resumenes").forEach { borrar("monera.resumenes.$it") }

actual fun visitasGuardadas(uid: String): String? = leer("monera.visitas.$uid")

actual fun guardarVisitas(uid: String, texto: String) = escribir("monera.visitas.$uid", texto)

actual fun olvidarVisitas(uid: String) = borrar("monera.visitas.$uid")

actual fun textoPreciosGuardados(): String? = leer("monera.precios")

actual fun guardarTextoPrecios(texto: String) = escribir("monera.precios", texto)
