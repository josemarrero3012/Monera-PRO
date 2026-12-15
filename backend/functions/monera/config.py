"""Ajustes del backend. Todo lo que limita el gasto está aquí, en un solo sitio."""

REGION = "europe-southwest1"  # Madrid, la misma región que Firestore
# Cloud Scheduler no está disponible en Madrid: las tareas programadas van a Bélgica (Tier 1, igual de gratis)
REGION_PROGRAMADAS = "europe-west1"

# Plan Demo de CoinGecko: 10.000 llamadas al mes. Dejamos margen para reintentos.
COINGECKO_LIMITE_MES = 9_000
COINGECKO_LIMITE_DIA = 330
COINGECKO_UMBRAL_AHORRO = 0.8  # Desde el 80 % del mes, solo una ejecución de cada dos llama a CoinGecko

# Reintentos ante errores 429 o 5xx: 1 s, 2 s, 4 s
REINTENTOS = 3
ESPERA_INICIAL_S = 1.0

# Cortocircuito: tras 3 fallos seguidos, se deja de llamar a ese proveedor durante 30 minutos
FALLOS_PARA_CORTAR = 3
PAUSA_TRAS_FALLOS_S = 30 * 60

# Alertas
MARGEN_REARME = "0.01"          # 1 %: una alerta repetible se rearma al volver a cruzar con este margen
AVISOS_MAX_DIA = 10             # Como mucho 10 notificaciones por usuario y día
EJECUCIONES_POR_CARTERA = 3     # Las alertas de cartera se revisan 1 de cada 3 ejecuciones (cada 15 min)

# Moneda que da el precio TAO/EUR para convertir los precios alpha de las subnets
ID_TAO = "bittensor"
