package com.lauraapps.emojibattery;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.PowerManager;
import android.os.SystemClock;

/** Continuous movement while visible. The host stops scheduling when hidden. */
final class SceneClock {
    private final PowerManager power;
    private int theme=-1;
    private MascotMotion pose;
    private long start,flash=-1;
    private boolean charging;
    float progress=-1;
    SceneClock(Context context){power=context.getSystemService(PowerManager.class);}
    void update(int next,boolean active){
        long now=SystemClock.uptimeMillis();
        if(theme!=next){pose=new MascotMotion(next);theme=next;start=now;}
        if(active&&!charging){flash=now;start=now;}
        if(!active)flash=-1;
        charging=active;
    }
    void restart(){start=SystemClock.uptimeMillis();}
    MascotMotion frame(){
        progress=-1;
        if(pose==null||!ValueAnimator.areAnimatorsEnabled()||(power!=null&&power.isPowerSaveMode()))return null;
        long now=SystemClock.uptimeMillis();
        long elapsed=now-start;
        if(flash>=0 && now-flash<1500)progress=(now-flash)/1500f;
        pose.sample(elapsed);
        return pose;
    }
    long delay(int interval){return interval;}
}
