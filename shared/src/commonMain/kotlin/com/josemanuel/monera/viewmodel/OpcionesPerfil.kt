package com.josemanuel.monera.viewmodel

/** Opciones del perfil (moneda, experiencia y objetivo), iguales en Android y en iOS. */
enum class Moneda(val id: String, val etiqueta: String) { EUR("EUR", "€ Euro"), USD("USD", "$ Dólar") }

enum class Experiencia(val id: String, val etiqueta: String) {
    PRINCIPIANTE("principiante", "Principiante"),
    INTERMEDIO("intermedio", "Intermedio"),
    AVANZADO("avanzado", "Avanzado");

    companion object {
        fun desdeId(id: String?) = entries.find { it.id == id }
    }
}

enum class Objetivo(val id: String, val etiqueta: String) {
    AHORRO("ahorro", "Ahorro a largo plazo"),
    TRADING("trading", "Trading"),
    SEGUIMIENTO("seguimiento", "Solo seguimiento")
}
