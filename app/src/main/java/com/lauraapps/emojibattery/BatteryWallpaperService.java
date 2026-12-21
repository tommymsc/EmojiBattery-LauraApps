package com.lauraapps.emojibattery;

import android.content.*;
import android.graphics.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public final class BatteryWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine(){return new BatteryEngine();}

    private final class BatteryEngine extends Engine {
        private boolean ready, listening;
        private int lastPercent=-2, lastTheme=-1;
        private final BroadcastReceiver battery=new BroadcastReceiver(){
            @Override public void onReceive(Context context,Intent intent){
                render(BatteryState.fromIntent(intent));
            }
        };

        @Override public void onVisibilityChanged(boolean visible){
            super.onVisibilityChanged(visible);
            if(!visible){stopListening();return;}
            if(!listening){
                registerReceiver(battery,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                listening=true;
            }
            refresh();
        }

        private void stopListening(){
            if(listening){unregisterReceiver(battery);listening=false;}
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder,int format,int w,int h){
            super.onSurfaceChanged(holder,format,w,h);
            ready=w>0 && h>0;
            refresh();
        }

        @Override public void onSurfaceRedrawNeeded(SurfaceHolder holder){refresh();}

        @Override public void onSurfaceDestroyed(SurfaceHolder holder){
            ready=false;
            super.onSurfaceDestroyed(holder);
        }

        @Override public void onDestroy(){
            ready=false;
            stopListening();
            super.onDestroy();
        }

        private void refresh(){
            lastPercent=-2;
            if(ready)render(BatteryState.read(BatteryWallpaperService.this));
        }

        private void render(BatteryState state){
            if(!ready)return;
            Context context=BatteryWallpaperService.this;
            int theme=ThemeCatalog.resolve(context,ThemeCatalog.load(context),state.percent,state.charging);
            if(lastPercent==state.percent && lastTheme==theme)return;
            SurfaceHolder holder=getSurfaceHolder();
            if(!holder.getSurface().isValid())return;
            Bitmap art=BatteryArt.portrait(context,theme);
            if(art==null)return;
            Canvas canvas=holder.lockCanvas();
            if(canvas==null)return;
            try{
                BatteryLockWallpaper.draw(canvas,art,theme,state.percent);
                lastPercent=state.percent;
                lastTheme=theme;
            }finally{holder.unlockCanvasAndPost(canvas);}
        }
    }
}
