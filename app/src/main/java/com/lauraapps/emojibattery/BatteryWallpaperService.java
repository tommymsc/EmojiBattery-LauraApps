package com.lauraapps.emojibattery;

import android.content.*;
import android.graphics.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public final class BatteryWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine(){return new BatteryEngine();}

    private final class BatteryEngine extends Engine {
        private boolean visible,ready,listening;
        private int lastPercent=-2,lastTheme=-1;
        private boolean lastCharging,lastLock;
        private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
        private float pulse;
        private int phase;
        private final Runnable shimmer=new Runnable(){
            @Override public void run(){
                if(!visible || !ready || !lastCharging)return;
                pulse=(float)Math.sin(Math.PI*(++phase)/12);
                render(BatteryState.read(BatteryWallpaperService.this),true);
                if(phase<12)handler.postDelayed(this,100);
            }
        };
        private final SharedPreferences.OnSharedPreferenceChangeListener changed=(prefs,key)->{
            if(visible && ready)render(BatteryState.read(BatteryWallpaperService.this),true);
        };
        private final BroadcastReceiver receiver=new BroadcastReceiver(){
            @Override public void onReceive(Context context,Intent intent){
                boolean battery=Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction());
                render(battery?BatteryState.fromIntent(intent):BatteryState.read(context),!battery);
            }
        };

        private void sync(){
            if(visible && ready){
                if(!listening){
                    IntentFilter events=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
                    events.addAction(Intent.ACTION_USER_PRESENT);
                    events.addAction(Intent.ACTION_SCREEN_ON);
                    androidx.core.content.ContextCompat.registerReceiver(BatteryWallpaperService.this,
                        receiver,events,
                        androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
                    getSharedPreferences("style",0).registerOnSharedPreferenceChangeListener(changed);
                    if(!isPreview())BatteryWidgetProvider.refreshAsync(BatteryWallpaperService.this);
                    listening=true;
                }
                render(BatteryState.read(BatteryWallpaperService.this),true);
            }else if(listening){
                handler.removeCallbacks(shimmer);
                pulse=0;
                getSharedPreferences("style",0).unregisterOnSharedPreferenceChangeListener(changed);
                unregisterReceiver(receiver);
                listening=false;
            }
        }
        @Override public void onVisibilityChanged(boolean value){
            super.onVisibilityChanged(value);
            visible=value;
            sync();
        }
        @Override public void onSurfaceChanged(SurfaceHolder holder,int format,int w,int h){
            super.onSurfaceChanged(holder,format,w,h);
            ready=w>0 && h>0;
            sync();
        }
        @Override public void onSurfaceRedrawNeeded(SurfaceHolder holder){
            super.onSurfaceRedrawNeeded(holder);
            sync();
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder holder){
            ready=false;
            sync();
            super.onSurfaceDestroyed(holder);
        }
        @Override public void onDestroy(){
            visible=false;
            sync();
            super.onDestroy();
        }

        private boolean onLockScreen(){
            if(isPreview())return false;
            if(android.os.Build.VERSION.SDK_INT>=34){
                int flags=getWallpaperFlags();
                if(flags==android.app.WallpaperManager.FLAG_LOCK)return true;
                if(flags==android.app.WallpaperManager.FLAG_SYSTEM)return false;
            }
            android.app.KeyguardManager km=BatteryWallpaperService.this.getSystemService(android.app.KeyguardManager.class);
            return km!=null && km.isKeyguardLocked();
        }
        private void render(BatteryState state,boolean force){
            if(!visible || !ready)return;
            Context ctx=BatteryWallpaperService.this;
            if(!state.charging){handler.removeCallbacks(shimmer);pulse=0;}
            else if((!lastCharging||lastPercent!=state.percent) && android.animation.ValueAnimator.areAnimatorsEnabled()){
                handler.removeCallbacks(shimmer);
                phase=0;
                handler.postDelayed(shimmer,100);
            }
            int theme=ThemeCatalog.resolve(ctx,ThemeCatalog.load(ctx),state.percent,state.charging);
            boolean lock=onLockScreen();
            if(!force && lock==lastLock && state.percent==lastPercent && state.charging==lastCharging && theme==lastTheme)return;
            SurfaceHolder holder=getSurfaceHolder();
            if(!holder.getSurface().isValid())return;
            Bitmap art=BatteryArt.portrait(ctx,theme);
            if(art==null)return;
            try{
                Canvas canvas=holder.lockCanvas();
                if(canvas==null)return;
                try{
                    BatteryLockWallpaper.draw(canvas,art,theme,state.percent,state.charging,pulse,lock);
                }finally{holder.unlockCanvasAndPost(canvas);}
                lastPercent=state.percent;
                lastCharging=state.charging;
                lastTheme=theme;
                lastLock=lock;
                if(BuildConfig.DEBUG && force && pulse==0)android.util.Log.d("EmojiLive","lock="+lock+" level="+state.percent);
            }catch(IllegalArgumentException|IllegalStateException unavailable){
                // A replacement surface will request a complete repaint.
                lastPercent=-2;
            }
        }
    }
}
