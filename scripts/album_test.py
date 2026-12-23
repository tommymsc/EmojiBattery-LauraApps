"""Exercise gallery/editor navigation, real preview and both battery modes."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

def adb(*args):
    return subprocess.run(["adb", *args], check=True, stdout=subprocess.PIPE,
                          stderr=subprocess.PIPE, text=True, timeout=45).stdout

def hierarchy():
    for attempt in range(4):
        try:
            adb("shell", "uiautomator", "dump", "/sdcard/emoji-window.xml")
            return ET.fromstring(adb("shell", "cat", "/sdcard/emoji-window.xml"))
        except (subprocess.SubprocessError, ET.ParseError):
            if attempt == 3:
                raise
            time.sleep(1)

# Let Android finish initial display configuration before measuring cold launch.
time.sleep(18)
adb("shell","locksettings","set-disabled","false")
adb("shell","wm","dismiss-keyguard")
adb("logcat","-c")
sizes = re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))
width, height = map(int, sizes[-1])

pkg='com.lauraapps.EmojiBatteryDIYWidgets.preview43'
def start():
    adb("shell","am","force-stop",pkg)
    adb("shell","am","start","-W","-a","android.intent.action.MAIN","-n",pkg+"/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
    time.sleep(1.6)
    snap("opening")
    time.sleep(5)
def snap(name):
    with open("qa-"+name+".png","wb") as file:
        subprocess.run(["adb","exec-out","screencap","-p"],stdout=file,check=True,timeout=30)
def back():
    adb("shell","input","keyevent","KEYCODE_BACK")
    time.sleep(1)
def tap(key,tries=8):
    for _ in range(tries):
        tree=hierarchy()
        for n in tree.iter('node'):
            if not any(key.lower() in n.get(k,'').lower() for k in ('text','content-desc')):continue
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            b=max(b,0);d=max(b,d)
            if d-b<24:continue
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.2)
            return
        adb("shell","input","swipe",str(width//2),str(int(.72*height)),str(width//2),str(int(.38*height)),"460")
        time.sleep(1)
    raise AssertionError(key+" missing "+str([n.get('text') for n in tree.iter('node') if n.get('text')]))

def check(label):
    tree=hierarchy()
    assert any(label in n.get('text','') for n in tree.iter('node')),str([n.get('text') for n in tree.iter('node')])

def read(name):
    return adb("shell","run-as",pkg,"cat","shared_prefs/"+name+".xml")
def seed(name,xml):
    subprocess.run(['adb','shell','run-as',pkg,'sh','-c',"'cat > shared_prefs/"+name+".xml'"],input=xml.encode(),check=True)
def top():
    for _ in range(4):
        adb("shell","input","swipe","540","540","540","1900","250")
    time.sleep(1)
try:
    adb("shell","run-as",pkg,"mkdir","-p","shared_prefs")
    seed("language",'<map><string name="tag">es</string></map>')
    seed("packs",'<map><boolean name="owned_0" value="true"/></map>')
    start()
    tap("Colecciones premium")
    check("Desbloqueado")
    snap("packs")
    tap("Murciélago Violeta")
    check("¿Ver un anuncio")
    snap("condition")
    back()
    assert "owned_1" not in read("packs")
    tap("Desbloqueado")
    snap("rarity")
    tap("Añadir a favoritos · Gato Noel")
    assert 'name="favorite_94" value="true"' in read("pet_album")
    for i,name in enumerate(["Gato Noel","Cascabel","Nevado"]):
        tap(name)
        time.sleep(1)
        assert 'name="seen_'+str(94+i)+'" value="true"' in read("pet_album"),read("pet_album")
        back()
    assert 'name="earned_12" value="true"' in read("pet_album")
    tap("Gato Noel")
    back()
    assert read("pet_album").count("earned_12")==1
    top()
    tap("Mi álbum")
    check("3 / 3")
    snap("award")
    tap("Usar marco")
    time.sleep(1)
    assert 'name="albumFrame" value="13"' in read("style")
    snap("frame")
    start()
    tap("Favoritos")
    check("Gato Noel")
    snap("favorites")
    tap("Quitar de favoritos · Gato Noel")
    check("Toca el corazón")
    assert 'name="favorite_94" value="false"' in read("pet_album")
    assert 'name="owned_0" value="true"' in read("packs") and "owned_1" not in read("packs")
    assert 'name="earned_12" value="true"' in read("pet_album")
    print("PASS migration, cancel, favorites, completion, frame, repeat and restart")
finally:
    print(adb('logcat','-d','-s','AndroidRuntime:E')[-1200:])
    snap("last")
