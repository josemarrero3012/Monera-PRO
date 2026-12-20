package com.josemanuel.monera.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.josemanuel.monera.R

/** Una cripto del catálogo común ([FichaCripto]) con su icono de Android. */
enum class Criptomoneda(@DrawableRes val icono: Int) {
    BITCOIN(R.drawable.cripto_bitcoin),
    ETHEREUM(R.drawable.cripto_ethereum),
    TETHER(R.drawable.cripto_tether),
    BNB(R.drawable.cripto_bnb),
    SOLANA(R.drawable.cripto_solana),
    XRP(R.drawable.cripto_xrp),
    USD_COIN(R.drawable.cripto_usd_coin),
    CARDANO(R.drawable.cripto_cardano),
    DOGECOIN(R.drawable.cripto_dogecoin),
    TRON(R.drawable.cripto_tron),
    POLKADOT(R.drawable.cripto_polkadot),
    CHAINLINK(R.drawable.cripto_chainlink),
    AVALANCHE(R.drawable.cripto_avalanche),
    LITECOIN(R.drawable.cripto_litecoin),
    POLYGON(R.drawable.cripto_polygon),
    SHIBA_INU(R.drawable.cripto_shiba_inu),
    STELLAR(R.drawable.cripto_stellar),
    MONERO(R.drawable.cripto_monero),
    BITTENSOR(R.drawable.cripto_bittensor),
    HYPERLIQUID(R.drawable.cripto_hyperliquid),
    SUI(R.drawable.cripto_sui),
    BITCOIN_CASH(R.drawable.cripto_bitcoin_cash),
    NEAR(R.drawable.cripto_near),
    UNISWAP(R.drawable.cripto_uniswap),
    AAVE(R.drawable.cripto_aave),
    ZCASH(R.drawable.cripto_zcash),
    LEO(R.drawable.cripto_leo),
    DAI(R.drawable.cripto_dai),
    ETHENA_USDE(R.drawable.cripto_ethena_usde),
    TONCOIN(R.drawable.cripto_toncoin),
    HEDERA(R.drawable.cripto_hedera),
    INTERNET_COMPUTER(R.drawable.cripto_internet_computer),
    COSMOS(R.drawable.cripto_cosmos),
    APTOS(R.drawable.cripto_aptos),
    ARBITRUM(R.drawable.cripto_arbitrum),
    OPTIMISM(R.drawable.cripto_optimism),
    FILECOIN(R.drawable.cripto_filecoin),
    RENDER(R.drawable.cripto_render),
    ALGORAND(R.drawable.cripto_algorand),
    VECHAIN(R.drawable.cripto_vechain),
    CRONOS(R.drawable.cripto_cronos),
    STRONGHOLD(R.drawable.cripto_stronghold),
    XDC_NETWORK(R.drawable.cripto_xdc);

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
