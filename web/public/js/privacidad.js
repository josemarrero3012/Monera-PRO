// «Tus datos, bajo tu control»: las tres garantías, cada una con algo que tocar. Al llegar se prueban solas, una detrás de otra.
import { alVer } from "./movimiento.js";

const seccion = document.querySelector(".privado");
const $ = (s) => seccion.querySelector(s);

/* El ojo: las cifras se tapan una a una */
const IMPORTE = "3.724 €";
const ojo = $(".tapar button");
$(".cifra").innerHTML = [...IMPORTE].map((c, i) => `<i style="--i:${i}">${/\d/.test(c) ? `<b>${c}</b>` : c === " " ? "&nbsp;" : c}</i>`).join("");
function tapar(si) {
  ojo.setAttribute("aria-pressed", si);
  ojo.querySelector("use").setAttribute("href", si ? "#i-ojo-tachado" : "#i-ojo");
}
ojo.addEventListener("click", () => tapar(ojo.getAttribute("aria-pressed") !== "true"));

/* La IA: apagada no pasa nada; encendida, los euros se quedan en el filtro y sale un porcentaje */
const interruptor = $(".filtro .interruptor");
function encender(si) {
  interruptor.setAttribute("aria-checked", si);
  $(".filtro").classList.toggle("encendida", si);
}
interruptor.addEventListener("click", () => encender(interruptor.getAttribute("aria-checked") !== "true"));

/* La caja: solo la abre su dueño */
const caja = $(".caja");
let cierre = 0;
function probar(boton) {
  const mia = boton.dataset.quien === "yo";
  clearTimeout(cierre);
  caja.classList.remove("no", "abierta");
  void caja.offsetWidth; // para que vuelva a temblar si se insiste
  caja.classList.add(mia ? "abierta" : "no");
  caja.querySelectorAll(".avatar").forEach((b) => b.classList.toggle("prueba-ahora", b === boton));
  caja.querySelector(".contenido-caja b").textContent = mia ? IMPORTE : "••••";
  caja.querySelector("use").setAttribute("href", mia ? "#i-candado-abierto" : "#i-candado");
}
caja.querySelectorAll(".avatar").forEach((b) => b.addEventListener("click", () => probar(b)));

// En el móvil van una debajo de otra: cada una espera a verse. En ordenador se ven a la vez y se turnan
const [otra, , yo] = caja.querySelectorAll(".avatar");
const TURNOS = [
  [".tapar", 0, [[300, () => tapar(true)], [1500, () => tapar(false)]]],
  [".filtro", 1700, [[300, () => encender(true)], [2700, () => encender(false)]]],
  [".caja", 4200, [[300, () => probar(otra)], [1400, () => probar(yo)]]]
];
for (const [cual, turno, pasos] of TURNOS) {
  const prueba = $(cual);
  let tocada = false;
  let esperas = [];
  // Quien toca algo toma el mando
  ["pointerdown", "keydown"].forEach((t) => prueba.addEventListener(t, () => { tocada = true; esperas.forEach(clearTimeout); }));
  alVer(prueba, () => {
    if (tocada) return;
    const juntas = $(".garantias").clientWidth > prueba.clientWidth * 2;
    esperas = pasos.map(([ms, hacer]) => setTimeout(hacer, ms + (juntas ? turno : 0)));
  });
}
