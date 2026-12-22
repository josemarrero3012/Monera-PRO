import test from "node:test";
import assert from "node:assert/strict";
import { lunesDe, posicion, revisar, semanas } from "../public/js/calculos.js";
import { operacion, operacionesDeEjemplo, precio, valorEn } from "../public/js/datos.js";

const cerca = (a, b) => assert.ok(Math.abs(a - b) < 1e-6, `${a} ≠ ${b}`);
const ahora = new Date(2026, 11, 22, 10).getTime();

test("la posición junta lo disponible y lo que está en Earn", () => {
  const ops = [operacion("solana", 10, 100, ahora), operacion("solana", 5, 300, ahora, true)];
  const p = posicion(ops, "solana");
  cerca(p.medio, 400 / p.unidades);
  cerca(p.valor, p.unidades * precio("solana", 0));
  cerca(p.latente, p.valor - 400);
  cerca(p.enEarn, ops[1].unidades);
  assert.equal(posicion(ops, "bitcoin"), null);
});

test("las semanas van de lunes a lunes, encadenadas, y la última llega hasta ahora", () => {
  const ops = operacionesDeEjemplo(ahora);
  const lista = semanas(ops, ahora, 12);
  assert.equal(lista.length, 12);
  assert.equal(new Date(lista[11].desde).getDate(), 21);
  assert.equal(lista[11].hasta, ahora);
  lista.forEach((s, i) => {
    assert.equal(new Date(s.desde).getDay(), 1);
    if (i) assert.equal(s.desde, lista[i - 1].hasta);
    cerca(s.final - s.inicial, s.aportacion + s.resultado);
    cerca(s.porActivo.reduce((t, a) => t + a.resultado, 0), s.resultado);
  });
  cerca(lista[11].final, valorEn(ops, ahora, ahora));
});

test("el domingo pertenece a la semana que empezó seis días antes", () => {
  assert.equal(lunesDe(new Date(2026, 11, 27, 23).getTime()), new Date(2026, 11, 21).getTime());
});

test("un aviso salta al cruzar el umbral, una vez, y calla si está en pausa", () => {
  const nueva = (cambios) => ({ arriba: false, umbral: 100, estado: "activa", unaVez: true, dentro: false, ...cambios });
  const a = nueva();
  assert.deepEqual([110, 99, 98, 110, 99].map((v) => revisar(a, v)), [false, true, false, false, false]);
  assert.equal(a.estado, "avisada");
  const b = nueva({ unaVez: false });
  assert.deepEqual([99, 98, 110, 99].map((v) => revisar(b, v)), [true, false, false, true]);
  assert.equal(revisar(nueva({ estado: "pausada" }), 50), false);
  assert.equal(revisar(nueva({ dentro: true }), 50), false);
});
