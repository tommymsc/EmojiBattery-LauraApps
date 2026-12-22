package com.lauraapps.emojibattery;

import android.content.Context;

/** Position inside the glass frame, in the same units as the renderer. */
final class PetPosition {
    static final PetPosition CENTER=new PetPosition(0,0);
    final float x,y;
    final StudioDesign design;
    PetPosition(float x,float y){this(x,y,new StudioDesign());}
    PetPosition(float x,float y,StudioDesign design){
        this.design=design;
        this.x=Math.max(-62,Math.min(62,x));this.y=Math.max(-48,Math.min(35,y));
    }
    static PetPosition read(Context context){
        return StudioDesign.read(context).position();
    }
    void save(Context context){
        context.getSharedPreferences("style",0).edit().putInt("petPosition",(Math.round(x)<<16)|(Math.round(y)&65535)).apply();
    }
    static float unit(float w,float h,boolean compact){
        return compact?Math.min(w,h)*.00116f:Math.min(w/1000f,h/1430f);
    }
    boolean contains(float px,float py,float width,float height,boolean compact){
        float scale=unit(width,height,compact);
        if(scale<=0)return false;
        float dx=(px-width*.5f)/scale-x,dy=(py-height*(compact?.5f:.54f))/scale-y+65;
        float radius=275*design.v[StudioDesign.SIZE]/100f;
        if(design.solo())dy-=65;
        return dx*dx+dy*dy<=radius*radius && (design.solo()||dy+y<276);
    }
}