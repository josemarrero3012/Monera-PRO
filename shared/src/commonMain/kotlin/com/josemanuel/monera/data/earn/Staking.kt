package com.josemanuel.monera.data.earn

import com.josemanuel.monera.data.Criptomoneda

/** Staking normal (SOL, HBAR…) o TAO delegado en una subnet de Bittensor, que se convierte en su token alpha. */
enum class TipoStaking { NORMAL, SUBNET }

/**
 * Una posición en staking del usuario. Se guarda en Firestore en usuarios/{uid}/staking/{id}.
 * El usuario la marca a mano como retirada el día que el stake queda libre.
 */
data class Staking(
    val id: String = "",
    val tipo: TipoStaking,
    /** Staking normal: nombre de la [Criptomoneda] (SOLANA, HEDERA…). */
    val cripto: String? = null,
    /** Subnet de Bittensor: número de la subnet (51 para lium). */
    val netuid: Int? = null,
    /** Nombre de la subnet ("lium"); si no se sabe, "Subnet 51". */
    val nombreSubnet: String? = null,
    /** Id de CoinGecko del token alpha ("celium"), si CoinGecko lo cotiza. */
    val idCoinGecko: String? = null,
    /** Unidades en staking: SOL, HBAR… o tokens alpha (SN51). */
    val cantidad: Double,
    /** Monedero o plataforma donde está el stake (opcional). */
    val plataforma: String? = null,
    val fechaInicio: Long,
    /**
     * Unidades que salieron de la cartera al hacer el stake, para no contarlas dos veces:
     * las mismas SOL en un staking normal, o los TAO que se aportaron a la subnet. 0 si no salieron de la cartera.
     */
    val salidaCartera: Double = 0.0,
    /** TAO que el usuario aportó a la subnet (opcional, solo informativo además de [salidaCartera]). */
    val taoAportados: Double? = null,
    /** Día en que el usuario retiró el stake; null mientras sigue activo. */
    val fechaRetiro: Long? = null,
    /** Cantidad que recibió al retirar (con recompensas): de la cripto en un staking normal, TAO en una subnet. */
    val cantidadRecibida: Double? = null,
    /** true si al retirarlo lo recibido vuelve a la cartera. */
    val devueltoACartera: Boolean = false
) {
    val activo: Boolean get() = fechaRetiro == null

    val criptomoneda: Criptomoneda?
        get() = if (tipo == TipoStaking.NORMAL) cripto?.let { Criptomoneda.desdeNombreGuardado(it) } else null

    /** Cripto que sale de la cartera y vuelve a ella: la misma en un staking normal, TAO en una subnet. */
    val criptoCartera: Criptomoneda?
        get() = if (tipo == TipoStaking.SUBNET) Criptomoneda.BITTENSOR else criptomoneda

    /** Símbolo de lo que está en staking: SOL, o SN51 para la subnet 51. */
    val simbolo: String
        get() = if (tipo == TipoStaking.SUBNET) "SN${netuid ?: "?"}" else criptomoneda?.simbolo ?: cripto.orEmpty()

    val nombre: String
        get() = if (tipo == TipoStaking.SUBNET) "${nombreSubnet ?: "Subnet $netuid"} · $simbolo"
        else criptomoneda?.nombre ?: cripto.orEmpty()
}

/** Token alpha de una subnet de Bittensor con su precio de mercado en euros. */
data class SubnetMercado(
    val netuid: Int,
    val idCoinGecko: String,
    val nombre: String,
    val precio: Double,
    /** Precios horarios de los últimos 7 días, del más antiguo al más reciente. */
    val evolucion7d: List<Double> = emptyList()
)
