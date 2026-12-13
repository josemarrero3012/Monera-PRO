set -x
mkdir -p shots
adb reverse tcp:8080 tcp:8080 || true
adb install -r app/build/outputs/apk/debug/app-debug.apk
python3 .github/workflows/driver.py
adb logcat -d | grep -iE "monera|firestore|FirebaseAI|AndroidRuntime|PruebaEarn" | grep -iE "error|exception|denied|fatal|PruebaEarn" | tail -40
for f in shots/*.png; do n=$(basename $f .png); python3 -c "from PIL import Image; im=Image.open('$f').convert('RGB'); im.thumbnail((432,2000)); im.save('/tmp/$n.jpg', quality=72)"; echo "IMGSTART $n"; base64 -w0 /tmp/$n.jpg; echo; done
