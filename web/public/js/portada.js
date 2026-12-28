// La portada: el grueso del teléfono y, a su alrededor, las criptomonedas de js/criptos.js. Todo responde al ratón.
import { crearCriptos } from "./criptos.js";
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

const raton = { x: 0, y: 0, vx: 0, mx: 0, my: 0, dentro: false };
let [haciaX, haciaY, xAntes, reloj, antes, pedido, seVe, criptos] = [0, 0, 0, 0, 0, 0, false, null];

function cuadro(ms) {
  const dt = Math.min(.033, (ms - (antes || ms - 16)) / 1000);
  antes = ms;
  reloj += dt;
  // Sigue al ratón con un poco de retraso, como si pesara, y vuelve a su sitio cuando se va
  const k = 1 - Math.exp(-dt / .16);
  raton.mx += (haciaX - raton.mx) * k;
  raton.my += (haciaY - raton.my) * k;
  raton.vx = dt ? (raton.x - xAntes) / dt : 0;
  xAntes = raton.x;
  mesa.style.setProperty("--mx", raton.mx.toFixed(4));
  mesa.style.setProperty("--my", raton.my.toFixed(4));
  criptos?.pintar(reloj, dt, raton);
  pedido = seVe && !quieto.matches ? requestAnimationFrame(cuadro) : 0;
  if (!pedido) antes = 0;
}
const andar = () => { if (seVe) pedido ||= requestAnimationFrame(cuadro); };

const enMesa = (e) => { const r = mesa.getBoundingClientRect(); return [e.clientX - r.left, e.clientY - r.top, r]; };
portada.addEventListener("pointermove", (e) => {
  if (e.pointerType !== "mouse" || quieto.matches) return;
  const [x, y, r] = enMesa(e);
  if (!raton.dentro) xAntes = x;
  Object.assign(raton, { x, y, dentro: true });
  [haciaX, haciaY] = [(x / r.width) * 2 - 1, (y / r.height) * 2 - 1];
});
portada.addEventListener("pointerleave", () => { raton.dentro = false; [haciaX, haciaY] = [0, 0]; });
portada.addEventListener("click", (e) => { if (!quieto.matches && !e.target.closest("a")) criptos?.tocar(...enMesa(e)); });

new IntersectionObserver(([aviso]) => { seVe = aviso.isIntersecting; andar(); }).observe(mesa);
quieto.addEventListener("change", andar);
crearCriptos(mesa, mesa.querySelector(".p-telefono")).then((c) => {
  criptos = c;
  reloj = 0;
  if (c) new ResizeObserver(() => { c.colocar(); andar(); }).observe(mesa);
}).catch(() => {}); // sin WebGL se queda el teléfono solo
