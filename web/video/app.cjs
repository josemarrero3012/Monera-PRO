/*
 * Abre la app web de Monera, la de verdad, con datos inventados: los emuladores de Firebase en vez del servidor, los precios de
 * js/datos.js en vez de los de CoinGecko y un reloj que se puede parar para sacar cuadro a cuadro sus propias animaciones.
 *
 * Antes: compilarla (docs/app-web.md) y arrancar los emuladores de Auth (9099) y Firestore (8080) con el proyecto demo-monera.
 * La carpeta compilada se dice con la variable APP. Lleva dentro un firebase-config.json con "emulador": true.
 */
const { createServer } = require("node:http");
const fs = require("node:fs");
const path = require("node:path");
const { chromium } = require("playwright");
const sembrar = require("./sembrar.cjs");

const APP = process.env.APP ?? path.join(__dirname, "../../composeApp/build/dist/wasmJs/productionExecutable");
const TIPOS = { ".html": "text/html", ".js": "text/javascript", ".wasm": "application/wasm", ".json": "application/json" };
const CABECERAS = { "Access-Control-Allow-Origin": "*", "Content-Type": "application/json" };

function servirApp() {
  const servidor = createServer((peticion, respuesta) => {
    const ruta = path.normalize(decodeURIComponent(new URL(peticion.url, "http://x").pathname));
    fs.readFile(path.join(APP, ruta === "/" ? "index.html" : ruta), (fallo, datos) => {
      if (fallo) return respuesta.writeHead(404).end();
      respuesta.writeHead(200, { "Content-Type": TIPOS[path.extname(ruta) || ".html"] ?? "application/octet-stream" }).end(datos);
    });
  });
  return new Promise((listo) => servidor.listen(0, "127.0.0.1", () => listo(servidor)));
}

/** El mercado de ejemplo de la web, contestando como los tres servicios de precios que usa la app. */
async function inventarMercado(pagina, ahora) {
  const { DIA, MONEDAS, precio } = await import("../public/js/datos.js");
  const serie = (id, dias, cuantos) => Array.from({ length: cuantos }, (_, i) => { const t = dias * (1 - i / (cuantos - 1)); return [Math.round(ahora - t * DIA), precio(id, t)]; });
  const contestar = (ruta, datos) => ruta.fulfill(datos ? { status: 200, headers: CABECERAS, body: JSON.stringify(datos) } : { status: 404, headers: CABECERAS, body: "{}" });

  await pagina.route("https://api.coingecko.com/**", (ruta) => {
    const { pathname, searchParams } = new URL(ruta.request().url());
    if (pathname.endsWith("/coins/markets")) return contestar(ruta, searchParams.get("category") ? [] : Object.entries(MONEDAS).map(([id, m], i) => {
      const dia = serie(id, 1, 25).map(([, p]) => p);
      return { id, symbol: m.simbolo.toLowerCase(), name: m.nombre, image: "", current_price: m.hoy, price_change_percentage_24h: (m.hoy / dia[0] - 1) * 100, market_cap: m.hoy * 2e7, market_cap_rank: i + 1,
        total_volume: m.hoy * 5e5, high_24h: Math.max(...dia), low_24h: Math.min(...dia), ath: m.hoy * 1.4, circulating_supply: 2e7, sparkline_in_7d: { price: serie(id, 7, 169).map(([, p]) => p) } };
    }));
    const [, id, que] = pathname.match(/coins\/([^/]+)\/(\w+)/) ?? [];
    if (!MONEDAS[id]) return contestar(ruta);
    if (que === "market_chart") { const dias = Number(searchParams.get("days")); return contestar(ruta, { prices: serie(id, dias, dias <= 7 ? dias * 24 + 1 : dias <= 30 ? 241 : dias + 1) }); }
    const [d, m, a] = searchParams.get("date").split("-").map(Number);
    return contestar(ruta, { market_data: { current_price: { eur: precio(id, (ahora - Date.UTC(a, m - 1, d, 12)) / DIA) } } });
  });
  await pagina.route("https://api.frankfurter.dev/**", (ruta) => contestar(ruta, { rates: Object.fromEntries(Array.from({ length: 17 }, (_, i) => [new Date(ahora - i * DIA).toISOString().slice(0, 10), { EUR: 1 }])) }));
  await pagina.route(/coins\.llama\.fi|opentensor\.ai/, (ruta) => contestar(ruta));
}

/** Lo que hay en la pantalla, según su árbol de accesibilidad. */
const leer = (pagina) => pagina.evaluate(() => {
  const todo = [];
  const mirar = (raiz) => raiz.querySelectorAll("*").forEach((e) => {
    const nombre = (e.getAttribute("aria-label") || (e.children.length ? "" : e.textContent)).trim();
    const { x, y, width, height } = e.getBoundingClientRect();
    if (nombre && width) todo.push({ rol: e.getAttribute("role"), nombre, caja: [x, y, width, height] });
    if (e.shadowRoot) mirar(e.shadowRoot);
  });
  mirar(document);
  return todo;
});

/**
 * @param {{ahora: number, alto?: number, escala?: number, tema?: string}} opciones
 * `ahora` es la hora que marcará el reloj de la app; los datos se siembran para ese momento.
 */
module.exports = async function abrirApp({ ahora, alto = 794, escala = 3, tema = "VERANO" }) {
  const cuenta = await sembrar(ahora);
  const servidor = await servirApp();
  const navegador = await chromium.launch({ args: ["--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist"] });
  const contexto = await navegador.newContext({ viewport: { width: 390, height: alto }, deviceScaleFactor: escala, locale: "es-ES", timezoneId: "Europe/Madrid" });
  await contexto.addInitScript((t) => { localStorage.getItem("monera.tema") ?? localStorage.setItem("monera.tema", t); localStorage.setItem("monera.modoOscuro", "false"); }, tema);
  const pagina = await contexto.newPage();
  pagina.on("pageerror", (e) => console.error(e.message));
  await pagina.clock.install({ time: ahora - 60_000 });
  await inventarMercado(pagina, ahora);
  const url = `http://localhost:${servidor.address().port}/`;

  const buscar = async (nombre, rol) => {
    for (let i = 0; i < 40; i++) {
      const e = (await leer(pagina)).find((x) => (nombre instanceof RegExp ? nombre.test(x.nombre) : x.nombre === nombre) && (!rol || x.rol === rol));
      if (e) return e.caja;
      await pagina.waitForTimeout(150);
    }
    throw new Error(`No está en la pantalla: ${nombre}`);
  };
  const tocar = async (nombre, rol) => { const [x, y, w, h] = await buscar(nombre, rol); await pagina.mouse.click(x + w / 2, y + h / 2); return [x, y, w, h]; };
  const cargar = async () => {
    await pagina.addStyleTag({ content: ".firebase-emulator-warning { display: none !important; }" });
    await pagina.waitForTimeout(3000);
  };

  await pagina.goto(`${url}#entrar`);
  await cargar();
  for (const [campo, texto] of [["Correo electrónico", cuenta.correo], ["Contraseña", cuenta.clave]]) {
    await tocar(campo, "textbox");
    await pagina.waitForTimeout(350);
    await pagina.keyboard.type(texto, { delay: 35 });
  }
  await tocar("Iniciar sesión", "button");
  await buscar("Mis activos");
  await pagina.waitForTimeout(2500);

  return {
    pagina, buscar, tocar, leer: () => leer(pagina),
    /** Vuelve a abrirla con otro tema, sin cerrar la sesión. */
    async vestir(otro) { await pagina.evaluate((t) => localStorage.setItem("monera.tema", t), otro); await pagina.reload(); await cargar(); await buscar("Mis activos"); },
    async cerrar() { await navegador.close(); servidor.close(); }
  };
};
