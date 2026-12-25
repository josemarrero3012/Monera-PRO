// Las dos ventanas de la cabecera: el buscador, que lleva a cada función y a cada criptomoneda, y la de Android y iPhone.
import { CATALOGO } from "./catalogo.js";

// Título, qué es, dónde está y otras palabras con las que alguien lo buscaría
const FUNCIONES = [
  ["Qué es Monera", "Presentación de la aplicación en cinco apartados", "que-es", "como funciona empezar para que sirve dinero exchange"],
  ["Cartera", "Valor total, aportaciones y ganancias", "cartera", "patrimonio saldo total activos compra operacion"],
  ["Mercado", "Cotización de las criptomonedas y valor de tus posiciones", "mercado-demo", "precio seguir euros"],
  ["Privacidad", "Importes ocultos, IA opcional y sin conexión a exchanges", "privacidad", "datos ocultar ia"],
  ["Evolución anual", "Aportaciones y ganancias de cada mes", "anio", "año tu monedas meses separar pilas"],
  ["Cálculo de la rentabilidad", "Importe y fecha de cada aportación", "rentabilidad", "porcentaje calculo aportar ganancia resultado"],
  ["Alertas", "Notificación al alcanzar un precio. En segundo plano, en Android", "avisos", "notificacion campana precio vigilar"],
  ["Detalle de una cripto", "Precio, precio medio y ganancia latente", "cripto", "grafica mercado posicion"],
  ["Resumen semanal", "Variación de la cartera y criptomonedas con más impacto", "resumen", "lunes semana informe"],
  ["Earn", "Staking incluido en el valor total", "earn", "staking bloqueado subnet bittensor intereses"],
  ["Amigos", "Cartera compartida sin importes", "amigos", "perfil privado compartir"],
  ["Versión para ordenador", "Acceso con la misma cuenta desde el navegador", "ordenador", "web escritorio navegador portatil pantalla"],
  ["Temas", "Colores de la aplicación y modo oscuro", "temas", "color oscuro claro diseño"],
  ["El proyecto", "Android, iPhone y web con un mismo código", "proyecto", "kotlin compose firebase codigo github"]
].map(([titulo, detalle, id, mas]) => ({ titulo, detalle, id, texto: `${titulo} ${detalle} ${mas}` }));
const CRIPTOS = CATALOGO.map((c) => ({ titulo: c.nombre, detalle: c.simbolo, id: `cripto-${c.logo}`, logo: c.logo, texto: `${c.nombre} ${c.simbolo}` }));

const simple = (texto) => texto.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();
[...FUNCIONES, ...CRIPTOS].forEach((r) => { r.texto = simple(r.texto); });

const buscador = document.querySelector("#buscador");
const campo = buscador.querySelector("input");
const lista = buscador.querySelector("#resultados");

function buscar() {
  const palabras = simple(campo.value).split(/\s+/).filter(Boolean);
  const cumple = (r) => palabras.every((p) => r.texto.split(/\s+/).some((t) => t.startsWith(p)));
  // Primero lo que se llama así, y luego lo que solo lo menciona
  const porNombre = (r) => (simple(r.titulo).startsWith(palabras[0]) ? 0 : 1);
  const encontrados = palabras.length ? [...FUNCIONES, ...CRIPTOS].filter(cumple).sort((a, b) => porNombre(a) - porNombre(b)).slice(0, 7) : FUNCIONES;
  lista.innerHTML = encontrados.map((r) =>
    `<li><a href="#${r.id}">${r.logo ? `<img src="img/cripto/${r.logo}.webp" alt="" width="36" height="36">` : ""}<span><strong>${r.titulo}</strong><small>${r.detalle}</small></span></a></li>`).join("");
  buscador.querySelector(".sin-resultados").textContent = encontrados.length ? "" : "No hay resultados para esa búsqueda.";
}

document.querySelectorAll("[data-abre]").forEach((boton) => boton.addEventListener("click", () => {
  const ventana = document.getElementById(boton.dataset.abre);
  if (ventana === buscador) { campo.value = ""; buscar(); }
  ventana.showModal();
}));
document.querySelectorAll(".ventana").forEach((ventana) => ventana.addEventListener("click", (e) => {
  // Pulsar fuera, en la cruz o en un resultado la cierra
  if (e.target === ventana || e.target.closest(".cerrar, #resultados a")) ventana.close();
}));
campo.addEventListener("input", buscar);
campo.addEventListener("keydown", (e) => {
  if (e.key !== "Enter") return;
  e.preventDefault();
  lista.querySelector("a")?.click();
});
