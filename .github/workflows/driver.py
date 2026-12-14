import subprocess, sys, time, re, xml.etree.ElementTree as ET
def sh(c): return subprocess.run(c, shell=True, capture_output=True, text=True).stdout
def nodes():
    for _ in range(3):
        sh("adb shell uiautomator dump /sdcard/d.xml >/dev/null 2>&1; adb pull /sdcard/d.xml /tmp/d.xml >/dev/null 2>&1")
        try:
            r = ET.parse('/tmp/d.xml').getroot(); break
        except Exception: time.sleep(1)
    out = []
    for n in r.iter('node'):
        b = list(map(int, re.findall(r'\d+', n.get('bounds'))))
        out.append(dict(text=n.get('text') or '', desc=n.get('content-desc') or '', cls=n.get('class'), click=n.get('clickable') == 'true', b=b))
    return out
def tap_xy(x, y): sh(f"adb shell input tap {x} {y}"); time.sleep(2)
def centro(n): return ((n['b'][0] + n['b'][2]) // 2, (n['b'][1] + n['b'][3]) // 2)
def tap(t, i=0, contiene=False, desc=False, espera=2):
    for _ in range(6):
        ns = [n for n in nodes() if (t in (n['desc'] if desc else n['text'])) if contiene] if False else None
        ns = [n for n in nodes() if ((t in (n['desc'] if desc else n['text'])) if contiene else ((n['desc'] if desc else n['text']) == t))]
        if len(ns) > i:
            x, y = centro(ns[i]); sh(f"adb shell input tap {x} {y}"); time.sleep(espera); return True
        time.sleep(2)
    print('NO ENCONTRADO', t); return False
def escribir(i, texto):
    ns = [n for n in nodes() if n['cls'] == 'android.widget.EditText']
    if len(ns) <= i: print('NO EDIT', i); return
    tap_xy(*centro(ns[i])); sh(f"adb shell input text '{texto}'"); time.sleep(1)
def shot(nombre):
    time.sleep(1.5); sh(f"adb exec-out screencap -p > shots/{nombre}.png")
def scroll(): sh("adb shell input swipe 540 1800 540 700 400"); time.sleep(2)
def atras(): sh("adb shell input keyevent 4"); time.sleep(2)
def avatar():
    ns = [n for n in nodes() if n['click'] and n['b'][0] > 800 and n['b'][1] < 500]
    if ns: tap_xy(*centro(ns[0]))
    else: print('NO AVATAR')


time.sleep(40)
def sin_anr():
    for n in nodes():
        if n['text'] == 'Wait': tap_xy(*centro(n)); return
sin_anr()
sh("adb shell am start -n com.josemanuel.monera/.MainActivity"); time.sleep(10); sin_anr()
tap('Correo electrónico', espera=1); sh("adb shell input text 'prueba@monera.test'"); time.sleep(1)
tap('Contraseña', espera=1); sh("adb shell input text 'Monera123'"); time.sleep(1)
sh("adb shell input keyevent 111"); time.sleep(1)
tap('Iniciar sesión', espera=14)
def reescribir(i, texto):
    ns = [n for n in nodes() if n['cls'] == 'android.widget.EditText']
    if len(ns) <= i: print('NO EDIT', i); return
    tap_xy(*centro(ns[i])); sh("adb shell input keyevent 123"); sh("adb shell input keyevent " + " ".join(["67"]*20)); sh(f"adb shell input text '{texto}'"); time.sleep(1)
sin_anr()
shot('a01_inicio')
tap('Alertas', contiene=True, desc=True, espera=4); shot('a02_permiso')
tap('Ahora no', espera=3); shot('a03_alertas')
scroll(); shot('a04_alertas_abajo')
tap('Nueva alerta', espera=4); shot('a05_nueva')
escribir(0, '60000'); atras(); shot('a06_precio')
tap('Subida o caída %', espera=3); tap('Caiga', espera=2); shot('a07_variacion')
tap('Mi precio medio', espera=3); shot('a08_medio_btc')
tap('Mi cartera', espera=3); escribir(0, '20000'); atras(); shot('a09_cartera')
tap('Staking', espera=3); escribir(0, '500'); atras(); shot('a10_staking')
tap('Crear alerta', espera=5); shot('a11_creada')
atras(); sin_anr()
tap('XRP', espera=5); shot('a12_detalle_xrp')
tap('Avisarme de este precio', espera=4); tap('Mi precio medio', espera=3); shot('a13_medio_xrp')
