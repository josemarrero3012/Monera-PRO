# B3 · Una valoración para toda la app

## Qué cambia
- `valorarCartera` (módulo común, `Valoracion.kt`) valora de una vez lo disponible y lo que está en Earn, y dice qué
  activos no tienen precio (`faltantes`) y si la valoración es `COMPLETA`, `PARCIAL` o `SIN_ACTIVOS`.
  Un precio que falta no cuenta como cero: deja la valoración parcial.
- Cartera (Inicio) y Alertas usan esa misma función (`valorarCartera` de `Cartera.kt` adapta stakings y precios).
- Si todo está en Earn, Cartera ya no invita a «tu primera compra».
- Alertas de cartera (C09): todas las posiciones viajan al servidor. Las subnets que CoinGecko no cotiza van como
  `subnet-<netuid>` y el backend las valora leyendo la cadena (alpha × TAO). Lo que no tiene cotización en ningún
  sitio va como `sin-cotizacion-…`: el backend no puede valorarlo y no evalúa la alerta, así que nunca avisa con la
  cartera a medias (el caso 900 € + 200 € en una subnet con aviso por debajo de 1.000 €). La app no deja crear
  alertas de cartera en ese caso.
- La lista de alertas no enseña como «Ahora …» un total parcial.

## Despliegue
- Backend: `firebase deploy --only functions` tras fusionar (respaldo por la cadena para `subnet-N`).
  Hasta entonces, las claves `subnet-N` no tienen precio y esas alertas simplemente no se evalúan.
- Al recalcular, la app actualiza las posiciones de las alertas de cartera existentes con las claves nuevas.

## Segunda parte
- Earn recibe la misma `ValoracionCartera` (total, parcial y % del patrimonio iguales que en Cartera).
- Gráfica del patrimonio: si falta el precio de un staking en un instante, no hay gráfica (antes contaba 0, C16).
- Amigos: lo que compartes (reparto, meses, rendimiento) sale de la misma valoración, con Earn sumado a la cripto
  de la que sale (una subnet, a TAO). No se publica mientras falte el precio de algo en Earn.

## Pendiente
- C11: verificar con datos reales la unidad del precio alpha leído por RPC.
- Detalle de cripto aún calcula su parte por su cuenta.
