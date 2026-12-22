package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.util.concurrent.Executor;

/** Shared full-screen battery scene. The wallpaper and this view use the same canvas renderer. */
final class LaunchView extends View {
    private final SceneClock clock;
    private final boolean compact;
    private final Runnable frame=this::invalidate;
    private Bitmap portrait,season;
    private int sceneId=-1;
    private int theme=-1,requested=-1,level=-1;
    private boolean charging;

    LaunchView(Context context){
        this(context,false);
    }
    LaunchView(Context context,boolean compact){
        super(context);
        this.compact=compact;
        clock=new SceneClock(context);
        if(!compact)setBackgroundColor(0xff101437);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void refresh(Executor worker){
        Context app=getContext().getApplicationContext();
        BatteryState state=BatteryState.read(app);
        int target=ThemeCatalog.resolve(app,ThemeCatalog.load(app),state.percent,state.charging);
        display(worker,target,state.percent,state.charging);
    }
    void display(Executor worker,int target,int pct,boolean active){
        Context app=getContext().getApplicationContext();
        level=pct;
        charging=active;
        if(portrait!=null&&theme==target)clock.update(theme,charging);
        setContentDescription("Emoji Battery • "+(level<0?getContext().getString(R.string.unknown):level+"%"));
        invalidate();
        int nextScene=SeasonArt.selected(app);
        if(requested==target&&nextScene==sceneId)return;
        sceneId=nextScene;
        requested=target;
        worker.execute(()->{
            Bitmap art=BatteryArt.portrait(app,target);
            Bitmap backdrop=SeasonArt.load(app,nextScene);
            post(()->{
                if(requested!=target||sceneId!=nextScene)return;
                season=backdrop;
                if(art==null){requested=-1;return;}
                portrait=art;
                theme=target;
                clock.update(theme,charging);
                invalidate();
            });
        });
    }
    @Override public void onVisibilityAggregated(boolean visible){
        super.onVisibilityAggregated(visible);
        removeCallbacks(frame);
        if(visible){clock.restart();invalidate();}
    }
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(frame);
        requested=-1;
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas){
        removeCallbacks(frame);
        if(portrait==null||getWidth()==0||getHeight()==0)return;
        MascotMotion pose=clock.frame();
        float width=getWidth(),height=getHeight();
        canvas.save();
        if(compact){
            float side=Math.min(width,height);
            canvas.translate((width-side)/2,(height-side)/2);
            android.graphics.Path path=new android.graphics.Path();
            path.addRoundRect(0,0,side,side,side*.19f,side*.19f,android.graphics.Path.Direction.CW);
            canvas.clipPath(path);
            width=side; height=side*2;
            canvas.translate(side*.5f,side*.5f);
            canvas.scale(1.16f,1.16f);
            canvas.translate(-side*.5f,-height*.54f);
        }
        BatteryLockWallpaper.animate(canvas,portrait,theme,level,charging,false,pose,clock.progress,width,height,season);
        canvas.restore();
        if(pose!=null&&isShown()&&getWindowVisibility()==VISIBLE)postDelayed(frame,clock.delay(42));
    }
}
