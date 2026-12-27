package com.lauraapps.emojibattery;

import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

public final class WidgetActivity extends androidx.activity.ComponentActivity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final WidgetDesign[] formats=new WidgetDesign[3];
    private int size;
    private volatile int request;
    private boolean es,live;
    private LinearLayout tabs,settings;
    private FrameLayout preview;
    private TextView add;
    private final BroadcastReceiver changes=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent i){
            if(Intent.ACTION_WALLPAPER_CHANGED.equals(i.getAction()))update();
            else show();
        }
    };
    @Override protected void attachBaseContext(Context b){super.attachBaseContext(AppLanguage.wrap(b));}
    private String tr(String en,String spanish){return es?spanish:en;}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int a,int b,int radius){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});
        g.setCornerRadius(dp(radius));return g;
    }
    private LinearLayout box(boolean row){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);return l;
    }
    private TextView label(String title,int size,boolean bold){
        TextView t=new TextView(this);t.setText(title);t.setTextSize(size);
        t.setTextColor(bold?0xffffffff:0xffd2d4fa);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(8),dp(5),dp(8),dp(5));return t;
    }
    private TextView button(LinearLayout parent,String name,boolean active,Runnable click){
        TextView b=label(name,14,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(48));b.setSelected(active);
        b.setPadding(dp(4),dp(4),dp(4),dp(4));
        b.setBackground(active?shape(0xff146db8,0xff7343d9,16):shape(0xff323567,0xff302862,16));
        b.setOnClickListener(v->{click.run();});
        boolean row=parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(row?0:-1,-2,row?1:0);
        lp.setMargins(dp(2),dp(3),dp(2),dp(3));parent.addView(b,lp);return b;
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        es="es".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());

        size=Math.max(0,Math.min(2,getSharedPreferences("widget_layout",0).getInt("last",1)));
        if(state!=null)size=state.getInt("format");
        for(int i=0;i<3;i++){
            WidgetDesign f=formats[i]=WidgetDesign.read(this,i);
            if(state!=null){
                f.clock=state.getBoolean("clock"+i);f.date=state.getBoolean("date"+i);
                f.transparency=state.getInt("clear"+i);
            }
        }
        LinearLayout root=box(false);
        root.setBackground(shape(0xff111737,0xff281c55,0));root.setPadding(dp(10),dp(6),dp(10),dp(6));
        if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{
            android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left+dp(10),i.top+dp(6),i.right+dp(10),i.bottom+dp(8));return in;
        });
        else{getWindow().setStatusBarColor(0xff111737);getWindow().setNavigationBarColor(0xff281c55);}
        LinearLayout bar=box(true);root.addView(bar,-1,-2);
        button(bar,tr("Cancel","Cancelar"),false,this::finish);
        TextView title=label(getString(R.string.widget_menu),16,true);title.setGravity(Gravity.CENTER);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1.65f));

        button(bar,tr("Save","Guardar"),false,()->finishDesign(false));
        tabs=box(true);root.addView(tabs,-1,-2);
        ScrollView scroll=new ScrollView(this);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=box(false);scroll.addView(body,-1,-2);
        TextView steps=label(tr("Choose a size and preview it here.",
                "Elige un tamaño y revisa cómo se verá."),14,true);
        steps.setGravity(Gravity.CENTER);body.addView(steps,-1,-2);
        preview=new FrameLayout(this);
        preview.setBackground(shape(0xff6247aa,0xff177e97,24));
        body.addView(preview,-1,dp(188));
        settings=box(false);body.addView(settings,-1,-2);
        body.addView(label(getString(R.string.widget_no_motion),14,false),-1,-2);
        body.addView(label(getString(R.string.widget_size_tip),13,false),-1,-2);
        add=button(root,"",true,()->finishDesign(true));
        setContentView(root);update();
    }
    @Override protected void onStart(){
        super.onStart();update();
        IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(Intent.ACTION_WALLPAPER_CHANGED);
        androidx.core.content.ContextCompat.registerReceiver(this,changes,f,androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
    }
    @Override protected void onStop(){unregisterReceiver(changes);super.onStop();}
    private void finishDesign(boolean pin){
        formats[size].save(this);
        if(!pin)Toast.makeText(this,tr("Widget design saved","Diseño del widget guardado"),Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK,new Intent().putExtra("format",size).putExtra("pin",pin));finish();
    }
    private void update(){
        live=BatteryWidgetProvider.ownWallpaper(this);
        tabs.removeAllViews();settings.removeAllViews();
        String[] names={"1×1","2×2","4×1"};
        for(int n=0;n<3;n++){
            final int k=n;
            button(tabs,(size==k?"✓  ":"")+names[k]+"\n"+(k==0?"Mini":k==1?tr("Square","Cuadrado"):tr("Wide","Ancho")),size==k,()->{size=k;update();});
        }
        WidgetDesign f=formats[size];
        boolean placed=WidgetDesign.ids(this,size).length>0;
        settings.addView(label(placed?tr("Update this size on Home without adding another widget.","Actualiza este tamaño en tu pantalla de inicio sin duplicarlo."):
            tr("Tap Add, then confirm placement on your home screen.","Pulsa Añadir y confirma dónde colocarlo en tu pantalla de inicio."),14,true),-1,-2);
        if(live)settings.addView(label(getString(R.string.widget_hidden_help),14,true),-1,-2);
        TextView value=label("",16,true);
        String prefix=getString(R.string.widget_clear)+"   ";
        value.setText(prefix+f.transparency+"%");
        settings.addView(value,-1,-2);
        SeekBar opacity=new SeekBar(this);opacity.setMax(100);opacity.setProgress(f.transparency);
        opacity.setContentDescription(getString(R.string.widget_clear));
        opacity.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff68dfff));
        opacity.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffd673));
        settings.addView(opacity,-1,dp(48));
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int amount,boolean user){
                if(!user)return;
                f.transparency=amount;value.setText(prefix+amount+"%");
                ImageView layer=preview.findViewById(R.id.widget_bg);
                if(layer!=null)layer.setImageAlpha(f.opacity());
            }
        });
        if(size!=WidgetDesign.MINI){
            LinearLayout switches=box(true);settings.addView(switches,-1,-2);
            TextView clock=button(switches,(f.showClock(live)?"✓  ":"○  ")+getString(R.string.widget_clock),f.showClock(live),()->{f.clock=!f.clock;update();});
            clock.setEnabled(!live);
            button(switches,(f.date?"✓  ":"○  ")+getString(R.string.widget_date),f.date,()->{f.date=!f.date;update();});
        }else if(!live)settings.addView(label(getString(R.string.widget_compact),14,false),-1,-2);
        TextView help=button(settings,getString(R.string.widget_help),false,()->
            new android.app.AlertDialog.Builder(this).setTitle("Emoji Battery · "+names[size])
                .setMessage(R.string.manual_pin).setPositiveButton(android.R.string.ok,null).show());
        help.setTextColor(0xffa9f5ff);
        add.setText(getString(placed?R.string.widget_update_existing:R.string.button_add)+"  ·  "+names[size]);
        show();
    }
    private void show(){
        int ticket=++request;
        WidgetDesign chosen=formats[size],sample=new WidgetDesign(size);
        sample.clock=chosen.clock;sample.date=chosen.date;
        boolean wallpaper=live;
        worker.execute(()->{
            if(ticket!=request)return;
            RemoteViews views=sample.render(getApplicationContext(),wallpaper);
            RemoteViews check=BuildConfig.DEBUG?sample.render(getApplicationContext(),true):null;
            runOnUiThread(()->{
                if(ticket!=request||isDestroyed()||isFinishing())return;
                if(BuildConfig.DEBUG&&check!=null){
                    View companion=check.apply(this,preview);
                    if(companion.findViewById(R.id.widget_image).getVisibility()!=View.GONE
                            ||companion.findViewById(R.id.widget_clock).getVisibility()!=View.VISIBLE)
                        throw new AssertionError("Duplicate pet in live mode");
                    android.util.Log.i("WidgetCheck","companion "+sample.size);
                }
                preview.removeAllViews();
                View view=views.apply(this,preview);
                view.setOnClickListener(null);view.setClickable(false);
                ImageView layer=view.findViewById(R.id.widget_bg);layer.setImageAlpha(chosen.opacity());
                int w=size==0?94:size==1?176:Math.min(316,getResources().getConfiguration().screenWidthDp-50);
                preview.addView(view,new FrameLayout.LayoutParams(dp(w),dp(size==2?84:w),Gravity.CENTER));
            });
        });
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("format",size);
        for(int i=0;i<3;i++){
            out.putInt("clear"+i,formats[i].transparency);
            out.putBoolean("clock"+i,formats[i].clock);out.putBoolean("date"+i,formats[i].date);
        }
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}