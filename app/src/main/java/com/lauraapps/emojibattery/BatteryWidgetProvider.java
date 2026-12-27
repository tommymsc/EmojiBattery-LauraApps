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
    boolean hasWidgets=WidgetDesign.count(app)>0;
    if(hasWidgets&&!monitoring){monitoring=true;androidx.core.content.ContextCompat.registerReceiver(app,batteryMonitor,DayPlan.events(),androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);}
    else if(!hasWidgets&&monitoring){monitoring=false;app.unregisterReceiver(batteryMonitor);}
  }
  public static void refreshAsync(Context c){Context app=c.getApplicationContext();syncMonitor(app);if(pending.compareAndSet(false,true))worker.execute(()->{pending.set(false);refresh(app);});}
  @Override public void onDisabled(Context c){syncMonitor(c.getApplicationContext());super.onDisabled(c);}
  @Override public void onReceive(Context c,Intent intent){
    super.onReceive(c,intent);
    String a=intent.getAction();
    if(!AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(a)
         &&!AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED.equals(a)
         &&!AppWidgetManager.ACTION_APPWIDGET_ENABLED.equals(a)
         &&!Intent.ACTION_WALLPAPER_CHANGED.equals(a)&&!Intent.ACTION_POWER_CONNECTED.equals(a)
         &&!Intent.ACTION_POWER_DISCONNECTED.equals(a)&&!Intent.ACTION_BATTERY_LOW.equals(a)
         &&!Intent.ACTION_BATTERY_OKAY.equals(a))return;
    Context app=c.getApplicationContext();
    if(AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(a)){
      for(int n=0;n<3;n++){
        if(WidgetDesign.provider(app,n).equals(intent.getComponent())&&WidgetDesign.ids(app,n).length>0)
          app.getSharedPreferences("widget_pin",0).edit().remove("requested_at_"+n).apply();
      }
    }
    syncMonitor(app);
    PendingResult result=goAsync();
    worker.execute(()->{try{refresh(app);}finally{if(result!=null)result.finish();}});
  }
  public static void applyToAll(Context c){refreshAsync(c);}
  public static void refresh(Context c){
    AppWidgetManager am=AppWidgetManager.getInstance(c);
    boolean live=ownWallpaper(c);
    for(int n=0;n<3;n++){
      int[] ids=WidgetDesign.ids(c,n);
      if(ids.length==0)continue;
      am.updateAppWidget(ids,WidgetDesign.read(c,n).render(c,live));
    }
  }
}