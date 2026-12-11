package com.josemanuel.monera.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName="operaciones")
data class OperacionEntity(
    @PrimaryKey(autoGenerate = true)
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
    @ColumnInfo(defaultValue = "0")
    val esSaldoInicial: Boolean = false,
    /** false si el usuario no indicó el precio medio y se guardó el de mercado al registrar el saldo. */
    @ColumnInfo(defaultValue = "1")
    val precioMedioConocido: Boolean = true
)

/** Fecha que se guarda en un saldo inicial sin fecha: cuenta como algo que ya se tenía antes de todo. */
const val FECHA_DESCONOCIDA = 0L

/** true si es un saldo inicial que el usuario guardó sin fecha. */
fun OperacionEntity.sinFecha(): Boolean = esSaldoInicial && fecha == FECHA_DESCONOCIDA
