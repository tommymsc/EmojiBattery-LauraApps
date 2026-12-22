package com.lauraapps.emojibattery;

/** The chosen pet and palette are independent of these transient reactions. */
enum Mood {
    ASLEEP, SAD, YAWN, REST, PLAY, BRIGHT, FULL, CHARGE;
    static Mood of(int percent,boolean plugged){
        if(percent<0)return PLAY;
        if(percent>=100)return FULL;
        if(plugged)return CHARGE;
        if(percent<5)return ASLEEP;
        if(percent<15)return SAD;
        if(percent<30)return YAWN;
        if(percent<50)return REST;
        if(percent<80)return PLAY;
        return BRIGHT;
    }
    static final class Timeline {
        private long previous=-1,burst=-1;
        private boolean wasFull;
        int slot=-1;
        float speed=1f;
        private double elapsed;
        float celebration=-1;
        long tick(long now,Mood state){
            if(state==FULL && !wasFull)burst=now;
            wasFull=state==FULL;
            if(!wasFull)burst=-1;
            celebration=burst<0||now-burst>=2200?-1:(now-burst)/2200f;
            double rate=state==ASLEEP?.24:state==SAD?.46:state==YAWN?.57:state==REST?.72:
                    state==BRIGHT?1.22:state==CHARGE?1.14:state==FULL?1.04:1;
            if(previous>=0)elapsed+=Math.min(150,Math.max(0,now-previous))*rate*speed;
            previous=now;
            return (long)elapsed;
        }
    }
}