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

## Pendiente (siguientes pasos de B3)
- Serie del patrimonio por instante: `valorEnStakingEnInstante` aún suma 0 si falta el precio de un staking (C16).
- Earn, detalle de cripto, Amigos y Resumen todavía calculan su parte por su cuenta.
- C11: verificar con datos reales la unidad del precio alpha leído por RPC.
