// Las dos ventanas de la cabecera: el buscador, que lleva a cada función y a cada criptomoneda, y la de Android y iPhone.
import { CATALOGO } from "./catalogo.js";

// Título, qué es, dónde está y otras palabras con las que alguien lo buscaría
const FUNCIONES = [
  ["Qué es Monera", "La idea entera, en cinco escenas", "que-es", "como funciona empezar para que sirve dinero exchange"],
  ["Cartera", "Lo que tienes, lo que pusiste y lo que has ganado", "cartera", "patrimonio saldo total activos compra operacion"],
  ["Mercado", "Precios en euros, con cinco criptos de ejemplo", "mercado-demo", "precio seguir"],
  ["Privacidad", "Importes ocultos, IA apagada y nada conectado", "privacidad", "datos ocultar ia"],
  ["Tu año", "Lo puesto y lo ganado, mes a mes", "anio", "monedas meses separar pilas"],
  ["Cómo calcula", "Por qué el porcentaje tiene en cuenta el día en que metes dinero", "rentabilidad", "porcentaje calculo aportar ganancia resultado"],
  ["Alertas", "Te avisa al llegar a un precio. Con la app cerrada, en Android", "avisos", "notificacion campana precio vigilar"],
  ["Detalle de una cripto", "Precio, precio medio y beneficio si vendes", "cripto", "grafica mercado posicion"],
  ["Resumen semanal", "Cuánto se ha movido y qué cripto ha tenido la culpa", "resumen", "lunes semana informe"],
  ["Earn", "Lo que tienes en staking, dentro del total", "earn", "staking bloqueado subnet bittensor intereses"],
  ["Amigos", "Ven tu reparto, no tus euros", "amigos", "perfil privado compartir"],
  ["En el ordenador", "La misma cuenta, desde el navegador", "ordenador", "web escritorio navegador portatil pantalla"],
  ["Temas", "Dieciocho y un modo oscuro", "temas", "color oscuro claro diseño"],
  ["El proyecto", "Android, iPhone y web con un solo código", "proyecto", "kotlin compose firebase codigo github"]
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
  buscador.querySelector(".sin-resultados").textContent = encontrados.length ? "" : "No hay nada con ese nombre. Prueba con otra palabra.";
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
