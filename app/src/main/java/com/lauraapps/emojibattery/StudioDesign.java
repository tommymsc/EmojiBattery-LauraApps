package com.lauraapps.emojibattery;
import android.content.*;
import java.util.Arrays;

/** A draft is isolated from the applied design until the user saves it. */
final class StudioDesign {
    static final int SIZE=0,X=1,Y=2,SPEED=3,ALPHA=4,GLOW=5,BORDER=6,SOLO=7,
        BADGE=8,ZOOM=9,CROP_X=10,CROP_Y=11,SCENE=12,FRAME=13;
    final int[] v={100,0,0,100,100,100,1,0,0,100,50,50,0,0};
    String photo="";
    int slot=-1;
    boolean eco,mint,fireflies,dance;
    int halo;
    static StudioDesign live(Context c){
        StudioDesign d=read(c);
        DayPlan plan=DayPlan.read(c);
        d.slot=plan.current();
        if(d.slot>=0){
            d.eco=plan.eco;
            d.v[SCENE]=SeasonArt.available(c,plan.backgrounds[d.slot]);
        }
        return d;
    }
    StudioDesign(){}
    StudioDesign(StudioDesign other){
        System.arraycopy(other.v,0,v,0,v.length);photo=other.photo;mint=other.mint;fireflies=other.fireflies;dance=other.dance;halo=other.halo;
    }
    static StudioDesign read(Context c){
        SharedPreferences p=c.getSharedPreferences("style",0);
        StudioDesign d=new StudioDesign();
        for(int i=0;i<SCENE;i++)d.v[i]=p.getInt("studio"+i,d.v[i]);
        int frame=p.getInt("albumFrame",0);
        DailyRewards rewards=DailyRewards.read(c);
        d.v[FRAME]=(frame==17&&rewards.has(3))||PetAlbum.earned(c,frame-1)?frame:0;
        d.mint=rewards.has(0)&&p.getBoolean("mintSky",false);
        d.fireflies=rewards.has(1)&&p.getBoolean("fireflies",false);
        d.dance=rewards.has(5)&&p.getBoolean("happyDance",false);
        int halo=p.getInt("halo",0);
        d.halo=rewards.halo(halo-1)?halo:0;
        int pair=p.getInt("petPosition",0);
        d.v[X]=pair>>16; d.v[Y]=(short)pair;
        d.v[SCENE]=SeasonArt.manual(c);
        d.photo=p.getString("portraitFile","");
        return d;
    }
    void apply(Context c){
        SharedPreferences.Editor edit=c.getSharedPreferences("style",0).edit();
        for(int i=0;i<SCENE;i++)edit.putInt("studio"+i,v[i]);
        if(v[SCENE]!=SeasonArt.manual(c)||!photo.equals(c.getSharedPreferences("style",0).getString("portraitFile","")))
            edit.putBoolean("useSchedule",false);
        edit.putInt("albumFrame",v[FRAME]);
        edit.putInt("petPosition",(v[X]<<16)|(v[Y]&65535)).putInt("season",v[SCENE])
            .putString("portraitFile",photo).apply();
    }
    boolean same(StudioDesign d){return photo.equals(d.photo)&&Arrays.equals(v,d.v);}
    boolean solo(){return v[SOLO]==1;}
    PetPosition position(){return new PetPosition(v[X],v[Y],this);}
    float cropScale(float w,float h,int bw,int bh){return Math.max(w/bw,h/bh)*v[ZOOM]/100f;}
    float offset(float extra,boolean horizontal){return -extra*v[horizontal?CROP_X:CROP_Y]/100f;}
}