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
        if any(n.get("text","").replace("’","'") in ("Quickstep isn't responding","Pixel Launcher isn't responding") for n in tree.iter("node")):
            close=next(n for n in tree.iter("node") if n.get("resource-id")=="android:id/aerr_close")
            a,b,c,d=map(int,re.findall(r'-?\d+',close.get('bounds')))
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(2)
            continue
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
from pathlib import Path
import json
stats={}
def install(path):
    print(adb("install","-r",path))
def config(scene):
    adb("shell","am","force-stop",pkg)
    seed("style",'<map><int name="theme" value="0"/><int name="season" value="'+str(scene)+'"/></map>')
def sample(version,scene):
    config(scene)
    start()
    tap("Preview screensaver")
    time.sleep(3)
    name=str(version)+"-"+str(scene)
    snap(name)
    adb("shell","dumpsys","gfxinfo",pkg,"reset")
    time.sleep(10)
    def frames(key):
        report=adb("shell","dumpsys","gfxinfo",pkg)
        Path(key+".txt").write_text(report)
        return int(re.search(r"Total frames rendered:\s*(\d+)",report).group(1))
    stats[name]=frames(name)
    adb("shell","input","keyevent","KEYCODE_HOME")
    time.sleep(3)
    adb("shell","dumpsys","gfxinfo",pkg,"reset")
    time.sleep(5)
    stats[name+"-hidden"]=frames(name+"-hidden")
    print(stats,flush=True)
    assert stats[name]>1
    if version==43:
        assert stats[name+"-hidden"]<5
        adb("shell","am","send-trim-memory",pkg,"BACKGROUND")
        adb("shell","am","start","-W","-a","android.intent.action.MAIN","-f","0x10200000","-n",pkg+"/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
        time.sleep(4)
        adb("shell","dumpsys","gfxinfo",pkg,"reset")
        time.sleep(3)
        stats[name+"-resumed"]=frames(name+"-resumed")
        assert stats[name+"-resumed"]>1,stats
        print("PASS trim and resume",stats,flush=True)
    adb("shell","am","force-stop",pkg)
try:
    adb("shell","settings","put","system","screen_brightness_mode","0")
    adb("shell","settings","put","system","screen_brightness","128")
    adb("shell","settings","put","global","animator_duration_scale","1")
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","status","3")
    adb("shell","dumpsys","battery","set","level","62")
    install("baseline.apk")
    adb("shell","run-as",pkg,"mkdir","-p","shared_prefs")
    seed("welcome",'<map><boolean name="done" value="true"/></map>')
    for scene in [0,1]:sample(42,scene)
    seed("language",'<map><string name="tag">es</string></map>')
    seed("packs",'<map><boolean name="owned_0" value="true"/></map>')
    seed("style",'<map><int name="theme" value="9"/><int name="season" value="1"/></map>')
    start()
    snap("pre")
    adb("shell","am","force-stop",pkg)
    install("app-debug.apk")
    start()
    snap("post")
    tap("edit_selected_mascot")
    for pref,entry in [("style",'name="theme" value="9"'),("style",'name="season" value="1"'),("language",'>es<'),("packs",'name="owned_0" value="true"')]:
        assert entry in read(pref),read(pref)
    print("PASS update 42 to 43 with matching debug certificate")
    adb("shell","am","force-stop",pkg)
    seed("language",'<map><string name="tag">en</string></map>')
    for scene in [0,1]:sample(43,scene)
    adb("shell","settings","put","system","font_scale","1.3")
    start()
    tap("edit_selected_mascot")
    tap("Share design")
    time.sleep(3)
    check("PNG")
    snap("large")
finally:
    Path("results.json").write_text(json.dumps(stats))
    snap("last")
    adb("shell","dumpsys","battery","reset")
    adb("shell","settings","put","system","font_scale","1")
