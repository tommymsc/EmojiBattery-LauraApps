package com.lauraapps.emojibattery;

import android.graphics.*;
import static com.lauraapps.emojibattery.ChargeCue.*;

/** Two passes around the mascot. All paths and brushes are local to the active scene. */
final class ChargeArt {
    private Paint p;
    private Path path,heart,star,wing;
    private RectF oval;
    private static final int ICE=0xff59faff,PINK=0xffff65bc,GOLD=0xffffd557,VIOLET=0xffad86ff;
    private static final float TAU=6.2831853f;
    private static float sin(float a){return (float)Math.sin(a);}
    private static float cos(float a){return (float)Math.cos(a);}
    private static float clamp(float a){return Math.min(1,Math.max(0,a));}
    private float fade;
    private void prepare(){
        p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        oval=new RectF();path=new Path();
        heart=new Path();heart.moveTo(0,17);heart.cubicTo(-36,-5,-11,-26,0,-11);
        heart.cubicTo(11,-26,36,-5,0,17);heart.close();
        star=new Path();star.moveTo(0,-21);star.quadTo(2,-2,17,0);
        star.quadTo(2,2,0,21);star.quadTo(-2,2,-17,0);star.quadTo(-2,-2,0,-21);
        wing=new Path();wing.moveTo(0,0);wing.cubicTo(65,-160,260,-250,239,-139);
        wing.cubicTo(216,-65,151,-8,0,0);wing.close();
    }
    private void color(int tint,float opacity){
        p.setColor(tint);p.setAlpha(Math.round(255*fade*clamp(opacity)));
    }
    private void neon(Canvas c,Path line,int tint,float width,float alpha){
        p.setStyle(Paint.Style.STROKE);
        color(tint,.17f*alpha);p.setStrokeWidth(width*4);c.drawPath(line,p);
        color(tint,.87f*alpha);p.setStrokeWidth(width*1.65f);c.drawPath(line,p);
        color(Color.WHITE,alpha);p.setStrokeWidth(width*.54f);c.drawPath(line,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void spark(Canvas c,float x,float y,int tint,float size){
        c.save();c.translate(x,y);c.scale(size,size);
        color(tint,.22f);c.drawCircle(0,0,22,p);
        color(tint,1);c.drawPath(star,p);c.scale(.52f,.52f);color(Color.WHITE,1);c.drawPath(star,p);c.restore();
    }
    void draw(Canvas c,int type,float t,boolean front){
        if(type==OFF||t<0||t>=1)return;
        if(p==null)prepare();
        fade=clamp(t*8)*clamp((1-t)*5);
        c.save();c.translate(0,-52);
        // Keep the live percentage clear even during the densest part of the effect.
        c.clipRect(-410,-371,410,264);
        switch(type){
            case ENERGY:
                if(!front){
                    for(int i=0;i<3;i++){
                        float u=clamp((t-.15f*i)*1.6f);
                        float radius=64+317*(1-(1-u)*(1-u));
                        path.rewind();path.addCircle(0,0,radius,Path.Direction.CW);
                        neon(c,path,i==1?GOLD:ICE,6*(1-u)+1,1-u);
                    }
                }
                for(int i=0;i<48;i++){
                    float u=(t*1.8f+i*.38197f)%1;
                    float a=i*2.39996f+t*.43f;
                    float r=104+290*u*u;
                    if(front!=(r>231))continue;
                    float x=r*cos(a),y=r*sin(a);
                    path.rewind();path.moveTo(.79f*x,.79f*y);path.lineTo(x,y);
                    neon(c,path,i%3==0?GOLD:ICE,2+i%4,sin(u*3.14159f));
                    if(i%4==0)spark(c,x,y,GOLD,.9f*sin(u*3.14159f));
                }
                break;
            case BOLT:
                for(int j=0;j<4;j++){
                    if(front!=(j<2))continue;
                    int sign=j%2==0?1:-1;
                    float base=j<2?264:171;
                    path.rewind();path.moveTo(115*sign,251);
                    for(int i=1;i<=16;i++){
                        float v=i/16f;
                        float x=sign*(base+38*sin(v*8+t*11+j)+21*sin(i*32.5f+t*25));
                        float y=245-v*546;
                        path.lineTo(x,y);
                        if(i%5==0){path.lineTo(x+sign*51,y-22);path.lineTo(x+sign*43,y-45);path.moveTo(x,y);}
                    }
                    neon(c,path,j<2?ICE:VIOLET,6,.82f+.14f*sin(t*17+j));
                    spark(c,sign*268,234-520*((t*1.5f+j*.33f)%1),ICE,1.15f);
                }
                break;
            case RINGS:
                for(int j=0;j<3;j++){
                    float v=(t*1.19f+j/3f)%1;
                    int tint=j==0?ICE:j==1?PINK:GOLD;
                    c.save();c.translate(0,200-466*v);c.rotate(14*sin(t*TAU+j));
                    float w=215+95*sin(v*3.14159f);
                    oval.set(-w,-69,w,69);
                    path.rewind();path.addArc(oval,front?0:180,180);
                    float opacity=sin(v*3.14159f);
                    if(front&&v>.34f&&v<.81f)opacity*=.20f;
                    neon(c,path,tint,5,opacity);
                    float a=TAU*(2*t+j/3f);
                    if(front==(sin(a)>0)&&opacity>.25f)spark(c,w*cos(a),69*sin(a),tint,1.2f*opacity);
                    c.restore();
                }
                break;
            case HEARTS:
                for(int i=0;i<20;i++){
                    float v=(i*.618f+t*1.15f)%1;
                    float x=(i%2==0?1:-1)*(239+68*sin(v*6+i));
                    if(front!=(Math.abs(x)>208))continue;
                    float size=(.58f+i%5*.31f)*sin(v*3.14159f);
                    c.save();c.translate(x,282-647*v);c.scale(size,size);c.rotate(22*sin(i+t*8));
                    color(PINK,.22f);c.drawCircle(0,0,23,p);
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);color(0xffffedf5,1);c.drawPath(heart,p);
                    p.setStyle(Paint.Style.FILL);color(i%3==0?0xffff4879:PINK,1);c.drawPath(heart,p);
                    color(Color.WHITE,.93f);c.drawOval(-12,-11,-6,-7,p);c.restore();
                }
                break;
            case TRANSFORM:
                if(!front){
                    float open=clamp((t-.11f)*4)*clamp((1-t)*4);
                    for(int side=-1;side<=1;side+=2){
                        c.save();c.scale(side*open,open);c.translate(100,-5);
                        c.rotate(10*sin(t*14));
                        for(int i=0;i<3;i++){
                            int tint=i==0?ICE:i==1?VIOLET:PINK;
                            color(tint,.72f);c.drawPath(wing,p);neon(c,wing,tint,4,1);
                            c.rotate(32);c.scale(.89f,.88f);
                        }
                        c.restore();
                    }
                }else{
                    float sweep=230-575*clamp(t*1.86f);
                    if(t<.54f)for(int i=-6;i<=6;i++)spark(c,40*i,sweep+9*sin(i+t*16),ICE,.72f);
                    for(int i=0;i<12;i++){
                        float a=i*TAU/12+2*t;
                        spark(c,289*cos(a),270*sin(a),i%2==0?PINK:ICE,.7f+.3f*sin(t*19+i));
                    }
                }
                break;
            case FULL:
                for(int i=0;i<5;i++){
                    float u=clamp((t-.13f*i)*3.1f);
                    if(u<=0||u>=1)continue;
                    float x=(i%2==0?1:-1)*(226+22*(i%3)),y=-213+175*(i%3);
                    int tint=i%2==0?GOLD:ICE;
                    for(int j=0;j<14;j++){
                        float a=j*TAU/14,r=114*(1-(1-u)*(1-u));
                        float sx=x+r*cos(a),sy=y+r*sin(a)+54*u*u;
                        if(front!=(Math.abs(sx)>212))continue;
                        spark(c,sx,sy,tint,(1-u)*.84f);
                    }
                }
                break;
            default:break;
        }
        c.restore();
    }
}