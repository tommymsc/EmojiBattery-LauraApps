"""Verify the floating pet under direct interaction and pass-through mode."""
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
        if any(n.get("text","").replace("’","'") in ("Quickstep isn't responding","Pixel Launcher isn't responding") for n in tree.iter("node")):
            close=next(n for n in tree.iter("node") if n.get("resource-id")=="android:id/aerr_close")
            a,b,c,d=map(int,re.findall(r'-?\d+',close.get('bounds')))
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(2)
            continue
        for n in tree.iter('node'):
            if not any(key.lower() in n.get(k,'').lower() for k in ('text','content-desc')):continue
            a,b,c,d=map(int,re.findall(r'-?\d+',n.get('bounds')))
            b=max(b,0)
            if d-b<24:continue
            adb("shell","input","tap",str((a+c)//2),str((b+d)//2))
            time.sleep(1.2)
            return
        adb("shell","input","swipe",str(width//2),str(int(.72*height)),str(width//2),str(int(.38*height)),"460")
        time.sleep(1)
    raise AssertionError(key+" missing "+str([n.get('text') for n in tree.iter('node') if n.get('text')]))

def present():
    return "EmojiBatteryMini" in adb("shell","dumpsys","window","windows")
def log():
    return re.sub(r"MiniPet *:", "MiniPet:", adb("logcat","-d","-s","MiniPet:D"))
def center():
    return re.findall(r"center (\d+),(\d+)",log())[-1]
timeout=adb("shell","settings","get","system","screen_off_timeout").strip()
try:
    adb("shell","settings","put","system","screen_off_timeout","180000")
    adb("shell","dumpsys","battery","unplug")
    adb("shell","dumpsys","battery","set","level","55")
    start()
    snap("shortcuts")
    tap("Mini pet")
    snap("permission")
    assert not present()
    back()
    adb("shell","appops","set",pkg,"SYSTEM_ALERT_WINDOW","allow")
    tap("Mini pet")
    snap("setup")
    # Pick a non-default point so a reset to the top corner cannot pass.
    tap("Tap a spot")
    snap("placed")
    tap("Turn on mini pet")
    time.sleep(2)
    adb("shell","input","keyevent","KEYCODE_HOME")
    time.sleep(2)
    snap("home")
    cx,cy=center()
    adb("shell","input","tap",cx,cy)
    time.sleep(.6)
    assert "MiniPet: tap" in log(),log()
    snap("love")
    adb("shell","input","swipe",cx,cy,str(width//4),str(height//3),"620")
    time.sleep(1)
    saved=re.findall(r"dragged (\d+,\d+)",log())[-1]
    assert saved!=re.findall(r"shown (\d+,\d+)",log())[0],log()
    adb("shell","dumpsys","battery","set","ac","1")
    adb("shell","dumpsys","battery","set","status","2")
    time.sleep(2)
    assert "MiniPet: plugged" in log(),log()
    adb("shell","dumpsys","battery","set","level","100")
    time.sleep(2)
    assert "MiniPet: full" in log(),log()
    print("PASS tap, drag, charger and full battery",flush=True)
    assert present()
    adb("shell","am","start","-W","-a","android.settings.SETTINGS")
    time.sleep(2)
    assert present()
    snap("other")
    adb("shell","input","keyevent","KEYCODE_HOME")
    time.sleep(2)
    adb("shell","input","keyevent","KEYCODE_SLEEP")
    time.sleep(2)
    assert not present()
    adb("shell","input","keyevent","KEYCODE_WAKEUP")
    time.sleep(1)
    adb("shell","wm","dismiss-keyguard")
    for _ in range(10):
        time.sleep(1)
        if present():break
    print(adb("shell","dumpsys","activity","services",pkg)[-1600:])
    snap("unlock")
    assert present()
    def positions():
        return re.findall(r"shown (\d+,\d+)",adb("logcat","-d","-s","MiniPet:D"))
    points=positions()
    assert points and int(points[0].split(",")[1])>0,points
    assert len(points)>=2 and points[-1]==saved,points
    for _ in range(55):
        if "MiniPet: sleep" in log():break
        time.sleep(1)
    assert "MiniPet: sleep" in log(),log()
    snap("asleep")
    cx,cy=center()
    adb("shell","input","tap",cx,cy)
    time.sleep(1)
    assert "MiniPet: awake" in log(),log()
    adb("shell","input","swipe",cx,cy,cx,cy,"1100")
    time.sleep(1)
    assert "interactive=false" in log(),log()
    assert present()
    print("PASS idle sleep, wake and touch-through",flush=True)
    adb("shell","am","start","-W","-a","android.intent.action.MAIN","-n",pkg+"/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
    time.sleep(8)
    if not any(n.get("text")=="Turn off mini pet" for n in hierarchy().iter("node")):tap("Mini pet")
    tap("Turn off mini pet")
    time.sleep(2)
    assert not present()
    print("PASS mini, permission, Home, Settings, sleep, restored position and stop",points)
finally:
    adb("shell","dumpsys","battery","reset")
    adb("shell","settings","put","system","screen_off_timeout",timeout)
    snap("last")
    print(adb("logcat","-d","-s","MiniPet:D","AndroidRuntime:E")[-2300:])