package com.josemanuel.monera.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.josemanuel.monera.data.FichaCripto
import com.josemanuel.monera.ui.recursos.Res
import com.josemanuel.monera.ui.recursos.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Logo redondo de una cripto sobre fondo blanco (igual en Android e iPhone). */
@Composable
fun LogoCripto(cripto: FichaCripto, tamano: Dp = 32.dp) {
    Image(
        painter = painterResource(cripto.icono),
        contentDescription = null, // Siempre va junto al nombre: así no se lee dos veces
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(Color.White)
    )
}

/** Imagen del logo de cada cripto del catálogo. */
val FichaCripto.icono: DrawableResource
    get() = when (this) {
    FichaCripto.BITCOIN -> Res.drawable.cripto_bitcoin
    FichaCripto.ETHEREUM -> Res.drawable.cripto_ethereum
    FichaCripto.TETHER -> Res.drawable.cripto_tether
    FichaCripto.BNB -> Res.drawable.cripto_bnb
    FichaCripto.SOLANA -> Res.drawable.cripto_solana
    FichaCripto.XRP -> Res.drawable.cripto_xrp
    FichaCripto.USD_COIN -> Res.drawable.cripto_usd_coin
    FichaCripto.CARDANO -> Res.drawable.cripto_cardano
    FichaCripto.DOGECOIN -> Res.drawable.cripto_dogecoin
    FichaCripto.TRON -> Res.drawable.cripto_tron
    FichaCripto.POLKADOT -> Res.drawable.cripto_polkadot
    FichaCripto.CHAINLINK -> Res.drawable.cripto_chainlink
    FichaCripto.AVALANCHE -> Res.drawable.cripto_avalanche
    FichaCripto.LITECOIN -> Res.drawable.cripto_litecoin
    FichaCripto.POLYGON -> Res.drawable.cripto_polygon
    FichaCripto.SHIBA_INU -> Res.drawable.cripto_shiba_inu
    FichaCripto.STELLAR -> Res.drawable.cripto_stellar
    FichaCripto.MONERO -> Res.drawable.cripto_monero
    FichaCripto.BITTENSOR -> Res.drawable.cripto_bittensor
    FichaCripto.HYPERLIQUID -> Res.drawable.cripto_hyperliquid
    FichaCripto.SUI -> Res.drawable.cripto_sui
    FichaCripto.BITCOIN_CASH -> Res.drawable.cripto_bitcoin_cash
    FichaCripto.NEAR -> Res.drawable.cripto_near
    FichaCripto.UNISWAP -> Res.drawable.cripto_uniswap
    FichaCripto.AAVE -> Res.drawable.cripto_aave
    FichaCripto.ZCASH -> Res.drawable.cripto_zcash
    FichaCripto.LEO -> Res.drawable.cripto_leo
    FichaCripto.DAI -> Res.drawable.cripto_dai
    FichaCripto.ETHENA_USDE -> Res.drawable.cripto_ethena_usde
    FichaCripto.TONCOIN -> Res.drawable.cripto_toncoin
    FichaCripto.HEDERA -> Res.drawable.cripto_hedera
    FichaCripto.INTERNET_COMPUTER -> Res.drawable.cripto_internet_computer
    FichaCripto.COSMOS -> Res.drawable.cripto_cosmos
    FichaCripto.APTOS -> Res.drawable.cripto_aptos
    FichaCripto.ARBITRUM -> Res.drawable.cripto_arbitrum
    FichaCripto.OPTIMISM -> Res.drawable.cripto_optimism
    FichaCripto.FILECOIN -> Res.drawable.cripto_filecoin
    FichaCripto.RENDER -> Res.drawable.cripto_render
    FichaCripto.ALGORAND -> Res.drawable.cripto_algorand
    FichaCripto.VECHAIN -> Res.drawable.cripto_vechain
    FichaCripto.CRONOS -> Res.drawable.cripto_cronos
    FichaCripto.STRONGHOLD -> Res.drawable.cripto_stronghold
    FichaCripto.XDC_NETWORK -> Res.drawable.cripto_xdc
    }
