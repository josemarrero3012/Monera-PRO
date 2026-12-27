// Lo que se mueve al bajar por la página. El ratón solo mueve la portada (js/portada.js). Con «reducir movimiento» se ve ya terminado.
/** Cuánto encoge o agranda la página el tamaño de letra de <html>: 1 en el móvil, 0,85 en ordenador. */
export const escala = () => parseFloat(getComputedStyle(document.documentElement).fontSize) / 16;

export const quieto = matchMedia("(prefers-reduced-motion: reduce)");

/** Ejecuta `hacer` una sola vez, cuando se ve la mayor parte del elemento. */
export function alVer(elemento, hacer) {
  if (quieto.matches) return;
  const observador = new IntersectionObserver((avisos) => {
    if (!avisos.at(-1).isIntersecting || quieto.matches) return;
    observador.disconnect();
    hacer();
  }, { threshold: 0.6 });
  observador.observe(elemento);
}

/**
 * Se cumple cuando el elemento se ve entero por debajo de la cabecera y sigue así un instante, para que pasar de largo
 * no cuente. Si no cabe en la pantalla, basta con que la llene.
 */
export const alVerEntero = (elemento) => new Promise((visto) => {
  let espera = 0;
  const cabecera = Math.floor(parseFloat(getComputedStyle(document.documentElement).scrollPaddingTop)) || 0;
  const observador = new IntersectionObserver((avisos) => {
    const { intersectionRatio, intersectionRect, rootBounds } = avisos.at(-1);
    const entero = intersectionRatio > 0.985 || intersectionRect.height > (rootBounds?.height ?? innerHeight) * 0.97;
    clearTimeout(espera);
    if (entero) espera = setTimeout(() => { observador.disconnect(); visto(); }, 180);
  }, { rootMargin: `-${cabecera}px 0px 0px`, threshold: Array.from({ length: 41 }, (_, i) => i / 40).concat(0.99) });
  observador.observe(elemento);
});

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
    document.removeEventListener("monera:vista", parar);
    quieto.removeEventListener("change", parar);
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
  document.addEventListener("monera:vista", parar);
  quieto.addEventListener("change", parar);
  pedido = requestAnimationFrame(cuadro);
}

/** Cambia una cifra pasando por las de en medio, para que se vea que es la misma que sube o baja. */
export function rodar(elemento, valor, formato, ms = 700) {
  const antes = elemento.cifra;
  cancelAnimationFrame(elemento.rodando);
  elemento.cifra = valor;
  if (antes === undefined || antes === valor || quieto.matches) { elemento.textContent = formato(valor); return; }
  let inicio = 0;
  const cuadro = (t) => {
    inicio ||= t;
    const q = Math.min(1, (t - inicio) / ms);
    elemento.textContent = formato(q < 1 ? antes + (valor - antes) * (1 - (1 - q) ** 4) : valor);
    if (q < 1) elemento.rodando = requestAnimationFrame(cuadro);
  };
  elemento.rodando = requestAnimationFrame(cuadro);
}
