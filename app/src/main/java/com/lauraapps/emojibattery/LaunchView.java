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

    private final android.graphics.Paint captionPaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private StartupCharge meter;
    private Runnable afterFull;
    private boolean painted,finishing,visible;
    private final android.graphics.Rect clip=new android.graphics.Rect();
    private final Runnable checkViewport=()->{
        if(visible)invalidate();
    };
    void simulate(Runnable callback){
        meter=new StartupCharge();
        afterFull=callback;
    }
    void finishSimulation(){
        if(meter!=null&&!painted){finishing=true;meter.complete();invalidate();}
    }
    void refresh(Executor worker){
        Context app=getContext().getApplicationContext();
        BatteryState state=BatteryState.read(app);
        int target=ThemeCatalog.resolve(app,ThemeCatalog.load(app),state.percent,state.charging);
        display(worker,target,meter==null?state.percent:0,meter!=null||state.charging);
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
        this.visible=visible;removeCallbacks(checkViewport);
        removeCallbacks(frame);
        if(visible){clock.restart();invalidate();}
    }
    @Override protected void onDetachedFromWindow(){
        visible=false;removeCallbacks(checkViewport);removeCallbacks(frame);
        requested=-1;
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas){
        removeCallbacks(frame);
        if((portrait==null&&meter==null)||getWidth()==0||getHeight()==0)return;
        removeCallbacks(checkViewport);
        if(compact && visible && !getLocalVisibleRect(clip)){
            postDelayed(checkViewport,350);return;
        }
        MascotMotion pose=clock.frame(meter==null?level:0);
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
        int shown=level;
        if(meter!=null)shown=meter.tick(android.os.SystemClock.uptimeMillis(),android.animation.ValueAnimator.areAnimatorsEnabled());
        if(portrait!=null)BatteryLockWallpaper.animate(canvas,portrait,theme,shown,charging,false,pose,clock.progress,width,height,season);
        if(meter!=null){
            android.graphics.Paint label=captionPaint;
            label.setColor(0xfff4f6ff);
            label.setTextAlign(android.graphics.Paint.Align.CENTER);
            label.setTextSize(Math.min(width*.048f,height*.042f));
            String caption=getContext().getString(R.string.startup_charge);
            canvas.drawText(caption,width*.5f,height*.225f,label);
            if(portrait==null)canvas.drawText(shown+"%",width*.5f,height*.55f,label);
            if(shown==100&&!painted){
                painted=true;
                setContentDescription(caption+" 100%");
                postDelayed(()->{if(isAttachedToWindow())afterFull.run();},180);
            }
        }
        canvas.restore();
        if((meter==null?pose!=null:!painted)&&isShown()&&getWindowVisibility()==VISIBLE){
            // Avoid competing with consent and WebView startup. Accelerate the final charge.
            int delay=meter==null||finishing?16:shown>=85?90:45;
            if(meter!=null&&!finishing&&!android.animation.ValueAnimator.areAnimatorsEnabled())return;
            if(visible)postOnAnimationDelayed(frame,delay);
        }
    }
}
