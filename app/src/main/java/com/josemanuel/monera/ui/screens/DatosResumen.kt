package com.josemanuel.monera.ui.screens

import com.josemanuel.monera.data.Criptomoneda
import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.data.Perfil
import com.josemanuel.monera.data.SIETE_DIAS_MS
import com.josemanuel.monera.data.amigos.Amigo
import com.josemanuel.monera.data.amigos.ConfigAmigos
import com.josemanuel.monera.data.amigos.DatosSemana
import com.josemanuel.monera.data.amigos.EstadisticasCalculadas
import com.josemanuel.monera.data.amigos.EstiloInversor
import com.josemanuel.monera.data.amigos.HechoAmigo
import com.josemanuel.monera.data.amigos.NivelPrivacidad
import com.josemanuel.monera.data.amigos.Novedad
import com.josemanuel.monera.data.calcularEvolucionPatrimonio
import com.josemanuel.monera.data.remote.MonedaMercado
import com.josemanuel.monera.viewmodel.Experiencia

/** Reúne los datos de la semana para el resumen: los tuyos y los hábitos que comparten tus amigos. */
fun datosSemana(
    operaciones: List<OperacionEntity>,
    monedas: List<MonedaMercado>,
    estadisticas: EstadisticasCalculadas,
    amigos: List<Amigo>,
    config: ConfigAmigos,
    perfil: Perfil?,
    ahora: Long = System.currentTimeMillis(),
    /** La semana ya calculada (con Earn), que separa lo aportado del resultado; y desde cuándo cuenta. */
    semana: SemanaCartera? = null,
    inicio: Long = ahora - SIETE_DIAS_MS
): DatosSemana {
    // El cambio que se cuenta es el resultado de mercado: el dinero que añadiste no es una ganancia
    val desglose = semana?.desglose
    val (cambioPct, cambioEuros) = if (desglose != null) {
        desglose.rentabilidad to desglose.resultado
    } else {
        val evolucion = calcularEvolucionPatrimonio(operaciones, monedas, ahora).dropWhile { it <= 0.0 }
        val inicial = evolucion.firstOrNull()
        val final = evolucion.lastOrNull()
        val sinCompras = operaciones.none { it.fecha >= ahora - SIETE_DIAS_MS && it.importeEuros > 0 }
        // Sin desglose solo se da el cambio si no hubo compras ni ventas (si no, mezclaría aportaciones)
        if (sinCompras && inicial != null && final != null && inicial > 0) (final / inicial - 1) * 100 to final - inicial else null to null
    }

    val operacionesSemana = operaciones.filter { it.fecha >= inicio }.map {
        val nombre = Criptomoneda.desdeNombreGuardado(it.nombreCriptomoneda)?.nombre ?: it.nombreCriptomoneda
        when {
            it.esSaldoInicial -> "saldo inicial de $nombre"
            it.esVenta -> "venta de $nombre"
            else -> "compra de $nombre"
        }
    }

    val hechos = mutableListOf<HechoAmigo>()
    amigos.forEach { a ->
        val e = a.estadisticas ?: return@forEach
        if (e.nivel != NivelPrivacidad.VISIBLE) return@forEach
        if (e.rachaSemanas >= 2) hechos += HechoAmigo(a.uid, a.nombreCorto, "lleva ${e.rachaSemanas} semanas seguidas con compras periódicas")
        e.novedades.filter { it.fecha >= ahora - SIETE_DIAS_MS }.forEach { n ->
            val cripto = Criptomoneda.desdeNombreGuardado(n.cripto.orEmpty())?.nombre ?: n.cripto
            when (n.tipo) {
                Novedad.WATCHLIST -> hechos += HechoAmigo(a.uid, a.nombreCorto, "ha empezado a seguir $cripto")
                Novedad.TESIS -> hechos += HechoAmigo(a.uid, a.nombreCorto, "ha escrito por qué tiene $cripto: «${n.texto}»")
                Novedad.ESTILO -> hechos += HechoAmigo(a.uid, a.nombreCorto, "ha pasado a estilo ${EstiloInversor.desdeId(n.estilo)?.etiqueta}")
            }
        }
    }
    // Criptos que siguen varios amigos y tú no tienes ni sigues
    val tuyas = estadisticas.composicion.map { it.cripto }.toSet() + config.watchlist
    amigos.flatMap { it.estadisticas?.watchlist.orEmpty() }.groupingBy { it }.eachCount()
        .filter { it.value >= 2 && it.key !in tuyas }
        .forEach { (cripto, veces) ->
            val nombre = Criptomoneda.desdeNombreGuardado(cripto)?.nombre ?: cripto
            hechos += HechoAmigo("varios", "Varios amigos", "$nombre está en la watchlist de $veces amigos y tú no la sigues")
        }

    return DatosSemana(
        cambioPorcentaje = cambioPct,
        cambioEuros = cambioEuros,
        operaciones = operacionesSemana,
        composicion = estadisticas.composicion,
        estilo = estadisticas.estilo,
        rachaSemanas = estadisticas.rachaSemanas,
        hechosAmigos = hechos.take(8),
        experiencia = Experiencia.desdeId(perfil?.experiencia)?.etiqueta,
        objetivo = com.josemanuel.monera.viewmodel.Objetivo.entries.find { it.id == perfil?.objetivo }?.etiqueta ?: perfil?.objetivo,
        aportacion = desglose?.aportacion
    )
}
