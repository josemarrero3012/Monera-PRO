/*
 * Los temas de Monera (los mismos de ui/theme/Temas.kt; pruebas/temas.test.js comprueba que no se separan).
 * Es un script clásico en <head> para vestir la página antes del primer pintado, sin destello.
 */
(() => {
  // tinte, tinte2, brillo, acento, profundo
  const TONOS = {
    Melocoton: ["#FFF1E8", "#FFDDC8", "#FFC3A0", "#F2763A", "#7A300F"],
    Lavanda: ["#F0EDFF", "#DFD9FF", "#C6BBFF", "#7B68EE", "#3A2E8A"],
    Menta: ["#E4F6EE", "#C4EBDA", "#9FDEC4", "#2BAE7A", "#0F5A3F"],
    Cielo: ["#E8F1FD", "#CDE0FA", "#A9CBF6", "#3C86E8", "#123F7D"],
    Amarillo: ["#FFF6D6", "#FFEAA6", "#FFDC6E", "#E0A800", "#6B4E00"],
    Rosa: ["#FFEEF2", "#FFD9E2", "#FFBFD0", "#E5577E", "#8A2443"],
    Coral: ["#FFEDEA", "#FFD5CE", "#FFB6A8", "#F0654F", "#8A2E22"],
    Salvia: ["#EDF3EA", "#D6E5D0", "#B9D3AF", "#6E9A5E", "#3B5A2F"],
    Arena: ["#F7F0E6", "#ECDDC6", "#DEC6A2", "#B88A4A", "#6A4A22"],
    Turquesa: ["#E3F7F7", "#C2ECEC", "#97DDDD", "#22A6A6", "#0D5858"],
    Pervinca: ["#ECEFFF", "#D5DCFF", "#B5C1FF", "#5B6EE8", "#2B3A8C"]
  };
  const DUO = ["#FBFAF8", "#ECE9E4"];
  // id, nombre, tono principal, segundo tono (o null), [fondo, línea]
  const TEMAS = [
    ["MELOCOTON", "Melocotón", "Melocoton", null, ["#FBF8F5", "#F1E6DD"]],
    ["LAVANDA", "Lavanda", "Lavanda", null, ["#F8F7FC", "#E9E6F4"]],
    ["MENTA", "Menta", "Menta", null, ["#F5FAF8", "#E0EEE8"]],
    ["CIELO", "Cielo", "Cielo", null, ["#F5F8FC", "#E1E8F2"]],
    ["MANTEQUILLA", "Mantequilla", "Amarillo", null, ["#FDFBF3", "#F1ECDA"]],
    ["ATARDECER", "Atardecer", "Melocoton", "Lavanda", DUO],
    ["BRISA", "Brisa", "Menta", "Cielo", DUO],
    ["LIMONADA", "Limonada", "Amarillo", "Menta", DUO],
    ["LILA", "Lila", "Lavanda", "Rosa", DUO],
    ["ARRECIFE", "Arrecife", "Coral", "Turquesa", DUO],
    ["OLIVAR", "Olivar", "Salvia", "Arena", DUO],
    ["CREPUSCULO", "Crepúsculo", "Pervinca", "Melocoton", DUO],
    ["SORBETE", "Sorbete", "Rosa", "Menta", DUO],
    ["COSTA", "Costa", "Arena", "Cielo", DUO],
    ["JARDIN", "Jardín", "Lavanda", "Menta", DUO],
    ["VERANO", "Verano", "Amarillo", "Cielo", DUO],
    ["FLAMENCO", "Flamenco", "Coral", "Lavanda", DUO],
    ["TROPICAL", "Tropical", "Turquesa", "Amarillo", DUO]
  ].map(([id, nombre, a, b, [fondo, linea]]) => ({ id, nombre, principal: a, segundo: b, a: TONOS[a], b: TONOS[b ?? a], fondo, linea }));

  const PARTES = ["tinte", "tinte2", "brillo", "acento", "profundo"];
  const raiz = document.documentElement;
  let actual;

  function vestir(id) {
    actual = TEMAS.find((t) => t.id === id) ?? TEMAS.find((t) => t.id === "VERANO");
    PARTES.forEach((parte, i) => {
      raiz.style.setProperty(`--a-${parte}`, actual.a[i]);
      raiz.style.setProperty(`--b-${parte}`, actual.b[i]);
    });
    // Con un solo tono, el suelo va más claro que el campo para que se distingan
    raiz.style.setProperty("--suelo-claro", actual.segundo ? actual.b[2] : actual.a[0]);
    raiz.style.setProperty("--fin-aurora", actual.segundo ? actual.b[1] : actual.a[0]);
    raiz.style.setProperty("--fondo-claro", actual.fondo);
    raiz.style.setProperty("--linea-clara", actual.linea);
  }

  // La web arranca siempre igual: Verano y en claro. Cambiarla dura lo que dure la visita.
  vestir("VERANO");

  window.moneraTemas = {
    TEMAS,
    get actual() { return actual; },
    elegir(id) {
      vestir(id);
      document.dispatchEvent(new CustomEvent("monera:tema"));
    },
    get oscuro() { return raiz.dataset.modo === "oscuro"; },
    oscurecer(si) {
      raiz.dataset.modo = si ? "oscuro" : "claro";
      document.dispatchEvent(new CustomEvent("monera:tema"));
    }
  };
})();
