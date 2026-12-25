/*
 * Llena los emuladores de Firebase con dos personas inventadas y la misma cartera de ejemplo que enseña la web, para que
 * la app de verdad salga en el vídeo sin tocar la cuenta de nadie. Lo usa app.cjs.
 */
const PROYECTO = "demo-monera";
const CUENTAS = "http://127.0.0.1:9099";
const BASE = "http://127.0.0.1:8080";
const CLAVE = "prueba1234";
const EN_LA_APP = { bitcoin: "BITCOIN", ethereum: "ETHEREUM", solana: "SOLANA", chainlink: "CHAINLINK", bittensor: "BITTENSOR" };

async function pedir(url, metodo, cuerpo) {
  const r = await fetch(url, { method: metodo, headers: { "Content-Type": "application/json", Authorization: "Bearer owner" }, body: cuerpo && JSON.stringify(cuerpo) });
  if (!r.ok) throw new Error(`${url}: ${await r.text()}`);
  return r.json().catch(() => ({}));
}

/** Un número que Firestore tiene que guardar con decimales aunque sea redondo. */
const real = (n) => ({ real: n });
function valor(x) {
  if (typeof x === "string") return { stringValue: x };
  if (typeof x === "boolean") return { booleanValue: x };
  if (typeof x === "number") return { integerValue: String(Math.round(x)) };
  if (x instanceof Date) return { timestampValue: x.toISOString() };
  if (Array.isArray(x)) return { arrayValue: { values: x.map(valor) } };
  if ("real" in x) return { doubleValue: x.real };
  return { mapValue: { fields: campos(x) } };
}
const campos = (o) => Object.fromEntries(Object.entries(o).map(([k, x]) => [k, valor(x)]));
const poner = (ruta, datos) => pedir(`${BASE}/v1/projects/${PROYECTO}/databases/(default)/documents/${ruta}`, "PATCH", { fields: campos(datos) });

async function persona(correo, perfil) {
  const api = `${CUENTAS}/identitytoolkit.googleapis.com/v1`;
  const { localId } = await pedir(`${api}/accounts:signUp?key=inventada`, "POST", { email: correo, password: CLAVE });
  await pedir(`${api}/projects/${PROYECTO}/accounts:update`, "POST", { localId, emailVerified: true });
  await poner(`usuarios/${localId}`, perfil);
  await poner(`nombresUsuario/${perfil.usuario}`, { uid: localId });
  return localId;
}

module.exports = async function sembrar(ahora) {
  const { DIA, operacionesDeEjemplo } = await import("../public/js/datos.js");
  await pedir(`${CUENTAS}/emulator/v1/projects/${PROYECTO}/accounts`, "DELETE");
  await pedir(`${BASE}/emulator/v1/projects/${PROYECTO}/databases/(default)/documents`, "DELETE");

  const alex = await persona("alex@ejemplo.test", { nombre: "Álex", apellidos: "Martín", usuario: "alex", avatar: "zorro", avatarColor: "naranja", avatarFondo: "cielo" });
  const lucia = await persona("lucia@ejemplo.test", { nombre: "Lucía", apellidos: "Ramos", usuario: "lucia_btc", avatar: "buho", avatarColor: "violeta", avatarFondo: "sol" });
  await poner(`usuarios/${alex}/privado/perfil`, { moneda: "EUR", experiencia: "intermedio", objetivo: "ahorro" });

  let n = 0;
  for (const op of operacionesDeEjemplo(ahora)) {
    op.unidades = Number(op.unidades.toFixed(8)); // como las daría cualquier exchange
    await poner(`usuarios/${alex}/operaciones/operacionDeEjemplo${String(++n).padStart(2, "0")}`, {
      nombreCriptomoneda: EN_LA_APP[op.id], importeEuros: real(op.importe), precioUnidad: real(op.importe / op.unidades), fecha: op.t, esVenta: false,
      totalUnidades: real(op.unidades), esSaldoInicial: false, precioMedioConocido: true, comisionEuros: real(0), nota: "", revision: 1, creada: op.t, version: 2
    });
    if (op.earn) await poner(`usuarios/${alex}/staking/stakingDeEjemplo`, {
      tipo: "NORMAL", cripto: EN_LA_APP[op.id], cantidad: real(op.unidades), plataforma: "Ledger", fechaInicio: op.t + DIA, salidaCartera: real(op.unidades), devueltoACartera: false
    });
  }

  const alerta = (id, datos) => poner(`usuarios/${alex}/alertas/${id}`, { estado: "ACTIVA", creada: ahora - 5 * DIA, ...datos });
  await alerta("alertaDeEjemplo1", { tipo: "PRECIO", direccion: "ARRIBA", umbral: "80000", umbralNum: real(80_000), unaVez: true, nombre: "Bitcoin", moneda: "bitcoin", cripto: "BITCOIN" });
  await alerta("alertaDeEjemplo2", { tipo: "VARIACION", direccion: "ABAJO", umbral: "2376", umbralNum: real(2376), unaVez: false, nombre: "Ethereum", moneda: "ethereum", cripto: "ETHEREUM", porcentaje: "10", precioReferencia: "2640" });

  const desde = new Date(ahora - 90 * DIA);
  await poner(`usuarios/${alex}/amigos/${lucia}`, { desde });
  await poner(`usuarios/${lucia}/amigos/${alex}`, { desde });
  await poner(`configAmigos/${alex}`, { nivel: "visible", mostrarRendimiento: true, mostrarWatchlist: true, avisarWatchlist: true, tesis: {}, watchlist: ["CHAINLINK"], novedades: [], privacidadVista: true });
  const tesis = "Lo compro cada mes y no lo miro";
  await poner(`estadisticas/${lucia}`, {
    nivel: "visible", composicion: [["BITCOIN", 55], ["ETHEREUM", 30], ["SOLANA", 15]].map(([cripto, porcentaje]) => ({ cripto, porcentaje })),
    estilo: "holder", mesesMedios: 14, rachaSemanas: 6, semanas: [true, false, true, true, true, true, true, true], diaHabitual: 1, inicioRacha: ahora - 42 * DIA,
    rendimiento: real(18.4), tesis: { BITCOIN: tesis }, watchlist: ["CHAINLINK", "SUI"], novedades: [{ tipo: "tesis", fecha: ahora - 2 * DIA, cripto: "BITCOIN", texto: tesis }]
  });
  return { correo: "alex@ejemplo.test", clave: CLAVE };
};
