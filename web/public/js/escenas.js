/*
 * Las secciones se cuentan solas. Una escena es una lista de momentos, cada uno con su frase en `.pasos`: la frase se marca
 * mientras ocurre lo que dice. Se para en cuanto alguien toca la pantalla de al lado, y cada frase vuelve a su momento al pulsarla.
 */
import { alVer, quieto } from "./movimiento.js";

/** Un reloj que se puede cortar: `espera(ms)` deja de cumplirse cuando la escena se para. */
function crearReloj() {
  let cortar = () => {};
  return {
    empezar() {
      cortar();
      const corte = new AbortController();
      cortar = () => corte.abort();
      return (ms) => new Promise((sigue, para) => {
        if (corte.signal.aborted) return para(corte.signal.reason);
        const reloj = setTimeout(sigue, quieto.matches ? 0 : ms);
        corte.signal.addEventListener("abort", () => { clearTimeout(reloj); para(corte.signal.reason); }, { once: true });
      });
    },
    parar: () => cortar()
  };
}

/**
 * @param {HTMLElement} seccion
 * @param {{
 *   al: HTMLElement,                                  lo que tiene que verse para que empiece
 *   momentos: ((espera: (ms: number) => Promise<void>) => Promise<void>)[],
 *   antes?: () => void,                               deja la escena como al principio
 *   acabar?: (tocada: boolean) => void                se ha terminado o alguien la ha parado
 * }} escena
 */
export function narrar(seccion, { al, momentos, antes, acabar }) {
  const lista = seccion.querySelector(".pasos");
  const frases = [...(lista?.children ?? [])];
  const reloj = crearReloj();
  let contando = false;

  const marcar = (n) => frases.forEach((f, i) => {
    f.classList.toggle("ahora", i === n);
    f.classList.toggle("dicha", i < n);
  });
  function soltar(tocada) {
    if (!contando) return;
    contando = false;
    seccion.classList.remove("contando");
    acabar?.(tocada);
  }
  async function contar(desde = 0, hasta = momentos.length) {
    reloj.parar();
    soltar(false);
    const espera = reloj.empezar();
    contando = true;
    seccion.classList.add("contando");
    antes?.();
    try {
      for (let i = 0; i < hasta; i++) {
        marcar(i);
        // Lo anterior al momento elegido se deja hecho de golpe
        await momentos[i](i < desde ? () => espera(0) : espera);
      }
      if (hasta === momentos.length) soltar(false);
    } catch (e) {
      if (e.name !== "AbortError") throw e;
    }
  }
  const parar = () => { reloj.parar(); soltar(true); };

  frases.forEach((f, i) => f.querySelector("button")?.addEventListener("click", () => {
    // Sin movimiento, la frase lleva a su momento y ahí se queda
    contar(i, quieto.matches ? i + 1 : undefined);
  }));
  for (const toque of ["pointerdown", "keydown", "input"]) {
    seccion.addEventListener(toque, (e) => { if (contando && e.isTrusted && !e.target.closest(".pasos")) parar(); }, true);
  }
  document.addEventListener("monera:vista", parar);
  marcar(quieto.matches ? -1 : 0);
  let sola = true;
  alVer(al, () => { if (sola) contar(); });
  // `callar` es para quien llega ya participando: lo que acaba de hacer importa más que la visita guiada
  return { contar, parar, callar() { sola = false; parar(); } };
}

/** El dedo va hasta el elemento, aprieta y suelta. */
export async function tocar(dedo, objetivo, espera) {
  const caja = dedo.offsetParent.getBoundingClientRect();
  const r = objetivo.getBoundingClientRect();
  const zoom = dedo.currentCSSZoom ?? 1; // el teléfono se ve reducido y el dedo va dentro
  dedo.style.translate = `${(r.left - caja.left + r.width / 2) / zoom}px ${(r.top - caja.top + r.height / 2) / zoom}px`;
  dedo.classList.add("a-la-vista");
  await espera(620);
  dedo.classList.add("aprieta");
  objetivo.classList.add("tocado");
  await espera(150);
  dedo.classList.remove("aprieta");
  objetivo.classList.remove("tocado");
}

/** El aviso negro de la app: dice que algo se ha guardado y se va. */
export function tostada(nodo, titulo, detalle) {
  clearTimeout(nodo.reloj);
  nodo.innerHTML = `<svg class="icono" aria-hidden="true"><use href="#i-hecho"/></svg><span><b>${titulo}</b><small>${detalle}</small></span>`;
  nodo.classList.add("dentro");
  nodo.reloj = setTimeout(() => nodo.classList.remove("dentro"), 4200);
}
