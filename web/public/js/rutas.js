import { CATALOGO } from "./catalogo.js";
import { MONEDAS } from "./datos.js";

// Nombre de la vista, siguiente parada y posición dentro del menú principal.
export const rutas = {
  inicio: ["Inicio", "que-es"],
  "que-es": ["Qué es Monera", "explorar"],
  explorar: ["Índice", "apuntar"],
  apuntar: ["Cómo se apunta", "anio", "explorar"],
  anio: ["Tu año", "rentabilidad", "explorar"],
  rentabilidad: ["El truco del +56 %", "cartera", "explorar"],
  cartera: ["Tu cartera", "avisos", "explorar"],
  avisos: ["Las alertas", "resumen", "explorar"],
  resumen: ["Tu semana", "amigos", "explorar"],
  amigos: ["Tus amigos", "privacidad", "explorar"],
  privacidad: ["Privacidad", "ordenador", "explorar"],
  ordenador: ["En el ordenador", "monedas", "explorar"],
  monedas: ["Las 43 criptos", "temas"],
  temas: ["Los temas", "caras"],
  caras: ["Empieza", "proyecto"],
  proyecto: ["Cómo está hecha", "inicio"],
  "mercado-demo": ["Mercado", "monedas", "explorar"],
  "perfil-demo": ["Perfil", "amigos", "explorar"],
  historial: ["Operaciones", "anio", "explorar"],
  cripto: ["Una cripto", "avisos", "explorar"],
  earn: ["Earn", "cartera", "explorar"]
};

/** Los capítulos en orden. Lo que no está aquí se abre desde dentro de las pantallas de la app. */
export const capitulos = [];
for (let id = "apuntar"; id !== "inicio"; id = rutas[id][1]) capitulos.push(id);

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
  if (accion === "compra") return { vista: "apuntar", moneda };
  if (accion === "desglose") return { vista: "cartera", hoja: accion };
  return { vista: "inicio" };
}
