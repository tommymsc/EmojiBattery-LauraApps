package com.lauraapps.emojibattery;

import android.content.*;
import android.graphics.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public final class BatteryWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine(){return new BatteryEngine();}

    private final class BatteryEngine extends Engine {
        private PetPosition position=PetPosition.CENTER;
        private final PetTouch touch=new PetTouch(BatteryWallpaperService.this,new PetTouch.Host(){
            @Override public void move(PetPosition p,boolean save){}
            @Override public void look(float x,float y){clock.look(x,y);}
            @Override public void react(PetGesture action,int side){
                if(visible&&ready&&!lastLock){
                    Friendship.interact(BatteryWallpaperService.this,lastTheme);
                    if(clock.react(action,side))paint();
                }
            }
        });
        @Override public void onCreate(SurfaceHolder holder){
            super.onCreate(holder);setTouchEventsEnabled(true);
        }
        @Override public void onTouchEvent(android.view.MotionEvent event){
            if(!visible||!ready||portrait==null||lastLock){touch.cancel();return;}
            android.graphics.Rect bounds=getSurfaceHolder().getSurfaceFrame();
            touch.event(event,bounds.width(),bounds.height(),false,position,false);
        }
        private boolean visible,ready,listening;
        private int lastPercent=-2,lastTheme=-1;
        private boolean lastCharging,lastLock;
        private final android.view.Choreographer syncFrames=android.view.Choreographer.getInstance();
        private final SceneClock clock=new SceneClock(BatteryWallpaperService.this);
        private Bitmap portrait,season;
        private long lastFrame;
        private int interval;
        private final android.view.Choreographer.FrameCallback frame=new android.view.Choreographer.FrameCallback(){
            @Override public void doFrame(long nanos){
                if(!ready||!visible)return;
                // Avoid running at 120 fps on a continuously visible wallpaper.
                if(nanos-lastFrame<interval*1_000_000L){syncFrames.postFrameCallback(this);return;}
                lastFrame=nanos;paint();
            }
        };
        private final SharedPreferences.OnSharedPreferenceChangeListener changed=(prefs,key)->{
            if(visible && ready)render(BatteryState.read(BatteryWallpaperService.this),true);
        };
        private final BroadcastReceiver receiver=new BroadcastReceiver(){
            @Override public void onReceive(Context context,Intent intent){
                if(DayPlan.time(intent)&&position.design.slot==DayPlan.read(context).current())return;
                boolean battery=Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction());
                render(battery?BatteryState.fromIntent(intent):BatteryState.read(context),!battery);
            }
        };

        private void sync(){
            if(visible && ready){
                if(!listening){
                    IntentFilter events=DayPlan.events();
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
                syncFrames.removeFrameCallback(frame);
                touch.cancel();portrait=null;season=null;lastPercent=-2;
                clock.restart();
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
            ChargeCue.observe(ctx,state);
            int theme=ThemeCatalog.resolve(ctx,ThemeCatalog.load(ctx),state.percent,state.charging);
            boolean lock=onLockScreen();
            if(!force && portrait!=null && lock==lastLock && state.percent==lastPercent && state.charging==lastCharging && theme==lastTheme)return;
            if(portrait==null||lastTheme!=theme)portrait=BatteryArt.portrait(ctx,theme);
            if(portrait==null)return;
            position=PetPosition.read(ctx);
            clock.configure(position.design);
            season=SeasonArt.load(ctx,position.design.v[StudioDesign.SCENE]);
            lastPercent=state.percent;
            lastCharging=state.charging;
            lastTheme=theme;
            lastLock=lock;
            clock.update(theme,lastCharging);
            paint();
            if(BuildConfig.DEBUG && force)android.util.Log.d("EmojiLive","lock="+lock+" level="+state.percent);
        }
        private void paint(){
            syncFrames.removeFrameCallback(frame);
            if(!visible||!ready||portrait==null)return;
            SurfaceHolder holder=getSurfaceHolder();
            if(!holder.getSurface().isValid())return;
            try{
                Canvas canvas;
                try{canvas=holder.lockHardwareCanvas();}
                catch(IllegalStateException unavailable){canvas=holder.lockCanvas();}
                if(canvas==null)return;
                MascotMotion pose=clock.frame(lastPercent);
                try{
                    BatteryLockWallpaper.animate(canvas,portrait,lastTheme,lastPercent,lastCharging,lastLock,
                            pose,clock.progress,canvas.getWidth(),canvas.getHeight(),season,position);
                }finally{holder.unlockCanvasAndPost(canvas);}
                if(pose!=null){
                    interval=RenderBudget.interval(pose.action!=null||clock.progress>=0,false);
                    syncFrames.postFrameCallbackDelayed(frame,Math.max(0,interval-10));
                }
            }catch(IllegalArgumentException|IllegalStateException unavailable){
                // A replacement surface will request a complete repaint.
                lastPercent=-2;
            }
        }
    }
}
