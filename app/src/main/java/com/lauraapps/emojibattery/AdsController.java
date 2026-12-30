package com.lauraapps.emojibattery;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import com.google.android.gms.ads.*;
import com.google.android.gms.ads.appopen.AppOpenAd;
import com.google.android.gms.ads.interstitial.*;
import com.google.android.ump.*;
import com.google.android.gms.ads.rewarded.*;

/** Ads are restricted to visible Activity content; never used by widgets or dreams. */
final class AdsController {
    private final Activity activity;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final CategoryAdGate gate;
    private final Runnable refreshUi;
    private boolean foreground, destroyed, initialized, consentReady, showing;
    private boolean bannerLoading,bannerLoaded,interstitialLoading;
    private long bannerRetry,interstitialRetry,interstitialAt;
    private int bannerWidth;
    private AdView banner;
    private InterstitialAd interstitial;
    private FrameLayout bannerHost;
    private Runnable pendingNavigation;
    AdsController(Activity a,Runnable refreshUi,int count,long last){
        activity=a;this.refreshUi=refreshUi;gate=new CategoryAdGate(count,last>now()?0:last);
    }
    int count(){return gate.count();}
    long last(){return gate.last();}
    private boolean alive(){return !destroyed&&!activity.isFinishing()&&!activity.isDestroyed();}
    private boolean allowed(){return alive()&&consentReady&&UserMessagingPlatform.getConsentInformation(activity).canRequestAds();}
    private boolean usable(){return allowed()&&initialized&&foreground&&!showing;}
    private long now(){return SystemClock.elapsedRealtime();}
    private int dp(int v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    private final StringBuilder events=new StringBuilder();
    private final long start=SystemClock.elapsedRealtime();
    private void log(String s){
        if(!BuildConfig.DEBUG)return;
        android.util.Log.d("EmojiAds",s);
        if(events.length()>2200)events.delete(0,events.indexOf("\n")+1);
        events.append(now()-start).append(" ms · ").append(s).append('\n');
    }
    String diagnostics(){return events.toString();}
    // Accessed on main only. Never retain an Activity in the preloaded ad.
    private static AppOpenAd cachedOpening;
    private static long requestedAt;
    private static int consentGeneration;
    private boolean attempted, cold, retriedNetwork;
    private static boolean webStarted;
    private static boolean loadingOpening;
    private static java.lang.ref.WeakReference<AdsController> current=new java.lang.ref.WeakReference<>(null);
    private static boolean sdkReady, initializing;
    private static long sdkStart;
    private boolean offline(){
        try{
            android.net.ConnectivityManager cm=activity.getSystemService(android.net.ConnectivityManager.class);
            return cm!=null && cm.getActiveNetwork()==null;
        }catch(SecurityException unavailable){return false;}
    }
    private static void sdkFinished(boolean success){
        initializing=false;
        sdkReady=success;
        AdsController owner=current.get();
        if(owner==null||!owner.alive())return;
        if(!success){owner.log("SDK initialization failed");owner.skipOpening();return;}
        owner.initialized=true;
        owner.log("SDK ready latencyMs="+(owner.now()-sdkStart));
        owner.loadVisible();
    }
    private long leftAt;
    private boolean canReturn,consentPending;
    private static long openingRetryAt;
    void engaged(){
        warmAfterAction();
    }
    private void warmAfterAction(){
        if(cachedOpening!=null && !OpenPolicy.fresh(now(),requestedAt))cachedOpening=null;
        if(usable() && !consentForm && !consentPending && cachedOpening==null
                && !loadingOpening && now()>=openingRetryAt && (opening==null || !opening.waiting()))loadOpening();
    }
    void background(boolean userLeft){
        canReturn=userLeft && usableForReturn() && !consentForm;
        leftAt=now();
    }
    void cancelReturn(){
        canReturn=false;
        if(!cold && opening!=null && opening.waiting())skipOpening();
    }
    private boolean usableForReturn(){
        return allowed() && initialized && !showing && (opening==null || !opening.waiting());
    }
    void returning(){
        boolean eligible=canReturn;
        canReturn=false;
        if(!OpenPolicy.returning(now(),leftAt,last(),eligible) || !usableForReturn()
                || consentPending || consentForm || offline())return;
        // Only use an already available ad at the foreground transition.
        if(cachedOpening==null || !OpenPolicy.fresh(now(),requestedAt)){
            cachedOpening=null;
            if(now()>=openingRetryAt)loadOpening();
            return;
        }
        log("warm foreground");
        cold=false;
        opening=new OpeningWindow(now(),now()+500);
        attempted=false;
        scheduleTimeout();
    }
    private static void invalidateOpening(){
        consentGeneration++;
        cachedOpening=null;
    }
    private boolean consentForm;
    Runnable finishCharge;
    private boolean full;
    void chargeComplete(){
        full=true;finishCharge=null;
        log("startup charge 100");
        tryShowOpening();
    }
    void windowReady(){tryShowOpening();}
    private void tryShowOpening(){
        if(opening==null || !opening.waiting() || !attempted || cachedOpening==null
                || consentPending || consentForm || !foreground || showing || !allowed() || !activity.hasWindowFocus())return;
        if(cold&&!full&&finishCharge!=null){finishCharge.run();return;}
        if(!OpenPolicy.fresh(now(),requestedAt)){cachedOpening=null;skipOpening();return;}
        if(!opening.show(now(),true)){skipOpening();return;}
        AppOpenAd ad=cachedOpening;
        cachedOpening=null;
        handler.removeCallbacks(timeout);
        showing=true;
        ad.setFullScreenContentCallback(new FullScreenContentCallback(){
            @Override public void onAdShowedFullScreenContent(){
                gate.fullscreen(now());
                if(alive())saveGate();
                log("app open shown");
            }
            @Override public void onAdImpression(){log("app open impression");}
            @Override public void onAdDismissedFullScreenContent(){
                log("app open dismissed");
                finishOpening();
                warmAfterAction();
            }
            @Override public void onAdFailedToShowFullScreenContent(AdError error){
                log("app open show failed "+error.getCode()+" "+error.getMessage());
                finishOpening();
            }
        });
        try{log("app open presenting elapsedMs="+(now()-opening.start()));ad.show(activity);}catch(RuntimeException ex){log("app open show exception");finishOpening();}
    }
    private OpeningWindow opening;
    private final Runnable timeout=()->{log("app open timeout");skipOpening();};
    void saveOpening(android.os.Bundle out){
        if(cold && opening!=null && opening.waiting()){
            out.putLong("openingStart",opening.start());
            out.putLong("openingDeadline",opening.deadline());
        }
    }
    private void scheduleTimeout(){
        handler.removeCallbacks(timeout);
        handler.postDelayed(timeout,opening.remaining(now()));
    }
    private android.net.ConnectivityManager connectivity;
    private final android.net.ConnectivityManager.NetworkCallback network =
            new android.net.ConnectivityManager.NetworkCallback(){
        @Override public void onCapabilitiesChanged(android.net.Network n,android.net.NetworkCapabilities caps){
            if(!caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED))return;
            handler.post(()->{if(alive() && foreground && !offline() && !consentPending){
                if(!allowed())updateConsent();
                else loadVisible();
            }});
        }
    };
    void begin(boolean launch,android.os.Bundle saved){
        current=new java.lang.ref.WeakReference<>(this);
        cold=launch;
        if(launch){
            opening=saved==null?new OpeningWindow(now()):
                    new OpeningWindow(saved.getLong("openingStart"),saved.getLong("openingDeadline"));
            scheduleTimeout();
            log("opening window started");
        }
        if(BuildConfig.DEBUG && activity.getIntent().getBooleanExtra("qa_skip_ads",false)){
            handler.postDelayed(this::skipOpening,3100);return;
        }
        if(launch && cachedOpening==null && !loadingOpening && now()<openingRetryAt){
            log("app open backoff");
            skipOpening();
        }
        // Resolve the local WebView provider while UMP checks consent. No ad or URL is loaded.
        if(launch && opening.waiting() && !webStarted && !sdkReady){
            webStarted=true;
            android.content.Context app=activity.getApplicationContext();
            new Thread(()->{
                try{android.webkit.WebSettings.getDefaultUserAgent(app);}
                catch(RuntimeException ignored){/* SDK can fall back to its own initialization. */}
            },"EmojiWebInit").start();
        }
        try{
            connectivity=activity.getSystemService(android.net.ConnectivityManager.class);
            if(connectivity!=null)connectivity.registerDefaultNetworkCallback(network);
        }catch(RuntimeException unavailable){connectivity=null;}
        if(launch && opening.waiting() && offline() && connectivity!=null){
            // The first active network can arrive just after onCreate. The original deadline still applies.
            log("waiting for startup network");
            handler.postDelayed(()->{
                if(!alive() || !cold || !opening.waiting() || consentPending || consentReady)return;
                if(offline())skipOpening();
                else if(foreground)updateConsent();
            },2000);
        }else updateConsent();
    }
    private void updateConsent(){
        if(consentPending||consentForm||!alive())return;
        consentPending=true;
        final long consentStart=now();
        ConsentInformation info=UserMessagingPlatform.getConsentInformation(activity);
        info.requestConsentInfoUpdate(activity,new ConsentRequestParameters.Builder().build(),
          ()->{
              if(!alive())return;
              log("consent updated latencyMs="+(now()-consentStart));
              if(info.canRequestAds())consentComplete();
              consentForm=true;
              UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,e->{
                  consentPending=false;
                  consentForm=false;
                  if(e!=null)log("consent form error "+e.getErrorCode());
                  consentComplete();
              });
          },
          e->{consentPending=false;log("consent update failed "+e.getErrorCode()+" "+e.getMessage());consentComplete();});
        // UMP may already permit requests using consent from a previous session.
        if(info.canRequestAds())consentComplete();
    }
    private void skipOpening(){
        if(opening!=null && opening.waiting() && !showing)finishOpening();
    }
    private void finishOpening(){
        if(opening==null||!opening.close())return;
        handler.removeCallbacks(timeout);
        showing=false;
        if(!alive())return;
        log("opening window closed");
        refreshUi.run();
        loadVisible();
    }
    private void requestOpening(){
        if(attempted || opening==null)return;
        attempted=true;
        boolean cached=cachedOpening!=null && OpenPolicy.fresh(now(),requestedAt);
        if(!opening.request(now(),!cached)){skipOpening();return;}
        if(cold)scheduleTimeout();
        if(cached){
            log("app open cache hit");
            tryShowOpening();
            return;
        }
        cachedOpening=null;
        loadOpening();
    }
    private void loadOpening(){
        if(loadingOpening || cachedOpening!=null)return;
        if(!allowed())return;
        if(offline() || now()<openingRetryAt){skipOpening();return;}
        loadingOpening=true;
        final int generation=consentGeneration;
        final long sent=now();
        if(opening!=null && opening.waiting())log("app open request elapsedMs="+(sent-opening.start()));
        else log("app open preload");
        try{
            AppOpenAd.load(activity,BuildConfig.OPEN_ID,new AdRequest.Builder().build(),
                new AppOpenAd.AppOpenAdLoadCallback(){
                    @Override public void onAdFailedToLoad(LoadAdError error){
                        loadingOpening=false;
                        AdsController target=current.get();
                        if(generation!=consentGeneration || target==null || !target.alive())return;
                        target.log("app open unavailable "+error.getCode()+" "+error.getMessage());
                        if((error.getCode()==AdRequest.ERROR_CODE_NETWORK_ERROR || error.getCode()==AdRequest.ERROR_CODE_INTERNAL_ERROR) && target.cold
                                && !target.retriedNetwork && target.foreground && target.opening!=null
                                && target.opening.waiting() && target.opening.remaining(target.now())>3000){
                            target.retriedNetwork=true;
                            target.handler.postDelayed(()->{
                                if(target.opening.waiting() && target.foreground && target.allowed()
                                        && !target.consentForm && cachedOpening==null)target.loadOpening();
                            },1000);
                            return;
                        }
                        openingRetryAt=target.now()+60000;
                        if(target.attempted)target.skipOpening();
                    }
                    @Override public void onAdLoaded(AppOpenAd ad){
                        loadingOpening=false;
                        if(generation!=consentGeneration || !UserMessagingPlatform.getConsentInformation(activity.getApplicationContext()).canRequestAds() || !OpenPolicy.fresh(now(),sent))return;
                        if(cachedOpening!=null && requestedAt>sent)return;
                        openingRetryAt=0;
                        cachedOpening=ad;
                        requestedAt=sent;
                        AdsController target=current.get();
                        if(target==null || !target.alive() || target.opening==null || !target.opening.waiting()){
                            log("app open cached for next launch");return;
                        }
                        target.log("app open loaded latencyMs="+(target.now()-sent));
                        target.loadVisible();
                        target.tryShowOpening();
                    }
                });
        }catch(RuntimeException ex){
            loadingOpening=false;
            openingRetryAt=now()+60000L;
            log("app open load exception");
            skipOpening();
        }
    }
    private void saveGate(){
        activity.getSharedPreferences("ads",0).edit().putInt("visits",gate.count()).putLong("lastFullscreen",gate.last()).apply();
    }
    private void consentComplete(){
        if(!alive())return;
        consentReady=true;
        if(!allowed()){invalidateOpening();log("ads unavailable: consent cannot request ads");clearAds();skipOpening();return;}
        if(sdkReady)initialized=true;
        if(cachedOpening!=null && !consentForm && foreground)loadVisible();
        if(!initialized&&!initializing){
            log("consent ok, SDK starting");
            initializing=true;
            sdkStart=now();
            android.content.Context app=activity.getApplicationContext();
            new Thread(()->{
                try{MobileAds.initialize(app,status->handler.post(()->sdkFinished(true)));}
                catch(RuntimeException failure){handler.post(()->sdkFinished(false));}
            },"EmojiAdsInit").start();
        }else loadVisible();
    }
    void privacy(){
        if(!alive())return;
        UserMessagingPlatform.showPrivacyOptionsForm(activity,error->{
            if(!alive())return;
            invalidateOpening();clearAds();consentComplete();
            if(error!=null)Toast.makeText(activity,R.string.ads_privacy_unavailable,Toast.LENGTH_SHORT).show();
        });
    }
    void resume(){foreground=true;if(banner!=null)banner.resume();
        if(connectivity!=null && !consentPending && !consentForm && !allowed() && !offline())updateConsent();
        else loadVisible();}
    void pause(){foreground=false;cancelReturn();if(banner!=null)banner.pause();}
    void destroy(){destroyed=true;startupSurface=null;
        if(connectivity!=null)connectivity.unregisterNetworkCallback(network);
        finishCharge=null;if(opening!=null)opening.close();handler.removeCallbacksAndMessages(null);pendingNavigation=null;clearAds();}
    private void detach(View v){if(v!=null&&v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);}
    private void clearAds(){
        if(banner!=null){detach(banner);banner.destroy();banner=null;}
        interstitial=null;bannerLoaded=false;bannerLoading=false;
        if(bannerHost!=null){bannerHost.removeAllViews();bannerHost.setVisibility(View.GONE);}
    }
    // Use the cover only to measure available width. Never attach an ad to it.
    private View startupSurface;
    private boolean bannerRetried;
    void prepareBanner(View surface){
        startupSurface=surface;
        surface.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(startupSurface==v && r>l && r-l!=or-ol)loadVisible();
        });
    }
    void hosts(FrameLayout b){
        if(b!=null)startupSurface=null;
        if(bannerHost!=b&&banner!=null)detach(banner);
        if(bannerHost!=b && b!=null && b.getParent() instanceof View){
            View parent=(View)b.getParent();
            parent.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,or,ob)->{
                if(bannerHost==b && r-l!=or-ol)loadVisible();
            });
        }
        bannerHost=b;loadVisible();
    }
    private void loadVisible(){
        if(!foreground || showing || consentForm || !allowed())return;
        if(!initialized && cachedOpening==null)return;
        if(opening!=null && opening.waiting()){
            requestOpening();
            if(cold && opening.waiting() && initialized && !consentPending)loadBanner();
            tryShowOpening();
            return;
        }
        if(!initialized || consentPending || offline())return;
        loadBanner();
        // A callback after the cover closed may populate the cache, never reopen the UI.
        warmAfterAction();
        loadInterstitial();
    }
    private void loadBanner(){
        View host=bannerHost!=null?bannerHost:startupSurface;
        if(host==null)return;
        host.post(()->{
            if((host!=bannerHost && host!=startupSurface)||!usable()||consentForm||consentPending||offline()||!host.isAttachedToWindow())return;
            int px=host.getWidth();
            if(host==startupSurface){
                if(android.os.Build.VERSION.SDK_INT>=35 && host.getRootWindowInsets()!=null){
                    android.graphics.Insets bars=host.getRootWindowInsets().getInsets(
                            android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                    px-=bars.left+bars.right;
                }
            }else if(host.getParent() instanceof View){
                View parent=(View)host.getParent();
                px=parent.getWidth()-parent.getPaddingLeft()-parent.getPaddingRight();
            }
            if(px<=0)return;
            int width=(int)(px/activity.getResources().getDisplayMetrics().density);
            if(width<=0)return;
            if(banner!=null&&bannerWidth!=width){detach(banner);banner.destroy();banner=null;bannerLoaded=false;bannerLoading=false;}
            if(banner==null){
                bannerWidth=width;banner=new AdView(activity);
                final AdView candidate=banner;
                candidate.setAdUnitId(BuildConfig.BANNER_ID);
                candidate.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity,width));
                candidate.setAdListener(new AdListener(){
                    @Override public void onAdLoaded(){if(candidate!=banner||!alive())return;bannerLoading=false;bannerRetry=0;bannerRetried=false;bannerLoaded=true;attachBanner();log("banner loaded");}
                    @Override public void onAdImpression(){log("banner impression");}
                    @Override public void onAdFailedToLoad(LoadAdError error){
                        if(candidate!=banner||!alive())return;bannerLoading=false;
                        boolean retrySoon=!bannerRetried && !bannerLoaded && error.getCode()==AdRequest.ERROR_CODE_NETWORK_ERROR;
                        long delay=retrySoon?5000L:60000L;
                        bannerRetried=true;
                        bannerRetry=now()+delay;
                        if(!bannerLoaded){if(bannerHost!=null)bannerHost.setVisibility(View.GONE);handler.postDelayed(()->{if(candidate==banner && !bannerLoaded)loadVisible();},delay);}
                        log("banner load failed "+error.getCode()+" "+error.getMessage());
                    }
                });
            }
            if(bannerLoaded){attachBanner();return;}
            if(bannerLoading||now()<bannerRetry)return;
            bannerLoading=true;log(host==startupSurface?"banner preload":"banner request");banner.loadAd(new AdRequest.Builder().build());
        });
    }
    private void attachBanner(){
        if(!usable()||consentPending||consentForm||bannerHost==null||banner==null||!bannerLoaded||(opening!=null&&opening.waiting()))return;
        if(banner.getParent()!=bannerHost){detach(banner);bannerHost.removeAllViews();FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,-2,android.view.Gravity.CENTER);bannerHost.addView(banner,p);}
        bannerHost.setVisibility(View.VISIBLE);
    }
    private int rewardRequest;
    private boolean rewardLoading;
    void cancelPack(){rewardRequest++;rewardLoading=false;}
    void unlock(int pack,Runnable refresh){
        if(pack<0||pack>=PremiumPacks.COUNT||PremiumPacks.owned(activity,pack))return;
        rewarded(pack,-1,refresh);
    }
    void halo(int day,Runnable refresh){
        DailyRewards state=DailyRewards.read(activity);
        if(state.has(day)&&!state.halo(day))rewarded(-1,day,refresh);
    }
    private void rewarded(int pack,int day,Runnable refresh){
        if(!usable()||rewardLoading||consentForm||consentPending||!usableForReturn()){
            Toast.makeText(activity,R.string.premium_retry,Toast.LENGTH_SHORT).show();return;
        }
        int ticket=++rewardRequest;
        rewardLoading=true;
        ContextHolder holder=new ContextHolder(activity.getApplicationContext(),pack);
        Toast.makeText(activity,R.string.premium_loading,Toast.LENGTH_SHORT).show();
        Runnable fail=()->{
            if(ticket!=rewardRequest||!alive()||!rewardLoading)return;
            cancelPack();
            Toast.makeText(activity,R.string.premium_retry,Toast.LENGTH_SHORT).show();
            refresh.run();
        };
        handler.postDelayed(fail,15000);
        try{
            RewardedAd.load(activity,BuildConfig.REWARD_ID,new AdRequest.Builder().build(),new RewardedAdLoadCallback(){
                @Override public void onAdFailedToLoad(LoadAdError error){fail.run();}
                @Override public void onAdLoaded(RewardedAd ad){
                    if(!alive()||ticket!=rewardRequest||!rewardLoading)return;
                    if(!usable()||!usableForReturn()||consentForm||consentPending){fail.run();return;}
                    rewardLoading=false;handler.removeCallbacks(fail);
                    showing=true;canReturn=false;
                    ad.setFullScreenContentCallback(new FullScreenContentCallback(){
                        @Override public void onAdShowedFullScreenContent(){gate.fullscreen(now());saveGate();log(day>=0?"halo ad shown":"pack ad shown");}
                        @Override public void onAdFailedToShowFullScreenContent(AdError error){
                            showing=false;
                            if(alive()){Toast.makeText(activity,R.string.premium_retry,Toast.LENGTH_SHORT).show();refresh.run();}
                        }
                        @Override public void onAdDismissedFullScreenContent(){
                            showing=false;
                            if(!alive())return;
                            refresh.run();
                            handler.postDelayed(()->{
                                if(alive()&&!holder.earned)Toast.makeText(activity,R.string.premium_cancel,Toast.LENGTH_SHORT).show();
                            },1200);
                            loadVisible();
                        }
                    });
                    try{ad.show(activity,reward->{
                        if(holder.earned)return;
                        holder.earned=true;
                        if(day>=0)DailyRewards.grantHalo(holder.app,day);
                        else PremiumPacks.grant(holder.app,holder.pack);
                        log(day>=0?"halo reward earned":"pack reward earned");
                        if(alive()){
                            refresh.run();
                            Toast.makeText(activity,day>=0?R.string.daily_earned:R.string.premium_yes,Toast.LENGTH_SHORT).show();
                        }
                    });}catch(RuntimeException error){
                        showing=false;
                        if(alive()){Toast.makeText(activity,R.string.premium_retry,Toast.LENGTH_SHORT).show();refresh.run();}
                    }
                }
            });
        }catch(RuntimeException ex){fail.run();}
    }
    private static final class ContextHolder {
        final android.content.Context app;
        final int pack;
        boolean earned;
        ContextHolder(android.content.Context app,int pack){this.app=app;this.pack=pack;}
    }
    void category(Runnable navigate){
        if(showing)return;
        engaged();
        gate.visit();saveGate();log("transition count="+gate.count());
        if(interstitial!=null&&now()-interstitialAt>=3600000)interstitial=null;
        if(usable()&&!consentForm&&!consentPending&&!rewardLoading&&gate.eligible(now())&&interstitial!=null){
            InterstitialAd ad=interstitial;interstitial=null;showing=true;pendingNavigation=navigate;
            ad.setFullScreenContentCallback(new FullScreenContentCallback(){
                @Override public void onAdShowedFullScreenContent(){gate.shown(now());saveGate();log("interstitial shown");}
                @Override public void onAdImpression(){log("interstitial impression");}
                @Override public void onAdDismissedFullScreenContent(){finishInterstitial();}
                @Override public void onAdFailedToShowFullScreenContent(AdError e){log("interstitial show failed "+e.getCode());finishInterstitial();}
            });
            try{ad.show(activity);}catch(RuntimeException ex){finishInterstitial();}
        }else{navigate.run();loadInterstitial();}
    }
    private void finishInterstitial(){
        showing=false;Runnable next=pendingNavigation;pendingNavigation=null;
        if(alive()&&next!=null)next.run();
        if(alive())loadVisible();
    }
    private final Runnable refreshInterstitial=this::loadInterstitial;
    private void loadInterstitial(){
        if(interstitial!=null && now()-interstitialAt>=3600000L)interstitial=null;
        if(consentForm||consentPending||offline()||(opening!=null&&opening.waiting()))return;
        if(!usable()||interstitial!=null||interstitialLoading||now()<interstitialRetry)return;
        handler.removeCallbacks(refreshInterstitial);interstitialLoading=true;log("interstitial request");
        final int epoch=consentGeneration;
        InterstitialAd.load(activity,BuildConfig.INTERSTITIAL_ID,new AdRequest.Builder().build(),new InterstitialAdLoadCallback(){
            @Override public void onAdLoaded(InterstitialAd ad){interstitialLoading=false;if(epoch!=consentGeneration||!allowed())return;interstitial=ad;interstitialAt=now();handler.postDelayed(refreshInterstitial,3600000L);log("interstitial loaded");}
            @Override public void onAdFailedToLoad(LoadAdError error){interstitialLoading=false;if(!alive()||epoch!=consentGeneration)return;interstitialRetry=now()+60000;log("interstitial load failed "+error.getCode());if(error.getCode()!=AdRequest.ERROR_CODE_INVALID_REQUEST)handler.postDelayed(refreshInterstitial,60000);}
        });
    }
}
