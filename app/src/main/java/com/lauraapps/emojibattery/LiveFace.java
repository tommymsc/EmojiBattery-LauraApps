package com.lauraapps.emojibattery;

import android.graphics.*;

/** Drawn in head coordinates. Never stretch the source eye or draw over a closed one. */
final class LiveFace {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arc=new Path();
    private final Shader[] lids=new Shader[2];
    private final int id;
    private float gazeX,gazeY;
    void look(float x,float y){gazeX=x;gazeY=y;}
    // Keep catchlights within visible eyes and under the eyelid, including winks.
    private void glint(Canvas c,int side,float blink){
        if((eyes&(1<<side))==0||blink>.58f)return;
        int k=side*2;
        float x=a[k]+r*(.24f*gazeX-.14f),y=a[k+1]+r*(.19f*gazeY-.18f);
        ink.setStyle(Paint.Style.FILL);ink.setColor(Color.WHITE);
        ink.setAlpha((int)(192*(1-blink/.58f)));
        c.drawCircle(x,y,r*.145f,ink);
    }
    private final int[] a;
    private final int eyes;
    private final float tilt,r;
    LiveFace(int id){
        this.id=id;
        a=FaceArt.marks(id);
        tilt=(float)Math.toDegrees(Math.atan2(a[3]-a[1],a[2]-a[0]));
        r=Math.min(11.7f,Math.max(8.6f,(float)Math.hypot(a[2]-a[0],a[3]-a[1])*.34f));
        eyes=openEyes(id);
        ink.setStrokeCap(Paint.Cap.ROUND);
    }
    private static int openEyes(int id){
        switch(id){
            case 2:case 20:case 21:case 25:case 34:case 37:case 38:case 47:case 50:
            case 51:case 53:case 55:case 56:case 59:case 61:case 81:return 1;
            case 7:case 12:case 13:case 14:case 15:case 17:case 18:case 19:
            case 26:case 27:case 28:case 29:case 30:case 32:case 33:case 39:case 40:
            case 41:case 42:case 43:case 44:case 45:case 46:case 49:case 52:case 54:
            case 57:case 60:case 62:case 65:case 66:case 67:case 69:case 70:case 71:
            case 73:case 75:case 82:case 84:case 85:case 87:case 88:case 94:case 95:return 3;
            default:return 0; // lashes, glasses, markings or a foreshortened profile
        }
    }
    private static float ease(float f){
        f=Math.max(0,Math.min(1,f));return f*f*(3-2*f);
    }
    static float blink(float t,int id){
        float phase=t%(6.35f+(id%7)*.21f);
        float first=.86f+(id%6)*.13f;
        return Math.max(close(phase-first),Math.max(close(phase-4.04f),
                id%3==0?close(phase-4.46f):0));
    }
    private static float close(float t){
        return ease((t+.11f)/.095f)*ease((.18f-t)/.145f);
    }
    // Use the fur above the eye, never the pupil or the charging marks.
    private int fur(Bitmap art,int x,int y){
        int total=0,red=0,green=0,blue=0;
        for(int dx=-4;dx<=4;dx+=2){
            int px=Math.max(0,Math.min(127,x+dx));
            int py=Math.max(0,y-Math.round(r)-1);
            int color=art.getPixel(px*art.getWidth()/128,py*art.getHeight()/128);
            if(Color.alpha(color)<210||Color.red(color)+Color.green(color)+Color.blue(color)<220)continue;
            red+=Color.red(color);green+=Color.green(color);blue+=Color.blue(color);total++;
        }
        return total==0?0xffffc5d9:Color.rgb(red/total,green/total,blue/total);
    }
    private void eyelid(Canvas c,Bitmap art,int side,float f){
        if(f<=0||(eyes&(1<<side))==0)return;
        int i=side*2;
        if(lids[side]==null){
            int color=fur(art,a[i],a[i+1]);
            lids[side]=new RadialGradient(0,0,r*1.27f,new int[]{color,color,color&0xffffff},
                    new float[]{0,.76f,1},Shader.TileMode.CLAMP);
        }
        c.save();c.translate(a[i],a[i+1]);c.rotate(tilt);
        float edge=r*(-1.18f+1.28f*f);
        arc.rewind();arc.moveTo(-r*1.26f,edge-r*.22f);
        arc.quadTo(0,edge+r*.39f,r*1.26f,edge-r*.22f);
        arc.lineTo(r*1.3f,-r*1.3f);arc.lineTo(-r*1.3f,-r*1.3f);arc.close();
        ink.setStyle(Paint.Style.FILL);ink.setColor(Color.WHITE);ink.setShader(lids[side]);
        c.drawPath(arc,ink);
        ink.setAlpha((int)(255*ease((f-.45f)/.47f)));
        c.drawCircle(0,0,r*1.27f,ink);ink.setShader(null);
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(2.05f);
        ink.setColor(0xff431937);ink.setAlpha((int)(255*ease(f*3)));
        arc.rewind();arc.moveTo(-r*.79f,edge-r*.09f);
        arc.quadTo(0,edge+r*.37f,r*.79f,edge-r*.09f);c.drawPath(arc,ink);
        c.restore();
    }
    // Some originals are drawn mid-laugh. Let them look up, then smile again.
    private void peek(Canvas c,float t,float response){
        int coat;
        switch(id){
            case 0:case 3:case 5:coat=0xfffffbef;break;
            case 8:coat=0xffffd9e6;break;
            case 11:coat=0xffffe572;break;
            default:return;
        }
        float beat=t%5.3f;
        float open=Math.max(response,ease((beat-.42f)/.19f)*ease((2.48f-beat)/.21f));
        if(open<=0)return;
        for(int i=0;i<=2;i+=2){
            c.save();c.translate(a[i],a[i+1]);c.rotate(tilt);
            ink.setStyle(Paint.Style.FILL);
            ink.setColor(coat);ink.setAlpha((int)(255*open));c.drawOval(-12,-7,12,6,ink);
            c.save();c.clipRect(-10,-9*open,10,8*open);
            float shift=gazeX*2.45f+.32f*(float)Math.sin(3*t);
            c.translate(shift,-1+1.75f*gazeY);
            ink.setColor(0xff38152e);c.drawOval(-7,-8,7,8,ink);
            ink.setColor(0xff993565);c.drawOval(-5,1,5,7,ink);
            ink.setColor(0xffff87b3);c.drawOval(-3,4,3,6.4f,ink);
            ink.setColor(Color.WHITE);c.drawCircle(-2.4f,-3.5f,2.9f,ink);c.drawCircle(3,1,1.25f,ink);
            c.restore();c.restore();
        }
    }
    void draw(Canvas c,Bitmap art,Mood mood,float t,PetGesture action,float response){
        if(mood==Mood.ASLEEP)return;
        if(mood!=Mood.YAWN&&mood!=Mood.SAD)peek(c,t,response);
        float eyeTime=t+.097f*(float)Math.sin(t*.89f+id);
        float f=blink(eyeTime,id);
        float other=blink(eyeTime-.016f,id);
        boolean wink=action==PetGesture.HELLO||action==PetGesture.STROKE;
        float left=Math.max(f,wink?response:0);
        if(mood!=Mood.SAD&&mood!=Mood.YAWN){
            glint(c,0,left);glint(c,1,other);
        }
        eyelid(c,art,0,left);
        eyelid(c,art,1,other);
        if(mood==Mood.SAD||mood==Mood.YAWN)return;
        float beat=(t+.11f*(id%5))%4.9f;
        float smile=Math.max(response,ease((beat-1.25f)/.42f)*ease((2.83f-beat)/.46f));
        if(smile<=0)return;
        ink.setStyle(Paint.Style.FILL);
        for(int i=0;i<=2;i+=2){
            float x=a[i]+(i==0?-6:6),y=a[i+1]+9;
            ink.setColor(0xffff5086);ink.setAlpha((int)(136*smile));
            c.drawOval(x-6,y-3,x+6,y+3,ink);
            ink.setColor(Color.WHITE);ink.setAlpha((int)(225*smile));
            c.drawCircle(x-1.6f,y-.7f,1.05f,ink);c.drawCircle(x+1.4f,y-.7f,.7f,ink);
        }
        if(a[6]==0||id==59||id==64||id==89||id==90||id==92||id==93)return;
        float w=a[6],h=w*(.81f+.13f*(float)Math.sin(10*t));
        c.save();c.translate(a[4],a[5]);c.rotate(tilt);
        arc.rewind();arc.moveTo(-w,-.62f*w);arc.quadTo(0,-.1f*w,w,-.62f*w);
        arc.cubicTo(w,1.65f*h,-w,1.65f*h,-w,-.62f*w);arc.close();
        ink.setColor(0xff51162f);ink.setAlpha((int)(255*smile));c.drawPath(arc,ink);
        ink.setColor(0xffff7396);ink.setAlpha((int)(255*smile));
        c.drawOval(-.56f*w,.11f*h,.56f*w,.88f*h,ink);c.restore();
    }
}
