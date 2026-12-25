/*
 * Las monedas que flotan a los lados del vídeo, sacadas de su misma escena. Uso, desde web/: node video/sueltas.cjs.
 * Las deja en public/img/vuelo. Las de cerca ya van desenfocadas: hacerlo en el navegador sería más lento.
 */
const fs = require("node:fs");
const path = require("node:path");
const { chromium } = require("playwright");
const servir = require("./servir.cjs");

const SALIDA = path.join(__dirname, "../public/img/vuelo");
const [AZUL, NARANJA] = ["#659FED", "#F07A12"];
const POSES = {
  "azul-cerca": { color: AZUL, angulo: 1.12, giro: 0.5, lado: 640, desenfoque: 0.045 },
  "naranja-cerca": { color: NARANJA, angulo: 0.8, giro: -0.6, lado: 640, desenfoque: 0.055 },
  "naranja-medio": { color: NARANJA, angulo: 0.62, giro: -0.35, lado: 360 },
  "azul-medio": { color: AZUL, angulo: 1.02, giro: 0.42, lado: 360 },
  "naranja-lejos": { color: NARANJA, angulo: 1.2, giro: 0.7, lado: 180, desenfoque: 0.02 },
  "azul-lejos": { color: AZUL, angulo: 0.45, giro: -0.5, lado: 180, desenfoque: 0.02 }
};

(async () => {
  fs.mkdirSync(SALIDA, { recursive: true });
  const { url, cerrar } = await servir();
  const navegador = await chromium.launch({ args: ["--use-gl=angle", "--use-angle=swiftshader", "--enable-unsafe-swiftshader"] });
  const pagina = await navegador.newPage();
  await pagina.goto(`${url}/video/escena.html`);
  await pagina.waitForFunction(() => window.suelta);
  for (const [nombre, pose] of Object.entries(POSES)) {
    const imagen = await pagina.evaluate((p) => window.suelta(p), pose);
    fs.writeFileSync(path.join(SALIDA, `${nombre}.webp`), Buffer.from(imagen.split(",")[1], "base64"));
  }
  await navegador.close();
  cerrar();
})();
