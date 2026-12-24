import { MONEDAS, precio, operacionesDeEjemplo, DIA } from "../../public/js/datos.js";
import fs from "node:fs";
const src = fs.readFileSync(new URL("../../../shared/src/commonMain/kotlin/com/josemanuel/monera/data/FichaCripto.kt", import.meta.url), "utf8");
const fichas = [...src.matchAll(/^\s+([A-Z_0-9]+)\("([^"]+)", "([^"]+)", 0x\w+, "([^"]+)"/gm)].map(([, k, nombre, simbolo, id]) => ({ k, nombre, simbolo, id }));
const ahora = Number(process.argv[2]);
const otros = { tether: .86, "usd-coin": .86, dai: .86, "ethena-usde": .86, binancecoin: 612, ripple: 1.92, cardano: .61, dogecoin: .142, tron: .27, polkadot: 4.1, "avalanche-2": 21.4, litecoin: 88, "polygon-ecosystem-token": .31, "shiba-inu": .0000112, stellar: .27, monero: 288, hyperliquid: 33.6, sui: 2.84, "bitcoin-cash": 446, near: 2.6, uniswap: 7.9, aave: 214, zcash: 268, "leo-token": 8.2, "the-open-network": 2.7, "hedera-hashgraph": .18 };
MONEDAS; const az = (a, b) => { const x = Math.sin(a * 91.7 + b * 13.3) * 9999; return x - Math.floor(x); };
const monedas = fichas.map(({ nombre, simbolo, id }, i) => {
  const f = (d) => MONEDAS[id] ? precio(id, d) : (otros[id] ?? .4 + 5 * az(i, 1)) * ([.86].includes(otros[id]) ? 1 : 1 + .05 * Math.sin(d * 1.1 + i) - .05 * Math.sin(i) + .02 * Math.sin(d * 5 + i * 3) - .02 * Math.sin(i * 3));
  return { id, simbolo, nombre, hoy: f(0), c24: (f(0) / f(1) - 1) * 100, rango: i + 1, serie: Array.from({ length: 169 }, (_, j) => f(7 - j / 24)),
    h30: MONEDAS[id] ? Array.from({ length: 721 }, (_, j) => [ahora - 30 * DIA + j * 3.6e6, f(30 - j / 24)]) : [], h365: MONEDAS[id] ? Array.from({ length: 367 }, (_, j) => [ahora - (366 - j) * DIA, f(366 - j)]) : [] };
});
const k = (id) => fichas.find((f) => f.id === id).k;
const todas = operacionesDeEjemplo(ahora).map((o, i) => ({ id: "o" + i, cripto: k(o.id), importe: o.importe, precio: o.importe / o.unidades, t: Math.round(o.t), unidades: o.unidades, earn: o.earn }));
// El staking sale de una compra normal de TAO: así cuenta como aportado, igual que en la web
fs.writeFileSync(process.argv[3], JSON.stringify({ ahora, monedas, ops: todas, stake: todas.find((o) => o.earn) }));
