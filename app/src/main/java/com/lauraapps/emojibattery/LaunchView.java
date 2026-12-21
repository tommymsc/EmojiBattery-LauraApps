package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.util.concurrent.Executor;

/** Shared full-screen battery scene. The wallpaper and this view use the same canvas renderer. */
final class LaunchView extends View {
    private Bitmap portrait;
    private int theme=-1,requested=-1,level=-1;
    private boolean charging;

    LaunchView(Context context){
        super(context);
        setBackgroundColor(0xff101437);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void refresh(Executor worker){
        Context app=getContext().getApplicationContext();
        BatteryState state=BatteryState.read(app);
        int target=ThemeCatalog.resolve(app,ThemeCatalog.load(app),state.percent,state.charging);
        level=state.percent;
        charging=state.charging;
        setContentDescription("Emoji Battery • "+(level<0?getContext().getString(R.string.unknown):level+"%"));
        invalidate();
        if(requested==target)return;
        requested=target;
        worker.execute(()->{
            Bitmap art=BatteryArt.portrait(app,target);
            post(()->{
                if(requested!=target)return;
                if(art==null){requested=-1;return;}
                portrait=art;
                theme=target;
                invalidate();
            });
        });
    }
    @Override protected void onDraw(Canvas canvas){
        if(portrait!=null && getWidth()>0 && getHeight()>0)
            BatteryLockWallpaper.draw(canvas,portrait,theme,level,charging);
    }
}
