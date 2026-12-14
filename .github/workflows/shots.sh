set -x
mkdir -p shots
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings put global hide_error_dialogs 1
python3 .github/workflows/driver.py
adb logcat -d | grep -iE "monera|firestore|AndroidRuntime|Alertas|Dispositivos|FirebaseMessaging" | grep -iE "error|exception|denied|fatal|alerta|token" | tail -40
for f in shots/*.png; do n=$(basename $f .png); python3 -c "from PIL import Image; im=Image.open('$f').convert('RGB'); im.thumbnail((432,2000)); im.save('/tmp/$n.jpg', quality=72)"; echo "IMGSTART $n"; base64 -w0 /tmp/$n.jpg; echo; done
