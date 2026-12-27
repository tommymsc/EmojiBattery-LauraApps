package com.lauraapps.emojibattery;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;

public final class MiniService extends Service {
    static final String STORE="mini_pet_preview",CHANNEL="floating_pet";
    static boolean running;
    private WindowManager wm;
    private MiniArt pet;
    private SharedPreferences prefs;
    private boolean registered,adVisible;
    private final Application.ActivityLifecycleCallbacks lifecycle=new Application.ActivityLifecycleCallbacks(){
        public void onActivityStarted(Activity a){
            if(a.getClass().getName().equals("com.google.android.gms.ads.AdActivity")){adVisible=true;hide();}
        }
        public void onActivityStopped(Activity a){
            if(a.getClass().getName().equals("com.google.android.gms.ads.AdActivity")){adVisible=false;refresh();}
        }
        public void onActivityCreated(Activity a,Bundle b){}
        public void onActivityResumed(Activity a){}
        public void onActivityPaused(Activity a){}
        public void onActivitySaveInstanceState(Activity a,Bundle out){}
        public void onActivityDestroyed(Activity a){}
    };
    private final SharedPreferences.OnSharedPreferenceChangeListener changed=(p,k)->refresh();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private int retries;
    private final Runnable afterUnlock=new Runnable(){
        public void run(){
            if(!running)return;
            refresh();
            if(pet==null&&running&&++retries<8)ui.postDelayed(this,650);
        }
    };
    private final android.hardware.display.DisplayManager.DisplayListener displays=new android.hardware.display.DisplayManager.DisplayListener(){
        @Override public void onDisplayAdded(int id){}
        @Override public void onDisplayRemoved(int id){}
        @Override public void onDisplayChanged(int id){
            if(id!=Display.DEFAULT_DISPLAY||pet!=null)return;
            Display screen=getSystemService(android.hardware.display.DisplayManager.class).getDisplay(id);
            if(screen!=null&&screen.getState()==Display.STATE_ON){
                ui.removeCallbacks(afterUnlock);retries=0;ui.postDelayed(afterUnlock,350);
            }
        }
    };
    private final BroadcastReceiver events=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            String action=i.getAction();
            if(BuildConfig.DEBUG)android.util.Log.d("MiniPet","event "+action+" locked="+getSystemService(KeyguardManager.class).isKeyguardLocked());
            if(Intent.ACTION_SCREEN_OFF.equals(action)){
                ui.removeCallbacks(afterUnlock);hide();
            }else if(Intent.ACTION_USER_PRESENT.equals(action)||Intent.ACTION_SCREEN_ON.equals(action)){
                ui.removeCallbacks(afterUnlock);retries=0;
                // Keyguard can still be reported locked during the unlock transition.
                ui.postDelayed(afterUnlock,180);
            }else refresh();
        }
    };
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onCreate(){
        super.onCreate();getApplication().registerActivityLifecycleCallbacks(lifecycle);wm=getSystemService(WindowManager.class);prefs=getSharedPreferences(STORE,0);
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if((intent!=null&&"stop".equals(intent.getAction()))||!Settings.canDrawOverlays(this)
                ||(intent==null&&!prefs.getBoolean("enabled",false))){
            finishPet();return START_NOT_STICKY;
        }
        Context lang=AppLanguage.wrap(this);
        boolean es="es".equals(lang.getResources().getConfiguration().getLocales().get(0).getLanguage());
        String title=es?"Mini mascota":"Mini pet";
        NotificationManager manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,title,NotificationManager.IMPORTANCE_LOW));
        PendingIntent edit=PendingIntent.getActivity(this,0,new Intent(this,MiniActivity.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,MiniService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_widgets)
            .setContentTitle(title).setContentText(es?"Toca para moverla o desactivarla":"Tap to move or turn off")
            .setContentIntent(edit).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,R.drawable.ic_widgets),
                    es?"Desactivar":"Turn off",stop).build()).build();
        try{
            if(Build.VERSION.SDK_INT>=34)startForeground(731,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(731,n);
        }catch(RuntimeException e){finishPet();return START_NOT_STICKY;}
        running=true;prefs.edit().putBoolean("enabled",true).apply();
        if(!registered){
            IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);
            f.addAction(Intent.ACTION_USER_PRESENT);f.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            androidx.core.content.ContextCompat.registerReceiver(this,events,f,androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
            getSharedPreferences("style",0).registerOnSharedPreferenceChangeListener(changed);
            getSystemService(android.hardware.display.DisplayManager.class).registerDisplayListener(displays,ui);
            registered=true;
        }
        refresh();return START_STICKY;
    }
    private void finishPet(){
        prefs.edit().putBoolean("enabled",false).apply();running=false;hide();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    private void hide(){
        if(pet!=null){try{wm.removeViewImmediate(pet);}catch(IllegalArgumentException ignored){}pet=null;}
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);refresh();}
    private void refresh(){
        if(!running||adVisible)return;
        if(!Settings.canDrawOverlays(this)){finishPet();return;}
        if(!getSystemService(PowerManager.class).isInteractive()||getSystemService(KeyguardManager.class).isKeyguardLocked()){
            hide();return;
        }
        int w,h;
        if(Build.VERSION.SDK_INT>=30){
            WindowMetrics m=wm.getCurrentWindowMetrics();
            Insets in=m.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            w=m.getBounds().width()-in.left-in.right;h=m.getBounds().height()-in.top-in.bottom;
        }else{
            android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
            w=metrics.widthPixels;h=metrics.heightPixels;
        }
        int size=Math.round(prefs.getInt("size",52)*getResources().getDisplayMetrics().density);
        WindowManager.LayoutParams params=new WindowManager.LayoutParams(size,size*11/10,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.START;
        params.x=Math.round(Math.max(0,w-params.width)*prefs.getFloat("x",1f));
        params.y=Math.round(Math.max(0,h-params.height)*prefs.getFloat("y",0f));
        params.alpha=.78f;
        params.setTitle("EmojiBatteryMini");
        try{
            if(pet==null){pet=new MiniArt(this);wm.addView(pet,params);}
            else{pet.update();wm.updateViewLayout(pet,params);}
            if(BuildConfig.DEBUG)android.util.Log.d("MiniPet","shown "+params.x+","+params.y);
        }catch(RuntimeException unavailable){
            android.util.Log.w("MiniPet","Cannot attach floating pet",unavailable);finishPet();
        }
    }
    @Override public void onDestroy(){
        ui.removeCallbacksAndMessages(null);
        running=false;hide();
        if(registered){getSystemService(android.hardware.display.DisplayManager.class).unregisterDisplayListener(displays);unregisterReceiver(events);getSharedPreferences("style",0).unregisterOnSharedPreferenceChangeListener(changed);}
        getApplication().unregisterActivityLifecycleCallbacks(lifecycle);
        super.onDestroy();
    }
}