// Formatos de la app: español, siempre con punto de millares y el signo menos tipográfico.
const opciones = { useGrouping: "always", minimumFractionDigits: 2, maximumFractionDigits: 2 };
const dosDecimales = new Intl.NumberFormat("es-ES", opciones);
const sinDecimales = new Intl.NumberFormat("es-ES", { useGrouping: "always", maximumFractionDigits: 0 });
const cantidad = (decimales) => new Intl.NumberFormat("es-ES", { useGrouping: "always", maximumFractionDigits: decimales });

// Lo que se redondea a cero va sin signo, como en la app
const conSigno = (n, texto) => (n < 0 ? "−" : n > 0 ? "+" : "") + texto;
const redondo = (n) => (Math.abs(n) < 0.005 ? 0 : n);

export const euros = (n) => `${dosDecimales.format(n).replace("-", "−")}\u00A0€`;
export const eurosEnteros = (n) => `${sinDecimales.format(n).replace("-", "−")}\u00A0€`;
export const eurosConSigno = (n) => conSigno(redondo(n), euros(Math.abs(n)));
export const porcentaje = (n) => conSigno(redondo(n), `${dosDecimales.format(Math.abs(n))}\u00A0%`);
export const unidades = (n) => cantidad(n >= 1000 ? 2 : n >= 1 ? 4 : 8).format(n);

/**
 * Lee un número escrito a la española («1.500,50») o a la inglesa («1,500.50»), como la app. Con los dos signos, el
 * último es el decimal; un punto solo separa miles si detrás hay grupos de tres cifras: «1.500» son mil quinientos y «100.5», cien y medio.
 */
export function leerNumero(texto) {
  const t = texto.replace(/\s/g, "");
  if (!/^\d*([.,]\d+)*[.,]?$/.test(t) || !/\d/.test(t)) return NaN;
  const decimal = t.includes(".") && t.includes(",") ? (t.lastIndexOf(".") > t.lastIndexOf(",") ? "." : ",")
    : t.includes(",") ? "," : /^\d{1,3}(\.\d{3})+$/.test(t) ? "," : ".";
  const [entera, ...resto] = t.split(decimal);
  if (resto.length > 1) return NaN;
  return Number(`${entera.replace(/[.,]/g, "") || 0}.${resto[0] || 0}`);
}
