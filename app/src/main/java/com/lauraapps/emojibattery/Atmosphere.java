package com.lauraapps.emojibattery;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Coordinates are in the renderer's 1000-unit scene. Reuse geometry and deterministic seeds. */
final class Atmosphere {
    private Path wing,heart;
    private static float sin(float t){return (float)Math.sin(t);}
    private static float wrap(float v,float span){return (v%span+span)%span;}
    void paint(Canvas c,Paint p,float h,int season,float t){
        if(season==1){
            for(int i=0;i<114;i++){
                float z=.22f+.78f*((i*53)%113)/113f;
                float x=wrap(i*317.3f+sin(t*.83f+i)*45*z+t*(11+z*12),1040)-20;
                float y=wrap(i*693.37f+t*(38+101*z),h+40)-20;
                float r=1.1f+4*z*z;
                p.setColor(0xffe7f8ff);p.setAlpha((int)(80+160*z));
                if(i%11==0){
                    c.save();c.translate(x,y);c.rotate(t*26+i);
                    p.setStrokeWidth(1.8f);
                    for(int j=0;j<3;j++){c.drawLine(-r*2,0,r*2,0,p);c.rotate(60);}
                    c.restore();
                }else c.drawCircle(x,y,r,p);
            }
        }else if(season==2){
            if(wing==null){
                wing=new Path();
                wing.moveTo(0,0);wing.quadTo(15,-29,49,-24);
                wing.quadTo(35,-16,37,-3);wing.quadTo(24,-10,21,6);
                wing.quadTo(9,0,0,12);wing.close();
            }
            // Distant mist and moving embers above the lanterns.
            p.setColor(0x0cbb98ef);
            for(int i=0;i<12;i++){
                float x=wrap(213*i+t*(18+i),1580)-290;
                float y=h*(.73f+.14f*sin(i*11+t*.26f));
                c.drawOval(x-280,y-31,x+280,y+31,p);
            }
            for(int i=0;i<38;i++){
                float phase=wrap(t*(.10f+i%4*.03f)+i*.38f,1);
                p.setColor(0xffffa344);p.setAlpha((int)(210*sin(phase*3.14159f)));
                c.drawCircle(wrap(i*187+sin(t+i)*27,1000),h*(1-phase*.32f),2+i%3,p);
            }
            for(int i=0;i<7;i++){
                float phase=wrap(t*(.067f+i*.012f)+i*.39f,1);
                float x=phase*1200-100;
                float y=h*(.11f+.027f*i)+43*sin(t*1.8f+i)+28*sin(phase*9);
                float scale=.46f+i*.104f;
                c.save();c.translate(i%2==0?x:1000-x,y);c.scale(scale,scale);
                c.rotate(14*sin(t*2+i));
                p.setColor(0xff0a0316);
                c.drawOval(-6,-7,6,12,p);
                for(int j=0;j<2;j++){
                    c.save();c.scale(j==0?1:-1,1);
                    c.rotate(12+31*sin(t*11+i));c.drawPath(wing,p);c.restore();
                }
                p.setColor(0xffff6028);c.drawCircle(-2,-3,1.3f,p);c.drawCircle(2,-3,1.3f,p);
                c.restore();
            }
        }else if(season==3){
            if(heart==null){
                heart=new Path();heart.moveTo(0,12);heart.cubicTo(-26,-6,-7,-18,0,-7);
                heart.cubicTo(7,-18,26,-6,0,12);heart.close();
            }
            for(int i=0;i<26;i++){
                float y=wrap(i*173+t*(33+i%5*13),h+70);
                c.save();c.translate(wrap(147*i+sin(i+t)*30,1000),h+35-y);
                float scale=.35f+.23f*(i%5);c.scale(scale,scale);c.rotate(sin(t+i)*21);
                p.setColor(0xffff9cbb);p.setAlpha((int)(105+64*sin(i+t)));
                c.drawPath(heart,p);c.restore();
            }
        }
        p.setColor(0xffffffff);p.setStrokeWidth(1);
    }
}
