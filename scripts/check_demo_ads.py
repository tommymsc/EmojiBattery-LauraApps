"""Observe Google demo SDK callbacks without clicking creatives or simulating impressions."""
import subprocess, time
from pathlib import Path
import re, xml.etree.ElementTree as ET
pkg='com.lauraapps.EmojiBatteryDIYWidgets'
activity=pkg+'/com.lauraapps.emojibattery.MainActivity'
def adb(*args):
    return subprocess.check_output(['adb',*args],timeout=40,text=True)
def report():
    return adb('logcat','-d','-s','EmojiAds:D')
def wait_for(terms,seconds):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        if any(s in report() for s in terms):break
        time.sleep(1)
def shot(name):
    with Path('qa-demo-'+name+'.png').open('wb') as f:
        subprocess.run(['adb','exec-out','screencap','-p'],stdout=f,timeout=30,check=True)
def recover_launcher():
    # Only clear the emulator launcher ANR. Never dismiss app errors or touch ads.
    try:
        adb("shell","uiautomator","dump","/sdcard/window.xml")
        tree=ET.fromstring(adb("shell","cat","/sdcard/window.xml"))
    except (subprocess.SubprocessError,ET.ParseError):return
    if not any(n.get("text","").replace("’","'") in ("Pixel Launcher isn't responding","Quickstep isn't responding") for n in tree.iter("node")):return
    for n in tree.iter("node"):
        if n.get('resource-id')=='android:id/aerr_close':
            x,y,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
            adb('shell','input','tap',str((x+r)//2),str((y+b)//2))
            print('Recovered external emulator launcher',flush=True)
            time.sleep(2)
            break
time.sleep(12)
recover_launcher()
adb('logcat','-c')
observed=""
for attempt in range(3):
    recover_launcher()
    if attempt==0:adb('shell','am','force-stop',pkg)
    adb('shell','am','start','-W','-f','0x10008000','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',activity)
    wait_for(['app open impression','opening window closed'],16)
    time.sleep(2)
    shot('launch'+str(attempt))
    if 'app open shown' in report():
        time.sleep(6)
        adb('shell','input','keyevent','KEYCODE_BACK')
    wait_for(['banner impression','banner load failed','ads unavailable'],18)
    shot('gallery'+str(attempt))
    logs=report()
    if 'gallery visible' in logs:
        before, after=logs.split('gallery visible',1)
        assert 'opening window closed' in before and 'app open presenting' not in after, logs
        if 'app open presenting' in before:
            assert any(x in before for x in ('app open dismissed','app open show failed','app open show exception')), logs
    observed+=logs
    print(logs,flush=True)
    if 'app open impression' in logs:break
    if attempt<2:
        wait_for(['app open cached','app open unavailable'],12)
        print(report(),flush=True)
        adb('logcat','-c')
assert 'opening window started' in logs
assert 'FATAL EXCEPTION' not in adb('logcat','-d','-b','crash','-s','AndroidRuntime:E')
for event in ('app open impression','banner impression'):
    if event not in observed:print('::warning::No SDK callback for '+event)
