package com.lauraapps.emojibattery;

import android.app.WallpaperManager;
import android.app.job.*;
import android.content.*;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/** Only refresh a lock image installed explicitly by this app and still owned by it. */
public final class LockRefreshJob extends JobService {
    private static final int JOB=3624;
    private static final ExecutorService queue=Executors.newSingleThreadExecutor();
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("lock_refresh",0);}
    private static JobScheduler scheduler(Context c){return c.getSystemService(JobScheduler.class);}
    private static void remember(Context c,int id,int theme,BatteryState state){
        prefs(c).edit().putInt("period",DayPlan.read(c).current()).putInt("scene",SeasonArt.selected(c)).putInt("id",id).putInt("theme",theme).putInt("percent",state.percent)
                .putBoolean("charging",state.charging).apply();
    }
    static synchronized boolean install(Context c,int theme) throws IOException {
        BatteryState state=BatteryState.read(c);
        if(state.percent<0)throw new IOException("Battery unavailable");
        int id=BatteryLockWallpaper.apply(c,theme,state.percent,0);
        remember(c,id,theme,state);
        try{
            JobInfo job=new JobInfo.Builder(JOB,new ComponentName(c,LockRefreshJob.class))
                    .setPeriodic(15*60*1000L).setPersisted(true).build();
            return scheduler(c).schedule(job)==JobScheduler.RESULT_SUCCESS;
        }catch(RuntimeException unavailable){return false;}
    }
    private static void stopTracking(Context c){
        prefs(c).edit().clear().apply();
        scheduler(c).cancel(JOB);
    }
    private static synchronized void refresh(Context c){
        SharedPreferences saved=prefs(c);
        int id=saved.getInt("id",0);
        if(id<=0)return;
        try{
            if(WallpaperManager.getInstance(c).getWallpaperId(WallpaperManager.FLAG_LOCK)!=id){
                stopTracking(c);
                return;
            }
            BatteryState state=BatteryState.read(c);
            if(state.percent<0 || (state.percent==saved.getInt("percent",-1)
                    && state.charging==saved.getBoolean("charging",false)
                    && saved.getInt("period",-1)==DayPlan.read(c).current()
                    && saved.getInt("scene",SeasonArt.selected(c))==SeasonArt.selected(c)))return;
            int theme=saved.getInt("theme",0);
            int next=BatteryLockWallpaper.apply(c,theme,state.percent,id);
            if(next>0)remember(c,next,theme,state);
            else stopTracking(c);
        }catch(IOException|RuntimeException|OutOfMemoryError failure){
            if(BuildConfig.DEBUG)android.util.Log.w("EmojiLock","Update deferred",failure);
        }
    }
    static void refreshAsync(Context context){
        Context app=context.getApplicationContext();
        if(prefs(app).getInt("id",0)>0)queue.execute(()->refresh(app));
    }
    private volatile JobParameters running;
    @Override public boolean onStartJob(JobParameters params){
        running=params;
        queue.execute(()->{
            if(running!=params)return;
            refresh(getApplicationContext());
            if(running==params)jobFinished(params,false);
        });
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){
        running=null;
        return false;
    }
}
