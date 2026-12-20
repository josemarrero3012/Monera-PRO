# B1 · Escritura recuperable

Firestore aplica cada cambio en el móvil al momento y lo sube cuando hay red. Si el servidor lo rechaza
(reglas, cuenta cambiada…), el documento vuelve a como estaba sin avisar. Desde B1:

| Situación | Qué ve el usuario |
|---|---|
| Guardar con red | «Operación guardada» cuando el servidor responde |
| Guardar sin red | «Guardado sin conexión · se subirá cuando vuelva la red» y la fila marca «Pendiente de subir» |
| El servidor lo rechaza | Aviso de error, la fila (o el aviso del historial) marca «No se ha guardado» y se puede **Reintentar** o **Descartar** |
| Se cierra la app antes de saberlo | El cambio queda apuntado en el móvil (por cuenta) y se concilia con la siguiente lectura del servidor |
| Cuenta sin datos en la caché | «Cargando tus operaciones…» en vez de «registra tu primera compra» hasta que responde el servidor |

## Piezas

- `shared/.../Sincronizacion.kt` (común Android/iOS): `CambioOperacion`, `conciliar`, `estadosSync`,
  `registrar` / `confirmar` / `rechazar` y `estadoCarga`. Pruebas en `SincronizacionTest`.
- `OperacionRepository`: escucha con `MetadataChanges.INCLUDE` (documentos con `hasPendingWrites`), apunta
  cada alta, edición o borrado antes de escribir y sigue la tarea de Firestore. Expone `estados`,
  `rechazados` y `carga`.
- `CambiosGuardados.kt`: copia en `SharedPreferences` (`cambios_monera`, clave `cambios_{uid}`), fuera de las
  copias de seguridad.
- `StakingRepository`: ya no da los stakings por cargados con una caché vacía.

## Fuera de este paquete

- Perfil y staking no muestran todavía el estado por documento (staking ya avisaba de los rechazos).
- Conflictos entre dos móviles (revisión por documento) e IDs generados: B4.
- Una conciliación tras reinicio no distingue «lo rechazó el servidor» de «lo cambió otro dispositivo»:
  en ambos casos se ofrece reintentar con el borrador.
