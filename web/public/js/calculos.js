// Cuentas de las pantallas de ejemplo: la posición en una moneda, la semana de la cartera y cuándo salta un aviso.
import { DIA, precio, valorEn } from "./datos.js";
import { variacion } from "./motor.js";

/** Unidades, coste medio y ganancia latente de una moneda; `null` si no se ha comprado nunca. */
export function posicion(operaciones, id) {
  const propias = operaciones.filter((op) => op.id === id);
  if (!propias.length) return null;
  const suma = (lista, campo) => lista.reduce((s, op) => s + op[campo], 0);
  const unidades = suma(propias, "unidades");
  const coste = suma(propias, "importe");
  const valor = unidades * precio(id, 0);
  return { unidades, coste, enEarn: suma(propias.filter((op) => op.earn), "unidades"), valor, medio: coste / unidades, latente: valor - coste, porcentaje: (valor / coste - 1) * 100 };
}

/** El lunes a las 00:00 (hora local) de la semana en la que cae `t`. */
export function lunesDe(t) {
  const d = new Date(t);
  d.setHours(0, 0, 0, 0);
  d.setDate(d.getDate() - ((d.getDay() + 6) % 7));
  return d.getTime();
}

/** Resultado de la cartera, entero y por moneda, entre dos instantes. */
export function semana(operaciones, desde, hasta, ahora) {
  const cuenta = (ops) => variacion([desde, hasta].map((t) => ({ t, valor: valorEn(ops, t, ahora) })), ops);
  const porActivo = [...new Set(operaciones.filter((op) => op.t <= hasta).map((op) => op.id))]
    .map((id) => ({ id, ...cuenta(operaciones.filter((op) => op.id === id)) }))
    .sort((a, b) => b.resultado - a.resultado);
  return { desde, hasta, ...cuenta(operaciones), porActivo, operaciones: operaciones.filter((op) => op.t > desde && op.t <= hasta) };
}

/** Las últimas `cuantas` semanas de lunes a domingo; la última es la que está en curso. */
export function semanas(operaciones, ahora, cuantas) {
  const lista = [];
  for (let desde = lunesDe(ahora), i = 0; i < cuantas; i++, desde = lunesDe(desde - DIA)) {
    lista.unshift(semana(operaciones, desde, Math.min(lunesDe(desde + 8 * DIA), ahora), ahora));
  }
  return lista;
}

export const cumplida = (alerta, valor) => (alerta.arriba ? valor >= alerta.umbral : valor <= alerta.umbral);

/**
 * Pasa un valor nuevo por una alerta y dice si avisa. Solo avisa al cruzar el umbral, no por seguir al otro lado,
 * y si es de una sola vez se queda en pausa.
 */
export function revisar(alerta, valor) {
  const antes = alerta.dentro;
  alerta.dentro = cumplida(alerta, valor);
  if (alerta.estado !== "activa" || antes || !alerta.dentro) return false;
  if (alerta.unaVez) alerta.estado = "avisada";
  return true;
}
