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

sizes = re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))
width, height = map(int, sizes[-1])
def locate(key):
    tree=hierarchy()
    # Recover only from a known external launcher ANR; never dismiss an app ANR.
    if any(n.get("text") in ("Pixel Launcher isn't responding","Quickstep isn't responding","Quickstep isn’t responding") for n in tree.iter("node")):
        for n in tree.iter("node"):
            if n.get("resource-id")=="android:id/aerr_close":
                x1,y1,x2,y2=map(int,re.findall(r"-?\d+",n.get("bounds","")))
                adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
                print("Recovered from external Pixel Launcher ANR",flush=True)
                time.sleep(2)
                adb("shell","am","start","-W","-n","com.lauraapps.EmojiBatteryDIYWidgets/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
                tree=hierarchy()
                break
    for n in tree.iter("node"):
        if n.get("content-desc") != key:
            continue
        coords = re.findall(r"-?\d+", n.get("bounds", ""))
        if len(coords) != 4:
            continue
        x1,y1,x2,y2 = map(int,coords)
        x1,y1,x2,y2 = max(0,x1),max(0,y1),min(width,x2),min(height,y2)
        if x2-x1>10 and y2-y1>18:
            return n.get("text",""),(x1+x2)//2,(y1+y2)//2
    return None

def seek(key, direction="down", attempts=10):
    for _ in range(attempts):
        result=locate(key)
        if result:
            return result
        start,end=(int(height*.80),int(height*.30)) if direction=="down" else (int(height*.30),int(height*.80))
        adb("shell","input","swipe",str(width//2),str(start),str(width//2),str(end),"400")
        time.sleep(.7)
    raise AssertionError("Control not reachable: "+key)

def tap(key,direction="down"):
    _,x,y=seek(key,direction)
    adb("shell","input","tap",str(x),str(y))
    time.sleep(1)

def tap_label(label):
    for n in hierarchy().iter("node"):
        if n.get("text","").casefold()==label.casefold():
            x1,y1,x2,y2=map(int,re.findall(r"-?\d+",n.get("bounds","")))
            adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
            time.sleep(1)
            return
    raise AssertionError("Missing control: "+label)

def visible(label):
    return any(n.get("text","").casefold()==label.casefold() for n in hierarchy().iter("node"))

def snap(name):
    with open("qa-"+name+".png","wb") as file:
        subprocess.run(["adb","exec-out","screencap","-p"],stdout=file,check=True,timeout=30)


pkg="com.lauraapps.EmojiBatteryDIYWidgets"
for use in (1,2,3,4):
    adb("shell","am","force-stop",pkg)
    adb("shell","am","start","-W","-n",pkg+"/com.lauraapps.emojibattery.MainActivity","--ez","qa_skip_ads","true")
    time.sleep(15)
    snap("launch-"+str(use))
    print(adb("shell","run-as",pkg,"cat","shared_prefs/usage.xml"),flush=True)
    print([n.get("text") for n in hierarchy().iter("node") if n.get("text")],flush=True)
    assert visible("Not now")== (use==3), "Unexpected review prompt on launch "+str(use)
    if use==3:
        snap("third-launch")
        tap_label("Not now")
    assert locate("settings_menu")
print("PASS: review prompt appears once on third launch")
