/*
 * «Nueva operación» de la app. Se cuenta sola con una compra de 500 € que no toca la cartera de ejemplo; quien la rellena de
 * verdad acaba en la Cartera, con su compra dentro.
 */
import { MONEDAS, operacion, precio } from "./datos.js";
import { posicion } from "./calculos.js";
import { euros, leerNumero, unidades } from "./formato.js";
import { ahora, aportar, operaciones, retrato } from "./cartera.js";
import { narrar, tocar, tostada } from "./escenas.js";
import { quieto, rodar } from "./movimiento.js";
import { ir } from "./recorrido.js";
import { visita } from "./visita.js";

const seccion = document.querySelector("#apuntar");
const movil = seccion.querySelector(".movil");
const $ = (s) => movil.querySelector(s);
const formulario = $("#compra");
const importe = $("#importe");
const revisar = $("#revisar");
const dedo = $(".dedo");
const eleccion = formulario.elements.moneda;

eleccion.innerHTML = Object.entries(MONEDAS).map(([id, m]) => `<option value="${id}">${m.nombre} · ${m.simbolo}</option>`).join("");

function leer() {
  const n = leerNumero(importe.value);
  return Number.isFinite(n) && n >= 1 && n <= 1_000_000 ? { id: eleccion.value, n } : null;
}
const enUnidades = ({ id, n }) => `${unidades(n / precio(id, 0))} ${MONEDAS[id].simbolo}`;

function pintar() {
  const id = eleccion.value;
  const compra = leer();
  const vacio = !importe.value.trim();
  $(".elegir-cripto img").src = `img/cripto/${id}.webp`;
  $(".elegir-cripto small").textContent = `Precio actual: ${euros(precio(id, 0))}`;
  $(".f-precio dd").textContent = euros(precio(id, 0));
  importe.style.setProperty("--letras", Math.max(1, importe.value.length));
  importe.setAttribute("aria-invalid", !vacio && !compra);
  $("#calculo").textContent = compra ? `Recibes ${enUnidades(compra)}` : vacio ? `Recibes 0 ${MONEDAS[id].simbolo}` : "Pon un importe entre 1 y 1.000.000 €";
  $("button[type=submit]").disabled = !compra;
  movil.querySelectorAll("[data-euros]").forEach((b) => b.setAttribute("aria-pressed", compra?.n === Number(b.dataset.euros)));
  const despues = compra && posicion([...operaciones, operacion(id, 0, compra.n, ahora)], id);
  $(".despues").textContent = despues ? `Después tendrás ${unidades(despues.unidades)} ${MONEDAS[id].simbolo} (${euros(despues.valor)})` : "";
}

function cerrarRevision(foco) {
  revisar.hidden = true;
  formulario.inert = false;
  movil.classList.remove("con-hoja");
  if (foco) $("button[type=submit]").focus({ preventScroll: true });
}
function abrirRevision(foco) {
  const compra = leer();
  if (!compra) return importe.focus();
  const { id, n } = compra;
  revisar.querySelector("dl").innerHTML = [["Tipo", "Compra"], ["Criptomoneda", MONEDAS[id].nombre], ["Precio por unidad", euros(precio(id, 0))], ["Unidades", enUnidades(compra)], ["Total", euros(n)], ["Fecha", new Date(ahora).toLocaleDateString("es-ES")]]
    .map(([a, b]) => `<div><dt>${a}</dt><dd>${b}</dd></div>`).join("");
  revisar.hidden = false;
  formulario.inert = true;
  movil.classList.add("con-hoja");
  if (foco) revisar.querySelector("h3").focus({ preventScroll: true });
}
const guardada = (donde, compra) => tostada(donde, "Operación guardada", `Compra de ${enUnidades(compra)}`);

function limpiar(moneda = "bitcoin", cuanto = "") {
  $(".deslizable").scrollTop = 0;
  $(".copia")?.remove();
  formulario.inert = false;
  $(".tostada").classList.remove("dentro");
  dedo.classList.remove("a-la-vista");
  cerrarRevision();
  eleccion.value = moneda;
  importe.value = cuanto;
  pintar();
}

/** La Cartera después de la compra, solo para verla: la de verdad no cambia. */
function ensenarCartera(compra) {
  cerrarRevision();
  formulario.inert = true;
  const { copia, antes, despues, dibujar } = retrato(compra.id, compra.n);
  movil.append(copia);
  dibujar();
  const total = copia.querySelector(".total");
  total.cifra = antes;
  total.textContent = euros(antes);
  rodar(total, despues, euros, 1100);
}

formulario.addEventListener("input", pintar);
$(".cantidades").addEventListener("click", (e) => {
  const boton = e.target.closest("button");
  if (!boton) return;
  importe.value = boton.dataset.euros;
  pintar();
});
formulario.addEventListener("submit", (e) => { e.preventDefault(); abrirRevision(true); });
revisar.querySelector(".cerrar").addEventListener("click", () => cerrarRevision(true));
revisar.querySelector(".confirmar").addEventListener("click", () => {
  const compra = leer();
  aportar(compra.id, compra.n);
  limpiar();
  visita.callar();
  ir("#cartera");
  guardada(document.querySelector("#cartera .tostada"), compra);
});

const escena = narrar(seccion, {
  al: movil,
  antes: limpiar,
  momentos: [
    async (espera) => {
      await espera(700);
      await tocar(dedo, $("[data-euros='500']"), espera);
      importe.value = "500";
      pintar();
      await espera(1500);
    },
    async (espera) => {
      dedo.classList.remove("a-la-vista");
      const fila = $(".f-precio");
      $(".deslizable").scrollTo({ top: fila.offsetTop, behavior: "smooth" });
      fila.classList.add("mirada-aqui");
      try { await espera(2600); } finally { fila.classList.remove("mirada-aqui"); }
    },
    async (espera) => {
      await tocar(dedo, $("button[type=submit]"), espera);
      abrirRevision();
      await espera(1100);
      await tocar(dedo, revisar.querySelector(".confirmar"), espera);
      dedo.classList.remove("a-la-vista");
      const compra = leer();
      ensenarCartera(compra);
      guardada($(".tostada"), compra);
      await espera(2600);
    }
  ],
  // Quien la para se queda con el formulario en la mano, tal como estaba
  acabar(tocada) {
    dedo.classList.remove("a-la-vista");
    if (tocada && $(".copia")) limpiar();
  }
});
// Terminada, un toque en el móvil lo deja listo para probar
movil.addEventListener("click", () => { if ($(".copia") && !seccion.classList.contains("contando")) limpiar(); });
document.querySelector("#ahora-tu").addEventListener("click", () => { escena.callar(); limpiar(); importe.focus({ preventScroll: true }); });

/** Abre el formulario con una cripto elegida, sin contar nada. */
export function elegirCompra(moneda) {
  escena.callar();
  limpiar(moneda);
}
if (quieto.matches) limpiar("bitcoin", "500"); else limpiar();
