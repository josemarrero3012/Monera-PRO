// Las dos ventanas de la cabecera: el buscador, que lleva a cada función y a cada criptomoneda, y la de Android y iPhone.
import { CATALOGO } from "./catalogo.js";

// Título, qué es, dónde está y otras palabras con las que alguien lo buscaría
const FUNCIONES = [
  ["Cómo funciona", "Registrar, valor y ganancias, rentabilidad y alertas", "que-es", "que es monera empezar para que sirve cartera exchange"],
  ["Registrar una operación", "Con el precio de mercado ya incluido", "apuntar", "nueva operacion comprar apuntar compra bitcoin importe anotar añadir vender venta"],
  ["Cartera", "El valor de tu cartera y tus ganancias", "cartera", "patrimonio saldo total activos valor"],
  ["Tu año", "Tus aportaciones y tus ganancias, mes a mes", "anio", "monedas meses separar pilas"],
  ["Rentabilidad", "Tu resultado, sin contar tus aportaciones", "rentabilidad", "porcentaje calculo aportar ganancia resultado"],
  ["Alertas", "Avisos cuando se alcanza el precio que elijas", "avisos", "notificacion campana precio vigilar"],
  ["Resumen semanal", "Cuánto ha variado tu cartera y por qué", "resumen", "tu semana lunes informe"],
  ["Amigos", "Comparte tu cartera sin mostrar importes", "amigos", "perfil privado compartir comparar"],
  ["Privacidad", "Qué se comparte y quién lo decide", "privacidad", "datos ocultar ia seguridad contraseña clave cuenta"],
  ["En el ordenador", "La misma cuenta que en el móvil", "ordenador", "web navegador pantalla escritorio portatil pc mac"],
  ["Mercado", "Precios de mercado actualizados", "mercado-demo", "precio seguir cotizacion"],
  ["Detalle de una criptomoneda", "Precio, coste medio y ganancia", "cripto", "grafica mercado posicion detalle"],
  ["Earn", "Tus posiciones en staking", "earn", "staking bloqueado subnet bittensor intereses"],
  ["Operaciones", "Tu historial de compras y ventas", "historial", "historial compras ventas editar vender impuestos hacienda declaracion renta exportar csv"],
  ["Temas", "Personaliza la apariencia, en claro u oscuro", "temas", "color oscuro claro diseño"],
  ["El proyecto", "Android, iPhone y web con un solo código", "proyecto", "kotlin compose firebase codigo github"],
  ["Sobre mí", "Quién ha hecho Monera", "sobre-mi", "autor creador desarrollador jose manuel estudiante"]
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
  buscador.querySelector(".sin-resultados").textContent = encontrados.length ? "" : "No hay resultados. Prueba con otra palabra.";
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
