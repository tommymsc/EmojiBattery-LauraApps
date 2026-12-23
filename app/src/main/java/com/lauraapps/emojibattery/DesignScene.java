package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.*;
import java.io.IOException;

/** Freeze one editor selection. Advance by presentation time, never by encoding speed. */
final class DesignScene {
    private final int theme, level, effect;
    private final boolean charging;
    private final PetPosition position;
    private final Bitmap pet, background;
    DesignScene(Context c,int theme,int level,boolean charging,PetPosition snapshot) throws IOException {
        this.theme=theme;this.level=level;this.charging=charging;
        position=snapshot;
        int id=position.design.v[StudioDesign.SCENE];
        background=id==SeasonArt.PHOTO?StudioPhoto.load(c,position.design.photo):SeasonArt.load(c,id);
        pet=BatteryArt.portrait(c,theme);
        if(pet==null || (id!=0 && background==null))throw new IOException("Design unavailable");
        effect=level==100 && c.getSharedPreferences("style",0).getBoolean("fullEffect",true)
            ?ChargeCue.FULL:charging?ChargeCue.selected(c):ChargeCue.OFF;
    }
    final class Sequence {
        private final Mood.Timeline clock=new Mood.Timeline();
        private final MascotMotion pose=new MascotMotion(theme);
        Sequence(){
            clock.slot=position.design.slot;
            clock.speed=position.design.v[StudioDesign.SPEED]/100f;
        }
        void frame(Canvas canvas,long ms){
            float progress=effect!=ChargeCue.OFF && ms<ChargeCue.DURATION?ms/(float)ChargeCue.DURATION:-1;
            pose.perform(clock,ms,level,charging,effect,progress);
            BatteryLockWallpaper.animate(canvas,pet,theme,level,charging,false,pose,progress,
                canvas.getWidth(),canvas.getHeight(),background,position);
        }
    }
}