package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.util.concurrent.Executor;

/** Shared full-screen battery scene. The wallpaper and this view use the same canvas renderer. */
final class LaunchView extends View implements PetTouch.Host {
    private PetTouch touch;
    private PetPosition position;
    private boolean moving;
    private Runnable committed;
    private android.widget.TextView feedback;
    private final Runnable clearFeedback=()->{if(feedback!=null)feedback.setText(moving?R.string.pet_drag:R.string.pet_help);};
    private static final int[] LABELS={R.string.pet_hi,R.string.pet_jump,R.string.pet_laugh,R.string.pet_love,R.string.pet_stroke};
    void enablePlay(android.widget.TextView label,Runnable onCommit){
        touch=new PetTouch(getContext(),this);
        feedback=label;committed=onCommit;
        setClickable(true);
    }
    void setMoveMode(boolean value){
        touch.cancel();moving=value;
        removeCallbacks(clearFeedback);clearFeedback.run();
    }
    @Override public void move(PetPosition p,boolean save){
        position=new PetPosition(p.x,p.y,position.design);invalidate();
        if(save){
            p.save(getContext());
            if(BuildConfig.DEBUG)android.util.Log.d("EmojiPlay","saved "+p.x+" "+p.y);
            if(committed!=null)committed.run();
        }
    }
    @Override public void react(PetGesture action,int side){
        boolean animated=clock.react(action,side);
        if(BuildConfig.DEBUG)android.util.Log.d("EmojiPlay","reaction "+action+" animated="+animated);
        if(feedback!=null){
            feedback.setText(LABELS[action.ordinal()]);removeCallbacks(clearFeedback);
            postDelayed(clearFeedback,action.duration);
        }else if(!animated){
            android.widget.Toast.makeText(getContext(),LABELS[action.ordinal()],android.widget.Toast.LENGTH_SHORT).show();
        }
        invalidate();
    }
    @Override public boolean performClick(){
        if(touch==null)return super.performClick();
        super.performClick();react(PetGesture.HELLO,1);return true;
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent e){
        if(touch==null||portrait==null)return super.onTouchEvent(e);
        boolean accepted=touch.event(e,getWidth(),getHeight(),compact,position,moving);
        if(accepted&&moving&&getParent()!=null)getParent().requestDisallowInterceptTouchEvent(
                e.getActionMasked()!=android.view.MotionEvent.ACTION_UP&&e.getActionMasked()!=android.view.MotionEvent.ACTION_CANCEL);
        return accepted;
    }
    private final SceneClock clock;
    private final boolean compact;
    private final Runnable frame=this::invalidate;
    private Bitmap portrait,season;
    private int sceneId=-1;
    private int theme=-1,requested=-1,level=-1;
    private boolean charging;

    void draft(StudioDesign d,Bitmap art,Bitmap bg,int id,BatteryState battery){
        position=d.position();portrait=art;season=bg;theme=id;
        level=battery.percent;charging=battery.charging;
        clock.configure(d);clock.update(theme,charging);invalidate();
    }
    LaunchView(Context context){
        this(context,false);
    }
    LaunchView(Context context,boolean compact){
        super(context);
        this.compact=compact;
        position=PetPosition.read(context);
        clock=new SceneClock(context);
        clock.configure(position.design);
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
    void previewEffect(int effect){
        clock.preview(effect);invalidate();
    }
    void followPower(){clock.real();invalidate();}
    void refresh(Executor worker){
        Context app=getContext().getApplicationContext();
        BatteryState state=BatteryState.read(app);
        if(meter==null)ChargeCue.observe(app,state);
        else clock.preview(ChargeCue.OFF);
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
        position=PetPosition.read(app);clock.configure(position.design);
        int nextScene=position.design.v[StudioDesign.SCENE];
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
        if(!visible&&touch!=null)touch.cancel();
        this.visible=visible;removeCallbacks(checkViewport);
        removeCallbacks(frame);
        if(visible){clock.restart();invalidate();}
    }
    @Override protected void onDetachedFromWindow(){
        if(touch!=null)touch.cancel();removeCallbacks(clearFeedback);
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
        if(portrait!=null)BatteryLockWallpaper.animate(canvas,portrait,theme,shown,charging,false,pose,clock.progress,width,height,season,position);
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
