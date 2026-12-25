"""Repositorio en memoria con el mismo comportamiento que FirestoreRepositorio."""
from datetime import datetime

import httpx

from monera import alertas as al


class RepoFalso:
    def __init__(self):
        self.docs: dict[tuple[str, str], dict] = {}   # (uid, id) -> datos de la alerta
        self.dispositivos: dict[str, dict[str, datetime]] = {}
        self.umbrales: dict[str, dict] = {}
        self.cartera: dict[str, dict] = {}
        self.consumo: dict = {}
        self.precios: dict | None = None
        self.cierres: dict[str, dict] = {}
        self.avisos: dict[str, dict] = {}

    def poner_alerta(self, uid, id_, datos):
        self.docs[(uid, id_)] = datos | {"umbralNum": float(datos["umbral"].replace(",", "."))}
        from monera import servicio
        servicio.indexar_alerta(self, uid, id_, None, self.docs[(uid, id_)])

    def leer_umbrales(self):
        return self.umbrales

    def leer_alertas_cartera(self):
        return [al.Alerta.desde_documento(v["uid"], v["id"], v) for v in self.cartera.values()]

    def alertas(self, moneda, estado, direccion, campo, limite):
        ops = {(al.ACTIVA, al.ARRIBA): lambda v: v <= limite, (al.ACTIVA, al.ABAJO): lambda v: v >= limite,
               (al.DISPARADA, al.ARRIBA): lambda v: v >= limite, (al.DISPARADA, al.ABAJO): lambda v: v <= limite}
        lista = []
        for (uid, id_), d in self.docs.items():
            if d.get("estado", al.ACTIVA) == estado and d.get("moneda") == moneda and d.get("direccion") == direccion \
                    and d.get(campo) is not None and ops[(estado, direccion)](d[campo]):
                lista.append(al.Alerta.desde_documento(uid, id_, d))
        return lista

    def actualizar_alerta(self, uid, id_, cambios):
        antes = dict(self.docs[(uid, id_)])
        self.docs[(uid, id_)] |= cambios
        from monera import servicio
        servicio.indexar_alerta(self, uid, id_, antes, self.docs[(uid, id_)])

    def tokens(self, uid):
        return list(self.dispositivos.get(uid, {}))

    def borrar_tokens(self, uid, tokens):
        for t in tokens:
            self.dispositivos.get(uid, {}).pop(t, None)

    def borrar_tokens_antiguos(self, antes_de):
        n = 0
        for tokens in self.dispositivos.values():
            for t in [t for t, f in tokens.items() if f < antes_de]:
                del tokens[t]
                n += 1
        return n

    def borrar_avisos_antiguos(self, antes_de):
        viejos = [uid for uid, d in self.avisos.items() if d["fecha"] < antes_de]
        for uid in viejos:
            del self.avisos[uid]
        return len(viejos)

    def reservar_aviso(self, uid, fecha, maximo):
        d = self.avisos.get(uid, {})
        cuenta = d.get("cuenta", 0) if d.get("fecha") == fecha else 0
        if cuenta >= maximo:
            return False
        self.avisos[uid] = {"fecha": fecha, "cuenta": cuenta + 1}
        return True

    def leer_consumo(self):
        return dict(self.consumo)

    def guardar_consumo(self, cambios):
        self.consumo |= cambios

    def guardar_precios(self, precios, ahora):
        self.precios = precios

    def guardar_cierres(self, fecha, precios):
        for m, p in precios.items():
            self.cierres.setdefault(m, {})[fecha] = p

    # Índices, con la misma semántica que en Firestore
    def recalcular_indice(self, moneda, netuid):
        def valores(estado, direccion, campo):
            return [d[campo] for d in self.docs.values() if d.get("moneda") == moneda and d.get("estado", al.ACTIVA) == estado
                    and d.get("direccion") == direccion and d.get(campo) is not None]
        from decimal import Decimal as D
        resumen = al.indice_moneda(*[[D(str(v)) for v in valores(*g)] for g in (
            (al.ACTIVA, al.ARRIBA, "umbralNum"), (al.ACTIVA, al.ABAJO, "umbralNum"),
            (al.DISPARADA, al.ARRIBA, "rearmeNum"), (al.DISPARADA, al.ABAJO, "rearmeNum"))])
        if resumen and netuid is not None:
            resumen["netuid"] = netuid
        if resumen:
            self.umbrales[moneda] = resumen
        else:
            self.umbrales.pop(moneda, None)
        return resumen

    def actualizar_indice_cartera(self, uid, id_, datos):
        clave = f"{uid}-{id_}"
        if datos is None or datos.get("tipo") != al.CARTERA or datos.get("estado", al.ACTIVA) not in (al.ACTIVA, al.DISPARADA):
            self.cartera.pop(clave, None)
        else:
            self.cartera[clave] = dict(datos) | {"uid": uid, "id": id_}


class Proveedores:
    """Servidor HTTP falso: responde como CoinGecko, el nodo de Bittensor, DefiLlama y Frankfurter."""

    def __init__(self, precios=None, alpha_rao=None, fallos_coingecko=0):
        self.precios = precios or {}
        self.alpha_rao = alpha_rao
        self.fallos = fallos_coingecko
        self.llamadas: list[httpx.Request] = []

    def __call__(self, request: httpx.Request) -> httpx.Response:
        self.llamadas.append(request)
        url = request.url.host
        if "coingecko" in url:
            if self.fallos:
                self.fallos -= 1
                return httpx.Response(429)
            ids = request.url.params["ids"].split(",")
            return httpx.Response(200, json=[{"id": i, "current_price": self.precios[i]} for i in ids if i in self.precios])
        if "opentensor" in url:
            return httpx.Response(200, json={"jsonrpc": "2.0", "id": 1, "result": self.alpha_rao})
        if "llama" in url:
            return httpx.Response(200, json={"coins": {"coingecko:bitcoin": {"price": 100000}, "coingecko:ethereum": {"price": 3000}}})
        if "frankfurter" in url:
            return httpx.Response(200, json={"rates": {"EUR": 0.9}})
        return httpx.Response(404)

    def cliente(self):
        return httpx.Client(transport=httpx.MockTransport(self))

    def a(self, host):
        return [r for r in self.llamadas if host in r.url.host]
