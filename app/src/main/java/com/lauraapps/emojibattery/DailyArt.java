package com.lauraapps.emojibattery;
import android.graphics.*;
import static android.graphics.Shader.TileMode.CLAMP;

/** Two independent, palette-compatible vector characters. Coordinates match FaceArt. */
final class DailyArt {
    private static final Bitmap[] portraits=new Bitmap[2];
    static int pet(int theme){return theme>=2000&&theme<2014?(theme-2000)/7:-1;}
    static synchronized Bitmap portrait(int id){
        if(portraits[id]!=null)return portraits[id];
        Bitmap image=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(image);c.scale(4,4);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean lion=id==1;
        int ink=lion?0xff822c42:0xff49347e,base=lion?0xffffa63c:0xff87cfff;
        int light=lion?0xffffed92:0xffe7fdff;
        if(lion){
            for(int i=0;i<14;i++){
                c.save();c.rotate(i*360f/14,64,60);
                oval(c,p,64,24,15,20,0xffffc349,0xfff15c30,ink);c.restore();
            }
        }
        for(int side:new int[]{-1,1}){
            float x=64+side*25;
            c.save();c.rotate(side*16,x,39);
            oval(c,p,x,lion?37:26,lion?13:12,lion?14:24,light,base,ink);
            oval(c,p,x,lion?38:26,7,lion?8:17,0xffffcddf,0xffff76b2,0x00ffffff);
            c.restore();
            oval(c,p,64+side*16,111,13,9,light,base,ink);
        }
        oval(c,p,64,93,26,23,light,base,ink);
        oval(c,p,64,99,16,13,0xffffffff,light,0x00ffffff);
        oval(c,p,64,60,41,32,light,base,ink);
        oval(c,p,64,74,17,12,0xffffffff,light,0x00ffffff);
        for(int side:new int[]{-1,1}){
            float x=64+side*19;
            oval(c,p,x,61,8.1f,9.7f,0xff210d3b,lion?0xffb44128:0xff5450b5,0xff321742);
            p.setColor(Color.WHITE);c.drawCircle(x-2,57,3.3f,p);c.drawCircle(x+3,64,1.5f,p);
            p.setColor(0xafff6395);c.drawOval(x+side*9-6,70,x+side*9+6,76,p);
            oval(c,p,64+side*21,93,9,9,light,base,ink);
        }
        p.setColor(0xff612143);c.drawArc(58,65,70,78,0,180,true,p);
        p.setColor(0xffff7b9b);c.drawOval(61,74,67,77,p);
        if(lion){
            Path crown=new Path();crown.moveTo(50,29);crown.lineTo(45,10);crown.lineTo(58,17);
            crown.lineTo(64,4);crown.lineTo(70,17);crown.lineTo(83,10);crown.lineTo(78,29);crown.close();
            p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawPath(crown,p);
            p.setStyle(Paint.Style.FILL);p.setColor(0xffffde44);c.drawPath(crown,p);
            p.setColor(0xffef3586);c.drawCircle(64,22,4,p);
        }else{
            p.setColor(0xffffbe43);c.drawCircle(64,41,8,p);p.setColor(0xffb7eaff);c.drawCircle(67,38,7,p);
        }
        star(c,p,64,98,12,0xffffce38);
        star(c,p,14,85,6,0xffffdc71);star(c,p,114,33,5,0xfffff4bd);
        portraits[id]=image;return image;
    }
    private static void oval(Canvas c,Paint p,float x,float y,float w,float h,int top,int bottom,int border){
        p.setColor(Color.WHITE);p.setShader(new LinearGradient(0,y-h,0,y+h,top,bottom,CLAMP));
        c.drawOval(x-w,y-h,x+w,y+h,p);p.setShader(null);
        p.setColor(border);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);
        c.drawOval(x-w,y-h,x+w,y+h,p);p.setStyle(Paint.Style.FILL);
    }
    private static void star(Canvas c,Paint p,float x,float y,float r,int color){
        Path path=new Path();
        for(int i=0;i<10;i++){
            double angle=i*Math.PI/5;float a=(i%2==0?1:.51f)*r;
            float u=x+a*(float)Math.sin(angle),v=y-a*(float)Math.cos(angle);
            if(i==0)path.moveTo(u,v);else path.lineTo(u,v);
        }
        path.close();p.setColor(color);c.drawPath(path,p);
        p.setColor(0xffffffff);c.drawCircle(x-1,y-1,r*.2f,p);
    }
    static Bitmap sky(){
        Bitmap b=Bitmap.createBitmap(720,1440,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,0,1440,new int[]{0xff121342,0xff7036a6,0xffea7795,0xff24194a},null,CLAMP));
        c.drawPaint(p);p.setShader(null);
        java.util.Random r=new java.util.Random(73);
        for(int i=0;i<320;i++){p.setColor(0xcafeffff);c.drawCircle(r.nextInt(720),r.nextInt(1120),r.nextFloat()*2,p);}
        p.setShader(new RadialGradient(500,309,230,0xaffffbb0,0x00ffe881,CLAMP));c.drawCircle(500,309,230,p);p.setShader(null);
        p.setColor(0xffffedb1);c.drawCircle(500,309,106,p);
        for(int j=0;j<4;j++){
            p.setColor(new int[]{0xff93468a,0xff5c3378,0xff332860,0xff131846}[j]);
            Path ridge=new Path();ridge.moveTo(0,1440);
            for(int i=0;i<=24;i++)ridge.lineTo(i*30,1110+j*100-r.nextInt(85)-Math.abs(i-12)*9);
            ridge.lineTo(720,1440);ridge.close();c.drawPath(ridge,p);
        }
        for(int i=0;i<17;i++)star(c,p,r.nextInt(720),r.nextInt(960),4+r.nextInt(9),0xffffe398);
        return b;
    }
    static void effects(Canvas c,Paint p,StudioDesign d,float t){
        if(d.halo>0){
            int color=DailyRewards.COLORS[d.halo-1];
            p.setStyle(Paint.Style.STROKE);p.setColor(color);
            for(int n=0;n<3;n++){
                p.setAlpha(n==0?195:55);p.setStrokeWidth(n==0?4:13*n);
                c.drawCircle(0,-55,300+9*(float)Math.sin(t*2),p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        if(d.fireflies||d.halo>0)for(int i=0;i<22;i++){
            double a=i*2.4+t*(i%2==0?.41:-.27);
            float x=(float)Math.cos(a)*(305+i%4*20),y=(float)Math.sin(a)*315-42;
            float z=4+3*(float)Math.sin(t*3+i);
            p.setColor(d.halo>0?DailyRewards.COLORS[d.halo-1]:0xffffed98);
            p.setAlpha(55);c.drawCircle(x,y,z*2.5f,p);p.setAlpha(240);c.drawCircle(x,y,z,p);
            if(d.fireflies&&i%3==0){p.setStrokeWidth(2);c.drawLine(x-z*3,y,x+z*3,y,p);c.drawLine(x,y-z*3,x,y+z*3,p);}
        }
        p.setColor(Color.WHITE);
    }
}