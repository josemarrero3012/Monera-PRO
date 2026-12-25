import { CATALOGO } from "./catalogo.js";
import { MONEDAS } from "./datos.js";

// Nombre de la vista, siguiente parada y posición dentro del menú principal.
export const rutas = {
  inicio: ["Inicio", "explorar"],
  "que-es": ["Qué es Monera", "explorar"],
  explorar: ["Funciones", "cartera"],
  cartera: ["Cartera", "anio", "explorar"],
  anio: ["Evolución anual", "rentabilidad", "explorar"],
  rentabilidad: ["Rentabilidad", "avisos", "explorar"],
  avisos: ["Alertas", "resumen", "explorar"],
  resumen: ["Semana", "amigos", "explorar"],
  amigos: ["Amigos", "ordenador", "explorar"],
  ordenador: ["Ordenador", "privacidad", "explorar"],
  privacidad: ["Privacidad", "monedas", "explorar"],
  monedas: ["Criptomonedas", "temas"],
  temas: ["Temas", "proyecto"],
  proyecto: ["El proyecto", "caras"],
  caras: ["Primeros pasos", "inicio"],
  "mercado-demo": ["Mercado", "monedas", "explorar"],
  "perfil-demo": ["Perfil", "amigos", "explorar"],
  historial: ["Operaciones", "anio", "explorar"],
  cripto: ["Detalle", "avisos", "explorar"],
  earn: ["Earn", "cartera", "explorar"]
};

export function resolver(hash) {
  const id = hash.replace(/^#/, "");
  const alias = { dentro: "cartera", perfil: "amigos", "movil-avisos": "avisos" };
  if (Object.hasOwn(alias, id)) return { vista: alias[id] };
  if (Object.hasOwn(rutas, id)) return { vista: id };
  if (id.startsWith("cripto-") && CATALOGO.some(c => id === "cripto-" + c.logo)) return { vista: "monedas", foco: id };
  const [accion, moneda, extra] = id.split("/");
  if (extra !== undefined || (moneda !== undefined && !Object.hasOwn(MONEDAS, moneda))) return { vista: "inicio" };
  if (accion === "cripto" && Object.hasOwn(MONEDAS, moneda)) return { vista: "cripto", moneda };
  if (accion === "alerta") return { vista: "avisos", hoja: accion, moneda: Object.hasOwn(MONEDAS, moneda) ? moneda : null };
  if (accion === "compra" || accion === "desglose") return { vista: "cartera", hoja: accion, moneda };
  return { vista: "inicio" };
}
