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

pkg='com.lauraapps.EmojiBatteryDIYWidgets'
def start():
    adb("shell","am","force-stop",pkg)
    adb("shell","am","start","-W","-a","android.intent.action.VIEW","-n",pkg+"/com.lauraapps.emojibattery.MainActivity")
    time.sleep(5)
def snap(name):
    with open("qa-"+name+".png","wb") as file:
        subprocess.run(["adb","exec-out","screencap","-p"],stdout=file,check=True,timeout=30)
def back():
    adb("shell","input","keyevent","KEYCODE_BACK")
    time.sleep(1)
def tap(key,tries=4):
    for _ in range(tries):
        tree=hierarchy()
        for n in tree.iter('node'):
            if not any(key.lower() in n.get(k,'').lower() for k in ('text','content-desc')):continue
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            b=max(b,0);d=min(d,height)
            if d-b<24:continue
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.2)
            return
        adb("shell","input","swipe",str(width//2),str(int(.72*height)),str(width//2),str(int(.38*height)),"460")
        time.sleep(1)
    raise AssertionError(key+" missing "+str([n.get('text') for n in tree.iter('node') if n.get('text')]))
def owned():
    return "owned_0" in adb("shell","run-as",pkg,"sh","-c","'cat shared_prefs/packs.xml 2>/dev/null || true'")
def log():
    return adb("logcat","-d","-s","EmojiAds:D")
try:
    start()
    snap("home")
    tap("Premium collections")
    time.sleep(2)
    snap("packs")
    tap("Santa Kitty")
    snap("question")
    back()
    assert not owned()
    print("PASS cancel",flush=True)
    back()
    for i,key in enumerate(["Christmas","Halloween","Valentine","Classic"]):
        tap("Seasonal backgrounds")
        time.sleep(1)
        if i==0:snap("seasons")
        tap(key)
        time.sleep(1)
        prefs=adb("shell","run-as",pkg,"cat","shared_prefs/style.xml")
        assert 'name="season" value="'+str((i+1)%4)+'"' in prefs,prefs
        adb("shell","input","swipe",str(width//2),str(int(.27*height)),str(width//2),str(int(.85*height)),"360")
        time.sleep(1)
        tap("Preview screensaver")
        time.sleep(2)
        snap("preview"+str(i))
        back()
    print("PASS four backgrounds",flush=True)
    tap("Premium collections")
    tap("Santa Kitty")
    tap("Watch ad")
    for i in range(22):
        if "pack ad shown" in log():break
        time.sleep(1)
    snap("reward")
    assert 'pack ad shown' in log(),log()
    for i in range(70):
        if "pack reward earned" in log():break
        time.sleep(1)
    assert owned(),log()
    start()
    tap("Premium collections")
    time.sleep(2)
    snap("unlocked")
    assert any("Unlocked" in n.get('text','') for n in hierarchy().iter("node"))
    tap("Santa Kitty")
    snap("selected")
    assert "1490" in adb("shell","run-as",pkg,"cat","shared_prefs/style.xml")
    print("PASS reward, reopen and select")
finally:
    snap("last")
    print(log()[-1100:])
