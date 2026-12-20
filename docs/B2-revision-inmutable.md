# B2 · Revisión inmutable

Lo que se enseña en «Revisa la operación» es exactamente lo que se guarda.

| Problema (plan, C07/C08) | Ahora |
|---|---|
| El precio automático cambiaba con el mercado mientras se revisaba | Al abrir la revisión se congela un `BorradorOperacion`; se guarda ese, no el formulario |
| Editar solo la nota recalculaba las unidades desde los euros | Sin tocar cifras se conservan importe, precio y unidades exactos |
| Cambiar BTC por SOL arrastraba un precio escrito a mano | Al cambiar de cripto se vuelve al precio de mercado (y se borra el precio medio del saldo) |
| Fecha anterior con el precio de hoy | Aviso en la revisión y el botón dice «Guardar con el precio de hoy» |
| Compras con fecha futura | El calendario no deja elegir días futuros y la revisión las rechaza |
| Venta de más unidades de las que había | Se compara con lo que había **en la fecha de la venta**, no hoy; aviso, sin bloquear |
| «1.234» se lee como mil doscientos treinta y cuatro | Se sigue leyendo así, pero la revisión avisa de que se ha leído como miles |
| Doble toque en «Confirmar» | El borrador lleva un id estable: dos toques escriben el mismo documento |

Lógica pura y común (Android/iOS) en `shared/.../Borrador.kt` y `EntradaDecimal.kt`, con `BorradorTest`.
