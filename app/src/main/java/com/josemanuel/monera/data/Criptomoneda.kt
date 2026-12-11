package com.josemanuel.monera.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.josemanuel.monera.R

enum class Criptomoneda(
    val nombre: String,
    val simbolo: String,
    val color: Color,
    val idCoinGecko: String,
    @DrawableRes val icono: Int
) {
    BITCOIN("Bitcoin", "BTC", Color(0xFFF7931A), "bitcoin", R.drawable.cripto_bitcoin),
    ETHEREUM("Ethereum", "ETH", Color(0xFF627EEA), "ethereum", R.drawable.cripto_ethereum),
    TETHER("Tether", "USDT", Color(0xFF26A17B), "tether", R.drawable.cripto_tether),
    BNB("BNB", "BNB", Color(0xFFF3BA2F), "binancecoin", R.drawable.cripto_bnb),
    SOLANA("Solana", "SOL", Color(0xFF9945FF), "solana", R.drawable.cripto_solana),
    XRP("XRP", "XRP", Color(0xFF000000), "ripple", R.drawable.cripto_xrp),
    USD_COIN("USD Coin", "USDC", Color(0xFF2775CA), "usd-coin", R.drawable.cripto_usd_coin),
    CARDANO("Cardano", "ADA", Color(0xFF0033AD), "cardano", R.drawable.cripto_cardano),
    DOGECOIN("Dogecoin", "DOGE", Color(0xFFC2A633), "dogecoin", R.drawable.cripto_dogecoin),
    TRON("TRON", "TRX", Color(0xFFEB0029), "tron", R.drawable.cripto_tron),
    POLKADOT("Polkadot", "DOT", Color(0xFFE6007A), "polkadot", R.drawable.cripto_polkadot),
    CHAINLINK("Chainlink", "LINK", Color(0xFF2A5ADA), "chainlink", R.drawable.cripto_chainlink),
    AVALANCHE("Avalanche", "AVAX", Color(0xFFE84142), "avalanche-2", R.drawable.cripto_avalanche),
    LITECOIN("Litecoin", "LTC", Color(0xFF345D9D), "litecoin", R.drawable.cripto_litecoin),
    POLYGON("Polygon", "POL", Color(0xFF8247E5), "polygon-ecosystem-token", R.drawable.cripto_polygon),
    SHIBA_INU("Shiba Inu", "SHIB", Color(0xFFFFA409), "shiba-inu", R.drawable.cripto_shiba_inu),
    STELLAR("Stellar", "XLM", Color(0xFF000000), "stellar", R.drawable.cripto_stellar),
    MONERO("Monero", "XMR", Color(0xFFFF6600), "monero", R.drawable.cripto_monero),
    BITTENSOR("Bittensor", "TAO", Color(0xFF000000), "bittensor", R.drawable.cripto_bittensor),
    HYPERLIQUID("Hyperliquid", "HYPE", Color(0xFF97FCE4), "hyperliquid", R.drawable.cripto_hyperliquid),
    SUI("Sui", "SUI", Color(0xFF4DA2FF), "sui", R.drawable.cripto_sui),
    BITCOIN_CASH("Bitcoin Cash", "BCH", Color(0xFF8DC351), "bitcoin-cash", R.drawable.cripto_bitcoin_cash),
    NEAR("NEAR Protocol", "NEAR", Color(0xFF00EC97), "near", R.drawable.cripto_near),
    UNISWAP("Uniswap", "UNI", Color(0xFFFF007A), "uniswap", R.drawable.cripto_uniswap),
    AAVE("Aave", "AAVE", Color(0xFFB6509E), "aave", R.drawable.cripto_aave);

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
