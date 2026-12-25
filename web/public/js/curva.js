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
  return `<svg class="mini" viewBox="0 0 ${ancho} ${alto}" width="${ancho / 16}rem" height="${alto / 16}rem" aria-hidden="true"><path d="${d}"/></svg>`;
}

/** Pinta en un <svg> la curva de la app: relleno degradado, trazo y el punto de «ahora» al final. */
export function evolucion(svg, valores) {
  const ancho = svg.clientWidth;
  const alto = svg.clientHeight;
  if (!ancho) return;
  const u = alto / 104; // en la app la gráfica mide 104 de alto, y estas medidas son para ella
  const y = escala(valores, alto, 12 * u, 22 * u);
  const xy = valores.map((v, i) => [(i / (valores.length - 1)) * (ancho - 22 * u), y(v)]);
  const [xf, yf] = xy[xy.length - 1];
  const d = linea(xy);
  const relleno = `relleno-${svg.id}`;
  svg.innerHTML = `
    <defs><linearGradient id="${relleno}" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="var(--t-acento)" stop-opacity=".28"/><stop offset="1" stop-color="var(--t-acento)" stop-opacity="0"/>
    </linearGradient></defs>
    <path d="${d}L${xf} ${alto}L0 ${alto}Z" fill="url(#${relleno})"/>
    <path class="trazo" d="${d}"/>
    <circle class="halo" cx="${xf}" cy="${yf}" r="${8 * u}"/><circle class="punto" cx="${xf}" cy="${yf}" r="${4 * u}"/>`;
}
