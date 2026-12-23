// Las monedas se mueven con fórmulas: estas pruebas aseguran que no hay saltos, temblores ni monedas a medio caer.
import assert from "node:assert/strict";
import { test } from "node:test";
import { GRAVEDAD, GROSOR, arco, caida, hundimiento, lanzamiento, salida, separar } from "../public/js/fisica.js";
import { malla } from "../public/js/materiales.js";

const PASO = 1 / 240;
const recorrer = (camino, hasta = camino.fin) => Array.from({ length: Math.ceil(hasta / PASO) + 1 }, (_, i) => camino.en(i * PASO));
const saltoMayor = (valores) => Math.max(...valores.slice(1).map((v, i) => Math.abs(v - valores[i])));
/** Cuántas veces cambia de sentido: es lo que se ve como un temblor. */
const vaivenes = (valores) => {
  const pasos = valores.slice(1).map((v, i) => v - valores[i]).filter((d) => Math.abs(d) > 1e-6);
  return pasos.slice(1).filter((d, i) => Math.sign(d) !== Math.sign(pasos[i])).length;
};

const lluvia = caida({ alto: 14, velocidad: 13, angulo: 0.16, giro: 0.9, rebote: 0.13 });

test("la caída empieza ya en marcha y no espera arriba", () => {
  const [uno, dos] = recorrer(lluvia);
  assert.ok(Math.abs(uno.y - 14) < 1e-9);
  assert.ok(uno.y - dos.y > 12 * PASO, "en el primer instante ya baja");
});

test("en el aire la moneda gira a velocidad constante, sin balancearse", () => {
  const enElAire = recorrer(lluvia, 0.3).map((p) => p.angulo);
  assert.equal(vaivenes(enElAire), 0);
});

test("la caída no da saltos y acaba plana y quieta en su sitio", () => {
  const posturas = recorrer(lluvia);
  const velocidadMayor = Math.sqrt(13 ** 2 + 2 * GRAVEDAD * 14);
  assert.ok(saltoMayor(posturas.map((p) => p.y)) <= velocidadMayor * PASO * 1.05);
  assert.ok(saltoMayor(posturas.map((p) => p.angulo)) < 0.05);
  assert.ok(vaivenes(posturas.map((p) => p.angulo)) <= 3, "un vaivén al posarse y nada más");
  const final = lluvia.en(lluvia.fin);
  assert.equal(final.y, 0);
  assert.equal(final.angulo, 0);
});

test("una compra vuela del botón a la pila", () => {
  const vuelo = arco({ x: -9, y: 2, dura: 0.62, angulo: 0.12, giro: 1 });
  assert.deepEqual([vuelo.en(0).x, vuelo.en(0).y], [-9, 2]);
  assert.ok(Math.max(...recorrer(vuelo).map((p) => p.y)) > 2.5, "sube antes de bajar");
  const { x, y, angulo } = vuelo.en(vuelo.fin);
  assert.deepEqual([x, y, angulo], [0, 0, 0]);
});

test("lo ganado salta sin moverse de golpe", () => {
  const salto = arco({ y: -0.6, dura: 0.77, angulo: 0.12, giro: -0.12 / 0.77 });
  assert.ok(Math.abs(salto.en(0).angulo) < 1e-9);
  assert.ok(Math.abs(salto.en(0).y + 0.6) < 1e-9);
});

test("la moneda que sale de la pila avanza siempre y nunca atraviesa la de destino", () => {
  const viaje = Array.from({ length: 401 }, (_, i) => salida(i / 400, 2.4, 3, 0.45));
  assert.equal(vaivenes(viaje.map((p) => p.x)), 0);
  assert.ok(saltoMayor(viaje.map((p) => p.x)) < 0.02);
  assert.ok(viaje.every((p) => p.y - Math.sin(Math.abs(p.angulo)) >= 0.45 - 1e-9));
  assert.ok(Math.abs(viaje.at(-1).x - 2.4) < 1e-9 && Math.abs(viaje.at(-1).y - 0.45) < 1e-9, "llega a su sitio");
  assert.equal(hundimiento(0), 0);
  assert.equal(hundimiento(1), GROSOR);
});

test("la moneda lanzada cae de la cara que toca y se para", () => {
  for (const medias of [4, 5]) {
    const tiro = lanzamiento({ dura: 1, medias });
    assert.equal(tiro.en(0.5).medias, 0);
    assert.equal(tiro.en(tiro.fin).medias, medias);
    assert.equal(tiro.en(tiro.fin).angulo, 0);
    assert.ok(Math.abs(tiro.en(0.9999).angulo - medias * Math.PI - tiro.en(1).angulo) < 0.01, "sin salto al caer");
  }
});

test("la malla cabe en índices de 16 bits y mide lo que dice", () => {
  const { vertices, indices } = malla();
  assert.ok(Math.max(...indices) < vertices.length / 6);
  assert.ok(vertices.length / 6 < 65_536);
  const alturas = vertices.filter((_, i) => i % 6 === 1);
  assert.ok(Math.abs(Math.max(...alturas) - GROSOR / 2) < 1e-6);
});

test("al separarlas, cada moneda ganada sigue siendo la misma aunque la lista se reordene para dibujar", () => {
  const monedas = Array.from({ length: 15 }, (_, i) => ({ orden: i, tipo: i < 2 ? 1 : 0, pila: 0, x: 0, y: 0, torcida: i / 100 }));
  const [una, otra] = monedas;
  const distancia = 2.4;
  const recorrido = [];
  for (let i = 0; i <= 2000; i++) {
    separar(monedas, i / 2000, distancia);
    recorrido.push([una, otra].map((k) => ({ x: k.x + k.pila * distancia, y: k.y })));
    monedas.sort((a, b) => a.pila - b.pila || a.y - b.y);
  }
  for (const i of [0, 1]) {
    assert.ok(saltoMayor(recorrido.map((r) => r[i].x)) < 0.02);
    assert.ok(saltoMayor(recorrido.map((r) => r[i].y)) < 0.05);
  }
});

/** Cuánto se meten una en otra dos monedas vistas de lado, como rectángulos girados. Negativo si no se tocan. */
function solape(a, b) {
  const ejes = [a, b].flatMap(({ angulo }) => [[Math.cos(angulo), Math.sin(angulo)], [-Math.sin(angulo), Math.cos(angulo)]]);
  const medio = ({ angulo }, [ex, ey]) => Math.abs(Math.cos(angulo) * ex + Math.sin(angulo) * ey) + (GROSOR / 2) * Math.abs(-Math.sin(angulo) * ex + Math.cos(angulo) * ey);
  return Math.min(...ejes.map((e) => medio(a, e) + medio(b, e) - Math.abs((a.x - b.x) * e[0] + (a.y - b.y) * e[1])));
}

test("al separarlas, ninguna moneda se mete en otra", () => {
  for (const distancia of [2.35, 2.9, 3.6]) {
    for (const [puesto, ganado] of [[13, 2], [15, 1], [7, 1], [9, 2]]) {
      const monedas = Array.from({ length: puesto + ganado }, (_, i) => ({ orden: i, tipo: i < ganado ? 1 : 0, pila: 0, x: 0, y: 0, torcida: i % 2 ? 0.0425 : -0.0425 }));
      for (let i = 0; i <= 600; i++) {
        separar(monedas, i / 600, distancia);
        const cajas = monedas.map((k) => ({ x: k.x + k.pila * distancia, y: k.y, angulo: k.libre?.angulo ?? 0 }));
        cajas.forEach((a, n) => cajas.slice(n + 1).forEach((b) => assert.ok(solape(a, b) < 0.012, `${puesto}+${ganado} a ${distancia}, avance ${i / 600}: ${solape(a, b).toFixed(3)}`)));
      }
    }
  }
});
