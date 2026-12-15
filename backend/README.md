# Backend de Monera (Fase 3)

Cloud Functions para Firebase escritas en Python. Revisan las alertas de los usuarios cada 5 minutos,
también con la app cerrada, y envían el aviso con Firebase Cloud Messaging. Una vez al día guardan el
cierre de cada moneda en `historicos/{moneda}`.

La app sigue pidiendo los precios a CoinGecko cada 60 s mientras está abierta, igual que antes. El backend
solo hace falta para las alertas: si está parado, la app funciona igual.

## Qué hay

| Función | Cuándo | Qué hace |
|---|---|---|
| `actualizar_mercado` | cada 5 min (europe-west1) | Si hay alertas activas, pide los precios en 1 llamada a CoinGecko, mira qué umbrales se han cruzado y avisa. Las de cartera, cada 15 min. Sin alertas no llama a nadie. |
| `mantenimiento_diario` | 02:15 (Madrid), en europe-west1 | Cierre del día anterior en euros (DefiLlama + Frankfurter), borra tokens de móviles de hace más de 60 días y resume el consumo. |
| `indexar_alerta` | al crear o cambiar una alerta | Mantiene `sistema/umbrales` y `sistema/alertasCartera`, para que cada revisión lea 1 documento en vez de todas las alertas. |
| `cortar_facturacion` | aviso del presupuesto | Si el gasto pasa de 0 €, desactiva la facturación del proyecto (interruptor de emergencia). |

Control de consumo (`monera/consumo.py`): como mucho 9.000 llamadas al mes a CoinGecko (el plan Demo
da 10.000), 330 al día, y a partir del 80 % se revisa cada 10 min. Si un proveedor falla 3 veces seguidas se
deja en pausa 30 min. Cada usuario recibe como mucho 10 avisos al día. Todo queda en `sistema/consumo`.

## Coste

El objetivo es **0 €**. Con el uso de un proyecto personal todo cabe en las cuotas gratuitas del plan Blaze
(2 millones de invocaciones al mes, 50.000 lecturas de Firestore al día, FCM gratis, 3 tareas de Cloud
Scheduler gratis por cuenta de facturación; aquí se usan 2). Aun así, Cloud Functions exige el plan Blaze, así
que se pone un presupuesto de 1 € y un corte automático.

## Desplegarlo (una sola vez)

Necesitas [Firebase CLI](https://firebase.google.com/docs/cli) y, para el paso 3, [gcloud](https://cloud.google.com/sdk/docs/install).

1. **Plan Blaze.** Consola de Firebase → monera-pro-ac77c → *Uso y facturación* → *Modificar plan* → Blaze.
2. **Tema para los avisos del presupuesto:**
   ```
   gcloud config set project monera-pro-ac77c
   gcloud services enable cloudbilling.googleapis.com pubsub.googleapis.com
   gcloud pubsub topics create presupuesto-monera
   ```
3. **Presupuesto de 1 €.** Consola de Google Cloud → *Facturación* → *Presupuestos y alertas* → *Crear
   presupuesto*: proyecto monera-pro-ac77c, importe 1 €, umbrales 50 %, 90 % y 100 %. En *Gestionar
   notificaciones* marca *Conectar un tema de Pub/Sub* y elige `presupuesto-monera`.
4. **Permiso para el corte.** La función corre con la cuenta de servicio de Compute
   (`NÚMERO_DEL_PROYECTO-compute@developer.gserviceaccount.com`). Dale el rol *Gestor de facturación de
   proyectos* para que pueda quitar la facturación:
   ```
   gcloud projects add-iam-policy-binding monera-pro-ac77c \
     --member="serviceAccount:NÚMERO_DEL_PROYECTO-compute@developer.gserviceaccount.com" \
     --role="roles/billing.projectManager"
   ```
   (El número del proyecto sale en *Configuración del proyecto* de Firebase.)
5. **Clave de CoinGecko (Demo, gratis).** Créala en el panel de desarrolladores de CoinGecko y guárdala como secreto:
   ```
   cd backend
   firebase functions:secrets:set COINGECKO_DEMO_KEY
   ```
6. **Desplegar funciones e índices:**
   ```
   cd backend
   firebase deploy --only functions,firestore:indexes
   ```
   `backend/firebase.json` no incluye las reglas a propósito, para no pisar las que ya tienes publicadas.
7. **Reglas.** Copia el `firestore.rules` de la raíz del repositorio en *Firestore → Reglas* y publícalo
   (añade `alertas`, `dispositivos`, `mercado`, `historicos` y deja `sistema` solo para el backend).

Para comprobar que funciona: crea una alerta en la app, espera 5 minutos y mira *Functions → Registros* y el
documento `sistema/consumo`.

Si el corte salta, la app sigue funcionando (precios, operaciones, Earn), pero las alertas dejan de avisar
hasta que vuelvas a activar la facturación.

## Pruebas

```
cd backend
python3 -m venv .venv && . .venv/bin/activate
pip install -r functions/requirements.txt pytest
cd tests && python -m pytest -q
```

Las pruebas no tocan Firebase ni la red: usan un repositorio en memoria y respuestas simuladas de los proveedores.

## Condiciones de los proveedores

- **CoinGecko Demo:** 10.000 llamadas al mes, uso no comercial y la mención «Powered by CoinGecko» (sale en
  *Mis alertas*). La caché se renueva como mínimo cada 24 h y no se reparte acceso a la API.
- **DefiLlama** y **Frankfurter** (BCE): públicos y sin clave, para los cierres diarios.
- **Nodo de Bittensor** (`swap_currentAlphaPrice`): respaldo para las subnets que CoinGecko no cotiza.
