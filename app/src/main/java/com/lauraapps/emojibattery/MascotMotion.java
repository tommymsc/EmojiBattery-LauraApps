package com.lauraapps.emojibattery;

/** Closed trajectories in scene units. Palette changes never change a pet's gait. */
final class MascotMotion {
    static final int SWIM=0, ORBIT=1, HOP=2, ROCK=3, DRIFT=4, DIVE=5;
    final int kind,period;
    final float direction;
    float x,y,angle,seconds;
    final Atmosphere fx=new Atmosphere();
    private static final int N=16;
    private final float[] vertices=new float[2*(N+1)*(N+1)];
    private final boolean wings,streamers,ears,wave,rest,swimmer,legacy;
    private float phase;
    MascotMotion(int theme){
        int index=ThemeCatalog.newIndex(theme);
        int id=index<0?ThemeCatalog.species(theme):index+12;
        String name=index<0?"":ThemeCatalog.NEW_MASCOTS[index];
        legacy=index<0;
        wings=id==6||name.matches(".*(bat|dragon|fairy|phoenix|cupid).*");
        streamers=name.matches(".*(octopus|jellyfish|ghost|comet).*");
        rest=id==9||name.matches(".*(sleepy|moon).*");
        swimmer=name.startsWith("aquatic_")||id==8;
        wave=name.matches(".*(wave|alien|burger|pizza|wizard|penguin|astronaut).*");
        ears=id<4||id==4||(index>=0&&index<=26)||name.matches(".*(bunny|reindeer|kitten|unicorn).*");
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
        phase=(float)t;
        float a=(float)Math.sin(t),b=(float)(1-Math.cos(t))*.5f,s=(float)Math.sin(2*t);
        switch(kind){
            case SWIM: x=direction*24*a;y=9*s-8*b;angle=4*a;break;
            case ORBIT:x=direction*19*s;y=-25*b;angle=-3*s;break;
            case HOP:
                float h=(float)(t/Math.PI)%1f;
                x=direction*8*a;y=-(a>=0?25:9)*4*h*(1-h);angle=3*s;break;
            case ROCK:x=6*a;y=-6*b;angle=5*a;break;
            case DIVE:x=direction*24*b;y=-26*b;angle=direction*4*a;break;
            default:x=14*a;y=-17*b;angle=3*s;
        }
    }

    private static float ramp(float v){
        v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);
    }
    private static float sin(float x){return (float)Math.sin(x);}
    // Local displacements in texture space. Anchor the battery and preserve the face.
    void pose(float dx,float dy,float center){
        float breath=sin(phase)*(rest?.021f:.011f);
        float impact=kind==HOP?.048f*ramp(1+y/5):0;
        float flap=sin(phase*5+.32f*sin(phase*2));
        float gesture=sin(phase*3)*ramp(sin(phase)*1.6f);
        int k=0;
        for(int j=0;j<=N;j++){
            float v=(float)j/N;
            float trail=ramp((v-.42f)*1.85f);
            float drift=sin(phase*2-v*5);
            for(int i=0;i<=N;i++){
                float u=(float)i/N-.5f,side=Math.abs(u);
                float edge=ramp((side-.18f)*3.2f);
                float X=u*(1+impact*.62f),Y=v-(breath-impact)*(1-v);
                if(ears&&!rest){
                    float tip=ramp((.32f-v)*4)*ramp(side*6);
                    float twitch=sin(phase*6)*ramp((u<0?1:-1)*direction*sin(phase)*2-1);
                    X+=tip*twitch*.024f;Y+=tip*.012f*twitch;
                }
                if(wings){
                    float span=edge*ramp((.85f-v)*5);
                    Y-=span*.083f*flap;
                    X-=u*span*.085f*flap*flap;
                }else if(streamers){
                    X+=trail*(.051f*drift+.023f*sin(phase*3-v*6+u*11));
                    Y+=trail*.019f*sin(phase*2+u*10);
                }else if(swimmer){
                    Y+=edge*.043f*sin(phase*2+u*5);
                    X+=trail*.028f*drift;
                }else if(wave){
                    float arm=ramp((-u-.18f)*4)*ramp(1-Math.abs(v-.54f)*3);
                    Y-=arm*(.045f+.039f*gesture);X+=arm*.026f*gesture;
                }else if(!legacy&&!rest){
                    Y+=edge*.023f*sin(2*phase+u*4);
                }
                vertices[k++]=X*2*dx;
                vertices[k++]=center+(Y*2-1)*dy;
            }
        }
    }
    void draw(android.graphics.Canvas canvas,android.graphics.Paint paint,android.graphics.Bitmap art,float dx,float dy,float center){
        pose(dx,dy,center);
        canvas.drawBitmapMesh(art,N,N,vertices,0,null,0,paint);
    }
}
