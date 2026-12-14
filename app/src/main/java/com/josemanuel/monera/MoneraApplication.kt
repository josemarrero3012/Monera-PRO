package com.josemanuel.monera

import android.app.Application
import androidx.room.Room
import com.josemanuel.monera.data.remote.CacheMercado
import com.josemanuel.monera.data.remote.MercadoDb
import com.josemanuel.monera.data.remote.RedMercado
import com.josemanuel.monera.data.CuentaRepository
import com.josemanuel.monera.data.OperacionRepository
import com.josemanuel.monera.data.PerfilRepository
import com.josemanuel.monera.data.PreferenciasRepository
import com.josemanuel.monera.data.amigos.AmigosRepository
import com.josemanuel.monera.data.amigos.ResumenRepository
import com.josemanuel.monera.data.contacto.ContactoRepository
import com.josemanuel.monera.data.earn.StakingRepository
import com.josemanuel.monera.data.earn.SubnetRepository
import com.josemanuel.monera.data.remote.ApiClient
import com.josemanuel.monera.data.remote.MercadoRepository

class MoneraApplication : Application() {
    /** Operaciones de la cuenta con la sesión abierta, guardadas en Firestore. */
    val repositorio: OperacionRepository by lazy {
        OperacionRepository()
    }

    val redMercado by lazy { RedMercado(this) }
    val cacheMercado by lazy {
        val db = Room.databaseBuilder(this, MercadoDb::class.java, "mercado.db").build()
        CacheMercado(db.mercado(), redMercado::bloqueo)
    }

    val mercadoRepositorio: MercadoRepository by lazy {
        MercadoRepository(ApiClient.apiService, cacheMercado)
    }

    val preferencias: PreferenciasRepository by lazy {
        PreferenciasRepository(this)
    }

    val cuentas: CuentaRepository by lazy {
        CuentaRepository()
    }

    val perfiles: PerfilRepository by lazy {
        PerfilRepository()
    }

    val amigos: AmigosRepository by lazy {
        AmigosRepository()
    }

    val resumenes: ResumenRepository by lazy {
        ResumenRepository(this)
    }

    /** Posiciones en staking (Earn), guardadas en Firestore. */
    val staking: StakingRepository by lazy {
        StakingRepository()
    }

    /** Precios de los tokens alpha de las subnets de Bittensor. */
    val subnets: SubnetRepository by lazy {
        SubnetRepository(ApiClient.apiService, cacheMercado)
    }

    /** Mensajes de contacto con el desarrollador. */
    val contacto: ContactoRepository by lazy {
        ContactoRepository()
    }
}
