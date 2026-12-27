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

    private static void classic(Canvas c,Paint p,int base,int accent,float cy,float height){
        p.setShader(new LinearGradient(0,0,780,height,new int[]{0xff090e27,base,0xff0b1029},
                new float[]{0,.54f,1},CLAMP));
        c.drawRect(0,0,1000,height,p);
        halo(c,p,90,cy-260,740,(accent&0xffffff)|0x99000000);
        halo(c,p,900,cy+360,810,0x883794fc);
        halo(c,p,430,cy+310,510,0xa4050626);
        java.util.Random stars=new java.util.Random(37);
        for(int i=0;i<24;i++){
            float x=stars.nextFloat()*1000,y=stars.nextFloat()*height;
            halo(c,p,x,y,16+stars.nextFloat()*94,(accent&0xffffff)|0x39000000);
        }
        for(int i=0;i<95;i++){
            float x=stars.nextFloat()*1000,y=stars.nextFloat()*height;
            p.setColor(0x47ffffff);
            c.drawCircle(x,y,1+stars.nextFloat()*2.2f,p);
        }
    }
    // A single low-resolution layer per active scene. Text, level and pet stay at native resolution.
    static final class Sky {
        private Bitmap layer;
        private int tint,background;
        private float previous;
        private RectF bounds;
        void draw(Canvas c,Paint p,int base,int accent,float height){
            if(layer==null||previous!=height||tint!=accent||background!=base){
                int rows=Math.max(1,Math.min(960,Math.round(360*height/1000)));
                layer=Bitmap.createBitmap(360,rows,Bitmap.Config.ARGB_8888);
                Canvas backing=new Canvas(layer);
                backing.scale(.36f,rows/height);
                classic(backing,new Paint(Paint.ANTI_ALIAS_FLAG),base,accent,height*.54f,height);
                previous=height;tint=accent;background=base;
                bounds=new RectF(0,0,1000,height);
            }
            c.drawBitmap(layer,null,bounds,p);
        }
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

    static Bitmap card(Context context,int theme,int level,boolean charging){
        return card(context,theme,level,charging,480);
    }
    static Bitmap card(Context context,int theme,int level,boolean charging,int size){
        Bitmap art=BatteryArt.portrait(context,theme);
        if(art==null)return BatteryArt.draw(context,540,335,theme,level,charging);
        Bitmap bitmap=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);
        Path bounds=new Path();
        bounds.addRoundRect(new RectF(0,0,size,size),size*.19f,size*.19f,Path.Direction.CW);
        canvas.clipPath(bounds);
        // Crop around the badge using the same portrait geometry as the full wallpaper.
        DisplayMetrics dm=context.getResources().getDisplayMetrics();
        float aspect=(float)Math.max(dm.widthPixels,dm.heightPixels)/Math.max(1,Math.min(dm.widthPixels,dm.heightPixels));
        float zoom=1.16f/Math.min(1f,aspect/1.43f);
        canvas.translate(size*.5f,size*.5f);
        canvas.scale(zoom,zoom);
        canvas.translate(-size*.5f,-size*aspect*.54f);
        paintScene(canvas,art,theme,level,charging,0f,size,size*aspect,false,null,-1,SeasonArt.current(context),PetPosition.read(context));
        return bitmap;
    }

    static Bitmap render(Context context,int theme,int snapshot,boolean preview,boolean lock) throws IOException {
        DisplayMetrics dm=context.getResources().getDisplayMetrics();
        int shortSide=Math.max(1,Math.min(dm.widthPixels,dm.heightPixels));
        int longSide=Math.max(dm.widthPixels,dm.heightPixels);
        float scale=Math.min(1f,Math.min((preview?480f:1440f)/shortSide,(preview?1080f:3120f)/longSide));
        int w=Math.max(1,Math.round(scale*shortSide)),h=Math.max(1,Math.round(scale*longSide));
        Bitmap art=BatteryArt.portrait(context,theme);
        if(art==null)throw new IOException("Missing mascot");
        Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(result);
        paintScene(c,art,theme,snapshot,snapshot>=0 && BatteryState.read(context).charging,0f,w,h,lock,null,-1,SeasonArt.current(context),PetPosition.read(context));
        return result;
    }

    static void draw(Canvas c,Bitmap art,int theme,int snapshot,boolean charging){
        draw(c,art,theme,snapshot,charging,0f);
    }
    static void draw(Canvas c,Bitmap art,int theme,int snapshot,boolean charging,float pulse){
        draw(c,art,theme,snapshot,charging,pulse,false);
    }
    static void draw(Canvas c,Bitmap art,int theme,int snapshot,boolean charging,float pulse,boolean lock){
        paintScene(c,art,theme,snapshot,charging,pulse,c.getWidth(),c.getHeight(),lock);
    }
    private static void paintScene(Canvas c,Bitmap art,int theme,int snapshot,boolean charging,float pulse,float w,float h,boolean lock){
        paintScene(c,art,theme,snapshot,charging,pulse,w,h,lock,null,-1,null,PetPosition.CENTER);
    }
    static void animate(Canvas c, Bitmap art,int theme,int level,boolean charging,boolean lock,
                        MascotMotion pose,float progress,float width,float height,Bitmap season){
        animate(c,art,theme,level,charging,lock,pose,progress,width,height,season,PetPosition.CENTER);
    }
    static void animate(Canvas c,Bitmap art,int theme,int level,boolean charging,boolean lock,
                        MascotMotion pose,float progress,float width,float height,Bitmap season,PetPosition position){
        float pulse=progress<0?0:(float)Math.sin(Math.PI*progress);
        paintScene(c,art,theme,level,charging,pulse,width,height,lock,pose,progress,season,position);
    }
    private static void paintScene(Canvas c,Bitmap art,int theme,int snapshot,boolean charging,float pulse,float w,float h,boolean lock,MascotMotion pose,float progress,Bitmap season,PetPosition position){
        c.save();
        c.scale(w/1000f,w/1000f);
        float height=1000f*h/w;
        float cy=height*.54f;
        int accent=ThemeCatalog.accent(theme),base=ThemeCatalog.background(theme);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
        StudioDesign design=position.design;
        if(design.mint&&season==null){accent=0xff45ffda;base=0xff07536a;}
        int[] look=design.v;
        boolean warning=design.slot>=0&&DayPlan.low(snapshot);
        boolean solo=design.solo();
        if(season!=null && look[StudioDesign.SCENE]==SeasonArt.PHOTO && SeasonArt.identify(season)==0){
            float k=design.cropScale(1000,height,season.getWidth(),season.getHeight());
            float pw=k*season.getWidth(),ph=k*season.getHeight();
            float left=design.offset(pw-1000,true),top=design.offset(ph-height,false);
            c.drawBitmap(season,null,new RectF(left,top,left+pw,top+ph),p);
        }else if(season!=null){
            float scale=Math.max(1000f/season.getWidth(),height/season.getHeight());
            float dx=(scale*season.getWidth()-1000)/2,dy=(scale*season.getHeight()-height)/2;
            p.setFilterBitmap(true);
            c.drawBitmap(season,null,new RectF(-dx,-dy,1000+dx,height+dy),p);
            p.setColor(0x23071426);c.drawRect(0,0,1000,height,p);
            halo(c,p,490,cy,410,(accent&0xffffff)|0x43000000);
            if(pose!=null)pose.fx.paint(c,p,height,look[StudioDesign.SCENE]==SeasonArt.DREAM?7:SeasonArt.identify(season),pose.seconds);
        }else{
            if(pose==null)classic(c,p,base,accent,cy,height);
            else pose.sky.draw(c,p,base,accent,height);
        }
        p.setAlpha(255); // Do not inherit the opacity of the background stars.
        c.translate(500,cy);
        float fit=Math.min(1,height/1430f);
        c.scale(fit,fit);
        RectF frame=new RectF(-365,-365,365,365);
        if(!solo){
        p.setAlpha(look[StudioDesign.ALPHA]*255/100);
        int tone=BatteryMath.fillColor(snapshot);
        int tint=tone&0xffffff;
        p.setShader(new LinearGradient(-350,-360,250,355,
                new int[]{0x59ffffff,snapshot<0?0x206976c4:0x27000000|tint,0x63303869},null,CLAMP));
        c.drawRoundRect(frame,146,146,p);
        p.setShader(null);
        if(snapshot>0){
            float top=BatteryMath.fillTop(snapshot,frame.top,frame.bottom);
            Path mask=new Path();
            mask.addRoundRect(frame,146,146,Path.Direction.CW);
            c.save();
            c.clipPath(mask);
            float wave=Math.min(10f, Math.min(top-frame.top,frame.bottom-top)*.5f);
            Path liquid=new Path();
            if(pose!=null)wave*=(float)Math.cos(pose.seconds*2.4);
            liquid.moveTo(-365,top);
            liquid.cubicTo(-145,top-wave*3,145,top+wave*3,365,top);
            liquid.lineTo(365,367);
            liquid.lineTo(-365,367);
            liquid.close();
            p.setShader(new LinearGradient(0,top,0,366,0xe9000000|tint,0xa9000000|tint,CLAMP));
            c.drawPath(liquid,p);
            p.setShader(null);
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);
        p.setAlpha(255);
        p.setStrokeWidth(charging?7f+4f*pulse:5f);
        int edge=charging?0xff68eaff:snapshot<0?0x99b4edff:tone;
        p.setShader(new LinearGradient(-315,-370,250,360,new int[]{0xeaffffff,edge,edge},null,CLAMP));
        if(look[StudioDesign.BORDER]==1){
            int g=look[StudioDesign.FRAME]-1;
            if(g==16){
                p.setStrokeWidth(14);
                p.setShader(new LinearGradient(-365,-320,365,320,new int[]{0xff68ffff,0xffcb91ff,0xffff91cd,0xffffdf79,0xff63fada},null,CLAMP));
                c.drawRoundRect(frame,146,146,p);p.setStrokeWidth(3);
                c.drawRoundRect(-348,-348,348,348,130,130,p);
            }else if(g>=0&&g<PetAlbum.GROUPS){
                int a=PetAlbum.EDGE[g],b=PetAlbum.GLEAM[g];
                p.setStrokeWidth(12);
                p.setShader(new LinearGradient(-365,-365,365,365,new int[]{a,0xffffffff,b,a,b},null,CLAMP));
                c.drawRoundRect(frame,146,146,p);
                p.setStrokeWidth(3);
                c.drawRoundRect(-350,-350,350,350,132,132,p);
                p.setShader(null);p.setStyle(Paint.Style.FILL);
                for(int k=-2;k<=2;k++){
                    float x=k*36f,r=k==0?15:8;
                    p.setColor(k%2==0?a:b);
                    c.save();c.translate(x,-365);c.rotate(45);c.drawRect(-r,-r,r,r,p);c.restore();
                }
            }else c.drawRoundRect(frame,146,146,p);
        }
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        halo(c,p,0,-38,340,((look[StudioDesign.GLOW]*89/100)<<24)|0xfff4ef);
        c.save();
        c.scale(1,.17f);
        halo(c,p,0,1450,pose==null?260:260+pose.y*1.8f,0x90070b23);
        c.restore();
        }
        DailyArt.effects(c,p,design,pose==null?0:pose.seconds);
        if(pose==null)art=FaceArt.express(art,FaceArt.index(theme),DayPlan.mood(design.slot,snapshot,charging,progress>=0));
        if(!solo&&pose!=null)pose.chargeArt.draw(c,pose.effect,progress,false);
        float size=pose==null?(snapshot<0?590:520):(snapshot<0?524:474);
        size*=look[StudioDesign.SIZE]/100f;
        float center=solo?0:snapshot<0?-8:-65;
        float ratio=size/Math.max(art.getWidth(),art.getHeight());
        float dx=art.getWidth()*ratio/2,dy=art.getHeight()*ratio/2;
        p.setColor(Color.WHITE);
        c.save();
        float px=position.x+(pose==null?0:pose.x),py=position.y+(pose==null?0:pose.y);
        c.translate(Math.max(-79,Math.min(79,px)),Math.max(-87,Math.min(35,py)));
        if(pose!=null){
            if(design.dance&&pose.action==null&&progress<0&&snapshot>15&&design.slot<2){
                double phase=pose.seconds*4.6;
                c.translate(6*(float)Math.sin(phase),-9*(float)Math.pow(Math.sin(phase),2));
                c.rotate(3*(float)Math.sin(phase),0,center);
            }
            c.rotate(pose.angle,0,center);
        }
        if(pose!=null)pose.draw(c,p,art,dx,dy,center);
        else c.drawBitmap(art,null,new RectF(-dx,center-dy,dx,center+dy),p);
        c.restore();
        if(solo&&!warning){c.restore();return;}
        if(!solo){
        if(pose!=null)pose.accents.draw(c,p,pose,center);
        if(pose!=null)pose.chargeArt.draw(c,pose.effect,progress,true);
        float twinkle=pose==null?0:(float)Math.sin(pose.seconds*3);
        glint(c,p,-281,-246,33+8*twinkle);glint(c,p,-248,-282,12);
        glint(c,p,281,210,25-7*twinkle);glint(c,p,304,165,11);
        glint(c,p,382,-393,26);glint(c,p,-393,375,19);
        }
        int badge=warning?0:look[StudioDesign.BADGE];
        if(snapshot>=0&&badge!=3){
            p.setColor(warning?0xffab1039:badge==1?Color.WHITE:0xff101533);
            if(badge!=2)c.drawRoundRect(new RectF(-151,216,151,328),50,50,p);
            else p.setShadowLayer(9,0,3,0xff080f36);
            p.setColor(badge==1?0xff101533:Color.WHITE);
            p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            p.setTextSize(68);p.setTextAlign(Paint.Align.CENTER);
            c.drawText(snapshot+"%",charging?21:0,296,p);
            if(charging){
                p.setColor(badge==1?0xff046581:0xff86f3ff);
                c.save();c.translate(-19,0);
                Path bolt=new Path();
                bolt.moveTo(-71,239);bolt.lineTo(-103,277);bolt.lineTo(-84,277);
                bolt.lineTo(-90,305);bolt.lineTo(-58,264);bolt.lineTo(-77,264);bolt.close();
                c.drawPath(bolt,p);c.restore();
            }
        }
        c.restore();
    }
    static android.net.Uri export(Context context,int theme) throws IOException {
        java.io.File dir=new java.io.File(context.getCacheDir(),"wallpaper");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Wallpaper cache");
        java.io.File file=new java.io.File(dir,"emoji.png");
        Bitmap image=render(context,theme,BatteryState.read(context).percent,false,true);
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){
            if(!image.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG export");
        }finally{image.recycle();}
        return androidx.core.content.FileProvider.getUriForFile(context,context.getPackageName()+".wallpaper",file);
    }
    static int apply(Context context,int theme,int snapshot,int expected) throws IOException {
        WallpaperManager manager=WallpaperManager.getInstance(context);
        if(!manager.isWallpaperSupported()||!manager.isSetWallpaperAllowed())throw new IOException("Wallpaper not allowed");
        Bitmap image=render(context,theme,snapshot,false,true);
        try{
            if(expected>0 && manager.getWallpaperId(WallpaperManager.FLAG_LOCK)!=expected)return 0;
            int id=manager.setBitmap(image,null,false,WallpaperManager.FLAG_LOCK);
            if(id<=0)throw new IOException("Wallpaper update failed");
            for(int i=0;i<5;i++){
                android.os.SystemClock.sleep(200);
                if(manager.getWallpaperId(WallpaperManager.FLAG_LOCK)==id){
                    if(BuildConfig.DEBUG)android.util.Log.d("EmojiLock","verified lock id="+id+" level="+snapshot);
                    return id;
                }
            }
            throw new IOException("Lock wallpaper not confirmed");
        }finally{image.recycle();}
    }
}
