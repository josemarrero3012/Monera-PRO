const admin = require('firebase-admin');
admin.initializeApp({ projectId: 'monera-pro-ac77c' });
const db = admin.firestore();
(async () => {
  await admin.auth().createUser({ uid: 'yo', email: 'prueba@monera.test', password: 'Monera123' });
  await db.doc('usuarios/yo').set({ nombre: 'José Manuel', apellidos: 'Marrero', usuario: 'jose', avatar: 'pulso', moneda: null, experiencia: 'intermedio', objetivo: 'ahorro' });
  await db.doc('nombresUsuario/jose').set({ uid: 'yo' });
  console.log('seed ok'); process.exit(0);
})().catch((e) => { console.error(e); process.exit(1); });
