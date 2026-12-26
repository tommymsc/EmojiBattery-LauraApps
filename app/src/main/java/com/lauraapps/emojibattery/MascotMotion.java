package com.lauraapps.emojibattery;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Closed trajectories in scene units. Palette changes never change a pet's gait. */
final class MascotMotion {
    static final int SWIM=0, ORBIT=1, HOP=2, ROCK=3, DRIFT=4, DIVE=5,
        PULSE=6,FLY=7,HELLO=8,DANCE=9,HUG=10,AXO=11,BOUNCE=12,GLIDE=13;
    final int id;
    final PetAccents accents;
    float wide,tall,beat,reach;
    final int kind,period;
    final float direction;
    float x,y,angle,seconds;
    final BatteryLockWallpaper.Sky sky=new BatteryLockWallpaper.Sky();
    final Atmosphere fx=new Atmosphere();
    private static final int N=16;
    private final float[] vertices=new float[2*(N+1)*(N+1)];
    private final boolean wings,streamers,ears,wave,rest,swimmer,legacy;
    private float phase,localTime;
    private PetRig rig;
    private boolean planted(){return id<12||id==12||id==27||id==52||id==56;}
    private void settle(){
        // Keep a grounded stance between gestures. Flight and swimming keep their lift.
        float restBeat=.5f+.5f*sin(localTime*1.17f+id*.72f);
        float drive=.38f+.62f*restBeat*restBeat;
        boolean floor=planted();
        float breath=sin(localTime*2.13f+.22f*sin(localTime*.91f)+id);
        x*=floor?.055f:drive*.53f;
        y*=floor?.05f:(kind==HOP||kind==BOUNCE?.87f:.61f);
        angle*=floor?.055f:.34f*drive;
        wide=1+(wide-1)*(floor?.08f:.48f);
        tall=1+(tall-1)*(floor?.08f:.48f);
        if(!floor){tall+=.012f*breath;wide-=.005f*breath;}
        if(kind==FLY)y+=6*sin(localTime*8.1f-.85f);
        if(id==60)y+=11*sin(localTime*3.15f-.7f);
    }
    MascotMotion(int theme){
        int index=ThemeCatalog.newIndex(theme);
        id=FaceArt.index(theme);
        String name=index<0?"":ThemeCatalog.NEW_MASCOTS[index];
        legacy=index<0;
        wings=id==6||name.matches(".*(bat|dragon|fairy|phoenix|cupid).*");
        streamers=name.matches(".*(octopus|jellyfish|ghost|comet).*");
        rest=id==9||name.matches(".*(sleepy|moon).*");
        swimmer=name.startsWith("aquatic_")||id==8;
        wave=name.matches(".*(wave|alien|burger|pizza|wizard|penguin|astronaut).*");
        ears=id<4||id==4||(index>=0&&index<=26)||name.matches(".*(bunny|reindeer|kitten|unicorn).*");
        if(id==94)kind=HOP;
        else if(id==95)kind=GLIDE;
        else if(id==8)kind=AXO;
        else if(rest)kind=ROCK;
        else if(wings)kind=FLY;
        else if(name.contains("rocket")||name.contains("comet"))kind=DIVE;
        else if(swimmer)kind=streamers?PULSE:SWIM;
        else if(wave)kind=HELLO;
        else if(name.contains("ghost"))kind=DRIFT;
        else if(name.startsWith("space_")||id==10||name.contains("astronaut"))kind=ORBIT;
        else if(name.startsWith("love")||name.contains("hug")||name.contains("love")||id==1)kind=HUG;
        else if(name.startsWith("fruit")||name.contains("laugh")||id==2||id==5)kind=HOP;
        else if(name.startsWith("food")||name.contains("pumpkin")||name.contains("dog")||id==3)kind=BOUNCE;
        else if(name.startsWith("nature")||name.contains("rainbow")||name.contains("unicorn")||id==4||id==11)kind=GLIDE;
        else kind=DANCE;
        period=(rest?4350:kind==HOP||kind==BOUNCE?1950:kind==FLY?2400:2850)+(id*137)%740;
        direction=(id%2==0?1:-1);
        accents=new PetAccents(name,kind,id);
    }
    PetGesture action;
    private long triggered;
    private float waveHand,lean;
    float response;
    void trigger(PetGesture gesture,int side,long now){
        action=gesture;triggered=now;lean=side<0?-1:1;
    }
    private void respond(long now){
        waveHand=response=0;
        if(action==null)return;
        float t=(now-triggered)/(float)action.duration;
        if(t<0||t>=1){action=null;return;}
        float weight=response=ramp(Math.min(1,Math.min(t*9,(1-t)*5)));
        float arc=sin(3.141593f*t),wobble=sin(18.84956f*t);
        x*=1-.8f*weight;y*=1-.9f*weight;angle*=1-.8f*weight;
        tall+=(1-tall)*weight;wide+=(1-wide)*weight;
        switch(action){
            case HELLO:
                angle+=lean*weight*(10+5*wobble);
                x+=lean*27*arc;y-=18*arc;
                waveHand=weight*(.52f+.48f*wobble);
                break;
            case JUMP:
                float lift=jump(t,.12f,.5f)+.35f*jump(t,.69f,.21f);
                float squat=jump(t,0,.12f)+jump(t,.62f,.07f)+.45f*jump(t,.90f,.10f);
                tall+=.055f*lift-.127f*squat;wide+=.105f*squat-.052f*lift;
                y+=8*squat-87*lift;angle+=lean*12*lift*sin(t*9);
                break;
            case TICKLE:
                float shake=sin(t*35);
                x+=20*weight*shake;y-=35*weight*Math.abs(wobble);
                angle+=weight*10*shake;wide+=.053f*wobble*weight;tall-=.044f*wobble*weight;
                waveHand=weight*(.5f+.5f*shake);break;
            case STROKE:
                angle+=lean*14*arc;x+=lean*33*arc;y-=14*arc;
                tall-=.067f*arc;wide+=.055f*arc;waveHand=arc*.46f;break;
            case LOVE:
                float pulse=arc*(.042f+.052f*Math.max(0,sin(t*16)));
                tall+=pulse;wide+=pulse;angle+=lean*7*arc*wobble;y-=28*arc;break;
        }
    }
    Mood mood=Mood.PLAY;
    float burst=-1,energy=1;
    int effect;
    final ChargeArt chargeArt=new ChargeArt();
    void perform(Mood.Timeline timer,long ms,int level,boolean charging){
        perform(timer,ms,level,charging,ChargeCue.OFF,-1);
    }
    void perform(Mood.Timeline timer,long ms,int level,boolean charging,int fx,float progress){
        effect=progress<0?ChargeCue.OFF:fx;
        mood=DayPlan.mood(timer.slot,level,charging,effect!=ChargeCue.OFF);
        sample(timer.tick(ms,mood));
        settle();
        seconds=ms*.001f;
        burst=effect==ChargeCue.FULL&&progress<.8f?progress/.8f:-1;
        energy=mood==Mood.ASLEEP?.06f:mood==Mood.SAD?.25f:mood==Mood.YAWN?.35f:mood==Mood.REST?.58f:1;
        float breath=sin(seconds*1.95f+id*.24f);
        x*=energy;y*=energy;angle*=energy;
        wide=1+(wide-1)*energy;tall=1+(tall-1)*energy;
        switch(mood){
            case ASLEEP:
                y+=10+6*breath;angle+=direction*(7+2*breath);
                tall-=.039f*breath;wide+=.024f*breath;break;
            case SAD:
                angle+=direction*(6+1.9f*sin(seconds*5));y+=7+4*breath;
                x+=2.8f*sin(seconds*14)*Math.max(0,breath);break;
            case YAWN:
                float stretch=Math.max(0,sin(seconds*1.48f));
                y-=23*stretch;tall+=.064f*stretch;wide-=.034f*stretch;
                angle-=direction*5*stretch;break;
            case REST:angle+=direction*4*breath;break;
            case BRIGHT:y-=7*breath;break;
            case FULL:
                if(burst>=0){
                    float leap=jump(burst,0,.32f)+.58f*jump(burst,.34f,.23f);
                    y=.42f*y-48*leap;angle=.48f*angle+direction*11*leap;
                    tall=1+.042f*leap;wide=1-.042f*leap;
                }
                break;
            case CHARGE:y-=6*breath;break;
            default:break;
        }
        if(!planted()&&timer.slot==0&&mood==Mood.BRIGHT&&action==null){
            float hello=seconds%9f;
            if(hello<1.65f){
                float lift=sin(hello*1.904f);
                angle+=direction*lift*12*sin(hello*11.42f);
                y-=18*lift;wide+=.035f*lift;
            }
        }
        if(effect!=ChargeCue.OFF&&effect!=ChargeCue.FULL){
            float t=sin(progress*3.141593f);
            float lift=effect==ChargeCue.TRANSFORM?48:effect==ChargeCue.HEARTS?22:13;
            y=y*(1-.65f*t)-lift*t;
            if(effect==ChargeCue.TRANSFORM){
                float size=1-.15f*jump(progress,.04f,.27f)+.11f*jump(progress,.31f,.50f);
                wide*=size;tall*=size;angle+=t*8*sin(progress*12);
            }
        }
        respond(ms);
    }
    private static float jump(float f,float start,float duration){
        float u=Math.max(0,Math.min(1,(f-start)/duration));
        return 4*u*(1-u);
    }
    void sample(long ms){
        seconds=ms*.001f;
        localTime=seconds;
        float f=(ms%period)/(float)period;
        float t=phase=f*6.2831853f;
        float a=sin(t),b=sin(t*.5f)*sin(t*.5f),s=sin(2*t),q=sin(3*t);
        float first=jump(f,.08f,.40f),second=jump(f,.56f,.28f);
        beat=sin(t*2+.45f*a);
        reach=sin(3*t)*ramp(2*a);
        float land=jump(f,0,.08f)+jump(f,.48f,.08f)+.55f*jump(f,.84f,.12f);
        wide=1+.019f*s;tall=1-.014f*s;
        switch(kind){
            case AXO:x=47*a;y=-48*a*a+12*s;angle=11*a+3*q;
                wide=1+.042f*s;tall=1-.037f*s;break;
            case SWIM:x=67*a;y=-30*b+26*s;angle=13*s-4*a;break;
            case PULSE:x=36*a;y=-57*b+16*s;angle=7*a;
                wide=1+.085f*beat;tall=1-.07f*beat;break;
            case ORBIT:x=57*s;y=-58*b;angle=14*a;break;
            case HOP:case BOUNCE:
                float high=kind==HOP?1:.76f;
                x=kind==HOP?42*a:33*s;
                y=-high*(76*first+44*second)+9*land;
                angle=12*(first-second)+3*s;
                wide=1+.11f*land-.04f*first;tall=1-.115f*land+.035f*first;break;
            case ROCK:x=15*a;y=-21*b;angle=8*a;
                tall=1+.034f*a;wide=1-.015f*a;break;
            case FLY:x=54*a;y=-42*b-19*sin(4*t);angle=10*a;break;
            case DIVE:x=53*a;y=-72*b;angle=-16*a;break;
            case HELLO:x=36*a;y=-32*a*a-13*reach;angle=10*a+4*reach;break;
            case DANCE:x=41*a;y=-36*a*a+8*q;angle=13*a-4*s;break;
            case HUG:x=20*s;y=-27*b;angle=9*a;
                wide=tall=1+.087f*a*a;break;
            case GLIDE:x=49*a;y=-48*b+13*q;angle=11*s;break;
            default:x=55*a;y=-39*b+20*s;angle=12*a;
        }
        x*=direction;angle*=direction;
    }
    private static float ramp(float v){
        v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);
    }
    private static float sin(float x){return (float)Math.sin(x);}
    // Local displacements in texture space. Anchor the battery and preserve the face.
    void pose(float dx,float dy,float center){
        float breath=sin(localTime*2.08f+id*.5f)*(rest?.018f:.013f);
        
        float flap=sin(phase*4+.32f*sin(phase*2));
        float gesture=sin(phase*3)*ramp(sin(phase)*1.6f);
        int k=0;
        for(int j=0;j<=N;j++){
            float v=(float)j/N;
            float trail=ramp((v-.42f)*1.85f);
            float drift=sin(phase*2-v*5);
            for(int i=0;i<=N;i++){
                float u=(float)i/N-.5f,side=Math.abs(u);
                float edge=ramp((side-.18f)*3.2f);
                float X=u,Y=v-breath*(1-v);
                if(kind==AXO){
                    float gills=edge*ramp((.55f-v)*6);
                    X+=u*gills*.094f*gesture;
                    Y+=gills*.049f*sin(phase*4+side*6);
                    Y+=ramp((-u-.23f)*4)*ramp((v-.48f)*5)*.071f*drift;
                }
                if(ears&&!rest){
                    float tip=ramp((.32f-v)*4)*ramp(side*6);
                    float impulse=localTime*1.14f+id*.61f+(u<0?0:.31f);
                    float twitch=sin(impulse*12)*ramp((sin(impulse)-.84f)*6.25f);
                    X+=tip*twitch*.043f;Y+=tip*.027f*twitch;
                }
                if(wings){
                    float span=edge*ramp((.85f-v)*5);
                    Y-=span*.124f*flap;
                    X-=u*span*.085f*flap*flap;
                }else if(streamers){
                    X+=trail*(.077f*drift+.023f*sin(phase*3-v*6+u*11));
                    Y+=trail*.019f*sin(phase*2+u*10);
                }else if(swimmer){
                    Y+=edge*.043f*sin(phase*2+u*5);
                    X+=trail*.028f*drift;
                }else if(wave){
                    float arm=ramp((-u-.18f)*4)*ramp(1-Math.abs(v-.54f)*3);
                    Y-=arm*(.063f+.067f*gesture);X+=arm*.045f*gesture;
                }else if(!legacy&&!rest){
                    Y+=edge*.023f*sin(2*phase+u*4);
                }
                X=u+(X-u)*energy;
                Y=v+(Y-v)*energy;
                if(waveHand>0){
                    float activeSide=action==PetGesture.TICKLE?side:u*lean;
                    float hand=ramp((activeSide-.16f)*3.4f)*ramp(1-Math.abs(v-(wings?.48f:.56f))*2.65f);
                    Y-=waveHand*hand*(wings?.132f:.087f);
                    X+=waveHand*hand*u*.069f;
                }
                vertices[k++]=X*2*dx;
                vertices[k++]=center+(Y*2-1)*dy;
            }
        }
    }
    void draw(android.graphics.Canvas canvas,android.graphics.Paint paint,android.graphics.Bitmap art,float dx,float dy,float center){
        if(rig==null)rig=new PetRig(id);
        if(!rig.active())pose(dx,dy,center);
        canvas.translate(0,center);canvas.scale(wide,tall);canvas.translate(0,-center);
        if(rig.active()){
            canvas.save();
            canvas.translate(-dx,center-dy);canvas.scale(dx/128f,dy/128f);
            rig.draw(canvas,paint,art,localTime,Math.max(energy,response),waveHand);
            canvas.restore();
        }else canvas.drawBitmapMesh(art,N,N,vertices,0,null,0,paint);
        if(mood==Mood.SAD||mood==Mood.YAWN||mood==Mood.BRIGHT||mood==Mood.FULL||mood==Mood.CHARGE){
            int[] a=FaceArt.marks(id);
            canvas.save();canvas.translate(-dx,center-dy);canvas.scale(dx/64,dy/64);
            if(mood==Mood.SAD){
                for(int eye=0;eye<4;eye+=2){
                    float f=(seconds*.69f+eye*.24f)%1;
                    canvas.save();canvas.translate(a[eye]+(eye==0?-2:2),a[eye+1]+6+16*f*f);
                    FaceArt.drop(canvas,paint,.88f*sin(3.14159f*f));canvas.restore();
                }
            }else if(mood==Mood.YAWN){
                float puff=.55f+.45f*sin(seconds*1.48f);
                paint.setColor(0xff621e40);
                if(a[6]>0)canvas.drawOval(a[4]-a[6]*.52f,a[5]-puff*a[6]*.85f,a[4]+a[6]*.52f,a[5]+puff*a[6]*.42f,paint);
            }else{
                for(int eye=0;eye<4;eye+=2){
                    float flash=Math.max(0,sin(seconds*3.3f+eye*.6f));
                    float r=flash*(mood==Mood.FULL?5:3.4f);
                    canvas.save();canvas.translate(a[eye]+(eye==0?-5:5),a[eye+1]-4);
                    canvas.rotate(24*flash);
                    paint.setColor(0xfffff4a9);canvas.drawCircle(0,0,r*.43f,paint);
                    paint.setColor(0xffffffff);canvas.drawOval(-r,-r*.19f,r,r*.19f,paint);
                    canvas.drawOval(-r*.19f,-r,r*.19f,r,paint);canvas.restore();
                }
            }
            canvas.restore();paint.setColor(0xffffffff);
        }
    }
}

// Joint coordinates are in the source illustration's 256-unit square.
// Only the moving limbs are cut out. The torso is never stretched with a wing.
final class PetRig {
    private static final int PAW=0, WING=1, EAR=2, HEAD=3, FOOT=4;
    private static final class Joint {
        final Path cut=new Path();
        final float x,y,side;
        final int type;
        Joint(int type,float x,float y,float... points){
            this.x=x;this.y=y;this.type=type;side=x<128?-1:1;
            cut.moveTo(points[0],points[1]);
            for(int i=2;i<points.length;i+=2)cut.lineTo(points[i],points[i+1]);
            cut.close();
        }
    }
    private final java.util.ArrayList<Joint> joints=new java.util.ArrayList<>();
    private final RectF bounds=new RectF(0,0,256,256);
    private final Path bell=new Path(),strand=new Path();
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int id;
    private final boolean jelly;
    private final int[] colors={0xff80f4ff,0xffffa1ef,0xffbca7ff,0xffffc0ed,0xff86ebff,0xffffabe2,0xff80f4ff};
    private void add(int type,int x,int y,float... p){joints.add(new Joint(type,x,y,p));}
    PetRig(int id){
        this.id=id;
        jelly=id==60;
        switch(id){
            case 56: // Chef gloves and sneakers
                add(PAW,43,153,0,96,39,96,41,123,47,130,49,145,41,155,27,169,0,169);
                add(PAW,206,152,210,98,256,98,256,170,219,169,202,152,198,141,202,130,209,123);
                add(FOOT,94,219,32,219,117,219,117,256,32,256);
                add(FOOT,148,219,122,219,194,219,194,256,122,256);
                break;
            case 52:
                add(PAW,57,154,27,119,43,117,58,134,62,151,53,163,27,162);
                add(PAW,193,154,186,151,191,130,204,117,236,118,236,164,201,162);
                break;
            case 65:
                add(PAW,102,164,54,145,62,136,70,139,76,132,84,134,90,143,102,151,95,166,86,174,71,164,56,155);
                add(FOOT,109,214,84,218,95,212,121,218,120,256,75,256,75,228);
                add(FOOT,149,214,132,217,154,213,176,226,180,256,133,256);
                break;
            case 85:
                add(WING,96,172,0,133,64,132,74,152,91,162,111,168,96,189,81,202,80,225,0,225);
                add(WING,184,165,174,161,192,151,204,130,256,131,256,220,188,220,182,193,174,177);
                break;
            case 49:
                add(WING,95,157,8,126,68,126,82,137,93,145,100,147,97,162,83,164,70,177,58,173,48,181,43,188,40,174,29,172,14,178);
                add(WING,175,155,165,143,176,140,189,127,256,124,256,189,187,186,177,164);
                break;
            case 27:
                add(EAR,54,69,0,47,52,49,60,76,62,98,56,119,53,139,45,153,0,161);
                add(EAR,200,69,201,50,256,47,256,166,207,152,198,134,195,114,192,96,196,79);
                break;
            case 12:
                add(HEAD,128,155,0,0,256,0,256,155,201,156,179,169,157,166,138,162,117,164,98,158,86,166,52,168,0,164);
                break;
            case 60:
                bell.moveTo(0,0);bell.lineTo(256,0);bell.lineTo(256,119);
                bell.lineTo(212,119);bell.quadTo(199,126,186,114);
                bell.quadTo(170,131,148,116);bell.quadTo(132,109,119,120);
                bell.quadTo(102,129,86,116);bell.quadTo(71,126,60,119);
                bell.lineTo(0,119);bell.close();break;
            case 0: case 1: case 2: case 3: case 4: case 5: case 6: case 7: case 8: case 9: case 11:
                // Hold the battery and paws still while the head looks around.
                int h=id==2?173:id==3?154:id==5?155:id==7?154:id==8?150:id==9?154:id==11?148:165;
                int l=id==2?41:id==3?75:id==6?46:id==7?41:id==11?59:92;
                int r=id==2?205:id==7?222:245;
                add(HEAD,128,h,0,0,256,0,256,h-20,r,h-20,r-8,h-30,r-28,h-32,r-45,h-22,r-50,h-7,l+61,h-4,l+49,h-19,l+31,h-24,l+13,h-20,l,h-5,0,h-5);
                break;
            case 10:
                add(HEAD,132,133,0,0,256,0,256,76,209,87,174,102,141,116,117,128,86,134,0,135);break;
            default:break;
        }
    }
    boolean active(){return jelly||!joints.isEmpty();}
    private static float s(float v){return (float)Math.sin(v);}
    private static float pulse(float t,float center,float half){
        float p=Math.max(0,1-Math.abs(t-center)/half);
        return p*p*(3-2*p);
    }
    void draw(Canvas c,Paint p,Bitmap art,float time,float energy,float hand){
        if(jelly){swim(c,p,art,time,energy);return;}
        float loop=(time+id*.37f)%7.9f;
        float watch=pulse(loop,1.4f,1.25f)-.84f*pulse(loop,4.7f,1.65f);
        float wave=pulse(loop,1.45f,1.42f)+.72f*pulse(loop,5.6f,.99f);
        float flap=s(time*8.1f+.48f*s(time*2.7f));
        float glide=.98f-.81f*pulse(loop,4.3f,1.46f);
        c.save();
        for(int i=0;i<joints.size();i++)c.clipOutPath(joints.get(i).cut);
        c.drawBitmap(art,null,bounds,p);c.restore();
        for(int i=0;i<joints.size();i++){
            Joint j=joints.get(i);
            float side=j.side,angle=0,scale=1,dy=0;
            switch(j.type){
                case PAW:
                    float hi=side<0?wave:pulse(loop,3.3f,1.16f);
                    angle=-side*Math.min(32,4*s(time*3.3f)+hi*(16+18*s(time*12+side)) + hand*24)*(id==65?.52f:1);break;
                case FOOT:
                    angle=side*(id==65?10*s(time*3.5f+side):13*pulse(loop,side<0?2.7f:3.18f,.35f));break;
                case WING:
                    angle=-side*(glide*flap*22+hand*12);
                    scale=1-.21f*glide*(1-s(time*8.1f-.63f))*.5f;break;
                case EAR:
                    angle=-side*(2+2*s(time*2+side)+pulse(loop,side<0?2.1f:2.34f,.7f)*(7+6*s(time*13+side))+hand*7);break;
                case HEAD:
                    angle=watch*(id<12?2.5f:4.5f)+1.2f*s(time*2.1f)+hand*4;
                    dy=-1.8f*(1+s(time*2.1f));break;
                default:break;
            }
            if(j.type==EAR){
                brush.setStyle(Paint.Style.FILL);
                brush.setColor(0xff873e25);
                c.drawOval(j.x-8,64,j.x+8,130,brush);
            }
            // Keep a narrow strip of the original joint behind the rotating limb.
            c.save();
            if(j.type==HEAD){
                c.clipRect(0,j.y-36,256,j.y+6);
            }else{
                float radius=j.type==EAR?23:15;
                c.clipRect(j.x-radius,j.y-radius,j.x+radius,j.y+radius);
            }
            c.clipPath(j.cut);c.drawBitmap(art,null,bounds,p);c.restore();
            c.save();c.translate(0,dy*energy);c.rotate(angle*energy,j.x,j.y);
            c.scale(1+(scale-1)*energy,1,j.x,j.y);c.clipPath(j.cut);
            c.drawBitmap(art,null,bounds,p);c.restore();
        }
    }
    private void swim(Canvas c,Paint p,Bitmap art,float t,float energy){
        // Seven independent chains. Each segment follows the preceding one at fixed length.
        float phase=t*3.15f+.33f*s(t*3.15f);
        brush.setStyle(Paint.Style.STROKE);brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setStrokeJoin(Paint.Join.ROUND);
        for(int i=0;i<7;i++){
            float side=(i-3)/3f,x=128+side*60,y=101;
            strand.rewind();strand.moveTo(x,y);
            for(int k=0;k<18;k++){
                float u=k/17f;
                float a=side*(.44f-.31f*u)+(.15f+.52f*energy)*s(phase-5.4f*u+i*1.35f)
                    +.22f*s(9*u+i*2-t*1.6f);
                float len=8.4f-2.3f*Math.abs(side);
                x+=len*s(a);y+=len*(float)Math.cos(a);
                strand.lineTo(x,y);
            }
            brush.setStrokeWidth(i%2==0?12:17);brush.setColor(0x885f277c);c.drawPath(strand,brush);
            brush.setStrokeWidth(i%2==0?9:14);brush.setColor(colors[i]);c.drawPath(strand,brush);
            brush.setStrokeWidth(2.6f);brush.setColor(0xbaffffff);c.drawPath(strand,brush);
            brush.setStyle(Paint.Style.FILL);brush.setColor(colors[i]);c.drawCircle(x,y,5,brush);
            brush.setColor(0xfffffde6);c.drawCircle(x-1,y-1,2,brush);brush.setStyle(Paint.Style.STROKE);
        }
        c.save();c.clipPath(bell);c.drawBitmap(art,null,bounds,p);c.restore();
    }
}
