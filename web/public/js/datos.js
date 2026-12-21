/*
 * Cartera de ejemplo. Los precios son inventados: una curva fija por moneda (siempre la misma) que termina
 * en `hoy`. La web no pide cotizaciones a nadie.
 */
export const HORA = 3_600_000;
export const DIA = 24 * HORA;

export const MONEDAS = {
  bitcoin: { nombre: "Bitcoin", simbolo: "BTC", hoy: 78_400, semilla: 11, vaiven: 0.02, tendencia: 0.22 },
  ethereum: { nombre: "Ethereum", simbolo: "ETH", hoy: 2_640, semilla: 29, vaiven: 0.027, tendencia: 0.2 },
  solana: { nombre: "Solana", simbolo: "SOL", hoy: 142, semilla: 5, vaiven: 0.032, tendencia: 0.25 },
  chainlink: { nombre: "Chainlink", simbolo: "LINK", hoy: 15.2, semilla: 41, vaiven: 0.03, tendencia: 0.1 },
  bittensor: { nombre: "Bittensor", simbolo: "TAO", hoy: 296, semilla: 17, vaiven: 0.022, tendencia: 0.2 }
};

const COMPRAS = [
  ["bitcoin", 352, 600], ["ethereum", 311, 400], ["solana", 262, 250], ["bitcoin", 214, 500],
  ["ethereum", 163, 350], ["chainlink", 121, 200], ["bitcoin", 84, 400], ["solana", 38, 200]
];
const STAKING = ["bittensor", 190, 350];

function azar(semilla, i) {
  let h = Math.imul(i ^ (semilla * 374761393), 668265263);
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) >>> 0) / 2147483648 - 1;
}

function ruido(semilla, x) {
  const i = Math.floor(x);
  const f = x - i;
  const s = f * f * (3 - 2 * f);
  return azar(semilla, i) * (1 - s) + azar(semilla, i + 1) * s;
}

// Suma de ondas de 2 h a 170 días; las largas pesan más, como en un paseo aleatorio
function paseo(semilla, dias) {
  let total = 0;
  for (let k = 0, periodo = 1 / 12; k < 12; k++, periodo *= 2) total += ruido(semilla + k * 101, dias / periodo) * Math.sqrt(periodo);
  return total;
}

/** Precio en euros de una moneda hace `dias` días. */
export function precio(id, dias) {
  const m = MONEDAS[id];
  return m.hoy * Math.exp(m.vaiven * (paseo(m.semilla, dias) - paseo(m.semilla, 0)) - (m.tendencia * dias) / 365);
}

export const operacion = (id, dias, importe, ahora, earn = false) =>
  ({ id, t: ahora - dias * DIA, importe, unidades: importe / precio(id, dias), earn });

export const operacionesDeEjemplo = (ahora) =>
  [...COMPRAS.map(([id, dias, importe]) => operacion(id, dias, importe, ahora)), operacion(...STAKING, ahora, true)]
    .sort((a, b) => a.t - b.t);

/** Valor de la cartera en un instante, con lo que ya se había comprado entonces. */
export function valorEn(operaciones, t, ahora) {
  const dias = (ahora - t) / DIA;
  return operaciones.reduce((suma, op) => (op.t <= t ? suma + op.unidades * precio(op.id, dias) : suma), 0);
}

export function serie(operaciones, desde, ahora, muestras) {
  const paso = (ahora - desde) / (muestras - 1);
  return Array.from({ length: muestras }, (_, i) => {
    const t = i === muestras - 1 ? ahora : desde + i * paso;
    return { t, valor: valorEn(operaciones, t, ahora) };
  });
}
