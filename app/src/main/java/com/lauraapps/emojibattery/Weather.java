package com.lauraapps.emojibattery;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Foreground loops in the same space as the stills. All paths reused per surface. */
final class Weather {
    private final Path path=new Path();
    private static float sin(double u){return (float)Math.sin(u);}
    private static float wrap(float v,float period){return (v%period+period)%period;}
    private static void spark(Canvas c,Paint p,float x,float y,float z,int color){
        p.setColor(color);
        int a=p.getAlpha();
        p.setAlpha(a/9);c.drawCircle(x,y,4*z,p);
        p.setAlpha(a/4);c.drawCircle(x,y,2*z,p);
        p.setAlpha(a);c.drawCircle(x,y,z,p);
    }
    void draw(Canvas c,Paint p,float h,int id,float t){
        c.save();c.scale(1,h/2000f);
        p.setStyle(Paint.Style.FILL);
        switch(id){
        case 15:
        case 7:
            for(int i=0;i<86;i++){
                float x=i*337%1000,y=i*171%2000,z=2+1.68f*sin(i+t*2);
                spark(c,p,x,y,z,0xe6fff4ff);
                if(i%3==0){p.setStrokeWidth(1.4f);c.drawLine(x-3*z,y,x+3*z,y,p);c.drawLine(x,y-4*z,x,y+4*z,p);}
            }
            for(int i=0;i<3;i++){
                float u=wrap(t+i*2.7f,8.1f);
                if(u>1.6f)continue;
                float x=1110-u*850,y=75+i*580+u*495;
                for(int k=0;k<14;k++){
                    p.setColor(0xffdcf4ff);p.setAlpha(196-14*k);p.setStrokeWidth(4-k*.22f);
                    c.drawLine(x+13*k,y-7.6f*k,x+13*k+14,y-7.6f*k-8,p);
                }
                spark(c,p,x,y,5,0xffffffff);
            }
            break;
        case 8:
            for(int i=0;i<175;i++){
                float z=.32f+i%15*.05f,y=wrap(i*379+t*(560+800*z),2150)-85;
                float x=wrap(i*457-y*.14f+9*sin(.9*t+i%3),1020);
                p.setColor(0xffbce4ff);p.setAlpha((int)(170*z));p.setStrokeWidth(1+2*z);
                c.drawLine(x,y,x-11*z,y+78*z,p);
            }
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);
            for(int i=0;i<27;i++){
                float u=wrap(t*1.23f+i*.37f,1),x=i*373%1000,y=1670+i*93%320;
                p.setAlpha((int)(185*(1-u)));c.drawOval(x-u*61,y-u*9,x+u*61,y+u*9,p);
            }
            break;
        case 9:
            p.setStrokeWidth(8);
            for(int layer=0;layer<2;layer++)for(int i=0;i<146;i++){
                float x=i*7,y=472+layer*206+146*sin(x*.006+t*.52+layer)+51*sin(x*.013-t*.7);
                float length=218+104*sin(i*.09+t);
                p.setColor(layer==0?0xff31ffcc:0xffbf89ff);
                for(int k=0;k<7;k++){
                    p.setAlpha((int)((6-k)*18*(.78+.2*sin(i*.41+t))));
                    c.drawLine(x,y-length*k/7,x,y-length*(k+1)/7,p);
                }
                p.setAlpha(48);c.drawLine(x,1580+sin(x*.1+t)*24,x,1620+length*.5f,p);
            }
            break;
        case 10:
            p.setStyle(Paint.Style.STROKE);
            for(int j=0;j<10;j++){
                float u=wrap(t*.19f+j*.1f,1);
                path.rewind();
                for(int k=0;k<=50;k++){
                    float x=k*20,y=890+876*u+19*sin(k*.25+t*1.6+j)+12*sin(k*.4-t);
                    if(k==0)path.moveTo(x,y);else path.lineTo(x,y);
                }
                p.setStrokeWidth(2+12*u*u);p.setColor(0xfff7ffed);
                p.setAlpha((int)(225*sin(u*3.14159)*u));c.drawPath(path,p);
            }
            for(int j=0;j<5;j++){
                float x=wrap(1170+71*j-t*42,1330)-110,y=342+26*j+15*sin(t+j);
                p.setColor(0xff18375c);p.setStrokeWidth(5);
                for(int side=-1;side<=1;side+=2)c.drawLine(x,y,x+side*22,y-8+10*sin(4*t+j),p);
            }
            break;
        case 11:
            for(int i=0;i<67;i++){
                float x=wrap(i*227+67*sin(t*.68+i)+t*16,1080)-40;
                float y=wrap(i*137+57*sin(t*.53+i*.63)-t*20,2080)-40;
                spark(c,p,x,y,3+2.8f*sin(t*1.8+i*3.3),i%3==0?0xff64ffff:0xffffef80);
            }
            break;
        case 12:
            for(int i=0;i<21;i++){
                float y=730+i*43,x=wrap(i*168+t*(110+i*9),1220)-110;
                if(i%2==0)x=1000-x;
                p.setColor(i%2==0?0xff34eaff:0xffff52be);p.setStrokeWidth(4);
                for(int j=0;j<8;j++){
                    p.setAlpha(220-27*j);float a=i%2==0?-12:12;
                    c.drawLine(x+j*a,y,x+(j+1)*a,y,p);
                }
                spark(c,p,x,y,5,0xfff8ffff);
                float m=wrap(i*241+t*21,1060)-30;
                p.setColor(0xfffb98ff);p.setStrokeWidth(4);p.setAlpha((int)(125+93*sin(i+4*t)));
                c.drawLine(m,1650+i*16,m+55,1650+i*16,p);
            }
            break;
        case 13:
            for(int i=0;i<32;i++){
                float x=wrap(187*i+t*(8+i%12),1040)-20,y=210+i*53+19*sin(.65*t+i);
                spark(c,p,x,y,1.7f+1.4f*sin(t+i),0xaafff4df);
            }
            break;
        case 16: // Mist above the plunge pool
            for(int i=0;i<64;i++){
                float u=wrap(t*.46f+i*.147f,1);
                float x=590+(i*79%480-240)*(1+u*.7f)+u*30*sin(i+t);
                p.setColor(0xffdcffff);p.setAlpha((int)(80*(1-u)));
                c.drawCircle(x,1270-u*(80+i%8*22),2+u*7,p);
            }
            break;
        case 17: // Reflected sunlight
            for(int i=0;i<72;i++){
                float x=i*337%1000,y=1090+i*167%890+4*sin(i+t);
                p.setColor(0xfffff7cf);p.setAlpha((int)(65+65*sin(t*2.6+i)));
                p.setStrokeWidth(1+i%3);c.drawLine(x,y,x+4+i%22,y,p);
            }
            break;
        case 18:
            for(int i=0;i<76;i++){
                float x=wrap(i*293+t*(45+i%27),1050)-25,y=970+i*379%1020+10*sin(i+t);
                p.setColor(0x7fffd59a);p.setStrokeWidth(1+i%2);
                c.drawLine(x,y,x+3+i%7,y-1,p);
            }
            break;
        case 19:
            for(int i=0;i<38;i++){
                float x=wrap(i*251+t*(9+i%14),1060)-30,y=1040+i*157%960+42*sin(t+i);
                spark(c,p,x,y,2+1.5f*sin(t*1.4+i),0xbffff1ab);
            }
            break;
        case 14:
            for(int i=0;i<64;i++){
                float u=wrap(i*.37f+t*.58f,1),x=445+(i*137%610-305)*u;
                float y=695-4*u*(1-u)*(115+i%9*41)+140*u*u;
                spark(c,p,x,y,1+(1-u)*(3+i%6),i%2==0?0xffffcc35:0xffff5105);
            }
            for(int i=0;i<68;i++){
                float x=i*171%1000+16*sin(t+i),y=wrap(i*381-t*(48+i),2090)-45;
                spark(c,p,x,y,3+1.9f*sin(i+t*3),0xffff8331);
            }
            break;
        default:break;
        }
        p.setStyle(Paint.Style.FILL);p.setStrokeWidth(1);p.setColor(0xffffffff);c.restore();
    }
}