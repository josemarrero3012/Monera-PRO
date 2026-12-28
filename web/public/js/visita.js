// La Cartera, enseñada por partes: un recuadro va de una a otra mientras la frase dice qué es.
import { narrar, tocar } from "./escenas.js";

const seccion = document.querySelector("#dentro");
const movil = seccion.querySelector("#cartera");
const $ = (s) => movil.querySelector(s);
const foco = $(".foco");
const dedo = $(".dedo");
const periodo = (texto) => [...movil.querySelectorAll(".periodos button")].find((b) => b.textContent === texto);

function mirar(elementos, margen = 8) {
  const caja = foco.offsetParent.getBoundingClientRect();
  const rs = elementos.map((e) => e.getBoundingClientRect());
  let [a, b, c, d] = [Math.min(...rs.map((r) => r.left)), Math.min(...rs.map((r) => r.top)), Math.max(...rs.map((r) => r.right)), Math.max(...rs.map((r) => r.bottom))];
  // En un móvil bajo, lo que toca enseñar puede quedar debajo de la barra: la pantalla sube y el recuadro ya cuenta con ello
  const hoja = $(".deslizable");
  const ventana = hoja.getBoundingClientRect();
  const sube = d + 2 * margen > ventana.bottom ? Math.min(d + 2 * margen - ventana.bottom, hoja.scrollHeight - hoja.clientHeight - hoja.scrollTop)
    : b < ventana.top ? b - ventana.top - margen : 0;
  if (sube) hoja.scrollBy({ top: sube, behavior: "smooth" });
  [b, d] = [b - sube, d - sube];
  const px = (n) => `${n / (foco.currentCSSZoom ?? 1)}px`; // el teléfono se ve reducido y el recuadro va dentro
  Object.assign(foco.style, { translate: `${px(a - caja.left - margen)} ${px(b - caja.top - margen)}`, width: px(c - a + 2 * margen), height: px(d - b + 2 * margen) });
  foco.classList.add("a-la-vista");
}

export const visita = narrar(seccion, {
  al: movil,
  antes() { $(".deslizable").scrollTop = 0; },
  momentos: [
    async (espera) => { await espera(500); mirar([$(".estado"), $(".total")], 4); await espera(2400); },
    async (espera) => { mirar([$(".partes"), $(".pila")]); await espera(3000); },
    async (espera) => {
      mirar([$(".evolucion"), $(".periodos")], 0);
      await espera(500);
      await tocar(dedo, periodo("1 mes"), espera);
      periodo("1 mes").click();
      await espera(1500);
      await tocar(dedo, periodo("1 año"), espera);
      periodo("1 año").click();
      dedo.classList.remove("a-la-vista");
      await espera(900);
    },
    async (espera) => { mirar([$(".earn")], 2); await espera(2600); }
  ],
  acabar(tocada) {
    foco.classList.remove("a-la-vista");
    dedo.classList.remove("a-la-vista");
    if (!tocada) $(".deslizable").scrollTo({ top: 0, behavior: "smooth" });
  }
});
