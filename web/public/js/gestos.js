// Pasar de capítulo con el dedo: la parte se va con él un poco y, si el gesto es claro, llega la siguiente.
const IGNORAR = "input, select, .marcha, .capital, .evolucion, #catalogo, .garantias, .hoja, dialog";
const BORDE = 28;    // ahí empieza el gesto de volver del propio navegador
const CLARO = 64;

/** @param {HTMLElement} zona @param {{puede: (sentido: 1 | -1) => boolean, pasar: (sentido: 1 | -1) => void}} que */
export function alPasar(zona, { puede, pasar }) {
  let inicio = null;
  let mueve = null;
  const soltar = () => {
    if (mueve) { mueve.style.transition = "translate .32s var(--salir)"; mueve.style.translate = ""; }
    inicio = mueve = null;
  };
  zona.addEventListener("touchstart", (e) => {
    const { clientX: x, clientY: y } = e.touches[0];
    inicio = e.touches.length === 1 && x > BORDE && x < innerWidth - BORDE && !e.target.closest(IGNORAR) ? { x, y } : null;
  }, { passive: true });
  zona.addEventListener("touchmove", (e) => {
    if (!inicio) return;
    const dx = e.touches[0].clientX - inicio.x;
    const dy = e.touches[0].clientY - inicio.y;
    if (!mueve) {
      if (Math.abs(dy) > 12 && Math.abs(dy) > Math.abs(dx)) { inicio = null; return; }
      if (Math.abs(dx) < 14 || Math.abs(dx) < 1.6 * Math.abs(dy)) return;
      mueve = zona.querySelector(":scope > section:not([hidden])");
      mueve.style.transition = "none";
    }
    const freno = puede(dx < 0 ? 1 : -1) ? 0.45 : 0.12;
    mueve.style.translate = `${dx * freno}px`;
    inicio.dx = dx;
  }, { passive: true });
  zona.addEventListener("touchend", () => {
    const sentido = inicio?.dx < 0 ? 1 : -1;
    const va = mueve && Math.abs(inicio?.dx ?? 0) > CLARO && puede(sentido);
    soltar();
    if (va) pasar(sentido);
  });
  zona.addEventListener("touchcancel", soltar);
}
