// El resumen semanal de la app con las últimas semanas de la cartera de ejemplo, y lo que hay en Earn.
import { MONEDAS, precio } from "./datos.js";
import { semanas } from "./calculos.js";
import { euros, eurosConSigno, eurosEnteros, porcentaje } from "./formato.js";
import { ahora, operaciones } from "./cartera.js";
import { alVer, demostrar, quieto, rodar, tramo } from "./movimiento.js";

const bloque = document.querySelector("#resumen");
const $ = (s) => bloque.querySelector(s);
const CUANTAS = 12;

let lista = [];
let i = null;
let espera = !quieto.matches; // lo que hay en Earn cae sobre la cartera al llegar, y entonces suma

const signo = (n) => (n < 0 ? "baja" : "sube");
const dia = (t, conMes = true) => new Date(t).toLocaleDateString("es-ES", conMes ? { day: "numeric", month: "short" } : { day: "numeric" });

function etiqueta({ desde }) {
  const domingo = new Date(desde);
  domingo.setDate(domingo.getDate() + 6);
  return `${dia(desde, new Date(desde).getMonth() !== domingo.getMonth())} – ${dia(domingo)}`;
}

function contar(s) {
  const n = s.operaciones.length;
  return `Sin contar lo que aportaste, tu cartera ha ${s.rentabilidad < 0 ? "bajado" : "subido"} un ${porcentaje(s.rentabilidad).slice(1)} esta semana. `
    + (n ? `Has hecho ${n} ${n === 1 ? "operación" : "operaciones"}.` : "No has hecho ninguna operación.");
}

/** La semana en una frase grande, que se escribe palabra a palabra. */
function escribir() {
  const s = lista[i];
  const [mejor, peor] = [s.porActivo[0], s.porActivo.at(-1)];
  const frase = s.resultado < 0
    ? `${MONEDAS[peor.id].nombre} te ha dado la semana: ${eurosEnteros(peor.resultado)}.`
      + (mejor.resultado > 0 ? ` Menos mal que ${MONEDAS[mejor.id].nombre} sumó ${eurosEnteros(mejor.resultado)}.` : " Y esta vez no se ha librado ninguna.")
    : `${MONEDAS[mejor.id].nombre} te ha alegrado la semana: +${eurosEnteros(mejor.resultado)}.`
      + (peor.resultado < 0 ? ` ${MONEDAS[peor.id].nombre} ha hecho lo que ha podido.` : " Y el resto también ha sumado.");
  $(".cuento").innerHTML = frase.split(" ").map((palabra, n) => `<span style="--n:${n}">${palabra}</span>`).join(" ");
}

function pintarBarras() {
  const arriba = Math.max(0, ...lista.map((s) => s.rentabilidad));
  const abajo = Math.max(0, ...lista.map((s) => -s.rentabilidad));
  const uno = 94 / (arriba + abajo); // el alto del gráfico, repartido entre lo que sube y lo que baja
  $(".barras").style.setProperty("--eje", `${3 + arriba * uno}%`);
  $(".barras").innerHTML = lista.map((s) => `<button type="button" class="${signo(s.resultado)}" style="--n:${(Math.abs(s.rentabilidad) * uno).toFixed(1)}%"
    aria-label="Semana del ${etiqueta(s)}: ${eurosConSigno(s.resultado)}"><i></i></button>`).join("");
}

function pintar() {
  const s = lista[i];
  const enCurso = i === lista.length - 1;
  $(".semana-nombre").textContent = etiqueta(s);
  $(".previa").disabled = i === 0;
  $(".siguiente").disabled = enCurso;
  const perdida = s.resultado < 0;
  $(".resultado-semana strong").textContent = perdida ? "Perdiste" : "Ganaste";
  $(".rentabilidad-semana").textContent = porcentaje(s.rentabilidad);
  $(".variacion").textContent = euros(Math.abs(s.resultado));
  const aportado = s.inicial + s.aportacion;
  const maximo = Math.max(s.final, aportado, 1);
  const escalon = (titulo, a, b, color) =>
    `<span style="--desde-y:${100 * Math.min(a, b) / maximo}%;--alto:${100 * Math.abs(b-a) / maximo}%;--color:${color}"><i></i><small>${titulo}</small><b>${eurosEnteros(Math.abs(b - a))}</b></span>`;
  $(".escalones").innerHTML = escalon("Lunes", 0, s.inicial, "var(--puesto)")
    + (s.aportacion ? escalon("Pusiste", s.inicial, aportado, "var(--puesto)") : "")
    + escalon(perdida ? "Perdiste" : "Ganaste", aportado, s.final, perdida ? "transparent" : "var(--ganado)")
    + escalon(enCurso ? "Ahora" : "Domingo", 0, s.final, "var(--tinta)");
  $(".contada").textContent = contar(s);
  $(".por-activo").innerHTML = s.porActivo.map((a) => `<li><img src="img/cripto/${a.id}.webp" alt="" width="28" height="28"><span>${MONEDAS[a.id].nombre}</span>
    <b class="${signo(a.resultado)}">${eurosConSigno(a.resultado)}<small>${porcentaje(a.rentabilidad ?? 0)}</small></b></li>`).join("");
  $(".de-la-semana").innerHTML = s.operaciones.length
    ? `<ul class="t-panel">${s.operaciones.map((op) => `<li><img src="img/cripto/${op.id}.webp" alt="" width="28" height="28"><span>Compra de ${MONEDAS[op.id].nombre}<small>${dia(op.t)}</small></span><b>${euros(op.importe)}</b></li>`).join("")}</ul>`
    : "<p>Esta semana no registraste operaciones.</p>";
  bloque.querySelectorAll(".barras button").forEach((b, n) => b.setAttribute("aria-pressed", n === i));
}

function pintarEarn() {
  const valor = (ops) => ops.reduce((s, op) => s + op.unidades * precio(op.id, 0), 0);
  const earn = valor(operaciones.filter((op) => op.earn));
  const cartera = valor(operaciones) - earn;
  for (const [id, v] of [["en-cartera", cartera], ["en-earn", earn]]) {
    const parte = document.querySelector(`#${id}`);
    parte.style.flexGrow = v;
    parte.querySelector("b").textContent = eurosEnteros(v);
  }
  rodar(document.querySelector(".suma"), espera ? cartera : cartera + earn, eurosEnteros);
}

function calcular() {
  lista = semanas(operaciones, ahora, CUANTAS);
  // Se abre por la última semana completa en la que se compró algo: enseña a la vez lo aportado y el resultado
  i ??= lista.findLastIndex((s, n) => n < CUANTAS - 1 && s.operaciones.length);
  pintarBarras();
  pintar();
  escribir();
  pintarEarn();
}

const ir = (n) => {
  i = Math.min(lista.length - 1, Math.max(0, n));
  $(".deslizable").scrollTop = 0;
  pintar();
  escribir();
};
$(".previa").addEventListener("click", () => ir(i - 1));
$(".siguiente").addEventListener("click", () => ir(i + 1));
$(".barras").addEventListener("click", (e) => {
  const n = [...e.currentTarget.children].indexOf(e.target.closest("button"));
  if (n >= 0) ir(n);
});
document.addEventListener("monera:cartera", calcular);
calcular();

// Al llegar, pasa solo por las semanas hasta la que se queda abierta
alVer($(".barras"), () => {
  const destino = i;
  const nombre = $(".semanas p");
  nombre.ariaLive = "off";
  $(".barras").classList.add("creciendo");
  demostrar(bloque, {
    ms: 1900,
    paso(t) {
      const n = Math.round((lista.length - 1) * (1 - tramo(0.1, 1, t)) + destino * tramo(0.1, 1, t));
      if (n !== i) { i = n; pintar(); }
    },
    acabar() { nombre.ariaLive = "polite"; escribir(); }
  });
});

const reparto = document.querySelector(".reparto");
reparto.classList.toggle("espera", espera);
alVer(reparto, () => {
  reparto.classList.replace("espera", "cae");
  setTimeout(() => { espera = false; pintarEarn(); }, 420); // cuando se posa
});
