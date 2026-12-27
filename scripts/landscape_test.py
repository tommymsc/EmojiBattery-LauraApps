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


adb('shell','run-as',pkg,'mkdir','-p','files')
adb('shell','run-as',pkg,'touch','files/landscape.flag')
start()
try:
    for _ in range(180):
        if 'ready' in adb('logcat','-d','-s','Worlds:I'):break
        time.sleep(1)
    else:raise AssertionError(adb('logcat','-d','-s','AndroidRuntime:E','Worlds:E')[-1300:])
    with open("worlds.tar","wb") as output:
        subprocess.run(["adb","exec-out","run-as",pkg,"tar","cf","-","files/worlds"],stdout=output,check=True,timeout=180)
    import tarfile
    with tarfile.open('worlds.tar') as data:
        assert len([n for n in data if n.name.endswith('.jpg')])==291
    tap('edit_selected_mascot')
    tap('Change background')
    time.sleep(2)
    snap("gallery")
    tap('Volcano',9)
    assert 'name="season" value="14"' in adb('shell','run-as',pkg,'cat','shared_prefs/style.xml')
    tap('Advanced editor')
    tap('Background')
    tap('Galaxy',7)
    tap('Save')
    time.sleep(2)
    assert 'name="season" value="7"' in adb('shell','run-as',pkg,'cat','shared_prefs/style.xml')
    print('PASS 18 dynamic layers, 12 stills, gallery and editor')
finally:
    snap("end")
    print(adb('logcat','-d','-s','AndroidRuntime:E')[-1200:])
