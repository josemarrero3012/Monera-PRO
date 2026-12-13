process.env.FIRESTORE_EMULATOR_HOST='127.0.0.1:8080';
process.env.FIREBASE_AUTH_EMULATOR_HOST='127.0.0.1:9099';
const admin=require('firebase-admin');
admin.initializeApp({projectId:'monera-pro-ac77c'});
(async()=>{
  await admin.auth().createUser({uid:'yo',email:'prueba@monera.test',password:'Monera123'});
  const db=admin.firestore();
  await db.doc('usuarios/yo').set({nombre:'José Manuel',apellidos:'Marrero',usuario:'jose',avatar:null,avatarColor:null,avatarFondo:null,moneda:'EUR',experiencia:null,objetivo:null});
  await db.doc('nombresUsuario/jose').set({uid:'yo'});
  const d=Date.now()-20*86400000;
  const ops=[['XRP',2180,2.18,1000],['ETHEREUM',1500,2884.6,0.52],['BITTENSOR',180,211.7,0.85]];
  let id=1;
  for(const [c,imp,pu,u] of ops){await db.doc('usuarios/yo/operaciones/'+(id++)).set({nombreCriptomoneda:c,importeEuros:imp,precioUnidad:pu,fecha:d,esVenta:false,totalUnidades:u,esSaldoInicial:false,precioMedioConocido:true});}
  await db.doc('usuarios/yo/staking/s1').set({tipo:'NORMAL',cripto:'SOLANA',cantidad:9.421861,plataforma:'Phantom',fechaInicio:d,salidaCartera:0,devueltoACartera:false});
  console.log('sembrado');
  process.exit(0);
})().catch(e=>{console.error(e);process.exit(1)});
