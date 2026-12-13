import subprocess, time, re, base64, io, sys
from PIL import Image
def sh(c): return subprocess.run(c, shell=True, capture_output=True, text=True).stdout
def adb(c): return sh('adb shell '+c)
def dump0():
    adb('uiautomator dump /sdcard/v.xml >/dev/null'); return sh('adb shell cat /sdcard/v.xml')
def dump():
    x=dump0()
    if "isn't responding" in x or 'no responde' in x:
        m=re.search(r'text="Wait"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
        if m:
            a=list(map(int,m.groups())); adb(f'input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}'); time.sleep(2); x=dump0()
    return x
def nodos(x):
    for m in re.finditer(r'<node [^>]*>', x):
        n=m.group(0)
        t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
        b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1))))
        yield t,d,b
def toca(txt, campo='t', exacto=False, ultimo=False, intentos=4):
    for _ in range(intentos):
        hits=[b for t,d,b in nodos(dump()) if ((t if campo=='t' else d)==txt if exacto else txt in (t if campo=='t' else d))]
        if hits:
            b=hits[-1] if ultimo else hits[0]
            adb(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); time.sleep(2); return True
        time.sleep(2)
    print('NO ENCONTRADO', txt); return False
def foto(nombre):
    sh('adb exec-out screencap -p > /tmp/s.png')
    im=Image.open('/tmp/s.png').convert('RGB'); im=im.resize((im.width//2,im.height//2))
    buf=io.BytesIO(); im.save(buf,'JPEG',quality=72)
    b=base64.b64encode(buf.getvalue()).decode()
    print(f'===FOTO {nombre} {len(b)}'); 
    for i in range(0,len(b),3000): print('B64:'+b[i:i+3000])
    print('===FIN', flush=True)
time.sleep(40); dump(); time.sleep(3); dump()
print(sh('adb install -r app/build/outputs/apk/debug/app-debug.apk 2>&1'))
adb('am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS'); dump()
adb('am start -n com.josemanuel.monera/.MainActivity'); time.sleep(12); dump()
toca('Correo electrónico'); adb('input text prueba@monera.test'); 
toca('Contraseña'); adb('input text Monera123'); adb('input keyevent 4'); time.sleep(1)
toca('Iniciar sesión', exacto=True, ultimo=True); time.sleep(14)
foto('inicio_melocoton')
x=dump(); cart=[b for t,d,b in nodos(x) if t=='Cartera']
w=int(re.search(r'(\d+)x(\d+)',sh('adb shell wm size')).group(1))
y=(cart[0][1]+cart[0][3])//2 if cart else 200
adb(f'input tap {w-110} {y}'); time.sleep(4)
toca('Ajustes', exacto=True); time.sleep(2)
foto('ajustes')
toca('Tema', exacto=True); time.sleep(3)
foto('selector_melocoton')
for _ in range(5): toca('Tema siguiente', campo='d'); time.sleep(1)
time.sleep(2); foto('selector_atardecer')
for _ in range(4): toca('Tema siguiente', campo='d'); time.sleep(1)
time.sleep(2); foto('selector_arrecife')
for _ in range(4): toca('Tema anterior', campo='d'); time.sleep(1)
toca('Usar «'); time.sleep(3)
foto('ajustes_atardecer')
adb('input keyevent 4'); time.sleep(2); adb('input keyevent 4'); time.sleep(4)
foto('inicio_atardecer')
toca('Earn', exacto=True); time.sleep(4)
foto('earn_atardecer')
adb('input keyevent 4'); time.sleep(2)
toca('Nueva operación', exacto=True); time.sleep(4)
foto('operacion_atardecer')
adb('input keyevent 4'); time.sleep(2)
adb(f'input tap {w-110} {y}'); time.sleep(4)
foto('perfil_atardecer')
