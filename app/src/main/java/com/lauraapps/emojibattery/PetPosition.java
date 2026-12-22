package com.lauraapps.emojibattery;

import android.content.Context;

/** Position inside the glass frame, in the same units as the renderer. */
final class PetPosition {
    static final PetPosition CENTER=new PetPosition(0,0);
    final float x,y;
    PetPosition(float x,float y){
        this.x=Math.max(-62,Math.min(62,x));this.y=Math.max(-48,Math.min(35,y));
    }
    static PetPosition read(Context context){
        int pair=context.getSharedPreferences("style",0).getInt("petPosition",0);
        return pair==0?CENTER:new PetPosition(pair>>16,(short)pair);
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
        return dx*dx+dy*dy<=275*275 && dy+y<276;
    }
}