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
    private long start;
    private ChargeCue cue=ChargeCue.LIVE;
    void preview(int effect){
        if(cue==ChargeCue.LIVE)cue=new ChargeCue();
        cue.play(SystemClock.uptimeMillis(),effect);
    }
    void real(){cue=ChargeCue.LIVE;}
    private boolean charging;
    private final Mood.Timeline timeline=new Mood.Timeline();
    private boolean quiet;
    void configure(StudioDesign design){
        timeline.slot=design.slot;
        timeline.speed=design.v[StudioDesign.SPEED]*.01f;
        quiet=design.eco;
    }
    float progress=-1;
    SceneClock(Context context){power=context.getSystemService(PowerManager.class);}
    void update(int next,boolean active){
        long now=SystemClock.uptimeMillis();
        if(theme!=next){pose=new MascotMotion(next);theme=next;start=now;}

        charging=active;
    }
    void restart(){start=SystemClock.uptimeMillis();if(pose!=null)pose.action=null;}
    void look(float x,float y){
        if(!quiet&&pose!=null)pose.dynamics.look(x,y,SystemClock.uptimeMillis());
    }
    boolean react(PetGesture action,int side){
        if(quiet||pose==null||!ValueAnimator.areAnimatorsEnabled()||(power!=null&&power.isPowerSaveMode()))return false;
        pose.trigger(action,side,SystemClock.uptimeMillis());
        return true;
    }
    MascotMotion frame(int level){
        progress=-1;
        if(quiet||pose==null||!ValueAnimator.areAnimatorsEnabled()||(power!=null&&power.isPowerSaveMode()))return null;
        long now=SystemClock.uptimeMillis();
        long elapsed=now-start;
        progress=cue.at(now);
        pose.perform(timeline,now,level,charging,cue.type,progress);
        pose.seconds=elapsed*.001f;
        return pose;
    }
    long delay(int interval){return interval;}
}
