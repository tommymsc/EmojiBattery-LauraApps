package com.lauraapps.emojibattery;


import android.app.Activity;
import android.app.AlertDialog;
import android.provider.Settings;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends androidx.activity.ComponentActivity {
    private final int WHITE=0xFFFFFFFF, MUTED=0xFFC5C7EE, LILAC=0xFFBFA9FF;
    private final int[] names={R.string.mascot_0,R.string.mascot_1,R.string.mascot_2,R.string.mascot_3,R.string.mascot_4,R.string.mascot_5,R.string.mascot_6,R.string.mascot_7,R.string.mascot_8,R.string.mascot_9,R.string.mascot_10,R.string.mascot_11,R.string.mascot_12,R.string.mascot_13,R.string.mascot_14,R.string.mascot_15,R.string.mascot_16,R.string.mascot_17,R.string.mascot_18,R.string.mascot_19,R.string.mascot_20,R.string.mascot_21,R.string.mascot_22,R.string.mascot_23};
    private final int[] newNames={R.string.cat_strawberry,R.string.cat_cotton_candy,R.string.cat_princess,R.string.cat_astronaut,R.string.cat_sleepy,R.string.cat_rainbow,R.string.cat_chocolate,R.string.cat_strawberry_original,R.string.cat_strawberry_wave,R.string.cat_cotton_wave,R.string.cat_sleepy_star,R.string.cat_astronaut_star,R.string.cat_rainbow_cloud,R.string.cat_princess_wave,R.string.dog_astronaut,R.string.dog_chocolate,R.string.dog_cotton_candy,R.string.dog_princess,R.string.dog_rainbow,R.string.dog_sleepy_moon,R.string.dog_strawberry,R.string.bear_polar,R.string.bear_teddy,R.string.panda_rainbow,R.string.koala_leaf,R.string.bear_honey,R.string.panda_red,R.string.fruit_avocado,R.string.fruit_grapes,R.string.fruit_orange,R.string.fruit_peach,R.string.fruit_pineapple,R.string.fruit_strawberry,R.string.fruit_watermelon,R.string.fantasy_ghost,R.string.fantasy_unicorn,R.string.fantasy_wizard,R.string.fantasy_dragon,R.string.fantasy_phoenix,R.string.fantasy_fairy,R.string.food_pizza,R.string.food_icecream,R.string.food_donut,R.string.food_boba,R.string.food_burger,R.string.food_cupcake,R.string.food_sushi,R.string.aquatic_dolphin,R.string.aquatic_jellyfish,R.string.aquatic_octopus,R.string.aquatic_shark,R.string.aquatic_tropical_fish,R.string.aquatic_turtle,R.string.space_alien,R.string.space_astronaut,R.string.space_comet,R.string.space_moon,R.string.space_planet,R.string.space_rocket,R.string.space_star,R.string.emotion_love,R.string.emotion_crystal,R.string.emotion_laugh,R.string.emotion_rainbow,R.string.emotion_sleepy,R.string.emotion_cool,R.string.emotion_hug,R.string.nature_sun,R.string.nature_blossom,R.string.nature_snow,R.string.winter_kitten,R.string.winter_reindeer,R.string.winter_penguin,R.string.spooky_bat,R.string.spooky_pumpkin,R.string.spooky_ghost,R.string.love_bunny,R.string.love_cupid,R.string.love_kitten,R.string.royal_dragon,R.string.royal_unicorn,R.string.royal_phoenix};
    private int selection=0,filter=0,previewValue=-1;
    private int galleryLimit=16;
    private boolean editing=false;
    private AdsController ads;
    private FrameLayout bannerSlot;
    private int galleryScrollY=0;
    private String searchText="";
    private TextView galleryCount;
    private final Handler searchHandler=new Handler(Looper.getMainLooper());
    private final Runnable searchRefresh=this::refreshSearchResults;
    private void refreshSearchResults(){if(!editing&&gallery!=null){galleryLimit=16;renderGallery();}}
    private static final long PIN_COOLDOWN_MS=5000L;
    private final android.util.LruCache<String,android.graphics.Bitmap> thumbnails=new android.util.LruCache<String,android.graphics.Bitmap>(4*1024*1024){@Override protected int sizeOf(String k,android.graphics.Bitmap v){return v.getAllocationByteCount();}};

    private String requestedPreview="";
    private final int[] paletteNames={R.string.palette_0,R.string.palette_1,R.string.palette_2,R.string.palette_3,R.string.palette_4,R.string.palette_5,R.string.palette_6};
    private ScrollView scroll;
    private LinearLayout root;
    private LinearLayout gallery,filters;
    private LaunchView heroArt;
    private android.widget.SeekBar moodSeek;
    private TextView moodCaption;
    private static final int[] MOOD_NAMES={R.string.m_sleep,R.string.m_sad,R.string.m_yawn,R.string.m_rest,R.string.m_play,R.string.m_bright,R.string.m_full,R.string.m_charge};
    private TextView heroStatus,selectionLabel;

    private boolean listening=false;
    private final java.util.concurrent.ThreadPoolExecutor renderWorker=new java.util.concurrent.ThreadPoolExecutor(1,1,0L,java.util.concurrent.TimeUnit.MILLISECONDS,new java.util.concurrent.LinkedBlockingQueue<>());
    private final ExecutorService wallpaperWorker=Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ThreadPoolExecutor previewWorker=new java.util.concurrent.ThreadPoolExecutor(1,1,0L,java.util.concurrent.TimeUnit.MILLISECONDS,new java.util.concurrent.LinkedBlockingQueue<>());
    private final Handler uiHandler=new Handler(Looper.getMainLooper());
    private volatile int galleryGeneration=0;
    private BatteryState liveBattery;
    private int lastPeriod=-2;
    private TextView sceneButton;
    private void refreshPeriod(){
        int next=DayPlan.read(this).current();
        if(lastPeriod==next)return;
        lastPeriod=next;
        if(sceneButton!=null)sceneButton.setText(getString(R.string.scene_open)+" · "+sceneName(SeasonArt.selected(this)));
        requestedPreview="";
        if(cover==null){
            updatePreview();
            if(!editing&&gallery!=null)renderGallery();
            if(refreshWallpaperPreview!=null)refreshWallpaperPreview.run();
            if(refreshDream!=null)refreshDream.run();
            if(wallpaperDialog==null&&!applyingWallpaper)LockRefreshJob.refreshAsync(this);
        }
    }
    private final BroadcastReceiver live=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(DayPlan.time(intent)){refreshPeriod();updateDaily();return;}
            if(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED.equals(intent.getAction())){
                requestedPreview="";updatePreview();
                if(!editing&&gallery!=null&&cover==null)renderGallery();
                if(refreshDream!=null)refreshDream.run();
                if(refreshWallpaperPreview!=null)refreshWallpaperPreview.run();
                return;
            }
            BatteryState before=liveBattery;
            liveBattery=BatteryState.fromIntent(intent);
            ChargeCue.observe(context,liveBattery);
            if(before==null || liveBattery.plugged!=before.plugged || liveBattery.percent!=before.percent || liveBattery.charging!=before.charging){
                if(cover!=null)cover.refresh(wallpaperWorker);
                if(refreshWallpaperPreview!=null)refreshWallpaperPreview.run();
                if(cover==null && wallpaperDialog==null && !applyingWallpaper)LockRefreshJob.refreshAsync(context);
                if(!editing && gallery!=null && cover==null)renderGallery();
                if(refreshDream!=null)refreshDream.run();
            }
            if(cover==null){if(previewValue==-1)updatePreview();BatteryWidgetProvider.refreshAsync(context);}}
    };
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(AppLanguage.wrap(base));}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(BuildConfig.DEBUG && new java.io.File(getFilesDir(),"landscape.flag").delete()){
            new Thread(()->LandscapeReview.render(getApplicationContext()),"landscape-review").start();
        }
        if(BuildConfig.DEBUG && new java.io.File(getFilesDir(),"render.flag").delete()){
            new Thread(()->MotionReview.render(getApplicationContext()),"review").start();
        }
        selection=ThemeCatalog.load(this);
        PetAlbum.migrate(this);
        guideStep=state==null?-1
                :state.getInt("guideStep",-1);
        if(state!=null){galleryScrollY=state.getInt("galleryScrollY",0);searchText=state.getString("searchText","");editing=state.getBoolean("editing");filter=state.getInt("filter",0);galleryLimit=state.getInt("galleryLimit",16);previewValue=state.getInt("previewValue",-1);selection=ThemeCatalog.clamp(state.getInt("selection",selection));}
        ads=new AdsController(this,this::revealGallery,state==null?getSharedPreferences("ads",0).getInt("visits",0):state.getInt("adVisits"),getSharedPreferences("ads",0).getLong("lastFullscreen",0L));
        boolean launch=state==null && isTaskRoot() && (getIntent().getAction()==null || Intent.ACTION_MAIN.equals(getIntent().getAction()));
        if(BuildConfig.DEBUG && state==null && getIntent().getBooleanExtra("qa_skip_ads",false))launch=true;
        boolean showIntro=launch;
        if(launch){
            android.content.SharedPreferences usage=getSharedPreferences("usage",0);
            int count=Math.min(3,usage.getInt("starts",0)+1);
            launch=OpenPolicy.startup(true,android.os.SystemClock.elapsedRealtime(),ads.last())
                    || (BuildConfig.DEBUG && getIntent().getBooleanExtra("qa_skip_ads",false));
            usage.edit().putInt("starts",count).apply();
            ratingDue=count==3 && !usage.getBoolean("prompted",false);
        }else if(state!=null)ratingDue=state.getBoolean("ratingDue");
        boolean restoringCover=state!=null && state.getBoolean("loading");
        long elapsed=android.os.SystemClock.elapsedRealtime();
        boolean resumeOpening=restoringCover && state.containsKey("openingStart")
                && state.getLong("openingStart")<=elapsed && elapsed<state.getLong("openingDeadline");
        if(showIntro || restoringCover){
            showOpening();
            // A recreated window must regain focus after the previous ad activity exits.
            openingFinished=!launch && !resumeOpening;
        }else build();
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){handleBack();}
        });
        if(cover!=null){ads.finishCharge=cover::finishSimulation;ads.prepareBanner(cover);}
        ads.begin(launch || resumeOpening,state);
        if(state!=null && scroll!=null){int y=state.getInt("scrollY",0);scroll.post(()->scroll.scrollTo(0,y));}
    }
    private LaunchView cover;
    private void showOpening(){
        cover=new LaunchView(this);
        cover.simulate(()->{
            chargeFinished=true;
            if(ads!=null)ads.chargeComplete();
            checkLaunch();
        });
        setContentView(cover);
        cover.refresh(wallpaperWorker);
    }
    private boolean chargeFinished,openingFinished,resumed,ratingDue;
    private AlertDialog ratingDialog;
    private void revealGallery(){
        openingFinished=true;
        checkLaunch();
    }
    private void checkLaunch(){
        if(!resumed || !hasWindowFocus() || isFinishing() || isDestroyed())return;
        if(cover!=null){
            if(!openingFinished)return;
            if(!chargeFinished){cover.finishSimulation();return;}
            cover=null;
            build();
            LockRefreshJob.refreshAsync(this);
            BatteryWidgetProvider.refreshAsync(this);
            scroll.requestApplyInsets();
            if(BuildConfig.DEBUG)android.util.Log.d("EmojiAds","gallery visible");
        }
        if(ratingDue && scroll!=null)scroll.postDelayed(this::showRating,900);
    }
    private void showRating(){
        if(!ratingDue || !resumed || cover!=null || !hasWindowFocus() || isFinishing() || isDestroyed())return;
        ratingDue=false;
        getSharedPreferences("usage",0).edit().putBoolean("prompted",true).apply();
        ratingDialog=new AlertDialog.Builder(this).setTitle(R.string.play_rating)
                .setMessage(R.string.review_message)
                .setNegativeButton(R.string.review_skip,null)
                .setPositiveButton(R.string.play_rating,(d,i)->openListing()).show();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putInt("guideStep",guideStep);
        out.putBoolean("loading",cover!=null);
        if(cover!=null && !openingFinished && ads!=null)ads.saveOpening(out);
        out.putBoolean("ratingDue",ratingDue);
        if(ads!=null)out.putInt("adVisits",ads.count());
        out.putInt("galleryScrollY",galleryScrollY);out.putString("searchText",searchText);out.putBoolean("editing",editing);out.putInt("filter",filter);out.putInt("galleryLimit",galleryLimit);out.putInt("previewValue",previewValue);out.putInt("selection",selection);out.putInt("scrollY",scroll==null?0:scroll.getScrollY());super.onSaveInstanceState(out);
    }
    private void openExternal(Intent intent){
        startActivity(intent);
        externalScreen=true;
    }
    private boolean userLeaving, externalScreen;
    @Override public void onUserInteraction(){
        super.onUserInteraction();
        if(ads!=null)ads.cancelReturn();
    }
    @Override protected void onUserLeaveHint(){
        super.onUserLeaveHint();
        userLeaving=!externalScreen && cover==null && !editing && guideStep<0
                && wallpaperDialog==null && !applyingWallpaper && (ratingDialog==null || !ratingDialog.isShowing())
                && (exitDialog==null || !exitDialog.isShowing());
    }
    @Override protected void onStop(){
        if(ads!=null)ads.background(userLeaving && !isChangingConfigurations() && !isFinishing());
        userLeaving=false;
        Friendship.store(this).unregisterOnSharedPreferenceChangeListener(profileChanges);
        super.onStop();
    }
    @Override protected void onStart(){
        super.onStart();
        Friendship.store(this).registerOnSharedPreferenceChangeListener(profileChanges);
        if(ads!=null)ads.returning();
    }
    @Override protected void onResume(){
        userLeaving=false;
        externalScreen=false;
        super.onResume();updateDaily();
        resumed=true;
        if(scroll!=null)scroll.post(this::loadVisibleCards);
        if(ads!=null)ads.resume();
        if(!listening){
            androidx.core.content.ContextCompat.registerReceiver(this,live,DayPlan.events(),androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
            listening=true;
        }
        checkLaunch();
        refreshPeriod();
        if(cover==null){updatePreview();BatteryWidgetProvider.refreshAsync(this);}

    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused && ads!=null){ads.windowReady();checkLaunch();}
    }
    @Override protected void onPause(){
        resumed=false;

        if(listening){unregisterReceiver(live);listening=false;}
        if(ads!=null){ads.pause();getSharedPreferences("ads",0).edit().putLong("lastFullscreen",ads.last()).apply();}
        super.onPause();
    }
    @Override protected void onDestroy(){
        if(profileDialog!=null)profileDialog.dismiss();
        if(dailyDialog!=null)dailyDialog.dismiss();
        if(ratingDialog!=null)ratingDialog.dismiss();
        if(exitDialog!=null)exitDialog.dismiss();
        if(wallpaperDialog!=null)wallpaperDialog.dismiss();
        if(ads!=null)ads.destroy();
        searchHandler.removeCallbacksAndMessages(null);
        galleryGeneration++;
        
        renderWorker.shutdownNow();
        wallpaperWorker.shutdown();
        previewWorker.shutdownNow();
        uiHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable gradient(int[] colors,int radius,int stroke){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);
        d.setCornerRadius(dp(radius));
        if(stroke!=0)d.setStroke(dp(1.5f),stroke);
        return d;
    }
    private GradientDrawable solid(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String value,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(value);v.setTextColor(color);v.setTextSize(size);
        v.setGravity(Gravity.CENTER_VERTICAL);
        if(bold)v.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
        return v;
    }
    private LinearLayout col(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    private LinearLayout row(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    private LinearLayout.LayoutParams lp(int w,int h,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));
        p.topMargin=dp(top);return p;
    }
    private TextView action(String name,boolean primary,int icon){
        TextView b=text((icon==0?"":Character.toString((char)icon)+"  ")+name+"    ›",16,primary?WHITE:0xFF33305E,true);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(19),0,dp(12),0);
        b.setBackground(primary
            ?gradient(new int[]{0xFFFF7D59,0xFFFA469D,0xFF8747FF},20,0xFFFDCEFF)
            :gradient(new int[]{0xFFFFFFFF,0xFFE4D9FF},20,0xFFD7BEFF));
        b.setElevation(dp(4));
        b.setFocusable(true);
        return b;
    }
    private void build(){

        if(Build.VERSION.SDK_INT<35){
            getWindow().setStatusBarColor(0xFF111A53);
            getWindow().setNavigationBarColor(0xFF10163F);
        }
        profileName=null;friendButton=null;selectionLabel=null;
        cards.clear();
        gallery=null;filters=null;galleryCount=null;
        scroll=new ScrollView(this);
        scroll.setOnScrollChangeListener((v,x,y,oldX,oldY)->loadVisibleCards());
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->loadVisibleCards());
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setSmoothScrollingEnabled(true);
        galleryGeneration++;
        renderWorker.getQueue().clear();
        scroll.setBackground(gradient(new int[]{0xFF101B57,0xFF392274,0xFF161B52},0,0));
        root=col();
        root.setPadding(dp(16),dp(19),dp(16),dp(45));
        scroll.addView(root);
        LinearLayout screen=col();screen.setBackgroundColor(0xFF161B52);
        screen.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        bannerSlot=new FrameLayout(this);
        bannerSlot.setVisibility(View.GONE);
        bannerSlot.setBackgroundColor(0xFF10163F);
        bannerSlot.setPadding(0,dp(8),0,0);
        screen.addView(bannerSlot,new LinearLayout.LayoutParams(-1,-2));
        setContentView(screen);
        if(Build.VERSION.SDK_INT>=35){
            screen.setOnApplyWindowInsetsListener((v,i)->{
                android.graphics.Insets e=i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                screen.setPadding(e.left,e.top,e.right,e.bottom);
                root.setPadding(dp(16),dp(14),dp(16),dp(40));
                return i;
            });
            screen.requestApplyInsets();
        }
        if(!editing)previewValue=-1;
        heroArt=null;requestedPreview="";previewWorker.getQueue().clear();
        drawHeader();
        if(editing){
            TextView back=action(getString(R.string.back_gallery),false,0);root.addView(back,lp(-1,48,6));back.setContentDescription("back_to_gallery");back.setOnClickListener(v->transition(this::showGallery));
            drawHero();
            TextView studioButton=action(getString(R.string.studio_title),true,0);
            studioButton.setMinHeight(dp(48));
            root.addView(studioButton,lp(-1,-2,8));
            studioButton.setOnClickListener(v->{
                externalScreen=true;
                studio.launch(new Intent(this,StudioActivity.class).putExtra("theme",selection));
            });
            boolean spanish="es".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
            TextView miniPet=action(getString(R.string.mini_title),false,0);
            miniPet.setMinHeight(dp(48));
            root.addView(miniPet,lp(-1,-2,8));
            miniPet.setOnClickListener(v->openMini());
            TextView export=action(spanish?"Compartir diseño":"Share design",false,0);
            export.setMinHeight(dp(48));root.addView(export,lp(-1,-2,8));
            export.setOnClickListener(v->{
                BatteryState actual=liveBattery!=null?liveBattery:BatteryState.read(this);
                int level=previewValue==-1?actual.percent:previewValue==-2?85:previewValue;
                boolean plugged=previewValue==-2||(previewValue==-1&&actual.charging);
                externalScreen=true;
                startActivity(new Intent(this,ShareActivity.class)
                    .putExtra("theme",ThemeCatalog.resolve(this,selection,level,plugged))
                    .putExtra("level",level).putExtra("charging",plugged));
            });
            chargeButton();seasonButton();drawCustomize();
        }else{
            dailyButton=action("",false,0);
            dailyButton.setBackground(gradient(new int[]{0xff154b69,0xff483279},17,0xff64fce1));
            dailyButton.setTextColor(0xffa4ffed);dailyButton.setTextSize(15);
            dailyButton.setOnClickListener(v->openDaily());
            root.addView(dailyButton,lp(-1,50,8));updateDaily();
            chargeButton();
            drawGallery();
        }
        if(ads!=null)ads.hosts(bannerSlot);
        scroll.post(()->scroll.scrollTo(0,0));
        updatePreview();

    }
    private void transition(Runnable change){if(ads!=null)ads.category(change);else change.run();}
    private void showEditor(){transition(this::enterEditor);}
    private void enterEditor(){if(ads!=null)ads.engaged();if(guideStep>=0)finishGuide();galleryScrollY=scroll.getScrollY();searchHandler.removeCallbacks(searchRefresh);editing=true;previewValue=-1;build();}
    private void showGallery(){editing=false;build();scroll.post(()->scroll.scrollTo(0,galleryScrollY));}
    private AlertDialog exitDialog;
    private void handleBack(){
        if(cover!=null){finish();return;}
        if(editing){transition(this::showGallery);return;}
        if(guideStep>=0){finishGuide();return;}
        if(isFinishing() || (exitDialog!=null && exitDialog.isShowing()))return;
        exitDialog=new AlertDialog.Builder(this)
                .setTitle(R.string.exit_question)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.exit_confirm,(dialog,which)->finish())
                .show();
    }

    private int guideStep=-1;
    private LinearLayout guide;
    private void finishGuide(){
        guideStep=-1;
        if(scroll!=null)scroll.smoothScrollTo(0,0);
        if(guide!=null)renderGuide();
    }
    private Button guideAction(int label, View.OnClickListener listener){
        Button button=new Button(this);
        button.setText(label);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setTextColor(0xFF282052);
        button.setMinHeight(dp(48));
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(dp(8),dp(6),dp(8),dp(6));
        button.setBackground(solid(0xFFEDE7FF,16));
        button.setOnClickListener(listener);
        return button;
    }
    private void guideControls(){
        guide=col();
        guide.setPadding(dp(14),dp(14),dp(14),dp(14));
        guide.setBackground(gradient(new int[]{0xFF302477,0xFF233775},18,0xFF9889EF));
        guide.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        root.addView(guide,lp(-1,-2,8));
        renderGuide();
    }
    private void renderGuide(){
        guide.removeAllViews();
        guide.setVisibility(guideStep<0?View.GONE:View.VISIBLE);
        if(guideStep<0)return;
        int[] titles={R.string.guide_choose,R.string.guide_preview,R.string.guide_pin};
        int[] tips={R.string.guide_choose_tip,R.string.guide_preview_tip,R.string.guide_pin_tip};
        guide.addView(text(getString(titles[guideStep]),17,0xFFFFE394,true));
        guide.addView(text(getString(tips[guideStep]),15,WHITE,false),lp(-1,-2,6));
        LinearLayout actions=row();
        actions.addView(guideAction(guideStep==0?R.string.guide_skip:R.string.guide_previous,v->{
            if(guideStep==0)finishGuide();
            else {guideStep--;renderGuide();}
        }),new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams next=new LinearLayout.LayoutParams(0,-2,1);
        next.setMarginStart(dp(8));
        Button forward=guideAction(guideStep==2?R.string.guide_done:R.string.guide_next,v->{
            if(guideStep==2)finishGuide();
            else {guideStep++;renderGuide();}
        });
        forward.setBackground(solid(0xFFFFD86E,16));
        actions.addView(forward,next);
        guide.addView(actions,lp(-1,-2,12));
    }

    private void openListing(){
        android.net.Uri page=android.net.Uri.parse("https://play.google.com/store/apps/details")
                .buildUpon().appendQueryParameter("id","com.lauraapps.EmojiBatteryDIYWidgets").build();
        Intent intent=new Intent(Intent.ACTION_VIEW,page).setPackage("com.android.vending");
        try {openExternal(intent);}
        catch(android.content.ActivityNotFoundException | SecurityException unavailable){
            try {openExternal(intent.setPackage(null));}
            catch(android.content.ActivityNotFoundException | SecurityException noBrowser){
                Toast.makeText(this,R.string.play_unavailable,Toast.LENGTH_LONG).show();
            }
        }
    }
    private void openMini(){
        externalScreen=true;
        startActivity(new Intent(this,MiniActivity.class));
    }
    private void primary(LinearLayout line,int label,int a,int b,int edge,Runnable task){
        TextView tile=text(getString(label),16,WHITE,true);
        tile.setMinHeight(dp(50));tile.setGravity(Gravity.CENTER);
        tile.setBackground(gradient(new int[]{a,b},19,edge));
        tile.setPadding(dp(5),dp(7),dp(5),dp(7));
        tile.setFocusable(true);tile.setOnClickListener(v->task.run());
        LinearLayout.LayoutParams part=new LinearLayout.LayoutParams(0,-1,1);
        if(line.getChildCount()>0)part.leftMargin=dp(8);
        line.addView(tile,part);
    }
    private void shortcuts(){
        LinearLayout first=row(),second=row();
        root.addView(first,lp(-1,-2,6));root.addView(second,lp(-1,-2,8));
        primary(first,R.string.scene_open,0xff16628d,0xff3858bc,0xff70e9ff,()->transition(this::chooseSeason));
        primary(first,R.string.change_emoji,0xffaa3376,0xff743db5,0xffffa3df,()->{
            if(guideStep>=0)finishGuide();
            browseAlbum(0);
        });
        primary(second,R.string.premium_open,0xff733967,0xff492481,0xffffcb69,()->transition(this::collections));
        primary(second,R.string.mini_title,0xff196064,0xff38388b,0xff6ffed8,this::openMini);
    }
    private TextView profileName,friendButton;
    private AlertDialog profileDialog;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener profileChanges=
        (prefs,key)->refreshFriendship();
    private String petName(){
        String nickname=Friendship.read(this,selection).name;
        return nickname.isEmpty()?originalName():nickname;
    }
    private void refreshFriendship(){
        if(friendButton==null)return;
        Friendship state=Friendship.read(this,selection);
        String name=state.name.isEmpty()?originalName():state.name;
        if(profileName!=null)profileName.setText(getString(R.string.friend_edit,name));
        if(editing&&selectionLabel!=null)selectionLabel.setText(name);
        if(!editing&&heroArt!=null)heroArt.setContentDescription(name+" · "+getString(R.string.edit_selected));
        boolean earned=state.last==DailyRewards.today();
        String caption=getString(earned?R.string.friend_today:R.string.friend_count,state.days);
        friendButton.setText(editing?getString(R.string.friend_edit,name)+"   "+caption:caption);
        friendButton.setContentDescription(name+" · "+caption+" · "+getString(R.string.friend_title));
    }
    private void friendshipControl(LinearLayout parent){
        friendButton=text("",13,0xffffbcd9,true);
        friendButton.setGravity(Gravity.CENTER);
        friendButton.setSingleLine();friendButton.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if(editing){
            friendButton.setFocusable(true);
            friendButton.setOnClickListener(v->openProfile());
            friendButton.setBackground(solid(0x55201358,15));
            parent.addView(friendButton,lp(-1,48,7));
        }else parent.addView(friendButton,lp(-1,-2,1));
        refreshFriendship();
    }
    private void openProfile(){
        if(profileDialog!=null)return;
        int pet=selection;
        Friendship state=Friendship.read(this,pet);
        LinearLayout body=col();
        body.addView(text(getString(R.string.friend_title),21,WHITE,true));
        TextView label=text(getString(R.string.friend_name),14,0xffa6f6eb,true);
        body.addView(label,lp(-1,-2,16));
        android.widget.EditText field=new android.widget.EditText(this);
        field.setId(View.generateViewId());label.setLabelFor(field.getId());
        field.setSingleLine();field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|
                android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});
        field.setHint(originalName());field.setHintTextColor(0xff665e81);field.setTextColor(0xff22184f);
        field.setBackground(solid(0xfff1edff,14));field.setPadding(dp(12),dp(9),dp(12),dp(9));
        field.setText(state.name);field.setSelection(field.length());
        body.addView(field,lp(-1,50,5));
        body.addView(text(getString(R.string.friend_reset),13,MUTED,false),lp(-1,-2,5));
        int[] ranks={R.string.friend_start,R.string.friend_1,R.string.friend_2,R.string.friend_3,R.string.friend_4,R.string.friend_5};
        TextView rank=text(getString(ranks[state.level()]),18,0xffffdd82,true);
        body.addView(rank,lp(-1,-2,18));
        LinearLayout hearts=row();body.addView(hearts,lp(-1,-2,3));
        for(int i=1;i<=5;i++){
            TextView heart=text(i<=state.level()?"♥":"♡",28,i<=state.level()?0xffff86b9:0xffb6b1df,true);
            heart.setGravity(Gravity.CENTER);heart.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            hearts.addView(heart,new LinearLayout.LayoutParams(0,-2,1));
        }
        body.addView(text(getString(R.string.friend_progress,state.days,state.level()),15,WHITE,true),lp(-1,-2,5));
        if(state.remaining()>0)body.addView(text(getString(R.string.friend_next,state.remaining()),14,MUTED,false),lp(-1,-2,3));
        body.addView(text(getString(state.last==DailyRewards.today()?R.string.friend_done:R.string.friend_invite),15,0xffa6f6eb,true),lp(-1,-2,12));
        body.addView(text(getString(R.string.friend_rules),14,WHITE,false),lp(-1,-2,5));
        Button save=guideAction(R.string.fx_save,v->{
            Friendship.rename(this,pet,field.getText().toString());
            profileDialog.dismiss();
        });
        save.setBackground(solid(0xffffda79,16));body.addView(save,lp(-1,-2,16));
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        field.setOnEditorActionListener((v,action,event)->{
            if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE)return false;
            save.performClick();return true;
        });
        profileDialog=displayPanel(body);
        profileDialog.setOnDismissListener(d->profileDialog=null);
    }
    private String originalName(){
        int ni=ThemeCatalog.newIndex(selection),daily=DailyArt.pet(selection);
        return getString(daily>=0?(daily==0?R.string.daily_blue:R.string.daily_gold)
                :ni>=0?newNames[ni]:names[selection%ThemeCatalog.SPECIES]);
    }
    private void homePreview(){
        LinearLayout card=row(),info=col();
        card.setPadding(dp(8),dp(8),dp(10),dp(8));
        card.setBackground(gradient(new int[]{0xff312664,0xff1c285c},24,0xff8176c2));
        root.addView(card,lp(-1,-2,6));
        heroArt=new LaunchView(this,true);
        int side=Math.max(108,Math.min(158,(getResources().getConfiguration().screenWidthDp-52)*45/100));
        card.addView(heroArt,lp(side,side,0));
        heroArt.setOnClickListener(v->showEditor());
        LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-2,1);
        right.setMarginStart(dp(10));card.addView(info,right);
        LinearLayout profile=col();
        profile.setMinimumHeight(dp(48));profile.setGravity(Gravity.CENTER);
        profile.setOnClickListener(v->openProfile());
        profile.setFocusable(true);info.addView(profile,lp(-1,-2,0));
        profileName=text("",17,WHITE,true);profileName.setGravity(Gravity.CENTER);
        profileName.setSingleLine();profileName.setEllipsize(android.text.TextUtils.TruncateAt.END);
        profile.addView(profileName,lp(-1,-2,0));
        friendshipControl(profile);
        heroStatus=text("",14,0xff95f6df,true);
        heroStatus.setGravity(Gravity.CENTER);info.addView(heroStatus,lp(-1,-2,1));
        Button apply=guideAction(R.string.pet_apply,v->showApplyOptions());
        apply.setBackground(solid(0xffffda79,16));
        apply.setTypeface(Typeface.DEFAULT_BOLD);apply.setTextSize(17);
        info.addView(apply,lp(-1,-2,6));
        Button edit=guideAction(R.string.home_edit,v->showEditor());
        edit.setContentDescription("edit_selected_mascot");
        edit.setBackground(solid(0xff38457b,16));edit.setTextColor(WHITE);
        info.addView(edit,lp(-1,-2,4));
    }
    private void drawHeader(){
        LinearLayout top=row();
        root.addView(top,lp(-1,48,0));
        TextView brand=text("Emoji Battery",22,0xFFFFDB76,true);
        if(BuildConfig.DEBUG)brand.setOnLongClickListener(v->{
            new AlertDialog.Builder(this).setTitle("AdMob · TEST").setMessage(ads.diagnostics())
                    .setPositiveButton(android.R.string.ok,null).show();
            return true;
        });
        top.addView(brand,new LinearLayout.LayoutParams(0,-1,1));
        Button settings=guideAction(R.string.settings_menu,v->transition(this::settingsMenu));
        settings.setContentDescription("settings_menu");
        top.addView(settings);
        if(editing)return;
        guideControls();
        homePreview();
        shortcuts();
        root.addView(text(getString(R.string.apply_where),16,WHITE,true),lp(-1,-2,8));
        drawScreenTools();

    }
    private void settingsMenu(){
        String[] items={getString(R.string.language_button),getString(R.string.quick_guide),
                getString(R.string.widget_menu),getString(R.string.play_rating),
                getString(R.string.share),getString(R.string.privacy_read),getString(R.string.ads_privacy_options)};
        new AlertDialog.Builder(this).setTitle(R.string.settings_menu).setItems(items,(d,which)->{
            switch(which){
                case 0:chooseLanguage();break;
                case 1:
                    if(editing)showGallery();
                    guideStep=0;renderGuide();scroll.post(()->scroll.scrollTo(0,0));break;
                case 2:widgetOptions();break;
                case 3:openListing();break;
                case 4:
                    Intent out=new Intent(Intent.ACTION_SEND).setType("text/plain");
                    out.putExtra(Intent.EXTRA_TEXT,getString(R.string.share_message));
                    openExternal(Intent.createChooser(out,getString(R.string.share)));break;
                case 5:new AlertDialog.Builder(this).setTitle(R.string.privacy_full_title)
                        .setMessage(R.string.privacy_full_body).setPositiveButton(android.R.string.ok,null).show();break;
                case 6:ads.privacy();break;
            }
        }).show();
    }
    private final androidx.activity.result.ActivityResultLauncher<Intent> widgetEditor=registerForActivityResult(
        new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),result->{
            if(result.getResultCode()!=RESULT_OK||result.getData()==null)return;
            int size=result.getData().getIntExtra("format",-1);
            if(size<0||size>2)return;
            BatteryWidgetProvider.refreshAsync(this);
            if(result.getData().getBooleanExtra("pin",false))pin(size);
        });
    private void widgetOptions(){
        externalScreen=true;
        widgetEditor.launch(new Intent(this,WidgetActivity.class));
    }
    private void chooseLanguage(){
        String current=AppLanguage.selected(this);
        String[] tags={"system","es","en"};
        String[] labels={getString(R.string.language_system),"Español","English"};
        int selected="es".equals(current)?1:"en".equals(current)?2:0;
        new AlertDialog.Builder(this).setTitle(R.string.language_button).setSingleChoiceItems(labels,selected,(dialog,which)->{
            AppLanguage.save(this,tags[which]);dialog.dismiss();
            BatteryWidgetProvider.refreshAsync(this);recreate();
        }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void drawHero(){
        LinearLayout panel=col();
        panel.setPadding(dp(10),dp(10),dp(10),dp(12));
        panel.setBackground(gradient(new int[]{0xFF172B7A,0xFF5431A7,0xFFB656B6},24,0xFF8FE2FF));
        panel.setElevation(dp(6));
        root.addView(panel,lp(-1,-2,19));
        heroArt=new LaunchView(this,true);


        panel.addView(heroArt,lp(-1,154,1));
        heroStatus=text("",13,0xFFFFF2FF,true);
        heroStatus.setGravity(Gravity.CENTER);
        heroStatus.setContentDescription("battery_status");
        panel.addView(heroStatus,lp(-1,-2,0));
        moodCaption=text("",16,0xffffe995,true);
        moodCaption.setGravity(Gravity.CENTER);
        panel.addView(moodCaption,lp(-1,-2,3));
        LinearLayout controls=row();
        panel.addView(controls,lp(-1,48,0));
        moodSeek=new android.widget.SeekBar(this);
        moodSeek.setMax(100);
        moodSeek.setContentDescription(getString(R.string.m_drag));
        moodSeek.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffdf83));
        moodSeek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff91faff));
        controls.addView(moodSeek,new LinearLayout.LayoutParams(0,-1,1));
        moodSeek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(android.widget.SeekBar bar,int value,boolean user){
                if(user){previewValue=value;updatePreview();}
            }
            public void onStartTrackingTouch(android.widget.SeekBar bar){}
            public void onStopTrackingTouch(android.widget.SeekBar bar){}
        });
        TextView real=text(getString(R.string.preview_real),12,WHITE,true);
        real.setGravity(Gravity.CENTER);real.setContentDescription(getString(R.string.preview_real));
        real.setBackground(solid(0xff362477,14));
        real.setOnClickListener(v->{previewValue=-1;updatePreview();});
        TextView power=text("⚡",17,WHITE,true);
        power.setGravity(Gravity.CENTER);
        power.setContentDescription(getString(R.string.preview_charging));
        power.setOnClickListener(v->{previewValue=-2;requestedPreview="";updatePreview();});
        controls.addView(power,lp(48,48,0));
        controls.addView(real,lp(62,48,0));
        TextView hint=text(getString(R.string.mode_auto_desc),12,WHITE,false);
        hint.setGravity(Gravity.CENTER);panel.addView(hint);
        TextView response=text(getString(R.string.pet_help),14,0xffacf6ff,true);
        response.setGravity(Gravity.CENTER);response.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        panel.addView(response,lp(-1,-2,7));
        heroArt.enablePlay(response,()->{
            thumbnails.evictAll();BatteryWidgetProvider.applyToAll(this);
        });
        LinearLayout controls2=row();panel.addView(controls2,lp(-1,-2,7));
        TextView play=petAction(controls2,R.string.pet_play,false);
        TextView move=petAction(controls2,R.string.pet_move,false);
        TextView apply=petAction(controls2,R.string.pet_apply,true);
        apply.setOnClickListener(v->showApplyOptions());
        friendshipControl(panel);
        play.setOnClickListener(v->{
            if(move.isSelected()){heroArt.move(PetPosition.CENTER,true);return;}
            new AlertDialog.Builder(this).setTitle(R.string.pet_play)
                .setItems(new String[]{getString(R.string.pet_g1),getString(R.string.pet_g2),getString(R.string.pet_g3),getString(R.string.pet_g4),getString(R.string.pet_g5)},
                    (d,i)->heroArt.react(PetGesture.values()[i],1)).show();
        });
        move.setOnClickListener(v->{
            boolean editingPosition=!move.isSelected();move.setSelected(editingPosition);
            heroArt.setMoveMode(editingPosition);
            play.setText(editingPosition?R.string.pet_center:R.string.pet_play);
            move.setText(editingPosition?R.string.pet_done:R.string.pet_move);
        });
    }
    private TextView petAction(LinearLayout row,int title,boolean highlight){
        TextView button=action(getString(title),highlight,0);
        button.setText(title);
        button.setMinHeight(dp(48));
        button.setTextSize(14);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(3),dp(5),dp(3),dp(5));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);
        if(row.getChildCount()>0)params.setMarginStart(dp(6));
        row.addView(button,params);
        return button;
    }
    private void showApplyOptions(){
        String[] choices={getString(R.string.set_lock_wallpaper),getString(R.string.lock_only),
            getString(R.string.widget_menu),getString(R.string.open_dream_settings),
            getString(R.string.dream_preview),getString(R.string.mini_title),getString(R.string.day_title)};
        Runnable[] actions={()->confirmLockWallpaper(true),()->confirmLockWallpaper(false),
            this::widgetOptions,this::dreamSetup,this::previewDream,this::openMini,this::openSchedule};
        new AlertDialog.Builder(this).setTitle(R.string.apply_where)
            .setItems(choices,(dialog,index)->{
                dialog.dismiss();
                transition(actions[index]);
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void dreamSetup(){
        new AlertDialog.Builder(this).setTitle(R.string.dream_name).setMessage(R.string.dream_guide)
            .setPositiveButton(R.string.open_dream_settings,(dialog,which)->openDreamSettings())
            .setNegativeButton(android.R.string.cancel,null).show();
    }
    private void drawScreenTools(){
        LinearLayout panel=col();
        panel.setPadding(dp(6),dp(4),dp(6),dp(4));
        panel.setBackground(gradient(new int[]{0xFF35367A,0xFF242356},22,0xFF786CD2));
        root.addView(panel,lp(-1,-2,4));
        LinearLayout destinations=row(),savers=row();
        LinearLayout widgets=row();panel.addView(widgets,lp(-1,-2,0));
        panel.addView(destinations,lp(-1,-2,5));
        panel.addView(savers,lp(-1,-2,5));
        tool(widgets,R.string.widget_tools,R.drawable.ic_widgets,0xffffd773,v->widgetOptions());
        tool(widgets,R.string.day_title,R.drawable.ic_dream_setup,0xff88ffda,v->openSchedule());
        tool(destinations,R.string.set_lock_wallpaper,R.drawable.ic_lock_art,0xFFFFDC89,v->confirmLockWallpaper(true));
        tool(destinations,R.string.lock_only,R.drawable.ic_lock_art,0xFFA3EAFF,v->confirmLockWallpaper(false));
        tool(savers,R.string.open_dream_settings,R.drawable.ic_dream_setup,0xFF8BE9FD,v->dreamSetup());
        tool(savers,R.string.dream_preview,R.drawable.ic_dream_play,0xFFE5C6FF,v->previewDream());
    }
    private void tool(LinearLayout panel,int label,int icon,int tint,View.OnClickListener listener){
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextColor(WHITE);
        b.setTextSize(14);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(48));
        b.setPaddingRelative(dp(8),dp(9),dp(5),dp(9));
        android.graphics.drawable.Drawable glyph=getDrawable(icon).mutate();
        glyph.setTint(tint);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(glyph,null,null,null);
        b.setCompoundDrawablePadding(dp(6));
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x44ffffff),solid(label==R.string.set_lock_wallpaper?0xff6546be:0x10ffffff,16),null));
        b.setOnClickListener(v->transition(()->listener.onClick(v)));
        LinearLayout.LayoutParams item=new LinearLayout.LayoutParams(0,-1,1);
        if(panel.getChildCount()>0)item.leftMargin=dp(5);
        panel.addView(b,item);
    }
    private Runnable refreshDream;
    private void previewDream(){
        android.app.Dialog dialog=new android.app.Dialog(this,android.R.style.Theme_Material_NoActionBar_Fullscreen);
        LaunchView scene=new LaunchView(this);
        FrameLayout stage=new FrameLayout(this);
        stage.setOnClickListener(v->dialog.dismiss());
        scene.enablePlay(null,null);
        stage.addView(scene,new FrameLayout.LayoutParams(-1,-1));
        Button close=guideAction(android.R.string.cancel,v->dialog.dismiss());
        close.setText(R.string.pet_close);
        FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        corner.setMargins(dp(12),dp(32),dp(12),dp(8));
        stage.addView(close,corner);
        dialog.setContentView(stage);
        dialog.setOnDismissListener(d->refreshDream=null);
        refreshDream=()->scene.refresh(wallpaperWorker);
        dialog.show();
        refreshDream.run();
    }
    private void openDreamSettings(){
        try{
            openExternal(new Intent(Settings.ACTION_DREAM_SETTINGS));
        }catch(Exception ex){
            new AlertDialog.Builder(this)
                .setTitle(R.string.dream_name)
                .setMessage(R.string.dream_unavailable)
                .setPositiveButton(android.R.string.ok,null).show();
        }
    }
    private AlertDialog wallpaperDialog;
    private Runnable refreshWallpaperPreview;
    private int wallpaperTicket;
    private boolean applyingWallpaper;

    private void confirmLockWallpaper(boolean liveDefault){
        if(applyingWallpaper || (wallpaperDialog!=null && wallpaperDialog.isShowing()))return;
        BatteryState state=BatteryState.read(this);
        int theme=ThemeCatalog.resolve(this,selection,state.percent,state.charging);
        LinearLayout content=col();
        content.setPadding(dp(20),dp(10),dp(20),dp(8));
        ImageView image=new ImageView(this);
        image.setContentDescription(getString(R.string.set_lock_wallpaper));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int height=Math.round(getResources().getDisplayMetrics().heightPixels*.45f);
        FrameLayout frame=new FrameLayout(this);
        frame.addView(image,new FrameLayout.LayoutParams(-1,-1));
        LaunchView liveScene=new LaunchView(this);
        liveScene.enablePlay(null,null);
        int width=Math.round(height*getResources().getDisplayMetrics().widthPixels/(float)getResources().getDisplayMetrics().heightPixels);
        frame.addView(liveScene,new FrameLayout.LayoutParams(width,height,Gravity.CENTER));
        content.addView(frame,new LinearLayout.LayoutParams(-1,height));
        if(widgetCount()>0)content.addView(text(getString(R.string.widget_hidden_help),13,0xff433d5b,false),lp(-1,-2,4));
        android.widget.CheckBox level=new android.widget.CheckBox(this);
        level.setText(R.string.snapshot_level);
        level.setChecked(true);
        if(liveDefault)content.addView(level,lp(-1,-2,6));
        TextView explanation=text(getString(liveDefault?R.string.wallpaper_confirm_message:R.string.lock_instructions),14,0xFF433D5B,false);
        content.addView(explanation,lp(-1,-2,4));
        ScrollView holder=new ScrollView(this);
        holder.addView(content);
        AlertDialog.Builder builder=new AlertDialog.Builder(this)
                .setTitle(liveDefault?R.string.wallpaper_confirm_title:R.string.lock_only).setView(holder)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(liveDefault?R.string.apply_wallpaper:R.string.lock_live,(d,which)->
                        chooseWallpaper(level.isChecked(),theme));
        if(!liveDefault)builder.setNeutralButton(R.string.lock_solo,(d,which)->applyLock(theme));
        AlertDialog dialog=builder.create();
        wallpaperDialog=dialog;
        dialog.setOnDismissListener(d->{refreshWallpaperPreview=null;wallpaperTicket++;image.setImageDrawable(null);wallpaperDialog=null;});
        dialog.show();
        refreshWallpaperPreview=()->{
            if(!dialog.isShowing())return;
            if(!level.isChecked()){
                loadLockPreview(dialog,image,theme,BatteryState.read(this).percent,true);
                return;
            }
            BatteryState actual=BatteryState.read(this);
            int current=ThemeCatalog.resolve(this,selection,actual.percent,actual.charging);
            wallpaperTicket++;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
            liveScene.setVisibility(View.VISIBLE);
            image.setVisibility(View.GONE);
            liveScene.display(wallpaperWorker,current,actual.percent,actual.charging);
        };
        level.setOnCheckedChangeListener((v,checked)->{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText(checked?R.string.apply_wallpaper:R.string.lock_solo);
            explanation.setText(checked?R.string.wallpaper_confirm_message:R.string.still_help);
            if(checked)refreshWallpaperPreview.run();
            else{
                liveScene.setVisibility(View.GONE);
                image.setVisibility(View.VISIBLE);
                loadLockPreview(dialog,image,theme,BatteryState.read(this).percent,true);
            }
        });
        refreshWallpaperPreview.run();
    }

    private void chooseWallpaper(boolean live,int theme){
        if(!live){applyLock(theme);return;}
        try{
            openExternal(new Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new android.content.ComponentName(this,BatteryWallpaperService.class)));
        }catch(android.content.ActivityNotFoundException|SecurityException e){
            try{openExternal(new Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));}
            catch(android.content.ActivityNotFoundException|SecurityException missing){
                new AlertDialog.Builder(this).setMessage(R.string.live_unavailable)
                    .setPositiveButton(R.string.lock_solo,(d,w)->applyLock(theme))
                    .setNegativeButton(android.R.string.cancel,null).show();
            }
        }
    }

    private void loadLockPreview(AlertDialog dialog,ImageView image,int theme,int percent,boolean lock){
        int ticket=++wallpaperTicket;
        Button apply=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        apply.setEnabled(false);
        wallpaperWorker.execute(()->{
            try{
                android.graphics.Bitmap bmp=BatteryLockWallpaper.render(getApplicationContext(),theme,percent,true,lock);
                uiHandler.post(()->{
                    if(isDestroyed()||isFinishing()||!dialog.isShowing()||ticket!=wallpaperTicket){bmp.recycle();return;}
                    image.setImageBitmap(bmp);
                    apply.setEnabled(true);
                });
            }catch(java.io.IOException|RuntimeException|OutOfMemoryError error){
                uiHandler.post(()->{
                    if(ticket==wallpaperTicket && dialog.isShowing() && !isDestroyed()){
                        dialog.dismiss();
                        Toast.makeText(this,R.string.wallpaper_failed,Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void systemLock(int theme){
        if(applyingWallpaper)return;
        applyingWallpaper=true;
        wallpaperWorker.execute(()->{
            try{
                android.net.Uri uri=BatteryLockWallpaper.export(getApplicationContext(),theme);
                uiHandler.post(()->{
                    applyingWallpaper=false;
                    if(isDestroyed() || isFinishing())return;
                    try{
                        Intent picker=android.app.WallpaperManager.getInstance(this).getCropAndSetWallpaperIntent(uri);
                        openExternal(picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                        Toast.makeText(this,R.string.lock_destination,Toast.LENGTH_LONG).show();
                    }catch(RuntimeException e){Toast.makeText(this,R.string.wallpaper_failed,Toast.LENGTH_LONG).show();}
                });
            }catch(java.io.IOException|RuntimeException|OutOfMemoryError error){
                uiHandler.post(()->{
                    applyingWallpaper=false;
                    if(!isDestroyed()&&!isFinishing())Toast.makeText(this,R.string.wallpaper_failed,Toast.LENGTH_LONG).show();
                });
            }
        });
    }
    private void applyLock(int theme){
        applyingWallpaper=true;
        wallpaperWorker.execute(()->{
            int result=R.string.wallpaper_applied;
            try{if(!LockRefreshJob.install(getApplicationContext(),theme))result=R.string.lock_once;}
            catch(java.io.IOException|RuntimeException|OutOfMemoryError error){result=R.string.wallpaper_failed;}
            final int message=result;
            uiHandler.post(()->{
                applyingWallpaper=false;
                if(isDestroyed()||isFinishing())return;
                if(message==R.string.wallpaper_failed && resumed){
                    new AlertDialog.Builder(this).setMessage(R.string.lock_retry)
                        .setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(R.string.system_picker,(d,w)->systemLock(theme)).show();
                }else Toast.makeText(this,message,Toast.LENGTH_LONG).show();
            });
        });
    }
    private final int[] packTitles={R.string.pack_snow,R.string.pack_haunt,R.string.pack_hearts,R.string.pack_royal};
    private final int[] packColors={0xff68efd4,0xffffaf5f,0xffff99bf,0xffffdf7c};
    private AlertDialog displayPanel(LinearLayout body){
        ScrollView pane=new ScrollView(this);
        pane.setBackground(gradient(new int[]{0xff11194a,0xff33216b,0xff111535},0,0));
        body.setPadding(dp(14),dp(16),dp(14),dp(12));pane.addView(body);
        AlertDialog d=new AlertDialog.Builder(this).setView(pane).setNegativeButton(android.R.string.cancel,null).create();
        d.show();return d;
    }
    private TextView dailyButton;
    private AlertDialog dailyDialog;
    private LinearLayout dailyBody;
    private int dailyFocus;
    private long dailyDate;
    private void updateDaily(){
        refreshFriendship();
        long today=DailyRewards.today();
        DailyRewards state=DailyRewards.read(this);
        if(dailyButton!=null)dailyButton.setText((state.ready(today)?"✦  ":"✓  ")+getString(R.string.daily_title)+"   "+state.count+" / 7    ›");
        if(dailyDialog!=null&&dailyDialog.isShowing()&&dailyDate!=today){
            dailyDate=today;dailyFocus=Math.min(6,state.count);renderDaily();
        }
    }
    private void openDaily(){
        if(dailyDialog!=null&&dailyDialog.isShowing())return;
        DailyRewards state=DailyRewards.read(this);dailyDate=DailyRewards.today();
        dailyFocus=state.ready(dailyDate)?state.count:Math.max(0,state.count-1);
        dailyBody=col();dailyDialog=displayPanel(dailyBody);
        dailyDialog.getButton(AlertDialog.BUTTON_NEGATIVE).setText(R.string.daily_back);
        dailyDialog.setOnDismissListener(ignored->{
            if(ads!=null)ads.cancelPack();
            dailyDialog=null;dailyBody=null;
        });
        renderDaily();
    }
    private void useDaily(int day,boolean halo){
        DailyRewards.apply(this,day,halo);
        if(dailyDialog!=null)dailyDialog.dismiss();
        selection=ThemeCatalog.load(this);previewValue=-1;
        thumbnails.evictAll();requestedPreview="";
        BatteryWidgetProvider.refreshAsync(this);
        LockRefreshJob.refreshAsync(this);
        enterEditor();
        scroll.post(()->{if(heroArt!=null)scroll.scrollTo(0,Math.max(0,((View)heroArt.getParent()).getTop()-dp(12)));});
    }
    private void renderDaily(){
        if(dailyDialog==null||!dailyDialog.isShowing()||isFinishing()||isDestroyed())return;
        DailyRewards state=DailyRewards.read(this);
        LinearLayout body=dailyBody;body.removeAllViews();
        int focus=dailyFocus;
        boolean ready=state.ready(DailyRewards.today());
        body.addView(text(getString(R.string.daily_title)+"   "+state.count+" / 7",21,WHITE,true));
        body.addView(text(getString(R.string.daily_hint),13,MUTED,false),lp(-1,-2,5));
        if(!ready)body.addView(text(getString(state.count==7?R.string.daily_finished:R.string.daily_tomorrow),
                14,0xff9fffdc,true),lp(-1,-2,6));
        for(int n=0;n<7;n++){
            final int day=n;
            boolean earned=state.has(day),next=ready&&day==state.count;
            int color=DailyRewards.COLORS[n];
            LinearLayout card=col();
            card.setPadding(dp(8),dp(6),dp(8),dp(6));
            card.setBackground(gradient(new int[]{0xff242e69,0xff392765},16,
                day==focus||next?color:0xff59508b));
            body.addView(card,lp(-1,-2,7));
            LinearLayout strip=row();card.addView(strip,lp(-1,-2,0));
            strip.setGravity(Gravity.CENTER_VERTICAL);
            if(n==2||n==6){
                ImageView pet=new ImageView(this);
                pet.setImageBitmap(DailyArt.portrait(n==2?0:1));strip.addView(pet,lp(42,42,0));
            }else{
                TextView token=text(new String[]{"●","✧","","◇","☾","♫",""}[n],25,color,true);
                token.setGravity(Gravity.CENTER);strip.addView(token,lp(42,42,0));
            }
            LinearLayout copy=col();strip.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
            copy.addView(text(getString(R.string.daily_day,n+1)+(earned?"  ✓":""),12,color,true));
            copy.addView(text(getString(DailyRewards.LABELS[n]),14,WHITE,true));
            if(earned||next){
                boolean active=earned&&DailyRewards.active(this,n);
                int title=next?R.string.daily_claim:!active?R.string.daily_use:
                        day==2||day==6?R.string.daily_active:R.string.daily_off;
                TextView use=text(getString(title),13,0xff15163b,true);
                use.setPadding(dp(5),0,dp(5),0);use.setGravity(Gravity.CENTER);
                use.setBackground(solid(color,13));use.setFocusable(true);
                strip.addView(use,lp(next?90:69,48,0));
                use.setOnClickListener(v->{
                    if(next){
                        if(DailyRewards.collect(this,day))Toast.makeText(this,R.string.daily_saved,Toast.LENGTH_SHORT).show();
                        dailyFocus=day;updateDaily();renderDaily();return;
                    }
                    if((day==0||day==4)&&DayPlan.read(this).enabled){
                        new AlertDialog.Builder(this).setMessage(R.string.daily_manual)
                            .setNegativeButton(android.R.string.cancel,null)
                            .setPositiveButton(android.R.string.ok,(d,w)->useDaily(day,false)).show();
                    }else useDaily(day,false);
                });
            }
            if(earned){
                strip.setFocusable(true);
                strip.setOnClickListener(v->{dailyFocus=day;renderDaily();});
                if(day==focus){
                    boolean has=state.halo(day);
                    boolean active=getSharedPreferences("style",0).getInt("halo",0)==day+1;
                    TextView extra=text("✧  "+getString(!has?R.string.daily_bonus:active?R.string.daily_remove_halo:R.string.daily_use_halo),14,color,true);
                    extra.setGravity(Gravity.CENTER);extra.setBackground(solid(0xff191d4c,12));
                    extra.setFocusable(true);card.addView(extra,lp(-1,48,6));
                    extra.setOnClickListener(v->{
                        if(has){useDaily(day,true);return;}
                        new AlertDialog.Builder(this).setTitle(R.string.daily_watch).setMessage(R.string.daily_sure)
                            .setNegativeButton(android.R.string.cancel,null)
                            .setPositiveButton(R.string.daily_watch,(d,which)->{
                                if(ads!=null&&dailyDialog!=null&&dailyDialog.isShowing())ads.halo(day,this::renderDaily);
                                else Toast.makeText(this,R.string.premium_retry,Toast.LENGTH_SHORT).show();
                            }).show();
                    });
                }
            }
        }
    }
    private void recordDesign(int id){
        if(PetAlbum.collect(this,id))
            Toast.makeText(this,R.string.album_new,Toast.LENGTH_LONG).show();
    }
    private String designName(int id){
        return getString(id<ThemeCatalog.COUNT?names[id]:newNames[id-ThemeCatalog.COUNT]);
    }
    private void decorateHeart(TextView heart,int id){
        boolean on=PetAlbum.favorite(this,id);
        heart.setText(on?"♥":"♡");
        heart.setTextColor(on?0xffff87bc:0xfff4efff);
        heart.setSelected(on);
        heart.setContentDescription(getString(on?R.string.album_remove:R.string.album_add)+" · "+designName(id));
    }
    private TextView heart(int id){
        TextView h=text("",25,WHITE,true);h.setGravity(Gravity.CENTER);
        h.setFocusable(true);decorateHeart(h,id);
        h.setOnClickListener(v->{
            PetAlbum.toggle(this,id);decorateHeart(h,id);
            if(filter==PetAlbum.FAVORITES&&!editing)renderGallery();
        });
        return h;
    }
    private void browseAlbum(int category){
        searchHandler.removeCallbacks(searchRefresh);
        searchText="";galleryLimit=16;filter=category;editing=false;
        build();
        scroll.post(()->{if(gallery!=null)scroll.scrollTo(0,Math.max(0,gallery.getTop()-dp(180)));});
    }
    private void applyFrame(int group){
        getSharedPreferences("style",0).edit().putInt("albumFrame",group+1)
            .putInt("studio"+StudioDesign.BORDER,1).putInt("studio"+StudioDesign.SOLO,0).apply();
        thumbnails.evictAll();requestedPreview="";
        BatteryWidgetProvider.refreshAsync(this);
        if(group>=0){
            editing=true;previewValue=-1;
            build();
            scroll.post(()->scroll.scrollTo(0,Math.max(0,((View)heroArt.getParent()).getTop()-dp(12))));
        }else build();
    }
    private void album(){
        LinearLayout body=col();
        int total=0,prizes=0;
        for(int i=0;i<PetAlbum.GROUPS;i++){
            total+=PetAlbum.progress(this,i);if(PetAlbum.earned(this,i))prizes++;
        }
        body.addView(text(getString(R.string.album_open)+"   "+total+" / "+PetAlbum.TOTAL,21,WHITE,true));
        body.addView(text(getString(R.string.album_guide),14,MUTED,false),lp(-1,-2,6));
        body.addView(text("✦  "+getString(R.string.album_prizes)+"   "+prizes+" / "+PetAlbum.GROUPS,15,0xffffdf7c,true),lp(-1,-2,8));
        AlertDialog dialog=displayPanel(body);
        StudioDesign design=StudioDesign.read(this);
        if(design.v[StudioDesign.FRAME]!=0){
            TextView reset=action(getString(R.string.album_reset),false,0);
            body.addView(reset,lp(-1,48,8));
            reset.setOnClickListener(v->{dialog.dismiss();applyFrame(-1);});
        }
        for(int pass=0;pass<2;pass++)for(int g=0;g<PetAlbum.GROUPS;g++){
            if(PetAlbum.earned(this,g)!=(pass==0))continue;
            int group=g,count=PetAlbum.progress(this,g),size=PetAlbum.size(g);
            boolean locked=!PetAlbum.accessible(this,PetAlbum.START[g]);
            boolean earned=PetAlbum.earned(this,g);
            LinearLayout card=col();card.setPadding(dp(12),dp(10),dp(12),dp(10));
            card.setBackground(gradient(new int[]{0xff1d295e,0xff382164},18,PetAlbum.EDGE[g]));
            body.addView(card,lp(-1,-2,12));
            card.addView(text(getString(PetAlbum.TITLES[g])+"   "+count+" / "+size,17,WHITE,true));
            android.widget.ProgressBar progress=new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            progress.setMax(size);progress.setProgress(count);
            progress.setProgressTintList(android.content.res.ColorStateList.valueOf(PetAlbum.EDGE[g]));
            card.addView(progress,lp(-1,12,4));
            if(locked)card.addView(text(getString(R.string.album_premium),13,MUTED,false));
            TextView open=action(getString(locked?R.string.album_open_pack:R.string.album_view),false,0);
            open.setTextSize(14);card.addView(open,lp(-1,48,5));
            open.setOnClickListener(v->{dialog.dismiss();if(locked)collections();else browseAlbum(group+1);});
            if(earned){
                boolean active=design.v[StudioDesign.FRAME]==g+1&&!design.solo()&&design.v[StudioDesign.BORDER]==1;
                TextView use=action("✦  "+getString(active?R.string.album_used:R.string.album_apply),true,0);
                use.setBackground(gradient(new int[]{0xff1d1745,0xff362964},16,PetAlbum.GLEAM[g]));
                use.setTextColor(PetAlbum.EDGE[g]);use.setEnabled(!active);
                use.setOnClickListener(v->{dialog.dismiss();applyFrame(group);});
                card.addView(use,lp(-1,48,7));
            }
        }
    }
    private int unlockedCount(){
        int count=0;
        for(int p=0;p<PremiumPacks.COUNT;p++)if(PremiumPacks.owned(this,p))count++;
        return count;
    }
    private void collections(){
        LinearLayout body=col();
        body.addView(text(getString(R.string.premium_title),21,WHITE,true));
        body.addView(text(getString(R.string.premium_intro),14,MUTED,false),lp(-1,-2,5));
        AlertDialog dialog=displayPanel(body);
        int initialAccess=unlockedCount();
        dialog.setOnDismissListener(d->{
            if(ads!=null)ads.cancelPack();
            if(!editing&&!isFinishing()&&!isDestroyed()&&initialAccess!=unlockedCount()){
                int before=scroll.getScrollY();build();scroll.post(()->scroll.scrollTo(0,before));
            }
        });
        for(int k=0;k<PremiumPacks.COUNT;k++){
            final int pack=k;
            LinearLayout card=col();
            card.setPadding(dp(9),dp(10),dp(9),dp(10));
            card.setBackground(gradient(new int[]{0xff202660,0xff351f63},18,packColors[k]));
            body.addView(card,lp(-1,-2,12));
            card.addView(text(getString(packTitles[k])+"   "+PetAlbum.progress(this,k+PetAlbum.FREE)+" / 3",18,packColors[k],true));
            LinearLayout strip=row();
            card.addView(strip,lp(-1,-2,5));
            TextView button=action("",true,0);
            button.setGravity(Gravity.CENTER);
            button.setTextSize(14);
            Runnable refresh=()->{
                if(!dialog.isShowing())return;
                boolean unlocked=PremiumPacks.owned(this,pack);
                button.setText(unlocked?R.string.premium_done:R.string.premium_watch);
                button.setEnabled(true);
                if(unlocked)button.setBackground(solid(0xff176055,14));
            };
            Runnable ask=()->{
                if(PremiumPacks.owned(this,pack)){refresh.run();return;}
                new AlertDialog.Builder(this).setTitle(packTitles[pack]).setMessage(R.string.premium_sure)
                    .setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(R.string.premium_watch,(d,w)->{
                        if(ads!=null&&dialog.isShowing())ads.unlock(pack,refresh);
                    }).show();
            };
            for(int i=0;i<3;i++){
                int index=PremiumPacks.FIRST+3*k+i;
                int theme=ThemeCatalog.defaultNewTheme(index);
                LinearLayout tile=col();
                strip.addView(tile,new LinearLayout.LayoutParams(0,-2,1));
                ImageView icon=new ImageView(this);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                tile.addView(icon,lp(-1,82,0));
                TextView name=text(getString(newNames[index]),12,WHITE,true);
                name.setGravity(Gravity.CENTER);name.setMinLines(2);
                tile.addView(name,lp(-1,-2,2));
                int rank=PetAlbum.rarity(ThemeCatalog.COUNT+index);
                TextView tag=text(getString(PetAlbum.LABELS[rank]),11,PetAlbum.COLORS[rank],true);
                tag.setGravity(Gravity.CENTER);tile.addView(tag,lp(-1,-2,1));
                tile.setContentDescription(getString(newNames[index]));
                tile.setFocusable(true);
                tile.setOnClickListener(v->{
                    if(!PremiumPacks.owned(this,pack)){ask.run();return;}
                    dialog.dismiss();
                    recordDesign(ThemeCatalog.COUNT+index);
                    selection=theme;
                    ThemeCatalog.save(this,selection);
                    BatteryWidgetProvider.applyToAll(this);
                    showEditor();
                });
                previewWorker.execute(()->{
                    android.graphics.Bitmap base=BatteryArt.portrait(getApplicationContext(),theme);
                    if(base==null)return;
                    BatteryState state=BatteryState.read(getApplicationContext());
                    android.graphics.Bitmap art=FaceArt.express(base,FaceArt.index(theme),
                            DayPlan.mood(DayPlan.read(getApplicationContext()).current(),state.percent,state.charging,false));
                    uiHandler.post(()->{if(dialog.isShowing())icon.setImageBitmap(art);});
                });
            }
            button.setOnClickListener(v->{
                if(PremiumPacks.owned(this,pack)){dialog.dismiss();browseAlbum(PetAlbum.FREE+pack+1);}
                else ask.run();
            });
            card.addView(button,lp(-1,48,5));
            refresh.run();
        }
    }
    private static final int[] EFFECT_LABELS={R.string.fx_off,R.string.fx_energy,R.string.fx_bolt,
        R.string.fx_rings,R.string.fx_hearts,R.string.fx_wings};
    private String effectLabel(){
        return getString(R.string.fx_title)+" · "+getString(EFFECT_LABELS[ChargeCue.selected(this)]);
    }
    private void chargeButton(){
        TextView button=action(effectLabel(),false,0);
        button.setContentDescription(effectLabel());
        button.setMinHeight(dp(48));button.setTextSize(15);
        button.setTextColor(0xffc8fcff);
        button.setBackground(gradient(new int[]{0xff143970,0xff3a287d},18,0xff70e6ff));
        button.setOnClickListener(v->showEffects(button));
        root.addView(button,lp(-1,-2,8));
    }
    private void showEffects(TextView source){
        android.content.SharedPreferences prefs=getSharedPreferences("style",0);
        int[] chosen={ChargeCue.selected(this)};
        LinearLayout box=col();
        box.setPadding(dp(14),dp(14),dp(14),dp(10));
        box.setBackground(gradient(new int[]{0xff101844,0xff322062,0xff161542},0,0));
        box.addView(text(getString(R.string.fx_title),21,WHITE,true));
        LaunchView preview=new LaunchView(this,true);
        box.addView(preview,lp(-1,190,6));
        TextView caption=text(getString(R.string.fx_note),13,0xffffe79c,true);
        caption.setGravity(Gravity.CENTER);box.addView(caption);
        android.os.PowerManager pm=getSystemService(android.os.PowerManager.class);
        boolean motion=android.animation.ValueAnimator.areAnimatorsEnabled()&&(pm==null||!pm.isPowerSaveMode());
        box.addView(text(getString(motion?R.string.fx_tip:R.string.fx_motion),13,0xffe1ddff,false),lp(-1,-2,6));
        TextView[] chips=new TextView[6];
        Runnable show=()->{
            for(int j=0;j<chips.length;j++){
                boolean on=chosen[0]==j;
                chips[j].setSelected(on);
                chips[j].setText((on?"✓  ":"")+getString(EFFECT_LABELS[j]));
                chips[j].setBackground(on?gradient(new int[]{0xff247cc5,0xff8547dd},15,0xffafffff):solid(0xff413576,15));
            }
            preview.display(previewWorker,selection,68,true);
            preview.previewEffect(chosen[0]);
            if(BuildConfig.DEBUG)android.util.Log.d("EmojiCharge","preview "+chosen[0]);
        };
        for(int i=0;i<3;i++){
            LinearLayout pair=row();box.addView(pair,lp(-1,-2,6));
            for(int j=0;j<2;j++){
                int index=i*2+j;
                TextView chip=chips[index]=text("",14,WHITE,true);
                chip.setGravity(Gravity.CENTER);chip.setFocusable(true);chip.setMinHeight(dp(48));
                chip.setContentDescription(getString(EFFECT_LABELS[index]));
                chip.setOnClickListener(v->{chosen[0]=index;show.run();});
                LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-2,1);
                if(j==1)size.leftMargin=dp(6);
                pair.addView(chip,size);
            }
        }
        android.widget.CheckBox full=new android.widget.CheckBox(this);
        full.setText(R.string.fx_full);full.setTextColor(WHITE);full.setTextSize(15);full.setMinHeight(dp(48));
        full.setChecked(prefs.getBoolean("fullEffect",true));
        box.addView(full,lp(-1,-2,5));
        TextView demo=action(getString(R.string.fx_demo),false,0);
        demo.setContentDescription(getString(R.string.fx_demo));demo.setGravity(Gravity.CENTER);demo.setMinHeight(dp(48));
        demo.setOnClickListener(v->{
            preview.display(previewWorker,selection,100,true);preview.previewEffect(ChargeCue.FULL);
            if(BuildConfig.DEBUG)android.util.Log.d("EmojiCharge","preview 6");
        });
        box.addView(demo,lp(-1,-2,2));
        ScrollView pane=new ScrollView(this);pane.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(this).setView(pane)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.fx_save,(d,which)->{
                    prefs.edit().putInt("chargeEffect",chosen[0]).putBoolean("fullEffect",full.isChecked()).apply();
                    ChargeCue.observe(this,BatteryState.read(this));
                    source.setText(effectLabel()+"    ›");source.setContentDescription(effectLabel());
                    if(heroArt!=null){requestedPreview="";updatePreview();}
                    Toast.makeText(this,R.string.fx_saved,Toast.LENGTH_SHORT).show();
                }).create();
        dialog.show();show.run();
    }
    private void openSchedule(){
        externalScreen=true;
        studio.launch(new Intent(this,DayActivity.class).putExtra("theme",selection));
    }
    private void seasonButton(){
        int id=SeasonArt.selected(this);
        TextView season=action(getString(R.string.scene_open)+" · "+sceneName(id),false,0);
        sceneButton=editing?season:null;
        season.setTextSize(15);season.setMinHeight(dp(48));
        season.setOnClickListener(v->transition(this::chooseSeason));
        if(editing)root.addView(season,lp(-1,-2,8));
        TextView hint=text(getString(id==0?R.string.classic_help:R.string.classic_edit),14,0xffbdf6ff,id!=0);
        if(id!=0){
            hint.setMinHeight(dp(48));hint.setFocusable(true);
            hint.setOnClickListener(v->transition(()->{
                getSharedPreferences("style",0).edit().putBoolean("useSchedule",false).putInt("season",0).apply();
                thumbnails.evictAll();BatteryWidgetProvider.applyToAll(this);
                if(editing)build();else enterEditor();
                scroll.post(()->scroll.smoothScrollTo(0,selectionLabel.getTop()+((View)selectionLabel.getParent()).getTop()-dp(180)));
            }));
        }
        root.addView(hint,lp(-1,-2,6));
        lastPeriod=DayPlan.read(this).current();
    }
    private final androidx.activity.result.ActivityResultLauncher<Intent> studio=registerForActivityResult(
        new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),r->{
            if(r.getResultCode()==RESULT_OK){
                thumbnails.evictAll();requestedPreview="";LockRefreshJob.refreshAsync(this);
                BatteryWidgetProvider.applyToAll(this);
                int before=scroll.getScrollY();build();scroll.post(()->scroll.scrollTo(0,before));
            }
        });
    private String sceneName(int id){return getString(SeasonArt.label(id));}
    private void chooseSeason(){
        LinearLayout body=col();
        body.addView(text(getString(R.string.scene_open),21,WHITE,true));
        if(DayPlan.read(this).enabled)body.addView(text(getString(R.string.day_switch),14,WHITE,true));
        body.addView(text(getString(R.string.scene_tip),14,MUTED,false),lp(-1,-2,6));
        AlertDialog dialog=displayPanel(body);
        int current=SeasonArt.selected(this);
        for(int rowIndex=0;rowIndex<SeasonArt.OPTIONS/2;rowIndex++){
            LinearLayout strip=row();
            body.addView(strip,lp(-1,-2,12));
            for(int column=0;column<2;column++){
                int id=SeasonArt.option(rowIndex*2+column);
                LinearLayout tile=col();
                LinearLayout.LayoutParams part=new LinearLayout.LayoutParams(0,-2,1);
                if(column==1)part.leftMargin=dp(8);
                strip.addView(tile,part);
                tile.setPadding(dp(6),dp(6),dp(6),dp(6));
                tile.setBackground(gradient(new int[]{0xff202660,0xff351f63},15,current==id?0xffffdf7c:0xff6756ba));
                ImageView icon=new ImageView(this);
                tile.addView(icon,lp(-1,120,0));
                String label=sceneName(id);
                TextView title=text((id==current?"✓  ":"")+label,14,WHITE,true);
                title.setGravity(Gravity.CENTER);tile.addView(title,lp(-1,-2,5));
                tile.setFocusable(true);tile.setContentDescription(label);tile.setSelected(id==current);
                tile.setOnClickListener(v->{
                    dialog.dismiss();
                    getSharedPreferences("style",0).edit().putBoolean("useSchedule",false).putInt("season",id).apply();
                    BatteryWidgetProvider.applyToAll(this);
                    thumbnails.evictAll();
                    requestedPreview="";
                    int before=scroll.getScrollY();build();scroll.post(()->scroll.scrollTo(0,before));
                });
                int theme=selection;
                BatteryState state=liveBattery!=null?liveBattery:BatteryState.read(this);
                previewWorker.execute(()->{
                    android.graphics.Bitmap art=BatteryArt.portrait(getApplicationContext(),theme);
                    if(art==null)return;
                    android.graphics.Bitmap sample=android.graphics.Bitmap.createBitmap(320,640,android.graphics.Bitmap.Config.ARGB_8888);
                    BatteryLockWallpaper.animate(new android.graphics.Canvas(sample),art,theme,state.percent,state.charging,false,null,-1,320,640,SeasonArt.load(getApplicationContext(),id),PetPosition.read(getApplicationContext()));
                    uiHandler.post(()->{if(dialog.isShowing())icon.setImageBitmap(sample);});
                });
            }
        }
    }
    private void drawGallery(){
        root.addView(text(getString(R.string.section_explore),21,WHITE,true),lp(-1,-2,15));
        LinearLayout library=row();
        root.addView(library,lp(-1,48,8));
        TextView shelf=action("✦ "+getString(R.string.album_open),false,0);
        shelf.setTextSize(14);shelf.setGravity(Gravity.CENTER);shelf.setPadding(dp(3),0,dp(3),0);
        library.addView(shelf,new LinearLayout.LayoutParams(0,-1,1));
        shelf.setOnClickListener(v->album());
        TextView favorites=action("♥ "+getString(R.string.album_faves),filter==PetAlbum.FAVORITES,0);
        favorites.setTextSize(14);favorites.setGravity(Gravity.CENTER);favorites.setPadding(dp(3),0,dp(3),0);
        LinearLayout.LayoutParams side=new LinearLayout.LayoutParams(0,-1,1);side.leftMargin=dp(6);
        library.addView(favorites,side);
        favorites.setOnClickListener(v->browseAlbum(filter==PetAlbum.FAVORITES?0:PetAlbum.FAVORITES));
        filters=row();
        android.widget.HorizontalScrollView categoryScroll=new android.widget.HorizontalScrollView(this);
        categoryScroll.setHorizontalScrollBarEnabled(false);
        categoryScroll.setFillViewport(false);
        categoryScroll.addView(filters,new android.widget.FrameLayout.LayoutParams(-2,-1));
        root.addView(categoryScroll,lp(-1,48,13));
        categoryScroll.post(()->{if(filter!=PetAlbum.FAVORITES){View selected=filters.findViewWithTag(filter);if(selected==null)return;categoryScroll.scrollTo(Math.max(0,selected.getLeft()-dp(12)),0);}});
        addFilter(getString(R.string.filter_all),0);
        addFilter(getString(R.string.filter_signature),1);
        addFilter(getString(R.string.filter_pastel),2);
        addFilter(getString(R.string.filter_cats),3);
        addFilter(getString(R.string.filter_dogs),4);
        addFilter(getString(R.string.filter_bears),5);
        addFilter(getString(R.string.filter_fruits),6);
        addFilter(getString(R.string.filter_fantasy),7);
        addFilter(getString(R.string.filter_food),8);
        addFilter(getString(R.string.filter_aquatic),9);
        addFilter(getString(R.string.filter_space),10);
        addFilter(getString(R.string.filter_emotions),11);
        addFilter(getString(R.string.filter_nature),12);
        for(int k=0;k<PremiumPacks.COUNT;k++)if(PremiumPacks.owned(this,k))addFilter(getString(packTitles[k]),13+k);
        android.widget.EditText search=new android.widget.EditText(this);
        search.setSingleLine(true);search.setTextColor(WHITE);search.setHintTextColor(MUTED);search.setTextSize(14);search.setPadding(dp(14),0,dp(14),0);
        search.setBackground(solid(0xFF30276C,14));search.setHint(R.string.search_mascots);search.setText(searchText);
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setOnEditorActionListener((v,action,event)->{((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();return true;});
        root.setFocusableInTouchMode(true);root.requestFocus();
        root.addView(search,lp(-1,48,8));
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){searchText=s.toString();searchHandler.removeCallbacks(searchRefresh);searchHandler.postDelayed(searchRefresh,180);}public void afterTextChanged(android.text.Editable e){}});
        galleryCount=text("",12,MUTED,false);root.addView(galleryCount,lp(-1,-2,5));
        gallery=col();
        gallery.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->loadVisibleCards());
        root.addView(gallery,lp(-1,-2,8));
        renderGallery();
    }
    private void addFilter(String name,int index){
        TextView label=text(name,12,filter==index?WHITE:0xFFE5DFFF,true);
        label.setGravity(Gravity.CENTER);
        label.setBackground(filter==index
          ?gradient(new int[]{0xFF06BEFE,0xFF8555FF},17,0xFFADEBFF)
          :gradient(new int[]{0xFF293B80,0xFF423475},17,0xFF655BB6));
        label.setPadding(dp(14),0,dp(14),0);
        label.setMinWidth(dp(80));
        label.setSingleLine(true);
        label.setFocusable(true);
        label.setTag(index);label.setSelected(filter==index);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(44));
        p.rightMargin=dp(6);filters.addView(label,p);
        label.setOnClickListener(v->{if(filter==index)return;Runnable change=()->{if(filter==PetAlbum.FAVORITES){browseAlbum(index);return;}filter=index;galleryLimit=16;refreshFilters();renderGallery();};if(ads!=null)ads.category(change);else change.run();});
    }
    private void refreshFilters(){for(int i=0;i<filters.getChildCount();i++){TextView v=(TextView)filters.getChildAt(i);boolean selected=Integer.valueOf(filter).equals(v.getTag());v.setSelected(selected);v.setTextColor(selected?WHITE:0xFFE5DFFF);v.setBackground(selected?gradient(new int[]{0xFF06BEFE,0xFF8555FF},17,0xFFA2E6FF):gradient(new int[]{0xFF293B80,0xFF423475},17,0xFF655BB6));}}
    private final java.util.ArrayList<Thumbnail> cards=new java.util.ArrayList<>();
    private final class Thumbnail {
        final View row;
        final ImageView target;
        final String key;
        final int theme,level,generation;
        final boolean charging;
        volatile int revision;
        boolean active;
        Thumbnail(View row,ImageView target,String key,int theme,int level,boolean charging){
            this.row=row;this.target=target;this.key=key;this.theme=theme;
            this.level=level;this.charging=charging;generation=galleryGeneration;
        }
        void show(boolean wanted){
            if(active==wanted)return;
            active=wanted;
            int ticket=++revision;
            if(!wanted){target.setImageDrawable(null);return;}
            android.graphics.Bitmap hit=thumbnails.get(key);
            if(hit!=null){target.setImageBitmap(hit);return;}
            renderWorker.execute(()->{
                if(generation!=galleryGeneration||ticket!=revision)return;
                android.graphics.Bitmap bmp=BatteryLockWallpaper.card(getApplicationContext(),theme,level,charging,200);
                if(generation!=galleryGeneration||ticket!=revision)return;
                uiHandler.post(()->{
                    if(isDestroyed()||isFinishing()||generation!=galleryGeneration||ticket!=revision)return;
                    thumbnails.put(key,bmp);
                    target.setImageBitmap(bmp);
                });
            });
        }
    }
    private void loadVisibleCards(){
        if(editing||!resumed||gallery==null||scroll==null||isDestroyed())return;
        int origin=root.getPaddingTop()+gallery.getTop(),y=scroll.getScrollY(),h=scroll.getHeight();
        int margin=dp(220);
        for(Thumbnail card:cards){
            card.show(RenderBudget.near(origin+card.row.getTop(),origin+card.row.getBottom(),y,h,margin));
        }
    }
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(level>=TRIM_MEMORY_RUNNING_LOW){
            thumbnails.evictAll();
            if(!resumed)for(Thumbnail card:cards)card.show(false);
        }
    }
    private void renderGallery(){
        cards.clear();
        galleryGeneration++;renderWorker.getQueue().clear();gallery.removeAllViews();
        boolean specific=filter>0&&filter<=PetAlbum.GROUPS;
        int start=specific?PetAlbum.START[filter-1]:0;
        int count=specific?PetAlbum.size(filter-1):PetAlbum.TOTAL;
        java.util.ArrayList<Integer> matches=new java.util.ArrayList<>();
        String query=normalizeSearch(searchText);
        for(int i=start;i<start+count;i++){
            if(!PetAlbum.accessible(this,i)||(filter==PetAlbum.FAVORITES&&!PetAlbum.favorite(this,i)))continue;
            String name=designName(i);
            if(query.isEmpty()||normalizeSearch(name).contains(query))matches.add(i);
        }
        int totalMatches=matches.size();
        final int visibleCount=Math.min(totalMatches,galleryLimit);
        if(galleryCount!=null)galleryCount.setText(getString(R.string.gallery_result_count,visibleCount,totalMatches));
        if(specific){
            int g=filter-1;
            TextView stat=text(getString(PetAlbum.TITLES[g])+"  ·  "+PetAlbum.progress(this,g)+" / "+count+
                (PetAlbum.earned(this,g)?"   ✦ "+getString(R.string.album_earned):""),14,PetAlbum.EDGE[g],true);
            gallery.addView(stat,lp(-1,-2,4));
        }
        if(totalMatches==0){gallery.addView(text(getString(filter==PetAlbum.FAVORITES&&query.isEmpty()?R.string.album_empty:R.string.search_empty),14,WHITE,false),lp(-1,-2,12));if(ads!=null)ads.hosts(bannerSlot);return;}
        final BatteryState battery=liveBattery!=null?liveBattery:BatteryState.read(this);
        String prefix=lastPeriod+":"+SeasonArt.selected(this)+":";
        gallery.post(this::loadVisibleCards);
        for(int line=0;line<(visibleCount+1)/2;line++){
            LinearLayout horizontal=row();
            gallery.addView(horizontal,lp(-1,206,10));
            for(int col=0;col<2;col++){
                if(line*2+col>=visibleCount){
                    View empty=new View(this);horizontal.addView(empty,new LinearLayout.LayoutParams(0,-1,1));break;
                }
                final int catalogIndex=matches.get(line*2+col);
                final int index=catalogIndex<ThemeCatalog.COUNT?catalogIndex:ThemeCatalog.defaultNewTheme(catalogIndex-ThemeCatalog.COUNT);
                final boolean chosen=ThemeCatalog.gallerySelected(index,selection);
                final int shownTheme=chosen?selection:index;
                LinearLayout item=col();
                item.setPadding(dp(5),dp(6),dp(5),dp(9));
                item.setBackground(gradient(new int[]{0xFF222A79,0xFF39226E},17,chosen?0xFF6CEFFF:0xFF7558CB));
                item.setElevation(chosen?dp(5):0);
                LinearLayout.LayoutParams part=new LinearLayout.LayoutParams(0,-1,1);
                if(col==1)part.leftMargin=dp(9);
                horizontal.addView(item,part);
                ImageView image=new ImageView(this);
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                final int level=battery.percent;
                final boolean charging=battery.charging;
                final int theme=chosen?ThemeCatalog.resolve(this,shownTheme,level,charging):shownTheme;
                LaunchView selectedPreview=null;
                if(chosen){
                    selectedPreview=new LaunchView(this,true);
                    selectedPreview.display(previewWorker,theme,level,charging);
                }else{
                    String key=prefix+theme+":"+level+":"+charging;
                    cards.add(new Thumbnail(horizontal,image,key,theme,level,charging));
                }
                int tier=PetAlbum.rarity(catalogIndex);
                LinearLayout tags=row();
                TextView tierLabel=text((PetAlbum.seen(this,catalogIndex)?"✓  ":"")+getString(PetAlbum.LABELS[tier]),12,PetAlbum.COLORS[tier],true);
                tierLabel.setGravity(Gravity.CENTER_VERTICAL);tierLabel.setPadding(dp(5),0,0,0);
                tags.addView(tierLabel,new LinearLayout.LayoutParams(0,-1,1));
                tags.addView(heart(catalogIndex),lp(48,48,0));
                item.addView(tags,lp(-1,48,0));
                item.addView(chosen?selectedPreview:image,lp(-1,111,0));
                TextView label=text(getString(catalogIndex<ThemeCatalog.COUNT?names[catalogIndex]:newNames[catalogIndex-ThemeCatalog.COUNT])+(chosen?"  ✓":""),11,WHITE,true);
                label.setMaxLines(2);label.setEllipsize(android.text.TextUtils.TruncateAt.END);label.setGravity(Gravity.CENTER);
                item.addView(label,lp(-1,32,0));
                item.setFocusable(true);
                item.setContentDescription(label.getText()+" · "+getString(PetAlbum.LABELS[tier]));
                item.setOnClickListener(v->{
                    if(!PetAlbum.accessible(this,catalogIndex)){collections();return;}
                    recordDesign(catalogIndex);
                    selection=shownTheme;
                    ThemeCatalog.save(this,selection);
                    BatteryWidgetProvider.applyToAll(this);
                    showEditor();
                });
            }
        }
        if(ads!=null)ads.hosts(bannerSlot);
        if(visibleCount<totalMatches){
            TextView more=action(getString(R.string.gallery_more,visibleCount,totalMatches),false,0);
            more.setOnClickListener(v->{galleryLimit+=16;renderGallery();});
            gallery.addView(more,lp(-1,52,12));
        }
    }
    private String normalizeSearch(String value){return java.text.Normalizer.normalize(value.trim().toLowerCase(java.util.Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+","");}
    private void refreshChoice(){
        int y=scroll.getScrollY();
        build();
        scroll.post(()->scroll.scrollTo(0,y));
    }
    private void drawCustomize(){
        LinearLayout section=col();
        section.setPadding(dp(13),dp(13),dp(13),dp(13));
        section.setBackground(gradient(new int[]{0xFF282377,0xFF423390},20,0xFF8863DE));
        root.addView(section,lp(-1,-2,8));
        selectionLabel=text(petName(),19,WHITE,true);
        selectionLabel.setContentDescription("selected_mascot_"+selection);
        section.addView(selectionLabel);
        TextView mode=text("✓  "+getString(R.string.mode_auto),14,0xff94ffda,true);
        mode.setContentDescription("automatic_battery_mode");
        section.addView(mode,lp(-1,-2,4));
        if(SeasonArt.selected(this)==0){
        section.addView(text(getString(R.string.palette_title),16,WHITE,true),lp(-1,-2,12));
        LinearLayout colors=row();
        section.addView(colors,lp(-1,50,6));
        for(int i=0;i<ThemeCatalog.PALETTES;i++){
            final int index=i;
            TextView swatch=text("",17,0xFF15213C,true);
            swatch.setGravity(Gravity.CENTER);
            swatch.setFocusable(true);
            swatch.setContentDescription(getString(paletteNames[i]));
            colors.addView(swatch,new LinearLayout.LayoutParams(0,-1,1));
            swatch.setOnClickListener(v->{
                getSharedPreferences("style",0).edit().putBoolean("mintSky",false).apply();
                requestedPreview="";selection=ThemeCatalog.withPalette(selection,index);
                ThemeCatalog.save(this,selection);
                colorSelection(colors);
                selectionLabel.setContentDescription("selected_mascot_"+selection);
                BatteryWidgetProvider.applyToAll(this);
                updatePreview();
            });
        }
        colorSelection(colors);
        }
    }
    private void colorSelection(LinearLayout colors){
        for(int i=0;i<colors.getChildCount();i++){
            TextView swatch=(TextView)colors.getChildAt(i);
            boolean selected=ThemeCatalog.palette(selection)==i;
            swatch.setSelected(selected);
            swatch.setText(selected?"✓":"");
            GradientDrawable tile=solid(ThemeCatalog.accent(ThemeCatalog.withPalette(selection,i)),13);
            if(selected)tile.setStroke(dp(3),WHITE);
            swatch.setBackground(new android.graphics.drawable.InsetDrawable(tile,dp(2),dp(5),dp(2),dp(5)));
        }
    }
    private void updatePreview(){
        if(heroArt==null)return;
        BatteryState actual=liveBattery!=null?liveBattery:BatteryState.read(this);
        int pct=previewValue==-1?actual.percent:previewValue==-2?85:previewValue;
        boolean charging=previewValue==-2||(previewValue==-1&&actual.charging);
        final int theme=ThemeCatalog.resolve(this,selection,pct,charging);
        final String key=theme+":"+pct+":"+charging+":"+previewValue;
        if(!key.equals(requestedPreview)){
            requestedPreview=key;
            if(previewValue==-1)heroArt.followPower();
            else heroArt.previewEffect(previewValue==-2?ChargeCue.selected(this):
                    previewValue==100&&getSharedPreferences("style",0).getBoolean("fullEffect",true)?ChargeCue.FULL:ChargeCue.OFF);
            heroArt.display(previewWorker,theme,pct,charging);
        }
        String label=previewValue==-1?getString(R.string.battery_real_label)
             :previewValue==-2?getString(R.string.charging_label)
             :getString(R.string.preview_level);
        if(!editing){
            String charge=pct<0?getString(R.string.unknown):pct+"%";
            heroStatus.setText(charge+" · "+getString(charging?R.string.charging:R.string.battery_real_label));
            heroArt.setContentDescription(petName()+" · "+getString(R.string.edit_selected));
            return;
        }
        moodSeek.setProgress(Math.max(0,pct));
        moodCaption.setText(pct<0?"":getString(MOOD_NAMES[DayPlan.mood(lastPeriod,pct,charging,previewValue==-2).ordinal()]));
        heroStatus.setText(label+"   •   "+(pct<0?"--%":pct+"%")+(previewValue==-1&&charging?" · "+getString(R.string.charging):""));
    }
    private int widgetCount(){
        return WidgetDesign.count(this);
    }
    private void pin(int size){
        AppWidgetManager am=AppWidgetManager.getInstance(this);
        ComponentName provider=WidgetDesign.provider(this,size);
        if(am.getAppWidgetIds(provider).length>0){
            BatteryWidgetProvider.applyToAll(this);
                Toast.makeText(this,am.getAppWidgetIds(provider).length>1?R.string.widget_duplicate_notice:R.string.text_apply_success,Toast.LENGTH_LONG).show();
            return;
        }
        android.content.SharedPreferences prefs=getSharedPreferences("widget_pin",0);
        String requestKey="requested_at_"+size;
        long now=System.currentTimeMillis(),previous=prefs.getLong(requestKey,0);
        if(previous>0&&now>=previous&&now-previous<PIN_COOLDOWN_MS){
            manualWidget(size,true);return;
        }
        if(am.isRequestPinAppWidgetSupported()){
            prefs.edit().putLong(requestKey,now).apply();
            try{
                externalScreen=true;
                if(am.requestPinAppWidget(provider,null,null)){
                    Toast.makeText(this,R.string.pin_requested,Toast.LENGTH_LONG).show();return;
                }
            }catch(RuntimeException ignored){}
            prefs.edit().remove(requestKey).apply();
        }
        manualWidget(size,false);
    }
    private void manualWidget(int size,boolean pending){
        String prefix=pending?getString(R.string.widget_pin_pending)+"\n\n":"";
        new AlertDialog.Builder(this).setTitle(R.string.widget_menu)
            .setMessage(prefix+getString(R.string.manual_pin)+"\n\nEmoji Battery · "+new String[]{"1×1","2×2","4×1"}[size])
            .setPositiveButton(android.R.string.ok,null).show();
    }

}
