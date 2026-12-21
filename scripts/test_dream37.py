import subprocess,time
def adb(*args):
    return subprocess.check_output(['adb',*args],text=True,timeout=40)
def snap(name):
    with open("qa-"+name+".png","wb") as fp:
        subprocess.run(['adb','exec-out','screencap','-p'],stdout=fp,check=True,timeout=45)
time.sleep(20)
pkg="com.lauraapps.EmojiBatteryDIYWidgets"
component=pkg+"/com.lauraapps.emojibattery.BatteryDreamService"
adb("shell","settings","put","secure","screensaver_enabled","1")
adb("shell","settings","put","secure","screensaver_components",component)
adb("shell","settings","put","secure","screensaver_activate_on_sleep","1")
adb("shell","dumpsys","battery","set","ac","1")
adb("shell","dumpsys","battery","set","level","6")
adb("shell","dumpsys","battery","set","status","3")
try:
    adb("shell","am","start","-a","android.settings.DREAM_SETTINGS")
    time.sleep(5)
    snap("settings")
    import xml.etree.ElementTree as ET,re
    adb("shell","uiautomator","dump","/sdcard/dream.xml")
    tree=ET.fromstring(adb("shell","cat","/sdcard/dream.xml"))
    printed=[]
    for n in tree.iter("node"):
        label=n.get("text","") or n.get("content-desc","")
        if label:printed.append(label)
        if label.lower() in ["start now","preview","preview screen saver","start screen saver"]:
            x,y,r,b=map(int,re.findall(r"\d+",n.get("bounds")))
            adb("shell","input","tap",str((x+r)//2),str((y+b)//2))
            break
    print(printed,flush=True)
    time.sleep(4)
    if "BatteryDreamService" not in adb("shell","dumpsys","window","windows"):
        adb("shell","input","keyevent","KEYCODE_HOME")
        adb("shell","settings","put","global","stay_on_while_plugged_in","0")
        adb("shell","settings","put","system","screen_off_timeout","15000")
        time.sleep(20)
    time.sleep(7)
    print(adb("shell","dumpsys","dreams")[:2500])
    snap("dream6")
    adb("shell","dumpsys","battery","set","level","91")
    adb("shell","dumpsys","battery","set","status","2")
    time.sleep(4)
    snap("dream91")
    assert "BatteryDreamService" in adb("shell","dumpsys","window","windows")
    assert "app open request" not in adb("logcat","-d","-s","EmojiAds:D")
finally:
    adb("shell","input","keyevent","KEYCODE_WAKEUP")
    adb("shell","dumpsys","battery","reset")
