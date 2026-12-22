package com.lauraapps.emojibattery;

import android.graphics.*;
import static com.lauraapps.emojibattery.MascotMotion.*;

/** Short gestures follow the pet, in the clear space beside its face. */
final class PetAccents {
    private static final int STAR=0,BUBBLE=1,LOVE=2,NOTE=3,SLEEP=4,SPARK=5,LEAF=6;
    private final int base,side;
    private int shape;
    private final float speed;
    private Path path;
    private Paint ink;
    PetAccents(String name,int style,int id){
        side=id%2==0?1:-1;
        speed=1f+(id%7)*.055f;
        if(style==ROCK)shape=SLEEP;
        else if(style==SWIM||style==PULSE||style==AXO||name.contains("boba"))shape=BUBBLE;
        else if(style==HUG||name.contains("princess")||name.contains("strawberry")||name.contains("cotton")||name.contains("bunny")||id==2)shape=LOVE;
        else if(name.startsWith("fruit")||name.contains("leaf")||name.contains("blossom"))shape=LEAF;
        else if(style==FLY||style==DIVE||name.contains("cool"))shape=SPARK;
        else if(style==DANCE||style==HELLO||name.contains("dog")||style==BOUNCE)shape=NOTE;
        else shape=STAR;
        base=shape;
    }
    private static float sinPi(float v){return (float)Math.sin(v*Math.PI);}
    private void setup(){
        ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setStrokeJoin(Paint.Join.ROUND);ink.setStrokeCap(Paint.Cap.ROUND);
        path=new Path();
        switch(shape){
            case LOVE:path.moveTo(0,17);path.cubicTo(-33,-5,-10,-24,0,-10);
                path.cubicTo(10,-24,33,-5,0,17);path.close();break;
            case NOTE:path.addCircle(-9,9,7,Path.Direction.CW);path.addCircle(10,4,7,Path.Direction.CW);
                path.moveTo(-7,10);path.lineTo(-7,-13);path.lineTo(16,-19);path.lineTo(16,4);path.lineTo(12,4);
                path.lineTo(12,-11);path.lineTo(-3,-7);path.lineTo(-3,10);path.close();break;
            case SLEEP:path.moveTo(-11,-12);path.lineTo(11,-12);path.lineTo(-11,12);path.lineTo(11,12);break;
            case SPARK:path.moveTo(4,-20);path.lineTo(-13,3);path.lineTo(-2,3);path.lineTo(-6,19);
                path.lineTo(14,-6);path.lineTo(3,-6);path.close();break;
            case LEAF:path.moveTo(0,17);path.quadTo(-22,0,5,-17);path.quadTo(20,5,0,17);path.close();break;
            case STAR:path.moveTo(0,-21);path.quadTo(2,-3,17,0);path.quadTo(2,3,0,21);
                path.quadTo(-2,3,-17,0);path.quadTo(-2,-3,0,-21);path.close();break;
        }
    }
    void draw(Canvas c,Paint unused,MascotMotion m,float center){
        if(m.action==null&&(m.mood==Mood.SAD||m.mood==Mood.REST))return;
        int style=m.mood==Mood.ASLEEP||m.mood==Mood.YAWN?SLEEP:m.mood==Mood.CHARGE?SPARK:
            m.mood==Mood.FULL||m.mood==Mood.BRIGHT?STAR:base;
        if(m.action!=null)switch(m.action){
            case LOVE:case STROKE:style=LOVE;break;
            case JUMP:style=STAR;break;
            case TICKLE:style=NOTE;break;
            default:style=base==SLEEP?STAR:base;
        }
        if(ink==null||style!=shape){shape=style;setup();}
        if(m.burst>=0){
            ink.setStyle(Paint.Style.FILL);
            for(int i=0;i<36;i++){
                float t=(m.burst-.16f*(i%6)/5f)*1.2f;
                if(t<0||t>=1)continue;
                float x=(i%2==0?1:-1)*(220+(i%7)*13)*sinPi(t*.71f);
                float y=center+90-(1000+42*(i%8))*t+1370*t*t;
                if(y>310)continue;
                ink.setColor(i%3==0?0xffffdb4c:i%3==1?0xffff80bd:0xff87fcff);
                ink.setAlpha((int)(255*(1-t*t)));
                c.save();c.translate(x,y);c.rotate(i*53+540*t);c.drawRoundRect(-5,-10,5,10,3,3,ink);c.restore();
            }
        }
        for(int i=0;i<(m.action==null?3:5);i++){
            float u=(m.seconds*speed/(shape==SLEEP?2.8f:2.05f)+i*.28f)%1;
            float fade=(float)Math.sin(Math.PI*u);
            int dir=i==1&&shape!=SLEEP?-side:side;
            float x=dir*(239+53*u+15*(float)Math.sin(6*u+i))+m.x*.39f;
            float y=center-17-206*u+m.y*.44f+22*i;
            float size=(1+.36f*m.response)*(.78f+.41f*fade)*(i==1?.77f:1);
            c.save();c.translate(x,y);c.scale(size,size);c.rotate(18*(float)Math.sin(6*u+i));
            int alpha=(int)(254*Math.min(1,fade*2));
            ink.setStyle(Paint.Style.FILL);
            if(shape==BUBBLE){
                ink.setColor(0xff32e7ff);ink.setAlpha(alpha/3);c.drawCircle(0,0,15,ink);
                ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(2.4f);
                ink.setColor(0xffaafaff);ink.setAlpha(alpha);c.drawCircle(0,0,15,ink);
                ink.setStyle(Paint.Style.FILL);ink.setColor(Color.WHITE);ink.setAlpha(alpha);
                c.drawCircle(-6,-7,3.6f,ink);c.drawCircle(7,8,1.7f,ink);
            }else{
                ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(shape==SLEEP?10:5);
                ink.setColor(0xff421552);ink.setAlpha(alpha*3/4);c.drawPath(path,ink);
                if(shape!=SLEEP)ink.setStyle(Paint.Style.FILL);
                ink.setStrokeWidth(6);
                ink.setColor(shape==LOVE?0xffff5996:shape==LEAF?0xff97ffbd:shape==SLEEP?0xffeeeaff:
                    shape==NOTE?(i==1?0xffff92ec:0xff87fcff):0xffffdf64);
                ink.setAlpha(alpha);c.drawPath(path,ink);
                if(shape==LOVE||shape==LEAF){ink.setColor(Color.WHITE);ink.setAlpha(alpha);c.drawCircle(-7,-7,2.8f,ink);}
            }
            c.restore();
        }
    }
}