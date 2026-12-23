// El vídeo del inicio, que crece al bajar. Se para al dejar de verse y, con «reducir movimiento» o si alguien lo para, espera al botón.
import { quieto } from "./movimiento.js";

const caja = document.querySelector(".viaje");
const fondo = document.querySelector(".vuelo"); // las monedas de los lados, que se apartan a la vez
const video = caja.querySelector("video");
const boton = caja.querySelector("button");
let quiere = !quieto.matches;
let seVe = false;

const actualizar = () => {
  if (quiere && seVe) video.play().catch(() => {}); // el navegador puede negarse, por ejemplo con poca batería
  else video.pause();
};
const mostrar = () => {
  caja.classList.toggle("en-marcha", !video.paused);
  boton.setAttribute("aria-label", video.paused ? "Reproducir el vídeo" : "Parar el vídeo");
};

// En ordenador empieza más pequeño, para que quepa debajo del titular, y crece con el desplazamiento hasta que su borde llega a la cabecera
const grande = matchMedia("(min-width: 941px)");
const DE_ENTRADA = [0.55, 0.75];
const A_LA_VISTA = 0.92; // cuánto del vídeo se ve nada más entrar, si con esos tamaños se puede
let pedido = 0;
function crecer() {
  pedido = 0;
  const cabecera = parseFloat(getComputedStyle(document.documentElement).scrollPaddingTop);
  const avance = Math.min(1, Math.max(0, scrollY / Math.max(1, caja.offsetTop - cabecera)));
  const cabe = (innerHeight - caja.offsetTop) / caja.offsetHeight / A_LA_VISTA;
  const entrada = Math.min(DE_ENTRADA[1], Math.max(DE_ENTRADA[0], cabe));
  const cuanto = grande.matches && !quieto.matches ? entrada + (1 - entrada) * avance : 1;
  caja.style.setProperty("--crece", cuanto.toFixed(4));
  fondo.style.setProperty("--avance", quieto.matches ? 0 : avance.toFixed(4));
}
const medir = () => { pedido ||= requestAnimationFrame(crecer); };
addEventListener("scroll", medir, { passive: true });
addEventListener("resize", medir);
document.fonts?.ready.then(medir);
crecer();

new IntersectionObserver((avisos) => { seVe = avisos.at(-1).isIntersecting; actualizar(); }, { threshold: 0.05 }).observe(video);
boton.addEventListener("click", () => { quiere = video.paused; seVe = true; actualizar(); });
mostrar();
quieto.addEventListener("change", () => { medir(); quiere = !quieto.matches; actualizar(); });
["play", "pause"].forEach((e) => video.addEventListener(e, mostrar));
