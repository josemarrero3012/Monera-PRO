const admin = require('firebase-admin');
admin.initializeApp({ projectId: 'monera-pro-ac77c' });
const db = admin.firestore();
const ahora = Date.now(), H = 3600e3, D = 24 * H;
const ts = (ms) => admin.firestore.Timestamp.fromMillis(ms);
async function perfil(uid, nombre, apellidos, usuario, avatar) {
  await db.doc(`usuarios/${uid}`).set({ nombre, apellidos, usuario, avatar, moneda: null, experiencia: 'intermedio', objetivo: 'ahorro' });
  await db.doc(`nombresUsuario/${usuario}`).set({ uid });
}
async function amistad(a, b, desde) {
  await db.doc(`usuarios/${a}/amigos/${b}`).set({ desde: ts(desde) });
  await db.doc(`usuarios/${b}/amigos/${a}`).set({ desde: ts(desde) });
}
(async () => {
  await admin.auth().createUser({ uid: 'yo', email: 'prueba@monera.test', password: 'Monera123' });
  await perfil('yo', 'José Manuel', 'Marrero', 'jose', 'pulso');
  await perfil('laura', 'Laura', 'Martín', 'laura', 'cohete');
  await perfil('dani', 'Dani', 'Ruiz', 'dani', 'diamante');
  await perfil('carmen', 'Carmen', 'Sanz', 'carmen', null);
  await perfil('marcos', 'Marcos', 'Díaz', 'marcos', 'rayo');
  await perfil('lucia', 'Lucía', 'Gómez', 'lucia', 'luna');
  await amistad('yo', 'laura', Date.parse('2026-03-10'));
  await amistad('yo', 'dani', Date.parse('2026-06-02'));
  await amistad('yo', 'carmen', Date.parse('2026-01-15'));
  await db.doc('solicitudes/marcos_yo').set({ de: 'marcos', para: 'yo', creada: ts(ahora - 3 * H) });
  const semanas = Array.from({ length: 16 }, (_, i) => i >= 4);
  await db.doc('estadisticas/laura').set({
    nivel: 'visible',
    composicion: [{ cripto: 'BITCOIN', porcentaje: 55 }, { cripto: 'ETHEREUM', porcentaje: 25 }, { cripto: 'SOLANA', porcentaje: 12 }, { cripto: 'CHAINLINK', porcentaje: 8 }],
    estilo: 'holder', mesesMedios: 14, rachaSemanas: 12, semanas, diaHabitual: 2, inicioRacha: Date.parse('2026-09-21'),
    rendimiento: 18.4,
    tesis: { BITCOIN: 'Es mi hucha a 10 años. No la toco.', ETHEREUM: 'Casi todas las apps nuevas se construyen encima.', SOLANA: 'Tengo SOL porque las comisiones bajas atraerán pagos del día a día.' },
    watchlist: ['CHAINLINK', 'POLKADOT', 'AVALANCHE'],
    novedades: [
      { tipo: 'racha', fecha: ahora - 4 * D, semanas: 12 },
      { tipo: 'watchlist', fecha: ahora - 2 * H, cripto: 'CHAINLINK' }
    ]
  });
  await db.doc('estadisticas/dani').set({
    nivel: 'visible',
    composicion: [{ cripto: 'ETHEREUM', porcentaje: 60 }, { cripto: 'BITCOIN', porcentaje: 30 }, { cripto: 'CARDANO', porcentaje: 10 }],
    estilo: 'activo', mesesMedios: 3, rachaSemanas: 0, semanas: semanas.map((_, i) => i % 3 === 0),
    tesis: { ETHEREUM: 'Tengo ETH porque casi todo lo nuevo se construye encima.' },
    watchlist: ['CHAINLINK', 'SUI'],
    novedades: [{ tipo: 'tesis', fecha: ahora - 26 * H, cripto: 'ETHEREUM', texto: 'Tengo ETH porque casi todo lo nuevo se construye encima.' }]
  });
  await db.doc('estadisticas/carmen').set({ nivel: 'privado' });
  console.log('seed ok');
  process.exit(0);
})().catch((e) => { console.error(e); process.exit(1); });
