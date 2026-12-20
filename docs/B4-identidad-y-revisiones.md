# B4 · Identidad y revisiones de las operaciones

## Qué cambia
- `OperacionEntity.id` pasa a texto. Los documentos antiguos (id numérico) se leen tal cual, sin migrar nada.
  Las altas nuevas usan un id aleatorio de 20 caracteres (`nuevoIdOperacion`), como los de Firestore:
  con enteros aleatorios, 10.000 altas tenían un 2,3 % de probabilidad de choque (R03).
- `OperacionCodec` (módulo común) lee los dos esquemas y escribe el nuevo: `revision`, `creada` y `version`.
- Cada guardado escribe la revisión siguiente a la que ve el móvil. Las reglas solo aceptan esa revisión:
  si otro móvil guardó antes, la edición se rechaza y aparece como «Se cambió en otro dispositivo», con
  Reintentar (guarda la tuya sobre la versión nueva) o Descartar. Ya no se pisa en silencio (R11).
- Orden estable con fechas iguales (`ORDEN_CRONOLOGICO`): fecha, alta y, en los antiguos, el número del id.
  Lo usan el coste, la valoración, la gráfica, el historial y el repositorio.

## Compatibilidad
- Una versión antigua de la app no ve las operaciones con id nuevo (solo lee ids numéricos) y, con las reglas
  nuevas, no puede editar (no escribe revisión). Sí puede crear y borrar como antes.
- Orden de despliegue, como en A2: instalar la app nueva en todos tus móviles y después publicar las reglas.

## Pendiente
- Guardar las cifras también como texto decimal exacto (además del número), para que una edición no dependa
  de la precisión de `Double`.
