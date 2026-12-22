package com.lauraapps.emojibattery;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public class BatteryWidgetProvider extends AppWidgetProvider {
  static boolean ownWallpaper(Context context){
    try{
      android.app.WallpaperInfo current=android.app.WallpaperManager.getInstance(context).getWallpaperInfo();
      return current!=null && new ComponentName(context,BatteryWallpaperService.class).equals(current.getComponent());
    }catch(SecurityException unavailable){return false;}
  }
  private static final ExecutorService worker=Executors.newSingleThreadExecutor();
  private static boolean monitoring=false;
  private static final java.util.concurrent.atomic.AtomicBoolean pending=new java.util.concurrent.atomic.AtomicBoolean(false);
  private static int period=-1;
  private static int lastPercent=-2;private static boolean lastCharging;
  private static final android.content.BroadcastReceiver batteryMonitor=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){if(DayPlan.time(i)){int next=DayPlan.read(c).current();if(next!=period){period=next;refreshAsync(c);}return;}BatteryState state=BatteryState.read(c);if(state.percent!=lastPercent||state.charging!=lastCharging){lastPercent=state.percent;lastCharging=state.charging;refreshAsync(c);}}};
  private static synchronized void syncMonitor(Context app){
    boolean hasWidgets=AppWidgetManager.getInstance(app).getAppWidgetIds(new ComponentName(app,BatteryWidgetProvider.class)).length>0;
    if(hasWidgets&&!monitoring){monitoring=true;app.registerReceiver(batteryMonitor,DayPlan.events());}
    else if(!hasWidgets&&monitoring){monitoring=false;app.unregisterReceiver(batteryMonitor);}
  }
  public static void refreshAsync(Context c){Context app=c.getApplicationContext();syncMonitor(app);if(pending.compareAndSet(false,true))worker.execute(()->{pending.set(false);refresh(app);});}
  @Override public void onDisabled(Context c){syncMonitor(c.getApplicationContext());super.onDisabled(c);}
  @Override public void onUpdate(Context c,AppWidgetManager am,int[] ids){if(ids.length>0)c.getSharedPreferences("widget_pin",0).edit().remove("requested_at").apply();refreshAsync(c);}
  @Override public void onDeleted(Context c,int[] ids){
    SharedPreferences.Editor e=c.getSharedPreferences("widget_themes",0).edit();
    for(int id:ids)e.remove("theme_"+id);
    e.apply();
    super.onDeleted(c,ids);
  }
  @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);String a=i.getAction();if(Intent.ACTION_WALLPAPER_CHANGED.equals(a)||Intent.ACTION_POWER_CONNECTED.equals(a)||Intent.ACTION_POWER_DISCONNECTED.equals(a)||Intent.ACTION_BATTERY_LOW.equals(a)||Intent.ACTION_BATTERY_OKAY.equals(a))refreshAsync(c);}
  @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager am,int id,Bundle b){super.onAppWidgetOptionsChanged(c,am,id,b);refreshAsync(c);}
  public static void applyToAll(Context c){
    AppWidgetManager manager=AppWidgetManager.getInstance(c);
    int[] ids=manager.getAppWidgetIds(new ComponentName(c,BatteryWidgetProvider.class));
    SharedPreferences.Editor editor=c.getSharedPreferences("widget_themes",0).edit();
    int selected=ThemeCatalog.load(c);
    for(int id:ids)editor.putInt("theme_"+id,selected);
    editor.apply();
    refreshAsync(c);
  }
  public static void refresh(Context c){AppWidgetManager am=AppWidgetManager.getInstance(c);int[] ids=am.getAppWidgetIds(new ComponentName(c,BatteryWidgetProvider.class));if(ids.length==0)return;
    boolean hide=ownWallpaper(c);
    for(int id:ids){
      if(hide)am.updateAppWidget(id,new RemoteViews(c.getPackageName(),R.layout.widget_hidden));
      else updateOne(c,am,id);
    }}
  private static void updateOne(Context c,AppWidgetManager am,int id){
    Bundle opts=am.getAppWidgetOptions(id);float d=c.getResources().getDisplayMetrics().density;
    int w=(int)(Math.max(180,opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,210))*d);
    int h=(int)(Math.max(110,opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,125))*d);
    float factor=Math.min(1f,640f/Math.max(w,h));w=(int)(w*factor);h=(int)(h*factor);
    BatteryState b=BatteryState.read(c);RemoteViews rv=new RemoteViews(c.getPackageName(),R.layout.widget_battery);
    SharedPreferences prefs=c.getSharedPreferences("widget_themes",0);
    String key="theme_"+id;
    int style=prefs.getInt(key,-1);
    if(style<0){style=ThemeCatalog.load(c);prefs.edit().putInt(key,style).apply();}
    rv.setImageViewBitmap(R.id.widget_image,BatteryLockWallpaper.card(c,ThemeCatalog.resolve(c,style,b.percent,b.charging),b.percent,b.charging,Math.max(1,Math.min(w,h))));
    Intent launch=new Intent(c,MainActivity.class);launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent pi=PendingIntent.getActivity(c,0,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    rv.setOnClickPendingIntent(R.id.widget_image,pi);am.updateAppWidget(id,rv);
  }
}
