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

/** Lee un número escrito a la española: «1.500,50». */
export const leerNumero = (texto) => (texto.trim() ? Number(texto.trim().replace(/\./g, "").replace(",", ".")) : NaN);
