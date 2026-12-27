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
def tap(key,tries=8,exact=False):
    for _ in range(tries):
        tree=hierarchy()
        for n in tree.iter('node'):
            if exact and n.get('text','')!=key:continue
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
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","status","3")
    adb("shell","dumpsys","battery","set","level","62")
    adb("shell","svc","wifi","disable")
    adb("shell","svc","data","disable")
    start()
    tap("Nombre y amistad")
    snap("friendship")
    field=next(n for n in hierarchy().iter("node") if n.get("class")=="android.widget.EditText")
    a,b,c,d=map(int,re.findall(r'-?\d+',field.get("bounds")))
    adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
    time.sleep(1)
    adb("shell","input","text","Luna")
    time.sleep(.6)
    if "mInputShown=true" in adb("shell","dumpsys","input_method"):back()
    tap("Guardar")
    check("Luna")
    tap("edit_selected_mascot")
    for _ in range(2):
        tap("Jugar",exact=True)
        tap("Saludar ·")
    snap("friend-editor")
    data=read("pet_friendship")
    assert 'name="original_0_days" value="1"' in data,data
    assert "Luna" in data,data
    tap("back_to_gallery")
    check("Luna")
    snap("friend-home")
    tap("Premios diarios")
    snap("day1")
    tap("Reclamar gratis")
    check("Próximo premio mañana")
    snap("claim")
    tap("Halo opcional")
    check("Completa un anuncio")
    snap("optional")
    back()
    assert 'name="count" value="1"' in read('daily_rewards')
    assert 'name="halos" value="0"' in read('daily_rewards')
    back()
    start()
    check("Luna")
    tap("Nombre y amistad")
    check("Hoy ganaste")
    snap("friend-restart")
    back()
    print("PASS custom name, two interactions, one heart and restart",flush=True)
    tap("Premios diarios")
    check("Próximo premio mañana")
    assert 'name="count" value="1"' in read("daily_rewards")
    adb("shell","am","force-stop",pkg)
    # Simulate six previous claims and a day-one halo in private emulator storage.
    seed("daily_rewards",'<map><int name="count" value="6"/><long name="last" value="19000"/><int name="halos" value="1"/></map>')
    start()
    if any("ahora no" in n.get("text","").lower() for n in hierarchy().iter("node")):
        tap("Ahora no")
    tap("Premios diarios")
    tap("Reclamar gratis")
    assert 'name="count" value="7"' in read("daily_rewards")
    check("Completaste")
    snap("complete")
    def use(label):
        for _ in range(5):
            tree=hierarchy()
            for row in tree.iter('node'):
                names=[n.get('text','') for n in row.iter('node')]
                if label not in names or names.count("Usar")!=1:continue
                n=next(n for n in row.iter('node') if n.get('text')=="Usar")
                a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
                if d-b<25:continue
                adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
                time.sleep(2)
                return
            adb("shell","input","swipe","500","1590","500","1030","350")
            time.sleep(1)
        raise AssertionError(label)
    for title,shot in [("Sol · León legendario","lion"),("Montañas de luna","mountains"),("Marco prisma","prism"),("Luna · Conejita lunar","bunny"),("Destellos en órbita","stars"),("Baile alegre","dance")]:
        use(title)
        check("BATERÍA REAL")
        snap(shot)
        back()
        top()
        tap("Premios diarios")
    assert 'name="theme" value="2004"' in read("style"),read("style")
    assert 'name="season" value="15"' in read("style")
    assert 'name="albumFrame" value="17"' in read("style")
    assert 'name="fireflies" value="true"' in read("style")
    assert 'name="happyDance" value="true"' in read("style")
    tap("Brillo menta")
    tap("Usar halo")
    time.sleep(1)
    assert 'name="halo" value="1"' in read('style')
    snap("halo")
    print("PASS daily calendar, offline claim, restart, optional cancellation, day seven and awards")
finally:
    snap("last")
    adb("shell","svc","wifi","enable")
    adb("shell","svc","data","enable")
    adb("shell","dumpsys","battery","reset")
    print(adb('logcat','-d','-s','AndroidRuntime:E')[-1300:])
