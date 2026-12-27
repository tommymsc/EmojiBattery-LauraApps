package com.lauraapps.emojibattery;

/** Continuous secondary motion. One instance per portrait, independent of palette. */
final class PetDynamics {
    enum Style { CURIOUS, EAGER, CALM, FLIGHT, SWIM, DRIFT, BOUNCE }
    final Style style;
    private final int id;
    private long last=-1,until=-1,changed=-1;
    private Mood previous;
    private float targetX,targetY,attention;
    float gazeX,gazeY,tilt,lift,reach,breath,limbTime;
    static Style styleOf(int i){
        if(i==0||i>=12&&i<=25||i==82||i==90)return Style.CURIOUS;
        if(i==3||i>=26&&i<=32||i==95)return Style.EAGER;
        if(i==1||i==9||i>=33&&i<=38||i==68||i==76||i==83)return Style.CALM;
        if(i==5||i==6||i==49||i==50||i==51||i==84||i==85||i==89||i==91||i==93)return Style.FLIGHT;
        if(i==8||i>=59&&i<=64)return Style.SWIM;
        if(i==10||i==46||i>=65&&i<=71||i>=79&&i<=81||i==87)return Style.DRIFT;
        return Style.BOUNCE;
    }
    PetDynamics(int id){this.id=id;style=styleOf(id);}
    static float bound(float f){return Math.max(-1,Math.min(1,f));}
    void look(float x,float y,long now){
        targetX=bound(x);targetY=bound(y);until=now+850;
    }
    private static float sin(float f){return (float)Math.sin(f);}
    private static float pulse(float x,float mid,float half){
        float f=Math.max(0,1-Math.abs(x-mid)/half);
        return f*f*(3-2*f);
    }
    void frame(long now,float t,Mood mood,float energy,float response){
        float dt=last<0?0:Math.max(0,Math.min(.16f,(now-last)*.001f));
        last=now;
        if(previous!=mood){
            if(previous!=null)changed=now;
            previous=mood;
        }
        float focus=mood==Mood.ASLEEP?0:now<until?1:0;
        attention+=(focus-attention)*(1-(float)Math.exp(-dt*(focus>0?17:5)));
        float u=t*(.96f+.012f*(id%8))+id*.37f;
        float cycle=u%(8.9f+(id%5)*.62f);
        float scan=pulse(cycle,1.38f,.73f)-pulse(cycle,5.23f,1.16f);
        float lookUp=pulse(cycle,3.35f,.95f);
        float follow=1-(float)Math.exp(-dt*19);
        gazeX+=((.75f*scan*(1-attention)+targetX*attention)*energy-gazeX)*follow;
        gazeY+=((-.55f*lookUp*(1-attention)+targetY*attention)*energy-gazeY)*follow;
        float pace=style==Style.EAGER?2.95f:style==Style.CALM?1.62f:2.18f;
        float phase=pace*u+.19f*sin(u*.83f);
        breath=(sin(phase)+.13f*sin(phase*2+.6f))*(.52f+.48f*energy);
        float cue=pulse(cycle,2.15f,1.2f);
        float age=changed<0?10:(now-changed)*.001f;
        float greeting=mood==Mood.FULL?pulse(age,.35f,.35f)+.65f*pulse(age,1.02f,.32f):
            mood==Mood.CHARGE?pulse(age,.64f,.64f):0;
        float play=Math.max(greeting,Math.max(cue*energy,response));
        float turn=0,rise=0;
        reach=0;
        limbTime=t;
        switch(style){
            case CURIOUS:
                turn=5*gazeX+2.5f*cue;rise=-4*gazeY;
                reach=play*.58f;break;
            case EAGER:
                turn=4.2f*sin(u*5)*play;rise=play*(4+4*sin(u*8));
                reach=play*(.66f+.3f*sin(u*12));limbTime=t*1.12f;break;
            case CALM:
                turn=2.4f*sin(u*1.33f);rise=-3*cue;reach=.4f*play;limbTime=t*.83f;break;
            case FLIGHT:
                turn=2.1f*sin(u*3.4f);rise=3.5f*sin(u*4.1f)+5*play;
                reach=play*.72f;limbTime=t+.055f*sin(t*3);break;
            case SWIM:
                turn=3.5f*sin(u*2.03f);rise=5*sin(u*2.03f-.93f);
                reach=.32f*play;limbTime=t+.12f*sin(t*2.1f);break;
            case DRIFT:
                turn=2.9f*sin(u*1.24f);rise=4*sin(u*1.7f);reach=play*.42f;break;
            case BOUNCE:
                turn=3*scan;rise=8*cue*(.5f+.5f*sin(u*9));reach=.55f*play;break;
        }
        float drive=mood==Mood.ASLEEP?0:energy;
        float excited=mood==Mood.FULL||mood==Mood.CHARGE?1.18f:1;
        tilt=(turn+gazeX*2.1f)*drive;
        lift=rise*drive*excited+breath*2.7f-2*gazeY;
        if(mood==Mood.SAD||mood==Mood.YAWN)lift-=3*pulse(age,.78f,.78f);
        if(mood==Mood.CHARGE)lift+=3*greeting;
        if(mood==Mood.ASLEEP)reach=0;
    }
}
