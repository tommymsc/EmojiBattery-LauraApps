"""Observe Google demo SDK callbacks without clicking creatives or simulating impressions."""
import subprocess, time
from pathlib import Path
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
adb('logcat','-c')
for attempt in range(2):
    if attempt==0:adb('shell','am','force-stop',pkg)
    adb('shell','am','start','-W','-f','0x10008000','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',activity)
    wait_for(['app open impression','opening window closed'],12)
    time.sleep(2)
    shot('launch'+str(attempt))
    if 'app open shown' in report():
        time.sleep(6)
        adb('shell','input','keyevent','KEYCODE_BACK')
    wait_for(['banner impression','banner load failed','ads unavailable'],18)
    shot('gallery'+str(attempt))
    logs=report()
    print(logs,flush=True)
    if 'app open impression' in logs:break
    if attempt==0:
        wait_for(['app open cached','app open unavailable'],12)
        print(report(),flush=True)
        adb('logcat','-c')
assert 'opening window started' in logs
assert 'FATAL EXCEPTION' not in adb('logcat','-d','-b','crash','-s','AndroidRuntime:E')
for event in ('app open impression','banner impression'):
    if event not in logs:print('::warning::No SDK callback for '+event)
