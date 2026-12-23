package com.lauraapps.emojibattery;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.view.View;
import android.widget.RemoteViews;

final class WidgetDesign {
    static final int MINI=0,SQUARE=1,WIDE=2;
    private static final Class<?>[] PROVIDERS={MiniWidgetProvider.class,BatteryWidgetProvider.class,WideWidgetProvider.class};
    private static final int[] LAYOUTS={R.layout.widget_mini,R.layout.widget_battery,R.layout.widget_wide};
    final int size;
    int transparency;
    boolean clock,date;
    WidgetDesign(int size){this.size=size;clock=date=size==WIDE;}
    static ComponentName provider(Context c,int size){return new ComponentName(c,PROVIDERS[size]);}
    static int[] ids(Context c,int size){return AppWidgetManager.getInstance(c).getAppWidgetIds(provider(c,size));}
    static int count(Context c){int count=0;for(int n=0;n<3;n++)count+=ids(c,n).length;return count;}
    static WidgetDesign read(Context c,int size){
        WidgetDesign d=new WidgetDesign(size);
        SharedPreferences s=c.getSharedPreferences("widget_layout",0);
        d.transparency=Math.max(0,Math.min(100,s.getInt("clear"+size,0)));
        d.clock=size!=MINI&&s.getBoolean("clock"+size,d.clock);
        d.date=size!=MINI&&s.getBoolean("date"+size,d.date);
        return d;
    }
    void save(Context c){
        c.getSharedPreferences("widget_layout",0).edit().putInt("clear"+size,transparency)
            .putBoolean("clock"+size,clock).putBoolean("date"+size,date).putInt("last",size).apply();
    }
    boolean showClock(boolean live){return live||size!=MINI&&clock;}
    boolean showDate(){return size!=MINI&&date;}
    int opacity(){return (100-transparency)*255/100;}
    private Bitmap backdrop(Context c,int theme,boolean live){
        int w=size==WIDE?480:size==MINI?180:320,h=size==WIDE?132:w;
        Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        float radius=h*.21f;
        RectF area=new RectF(0,0,w,h);
        Path mask=new Path();mask.addRoundRect(area,radius,radius,Path.Direction.CW);canvas.clipPath(mask);
        Bitmap scene=live?null:SeasonArt.current(c);
        if(scene!=null){
            StudioDesign design=StudioDesign.live(c);
            float scale=design.v[StudioDesign.SCENE]==SeasonArt.PHOTO?design.cropScale(w,h,scene.getWidth(),scene.getHeight()):
                Math.max(w/(float)scene.getWidth(),h/(float)scene.getHeight());
            float bw=scene.getWidth()*scale,bh=scene.getHeight()*scale;
            float x=design.v[StudioDesign.SCENE]==SeasonArt.PHOTO?design.offset(bw-w,true):(w-bw)/2;
            float y=design.v[StudioDesign.SCENE]==SeasonArt.PHOTO?design.offset(bh-h,false):(h-bh)*.24f;
            canvas.drawBitmap(scene,null,new RectF(x,y,x+bw,y+bh),p);
            canvas.drawColor(0x6508102e);
        }else{
            boolean mint=StudioDesign.live(c).mint;
            p.setShader(new LinearGradient(0,0,w,h,new int[]{mint?0xff063d54:ThemeCatalog.background(theme),mint?0xff55ffcd:ThemeCatalog.accent(theme),0xff182055},null,Shader.TileMode.CLAMP));
            canvas.drawRect(area,p);p.setShader(null);canvas.drawColor(0x74100e3a);
        }
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setColor(0x97bcf6ff);
        canvas.drawRoundRect(area,radius,radius,p);
        if(opacity()<255)canvas.drawColor(opacity()<<24,PorterDuff.Mode.DST_IN);
        return bitmap;
    }
    private Bitmap foreground(Context c,int theme,BatteryState state){
        int w=size==WIDE?360:size==MINI?180:320,h=size==WIDE?136:w;
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Bitmap pet=BatteryArt.portrait(c,theme);
        int level=state.percent;boolean wide=size==WIDE;
        if(pet!=null){
            pet=FaceArt.express(pet,FaceArt.index(theme),DayPlan.mood(DayPlan.read(c).current(),level,state.charging,false));
            float cx=wide?78:w*.5f,cy=wide?h*.5f:h*.365f;
            float scale=(wide?126:h*.72f)/Math.max(pet.getWidth(),pet.getHeight());
            float dx=pet.getWidth()*scale*.5f,dy=pet.getHeight()*scale*.5f;
            canvas.drawBitmap(pet,null,new RectF(cx-dx,cy-dy,cx+dx,cy+dy),p);
        }
        float cx=wide?244:w*.5f,cy=wide?60:h*.825f;
        float half=wide?96:w*.344f,r=wide?40:h*.138f;
        p.setColor(0xed0a1132);canvas.drawRoundRect(cx-half,cy-r,cx+half,cy+r,r,r,p);
        String percent=level<0?"—":level+"%";
        p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(wide?52:h*.186f);
        float offset=state.charging?p.getTextSize()*.32f:0;
        canvas.drawText(percent,cx+offset,cy-(p.ascent()+p.descent())*.5f,p);
        if(state.charging){
            float x=cx+offset-p.measureText(percent)/2-r*.37f;
            Path bolt=new Path();bolt.moveTo(x+r*.21f,cy-r*.7f);bolt.lineTo(x-r*.36f,cy+r*.06f);
            bolt.lineTo(x,cy+r*.06f);bolt.lineTo(x-r*.18f,cy+r*.7f);
            bolt.lineTo(x+r*.37f,cy-r*.08f);bolt.lineTo(x,cy-r*.08f);bolt.close();
            p.setColor(0xff7efbff);canvas.drawPath(bolt,p);
        }
        if(level>=0){
            float y=wide?111:h*.956f,thick=wide?10:h*.036f;
            p.setColor(0xce222843);canvas.drawRoundRect(cx-half,y,cx+half,y+thick,thick,thick,p);
            p.setColor(BatteryMath.fillColor(level));
            canvas.drawRoundRect(cx-half,y,cx-half+2*half*Math.min(100,level)/100f,y+thick,thick,thick,p);
        }
        return b;
    }
    RemoteViews render(Context c,boolean live){
        BatteryState battery=BatteryState.read(c);
        int theme=ThemeCatalog.resolve(c,ThemeCatalog.load(c),battery.percent,battery.charging);
        RemoteViews rv=new RemoteViews(c.getPackageName(),LAYOUTS[size]);
        rv.setImageViewBitmap(R.id.widget_bg,backdrop(c,theme,live));
        rv.setViewVisibility(R.id.widget_image,live?View.GONE:View.VISIBLE);
        if(!live){
            rv.setImageViewBitmap(R.id.widget_image,foreground(c,theme,battery));
            rv.setContentDescription(R.id.widget_image,battery.percent<0?c.getString(R.string.unknown):
                c.getString(R.string.battery_level)+" "+battery.percent+"%"+(battery.charging?" "+c.getString(R.string.charging):""));
        }
        boolean time=showClock(live),calendar=showDate();
        rv.setViewVisibility(R.id.widget_info,time||calendar?View.VISIBLE:View.GONE);
        rv.setViewVisibility(R.id.widget_clock,time?View.VISIBLE:View.GONE);
        rv.setViewVisibility(R.id.widget_date,calendar?View.VISIBLE:View.GONE);
        Intent launch=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        rv.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,0,launch,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        return rv;
    }
}