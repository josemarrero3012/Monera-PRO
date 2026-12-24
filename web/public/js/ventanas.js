// Las dos ventanas de la cabecera: el buscador, que lleva a cada función y a cada criptomoneda, y la de Android y iPhone.
import { CATALOGO } from "./catalogo.js";

// Título, qué es, dónde está y otras palabras con las que alguien lo buscaría
const FUNCIONES = [
  ["Qué es Monera", "La idea entera, en cinco escenas", "que-es", "como funciona empezar para que sirve dinero exchange"],
  ["Apuntar una compra", "Cuatro toques, y el precio lo pone Monera", "apuntar", "nueva operacion comprar bitcoin importe anotar añadir"],
  ["Cartera", "Todas tus criptos y lo que has ganado, en una pantalla", "cartera", "patrimonio saldo total activos"],
  ["Tu año", "Lo que has puesto y lo que has ganado, mes a mes", "anio", "monedas meses separar pilas"],
  ["Rentabilidad", "Meter dinero no cuenta como ganar", "rentabilidad", "porcentaje calculo aportar ganancia resultado"],
  ["Alertas", "Te enteras cuando pase lo que te importa", "avisos", "notificacion campana precio vigilar"],
  ["Tu semana", "Cuánto ha subido y quién tiene la culpa", "resumen", "resumen lunes semanal informe"],
  ["Amigos", "Se comparan porcentajes, nunca euros", "amigos", "perfil privado compartir comparar"],
  ["Privacidad", "Qué se ve, qué no y quién lo decide", "privacidad", "datos ocultar ia seguridad"],
  ["En el ordenador", "La misma cuenta, a lo grande", "ordenador", "web navegador pantalla escritorio portatil pc mac"],
  ["Mercado", "Precios en euros", "mercado-demo", "precio seguir cotizacion"],
  ["Una cripto por dentro", "Su precio, tu precio medio y qué ganarías si vendes", "cripto", "grafica mercado posicion detalle"],
  ["Earn", "El staking también suma", "earn", "staking bloqueado subnet bittensor intereses"],
  ["Operaciones", "Todo lo que has apuntado", "historial", "historial compras ventas editar"],
  ["Temas", "Dieciocho, y todos con modo oscuro", "temas", "color oscuro claro diseño"],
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
