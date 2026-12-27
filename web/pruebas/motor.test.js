import test from "node:test";
import assert from "node:assert/strict";
import { desdeCero, variacion } from "../public/js/motor.js";
import { leerNumero } from "../public/js/formato.js";
import { DIA, operacion, operacionesDeEjemplo, serie } from "../public/js/datos.js";

const cerca = (a, b) => assert.ok(Math.abs(a - b) < 1e-6, `${a} ≠ ${b}`);

test("sin aportaciones, el resultado es el cambio de saldo", () => {
  const v = variacion([{ t: 0, valor: 1000 }, { t: 30, valor: 1060 }], []);
  cerca(v.resultado, 60);
  cerca(v.rentabilidad, 6);
});

test("una aportación no es ganancia y se pondera por el tiempo invertido", () => {
  const v = variacion([{ t: 0, valor: 1000 }, { t: 30, valor: 1560 }], [{ t: 15, importe: 500 }]);
  cerca(v.aportacion, 500);
  cerca(v.resultado, 60);
  cerca(v.rentabilidad, (60 / 1250) * 100);
});

test("los flujos del instante inicial ya están en el saldo; los del final cuentan sin peso", () => {
  const v = variacion([{ t: 0, valor: 1000 }, { t: 30, valor: 1560 }], [{ t: 0, importe: 1000 }, { t: 30, importe: 500 }]);
  cerca(v.aportacion, 500);
  cerca(v.rentabilidad, 6);
});

test("sin tiempo o sin serie no hay variación", () => {
  assert.equal(variacion([{ t: 0, valor: 1 }], []), null);
  assert.equal(variacion([{ t: 5, valor: 1 }, { t: 5, valor: 2 }], []), null);
});

test("comprar ahora en la demo sube el saldo, no el resultado", () => {
  const ahora = Date.UTC(2026, 11, 21);
  const antes = operacionesDeEjemplo(ahora);
  const despues = [...antes, operacion("bitcoin", 0, 500, ahora)];
  for (const dias of [1, 7, 30, 300]) {
    const a = variacion(serie(antes, ahora - dias * DIA, ahora, 50), antes);
    const b = variacion(serie(despues, ahora - dias * DIA, ahora, 50), despues);
    cerca(b.final - a.final, 500);
    cerca(b.resultado, a.resultado);
    cerca(b.rentabilidad, a.rentabilidad);
  }
});

test("desde la primera operación, la primera compra es dinero puesto", () => {
  const v = desdeCero([{ t: 0, valor: 100 }, { t: 30, valor: 330 }], [{ t: 0, importe: 100 }, { t: 10, importe: 200 }]);
  cerca(v.inicial, 0);
  cerca(v.aportacion, 300);
  cerca(v.resultado, 30);
  cerca(v.rentabilidad, 10);
});

test("los importes se leen a la española y a la inglesa", () => {
  for (const [texto, n] of [["1.500,50", 1500.5], ["1,500.50", 1500.5], ["1.500", 1500], ["1.000.000", 1e6], ["100.5", 100.5], ["100,5", 100.5], ["70,000", 70], ["500", 500], ["0,01", 0.01], ["10.", 10]]) {
    cerca(leerNumero(texto), n);
  }
  for (const texto of ["", " ", "abc", "-5", "1,2,3", "."]) assert.ok(Number.isNaN(leerNumero(texto)), texto);
});
