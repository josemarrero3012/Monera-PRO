// La captura de la app en el navegador, con una cámara que se acerca a tres sitios. Se puede elegir cuál o dejarla sola.
import { alVer, demostrar } from "./movimiento.js";

const seccion = document.querySelector("#ordenador");
const marco = seccion.querySelector(".marco");
const botones = [...seccion.querySelectorAll(".zonas button")];

/** @param {number} n el sitio al que mira la cámara, o -1 para ver la pantalla entera */
function mirar(n) {
  marco.dataset.zona = n;
  botones.forEach((b, i) => b.setAttribute("aria-pressed", i === n));
}
botones.forEach((b, i) => b.addEventListener("click", () => mirar(marco.dataset.zona === String(i) ? -1 : i)));
mirar(-1);
alVer(marco, () => {
  let ultima = -1;
  demostrar(seccion, {
    ms: 13_000,
    paso(t) {
      const n = t < 0.13 || t >= 0.94 ? -1 : Math.floor((t - 0.13) / 0.27);
      if (n !== ultima) mirar(ultima = n);
    }
  });
});
