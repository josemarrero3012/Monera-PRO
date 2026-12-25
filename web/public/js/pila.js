// Las mismas imágenes y proporciones que PilaMonedas (ui/components/Monedas.kt).
// Una pieza final puede tener un canto más fino. El orden siempre va de abajo arriba.
export function piezas(puesto, ganado, cuenta = 7) {
  const maximo = Math.max(puesto, puesto + ganado) || 1;
  const cima = Math.max(0, (puesto + ganado) / maximo * cuenta);
  const base = Math.min(cima, puesto / maximo * cuenta);
  const lista = [];
  function tramo(desde, hasta, naranja) {
    for (let i = desde; i < hasta - .004; i++) {
      lista.push({ altura: Math.min(hasta, i + 1), naranja });
    }
  }
  tramo(0, base, false);
  tramo(base, cima, true);
  return lista;
}

export function pila(nodo, puesto, ganado, cuenta) {
  const lista = piezas(puesto, ganado, cuenta);
  const firma = JSON.stringify(lista);
  if (firma === nodo.dataset.piezas) return;
  nodo.dataset.piezas = firma;
  nodo.innerHTML = lista.map(({ altura, naranja }, i) =>
    `<i class="pieza${naranja ? " naranja" : ""}" style="--altura:${altura};--orden:${i};--lado:${[0, 1.8, -1.2, .8, -2, 1.4][i % 6]}%"></i>`).join("");
  nodo.classList.toggle("perdida", ganado < 0);
}
