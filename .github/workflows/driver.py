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
def recorrido(p):
    shot(p+'01_inicio')
    tap('Earn', espera=4); shot(p+'02_earn')
    scroll(); shot(p+'03_earn_abajo')
    tap('lium · SN51', espera=3); shot(p+'04_detalle_lium'); atras()
    tap('Solana', espera=3); shot(p+'05_detalle_sol')
    tap('Marcar como retirado', espera=3); shot(p+'06_hoja_retirada'); atras(); atras()
    tap('Nuevo staking', espera=4); shot(p+'07_nuevo_normal')
    tap('Subnet de Bittensor', espera=3); escribir(0, '27.3624'); sh("adb shell input keyevent 111"); time.sleep(2); shot(p+'08_nuevo_subnet')
    tap('Cambiar subnet', desc=True, espera=4); shot(p+'09_hoja_subnets'); atras()
    scroll(); tap('Pídela aquí', contiene=True, espera=3)
    if p == 'a_':
        escribir(1, 'Prueba'); sh("adb shell input keyevent 111"); time.sleep(1); tap('Enviar mensaje', espera=6)
    shot(p+'10_contacto'); atras(); atras()
    if p == 'a_':
        tap('Nuevo staking', espera=4); escribir(0, '0.3'); sh("adb shell input keyevent 111"); time.sleep(1); shot(p+'11_normal_relleno')
        tap('Guardar staking', espera=4); shot(p+'12_guardado')
    atras()
for _ in range(3):
    if [n for n in nodes() if n['text'] == 'Cartera']: break
    atras()
recorrido('a_')
avatar(); time.sleep(3); tap('Ajustes', espera=3); tap('Modo oscuro', espera=3); atras(); atras()
recorrido('b_')
