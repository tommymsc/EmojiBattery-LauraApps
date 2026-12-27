package com.lauraapps.emojibattery;

import android.content.*;
import java.time.LocalTime;

/** Local wall-clock intervals, including those crossing midnight. */
final class DayPlan {
    final int[] starts={360,720,1140,0};
    final int[] backgrounds={13,10,9,7};
    boolean enabled,eco;
    static int title(int slot){
        switch(slot){
            case 0:return R.string.day_morning;
            case 1:return R.string.day_afternoon;
            case 2:return R.string.day_evening;
            case 3:return R.string.day_late;
            default:return R.string.day_manual;
        }
    }
    static int now(){
        LocalTime t=LocalTime.now();
        return t.getHour()*60+t.getMinute();
    }
    boolean valid(){
        int span=0;
        for(int i=0;i<4;i++){
            if(starts[i]<0||starts[i]>=1440)return false;
            int length=(starts[(i+1)%4]-starts[i]+1440)%1440;
            if(length==0)return false;
            span+=length;
        }
        return span==1440;
    }
    int at(int minute){
        int best=1440,index=0;
        for(int i=0;i<4;i++){
            int distance=(minute-starts[i]+1440)%1440;
            if(distance<best){best=distance;index=i;}
        }
        return index;
    }
    int current(){return enabled?at(now()):-1;}
    static DayPlan read(Context c){
        SharedPreferences prefs=c.getSharedPreferences("style",0);
        DayPlan plan=new DayPlan();
        plan.enabled=prefs.getBoolean("useSchedule",false);
        plan.eco=prefs.getBoolean("scheduleEco",false);
        for(int i=0;i<4;i++){
            plan.starts[i]=prefs.getInt("starts"+i,plan.starts[i]);
            int id=prefs.getInt("periodScene"+i,plan.backgrounds[i]);
            if(id>=0&&id<=SeasonArt.LAST&&id!=SeasonArt.DREAM)plan.backgrounds[i]=id;
        }
        return plan.valid()?plan:new DayPlan();
    }
    void save(Context c){
        if(!valid())throw new IllegalStateException("Overlapping periods");
        SharedPreferences.Editor edit=c.getSharedPreferences("style",0).edit();
        for(int i=0;i<4;i++)edit.putInt("starts"+i,starts[i]).putInt("periodScene"+i,backgrounds[i]);
        edit.putBoolean("useSchedule",enabled).putBoolean("scheduleEco",eco).apply();
    }
    static IntentFilter events(){
        IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
        return f;
    }
    static boolean time(Intent i){
        String action=i.getAction();
        return Intent.ACTION_TIME_TICK.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)
                ||Intent.ACTION_TIMEZONE_CHANGED.equals(action);
    }
    static boolean low(int percent){return percent>=0&&percent<=15;}
    static Mood mood(int slot,int level,boolean charging,boolean cue){
        if(slot<0||level<0)return Mood.of(level,charging);
        if(cue)return level==100?Mood.FULL:Mood.CHARGE;
        if(low(level))return Mood.of(Math.min(level,14),false);
        switch(slot){
            case 0:return Mood.BRIGHT;
            case 1:return Mood.PLAY;
            case 2:return Mood.REST;
            default:return Mood.ASLEEP;
        }
    }
}