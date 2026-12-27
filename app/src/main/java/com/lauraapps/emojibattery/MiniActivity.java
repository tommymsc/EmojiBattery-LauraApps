package com.lauraapps.emojibattery;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;

public final class MiniActivity extends Activity {
    private SharedPreferences prefs;
    private FrameLayout field;
    private MiniArt pet;
    private TextView enable,disable,status;
    private int opacity;
    private boolean interactive;
    private float savedX,savedY;
    private float x,y;
    private int size;
    private boolean es,pending;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String tr(String en,String sp){return es?sp:en;}
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView line(LinearLayout parent,String label,int sp,int bg,Runnable click){
        TextView t=new TextView(this);t.setText(label);t.setTextSize(sp);t.setTextColor(0xffffffff);
        t.setGravity(Gravity.CENTER);t.setPadding(dp(7),dp(6),dp(7),dp(6));
        if(click!=null){
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);t.setMinHeight(dp(48));
            GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(16));g.setColor(bg);
            t.setBackground(g);t.setOnClickListener(v->click.run());
        }
        boolean pair=parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(pair?0:-1,-2,pair?1:0);
        lp.setMargins(dp(3),dp(3),dp(3),dp(3));parent.addView(t,lp);return t;
    }
    @Override protected void attachBaseContext(Context c){super.attachBaseContext(AppLanguage.wrap(c));}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        es="es".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        prefs=getSharedPreferences(MiniService.STORE,0);
        Bundle b=state==null?new Bundle():state;
        x=b.getFloat("x",prefs.getFloat("x",1));y=b.getFloat("y",prefs.getFloat("y",0));
        savedX=prefs.getFloat("x",1);savedY=prefs.getFloat("y",0);
        opacity=b.getInt("opacity",prefs.getInt("opacity",90));
        interactive=b.getBoolean("interactive",prefs.getBoolean("interactive",!prefs.getBoolean("enabled",false)));
        size=b.getInt("size",prefs.getInt("size",52));pending=b.getBoolean("pending");
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xff121437);page.setFitsSystemWindows(true);
        LinearLayout top=new LinearLayout(this);page.addView(top,-1,-2);
        line(top,tr("‹ Back","‹ Volver"),15,0xff282451,this::finish);
        line(top,tr("Mini pet","Mini mascota"),19,0,null);
        field=new FrameLayout(this);field.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff304694,0xff662d85,0xff123c62}));
        page.addView(field,new LinearLayout.LayoutParams(-1,0,1));
        TextView hint=new TextView(this);hint.setGravity(Gravity.CENTER);hint.setTextColor(0xffdfdcff);
        hint.setText(tr("Tap a spot or drag your pet","Toca un lugar o arrastra la mascota"));
        field.addView(hint,-1,-1);
        pet=new MiniArt(this);field.addView(pet,dp(size),dp(size)*11/10);
        field.addOnLayoutChangeListener((v,l,t,r,d,ol,ot,or,od)->place());
        pet.addOnLayoutChangeListener((v,l,t,r,d,ol,ot,or,od)->place());
        field.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_UP){
                x=clamp((e.getX()-pet.getWidth()/2f)/Math.max(1,field.getWidth()-pet.getWidth()));
                y=clamp((e.getY()-pet.getHeight()/2f)/Math.max(1,field.getHeight()-pet.getHeight()));
                place();v.performClick();
            }
            return true;
        });
        pet.setOnClickListener(v->pet.react(PetGesture.LOVE));
        pet.setOnTouchListener(new View.OnTouchListener(){
            float left,up,sx,sy;boolean moved;
            public boolean onTouch(View v,MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:moved=false;sx=e.getRawX();sy=e.getRawY();left=e.getRawX()-pet.getX();up=e.getRawY()-pet.getY();break;
                    case MotionEvent.ACTION_MOVE:
                        if(!moved&&Math.hypot(e.getRawX()-sx,e.getRawY()-sy)<ViewConfiguration.get(MiniActivity.this).getScaledTouchSlop())break;
                        moved=true;
                        x=clamp((e.getRawX()-left)/Math.max(1,field.getWidth()-pet.getWidth()));
                        y=clamp((e.getRawY()-up)/Math.max(1,field.getHeight()-pet.getHeight()));place();break;
                    case MotionEvent.ACTION_UP:if(!moved)v.performClick();break;
                    default:break;
                }return true;
            }
        });
        ScrollView scroll=new ScrollView(this);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);scroll.addView(panel,-1,-2);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1.1f));
        LinearLayout tools=new LinearLayout(this);panel.addView(tools,-1,-2);
        line(tools,tr("Top right","Arriba derecha"),14,0xff364983,()->{x=1;y=0;place();});
        line(tools,tr("Center","Centrar"),14,0xff513986,()->{x=.5f;y=.5f;place();});
        CheckBox mode=new CheckBox(this);
        mode.setText(tr("Touch and drag over apps","Tocar y mover sobre otras apps"));
        mode.setTextColor(0xffffffff);mode.setMinHeight(dp(48));mode.setChecked(interactive);
        panel.addView(mode,-1,-2);
        status=line(panel,"",14,0,null);
        enable=line(page,"",16,0xff6943ca,this::activate);
        disable=line(panel,tr("Turn off mini pet","Desactivar mini mascota"),15,0xff9d315b,()->{
            prefs.edit().putBoolean("enabled",false).apply();
            stopService(new Intent(this,MiniService.class));handler.postDelayed(this::sync,180);
        });
        TextView help=line(panel,"",14,0,null);
        slider(panel,tr("Size","Tamaño"),36,96,size,n->{
            size=n;pet.setLayoutParams(new FrameLayout.LayoutParams(dp(size),dp(size)*11/10));
        });
        TextView alpha=slider(panel,tr("Opacity","Opacidad"),25,100,opacity,n->opacity=n);
        Runnable explain=()->{
            help.setText(interactive?tr("Tap to play, drag to move or hold for a second to let taps through.",
                "Toca para jugar, arrastra para mover o mantén un segundo para dejar pasar los toques."):
                tr("Taps go through to the app below. Opacity is limited to 78%.",
                "Los toques pasan a la app de abajo. Opacidad máxima del 78 %."));
            int shown=interactive?opacity:Math.min(78,opacity);
            pet.setAlpha(shown/100f);
            alpha.setText(tr("Opacity","Opacidad")+" · "+shown+"%");
        };
        mode.setOnCheckedChangeListener((v,on)->{interactive=on;explain.run();});
        explain.run();
        line(panel,tr("Your pet returns after unlock. Android may hide it on protected screens.",
            "Vuelve a su lugar al desbloquear. Android puede ocultarla en pantallas protegidas."),14,0,null);
        setContentView(page);
    }
    private TextView slider(LinearLayout panel,String title,int min,int max,int initial,java.util.function.IntConsumer change){
        TextView label=line(panel,title+" · "+initial+" dp",14,0,null);
        SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(initial-min);
        bar.setContentDescription(title);panel.addView(bar,-1,dp(48));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar v,int n,boolean user){
                if(!user)return;
                int value=min+n;change.accept(value);
                if(min==25){
                    int shown=interactive?value:Math.min(value,78);
                    pet.setAlpha(shown/100f);label.setText(title+" · "+shown+"%");
                }else label.setText(title+" · "+value+" dp");
            }
            public void onStartTrackingTouch(SeekBar v){}
            public void onStopTrackingTouch(SeekBar v){}
        });
        return label;
    }
    private static float clamp(float f){return Math.max(0,Math.min(1,f));}
    private void place(){pet.setX(x*Math.max(0,field.getWidth()-pet.getWidth()));pet.setY(y*Math.max(0,field.getHeight()-pet.getHeight()));}
    private void sync(){
        boolean ok=Settings.canDrawOverlays(this),active=MiniService.running&&ok;
        if(!ok&&prefs.getBoolean("enabled",false)){
            prefs.edit().putBoolean("enabled",false).apply();
            stopService(new Intent(this,MiniService.class));
        }
        disable.setVisibility(active||prefs.getBoolean("enabled",false)?View.VISIBLE:View.GONE);
        status.setText(active?tr("Active · drag and save to move","Activa · arrastra y guarda para moverla"):
            ok?tr("Ready to turn on","Lista para activar"):tr("Allow display over other apps to activate","Permite mostrar sobre otras apps para activarla"));
        enable.setText(active?tr("Save position","Guardar posición"):ok?tr("Turn on mini pet","Activar mini mascota"):tr("Allow and activate","Permitir y activar"));
    }
    private void activate(){
        if(!Settings.canDrawOverlays(this)){
            new AlertDialog.Builder(this).setTitle(tr("Display over other apps","Mostrar sobre otras apps"))
                .setMessage(tr("Select Emoji Battery and allow it to display your pet. When you return, it will stay visible using a foreground service until you turn it off here.",
                    "Elige Emoji Battery y permite mostrar la mascota. Al volver se activará un servicio en primer plano hasta que la desactives aquí."))
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{
                    pending=true;
                    try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));}
                    catch(RuntimeException ex){pending=false;Toast.makeText(this,tr("Permission unavailable","Permiso no disponible"),Toast.LENGTH_LONG).show();}
                }).show();return;
        }
        prefs.edit().putFloat("x",x).putFloat("y",y).putInt("size",size).putBoolean("interactive",interactive).putInt("opacity",opacity).apply();
        savedX=x;savedY=y;
        try{startForegroundService(new Intent(this,MiniService.class));}
        catch(RuntimeException e){Toast.makeText(this,tr("Could not activate","No se pudo activar"),Toast.LENGTH_LONG).show();return;}
        handler.postDelayed(()->{sync();if(MiniService.running&&!isFinishing())finish();},400);
    }
    @Override protected void onStart(){
        super.onStart();MiniService.editor(true);
        float a=prefs.getFloat("x",1),b=prefs.getFloat("y",0);
        if(a!=savedX||b!=savedY){savedX=x=a;savedY=y=b;place();}
    }
    @Override protected void onStop(){MiniService.editor(false);super.onStop();}
    @Override protected void onResume(){
        super.onResume();sync();pet.update();
        if(pending){
            pending=false;
            if(Settings.canDrawOverlays(this))activate();
            else Toast.makeText(this,tr("Mini pet is off. You can retry when ready.","La mini mascota está desactivada. Puedes volver a intentarlo."),Toast.LENGTH_LONG).show();
        }
    }
    @Override protected void onSaveInstanceState(Bundle b){
        b.putFloat("x",x);b.putFloat("y",y);b.putInt("size",size);b.putBoolean("pending",pending);b.putInt("opacity",opacity);b.putBoolean("interactive",interactive);super.onSaveInstanceState(b);
    }
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}