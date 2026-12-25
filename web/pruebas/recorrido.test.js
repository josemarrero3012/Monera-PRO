import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { CATALOGO } from "../public/js/catalogo.js";
import { MONEDAS } from "../public/js/datos.js";
import { resolver, rutas } from "../public/js/rutas.js";
import { piezas } from "../public/js/pila.js";

const leer = ruta => readFileSync(new URL(ruta, import.meta.url));
const pagina = leer("../public/index.html").toString();
const ui = "../../ui/src/commonMain/";

test("cada enlace de navegación abre una vista y cada paso tiene salida", () => {
  for (const [, hash] of pagina.matchAll(/<a [^>]*href="(#[^"]+)"/g)) {
    if (hash !== "#contenido" && hash !== "#inicio") assert.notEqual(resolver(hash).vista, "inicio", hash);
  }
  for (const [id, [, siguiente]] of Object.entries(rutas)) {
    assert.equal(resolver("#" + id).vista, id);
    assert.ok(pagina.includes('id="' + id + '"'), id);
    assert.ok(Object.hasOwn(rutas, siguiente), id);
  }
  assert.equal(resolver("#dentro").vista, "cartera");
  assert.equal(resolver("#perfil").vista, "amigos");
  assert.equal(resolver("#movil-avisos").vista, "avisos");
});

test("el catálogo, los detalles y las hojas se pueden abrir por su enlace", () => {
  for (const c of CATALOGO) {
    const foco = "cripto-" + c.logo;
    assert.deepEqual(resolver("#" + foco), { vista: "monedas", foco });
  }
  for (const moneda of Object.keys(MONEDAS)) {
    assert.deepEqual(resolver("#cripto/" + moneda), { vista: "cripto", moneda });
    assert.deepEqual(resolver("#alerta/" + moneda), { vista: "avisos", hoja: "alerta", moneda });
    assert.deepEqual(resolver("#compra/" + moneda), { vista: "cartera", hoja: "compra", moneda });
  }
  assert.equal(resolver("#desglose").hoja, "desglose");
  for (const hash of ["", "#constructor", "#cripto/__proto__", "#alerta/%", "#cripto-bitcoin/1", "#compra/bitcoin/extra"]) {
    assert.equal(resolver(hash).vista, "inicio", hash);
  }
});

test("las pestañas conservan los nombres y el orden de BarraMonera", () => {
  const app = leer(ui + "kotlin/com/josemanuel/monera/ui/components/BarraMonera.kt").toString();
  const nombres = [...app.matchAll(/[A-Z]+\("([^"]+)", IconosMonera\./g)].map(m => m[1]);
  const barra = pagina.match(/<nav class="barra-app"[^>]*>([\s\S]*?)<\/nav>/)[1];
  assert.equal(nombres.length, 4);
  assert.deepEqual([...barra.matchAll(/<\/svg>([^<]+)<\/a>/g)].map(m => m[1]), nombres);
  assert.match(barra, /Mercado<\/a>\s*<button[^>]+aria-label="Nueva operación"/);
});

test("las piezas de la cartera usan las dos caras de la app y distinguen beneficio y pérdida", () => {
  for (const nombre of ["moneda_lisa.webp", "moneda_ganada.webp"]) {
    assert.deepEqual(leer("../public/img/pila/" + nombre), leer(ui + "composeResources/drawable/" + nombre));
  }
  assert.deepEqual(piezas(0, 0), []);
  const ganancia = piezas(750, 250, 10);
  assert.equal(ganancia.at(-1).altura, 10);
  assert.equal(ganancia.filter(p => !p.naranja).at(-1).altura, 7.5);
  const perdida = piezas(1000, -250, 10);
  assert.ok(perdida.every(p => !p.naranja));
  assert.equal(perdida.at(-1).altura, 7.5);
});

test("la portada conserva sus accesos y el vídeo queda en una plantilla hasta entrar", () => {
  assert.ok(pagina.includes("<h1>Lo que aportas y lo que ganas</h1>"));
  assert.match(pagina, /href="app\/#registro">Comienza ya/);
  assert.match(pagina, /href="app\/#entrar">Inicia sesión/);
  assert.match(pagina, /href="#cartera">Pruébala sin cuenta/);
  const pelicula = pagina.match(/<template id="pelicula">([\s\S]*?)<\/template>/)[1];
  assert.equal((pelicula.match(/img\/vuelo\//g) || []).length, 6);
  // Cada formato, primero en HEVC (más nítido con el mismo peso) y después en H.264 para quien no lo lea
  const fuentes = [...pelicula.matchAll(/<source src="video\/([^"]+)"/g)].map((m) => m[1]);
  assert.deepEqual(fuentes, ["moneda-vertical-hevc.mp4", "moneda-vertical.mp4", "moneda-hevc.mp4", "moneda.mp4"]);
});

test("las cifras que cuenta la historia son las de la cartera de ejemplo", async () => {
  const { DATOS } = await import("../public/js/relato.js");
  const { puesto, ganado, compras, rentabilidad, moneda, suelta } = DATOS;
  const naranja = pagina.match(/<div class="llave naranja"[^>]*><p><b>([\d.]+)/)[1];
  assert.equal(naranja, String(Math.floor(ganado)));
  assert.equal(compras.length, 9); // una pila por compra, y nueve columnas de fechas
  // Una compra de hoy sube lo aportado y deja igual la rentabilidad, que es lo que enseña el cuarto plano
  const { ahora } = await import("../public/js/relato.js");
  const { serie } = await import("../public/js/datos.js");
  const { variacion } = await import("../public/js/motor.js");
  const conOtra = [...compras, { ...compras[0], t: ahora, importe: 500, unidades: 0 }];
  const puntos = serie(compras, compras[0].t, ahora, 110);
  puntos.at(-1).valor += 500;
  assert.ok(Math.abs(variacion(puntos, conOtra).rentabilidad - rentabilidad) < 1e-9);
  assert.equal(puesto % moneda, 0);
  assert.ok(compras.every((c) => c.importe % suelta === 0));
});
