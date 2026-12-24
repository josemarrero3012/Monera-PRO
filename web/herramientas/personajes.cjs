/*
 * Saca de la app los doce personajes de perfil, cada uno con un color y un fondo, para enseñarlos en la web.
 * Uso, desde web/: APP=<carpeta compilada> node herramientas/personajes.cjs. Necesita lo mismo que video/app.cjs, y cwebp o ffmpeg.
 */
const { execFileSync } = require("node:child_process");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const abrirApp = require("../video/app.cjs");

const SALIDA = path.join(__dirname, "../public/img/personajes");
// En la app el búho de Lucía es violeta sobre sol y el zorro de Álex, naranja sobre cielo
const PERSONAJES = [
  ["Zorro", "naranja", "cielo"], ["Búho", "violeta", "sol"], ["Perro", "hueso", "menta"], ["Toro", "coral", "marino"], ["Cohete", "azul", "melocotón"], ["Planeta", "violeta", "marino"],
  ["Rayo", "naranja", "tinta"], ["Diamante", "azul", "rosa"], ["Ola", "azul", "sol"], ["Escudo", "verde", "lavanda"], ["Eslabones", "naranja", "menta"], ["Cima", "verde", "cielo"]
];
const LADO = 256;
const GRANDE = { x: 128, y: 161.5, width: 134, height: 134 }; // el avatar grande de «¿Cómo te ven?», sin su borde

(async () => {
  fs.mkdirSync(SALIDA, { recursive: true });
  const temporal = fs.mkdtempSync(path.join(os.tmpdir(), "personajes-"));
  const app = await abrirApp({ ahora: Date.now(), escala: 3 });
  const { pagina, tocar } = app;
  await tocar("Perfil", "tab"); await pagina.waitForTimeout(1200);
  await tocar("Editar perfil", "button"); await pagina.waitForTimeout(1200);
  await tocar("Continuar", "button"); await pagina.waitForTimeout(1200);
  for (const [nombre, color, fondo] of PERSONAJES) {
    await tocar(`Color ${color}`, "radio");
    await tocar(`Fondo ${fondo}`, "radio");
    await tocar(nombre, "radio");
    await pagina.waitForTimeout(1900); // que acabe el saludo
    const png = path.join(temporal, "a.png");
    await pagina.screenshot({ path: png, clip: GRANDE });
    const fichero = nombre.toLowerCase().normalize("NFD").replace(/\p{M}/gu, "");
    execFileSync("ffmpeg", ["-y", "-loglevel", "error", "-i", png, "-vf", `scale=${LADO}:${LADO}:flags=lanczos`, "-c:v", "libwebp", "-quality", "88", path.join(SALIDA, `${fichero}.webp`)]);
  }
  await app.cerrar();
  fs.rmSync(temporal, { recursive: true });
})();
