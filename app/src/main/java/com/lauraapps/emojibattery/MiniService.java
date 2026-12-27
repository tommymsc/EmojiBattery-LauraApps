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
    private WindowManager.LayoutParams layout;
    private int maxX,maxY;
    private boolean dragging;
    private float downX,downY;
    private int originX,originY;
    private int slop;
    private static java.lang.ref.WeakReference<MiniService> live=new java.lang.ref.WeakReference<>(null);
    private static int editors;
    static void editor(boolean visible){
        editors=Math.max(0,editors+(visible?1:-1));
        MiniService instance=live.get();
        if(instance!=null){
            if(editors>0)instance.hide();
            else instance.refresh();
        }
    }
    private boolean touch(View v,MotionEvent e){
        if(v!=pet||layout==null)return false;
        int event=e.getActionMasked();
        if(event==MotionEvent.ACTION_DOWN){
            downX=e.getRawX();downY=e.getRawY();
            originX=layout.x;originY=layout.y;dragging=false;
            return true;
        }
        if(event==MotionEvent.ACTION_CANCEL){
            dragging=false;refresh();return true;
        }
        if(event!=MotionEvent.ACTION_MOVE&&event!=MotionEvent.ACTION_UP)return true;
        float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
        if(!dragging&&dx*dx+dy*dy>slop*slop)dragging=true;
        if(dragging){
            layout.x=Math.max(0,Math.min(maxX,originX+Math.round(dx)));
            layout.y=Math.max(0,Math.min(maxY,originY+Math.round(dy)));
            try{wm.updateViewLayout(v,layout);}
            catch(IllegalArgumentException|WindowManager.BadTokenException lost){hide();return true;}
            if(event==MotionEvent.ACTION_UP){
                dragging=false;
                prefs.edit().putFloat("x",layout.x/(float)Math.max(1,maxX))
                    .putFloat("y",layout.y/(float)Math.max(1,maxY)).apply();
                pet.react(PetGesture.HELLO);
                if(BuildConfig.DEBUG)android.util.Log.d("MiniPet","dragged "+layout.x+","+layout.y);
            }
        }else if(event==MotionEvent.ACTION_UP){
            if(e.getEventTime()-e.getDownTime()>=800){
                prefs.edit().putBoolean("interactive",false).apply();
                refresh();
                android.widget.Toast.makeText(AppLanguage.wrap(this),R.string.mini_locked,android.widget.Toast.LENGTH_LONG).show();
            }else v.performClick();
        }
        return true;
    }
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
        super.onCreate();live=new java.lang.ref.WeakReference<>(this);slop=ViewConfiguration.get(this).getScaledTouchSlop();getApplication().registerActivityLifecycleCallbacks(lifecycle);wm=getSystemService(WindowManager.class);prefs=getSharedPreferences(STORE,0);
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
        dragging=false;layout=null;
        if(pet!=null){try{wm.removeViewImmediate(pet);}catch(IllegalArgumentException ignored){}pet=null;}
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);dragging=false;refresh();}
    private void refresh(){
        if(!running)return;
        if(!Settings.canDrawOverlays(this)){finishPet();return;}
        if(adVisible||editors>0)return;
        if(!getSystemService(PowerManager.class).isInteractive()||getSystemService(KeyguardManager.class).isKeyguardLocked()){
            hide();return;
        }
        if(dragging&&pet!=null){pet.update();return;}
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
        boolean interactive=prefs.getBoolean("interactive",false);
        WindowManager.LayoutParams params=new WindowManager.LayoutParams(size,size*11/10,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|(interactive?0:WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
            PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.START;
        maxX=Math.max(0,w-params.width);maxY=Math.max(0,h-params.height);
        params.x=Math.round(maxX*prefs.getFloat("x",1f));
        params.y=Math.round(maxY*prefs.getFloat("y",0f));
        params.alpha=Math.min(interactive?1f:.78f,prefs.getInt("opacity",78)/100f);
        layout=params;
        params.setTitle("EmojiBatteryMini");
        try{
            if(pet==null){
                pet=new MiniArt(this);
                pet.setOnTouchListener(this::touch);
                pet.setOnClickListener(v->{
                    if(BuildConfig.DEBUG)android.util.Log.d("MiniPet","tap");
                    pet.react(PetGesture.LOVE);
                });
                wm.addView(pet,params);
                pet.react(PetGesture.HELLO);
            }
            else{pet.update();wm.updateViewLayout(pet,params);}
            if(BuildConfig.DEBUG){
                android.util.Log.d("MiniPet","shown "+params.x+","+params.y+" interactive="+interactive);
                MiniArt current=pet;
                current.postDelayed(()->{
                    if(current!=pet)return;
                    int[] loc=new int[2];current.getLocationOnScreen(loc);
                    android.util.Log.d("MiniPet","center "+(loc[0]+current.getWidth()/2)+","+(loc[1]+current.getHeight()/2));
                },350);
            }
        }catch(RuntimeException unavailable){
            android.util.Log.w("MiniPet","Cannot attach floating pet",unavailable);finishPet();
        }
    }
    @Override public void onDestroy(){
        live.clear();ui.removeCallbacksAndMessages(null);
        running=false;hide();
        if(registered){getSystemService(android.hardware.display.DisplayManager.class).unregisterDisplayListener(displays);unregisterReceiver(events);getSharedPreferences("style",0).unregisterOnSharedPreferenceChangeListener(changed);}
        getApplication().unregisterActivityLifecycleCallbacks(lifecycle);
        super.onDestroy();
    }
}