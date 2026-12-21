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
    adb("shell","cmd","dreams","start-dreaming")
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
    adb("shell","cmd","dreams","stop-dreaming")
    adb("shell","dumpsys","battery","reset")
