package com.josemanuel.monera

import android.app.Application
import com.josemanuel.monera.data.CuentaRepository
import com.josemanuel.monera.data.MoneraDatabase
import com.josemanuel.monera.data.OperacionRepository
import com.josemanuel.monera.data.PerfilRepository
import com.josemanuel.monera.data.PreferenciasRepository
import com.josemanuel.monera.data.amigos.AmigosRepository
import com.josemanuel.monera.data.amigos.ResumenRepository
import com.josemanuel.monera.data.remote.ApiClient
import com.josemanuel.monera.data.remote.MercadoRepository

class MoneraApplication : Application() {
    val database: MoneraDatabase by lazy {
        MoneraDatabase.getDatabase(this)
    }

    val repositorio: OperacionRepository by lazy {
        OperacionRepository(database.operacionDao())
    }

    val mercadoRepositorio: MercadoRepository by lazy {
        MercadoRepository(ApiClient.apiService)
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
}