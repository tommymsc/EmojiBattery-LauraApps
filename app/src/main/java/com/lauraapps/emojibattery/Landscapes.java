package com.lauraapps.emojibattery;

import android.graphics.*;
import java.util.Random;
import static android.graphics.Shader.TileMode.CLAMP;

/** Paint the still illustration only on a cache miss, never inside the animation loop. */
final class Landscapes {
    private final Canvas canvas;
    private final Random rnd=new Random(6208);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    private Landscapes(Bitmap image){
        canvas=new Canvas(image);
        canvas.scale(image.getWidth()/1000f,image.getHeight()/2000f);
    }
    static Bitmap create(int id){
        Bitmap image=Bitmap.createBitmap(720,1440,Bitmap.Config.ARGB_8888);
        Landscapes scene=new Landscapes(image);
        scene.paint(id);
        // Keep extra contrast over the bright skies and behind the system clock.
        scene.band(0,2000,0x87041030,0x05051936,0x33041a35,0x05072536,0x62051430);
        scene.light(500,1080,630,0x7408102d);
        return image;
    }
    private float r(float range){return rnd.nextFloat()*range;}
    private void band(float top,float bottom,int... colors){
        p.setShader(new LinearGradient(0,top,0,bottom,colors,null,CLAMP));
        p.setAlpha(255);canvas.drawRect(0,top,1000,bottom,p);p.setShader(null);
    }
    private void light(float x,float y,float radius,int color){
        p.setAlpha(255);
        p.setShader(new RadialGradient(x,y,radius,color,color&0xffffff,CLAMP));
        canvas.drawCircle(x,y,radius,p);p.setShader(null);
    }
    private void disk(float x,float y,float radius,int color){
        p.setColor(color);canvas.drawCircle(x,y,radius,p);
    }
    private void line(float x,float y,float u,float v,float w,int color){
        p.setColor(color);p.setStrokeWidth(w);canvas.drawLine(x,y,u,v,p);
    }
    private void polygon(int color,float... xy){
        Path path=new Path();path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
        path.close();p.setColor(color);canvas.drawPath(path,p);
    }
    private void stars(int count,float h){
        for(int i=0;i<count;i++){
            float x=r(1000),y=r(h),z=1+r(2);
            if(i%12==0)light(x,y,z*10,0x9ebdecff);
            disk(x,y,z,(int)(60+r(195))<<24|0xd2faff);
        }
    }
    private void hills(int color,float y,float height){
        Path path=new Path();path.moveTo(-2,2010);
        for(int i=0;i<=20;i++)path.lineTo(i*50,y-r(height)-Math.abs(i-10)*9);
        path.lineTo(1002,2010);path.close();p.setColor(color);canvas.drawPath(path,p);
    }
    private void pine(float x,float y,float h,int color){
        line(x,y,x,y-h,h*.025f,color);
        for(int i=0;i<7;i++){
            float w=h*(.048f+i*.017f),a=y-h+i*h*.103f;
            polygon(color,x,a,x-w,a+h*.23f,x,a+h*.185f,x+w,a+h*.23f);
        }
    }
    private void water(float y,int a,int b){
        band(y,2000,a,b);
        for(int i=0;i<550;i++){
            float x=r(1000),yy=y+r(2000-y);
            line(x,yy,x+5+r(74),yy,1+r(4),i%4==0?0x5ad9ffff:0x29263077);
        }
    }
    private void clouds(float x,float y,float scale,int color){
        canvas.save();canvas.translate(x,y);canvas.scale(scale,scale);
        for(int i=-5;i<=5;i++){
            float z=48+r(36)+14*(5-Math.abs(i)),b=i*55;
            disk(b,0,z,color);disk(b,-7,z,0x29ffffff);
        }
        canvas.restore();
    }
    private void city(boolean neon){
        band(0,2000,neon?0xff110938:0xff071937,neon?0xff6e2189:0xff375e89,neon?0xfff86a9f:0xff7eacbb,0xff121632);
        light(510,584,580,neon?0xdeff468e:0xafd3e8ff);
        if(neon){
            stars(180,800);
            disk(518,530,195,0xffffc594);
            for(int j=0;j<10;j++){
                float dy=12+j*19,w=(float)Math.sqrt(195*195-dy*dy);
                line(518-w,530+dy,518+w,530+dy,j+3,0xffde5293);
            }
        }else disk(510,468,95,0xffd2e9ff);
        for(int layer=0;layer<3;layer++){
            for(float x=-30;x<1000;){
                float w=55+r(90),y=830+layer*235-r(260)-Math.abs(x-490)*.69f;
                int wall=neon?new int[]{0xff582565,0xff291a50,0xff100f2d}[layer]:
                        new int[]{0xff365372,0xff1f3756,0xff0a1c37}[layer];
                int edge=neon?(r(1)>.5?0xff2dfaff:0xffff5dc6):0xff91c9f7;
                p.setColor(wall);canvas.drawRect(x,y,x+w,1660,p);
                line(x+w/2,y,x+w/2,y-58,4,wall);disk(x+w/2,y-58,3,edge);
                if(neon){line(x,y,x+w,y,4,edge);line(x+6,y,x+6,1660,4,edge);}
                for(float a=x+16;a<x+w-10;a+=19)for(float b=y+18;b<1650;b+=26)
                    if(r(1)>.59)line(a,b,a+9,b,9,r(1)>.5?edge:0x88fff4b0);
                x+=w;
            }
        }
        water(1640,0xff191436,0xff080e20);
        for(int i=0;i<110;i++){
            float x=r(1000),y=1645+r(350);
            line(x,y,x+r(70),y,3,neon&&i%2==0?0x94f947dc:0x8041defc);
        }
    }
    private void paint(int id){
        switch(id){
        case 7:
            band(0,2000,0xff090930,0xff29105e,0xff122863,0xff110b36);
            for(int i=0;i<78;i++){
                float y=r(2100);
                light(1050-y*.58f+r(380)-190,y,80+r(380),i%3==0?0x38ff54df:0x234b82ff);
            }
            stars(930,2000);
            light(705,462,340,0xadd970ff);
            canvas.save();canvas.translate(705,462);canvas.rotate(-23);
            p.setColor(0x9afae1ff);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(21);
            canvas.drawOval(-260,-51,260,51,p);p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(-87,-103,256,new int[]{0xffffedba,0xfffc87bf,0xff813cbc,0xff221755},null,CLAMP));
            canvas.drawCircle(0,0,153,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(16);p.setColor(0xffe8abfd);
            canvas.drawArc(-260,-51,260,51,0,180,false,p);p.setStyle(Paint.Style.FILL);canvas.restore();
            light(116,2040,485,0xc87ffbff);disk(116,2040,350,0xff87ceff);disk(116,2054,353,0xff181448);
            break;
        case 8:case 12:city(id==12);break;
        case 9:
            band(0,2000,0xff040d32,0xff183865,0xff2a999d,0xff44327c);
            stars(480,1450);
            for(int i=0;i<230;i++){
                float x=i*4.5f,y=545+187*(float)Math.sin(x*.006f);
                p.setShader(new LinearGradient(x,y-460,x,y+22,new int[]{0x0014ddff,0x8421ffbc,0x0014e5ff},new float[]{0,.89f,1},CLAMP));
                canvas.drawRect(x,y-460,x+5,y+22,p);p.setShader(null);
            }
            hills(0xffa5cadf,1460,200);hills(0xff2c4265,1490,172);hills(0xff101d40,1530,110);
            water(1500,0xff33768a,0xff0b1538);
            for(int i=0;i<34;i++){float x=r(1000);if(Math.abs(x-500)>286)pine(x,1630+r(510),140+r(440),0xff061831);}
            break;
        case 10:
            band(0,2000,0xff176fc6,0xff63d8ee,0xffffdfac,0xfffd958d);
            light(645,515,388,0xeafffba9);disk(645,515,106,0xfffff5ce);
            clouds(72,580,.88f,0xb3fff9e5);clouds(944,410,.6f,0x96fff1d5);
            water(880,0xff1676aa,0xff12c2ba);
            band(1710,2000,0xffedb584,0xfff7ddb4);
            for(int i=0;i<480;i++)disk(r(1000),1740+r(260),1+r(3),0x44834532);
            canvas.save();canvas.translate(70,473);
            line(-110,850,0,0,44,0xff18354b);
            for(int i=0;i<10;i++){
                canvas.rotate(36);float len=250+r(180);
                for(int j=0;j<26;j++){
                    float x=j*len/26,y=x*x/980;
                    line(x,y,x+32,y+80*(float)Math.sin(j*.12),13,0xff134955);
                    line(x,y,x+20,y-57*(float)Math.sin(j*.12),12,0xff12505a);
                }
            }
            canvas.restore();break;
        case 11:
            band(0,2000,0xff150e3c,0xff1b526d,0xff20baa2,0xff0a203c);
            light(560,730,680,0xffb8ffd5);
            for(int i=0;i<68;i++){
                float x=r(1000);int col=Math.abs(x-500)>350?0x92122549:0x33203964;
                line(x,0,x+r(120)-60,1750,9+r(55),col);
            }
            for(int side=0;side<2;side++){
                canvas.save();if(side==1){canvas.translate(1000,0);canvas.scale(-1,1);}
                polygon(0xff081937,0,0,111,0,122,410,350,164,130,545,55,1470,283,1750,0,1690);
                for(int i=0;i<150;i++){
                    float x=r(610),y=r(540)-x*.61f;
                    disk(x,y,18+r(100),i%3==0?0x88358084:0xbd0d2748);
                }
                canvas.restore();
            }
            hills(0xff134257,1730,100);hills(0xff0b2138,1850,120);
            for(int i=0;i<26;i++){
                float x=r(1000),y=1690+r(333),z=12+r(50);
                light(x,y,2*z,0xa33bfffb);line(x,y,x,y+z,z*.23f,0xffacfdff);
                p.setColor(0xff65cce3);canvas.drawArc(x-z,y-z*.8f,x+z,y+z*.8f,180,180,true,p);
                disk(x-z*.3f,y-z*.32f,z*.12f,0xffffffff);
            }
            break;
        case 13:
            band(0,2000,0xff7671dc,0xfff59cd2,0xffffd0ba,0xffb98af7);
            stars(160,1600);light(690,430,332,0xccfff1ad);
            disk(690,430,142,0xfffff2c8);disk(742,390,129,0xffd596dc);
            for(int i=0;i<4;i++){
                clouds(i%2==0?0:990,513+328*i,1.1f,0xffe0c3f9);
                clouds(i*307,1592+i*106,1.43f,i%2==0?0xffffdfef:0xffdfbcfb);
            }
            break;
        case 14:
            band(0,2000,0xff1a102b,0xffa73745,0xffff882a,0xff3c1234);
            light(490,570,560,0xffff9b31);
            for(int i=0;i<90;i++)disk(485+r(390)-195,r(482),40+r(117),0x371e1835);
            hills(0xff571931,1020,219);
            polygon(0xff2e1427,-20,1040,275,729,388,517,600,517,706,702,1030,963,1000,2000,0,2000);
            for(int i=0;i<19;i++){
                float x=406+r(175);
                polygon(i%2==0?0xff79303b:0xff441831,x,520,x+100,695,x+r(830)-415,1210);
            }
            for(int i=0;i<6;i++){
                float x=395+i*39;
                for(int j=0;j<25;j++){
                    float u=x+(i-2.5f)*3+r(50)-25;
                    line(x,523+j*60,u,584+j*60,19,0xffd34219);
                    line(x,523+j*60,u,584+j*60,7,0xffffa839);x=u;
                }
            }
            light(500,518,250,0xeaff5100);line(390,520,605,520,14,0xffffe583);
            hills(0xff160f24,1900,150);break;
        default:throw new IllegalArgumentException("Unknown landscape");
        }
    }
}