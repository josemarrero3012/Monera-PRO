// Lo que se mueve al bajar por la página. Nada depende del ratón, y con «reducir movimiento» se ve ya terminado.
export const quieto = matchMedia("(prefers-reduced-motion: reduce)");

/** Ejecuta `hacer` una sola vez, cuando se ve la mayor parte del elemento. */
export function alVer(elemento, hacer) {
  if (quieto.matches) return;
  const observador = new IntersectionObserver(([e]) => {
    if (!e.isIntersecting) return;
    observador.disconnect();
    hacer();
  }, { threshold: 0.6 });
  observador.observe(elemento);
}

/** Tramo suave: 0 hasta `a`, 1 desde `b`. */
export function tramo(a, b, x) {
  const t = Math.min(1, Math.max(0, (x - a) / (b - a)));
  return t * t * (3 - 2 * t);
}

/**
 * Enseña un bloque funcionando solo. Se corta en cuanto alguien lo toca.
 * @param {HTMLElement} bloque
 * @param {{ms: number, paso: (avance: number) => void, acabar?: () => void}} demo
 */
export function demostrar(bloque, { ms, paso, acabar }) {
  const TOQUES = ["pointerdown", "keydown", "input"];
  let pedido = 0;
  let inicio = 0;
  const parar = () => {
    cancelAnimationFrame(pedido);
    TOQUES.forEach((t) => bloque.removeEventListener(t, parar, true));
    acabar?.();
  };
  const cuadro = (t) => {
    inicio ||= t;
    const avance = Math.min(1, (t - inicio) / ms);
    paso(avance);
    if (avance < 1) pedido = requestAnimationFrame(cuadro);
    else parar();
  };
  TOQUES.forEach((t) => bloque.addEventListener(t, parar, true));
  pedido = requestAnimationFrame(cuadro);
}
