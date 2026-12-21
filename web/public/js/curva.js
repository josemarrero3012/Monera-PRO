// Trazos SVG de una serie: la línea y la forma cerrada hasta el suelo.
export const linea = (puntos) => puntos.map(([x, y], i) => `${i ? "L" : "M"}${x.toFixed(1)} ${y.toFixed(1)}`).join("");

export function escala(valores, alto, margenArriba, margenAbajo) {
  const min = Math.min(...valores);
  const rango = Math.max(...valores) - min || 1;
  return (v) => alto - margenAbajo - ((v - min) / rango) * (alto - margenArriba - margenAbajo);
}

export function minigrafica(valores, ancho, alto) {
  const y = escala(valores, alto, 2, 2);
  const d = linea(valores.map((v, i) => [(i / (valores.length - 1)) * ancho, y(v)]));
  return `<svg class="mini" viewBox="0 0 ${ancho} ${alto}" width="${ancho}" height="${alto}" aria-hidden="true"><path d="${d}"/></svg>`;
}
