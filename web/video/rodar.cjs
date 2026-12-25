/*
 * Rueda el vídeo de la web: abre escena.html, avanza el reloj a mano y guarda cada cuadro. Ver guion.md.
 * Uso, desde web/: node video/rodar.cjs prueba 1.5 6.2 | cuadros 0 720 | montar | montar 2k
 * Con «vertical» delante, el montaje para el móvil.
 */
const { execFileSync } = require("node:child_process");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const servir = require("./servir.cjs");

const FPS = 60;
const AQUI = __dirname;
const argumentos = process.argv.slice(2);
const VERTICAL = argumentos[0] === "vertical";
const [orden, ...datos] = argumentos.slice(VERTICAL ? 1 : 0);
const CUADROS = path.join(AQUI, "cuadros", VERTICAL ? "vertical-2" : "horizontal-2");
const SALIDA = path.join(AQUI, "../public/video");

async function rodar(tomas) {
  const { chromium } = require("playwright");
  fs.mkdirSync(CUADROS, { recursive: true });
  const { url, cerrar } = await servir();
  const navegador = await chromium.launch({ args: ["--use-gl=angle", "--use-angle=swiftshader", "--enable-unsafe-swiftshader"] });
  const pagina = await navegador.newPage();
  pagina.on("pageerror", (e) => console.error(e.message));
  pagina.on("console", (m) => { if (!m.text().includes("GL Driver Message")) console.error(m.text()); });
  await pagina.goto(`${url}/video/escena.html${VERTICAL ? "?vertical" : ""}`);
  await pagina.waitForFunction(() => window.cuadro);
  for (const [nombre, t] of tomas) {
    const imagen = await pagina.evaluate((s) => window.cuadro(s), t);
    fs.writeFileSync(path.join(CUADROS, `${nombre}.jpg`), Buffer.from(imagen.split(",")[1], "base64"));
  }
  await navegador.close();
  cerrar();
}

/*
 * Dos ficheros por formato. El primero, H.264 a 1080, lo abre cualquier navegador. El segundo, HEVC de 10 bits, lleva todo el
 * detalle con el que se rueda y no hace bandas en los degradados: pesa menos y, medido contra los cuadros a tamaño de pantalla,
 * se parece más a ellos (43 dB frente a 39 en vertical, 44 frente a 37 en horizontal). `animation` va bien con colores lisos.
 */
function montar(solo2k) {
  fs.mkdirSync(SALIDA, { recursive: true });
  const taller = fs.mkdtempSync(path.join(os.tmpdir(), "sonido-"));
  execFileSync(process.execPath, [path.join(AQUI, "sonido.mjs"), taller], { stdio: "inherit" });
  const entrada = ["-y", "-loglevel", "error", "-framerate", String(FPS), "-i", path.join(CUADROS, "%04d.jpg")];
  const sonido = ["-i", path.join(taller, "sonido.wav"), "-map", "0:v", "-map", "1:a", "-c:a", "aac", "-b:a", "160k"];
  // Los JPEG vienen en rango completo y BT.601; sin convertirlos, el amarillo del vídeo no sería el de la página
  const color = (medida, formato) => `scale=${medida}:flags=lanczos:in_color_matrix=bt601:in_range=pc:out_color_matrix=bt709:out_range=tv,format=${formato}`;
  const marcas = ["-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709", "-color_range", "tv", "-movflags", "+faststart"];
  const ffmpeg = (...resto) => execFileSync("ffmpeg", [...entrada, ...resto], { stdio: "inherit" });
  const nombre = VERTICAL ? "monera-vertical" : "monera";
  // Los vídeos llevan «sonido» en el nombre porque los navegadores guardan una semana los de antes, que eran mudos
  const corriente = VERTICAL ? "1080:1350" : "1920:1080";
  if (!solo2k) {
    ffmpeg("-frames:v", "1", "-vf", `scale=${corriente}:flags=lanczos`, "-q:v", "3", path.join(SALIDA, `${nombre}.jpg`));
    ffmpeg(...sonido, "-vf", color(corriente, "yuv420p"), "-c:v", "libx264", "-preset", "slow", "-crf", VERTICAL ? "24" : "22", "-profile:v", "high", ...marcas, path.join(SALIDA, `${nombre}-sonido.mp4`));
  }
  ffmpeg(...sonido, "-vf", color("iw:ih", "yuv420p10le"), "-c:v", "libx265", "-preset", "slow", "-tune", "animation", "-crf", VERTICAL ? "29" : "28", "-tag:v", "hvc1",
    "-x265-params", "log-level=error:colorprim=bt709:transfer=bt709:colormatrix=bt709:range=limited", ...marcas, path.join(SALIDA, `${nombre}-sonido-2k.mp4`));
  fs.rmSync(taller, { recursive: true });
}

if (orden === "montar") montar(datos[0] === "2k");
else if (orden === "prueba") rodar(datos.map((t) => [`prueba-${t}`, Number(t)]));
else if (orden === "cuadros") {
  const [desde, hasta] = datos.map(Number);
  rodar(Array.from({ length: hasta - desde }, (_, i) => [String(desde + i).padStart(4, "0"), (desde + i) / FPS]));
} else console.error("Uso: node video/rodar.cjs [vertical] prueba <segundos…> | cuadros <desde> <hasta> | montar");
