package com.josemanuel.monera

import java.io.File
import androidx.core.app.NotificationManagerCompat
import android.app.Application
import androidx.room.Room
import com.josemanuel.monera.data.remote.CacheMercado
import com.josemanuel.monera.data.remote.MercadoDb
import com.josemanuel.monera.data.remote.RedMercado
import com.josemanuel.monera.data.CuentaRepository
import com.josemanuel.monera.data.AlmacenCambiosPreferencias
import com.josemanuel.monera.data.OperacionRepository
import com.josemanuel.monera.data.PerfilRepository
import com.josemanuel.monera.data.PreferenciasRepository
import com.josemanuel.monera.data.amigos.AmigosRepository
import com.josemanuel.monera.data.alertas.AlertasRepository
import com.josemanuel.monera.data.alertas.DispositivosRepository
import com.josemanuel.monera.avisos.crearCanalAlertas
import com.josemanuel.monera.data.amigos.ResumenRepository
import com.josemanuel.monera.data.amigos.resumenesAndroid
import com.josemanuel.monera.data.contacto.ContactoRepository
import com.josemanuel.monera.data.earn.StakingRepository
import com.josemanuel.monera.data.earn.SubnetRepository
import com.josemanuel.monera.data.remote.ApiClient
import com.josemanuel.monera.data.remote.MercadoRepository

class MoneraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        crearCanalAlertas(this)
        // Con la sesión abierta, el token de este móvil se guarda para recibir los avisos
        dispositivos
    }

    /** Operaciones de la cuenta con la sesión abierta, guardadas en Firestore. */
    val repositorio: OperacionRepository by lazy {
        OperacionRepository(AlmacenCambiosPreferencias(this))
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
        CuentaRepository(olvidarEnElMovil = { uid ->
            repositorio.olvidar(uid)
            resumenes.olvidar(uid)
            preferencias.olvidarAlertasVistas(uid)
            NotificationManagerCompat.from(this).cancelAll()
            File(cacheDir, "fotos").deleteRecursively()
        })
    }

    val perfiles: PerfilRepository by lazy {
        PerfilRepository()
    }

    val amigos: AmigosRepository by lazy {
        AmigosRepository()
    }

    val resumenes: ResumenRepository by lazy {
        // Cada cuenta tiene sus resúmenes; un resultado que llega tras cambiar de sesión se descarta
        resumenesAndroid(this, sesionActual = { cuentas.uidActual() })
    }

    /** Posiciones en staking (Earn), guardadas en Firestore. */
    val staking: StakingRepository by lazy {
        StakingRepository()
    }

    /** Precios de los tokens alpha de las subnets de Bittensor. */
    val subnets: SubnetRepository by lazy {
        SubnetRepository(ApiClient.apiService, cacheMercado)
    }

    /** Alertas de precio, cartera y staking (las evalúa el backend cada 5 minutos). */
    val alertas: AlertasRepository by lazy {
        AlertasRepository()
    }

    /** Token de avisos (FCM) de este móvil. */
    val dispositivos: DispositivosRepository by lazy {
        DispositivosRepository()
    }

    /** Mensajes de contacto con el desarrollador. */
    val contacto: ContactoRepository by lazy {
        ContactoRepository()
    }
}
