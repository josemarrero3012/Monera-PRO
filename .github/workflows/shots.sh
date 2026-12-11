mkdir -p shots
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell input keyevent 3; sleep 3
adb shell input swipe 540 2000 540 500 300; sleep 3
adb exec-out screencap -p > shots/drawer.png
adb shell am start -n com.josemanuel.monera/.MainActivity; sleep 6
adb shell input keyevent 187; sleep 3
adb exec-out screencap -p > shots/recents.png
for f in shots/*.png; do n=$(basename $f .png); python3 -c "from PIL import Image; im=Image.open('$f').convert('RGB'); im.thumbnail((540,2000)); im.save('/tmp/$n.jpg', quality=80)"; echo "IMGSTART $n"; base64 -w0 /tmp/$n.jpg; echo; done
