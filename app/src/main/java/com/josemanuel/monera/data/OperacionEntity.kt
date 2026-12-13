package com.josemanuel.monera.data

/**
 * Una compra, una venta o un saldo inicial del usuario.
 * Se guarda en Cloud Firestore en usuarios/{uid}/operaciones/{id}, así que pertenece a la cuenta
 * y no al móvil: aparece en cualquier dispositivo donde se inicie sesión.
 */
data class OperacionEntity(
    val id: Int = 0,
    val nombreCriptomoneda: String,
    val importeEuros: Double,
    val precioUnidad: Double,
    val fecha: Long,
    val esVenta: Boolean,
    val totalUnidades: Double,
    /**
     * Saldo inicial: criptomonedas que el usuario ya tenía antes de usar la app.
     * No es una compra: suma unidades a la cartera sin restar dinero de ningún sitio.
     * En este caso precioUnidad es el precio medio de compra e importeEuros el coste total.
     */
    val esSaldoInicial: Boolean = false,
    /** false si el usuario no indicó el precio medio y se guardó el de mercado al registrar el saldo. */
    val precioMedioConocido: Boolean = true,
    /**
     * Comisión pagada en euros (0 si no se indicó). No cambia las unidades: en una compra se suma a lo pagado
     * y en una venta se resta de lo recibido. Las operaciones de antes no tienen este campo y cuentan como 0.
     */
    val comisionEuros: Double = 0.0,
    /** Nota libre del usuario (opcional). */
    val nota: String? = null
) {
    /** Dinero que salió de verdad en una compra (importe + comisión) o que llegó en una venta (importe − comisión). */
    val importeNeto: Double get() = if (esVenta) importeEuros - comisionEuros else importeEuros + comisionEuros
}

/** Fecha que se guarda en un saldo inicial sin fecha: cuenta como algo que ya se tenía antes de todo. */
const val FECHA_DESCONOCIDA = 0L

/** true si es un saldo inicial que el usuario guardó sin fecha. */
fun OperacionEntity.sinFecha(): Boolean = esSaldoInicial && fecha == FECHA_DESCONOCIDA
