// La portada: el grueso del teléfono y las piezas que se apartan un poco del ratón.
import { quieto } from "./movimiento.js";

const portada = document.querySelector(".entrada");
const mesa = portada.querySelector(".mesa");
const telefono = mesa.querySelector(".telefono-3d");
const CAPAS = 12;
for (let i = CAPAS; i > 0; i--) {
  const capa = document.createElement("i");
  capa.style.setProperty("--capa", i);
  telefono.prepend(capa);
}
const tecla = document.createElement("i");
tecla.className = "tecla";
tecla.style.setProperty("--capa", CAPAS / 2);
telefono.prepend(tecla);

// Siguen al ratón con retraso, como si pesaran, y vuelven a su sitio cuando se va
let [x, y, haciaX, haciaY, pedido, antes] = [0, 0, 0, 0, 0, 0];
function cuadro(ms) {
  const k = 1 - Math.exp(-Math.min(50, ms - (antes || ms - 16)) / 220);
  antes = ms;
  x += (haciaX - x) * k;
  y += (haciaY - y) * k;
  const llega = Math.abs(haciaX - x) + Math.abs(haciaY - y) < 0.002;
  mesa.style.setProperty("--mx", x.toFixed(4));
  mesa.style.setProperty("--my", y.toFixed(4));
  pedido = llega ? 0 : requestAnimationFrame(cuadro);
  if (llega) antes = 0;
}
const mover = (a, b) => { [haciaX, haciaY] = [a, b]; pedido ||= requestAnimationFrame(cuadro); };
portada.addEventListener("pointermove", (e) => {
  if (e.pointerType !== "mouse" || quieto.matches) return;
  const caja = portada.getBoundingClientRect();
  mover(((e.clientX - caja.left) / caja.width) * 2 - 1, ((e.clientY - caja.top) / caja.height) * 2 - 1);
});
portada.addEventListener("pointerleave", () => mover(0, 0));
