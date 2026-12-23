/*
 * El vídeo del viaje de la moneda. Se pone en marcha solo cuando se ve y se para al dejar de verse. Con «reducir
 * movimiento», o si alguien lo para, espera a que se pulse el botón. No se descarga nada hasta que se acerca.
 */
import { quieto } from "./movimiento.js";

const caja = document.querySelector(".viaje");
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

new IntersectionObserver((avisos) => { seVe = avisos.at(-1).isIntersecting; actualizar(); }, { threshold: 0.25 }).observe(video);
new IntersectionObserver((avisos, observador) => {
  if (!avisos.at(-1).isIntersecting) return;
  observador.disconnect();
  if (quiere) video.preload = "auto";
}, { rootMargin: "100% 0px" }).observe(video);
boton.addEventListener("click", () => { quiere = video.paused; seVe = true; actualizar(); });
quieto.addEventListener("change", () => { quiere = !quieto.matches; actualizar(); });
["play", "pause"].forEach((e) => video.addEventListener(e, mostrar));
