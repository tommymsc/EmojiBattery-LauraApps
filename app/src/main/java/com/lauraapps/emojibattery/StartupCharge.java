package com.lauraapps.emojibattery;

/** Synthetic launch meter, independent of BatteryState and the saved theme. */
final class StartupCharge {
    private long first=-1,finish=-1;
    private int from,level;
    private boolean ready;
    void complete(){ready=true;}
    int tick(long now,boolean motion){
        if(first<0)first=now;
        if(!motion)return level=ready?100:0;
        long elapsed=Math.max(0,now-first);
        if(ready&&finish<0&&elapsed>=1100){
            finish=now;from=level;
        }
        if(finish>=0){
            float t=Math.min(1f,(now-finish)/420f);
            level=t>=1?100:Math.min(99,from+(int)((100-from)*t));
        }else level=(int)(99*(1-Math.exp(-elapsed/1650.0)));
        return level;
    }
}