package com.josemanuel.monera.app

import com.josemanuel.monera.data.OperacionEntity
import com.josemanuel.monera.ui.screens.diaLocal
import com.josemanuel.monera.ui.screens.fechaLocalDesdeCalendario
import com.josemanuel.monera.ui.screens.finDelDia
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GuardarOperacionTest {
    @Test
    fun el_documento_lleva_los_campos_del_codec() {
        val op = OperacionEntity(
            id = "abc", nombreCriptomoneda = "BITCOIN", importeEuros = 100.0, precioUnidad = 80_000.0,
            fecha = 1_797_858_300_000, esVenta = false, totalUnidades = 0.00125, esSaldoInicial = false,
            precioMedioConocido = true, comisionEuros = 0.5, nota = null, revision = 3, creada = 1_797_000_000_000
        )
        val doc = DocumentoOperacion.de(op)
        assertEquals("BITCOIN", doc.nombreCriptomoneda)
        assertEquals(0.00125, doc.totalUnidades)
        assertEquals("", doc.nota)
        assertEquals(3L, doc.revision)
        assertEquals(2, doc.version)
    }

    @Test
    fun fin_del_dia_local() {
        val ahora = 1_797_858_300_000
        val fin = finDelDia(ahora)
        assertEquals(diaLocal(ahora), diaLocal(fin))
        assertEquals(diaLocal(ahora) + 1, diaLocal(fin + 1))
    }

    @Test
    fun dia_del_calendario() {
        val ahora = 1_797_858_300_000
        // Hoy (medianoche UTC del día local de ahora) → null: se guarda la hora actual
        assertNull(fechaLocalDesdeCalendario(diaLocal(ahora) * 86_400_000L, ahora))
        val ayer = fechaLocalDesdeCalendario((diaLocal(ahora) - 1) * 86_400_000L, ahora)!!
        assertEquals(diaLocal(ahora) - 1, diaLocal(ayer))
    }
}

class GuardarStakingTest {
    @Test
    fun el_documento_de_staking_lleva_los_campos_de_android() {
        val s = com.josemanuel.monera.data.earn.Staking(
            tipo = com.josemanuel.monera.data.earn.TipoStaking.SUBNET, netuid = 51, nombreSubnet = "lium",
            cantidad = 12.5, fechaInicio = 1_797_858_300_000, salidaCartera = 2.0, taoAportados = 2.0
        )
        val doc = DocumentoStaking.de(s)
        assertEquals("SUBNET", doc.tipo)
        assertEquals(51L, doc.netuid)
        assertNull(doc.cripto)
        assertNull(doc.fechaRetiro)
    }
}
