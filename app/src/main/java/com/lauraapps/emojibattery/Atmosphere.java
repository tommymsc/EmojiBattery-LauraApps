package com.lauraapps.emojibattery;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Coordinates are in the renderer's 1000-unit scene. Reuse geometry and deterministic seeds. */
final class Atmosphere {
    private final Weather weather=new Weather();
    private Path wing,heart,petal;
    private android.graphics.RadialGradient fog;
    private static float sin(float t){return (float)Math.sin(t);}
    private static float wrap(float v,float span){return (v%span+span)%span;}
    void paint(Canvas c,Paint p,float h,int season,float t){
        if(season>SeasonArt.PHOTO){weather.draw(c,p,h,season,t);}
        else if(season==1){
            float wind=52*sin(.43f*t)+23*sin(.79f*t);
            for(int i=0;i<152;i++){
                float z=.18f+.82f*((i*53)%151)/151f;
                float x=wrap(i*317.3f+z*(wind+t*14+42*sin(t*(.5f+z)+i)),1080)-40;
                float y=wrap(i*693.37f+t*(36+120*z*z)+9*sin(i+t*1.3f),h+80)-40;
                float r=1+4*z*z;
                p.setColor(0xffe7f8ff);p.setAlpha((int)(54+160*z+24*sin(i+t)));
                if(i%9==0){
                    c.save();c.translate(x,y);c.rotate(t*(13+i%27)+i);
                    c.scale(.55f+.45f*sin(t+i),1);
                    p.setStrokeWidth(1+z);
                    for(int j=0;j<6;j++){
                        c.drawLine(0,0,3*r,0,p);
                        c.drawLine(1.7f*r,0,2.45f*r,r*.7f,p);
                        c.drawLine(1.7f*r,0,2.45f*r,-r*.7f,p);c.rotate(60);
                    }
                    c.restore();
                }else{
                    c.drawCircle(x,y,r,p);
                    if(z>.82f){p.setAlpha(34);c.drawCircle(x,y,2*r,p);}
                }
            }
        }else if(season==2){
            if(wing==null){
                wing=new Path();
                wing.moveTo(0,0);wing.quadTo(15,-29,49,-24);
                wing.quadTo(35,-16,37,-3);wing.quadTo(24,-10,21,6);
                wing.quadTo(9,0,0,12);wing.close();
            }
            // Distant mist and moving embers above the lanterns.
            if(fog==null)fog=new android.graphics.RadialGradient(0,0,1,0x44ceb4ee,0x00ceb4ee,android.graphics.Shader.TileMode.CLAMP);
            p.setShader(fog);p.setAlpha(210);
            for(int i=0;i<12;i++){
                float x=wrap(213*i+t*(18+i),1580)-290;
                float y=h*(.73f+.14f*sin(i*11+t*.26f));
                c.save();c.translate(x,y);c.scale(285,66+26*sin(i+t*.42f));
                c.drawCircle(0,0,1,p);c.restore();
            }
            p.setShader(null);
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
                    c.rotate(8+39*sin(t*(8+i*.57f)+i+.6f*sin(t*3)));c.drawPath(wing,p);c.restore();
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
                float scale=.35f+.23f*(i%5);c.scale(scale*(.73f+.27f*sin(i+t*1.4f)),scale);c.rotate(sin(t+i)*28);
                p.setColor(0xffff9cbb);p.setAlpha((int)(105+64*sin(i+t)));
                c.drawPath(heart,p);c.restore();
            }
        }else if(season==4){
            for(int i=0;i<55;i++){
                float z=.2f+(i*37%53)/65f;
                float depth=wrap(271*i+t*(57+114*z),h+64)/(h+64);
                float x=42+(i*199%912)+23*sin(t*1.4f+i)+14*sin(t*.7f);
                float y=h+32-depth*(h+64),r=(3+10*z*z)*(.7f+depth*.5f);
                p.setStrokeWidth(.65f+z);p.setColor(0x82acffff);p.setStyle(Paint.Style.STROKE);
                c.drawOval(x-r,y-r*.91f,x+r,y+r*.91f,p);
                p.setStyle(Paint.Style.FILL);p.setColor(0xc0ffffff);
                c.drawCircle(x-r*.43f,y-r*.45f,r*.19f,p);
            }
        }else if(season==5){
            if(petal==null){
                petal=new Path();petal.moveTo(0,12);petal.cubicTo(-14,2,-7,-14,-1,-8);
                petal.lineTo(0,-5);petal.cubicTo(8,-16,13,3,0,12);petal.close();
            }
            for(int i=0;i<62;i++){
                float z=.32f+(i*29%61)/54f;
                float x=wrap(i*281+z*(39*t+57*sin(t*.59f)+26*sin(t+i)),1060)-30;
                float y=wrap(i*177+64*z*t+12*sin(t*2+i),h+60)-30;
                c.save();c.translate(x,y);c.rotate(i*37+t*48*z+45*sin(i+t));
                c.scale(z*(.6f+.4f*sin(i+t*2)),z);
                p.setColor(i%2==0?0xffffbada:0xffffe3ee);p.setAlpha((int)(70+116*z));
                c.drawPath(petal,p);c.restore();
            }
        }
        p.setColor(0xffffffff);p.setStrokeWidth(1);
    }
}
