package com.josemanuel.monera.data

import androidx.compose.ui.graphics.Color

/** Una cripto del catálogo común ([FichaCripto]); su logo está en el módulo :ui (FichaCripto.icono). */
enum class Criptomoneda {
    BITCOIN,
    ETHEREUM,
    TETHER,
    BNB,
    SOLANA,
    XRP,
    USD_COIN,
    CARDANO,
    DOGECOIN,
    TRON,
    POLKADOT,
    CHAINLINK,
    AVALANCHE,
    LITECOIN,
    POLYGON,
    SHIBA_INU,
    STELLAR,
    MONERO,
    BITTENSOR,
    HYPERLIQUID,
    SUI,
    BITCOIN_CASH,
    NEAR,
    UNISWAP,
    AAVE,
    ZCASH,
    LEO,
    DAI,
    ETHENA_USDE,
    TONCOIN,
    HEDERA,
    INTERNET_COMPUTER,
    COSMOS,
    APTOS,
    ARBITRUM,
    OPTIMISM,
    FILECOIN,
    RENDER,
    ALGORAND,
    VECHAIN,
    CRONOS,
    STRONGHOLD,
    XDC_NETWORK;

    val ficha: FichaCripto get() = FichaCripto.valueOf(name)
    val nombre: String get() = ficha.nombre
    val simbolo: String get() = ficha.simbolo
    val color: Color get() = Color(ficha.colorArgb)
    val idCoinGecko: String get() = ficha.idCoinGecko

    companion object {
        val idsCoinGecko: String = entries.joinToString(",") { it.idCoinGecko }

        fun desdeIdCoinGecko(id: String): Criptomoneda? = entries.find { it.idCoinGecko == id }

        /** Busca la cripto a partir del nombre guardado en la base de datos (nombre del enum o nombre visible). */
        fun desdeNombreGuardado(nombreGuardado: String): Criptomoneda? = entries.find {
            it.name.equals(nombreGuardado, ignoreCase = true) ||
                it.nombre.equals(nombreGuardado, ignoreCase = true)
        }
    }
}
