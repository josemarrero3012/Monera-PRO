// El vídeo del inicio, que crece al bajar. Se para al dejar de verse y, con «reducir movimiento» o si alguien lo para, espera al botón.
// Empieza siempre en silencio: el sonido es cosa de quien mira.
import { quieto } from "./movimiento.js";

const caja = document.querySelector(".viaje");
const fondo = document.querySelector(".vuelo"); // las monedas de los lados, que se apartan a la vez
const video = caja.querySelector("video");
const boton = caja.querySelector(".reproducir");
const sonido = caja.querySelector(".sonido");
const ahorro = navigator.connection?.saveData; // con ahorro de datos, solo la imagen hasta que se pida el vídeo
video.preload = ahorro ? "none" : "auto";
let quiere = !quieto.matches && !ahorro;
let seVe = false;
let estrenado = false; // la primera vez que se activa el sonido, el vídeo vuelve al principio

const actualizar = () => {
  // Con sonido, tampoco sigue en una pestaña que ya no se mira
  if (!quiere || !seVe || (document.hidden && !video.muted)) return video.pause();
  video.play().catch((error) => {
    // El navegador puede negarse, por ejemplo con poca batería. Si lo que no admite es el sonido, sigue en silencio
    if (error.name !== "NotAllowedError" || video.muted) return;
    video.muted = true;
    video.play().catch(() => {});
  });
};
const mostrar = () => {
  caja.classList.toggle("en-marcha", !video.paused);
  boton.setAttribute("aria-label", video.paused ? "Reproducir el vídeo" : "Parar el vídeo");
  caja.classList.toggle("con-sonido", !video.muted);
  sonido.querySelector("span").textContent = video.muted ? "Activar sonido" : "Quitar sonido";
};

// En ordenador asoma más pequeño y crece con el desplazamiento hasta que su borde llega a la cabecera
const grande = matchMedia("(min-width: 941px)");
const DE_ENTRADA = 0.62;
let pedido = 0;
function crecer() {
  pedido = 0;
  const cabecera = parseFloat(getComputedStyle(document.documentElement).scrollPaddingTop);
  const avance = Math.min(1, Math.max(0, (innerHeight - caja.offsetTop + scrollY) / (innerHeight - cabecera)));
  const cuanto = grande.matches && !quieto.matches ? DE_ENTRADA + (1 - DE_ENTRADA) * avance : 1;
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
sonido.addEventListener("click", () => {
  video.muted = !video.muted;
  if (video.muted) return;
  if (!estrenado) video.currentTime = 0;
  estrenado = quiere = seVe = true;
  actualizar();
});
document.addEventListener("visibilitychange", () => { if (!video.muted) actualizar(); });
mostrar();
quieto.addEventListener("change", () => { medir(); quiere = !quieto.matches; actualizar(); });
["play", "pause", "volumechange"].forEach((e) => video.addEventListener(e, mostrar));
