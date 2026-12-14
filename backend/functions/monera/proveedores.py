"""Llamadas HTTP a los proveedores de mercado, con reintentos y espera creciente.

- CoinGecko (clave Demo en la cabecera x-cg-demo-api-key): precios en euros.
- Nodo público de Bittensor: precio del alpha de una subnet en TAO (respaldo).
- DefiLlama + Frankfurter: cierres diarios en dólares y tipo EUR/USD para los históricos.
"""
import logging
import time
from decimal import Decimal

import httpx

from . import config
from .dinero import decimal

log = logging.getLogger(__name__)

COINGECKO = "https://api.coingecko.com/api/v3"
BITTENSOR_RPC = "https://entrypoint-finney.opentensor.ai/"
DEFILLAMA = "https://coins.llama.fi"
FRANKFURTER = "https://api.frankfurter.dev/v1"


class ErrorProveedor(Exception):
    pass


def _pedir(cliente: httpx.Client, metodo: str, url: str, dormir=time.sleep, **kwargs) -> httpx.Response:
    """Hace la petición; ante 429, 5xx o error de red reintenta con 1 s, 2 s, 4 s."""
    espera = config.ESPERA_INICIAL_S
    ultimo = None
    for intento in range(config.REINTENTOS + 1):
        try:
            respuesta = cliente.request(metodo, url, **kwargs)
            if respuesta.status_code == 429 or respuesta.status_code >= 500:
                ultimo = ErrorProveedor(f"{url} respondió {respuesta.status_code}")
            elif respuesta.status_code >= 400:
                raise ErrorProveedor(f"{url} respondió {respuesta.status_code}")
            else:
                return respuesta
        except httpx.HTTPError as e:
            ultimo = ErrorProveedor(f"{url}: {e}")
        if intento < config.REINTENTOS:
            log.warning("Reintento %s de %s tras: %s", intento + 1, url, ultimo)
            dormir(espera)
            espera *= 2
    raise ultimo


def precios_coingecko(cliente: httpx.Client, ids: list[str], clave: str | None, dormir=time.sleep) -> dict[str, Decimal]:
    """Una sola llamada a coins/markets para todas las monedas (hasta 250). Devuelve id -> precio en euros."""
    if not ids:
        return {}
    cabeceras = {"x-cg-demo-api-key": clave} if clave else {}
    respuesta = _pedir(cliente, "GET", f"{COINGECKO}/coins/markets", dormir=dormir, headers=cabeceras, params={
        "vs_currency": "eur", "ids": ",".join(sorted(set(ids))[:250]), "per_page": 250, "sparkline": "false",
    })
    precios = {}
    for moneda in respuesta.json():
        precio = decimal(moneda.get("current_price"))
        if moneda.get("id") and precio is not None and precio > 0:
            precios[moneda["id"]] = precio
    return precios


def alpha_en_tao(cliente: httpx.Client, netuid: int, dormir=time.sleep) -> Decimal | None:
    """Precio del alpha de una subnet en TAO, leído de la cadena (el nodo devuelve rao: 1 TAO = 1e9 rao)."""
    respuesta = _pedir(cliente, "POST", BITTENSOR_RPC, dormir=dormir, json={
        "jsonrpc": "2.0", "id": 1, "method": "swap_currentAlphaPrice", "params": [netuid],
    })
    rao = decimal(respuesta.json().get("result"))
    return rao / Decimal(1_000_000_000) if rao is not None and rao > 0 else None


def cierres_usd(cliente: httpx.Client, ids: list[str], instante: int, dormir=time.sleep) -> dict[str, Decimal]:
    """Precio en dólares de cada moneda en un instante (una sola llamada para todas)."""
    claves = ",".join(f"coingecko:{i}" for i in ids)
    respuesta = _pedir(cliente, "GET", f"{DEFILLAMA}/prices/historical/{instante}/{claves}", dormir=dormir,
                       params={"searchWidth": "4h"})
    precios = {}
    for clave, datos in (respuesta.json().get("coins") or {}).items():
        precio = decimal(datos.get("price"))
        if precio is not None and precio > 0:
            precios[clave.removeprefix("coingecko:")] = precio
    return precios


def euros_por_dolar(cliente: httpx.Client, fecha: str, dormir=time.sleep) -> Decimal | None:
    """Tipo EUR/USD del Banco Central Europeo para una fecha (o el último día hábil anterior)."""
    respuesta = _pedir(cliente, "GET", f"{FRANKFURTER}/{fecha}", dormir=dormir, params={"base": "USD", "symbols": "EUR"})
    return decimal((respuesta.json().get("rates") or {}).get("EUR"))
