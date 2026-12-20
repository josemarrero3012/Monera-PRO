package com.josemanuel.monera.data

/**
 * Catálogo de criptomonedas, igual en Android y en iOS: nombre, símbolo, color de marca (ARGB) e id de CoinGecko.
 * El orden importa (es el de las listas). Android añade a cada una su icono en [Criptomoneda].
 */
enum class FichaCripto(
    val nombre: String,
    val simbolo: String,
    val colorArgb: Long,
    val idCoinGecko: String
) {
    BITCOIN("Bitcoin", "BTC", 0xFFF7931A, "bitcoin"),
    ETHEREUM("Ethereum", "ETH", 0xFF627EEA, "ethereum"),
    TETHER("Tether", "USDT", 0xFF26A17B, "tether"),
    BNB("BNB", "BNB", 0xFFF3BA2F, "binancecoin"),
    SOLANA("Solana", "SOL", 0xFF9945FF, "solana"),
    XRP("XRP", "XRP", 0xFF000000, "ripple"),
    USD_COIN("USD Coin", "USDC", 0xFF2775CA, "usd-coin"),
    CARDANO("Cardano", "ADA", 0xFF0033AD, "cardano"),
    DOGECOIN("Dogecoin", "DOGE", 0xFFC2A633, "dogecoin"),
    TRON("TRON", "TRX", 0xFFEB0029, "tron"),
    POLKADOT("Polkadot", "DOT", 0xFFE6007A, "polkadot"),
    CHAINLINK("Chainlink", "LINK", 0xFF2A5ADA, "chainlink"),
    AVALANCHE("Avalanche", "AVAX", 0xFFE84142, "avalanche-2"),
    LITECOIN("Litecoin", "LTC", 0xFF345D9D, "litecoin"),
    POLYGON("Polygon", "POL", 0xFF8247E5, "polygon-ecosystem-token"),
    SHIBA_INU("Shiba Inu", "SHIB", 0xFFFFA409, "shiba-inu"),
    STELLAR("Stellar", "XLM", 0xFF000000, "stellar"),
    MONERO("Monero", "XMR", 0xFFFF6600, "monero"),
    BITTENSOR("Bittensor", "TAO", 0xFF000000, "bittensor"),
    HYPERLIQUID("Hyperliquid", "HYPE", 0xFF97FCE4, "hyperliquid"),
    SUI("Sui", "SUI", 0xFF4DA2FF, "sui"),
    BITCOIN_CASH("Bitcoin Cash", "BCH", 0xFF8DC351, "bitcoin-cash"),
    NEAR("NEAR Protocol", "NEAR", 0xFF00EC97, "near"),
    UNISWAP("Uniswap", "UNI", 0xFFFF007A, "uniswap"),
    AAVE("Aave", "AAVE", 0xFFB6509E, "aave"),
    ZCASH("Zcash", "ZEC", 0xFFF4B728, "zcash"),
    LEO("UNUS SED LEO", "LEO", 0xFF1B1B3A, "leo-token"),
    DAI("Dai", "DAI", 0xFFF5AC37, "dai"),
    ETHENA_USDE("Ethena USDe", "USDE", 0xFF111111, "ethena-usde"),
    TONCOIN("Toncoin", "TON", 0xFF0098EA, "the-open-network"),
    HEDERA("Hedera", "HBAR", 0xFF222222, "hedera-hashgraph"),
    INTERNET_COMPUTER("Internet Computer", "ICP", 0xFF29ABE2, "internet-computer"),
    COSMOS("Cosmos", "ATOM", 0xFF2E3148, "cosmos"),
    APTOS("Aptos", "APT", 0xFF06F7F7, "aptos"),
    ARBITRUM("Arbitrum", "ARB", 0xFF28A0F0, "arbitrum"),
    OPTIMISM("Optimism", "OP", 0xFFFF0420, "optimism"),
    FILECOIN("Filecoin", "FIL", 0xFF0090FF, "filecoin"),
    RENDER("Render", "RENDER", 0xFFCF1011, "render-token"),
    ALGORAND("Algorand", "ALGO", 0xFF000000, "algorand"),
    VECHAIN("VeChain", "VET", 0xFF15BDFF, "vechain"),
    CRONOS("Cronos", "CRO", 0xFF002D74, "crypto-com-chain"),
    STRONGHOLD("Stronghold", "SHX", 0xFF0A3DE0, "stronghold-token"),
    XDC_NETWORK("XDC Network", "XDC", 0xFF244B81, "xdce-crowd-sale");

    companion object {
        val idsCoinGecko: String = entries.joinToString(",") { it.idCoinGecko }

        fun desdeIdCoinGecko(id: String): FichaCripto? = entries.find { it.idCoinGecko == id }

        /** Busca la cripto a partir del nombre guardado en la base de datos (nombre del enum o nombre visible). */
        fun desdeNombreGuardado(nombreGuardado: String): FichaCripto? = entries.find {
            it.name.equals(nombreGuardado, ignoreCase = true) ||
                it.nombre.equals(nombreGuardado, ignoreCase = true)
        }
    }
}

/** Clave con la que se agrupan las operaciones de una cripto: la del catálogo o, si no está, su nombre en mayúsculas. */
fun claveCartera(operacion: OperacionEntity): String =
    FichaCripto.desdeNombreGuardado(operacion.nombreCriptomoneda)?.name ?: operacion.nombreCriptomoneda.uppercase()
