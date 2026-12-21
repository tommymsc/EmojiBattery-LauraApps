package com.lauraapps.emojibattery;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.*;
import android.util.DisplayMetrics;
import java.io.IOException;

/** One renderer for the preview and the live and static wallpapers. */
public final class BatteryLockWallpaper {
    private BatteryLockWallpaper(){}
    private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;

    private static void halo(Canvas c, Paint p,float x,float y,float r,int color){
        p.setShader(new RadialGradient(x,y,r,color,color&0xffffff,CLAMP));
        c.drawCircle(x,y,r,p);
        p.setShader(null);
    }

    private static void glint(Canvas c,Paint p,float x,float y,float r){
        Path s=new Path();
        s.moveTo(x,y-r);
        s.quadTo(x,y,x+r*.72f,y);
        s.quadTo(x,y,x,y+r);
        s.quadTo(x,y,x-r*.72f,y);
        s.quadTo(x,y,x,y-r);
        p.setColor(0xE6FFF4DB);
        c.drawPath(s,p);
    }

    static Bitmap render(Context context,int theme,int snapshot,boolean preview) throws IOException {
        DisplayMetrics dm=context.getResources().getDisplayMetrics();
        int shortSide=Math.max(1,Math.min(dm.widthPixels,dm.heightPixels));
        int longSide=Math.max(dm.widthPixels,dm.heightPixels);
        float scale=Math.min(1f,Math.min((preview?480f:1440f)/shortSide,(preview?1080f:3120f)/longSide));
        int w=Math.max(1,Math.round(scale*shortSide)),h=Math.max(1,Math.round(scale*longSide));
        Bitmap art=BatteryArt.portrait(context,theme);
        if(art==null)throw new IOException("Missing mascot");
        Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(result);
        draw(c,art,theme,snapshot,snapshot>=0 && BatteryState.read(context).charging);
        return result;
    }

    static void draw(Canvas c,Bitmap art,int theme,int snapshot,boolean charging){
        int w=c.getWidth(),h=c.getHeight();
        c.save();
        c.scale(w/1000f,w/1000f);
        float height=1000f*h/w, cy=height*.54f;
        int accent=ThemeCatalog.accent(theme),base=ThemeCatalog.background(theme);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(0,0,780,height,new int[]{0xff090e27,base,0xff0b1029},
                new float[]{0,.54f,1},CLAMP));
        c.drawRect(0,0,1000,height,p);
        halo(c,p,90,cy-260,740,(accent&0xffffff)|0x99000000);
        halo(c,p,900,cy+360,810,0x883794fc);
        halo(c,p,430,cy+310,510,0xa4050626);
        java.util.Random stars=new java.util.Random(37);
        for(int i=0;i<95;i++){
            float x=stars.nextFloat()*1000,y=stars.nextFloat()*height;
            p.setColor(0x47ffffff);
            c.drawCircle(x,y,1+stars.nextFloat()*2.2f,p);
        }
        c.translate(500,cy);
        float fit=Math.min(1,height/1430f);
        c.scale(fit,fit);
        RectF frame=new RectF(-365,-365,365,365);
        p.setShader(new LinearGradient(-350,-360,250,355,new int[]{0x60ffffff,0x206976c4,0x51303869},null,CLAMP));
        c.drawRoundRect(frame,146,146,p);
        if(snapshot>0){
            float top=BatteryMath.fillTop(snapshot,frame.top,frame.bottom);
            Path mask=new Path();
            mask.addRoundRect(frame,146,146,Path.Direction.CW);
            c.save();
            c.clipPath(mask);
            p.setShader(new LinearGradient(0,-365,0,365,
                    (accent&0xffffff)|0xcf000000,0x991675dd,CLAMP));
            c.drawRect(-365,top,365,365,p);
            p.setShader(null);
            p.setColor(charging?0xff78ffbc:0xc4ffffff);
            c.drawRect(-365,top,365,top+4,p);
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setShader(new LinearGradient(-315,-370,250,360,new int[]{0xeaffffff,0x32ffffff,0x99b4edff},null,CLAMP));
        c.drawRoundRect(frame,146,146,p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        halo(c,p,0,-38,340,0x59fff4ef);
        c.save();
        c.scale(1,.17f);
        halo(c,p,0,1450,260,0x90070b23);
        c.restore();
        float size=snapshot<0?590:520;
        float center=snapshot<0?-8:-65;
        float ratio=size/Math.max(art.getWidth(),art.getHeight());
        float dx=art.getWidth()*ratio/2,dy=art.getHeight()*ratio/2;
        p.setColor(Color.WHITE);
        c.drawBitmap(art,null,new RectF(-dx,center-dy,dx,center+dy),p);
        glint(c,p,-281,-246,33);glint(c,p,-248,-282,12);
        glint(c,p,281,210,25);glint(c,p,304,165,11);
        glint(c,p,382,-393,26);glint(c,p,-393,375,19);
        if(snapshot>=0){
            p.setColor(0x980c102f);
            c.drawRoundRect(new RectF(-129,223,129,323),50,50,p);
            p.setColor(Color.WHITE);
            p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            p.setTextSize(62);p.setTextAlign(Paint.Align.CENTER);
            c.drawText(snapshot+"%",0,294,p);
        }
        c.restore();
    }
    static void apply(Context context,int theme,int snapshot) throws IOException {
        WallpaperManager manager=WallpaperManager.getInstance(context);
        if(!manager.isWallpaperSupported()||!manager.isSetWallpaperAllowed())throw new IOException("Wallpaper not allowed");
        Bitmap image=render(context,theme,snapshot,false);
        try{
            if(manager.setBitmap(image,null,false,WallpaperManager.FLAG_LOCK)==0)throw new IOException("Wallpaper update failed");
        }finally{image.recycle();}
    }
}
