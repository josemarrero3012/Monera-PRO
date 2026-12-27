package com.josemanuel.monera.data

/**
 * Una compra, una venta o un saldo inicial del usuario.
 * Se guarda en Cloud Firestore en usuarios/{uid}/operaciones/{id}, así que pertenece a la cuenta
 * y no al móvil: aparece en cualquier dispositivo donde se inicie sesión.
 */
data class OperacionEntity(
    /**
     * Id del documento (B4). Las operaciones antiguas tienen un número («184467»); las nuevas, un id
     * aleatorio de 20 caracteres como los de Firestore ([nuevoIdOperacion]). Vacío: aún sin guardar.
     */
    val id: String = "",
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
    val nota: String? = null,
    /**
     * Revisión del documento (B4): 1 al crearla y +1 en cada edición. Las reglas solo aceptan la siguiente,
     * así que una edición hecha sobre una versión vieja (otro móvil, una app antigua) se rechaza en vez de pisarla.
     * 0 en las operaciones de antes, que no la tenían.
     */
    val revision: Long = 0,
    /** Instante en que se dio de alta (B4), para ordenar igual las operaciones de la misma fecha. 0 si no se sabe. */
    val creada: Long = 0
) {
    /** Dinero que salió de verdad en una compra (importe + comisión) o que llegó en una venta (importe − comisión). */
    val importeNeto: Double get() = MotorFinanciero.flujo(this).doble()
}

/**
 * Desempate estable entre operaciones de la misma fecha: la que se dio de alta antes; si no se sabe,
 * los ids antiguos (números) por su valor y después los nuevos por su texto.
 */
val ORDEN_ALTA: Comparator<OperacionEntity> =
    compareBy({ it.creada }, { it.id.toLongOrNull() == null }, { it.id.toLongOrNull() }, { it.id })

/** Orden cronológico estable: por fecha y, si coincide, por [ORDEN_ALTA]. */
val ORDEN_CRONOLOGICO: Comparator<OperacionEntity> = compareBy<OperacionEntity> { it.fecha }.then(ORDEN_ALTA)

/**
 * Instante con el que una operación entra en las cuentas. Una fecha elegida en el calendario se guarda a medianoche:
 * una venta de ese día va detrás de las compras del mismo día que sí llevan hora, y no parece una venta sin compra.
 */
internal val OperacionEntity.momento: Long
    get() = if (esVenta && importeEuros > 0 && fecha % CUARTO_DE_HORA_MS == 0L) fecha + DIA_MS - 1 else fecha

private const val CUARTO_DE_HORA_MS = 15 * 60 * 1000L

/** Orden para las cuentas de coste: si coinciden, primero las compras y los saldos. */
internal val ORDEN_CUENTAS: Comparator<OperacionEntity> =
    compareBy<OperacionEntity>({ it.momento }, { it.esVenta }).then(ORDEN_ALTA)

private const val ALFABETO_ID = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

/**
 * Id nuevo para una operación: 20 caracteres de 62 posibles, como los ids automáticos de Firestore.
 * Con enteros aleatorios, 10.000 altas tenían un 2,3 % de probabilidad de chocar (R03); así es despreciable.
 */
fun nuevoIdOperacion(aleatorio: kotlin.random.Random = kotlin.random.Random.Default): String =
    buildString(20) { repeat(20) { append(ALFABETO_ID[aleatorio.nextInt(ALFABETO_ID.length)]) } }

/** Fecha que se guarda en un saldo inicial sin fecha: cuenta como algo que ya se tenía antes de todo. */
const val FECHA_DESCONOCIDA = 0L

/** true si es un saldo inicial que el usuario guardó sin fecha. */
fun OperacionEntity.sinFecha(): Boolean = esSaldoInicial && fecha == FECHA_DESCONOCIDA
