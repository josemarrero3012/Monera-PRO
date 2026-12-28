import { CATALOGO } from "./catalogo.js";
import { MONEDAS } from "./datos.js";

// Nombre de la vista, siguiente parada y posición dentro del menú principal.
export const rutas = {
  inicio: ["Inicio", "explorar"],
  explorar: ["Más funciones", "apuntar"],
  apuntar: ["Registrar operaciones", "anio", "explorar"],
  anio: ["Tu año", "rentabilidad", "explorar"],
  rentabilidad: ["Rentabilidad", "cartera", "explorar"],
  cartera: ["Tu cartera", "avisos", "explorar"],
  avisos: ["Alertas de precio", "resumen", "explorar"],
  resumen: ["Resumen semanal", "amigos", "explorar"],
  amigos: ["Amigos", "privacidad", "explorar"],
  privacidad: ["Privacidad", "ordenador", "explorar"],
  ordenador: ["En el ordenador", "monedas", "explorar"],
  monedas: ["Criptomonedas", "temas"],
  temas: ["Temas", "caras"],
  caras: ["Empezar", "proyecto"],
  proyecto: ["Cómo está hecha", "inicio"],
  "mercado-demo": ["Mercado", "monedas", "explorar"],
  "perfil-demo": ["Perfil", "amigos", "explorar"],
  historial: ["Operaciones", "anio", "explorar"],
  cripto: ["Detalle", "avisos", "explorar"],
  earn: ["Earn", "cartera", "explorar"]
};

/** Los capítulos en orden. Lo que no está aquí se abre desde dentro de las pantallas de la app. */
export const capitulos = [];
for (let id = "apuntar"; id !== "inicio"; id = rutas[id][1]) capitulos.push(id);

export function resolver(hash) {
  const id = hash.replace(/^#/, "");
  const alias = { dentro: "cartera", perfil: "amigos", "movil-avisos": "avisos" };
  if (Object.hasOwn(alias, id)) return { vista: alias[id] };
  if (id === "que-es") return { vista: "inicio", parte: "contado" }; // «Cómo funciona»; no hay ningún id="que-es" para que el navegador no baje por su cuenta
  if (id === "sobre-mi") return { vista: "inicio", parte: id };
  if (Object.hasOwn(rutas, id)) return { vista: id };
  if (id.startsWith("cripto-") && CATALOGO.some(c => id === "cripto-" + c.logo)) return { vista: "monedas", foco: id };
  const [accion, moneda, extra] = id.split("/");
  if (extra !== undefined || (moneda !== undefined && !Object.hasOwn(MONEDAS, moneda))) return { vista: "inicio" };
  if (accion === "cripto" && Object.hasOwn(MONEDAS, moneda)) return { vista: "cripto", moneda };
  if (accion === "alerta") return { vista: "avisos", hoja: accion, moneda: Object.hasOwn(MONEDAS, moneda) ? moneda : null };
  if (accion === "compra") return { vista: "apuntar", moneda };
  if (accion === "desglose") return { vista: "cartera", hoja: accion };
  return { vista: "inicio" };
}
