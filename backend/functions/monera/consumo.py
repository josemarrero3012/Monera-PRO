"""Control de consumo de los proveedores: cuota de CoinGecko y cortocircuito ante fallos.

El estado vive en el documento sistema/consumo y se pasa como diccionario, para probarlo sin Firestore.
"""
from dataclasses import dataclass
from datetime import datetime

from . import config


@dataclass
class Decision:
    llamar: bool
    motivo: str = ""


def _claves(ahora: datetime) -> tuple[str, str]:
    return ahora.strftime("%Y-%m"), ahora.strftime("%Y-%m-%d")


def usadas(estado: dict, ahora: datetime) -> tuple[int, int]:
    """Llamadas a CoinGecko de este mes y de hoy (cero si el contador es de otro periodo)."""
    mes, dia = _claves(ahora)
    del_mes = estado.get("coingeckoMes", 0) if estado.get("mes") == mes else 0
    del_dia = estado.get("coingeckoDia", 0) if estado.get("dia") == dia else 0
    return del_mes, del_dia


def puede_llamar_coingecko(estado: dict, ahora: datetime, ejecucion: int) -> Decision:
    """Respeta la cuota del plan Demo y el cortocircuito. `ejecucion` es el número de la ejecución en el día."""
    pausado_hasta = estado.get("coingeckoPausadoHasta")
    if pausado_hasta and ahora.timestamp() < pausado_hasta:
        return Decision(False, "cortocircuito")
    del_mes, del_dia = usadas(estado, ahora)
    if del_mes >= config.COINGECKO_LIMITE_MES:
        return Decision(False, "cuota mensual agotada")
    if del_dia >= config.COINGECKO_LIMITE_DIA:
        return Decision(False, "cuota diaria agotada")
    if del_mes >= config.COINGECKO_LIMITE_MES * config.COINGECKO_UMBRAL_AHORRO and ejecucion % 2 == 1:
        return Decision(False, "modo ahorro (80 % de la cuota)")
    return Decision(True)


def anotar_llamada(estado: dict, ahora: datetime, cuantas: int = 1) -> dict:
    """Cambios para sistema/consumo tras llamar a CoinGecko."""
    mes, dia = _claves(ahora)
    del_mes, del_dia = usadas(estado, ahora)
    return {"mes": mes, "dia": dia, "coingeckoMes": del_mes + cuantas, "coingeckoDia": del_dia + cuantas}


def anotar_resultado(estado: dict, proveedor: str, ok: bool, ahora: datetime) -> dict:
    """Cuenta fallos seguidos; al llegar a FALLOS_PARA_CORTAR, pausa el proveedor un rato."""
    clave_fallos, clave_pausa = f"{proveedor}Fallos", f"{proveedor}PausadoHasta"
    if ok:
        return {clave_fallos: 0, clave_pausa: None}
    fallos = estado.get(clave_fallos, 0) + 1
    cambios = {clave_fallos: fallos}
    if fallos >= config.FALLOS_PARA_CORTAR:
        cambios[clave_fallos] = 0
        cambios[clave_pausa] = ahora.timestamp() + config.PAUSA_TRAS_FALLOS_S
    return cambios


def proveedor_pausado(estado: dict, proveedor: str, ahora: datetime) -> bool:
    hasta = estado.get(f"{proveedor}PausadoHasta")
    return bool(hasta) and ahora.timestamp() < hasta
