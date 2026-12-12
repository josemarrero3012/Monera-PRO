const admin = require('firebase-admin');
admin.initializeApp({ projectId: 'monera-pro-ac77c' });
const db = admin.firestore();
const ts = (ms) => admin.firestore.Timestamp.fromMillis(ms);
async function perfil(uid, nombre, apellidos, usuario, avatar, avatarColor, avatarFondo) {
  const d = { nombre, apellidos, usuario, avatar, moneda: null, experiencia: 'intermedio', objetivo: 'ahorro' };
  if (avatarColor) { d.avatarColor = avatarColor; d.avatarFondo = avatarFondo; }
  await db.doc(`usuarios/${uid}`).set(d);
  await db.doc(`nombresUsuario/${usuario}`).set({ uid });
}
async function amistad(a, b, desde) {
  await db.doc(`usuarios/${a}/amigos/${b}`).set({ desde: ts(desde) });
  await db.doc(`usuarios/${b}/amigos/${a}`).set({ desde: ts(desde) });
}
(async () => {
  await admin.auth().createUser({ uid: 'yo', email: 'prueba@monera.test', password: 'Monera123' });
  await perfil('yo', 'José Manuel', 'Marrero', 'jose', 'cohete');            // id antiguo con versión nueva
  await perfil('laura', 'Laura', 'Martín', 'laura', 'perro', 'azul', 'cielo');
  await perfil('dani', 'Dani', 'Ruiz', 'dani', 'pulso');                     // id antiguo sin versión nueva
  await perfil('carmen', 'Carmen', 'Sanz', 'carmen', null);                  // iniciales
  await perfil('ana', 'Ana', 'Pérez', 'anap', 'buho', 'violeta', 'niebla');
  await perfil('sergio', 'Sergio', 'Gil', 'sergio', 'toro', 'rojo', 'grafito');
  for (const [u, d] of [['laura', '2026-03-10'], ['dani', '2026-06-02'], ['carmen', '2026-01-15'], ['ana', '2026-02-01'], ['sergio', '2026-05-05']])
    await amistad('yo', u, Date.parse(d));
  for (const u of ['laura', 'dani', 'carmen', 'ana', 'sergio']) await db.doc(`estadisticas/${u}`).set({ nivel: 'privado' });
  console.log('seed ok'); process.exit(0);
})().catch((e) => { console.error(e); process.exit(1); });
