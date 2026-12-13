import re
p='app/src/main/java/com/josemanuel/monera/MoneraApplication.kt'; s=open(p).read()
s=s.replace('class MoneraApplication : Application() {','''class MoneraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.google.firebase.auth.FirebaseAuth.getInstance().useEmulator("10.0.2.2", 9099)
        com.google.firebase.firestore.FirebaseFirestore.getInstance().useEmulator("10.0.2.2", 8080)
    }
''',1)
open(p,'w').write(s)
p='app/src/main/AndroidManifest.xml'; s=open(p).read()
s=s.replace('<application','<application android:usesCleartextTraffic="true"',1)
open(p,'w').write(s)
