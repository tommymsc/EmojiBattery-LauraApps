package com.lauraapps.emojibattery;

/** Closed trajectories in scene units. Palette changes never change a pet's gait. */
final class MascotMotion {
    static final int SWIM=0, ORBIT=1, HOP=2, ROCK=3, DRIFT=4, DIVE=5;
    final int kind,period;
    final float direction;
    float x,y,angle,seconds;
    final Atmosphere fx=new Atmosphere();
    MascotMotion(int theme){
        int index=ThemeCatalog.newIndex(theme);
        int id=index<0?ThemeCatalog.species(theme):index+12;
        String name=index<0?"":ThemeCatalog.NEW_MASCOTS[index];
        if(name.contains("bat")||name.contains("dragon"))kind=DIVE;
        else if(name.contains("ghost"))kind=DRIFT;
        else if(name.startsWith("aquatic_")||id==8)kind=SWIM;
        else if(name.contains("moon")||name.contains("sleepy"))kind=ROCK;
        else if(name.contains("rocket")||name.contains("comet")||name.contains("phoenix"))kind=DIVE;
        else if(name.startsWith("space_")||name.contains("astronaut"))kind=ORBIT;
        else if(name.startsWith("food_")||name.startsWith("fruit_")||name.contains("laugh"))kind=HOP;
        else if(name.startsWith("nature_")||name.startsWith("fantasy_"))kind=DRIFT;
        else kind=2+id%3;
        period=(kind==HOP?1800:kind==ROCK?3800:2800)+(id*137)%850;
        direction=(id%2==0?1:-1);
    }
    void sample(long ms){
        seconds=ms*.001f;
        double t=2*Math.PI*(ms%period)/period;
        float a=(float)Math.sin(t),b=(float)(1-Math.cos(t))*.5f,s=(float)Math.sin(2*t);
        switch(kind){
            case SWIM: x=direction*24*a;y=9*s-8*b;angle=4*a;break;
            case ORBIT:x=direction*19*s;y=-25*b;angle=-3*s;break;
            case HOP:
                float h=Math.max(0,a);
                x=direction*8*a;y=-25*h*h-9*Math.min(0,a)*Math.min(0,a);angle=3*s;break;
            case ROCK:x=6*a;y=-6*b;angle=5*a;break;
            case DIVE:x=direction*24*b;y=-26*b;angle=direction*4*a;break;
            default:x=14*a;y=-17*b;angle=3*s;
        }
    }
}
