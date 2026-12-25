/*
 * «El día que aportas también cuenta»: un mes en el que el alto es el dinero y el ancho, el tiempo. La aportación es un
 * bloque que se arrastra por los días. La línea es el dinero que ha estado trabajando de media, sobre el que se calcula.
 */
import { variacion } from "./motor.js";
import { eurosEnteros, porcentaje } from "./formato.js";
import { alVer, demostrar, tramo } from "./movimiento.js";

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
  $("#metes").textContent = eurosEnteros(a);
  $("#acabas").textContent = eurosEnteros(final);
  $("#aporta-texto").textContent = `+${eurosEnteros(a)}`;
  $("#media").textContent = `${eurosEnteros(media)} de media`;
  $("#dia-texto").textContent = `Aportación el día ${Math.round(d)}`;
  $("#saldo-pct").textContent = porcentaje((final / INICIAL - 1) * 100);
  $("#real-pct").textContent = porcentaje(v.rentabilidad);
  dia.setAttribute("aria-valuetext", `Día ${Math.round(d)}: rentabilidad del ${porcentaje(v.rentabilidad)}`);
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

// Al llegar, el bloque va y vuelve una vez por el mes: se ve que se mueve y qué cambia
alVer(capital, () => {
  const parada = Number(dia.value);
  demostrar(seccion, {
    ms: 5200,
    paso(t) {
      const d = parada - (parada - 2) * (tramo(0.06, 0.36, t) - tramo(0.44, 0.8, t)) + 8 * (tramo(0.44, 0.8, t) - tramo(0.86, 1, t));
      dia.value = Math.round(d);
      pintar(d);
    },
    acabar: () => pintar()
  });
});
