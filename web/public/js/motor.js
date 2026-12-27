/*
 * La misma cuenta que hace la app (MotorFinanciero.variacion, en :shared): separa el dinero que entra o sale
 * del resultado, y calcula la rentabilidad ponderando cada aportación por el tiempo que lleva invertida.
 */

/**
 * Desde la primera operación: antes no había nada, así que la primera compra se cuenta como dinero puesto y el
 * porcentaje va sobre todo lo puesto (desgloseDesdeCero, en :shared).
 */
export function desdeCero(serie, flujos) {
  if (serie.length < 2) return null;
  const final = serie[serie.length - 1].valor;
  const aportacion = flujos.reduce((s, { importe }) => s + importe, 0);
  const puesto = flujos.reduce((s, { importe }) => s + Math.max(0, importe), 0);
  const resultado = final - aportacion;
  return { inicial: 0, final, aportacion, resultado, rentabilidad: puesto > 0 ? (resultado / puesto) * 100 : null };
}

/**
 * @param {{t: number, valor: number}[]} serie valor de la cartera, en orden
 * @param {{t: number, importe: number}[]} flujos aportaciones (+) y retiradas (−)
 */
export function variacion(serie, flujos) {
  if (serie.length < 2) return null;
  const inicio = serie[0];
  const fin = serie[serie.length - 1];
  if (fin.t <= inicio.t) return null;
  let aportacion = 0;
  let ponderada = 0;
  for (const { t, importe } of flujos) {
    if (t <= inicio.t || t > fin.t) continue;
    aportacion += importe;
    ponderada += importe * (fin.t - t);
  }
  const resultado = fin.valor - inicio.valor - aportacion;
  const base = inicio.valor + ponderada / (fin.t - inicio.t);
  return {
    inicial: inicio.valor,
    final: fin.valor,
    aportacion,
    resultado,
    rentabilidad: base > 0 ? (resultado / base) * 100 : null
  };
}
