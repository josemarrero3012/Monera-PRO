// Las cuatro pestañas comparten una barra y los mismos datos, sin guardarlos en el navegador.
import { abrir, cerrarHoja, operaciones } from "./cartera.js";
import { abrirFormulario, cerrarFormulario } from "./avisos.js";
import { elegirMoneda, seguidas } from "./cripto.js";
import { MONEDAS, precio } from "./datos.js";
import { euros, porcentaje } from "./formato.js";
import { minigrafica } from "./curva.js";
import { elegirCompra } from "./apuntar.js";
import "./resumen.js";
import "./visita.js";

const mercado = document.getElementById("mercado-demo");
const campo = mercado.querySelector("input");
const filtros = [...mercado.querySelectorAll(".filtros button")];
const filas = Object.entries(MONEDAS).map(([id, m]) => ({
  ...m, id, cambio: 100 * (m.hoy / precio(id, 1) - 1),
  logo: `<img width="34" height="34" src="img/cripto/${id}.webp" alt="">`,
  mini: minigrafica(Array.from({ length: 16 }, (_, i) => precio(id, (15 - i) / 15)), 46, 26)
}));
const enCartera = id => operaciones.some(op => op.id === id && !op.earn);
const porCambio = filas.slice().sort((a, b) => b.cambio - a.cambio);
let filtro = 0;

function pintar() {
  const texto = campo.value.toLowerCase().trim();
  const visibles = filas.filter(m => (!filtro || (filtro === 1 ? seguidas.has(m.id) : enCartera(m.id)))
    && (m.nombre + " " + m.simbolo).toLowerCase().includes(texto));
  filtros.forEach((boton, i) => boton.setAttribute("aria-pressed", i === filtro));
  mercado.querySelector(".movidas").innerHTML = texto || filtro ? "" : [porCambio[0], porCambio.at(-1)].map(m =>
    `<a href="#cripto/${m.id}">${m.logo}<b>${porcentaje(m.cambio)}</b><small>${m.nombre}</small></a>`).join("");
  mercado.querySelector(".activos").innerHTML = visibles.map(m =>
    `<li class="${m.cambio < 0 ? "baja" : "sube"}"><a href="#cripto/${m.id}">${m.logo}
       <span><strong>${m.nombre}</strong><small>${m.simbolo}</small></span>${m.mini}
       <span class="valor"><b>${euros(m.hoy)}</b><small>${porcentaje(m.cambio)}</small></span>
     </a></li>`).join("");
  mercado.querySelector("[role=status]").textContent = visibles.length ? ""
    : texto ? "Sin coincidencias en las cinco criptos de ejemplo." : "Aún no sigues ninguna. Toca la estrella de una cripto.";
}
filtros.forEach((b, i) => b.addEventListener("click", () => { filtro = i; pintar(); }));
campo.addEventListener("input", pintar);
document.getElementById("ver-seguidas").addEventListener("click", () => { filtro = 1; campo.value = ""; });

export function mostrarVista({ vista, moneda, hoja }, anterior, atras) {
  const recuperar = atras && anterior?.vista === vista;
  cerrarHoja(recuperar);
  cerrarFormulario(recuperar && anterior?.hoja === "alerta");
  if (vista === "mercado-demo") pintar();
  if (vista === "cripto") elegirMoneda(moneda);
  if (vista === "perfil-demo") document.querySelector("#ver-seguidas b").textContent = seguidas.size;
  if (hoja === "alerta") abrirFormulario(moneda);
  else if (hoja) abrir();
  if (vista === "apuntar" && moneda) elegirCompra(moneda);
}
