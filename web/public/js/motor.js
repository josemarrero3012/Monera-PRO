/*
 * La misma cuenta que hace la app (MotorFinanciero.variacion, en :shared): separa el dinero que entra o sale
 * del resultado, y calcula la rentabilidad ponderando cada aportación por el tiempo que lleva invertida.
 */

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
