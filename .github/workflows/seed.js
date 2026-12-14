const admin = require('firebase-admin');
admin.initializeApp({ projectId: 'monera-pro-ac77c' });
const db = admin.firestore();
const dia = 86400000, ahora = Date.now();
(async () => {
  await admin.auth().createUser({ uid: 'yo', email: 'prueba@monera.test', password: 'Monera123' });
  await db.doc('usuarios/yo').set({ nombre: 'José Manuel', apellidos: 'Marrero', usuario: 'jose', avatar: 'pulso', moneda: null, experiencia: 'intermedio', objetivo: 'ahorro' });
  await db.doc('nombresUsuario/jose').set({ uid: 'yo' });
  const ops = [
    ['SOLANA', 1200, 120, 10, 30], ['BITTENSOR', 700, 350, 2, 90], ['XRP', 500, 0.5, 1000, 20],
    ['HEDERA', 200, 0.12, 1749.27, 40], ['ETHEREUM', 1000, 2000, 0.5, 200]
  ];
  let id = 1000;
  for (const [c, imp, p, u, d] of ops) {
    await db.doc(`usuarios/yo/operaciones/${id++}`).set({ nombreCriptomoneda: c, importeEuros: imp, precioUnidad: p, totalUnidades: u, fecha: ahora - d * dia, esVenta: false, esSaldoInicial: false, precioMedioConocido: true });
  }
  const st = db.collection('usuarios/yo/staking');
  await st.doc('sol').set({ tipo: 'NORMAL', cripto: 'SOLANA', cantidad: 9.421861, plataforma: 'Phantom', fechaInicio: ahora - 285 * dia, salidaCartera: 9.421861, devueltoACartera: false });
  await st.doc('lium').set({ tipo: 'SUBNET', netuid: 51, nombreSubnet: 'lium', idCoinGecko: 'celium', cantidad: 27.3624, fechaInicio: ahora - 3 * dia, salidaCartera: 1.15, taoAportados: 1.15, devueltoACartera: false });
  await st.doc('hbar').set({ tipo: 'NORMAL', cripto: 'HEDERA', cantidad: 1749.27, plataforma: 'HashPack', fechaInicio: ahora - 5 * dia, salidaCartera: 0, devueltoACartera: false });
  await st.doc('eth').set({ tipo: 'NORMAL', cripto: 'ETHEREUM', cantidad: 0.52, plataforma: 'Lido', fechaInicio: ahora - 150 * dia, salidaCartera: 0.5, fechaRetiro: ahora - 41 * dia, cantidadRecibida: 0.52, devueltoACartera: true });
  const al = db.collection('usuarios/yo/alertas');
  await al.doc('a1').set({ tipo: 'PRECIO', direccion: 'ARRIBA', umbral: '60000', umbralNum: 60000, estado: 'ACTIVA', unaVez: true, nombre: 'Bitcoin', moneda: 'bitcoin', cripto: 'BITCOIN', creada: ahora - 2 * dia });
  await al.doc('a2').set({ tipo: 'STAKING', direccion: 'ARRIBA', umbral: '18.27', umbralNum: 18.27, estado: 'ACTIVA', unaVez: true, nombre: 'lium SN51', moneda: 'celium', objetivo: '500', stakingId: 'lium', netuid: 51, creada: ahora - 3 * dia });
  await al.doc('a3').set({ tipo: 'CARTERA', direccion: 'ARRIBA', umbral: '20000', umbralNum: 20000, estado: 'PAUSADA', unaVez: true, nombre: 'Tu cartera', objetivo: '20000', posiciones: { bitcoin: '0.01' }, creada: ahora - 4 * dia });
  await al.doc('a4').set({ tipo: 'VARIACION', direccion: 'ABAJO', umbral: '1299.6', umbralNum: 1299.6, estado: 'DISPARADA', unaVez: false, nombre: 'Ethereum', moneda: 'ethereum', cripto: 'ETHEREUM', porcentaje: '5', precioReferencia: '1368', creada: ahora - 5 * dia, ultimoAviso: admin.firestore.Timestamp.fromMillis(ahora - dia) });
  await db.collection('contacto').add({ uid: 'yo', tipo: 'STAKING', plataforma: 'Staking de ADA en Yoroi', texto: 'Tengo ADA delegado en Yoroi, ¿se puede añadir?', fecha: ahora - 11 * dia, respuesta: 'Ya está: elige Cardano en Staking normal.' });
  console.log('seed ok'); process.exit(0);
})().catch((e) => { console.error(e); process.exit(1); });
