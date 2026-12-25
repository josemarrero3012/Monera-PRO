// Los colores de las monedas en 3D, sacados del tema: el segundo tono es el dinero puesto y el naranja, lo ganado.
const NARANJA = "#F07A12";
// Los tonos cálidos van más claros, para que no se confundan con el naranja de lo ganado
const CALIDOS = ["Melocoton", "Amarillo", "Coral", "Arena"];

function mezclar(uno, otro, t) {
  const canal = (hex, i) => parseInt(hex.slice(i, i + 2), 16);
  return `#${[1, 3, 5].map((i) => Math.round(canal(uno, i) + (canal(otro, i) - canal(uno, i)) * t).toString(16).padStart(2, "0")).join("")}`;
}

export function coloresDePilas() {
  const { a, b, principal, segundo } = window.moneraTemas.actual;
  const noche = window.moneraTemas.oscuro;
  return {
    puesto: mezclar(b[2], b[3], CALIDOS.includes(segundo ?? principal) ? 0.12 : 0.62),
    ganado: NARANJA,
    sombra: noche ? "#000000" : mezclar(a[4], b[4], 0.18),
    fuerzaSombra: noche ? 0.85 : 0.46,
    fondo: noche ? "#2a241f" : "#f3f1ee",
    noche
  };
}
