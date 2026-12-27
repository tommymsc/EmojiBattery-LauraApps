package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
import static com.lauraapps.emojibattery.StudioDesign.*;

public final class DayActivity extends androidx.activity.ComponentActivity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private DayPlan plan;
    private LinearLayout modes,rows;
    private TextView caption,details;
    private LaunchView preview;
    private int index,request,theme;
    private boolean es;
    private BatteryState battery;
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
        TextView b=label(name,14,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(46));b.setSelected(active);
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
        plan=DayPlan.read(this);index=plan.at(DayPlan.now());
        if(state!=null){
            index=state.getInt("slot");plan.enabled=state.getBoolean("enabled");plan.eco=state.getBoolean("eco");
            System.arraycopy(state.getIntArray("times"),0,plan.starts,0,4);
            System.arraycopy(state.getIntArray("backgrounds"),0,plan.backgrounds,0,4);
        }
        battery=BatteryState.read(this);
        theme=ThemeCatalog.resolve(this,getIntent().getIntExtra("theme",0),battery.percent,battery.charging);
        LinearLayout root=box(false);
        root.setBackground(shape(0xff111737,0xff281c55,0));root.setPadding(dp(10),dp(6),dp(10),dp(6));
        if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{
            android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left+dp(10),i.top+dp(6),i.right+dp(10),i.bottom+dp(8));return in;
        });
        else{getWindow().setStatusBarColor(0xff111737);getWindow().setNavigationBarColor(0xff281c55);}
        LinearLayout bar=box(true);root.addView(bar,-1,-2);
        button(bar,tr("Cancel","Cancelar"),false,this::finish);
        TextView title=label(getString(R.string.day_title),16,true);title.setGravity(Gravity.CENTER);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1.65f));
        button(bar,tr("Save","Guardar"),true,()->{
            plan.save(this);setResult(RESULT_OK);finish();
        });
        modes=box(true);root.addView(modes,-1,-2);
        ScrollView scroll=new ScrollView(this);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=box(false);scroll.addView(body,-1,-2);
        LinearLayout stage=box(true);stage.setBackground(shape(0xff393977,0xff381956,20));
        stage.setPadding(dp(10),dp(10),dp(10),dp(10));body.addView(stage,-1,-2);
        preview=new LaunchView(this,false);
        preview.setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View v,android.graphics.Outline outline){outline.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(14));}
        });
        preview.setClipToOutline(true);stage.addView(preview,dp(90),dp(180));
        LinearLayout info=box(false);stage.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        caption=label("",18,true);details=label("",14,false);
        info.addView(caption,-1,-2);info.addView(details,-1,-2);
        rows=box(false);body.addView(rows,-1,-2);
        body.addView(label(tr("Live wallpaper follows local time. Widgets and static lock screens refresh when Android allows. At 15% or below, the schedule always shows the battery level.",
            "El fondo en vivo sigue la hora local. Android decide cuándo actualizar los widgets y el bloqueo estático. Con el horario activo, al 15 % o menos siempre verás el nivel de batería."),13,false),-1,-2);
        setContentView(root);update();
    }
    private String time(int i){
        int m=plan.starts[i];return String.format(java.util.Locale.ROOT,"%02d:%02d",m/60,m%60);
    }
    private void update(){
        modes.removeAllViews();rows.removeAllViews();
        button(modes,"Manual",!plan.enabled,()->{plan.enabled=false;update();});
        button(modes,tr("By time","Por horario"),plan.enabled,()->{plan.enabled=true;index=plan.at(DayPlan.now());update();});
        StudioDesign design=StudioDesign.read(this);
        if(plan.enabled){
            design.slot=index;design.eco=plan.eco;
            design.v[SCENE]=SeasonArt.available(this,plan.backgrounds[index]);
            String[] moods=es?new String[]{"Saludo","Actividad","Descanso","Sueño"}:new String[]{"Greeting","Active","Rest","Sleep"};
            caption.setText(getString(DayPlan.title(index))+" · "+moods[index]);
            details.setText(time(index)+" – "+time((index+1)%4)+"\n"+getString(SeasonArt.label(design.v[SCENE]))+"\n\n"+
                (DayPlan.low(battery.percent)?tr("Low battery takes priority","Prioridad de batería baja"):
                tr("Preview. The next period sets the end time.","Vista previa. Termina al empezar la siguiente franja.")));
            rows.addView(label(tr("Now · ","Ahora · ")+getString(DayPlan.title(plan.at(DayPlan.now())))+
                tr("   ·   Tap a time or background to change it, then save.","   ·   Toca la hora o el fondo para cambiarlo y guarda."),14,true),-1,-2);
            LinearLayout headers=box(true);rows.addView(headers,-1,-2);
            for(String h:new String[]{tr("Period","Franja"),tr("Starts at","Inicio"),tr("Background","Fondo")}){
                TextView t=label(h,14,true);t.setGravity(Gravity.CENTER);
                headers.addView(t,new LinearLayout.LayoutParams(0,-2,1));
            }
            for(int k=0;k<4;k++){
                final int i=k;
                LinearLayout row=box(true);rows.addView(row,-1,-2);
                button(row,getString(DayPlan.title(i)),i==index,()->{index=i;update();});
                button(row,time(i),false,()->editTime(i));
                button(row,getString(SeasonArt.label(SeasonArt.available(this,plan.backgrounds[i]))),false,()->pick(i));
            }
            button(rows,(plan.eco?"✓  ":"○  ")+tr("Save power · still scenes","Ahorro de energía · fondos estáticos"),plan.eco,
                    ()->{plan.eco=!plan.eco;update();});
            rows.addView(label(tr("Use 24-hour local time. Each period ends when the next starts. Power saving pauses movement.",
                    "Usa horas de 24 h. Cada franja termina cuando empieza la siguiente. El ahorro pausa el movimiento."),13,false),-1,-2);
        }else{
            rows.addView(label(tr("With By time, the background and mood change automatically. Tap By time above and save to use these periods.",
                    "Con Por horario, el fondo y el ánimo cambian solos. Toca Por horario arriba y guarda para usar estas franjas."),15,true),-1,-2);
            for(int k=0;k<4;k++){
                final int slot=k;
                button(rows,getString(DayPlan.title(k))+"   "+time(k)+" – "+time((k+1)%4)+"   ·   "+
                        getString(SeasonArt.label(SeasonArt.available(this,plan.backgrounds[k]))),false,()->{
                    plan.enabled=true;index=slot;update();
                });
            }
            caption.setText(getString(SeasonArt.label(design.v[SCENE])));
            details.setText(tr("Your chosen background stays on all day. Switch to By time to schedule four scenes.",
                "Tu fondo se mantiene todo el día. Elige Por horario para configurar cuatro escenas."));
        }
        int ticket=++request;
        worker.execute(()->{
            Bitmap art=BatteryArt.portrait(getApplicationContext(),theme);
            Bitmap bg=SeasonArt.load(getApplicationContext(),design.v[SCENE]);
            runOnUiThread(()->{
                if(ticket==request&&!isFinishing()&&!isDestroyed())preview.draft(design,art,bg,theme,battery);
            });
        });
    }
    private void editTime(int i){
        new android.app.TimePickerDialog(this,(view,h,m)->{
            int old=plan.starts[i];plan.starts[i]=h*60+m;
            if(!plan.valid()){
                plan.starts[i]=old;
                Toast.makeText(this,tr("Pick a time between ","Elige una hora entre ")+time((i+3)%4)+tr(" and "," y ")+time((i+1)%4),Toast.LENGTH_LONG).show();
                return;
            }
            index=i;update();
        },plan.starts[i]/60,plan.starts[i]%60,true).show();
    }
    private void pick(int i){
        int count=SeasonArt.LAST+(SeasonArt.available(this,SeasonArt.PHOTO)==SeasonArt.PHOTO?1:0);
        String[] labels=new String[count];int[] ids=new int[count];int checked=0;
        for(int k=0;k<count;k++){
            ids[k]=k==SeasonArt.LAST?SeasonArt.PHOTO:SeasonArt.option(k);
            labels[k]=getString(SeasonArt.label(ids[k]));
            if(ids[k]==plan.backgrounds[i])checked=k;
        }
        new android.app.AlertDialog.Builder(this).setTitle(DayPlan.title(i))
                .setSingleChoiceItems(labels,checked,(dialog,k)->{
                    dialog.dismiss();plan.backgrounds[i]=ids[k];index=i;update();
                }).setNegativeButton(android.R.string.cancel,null).show();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("slot",index);
        out.putBoolean("enabled",plan.enabled);out.putBoolean("eco",plan.eco);
        out.putIntArray("times",plan.starts.clone());out.putIntArray("backgrounds",plan.backgrounds.clone());
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}