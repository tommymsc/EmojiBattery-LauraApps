package com.lauraapps.emojibattery;

import android.content.*;
import android.service.dreams.DreamService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Android controls when the screensaver starts and stops. No advertising in this service. */
public final class BatteryDreamService extends DreamService {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LaunchView scene;
    private boolean listening;
    private int slot=-1;
    private final BroadcastReceiver battery=new BroadcastReceiver(){
        @Override public void onReceive(Context c, Intent intent){if(!DayPlan.time(intent)||slot!=DayPlan.read(c).current())refresh();}
    };
    private final SharedPreferences.OnSharedPreferenceChangeListener style=(prefs,key)->refresh();
    private void refresh(){slot=DayPlan.read(this).current();if(scene!=null)scene.refresh(worker);}
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(AppLanguage.wrap(base));}
    @Override public void onAttachedToWindow(){
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setScreenBright(false);
        scene=new LaunchView(this);
        setContentView(scene);
        refresh();
    }
    @Override public void onDreamingStarted(){
        super.onDreamingStarted();
        if(!listening){
            androidx.core.content.ContextCompat.registerReceiver(this,battery,DayPlan.events(),
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
            getSharedPreferences("style",0).registerOnSharedPreferenceChangeListener(style);
            listening=true;
        }
        refresh();
    }
    private void stopUpdates(){
        if(listening){
            unregisterReceiver(battery);
            getSharedPreferences("style",0).unregisterOnSharedPreferenceChangeListener(style);
            listening=false;
        }
    }
    @Override public void onDreamingStopped(){stopUpdates();super.onDreamingStopped();}
    @Override public void onDetachedFromWindow(){stopUpdates();scene=null;super.onDetachedFromWindow();}
    @Override public void onDestroy(){stopUpdates();worker.shutdownNow();super.onDestroy();}
}
