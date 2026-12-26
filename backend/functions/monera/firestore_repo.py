"""Repositorio real sobre Firestore (Admin SDK). Solo el backend escribe en sistema/, mercado/ e historicos/."""
from datetime import datetime

from google.cloud import firestore
from google.cloud.firestore_v1.base_query import FieldFilter

from . import alertas as al

# Para cada grupo (estado, dirección): campo y operador que encuentran las alertas que cruzan el precio
_OPERADOR = {
    (al.ACTIVA, al.ARRIBA): "<=",      # umbral <= precio: el precio ya lo ha superado
    (al.ACTIVA, al.ABAJO): ">=",       # umbral >= precio: el precio ya ha bajado de él
    (al.DISPARADA, al.ARRIBA): ">=",   # rearme >= precio: ha vuelto por debajo del margen
    (al.DISPARADA, al.ABAJO): "<=",
}


def _ruta(*partes: str) -> str:
    """Ruta de campo segura aunque el id tenga guiones (avalanche-2, usd-coin)."""
    return firestore.FieldPath(*partes).to_api_repr()


class FirestoreRepositorio:
    def __init__(self, db: firestore.Client):
        self.db = db
        self.umbrales_ref = db.document("sistema/umbrales")
        self.cartera_ref = db.document("sistema/alertasCartera")
        self.consumo_ref = db.document("sistema/consumo")

    # --- Lectura para la evaluación ---
    def leer_umbrales(self) -> dict[str, dict]:
        snap = self.umbrales_ref.get()
        return (snap.to_dict() or {}).get("monedas", {}) if snap.exists else {}

    def leer_alertas_cartera(self) -> list[al.Alerta]:
        snap = self.cartera_ref.get()
        datos = (snap.to_dict() or {}).get("alertas", {}) if snap.exists else {}
        lista = []
        for valor in datos.values():
            alerta = al.Alerta.desde_documento(valor.get("uid", ""), valor.get("id", ""), valor)
            if alerta and alerta.uid and alerta.id:
                lista.append(alerta)
        return lista

    def alertas(self, moneda: str, estado: str, direccion: str, campo: str, limite: float) -> list[al.Alerta]:
        consulta = (self.db.collection_group("alertas")
                    .where(filter=FieldFilter("estado", "==", estado))
                    .where(filter=FieldFilter("moneda", "==", moneda))
                    .where(filter=FieldFilter("direccion", "==", direccion))
                    .where(filter=FieldFilter(campo, _OPERADOR[(estado, direccion)], limite)))
        lista = []
        for doc in consulta.stream():
            uid = doc.reference.parent.parent.id
            alerta = al.Alerta.desde_documento(uid, doc.id, doc.to_dict())
            if alerta:
                lista.append(alerta)
        return lista

    def actualizar_alerta(self, uid: str, id_: str, cambios: dict) -> None:
        self.db.document(f"usuarios/{uid}/alertas/{id_}").update(cambios)

    # --- Dispositivos y cupo de avisos ---
    def tokens(self, uid: str) -> list[str]:
        return [d.id for d in self.db.collection(f"usuarios/{uid}/dispositivos").stream()]

    def borrar_tokens(self, uid: str, tokens: list[str]) -> None:
        lote = self.db.batch()
        for token in tokens:
            lote.delete(self.db.document(f"usuarios/{uid}/dispositivos/{token}"))
        lote.commit()

    def borrar_tokens_antiguos(self, antes_de: datetime) -> int:
        viejos = self.db.collection_group("dispositivos").where(filter=FieldFilter("actualizado", "<", antes_de)).stream()
        borrados = 0
        for doc in viejos:
            doc.reference.delete()
            borrados += 1
        return borrados

    def borrar_avisos_antiguos(self, antes_de: str) -> int:
        viejos = self.db.collection("avisosDiarios").where(filter=FieldFilter("fecha", "<", antes_de)).stream()
        borrados = 0
        for doc in viejos:
            doc.reference.delete()
            borrados += 1
        return borrados

    def reservar_aviso(self, uid: str, fecha: str, maximo: int) -> bool:
        ref = self.db.document(f"avisosDiarios/{uid}")

        @firestore.transactional
        def reservar(transaccion) -> bool:
            datos = ref.get(transaction=transaccion).to_dict() or {}
            cuenta = datos.get("cuenta", 0) if datos.get("fecha") == fecha else 0
            if cuenta >= maximo:
                return False
            transaccion.set(ref, {"fecha": fecha, "cuenta": cuenta + 1})
            return True

        return reservar(self.db.transaction())

    # --- Consumo, precios e históricos ---
    def leer_consumo(self) -> dict:
        snap = self.consumo_ref.get()
        return (snap.to_dict() or {}) if snap.exists else {}

    def guardar_consumo(self, cambios: dict) -> None:
        self.consumo_ref.set(cambios, merge=True)

    def guardar_precios(self, precios: dict[str, str], ahora: datetime) -> None:
        self.db.document("mercado/precios").set({"eur": precios, "actualizado": ahora, "fuente": "CoinGecko"})

    def guardar_cierres(self, fecha: str, precios: dict[str, str]) -> None:
        lote = self.db.batch()
        for moneda, precio in precios.items():
            lote.set(self.db.document(f"historicos/{moneda}"), {"cierres": {fecha: precio}, "moneda": "EUR"}, merge=True)
        lote.commit()

    # --- Índices que mantiene el disparador indexar_alerta ---
    def _extremo(self, moneda: str, estado: str, direccion: str, campo: str, descendente: bool) -> float | None:
        consulta = (self.db.collection_group("alertas")
                    .where(filter=FieldFilter("estado", "==", estado))
                    .where(filter=FieldFilter("moneda", "==", moneda))
                    .where(filter=FieldFilter("direccion", "==", direccion))
                    .order_by(campo, direction=firestore.Query.DESCENDING if descendente else firestore.Query.ASCENDING)
                    .limit(1))
        for doc in consulta.stream():
            valor = doc.get(campo)
            return float(valor) if isinstance(valor, (int, float)) else None
        return None

    def recalcular_indice(self, moneda: str, netuid: int | None) -> dict | None:
        """4 lecturas como mucho: el umbral más cercano en cada sentido y estado."""
        valores = {
            "arriba": self._extremo(moneda, al.ACTIVA, al.ARRIBA, "umbralNum", False),
            "abajo": self._extremo(moneda, al.ACTIVA, al.ABAJO, "umbralNum", True),
            "rearmeArriba": self._extremo(moneda, al.DISPARADA, al.ARRIBA, "rearmeNum", True),
            "rearmeAbajo": self._extremo(moneda, al.DISPARADA, al.ABAJO, "rearmeNum", False),
        }
        resumen = {k: v for k, v in valores.items() if v is not None}
        if resumen and netuid is not None:
            resumen["netuid"] = netuid
        self._poner_entrada(self.umbrales_ref, "monedas", moneda, resumen or None)
        return resumen or None

    def _poner_entrada(self, ref, mapa: str, clave: str, valor: dict | None) -> None:
        """Sustituye entera una entrada de un mapa (set con merge mezclaría claves viejas)."""
        existe = ref.get().exists
        if valor is None:
            if existe:
                ref.update({_ruta(mapa, clave): firestore.DELETE_FIELD})
        elif existe:
            ref.update({_ruta(mapa, clave): valor})
        else:
            ref.set({mapa: {clave: valor}})

    def actualizar_indice_cartera(self, uid: str, id_: str, datos: dict | None) -> None:
        clave = f"{uid}-{id_}"
        if datos is None or datos.get("tipo") != al.CARTERA or datos.get("estado") not in (al.ACTIVA, al.DISPARADA):
            self._poner_entrada(self.cartera_ref, "alertas", clave, None)
            return
        entrada = {k: datos[k] for k in ("tipo", "direccion", "umbral", "estado", "unaVez", "posiciones", "nombre") if k in datos}
        self._poner_entrada(self.cartera_ref, "alertas", clave, entrada | {"uid": uid, "id": id_})
