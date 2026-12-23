// Una línea del código común cambia, las pruebas la revisan y el cambio llega a las tres pantallas a la vez.
import { precio } from "./datos.js";
import { escala, linea } from "./curva.js";
import { alVer, quieto } from "./movimiento.js";

const seccion = document.querySelector("#proyecto");
const $ = (s) => seccion.querySelector(s);
const fabrica = $(".fabrica");
const puntos = $(".vigilan > div");
const RENTABILIDAD = 5.1428;
const PRUEBAS = 180;
const REPASO = 900; // ms que tardan las pruebas en pasar

let decimales = 2;
let trabajando = false;

puntos.innerHTML = Array.from({ length: PRUEBAS }, (_, i) => `<i style="--i:${i}"></i>`).join("");
puntos.style.setProperty("--paso", `${REPASO / PRUEBAS}ms`);
const valores = Array.from({ length: 24 }, (_, i) => precio("bitcoin", (23 - i) * 4));
const y = escala(valores, 34, 3, 3);
fabrica.querySelectorAll("path").forEach((p) => p.setAttribute("d", linea(valores.map((v, i) => [(i / 23) * 100, y(v)]))));

const cifra = () => `+${RENTABILIDAD.toFixed(decimales).replace(".", ",")}\u00A0%`;
const mostrar = () => fabrica.querySelectorAll("figure b").forEach((b) => { b.textContent = cifra(); });
const espera = (ms) => new Promise((sigue) => setTimeout(sigue, quieto.matches ? 0 : ms));

async function cambiar() {
  if (trabajando) return;
  trabajando = true;
  decimales = (decimales + 2) % 3; // 2, 1, 0 y vuelta a empezar
  $(".linea b").textContent = decimales;
  fabrica.classList.remove("pasan", "llega-ya");
  void fabrica.offsetWidth;
  fabrica.classList.add("pasan");
  await espera(REPASO + 150);
  fabrica.classList.add("llega-ya");
  await espera(420);
  mostrar();
  $("[role=status]").textContent = `Android, iPhone y web muestran ahora ${cifra()}.`;
  await espera(300);
  trabajando = false;
}
$(".linea button").addEventListener("click", cambiar);
mostrar();
alVer($(".vigilan"), () => { cambiar(); });
