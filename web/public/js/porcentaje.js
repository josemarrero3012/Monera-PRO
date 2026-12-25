/*
 * «Tu rentabilidad real»: un mes en el que el alto es el dinero y el ancho, el tiempo. Se cuenta en cuatro momentos y al
 * final queda para jugar: lo que se mete es un bloque que se arrastra por los días. La línea es el dinero que ha estado
 * trabajando de media, que es sobre el que se calcula la rentabilidad.
 */
import { variacion } from "./motor.js";
import { eurosEnteros, porcentaje } from "./formato.js";
import { narrar } from "./escenas.js";
import { quieto } from "./movimiento.js";

const INICIAL = 1000;
const RESULTADO = 60;
const DIAS = 30;
const ALTO = 2160; // euros que caben en el dibujo

const seccion = document.querySelector("#rentabilidad");
const $ = (s) => seccion.querySelector(s);
const dia = $("#dia");
const capital = $(".capital");
const bloque = $("#bloque-aporta");
const de = (n) => `${(n / ALTO) * 100}%`;

function pintar(d = Number(dia.value)) {
  const a = Number($("input[name=cuanto]:checked").value);
  const final = INICIAL + a + RESULTADO;
  const v = variacion([{ t: 0, valor: INICIAL }, { t: DIAS, valor: final }], [{ t: d, importe: a }]);
  const media = (RESULTADO / v.rentabilidad) * 100;
  capital.style.setProperty("--dia", (d - 1) / (DIAS - 1));
  capital.style.setProperty("--inicial", de(INICIAL));
  capital.style.setProperty("--aporta", de(a));
  capital.style.setProperty("--resultado", de(RESULTADO));
  capital.style.setProperty("--media", de(media));
  $("#aporta-texto").textContent = `+${eurosEnteros(a)}`;
  $("#media").textContent = `${eurosEnteros(media)} invertidos de media`;
  $("#dia-texto").textContent = `Día ${Math.round(d)}: aportas ${eurosEnteros(a)}`;
  $("#saldo-pct").textContent = porcentaje((final / INICIAL - 1) * 100).replace(",00", "");
  $("#real-pct").textContent = porcentaje(v.rentabilidad);
  dia.setAttribute("aria-valuetext", `Día ${Math.round(d)}: has ganado un ${porcentaje(v.rentabilidad)}`);
}
seccion.addEventListener("input", () => pintar());

/* El bloque se coge por donde sea y se mueve con el dedo o el ratón mientras está cogido */
let agarre = null;
bloque.addEventListener("pointerdown", (e) => {
  if (e.button) return;
  bloque.setPointerCapture(e.pointerId);
  agarre = { x: e.clientX, d: Number(dia.value) };
  bloque.classList.add("cogido");
  e.preventDefault();
});
bloque.addEventListener("pointermove", (e) => {
  if (!agarre) return;
  const d = agarre.d + ((e.clientX - agarre.x) / capital.clientWidth) * (DIAS - 1);
  dia.value = Math.round(d);
  pintar();
});
const soltar = () => { agarre = null; bloque.classList.remove("cogido"); };
bloque.addEventListener("pointerup", soltar);
bloque.addEventListener("pointercancel", soltar);

pintar();

// Lo que todavía no ha pasado no se ve: `data-momento` dice hasta dónde se ha contado
const hasta = (n) => { seccion.dataset.momento = n; };
if (!quieto.matches) hasta(0);
narrar(seccion, {
  al: capital,
  antes() {
    $("input[name=cuanto][value='500']").checked = true;
    dia.value = 22;
    pintar();
    hasta(0);
  },
  momentos: [
    async (espera) => { await espera(200); hasta(1); await espera(1700); },
    async (espera) => { hasta(2); await espera(2300); },
    async (espera) => { hasta(3); await espera(2000); },
    async (espera) => { hasta(4); await espera(1500); hasta(5); await espera(2600); }
  ],
  acabar: () => hasta(5)
});
