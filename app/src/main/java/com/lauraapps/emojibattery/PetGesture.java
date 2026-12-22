package com.lauraapps.emojibattery;

/** First tap responds immediately. A second or third tap upgrades the current gesture. */
enum PetGesture {
    HELLO(1200), JUMP(1140), TICKLE(1450), LOVE(2050), STROKE(1550);
    final int duration;
    PetGesture(int ms){duration=ms;}
    static final class Chain {
        private long last=-1;
        private int count;
        private float x,y;
        void reset(){count=0;last=-1;}
        PetGesture tap(long when,float px,float py,float radius,int gap){
            float dx=px-x,dy=py-y;
            if(last<0||when<last||when-last>gap||dx*dx+dy*dy>radius*radius)count=0;
            x=px;y=py;last=when;
            count=Math.min(3,count+1);
            return count==1?HELLO:count==2?JUMP:TICKLE;
        }
    }
}