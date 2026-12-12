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

sh("adb shell am start -n com.josemanuel.monera/.MainActivity"); time.sleep(10)
tap('Correo electrónico', espera=1); sh("adb shell input text 'prueba@monera.test'"); time.sleep(1)
tap('Contraseña', espera=1); sh("adb shell input text 'Monera123'"); time.sleep(1)
sh("adb shell uiautomator dump /sdcard/d.xml; adb pull /sdcard/d.xml /tmp/d0.xml"); print(open('/tmp/d0.xml').read()[:3000]); sh("adb shell input keyevent 111"); time.sleep(1)
tap('Iniciar sesión', espera=10)
shot('00_inicio')
def reescribir(i, texto):
    ns = [n for n in nodes() if n['cls'] == 'android.widget.EditText']
    if len(ns) <= i: print('NO EDIT', i); return
    tap_xy(*centro(ns[i])); sh("adb shell input keyevent 123"); sh("adb shell input keyevent " + " ".join(["67"]*20)); sh(f"adb shell input text '{texto}'"); time.sleep(1)
def flujo(p, cripto=True):
    tap('Nueva operación', espera=4)
    if cripto:
        tap('Cambiar criptomoneda', desc=True, espera=3); shot(p+'01_hoja')
        escribir(0, 'xrp'); time.sleep(2); shot(p+'02_xrp_teclado')
        sh("adb shell input keyevent 111"); time.sleep(2); shot(p+'03_xrp')
        reescribir(0, 'shx'); sh("adb shell input keyevent 111"); time.sleep(2); shot(p+'04_shx')
        tap('Stronghold', espera=4); shot(p+'05_shx_elegida')
    if not cripto: tap('Cambiar criptomoneda', desc=True, espera=3); reescribir(0, 'shx'); sh('adb shell input keyevent 111'); time.sleep(1); tap('Stronghold', espera=3)
    reescribir(0, '50'); reescribir(1, '0.01'); sh("adb shell input keyevent 111"); time.sleep(1); shot(p+'06_form')
    ok = tap('Comprar SHX', espera=0)
    time.sleep(1.2); shot(p+'07_aviso')
flujo('a_', cripto=False)
time.sleep(6); avatar(); time.sleep(2); tap('Ajustes', espera=3); tap('Modo oscuro', espera=3); atras(); atras()
flujo('b_', cripto=False)
tap('Nueva operación', espera=4); sh("adb shell input keyevent 111"); time.sleep(1); shot('b_08_form_vacio')
