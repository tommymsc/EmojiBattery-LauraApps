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
    private final boolean wings,streamers,wave,rest,swimmer;
    final PetDynamics dynamics;
    private float localTime;
    private PetRig rig;
    private Sapphire sapphire;
    private LiveFace liveFace;
    private Bitmap original,expressive;
    private Mood drawnMood;
    private Bitmap expression(Bitmap source){
        if(original!=source||drawnMood!=mood){
            original=source;drawnMood=mood;
            expressive=FaceArt.express(source,id,mood);
        }
        return expressive;
    }
    private boolean planted(){return id<39||id==52||id==56||id==82||id==83||id==84||id==86||id==88||id==90||id==91||id>=94;}
    private void settle(){
        // Keep a grounded stance between gestures. Flight and swimming keep their lift.
        float restBeat=.5f+.5f*sin(localTime*1.17f+id*.72f);
        float drive=.38f+.62f*restBeat*restBeat;
        boolean floor=planted();
        float breath=sin(localTime*2.13f+.22f*sin(localTime*.91f)+id);
        x*=floor?.04f:drive*.46f;
        y*=floor?.05f:(kind==HOP||kind==BOUNCE?.87f:.61f);
        angle*=floor?.04f:.26f*drive;
        wide=1+(wide-1)*(floor?.04f:.32f);
        tall=1+(tall-1)*(floor?.04f:.32f);
        if(!floor){tall+=.012f*breath;wide-=.005f*breath;}
        if(kind==FLY&&!floor)y+=5*sin(localTime*8.1f-.85f);
        if(id==60)y+=11*sin(localTime*3.15f-.7f);
    }
    MascotMotion(int theme){
        int index=ThemeCatalog.newIndex(theme);
        id=FaceArt.index(theme);
        dynamics=new PetDynamics(id);
        String name=index<0?"":ThemeCatalog.NEW_MASCOTS[index];
        wings=id==6||name.matches(".*(bat|dragon|fairy|phoenix|cupid).*");
        streamers=name.matches(".*(octopus|jellyfish|ghost|comet).*");
        rest=id==9||name.matches(".*(sleepy|moon).*");
        swimmer=name.startsWith("aquatic_")||id==8;
        wave=name.matches(".*(wave|alien|burger|pizza|wizard|penguin|astronaut).*");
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
                float shake=sin(t*24);
                x+=11*weight*shake;y-=35*weight*Math.abs(wobble);
                angle+=weight*5*shake;wide+=.053f*wobble*weight;tall-=.044f*wobble*weight;
                waveHand=weight*(.5f+.5f*shake);break;
            case STROKE:
                angle+=lean*8*arc;x+=lean*33*arc;y-=14*arc;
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
                angle+=direction*lift*6*sin(hello*11.42f);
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
        dynamics.frame(ms,localTime,mood,energy,response);
        y-=dynamics.lift;
        angle+=dynamics.tilt;
        waveHand=Math.max(waveHand,dynamics.reach);
    }
    private static float jump(float f,float start,float duration){
        float u=Math.max(0,Math.min(1,(f-start)/duration));
        return 4*u*(1-u);
    }
    void sample(long ms){
        seconds=ms*.001f;
        localTime=dynamics.limbTime=seconds;
        float f=(ms%period)/(float)period;
        float t=f*6.2831853f;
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
    void draw(android.graphics.Canvas canvas,android.graphics.Paint paint,android.graphics.Bitmap art,float dx,float dy,float center){
        Bitmap source=art;
        art=expression(source);
        if(id==91){
            if(sapphire==null)sapphire=new Sapphire();
            canvas.save();canvas.translate(-dx,center-dy);canvas.scale(dx/256f,dy/256f);
            sapphire.draw(canvas,art,localTime,Math.max(energy,response),waveHand,mood==Mood.ASLEEP);
            canvas.restore();return;
        }
        if(rig==null)rig=new PetRig(id);
        paint.setFilterBitmap(true);
        // Keep the illustrated outline at a fixed aspect ratio, including jump and low battery.
        {
            canvas.save();
            canvas.translate(-dx,center-dy);canvas.scale(dx/128f,dy/128f);
            rig.draw(canvas,paint,art,dynamics.limbTime,Math.max(energy,response),waveHand,mood);
            canvas.restore();
        }
        if(mood!=Mood.ASLEEP){
            int[] a=FaceArt.marks(id);
            canvas.save();canvas.translate(-dx,center-dy);canvas.scale(dx/64,dy/64);
            JointMotion face=rig.skin;
            canvas.translate(face.faceX,face.faceY);canvas.rotate(face.faceAngle,face.neckX,face.neckY);
            if(liveFace==null)liveFace=new LiveFace(id);
            liveFace.look(dynamics.gazeX,dynamics.gazeY);
            liveFace.draw(canvas,source,mood,localTime,action,response);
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
    private static final int PAW=0, WING=1, EAR=2, FOOT=4;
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
    final JointMotion skin;
    private final int[] colors={0xff80f4ff,0xffffa1ef,0xffbca7ff,0xffffc0ed,0xff86ebff,0xffffabe2,0xff80f4ff};
    private void add(int type,int x,int y,float... p){joints.add(new Joint(type,x,y,p));}
    PetRig(int id){
        this.id=id;
        jelly=id==60;
        skin=new JointMotion(id);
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
            case 60:
                bell.moveTo(0,0);bell.lineTo(256,0);bell.lineTo(256,119);
                bell.lineTo(212,119);bell.quadTo(199,126,186,114);
                bell.quadTo(170,131,148,116);bell.quadTo(132,109,119,120);
                bell.quadTo(102,129,86,116);bell.quadTo(71,126,60,119);
                bell.lineTo(0,119);bell.close();break;
            default:break;
        }
    }

    private static float s(float v){return (float)Math.sin(v);}
    private static float pulse(float t,float center,float half){
        float p=Math.max(0,1-Math.abs(t-center)/half);
        return p*p*(3-2*p);
    }
    void draw(Canvas c,Paint p,Bitmap art,float time,float energy,float hand,Mood mood){
        skin.update(time,energy,hand,mood);
        if(!jelly&&joints.isEmpty()){skin.render(c,p,art);return;}
        if(jelly){swim(c,p,art,time,energy);return;}
        float loop=(time+id*.37f)%7.9f;
        float wave=pulse(loop,1.45f,1.42f)+.72f*pulse(loop,5.6f,.99f);
        float glide=.98f-.81f*pulse(loop,4.3f,1.46f);
        c.save();
        for(int i=0;i<joints.size();i++)c.clipOutPath(joints.get(i).cut);
        skin.render(c,p,art);c.restore();
        for(int i=0;i<joints.size();i++){
            Joint j=joints.get(i);
            float side=j.side,angle=0,scale=1,dy=0;
            switch(j.type){
                case PAW:
                    float hi=side<0?wave:pulse(loop,3.3f,1.16f);
                    dy=-hand*(side<0?3:1.5f);
                    angle=-side*Math.min(27,4*s(time*3.3f)+hi*(16+18*s(time*12+side)) + hand*24)*(id==65?.52f:1);break;
                case FOOT:
                    angle=side*(id==65?10*s(time*3.5f+side):13*pulse(loop,side<0?2.7f:3.18f,.35f));break;
                case WING:
                    float stroke=s(time*8.1f+.48f*s(time*2.7f)+.06f*side);
                    angle=-side*(glide*stroke*18+hand*12);
                    dy=glide*1.2f*s(time*8.1f-.6f);
                    scale=1;break;
                case EAR:
                    angle=-side*(2+2*s(time*2+side)+pulse(loop,side<0?2.1f:2.34f,.7f)*(7+6*s(time*13+side))+hand*7);break;
                default:break;
            }
            if(j.type==EAR){
                brush.setStyle(Paint.Style.FILL);
                brush.setColor(0xff873e25);
                c.drawOval(j.x-8,64,j.x+8,130,brush);
            }
            // Keep a narrow strip of the original joint behind the rotating limb.
            c.save();
            {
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
        float phase=t*2.86f+.24f*s(t*2.86f);
        brush.setStyle(Paint.Style.STROKE);brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setStrokeJoin(Paint.Join.ROUND);
        for(int i=0;i<7;i++){
            float side=(i-3)/3f,x=128+side*60,y=101;
            strand.rewind();strand.moveTo(x,y);
            for(int k=0;k<18;k++){
                float u=k/17f;
                float a=side*(.44f-.31f*u)+(.14f+.46f*energy)*s(phase-5.4f*u+i*1.35f)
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
        c.save();c.clipPath(bell);skin.render(c,p,art);c.restore();
    }
}

// Local skeleton in the same 128-unit coordinates as FaceArt. Bind once per
// character. Every bone stores only the vertex indices inside its influence.
final class JointMotion {
    static final int N=40;
    private static final int NECK=0,TIP=1,TAIL=2,ARM=3,FOOT=4,FLAP=5,FIN=6,
            PROP=9,FROND=10,TRAIL=11,BEAT=12;
    private final int id;
    private final float[] base=new float[2*(N+1)*(N+1)];
    private final float[] xy=new float[base.length];
    private final java.util.ArrayList<Bone> bones=new java.util.ArrayList<>();
    private final int[] marks;
    float faceAngle,faceX,faceY,neckX,neckY;
    private static float smooth(float u){
        u=Math.max(0,Math.min(1,u));return u*u*(3-2*u);
    }
    private static float sin(float a){return (float)Math.sin(a);}
    private static float pulse(float t,float mid,float width){return smooth(1-Math.abs(t-mid)/width);}
    private final class Bone {
        final int type;
        final float x,y,amount,lag;
        final int[] indices;
        final float[] weights;
        Bone(int type,float x,float y,float cx,float cy,float rx,float ry,float amount,float lag){
            this.type=type;this.x=x;this.y=y;this.amount=amount;this.lag=lag;
            int x0=Math.max(0,(int)((cx-rx)*N/128)),x1=Math.min(N,(int)((cx+rx)*N/128));
            int y0=Math.max(0,(int)((cy-ry)*N/128)),y1=Math.min(N,(int)((cy+ry)*N/128));
            int capacity=(x1-x0+1)*(y1-y0+1);
            int[] idx=new int[capacity];float[] w=new float[capacity];int n=0;
            for(int j=y0;j<=y1;j++)for(int i=x0;i<=x1;i++){
                int k=2*(j*(N+1)+i);
                float u=(base[k]-cx)/rx,v=(base[k+1]-cy)/ry;
                float d=u*u+v*v;
                if(d>=1)continue;
                idx[n]=k;
                float gain=1;
                // Keep wrist and prop motion within the illustrated shoulder and facial clearance.
                if(type==ARM)gain=(id==23||id==43||id==46)?.55f:.72f;
                if(type==PROP||type==TIP)gain=(id==36||id==84||id==87)?.59f:.83f;
                if(type==FLAP&&(id==93||id==51))gain=.56f;
                if(type==PROP&&id==51)gain=.56f;
                if(type==TAIL&&id==72)gain=.78f;
                // The eyes, cheeks and mouth share ONE rigid transform. Blend only
                // across the collar and at the roots of the appendages.
                float px=base[k],py=base[k+1];
                float left=marks[0],right=marks[2];
                float top=Math.min(marks[1],marks[3]),bottom=Math.max(marks[5],Math.max(marks[1],marks[3]));
                float ex=Math.max(0,Math.max(left-px,px-right)),ey=Math.max(0,Math.max(top-py,py-bottom));
                float clearance=smooth(((float)Math.sqrt(ex*ex+ey*ey)-11f)/19f);
                float neckWeight=smooth((y+11-py)/31f);
                float weight=type==NECK?1-clearance*(1-neckWeight):gain*smooth(1-d)*clearance;
                w[n++]=weight;
            }
            indices=java.util.Arrays.copyOf(idx,n);weights=java.util.Arrays.copyOf(w,n);
        }
        void move(float angle,float tx,float ty,float sx,float sy,float curve){
            float a=angle*.017453293f,cs=(float)Math.cos(a),sn=sin(a);
            float xx=cs*sx-1,yy=cs*sy-1,xs=-sn*sy,ys=sn*sx;
            for(int i=0;i<indices.length;i++){
                int k=indices[i];
                float u=base[k]-x,v=base[k+1]-y,w=weights[i];
                xy[k]+=w*(tx+xx*u+xs*v);
                xy[k+1]+=w*(ty+ys*u+yy*v+curve*u*u);
            }
        }
    }
    private void bind(int kind,float x,float y,float cx,float cy,float rx,float ry,float amp,float lag){
        bones.add(new Bone(kind,x,y,cx,cy,rx,ry,amp,lag));
    }
    private void neck(int x,int y){
        neckX=x;neckY=y;
        bind(NECK,x,y,64,64,100,100,1,0);
    }
    private void tip(int x,int y){bind(TIP,x,y+18,x,y,21,22,1,x<64?0:.22f);}
    private void tail(int x,int y,int tx,int ty){bind(TAIL,x,y,tx,ty,26,29,1,0);}
    private void paw(int x,int y,int tx,int ty){bind(ARM,x,y,tx,ty,21,21,1,tx<64?0:2.5f);}
    private void feet(int x,int right,int y){
        bind(FOOT,x+4,y-14,x,y,20,18,-1,0);
        bind(FOOT,right-4,y-14,right,y,20,18,1,.43f);
    }
    private void wings(int l,int r,int y){
        bind(FLAP,l,y,l-23,y-8,32,36,1,0);
        bind(FLAP,r,y,r+23,y-8,32,36,-1,.055f);
    }
    private void fin(int x,int y,int tx,int ty){bind(FIN,x,y,tx,ty,27,25,1,tx*.019f);}
    private void prop(int x,int y,int tx,int ty){bind(PROP,x,y,tx,ty,24,24,1,tx*.02f);}
    private void leaf(int x,int y){bind(FROND,x,y+18,x,y,33,23,1,0);}
    private void stream(int x,int y,int tx,int ty,int n){
        for(int i=0;i<n;i++){
            float k=(i+1f)/n;
            float a=x+(tx-x)*k,b=y+(ty-y)*k;
            bind(TRAIL,a,b,a,b,18,22,k,1.2f*i+x*.079f);
        }
    }
    private void beat(int x,int y,int radius){bind(BEAT,x,y,x,y,radius,radius,1,0);}
    JointMotion(int id){
        this.id=id;marks=FaceArt.marks(id);
        for(int j=0,k=0;j<=N;j++)for(int i=0;i<=N;i++){
            base[k++]=128f*i/N;base[k++]=128f*j/N;
        }
        switch(id){
            // Atlas: leave the battery and the paws resting on it in place.
            case 0:neck(82,106);tip(100,15);tail(35,107,19,98);break;
            case 1:neck(65,104);tip(89,21);prop(77,75,108,61);break;
            case 2:neck(64,112);tip(40,17);tip(90,19);break;
            case 3:neck(71,99);tail(32,91,17,107);bind(TIP,31,33,18,59,25,31,1,0);break;
            case 4:neck(78,104);tip(96,19);stream(31,41,18,102,3);break;
            case 5:neck(76,99);prop(31,76,10,71);break;
            case 6:neck(59,98);wings(31,101,64);tail(106,107,119,92);break;
            case 7:neck(60,96);tail(98,95,115,90);break;
            case 8:neck(82,99);tail(40,98,14,89);fin(42,49,20,41);fin(103,39,116,30);break;
            case 9:neck(71,100);tip(35,52);tip(106,50);break;
            case 10:neck(76,81);feet(67,104,107);break;
            case 11:neck(67,97);leaf(63,17);fin(35,87,17,74);break;
            // Kittens and puppies. Different hat, bow, collar and tail clearance.
            case 12:neck(63,82);tip(28,27);tail(91,100,105,89);break;
            case 13:neck(61,83);tip(29,22);tail(91,98,109,92);break;
            case 14:neck(64,79);tip(100,26);prop(63,29,65,14);break;
            case 15:neck(63,79);prop(103,43,114,22);tail(90,101,109,86);break;
            case 16:neck(61,76);prop(104,35,111,55);beat(75,94,21);break;
            case 17:neck(63,83);tail(93,101,109,93);tip(27,28);break;
            case 18:neck(63,82);tip(22,25);tail(89,103,105,88);break;
            case 19:neck(64,78);tip(97,21);tail(92,104,105,90);break;
            case 20:neck(65,79);paw(89,81,99,66);tip(95,19);break;
            case 21:neck(68,80);tail(39,110,24,91);tip(89,17);break;
            case 22:neck(53,85);prop(94,39,114,51);tail(83,105,102,91);break;
            case 23:neck(69,75);paw(85,83,99,64);feet(51,81,114);break;
            case 24:neck(67,84);tip(89,12);tip(29,26);break;
            case 25:neck(69,81);paw(83,78,92,61);tip(92,23);break;
            case 26:neck(66,78);prop(64,28,67,13);feet(41,93,112);break;
            case 27:tail(92,98,109,85);break;
            case 28:neck(62,78);bind(TIP,30,38,15,60,22,32,1,0);break;
            case 29:neck(64,79);bind(TIP,98,38,107,63,21,27,1,0);prop(63,28,64,11);break;
            case 30:neck(64,75);bind(TIP,29,36,14,53,24,27,1,0);bind(TIP,94,36,111,53,24,27,1,.2f);break;
            case 31:neck(59,83);prop(96,28,109,43);beat(77,90,22);break;
            case 32:neck(63,81);bind(TIP,29,35,15,53,21,25,1,0);bind(TIP,98,36,113,53,21,25,1,.22f);break;
            case 33:neck(64,77);paw(43,82,28,75);paw(86,81,103,72);break;
            case 34:neck(63,73);paw(89,80,108,66);feet(39,96,108);break;
            case 35:neck(65,76);paw(91,75,111,62);beat(37,90,17);break;
            case 36:neck(65,79);tip(18,45);prop(66,93,93,70);break;
            case 37:neck(63,76);prop(89,81,105,67);feet(40,94,109);break;
            case 38:neck(71,76);tail(42,101,19,87);paw(84,76,99,68);break;
            case 39:leaf(74,19);paw(93,71,105,59);beat(65,84,21);break;
            case 40:leaf(81,26);feet(48,70,111);break;
            case 41:leaf(69,21);paw(101,73,110,64);feet(42,84,110);break;
            case 42:leaf(67,19);beat(72,95,19);break;
            case 43:leaf(63,25);paw(93,87,100,77);break;
            case 44:leaf(59,28);paw(31,92,16,89);feet(43,83,112);break;
            case 45:leaf(79,17);paw(99,84,112,70);feet(40,78,112);break;
            case 46:paw(89,82,105,60);stream(60,83,47,116,3);break;
            case 47:neck(71,79);tail(86,102,112,105);tip(47,24);break;
            case 48:prop(90,70,111,41);paw(39,77,24,63);break;
            case 49:tail(39,103,17,92);break;
            case 50:wings(42,96,70);stream(62,82,48,114,3);break;
            case 51:wings(43,84,62);prop(90,68,110,39);break;
            case 52:feet(40,81,114);break;
            case 53:prop(69,27,79,10);feet(47,73,113);break;
            case 54:paw(25,75,15,60);paw(97,76,111,63);feet(43,80,112);break;
            case 55:prop(70,44,79,12);paw(91,90,102,82);break;
            case 56:prop(72,30,78,16);break;
            case 57:prop(35,97,22,80);leaf(76,27);break;
            case 58:prop(96,95,114,57);feet(53,81,107);break;
            case 59:fin(57,76,32,90);fin(73,68,95,68);tail(42,90,37,107);break;
            case 60:prop(82,28,91,19);break;
            case 61:stream(47,75,16,90,3);stream(79,71,112,95,3);stream(61,77,69,118,3);break;
            case 62:fin(90,69,111,69);tail(46,94,31,110);break;
            case 63:fin(86,69,111,61);fin(51,86,48,104);break;
            case 64:fin(63,78,43,105);fin(88,74,109,88);break;
            case 65:tip(42,16);tip(89,16);break;
            case 66:paw(36,78,20,70);paw(88,80,106,71);feet(48,78,116);break;
            case 67:stream(57,74,107,27,4);break;
            case 68:prop(69,84,66,111);prop(88,32,93,49);break;
            case 69:prop(76,38,96,24);feet(48,82,106);break;
            case 70:stream(64,87,64,114,3);fin(45,79,27,91);break;
            case 71:paw(89,72,107,65);feet(48,80,110);break;
            case 72:wings(26,103,73);tail(20,52,29,18);break;
            case 73:beat(62,93,26);break;
            case 74:paw(36,90,28,96);paw(92,91,99,96);break;
            case 75:feet(48,80,107);prop(93,41,111,28);break;
            case 76:prop(89,43,104,33);beat(79,102,20);break;
            case 77:paw(28,82,22,76);paw(96,80,107,75);feet(47,80,108);break;
            case 78:beat(63,84,45);prop(35,55,20,48);break;
            case 79:leaf(63,25);fin(90,64,111,51);fin(37,67,16,56);break;
            case 80:bind(FROND,61,50,65,25,36,26,1,0);beat(64,94,30);break;
            case 81:bind(FROND,58,46,56,26,20,30,1,0);fin(81,62,94,51);break;
            case 82:neck(76,82);tail(45,103,24,92);prop(39,34,25,50);break;
            case 83:neck(67,78);tip(39,22);tip(97,26);break;
            case 84:prop(57,80,24,61);feet(43,79,110);break;
            case 85:tip(101,25);break;
            case 86:prop(55,55,39,28);beat(35,101,19);break;
            case 87:prop(64,74,84,57);stream(51,79,29,104,3);break;
            case 88:bind(TIP,90,35,109,55,22,30,1,0);beat(75,89,26);break;
            case 89:bind(FLAP,46,68,23,58,27,29,1,0);prop(88,64,95,44);break;
            case 90:tail(37,95,22,99);prop(79,69,96,34);break;
            case 91:wings(35,95,73);tip(74,17);break;
            case 92:neck(78,66);tail(33,81,16,91);feet(56,85,100);break;
            case 93:wings(51,94,62);stream(49,84,27,115,4);break;
            case 94:neck(64,86);tip(34,16);tip(94,16);feet(48,80,111);break;
            case 95:neck(64,88);paw(47,94,41,92);paw(80,94,85,92);break;
            default:throw new IllegalArgumentException("Missing pet rig "+id);
        }

    }
    void update(float time,float energy,float hand,Mood mood){
        System.arraycopy(base,0,xy,0,base.length);
        float t=time*(.94f+(id%11)*.013f);
        PetDynamics.Style style=PetDynamics.styleOf(id);
        float cycle=(t+id*.59f)%9.6f,breath=sin(t*2.1f+id+.21f*sin(t*.89f));
        float look=pulse(cycle,1.6f,1.23f)-.82f*pulse(cycle,5.84f,1.62f);
        float talk=pulse(cycle,2.14f,.82f)+pulse(cycle,6.61f,.52f);
        float flight=t*8.1f+.48f*sin(t*2.7f),glide=1-.86f*pulse(cycle,4.3f,1.4f);
        float floatTime=t*3.13f+.32f*sin(t*1.57f);
        faceAngle=faceX=faceY=0;
        for(int i=0;i<bones.size();i++){
            Bone b=bones.get(i);
            float sign=b.x<64?-1:1,phase=t-b.lag;
            float angle=0,tx=0,ty=0,sx=1,sy=1,curve=0;
            switch(b.type){
                case NECK:
                    angle=2.7f*look+1.1f*breath+1.15f*hand;
                    ty=-1.45f*breath-.65f*talk;tx=1.1f*look;
                    faceAngle=angle*energy;faceX=tx*energy;faceY=ty*energy;break;
                case TIP:
                    float twitch=pulse(cycle,2.12f+b.lag,.55f)+.72f*pulse(cycle,7.19f+b.lag,.7f);
                    angle=sign*(3*sin(phase*2.07f)+twitch*(6+6*sin(phase*15))+4*hand);
                    if(style==PetDynamics.Style.EAGER)angle+=sign*1.4f*sin(phase*8.4f);
                    ty=-1.25f*twitch;break;
                case TAIL:
                    float wag=style==PetDynamics.Style.EAGER?6.6f:style==PetDynamics.Style.SWIM?3.13f:3.2f;
                    angle=(8+2*hand)*sin(t*wag+.75f*sin(t*1.6f))+5*look;
                    ty=1.9f*sin(t*wag-1);break;
                case ARM:
                    float hi=pulse(cycle,1.54f+b.lag,1.47f)+.6f*pulse(cycle,6.5f+b.lag*.32f,.92f);
                    angle=-sign*(3.3f*sin(phase*2.2f)+hi*(6+5*sin(phase*11.3f))+hand*4);
                    ty=-1.9f*hi-.85f*breath-.92f*hand;break;
                case FOOT:
                    float kick=pulse(cycle,2.9f+b.lag,.45f)+pulse(cycle,7.52f+b.lag,.44f);
                    angle=b.amount*(5.4f*sin(phase*3.5f)+10*kick);ty=-2.3f*kick;break;
                case FLAP:
                    float flap=sin(flight-b.lag+.16f*hand);
                    angle=b.amount*(12*glide*flap+4*hand);break;
                case FIN:
                    angle=sign*(8+2*hand)*sin(floatTime-b.lag);ty=1.86f*sin(floatTime-b.lag-.84f);break;
                case PROP:
                    angle=4.7f*sin(phase*2.35f)+3.2f*look;ty=-1.14f*breath;break;
                case FROND:
                    angle=7*sin(phase*2.35f)+3.2f*sin(phase*4.7f+.31f);ty=-1.3f*breath;break;
                case TRAIL:
                    tx=3.6f*b.amount*sin(floatTime-b.lag);
                    ty=2.25f*b.amount*sin(floatTime-b.lag-1.37f);break;
                case BEAT:
                    float f=(t+id*.11f)%1.64f;
                    sx=sy=1+.025f*breath+.053f*pulse(f,.32f,.23f)+.036f*pulse(f,.63f,.19f);
                    ty=-1.35f*breath;break;
                default:break;
            }
            b.move(angle*energy,tx*energy,ty*energy,1+(sx-1)*energy,1+(sy-1)*energy,curve*energy);
        }
    }
    void render(Canvas c,Paint p,Bitmap art){
        c.save();c.scale(2,2);
        c.drawBitmapMesh(art,N,N,xy,0,null,0,p);
        c.restore();
    }
}
