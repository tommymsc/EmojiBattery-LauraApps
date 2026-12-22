package com.lauraapps.emojibattery;

/** Main-thread event clock. All live surfaces share one origin, previews own their own. */
final class ChargeCue {
    static final ChargeCue LIVE=new ChargeCue();
    static final int OFF=0,ENERGY=1,BOLT=2,RINGS=3,HEARTS=4,TRANSFORM=5,FULL=6;
    static final long DURATION=2800;
    private boolean known,connected,full;
    private long started=-1;
    int type;
    static int valid(int id){return id>=OFF&&id<=TRANSFORM?id:ENERGY;}
    static int selected(android.content.Context c){
        return valid(c.getSharedPreferences("style",0).getInt("chargeEffect",ENERGY));
    }
    static void observe(android.content.Context c,BatteryState state){
        if(state.percent<0)return;
        boolean fired=LIVE.update(android.os.SystemClock.uptimeMillis(),state.plugged,state.percent,
                selected(c),c.getSharedPreferences("style",0).getBoolean("fullEffect",true));
        if(fired&&BuildConfig.DEBUG)android.util.Log.d("EmojiCharge","event "+LIVE.type);
    }
    boolean update(long now,boolean plugged,int level,int effect,boolean celebrate){
        if(level<0)return false;
        boolean attached=known&&!connected&&plugged;
        boolean reached=known&&!full&&level>=100&&plugged;
        known=true;connected=plugged;full=level>=100;
        if(!plugged){stop();return false;}
        if(reached){play(now,celebrate?FULL:OFF);return type!=OFF;}
        if(attached){play(now,valid(effect));return type!=OFF;}
        if((type==FULL&&!celebrate)||(type!=FULL&&type!=effect))stop();
        return false;
    }
    void stop(){type=OFF;started=-1;}
    void play(long now,int id){
        if(id<=0||id>FULL){stop();return;}
        type=id;started=now;
    }
    float at(long now){
        if(started<0||now<started||now-started>=DURATION)return -1;
        return (now-started)/(float)DURATION;
    }
}