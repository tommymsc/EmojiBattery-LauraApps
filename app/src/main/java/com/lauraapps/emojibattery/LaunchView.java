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
    @Override public void look(float x,float y){clock.look(x,y);}
    @Override public void react(PetGesture action,int side){
        boolean earned=Friendship.interact(getContext(),theme>=0?theme:requested);
        boolean animated=clock.react(action,side);
        if(BuildConfig.DEBUG)android.util.Log.d("EmojiPlay","reaction "+action+" animated="+animated);
        if(feedback!=null){
            feedback.setText(earned?getContext().getString(R.string.friend_earned):getContext().getString(LABELS[action.ordinal()]));removeCallbacks(clearFeedback);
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
    private RoyalIntro intro;
    private final android.os.PowerManager power;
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
        power=context.getSystemService(android.os.PowerManager.class);
        clock.configure(position.design);
        if(!compact)setBackgroundColor(0xff101437);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    private StartupCharge meter;
    private Runnable afterFull;
    private boolean painted,visible;
    private final android.graphics.Rect clip=new android.graphics.Rect();
    private final android.graphics.Path crop=new android.graphics.Path();
    private boolean outside;
    private final android.view.ViewTreeObserver.OnScrollChangedListener viewport=()->{
        if(visible&&outside&&getLocalVisibleRect(clip)){outside=false;invalidate();}
    };
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(compact)getViewTreeObserver().addOnScrollChangedListener(viewport);
    }
    void simulate(Runnable callback){
        if(!android.animation.ValueAnimator.areAnimatorsEnabled())setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        intro=new RoyalIntro(getContext().getString(R.string.startup_charge));
        meter=new StartupCharge();
        afterFull=callback;
    }
    void finishSimulation(){
        if(meter!=null&&!painted){meter.complete();invalidate();}
    }
    void previewEffect(int effect){
        clock.preview(effect);invalidate();
    }
    void followPower(){clock.real();invalidate();}
    void refresh(Executor worker){
        Context app=getContext().getApplicationContext();
        if(meter!=null){
            if(requested!=-1)return;
            int id=ThemeCatalog.defaultNewTheme(Sapphire.INDEX);
            requested=id;
            worker.execute(()->{
                Bitmap art=BatteryArt.portrait(app,id);
                post(()->{if(requested==id){portrait=art;invalidate();}});
            });
            return;
        }
        BatteryState state=BatteryState.read(app);
        ChargeCue.observe(app,state);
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
        this.visible=visible;
        
        if(visible){clock.restart();invalidate();}
    }
    @Override protected void onDetachedFromWindow(){
        if(touch!=null)touch.cancel();removeCallbacks(clearFeedback);
        visible=false;
        if(compact)getViewTreeObserver().removeOnScrollChangedListener(viewport);
        requested=-1;
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas){
        
        if((portrait==null&&meter==null)||getWidth()==0||getHeight()==0)return;
        outside=compact&&!getLocalVisibleRect(clip);
        if(outside)return;
        if(meter!=null){
            long now=android.os.SystemClock.uptimeMillis();
            boolean animate=android.animation.ValueAnimator.areAnimatorsEnabled();
            boolean eco=power!=null&&power.isPowerSaveMode();
            int shown=meter.tick(now,animate);
            intro.draw(canvas,getWidth(),getHeight(),portrait,shown,now,animate&&!eco);
            if(shown==100&&!painted){
                painted=true;
                setContentDescription(getContext().getString(R.string.startup_charge)+" 100%");
                postDelayed(()->{if(isAttachedToWindow())afterFull.run();},180);
            }
            if(visible&&!painted&&animate){
                if(eco)postInvalidateDelayed(50);else postInvalidateOnAnimation();
            }
            return;
        }
        MascotMotion pose=clock.frame(level);
        float width=getWidth(),height=getHeight();
        canvas.save();
        if(compact){
            float side=Math.min(width,height);
            canvas.translate((width-side)/2,(height-side)/2);
            android.graphics.Path path=crop;path.rewind();
            path.addRoundRect(0,0,side,side,side*.19f,side*.19f,android.graphics.Path.Direction.CW);
            canvas.clipPath(path);
            width=side; height=side*2;
            canvas.translate(side*.5f,side*.5f);
            canvas.scale(1.16f,1.16f);
            canvas.translate(-side*.5f,-height*.54f);
        }
        BatteryLockWallpaper.animate(canvas,portrait,theme,level,charging,false,pose,clock.progress,width,height,season,position);
        canvas.restore();
        if(visible&&pose!=null&&isShown()&&getWindowVisibility()==VISIBLE){
            int interval=RenderBudget.interval(pose.action!=null||moving||clock.progress>=0,compact);
            if(interval==0)postInvalidateOnAnimation();
            else postInvalidateDelayed(interval);
        }
    }
}
