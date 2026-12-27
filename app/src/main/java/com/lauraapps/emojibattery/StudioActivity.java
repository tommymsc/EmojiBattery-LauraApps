package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.concurrent.*;
import static com.lauraapps.emojibattery.StudioDesign.*;

public final class StudioActivity extends androidx.activity.ComponentActivity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<StudioDesign> history=new ArrayList<>();
    private final ArrayList<String> imports=new ArrayList<>();

    private StudioDesign d,original;
    private LaunchView preview;
    private LinearLayout controls,tabs;
    private ScrollView scroll;
    private TextView undo,save,reset,summary;
    private boolean busy,es;
    private int theme,page;
    private Bitmap art,bg;
    private BatteryState battery;
    private final androidx.activity.result.ActivityResultLauncher<String[]> picker=registerForActivityResult(
        new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),uri->{
            if(uri==null)return;
            locked(true);
            worker.execute(()->{
                try{
                    String name=StudioPhoto.from(this,uri);
                    runOnUiThread(()->{
                        if(isDestroyed()||isFinishing()){new Thread(()->StudioPhoto.forget(this,name)).start();return;}
                        imports.add(name);
                        remember();d.photo=name;d.v[SCENE]=SeasonArt.PHOTO;
                        d.v[ZOOM]=100;d.v[CROP_X]=d.v[CROP_Y]=50;
                        load();
                    });
                }catch(Exception error){runOnUiThread(()->{locked(false);failure();});}
            });
        });
    private void failure(){Toast.makeText(this,tr("Try another image","Prueba con otra imagen"),Toast.LENGTH_LONG).show();}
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
        b.setOnClickListener(v->{if(!busy)click.run();});
        boolean row=parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(row?0:-1,-2,row?1:0);
        lp.setMargins(dp(2),dp(3),dp(2),dp(3));parent.addView(b,lp);return b;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        es="es".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        original=StudioDesign.read(this);d=new StudioDesign(original);
        if(state!=null){
            page=state.getInt("page");
            imports.addAll(state.getStringArrayList("imports"));
            for(int i=0;i<=state.getInt("count");i++){
                StudioDesign item=new StudioDesign(original);
                System.arraycopy(state.getIntArray("data"+i),0,item.v,0,item.v.length);
                item.photo=state.getString("photo"+i,"");
                if(i==state.getInt("count"))d=item;else history.add(item);
            }
        }
        battery=BatteryState.read(this);
        theme=ThemeCatalog.resolve(this,getIntent().getIntExtra("theme",0),battery.percent,battery.charging);
        LinearLayout root=box(false);root.setBackground(shape(0xff111737,0xff271b56,0));
        root.setPadding(dp(10),dp(6),dp(10),dp(8));
        if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{
            android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left+dp(10),i.top+dp(6),i.right+dp(10),i.bottom+dp(8));return in;
        });
        if(android.os.Build.VERSION.SDK_INT<35){
            getWindow().setStatusBarColor(0xff111737);
            getWindow().setNavigationBarColor(0xff271b56);
        }
        LinearLayout bar=box(true);root.addView(bar,-1,-2);
        button(bar,tr("Cancel","Cancelar"),false,this::finish);
        TextView title=label(getString(R.string.studio_title),16,true);title.setGravity(Gravity.CENTER);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1.65f));
        save=button(bar,tr("Save","Guardar"),true,this::commit);
        LinearLayout stage=box(true);stage.setPadding(dp(8),dp(8),dp(8),dp(8));
        stage.setBackground(shape(0xff383879,0xff451f69,24));
        int height=dp(Math.max(128,Math.min(312,getResources().getConfiguration().screenHeightDp*.34f)));
        root.addView(stage,-1,height+dp(16));
        preview=new LaunchView(this,false);
        preview.setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View v,android.graphics.Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(16));}
        });
        preview.setClipToOutline(true);
        android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
        stage.addView(preview,Math.round(height*(float)Math.min(metrics.widthPixels,metrics.heightPixels)/Math.max(metrics.widthPixels,metrics.heightPixels)),height);
        LinearLayout tools=box(false);tools.setPadding(dp(10),0,0,0);
        stage.addView(tools,new LinearLayout.LayoutParams(0,-2,1));
        summary=label("",15,true);tools.addView(summary);
        undo=button(tools,tr("Undo","Deshacer"),false,this::undo);
        reset=button(tools,tr("Reset","Restablecer"),false,()->{remember();d=new StudioDesign();d.mint=original.mint;d.fireflies=original.fireflies;d.dance=original.dance;d.halo=original.halo;load();});
        tabs=box(true);root.addView(tabs,-1,-2);
        scroll=new ScrollView(this);controls=box(false);
        scroll.addView(controls,-1,-2);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(state==null)worker.execute(()->StudioPhoto.clean(getApplicationContext(),original.photo));
        setContentView(root);load();
    }
    private void locked(boolean b){busy=b;save.setEnabled(!b);save.setAlpha(b?.5f:1f);}
    private void load(){
        locked(true);
        int id=d.v[SCENE];String file=d.photo;
        worker.execute(()->{
            Bitmap pet=art!=null?art:BatteryArt.portrait(getApplicationContext(),theme);
            Bitmap scene=id==SeasonArt.PHOTO?StudioPhoto.load(this,file):SeasonArt.load(this,id);
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                if(id!=0&&scene==null){failure();d.v[SCENE]=0;}
                art=pet;bg=scene;locked(false);panel();show();
            });
        });
    }
    private void show(){
        preview.draft(d,art,bg,theme,battery);
        summary.setText(getString(SeasonArt.label(d.v[SCENE]))+"  ·  "+d.v[SIZE]+"%");
        undo.setEnabled(!history.isEmpty());undo.setAlpha(history.isEmpty()?.45f:1f);
    }
    private void remember(){
        if(history.size()==40)history.remove(0);
        history.add(new StudioDesign(d));
    }
    private void undo(){if(!history.isEmpty()){d=history.remove(history.size()-1);load();}}
    private void commit(){
        d.apply(this);
        locked(true);
        String keep=d.photo;
        setResult(RESULT_OK);
        worker.execute(()->{
            StudioPhoto.clean(getApplicationContext(),keep);
            runOnUiThread(this::finish);
        });
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("page",page);out.putStringArrayList("imports",new ArrayList<>(imports));
        out.putInt("count",history.size());
        for(int i=0;i<=history.size();i++){
            StudioDesign item=i==history.size()?d:history.get(i);
            out.putIntArray("data"+i,item.v.clone());out.putString("photo"+i,item.photo);
        }
    }
    @Override protected void onDestroy(){
        if(isFinishing()){
            String keep=StudioDesign.read(this).photo;
            for(String file:imports)if(!file.isEmpty()&&!keep.equals(file))worker.execute(()->StudioPhoto.forget(this,file));
        }
        worker.shutdown();super.onDestroy();
    }
    private void choose(int key,int value){
        if(d.v[key]==value)return;
        remember();d.v[key]=value;
        if(key==SCENE)load();else{panel();show();}
    }
    private void slider(int key,String name,int min,int max,String unit){
        TextView text=label(name+"   "+d.v[key]+unit,15,true);controls.addView(text,-1,-2);
        SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(d.v[key]-min);
        s.setContentDescription(name);
        s.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff70ddff));
        s.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffda78));
        controls.addView(s,-1,dp(44));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            boolean tracking,recorded;
            public void onStartTrackingTouch(SeekBar b){tracking=true;recorded=false;}
            public void onStopTrackingTouch(SeekBar b){tracking=false;}
            public void onProgressChanged(SeekBar b,int progress,boolean user){
                if(!user||busy||d.v[key]==progress+min)return;
                if(!tracking||!recorded){remember();recorded=true;}
                d.v[key]=progress+min;text.setText(name+"   "+d.v[key]+unit);show();
            }
        });
    }
    private void toggle(String name,int key){
        button(controls,(d.v[key]==1?"✓  ":"○  ")+name,d.v[key]==1,()->choose(key,1-d.v[key]));
    }
    private void note(String msg){controls.addView(label(msg,14,false),-1,-2);}
    private void panel(){
        tabs.removeAllViews();controls.removeAllViews();
        String[] sections=es?new String[]{"Mascota","Fondo","Marco","Porcentaje"}:new String[]{"Pet","Background","Frame","Percentage"};
        for(int i=0;i<4;i++){
            int index=i;
            TextView b=button(tabs,sections[i],page==i,()->{page=index;panel();scroll.scrollTo(0,0);});
            b.setTextSize(12);b.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);b.setMaxLines(1);
        }
        if(DayPlan.read(this).enabled)note(getString(R.string.day_note));
        if(page==0){
            toggle(tr("Pet only","Solo mascota"),SOLO);
            slider(SIZE,tr("Size","Tamaño"),55,125,"%");
            slider(SPEED,tr("Motion speed","Velocidad de movimiento"),50,160,"%");
            slider(X,tr("Horizontal position","Posición horizontal"),-62,62,"");
            slider(Y,tr("Vertical position","Posición vertical"),-48,35,"");
        }else if(page==1){
            note(tr("Choose Classic to change the color around your pet from the main palette.",
                    "Elige Clásico para cambiar el color alrededor de tu mascota desde la paleta del menú."));
            button(controls,tr("Choose a photo","Elegir una foto"),false,()->picker.launch(new String[]{"image/*"}));
            if(!d.photo.isEmpty()){
                button(controls,getString(R.string.studio_photo),d.v[SCENE]==SeasonArt.PHOTO,()->choose(SCENE,SeasonArt.PHOTO));
                if(d.v[SCENE]==SeasonArt.PHOTO){
                    slider(ZOOM,tr("Zoom","Ampliación"),100,300,"%");
                    slider(CROP_X,tr("Crop horizontally","Recorte horizontal"),0,100,"%");
                    slider(CROP_Y,tr("Crop vertically","Recorte vertical"),0,100,"%");
                }
                button(controls,tr("Remove photo","Quitar foto"),false,()->{
                    remember();d.photo="";if(d.v[SCENE]==SeasonArt.PHOTO)d.v[SCENE]=0;load();
                });
            }
            if(DailyRewards.read(this).has(4))button(controls,getString(R.string.daily_sky),d.v[SCENE]==SeasonArt.DREAM,()->choose(SCENE,SeasonArt.DREAM));
            for(int i=0;i<SeasonArt.OPTIONS;i+=2){
                LinearLayout line=box(true);controls.addView(line,-1,-2);
                for(int k=i;k<i+2;k++){int id=SeasonArt.option(k);button(line,getString(SeasonArt.label(id)),d.v[SCENE]==id,()->choose(SCENE,id));}
            }
        }else if(d.solo()){
            note(tr("Turn off Pet only to show the frame and percentage.","Desactiva Solo mascota para mostrar el marco y el porcentaje."));
            toggle(tr("Pet only","Solo mascota"),SOLO);
        }else if(page==2){
            toggle(tr("Border","Borde"),BORDER);
            slider(ALPHA,tr("Opacity","Opacidad"),0,100,"%");
            slider(GLOW,tr("Glow","Iluminación"),0,160,"%");
            controls.addView(label(getString(R.string.album_prizes),16,true),-1,-2);
            button(controls,getString(R.string.album_reset),d.v[FRAME]==0,()->choose(FRAME,0));
            boolean any=DailyRewards.read(this).has(3);
            if(any)button(controls,getString(R.string.daily_frame),d.v[FRAME]==17,()->{
                remember();d.v[BORDER]=1;d.v[FRAME]=17;panel();show();
            });
            for(int g=0;g<PetAlbum.GROUPS;g++)if(PetAlbum.earned(this,g)){
                int n=g+1;any=true;
                button(controls,"✦ "+getString(PetAlbum.TITLES[g]),d.v[FRAME]==n,()->{
                    if(d.v[FRAME]==n&&d.v[BORDER]==1)return;
                    remember();d.v[BORDER]=1;d.v[FRAME]=n;panel();show();
                });
            }
            if(!any)note(getString(R.string.album_guide));
        }else{
            String[] names=es?new String[]{"Fondo oscuro","Fondo claro","Solo texto","Oculto"}:new String[]{"Dark badge","Light badge","Text only","Hidden"};
            for(int i=0;i<4;i++){int id=i;button(controls,names[i],d.v[BADGE]==i,()->choose(BADGE,id));}
        }
    }
}