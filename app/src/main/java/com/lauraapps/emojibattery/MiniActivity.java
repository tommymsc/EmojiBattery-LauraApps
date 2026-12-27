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
    private TextView enable,disable,status,sizeButton;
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
        pet.setOnTouchListener(new View.OnTouchListener(){
            float left,up;
            public boolean onTouch(View v,MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:left=e.getRawX()-pet.getX();up=e.getRawY()-pet.getY();break;
                    case MotionEvent.ACTION_MOVE:
                        x=clamp((e.getRawX()-left)/Math.max(1,field.getWidth()-pet.getWidth()));
                        y=clamp((e.getRawY()-up)/Math.max(1,field.getHeight()-pet.getHeight()));place();break;
                    case MotionEvent.ACTION_UP:v.performClick();break;
                    default:break;
                }return true;
            }
        });
        ScrollView scroll=new ScrollView(this);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);scroll.addView(panel,-1,-2);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1.1f));
        LinearLayout tools=new LinearLayout(this);panel.addView(tools,-1,-2);
        line(tools,tr("Top right","Arriba derecha"),14,0xff364983,()->{x=1;y=0;place();});
        sizeButton=line(tools,tr("Size","Tamaño")+" · "+size,14,0xff513986,cycleSize());
        status=line(panel,"",14,0,null);
        enable=line(panel,"",16,0xff6943ca,this::activate);
        disable=line(panel,tr("Turn off mini pet","Desactivar mini mascota"),15,0xff9d315b,()->{
            prefs.edit().putBoolean("enabled",false).apply();
            stopService(new Intent(this,MiniService.class));handler.postDelayed(this::sync,180);
        });
        line(panel,tr("Your pet hugs its own battery below the status bar. It returns to the saved position after unlock. It does not read your screen or intercept taps. Move it here anytime. Android may hide it on protected screens.",
            "Abraza su propia batería debajo de la barra de estado. Al desbloquear vuelve al lugar guardado. No lee la pantalla ni intercepta toques. Puedes moverla aquí. Android puede ocultarla en pantallas protegidas."),14,0,null);
        setContentView(page);
    }
    private Runnable cycleSize(){
        return ()->{
            size=size==52?68:size==68?40:52;
            pet.setLayoutParams(new FrameLayout.LayoutParams(dp(size),dp(size)*11/10));
            sizeButton.setText(tr("Size","Tamaño")+" · "+size);
        };
    }
    private static float clamp(float f){return Math.max(0,Math.min(1,f));}
    private void place(){pet.setX(x*Math.max(0,field.getWidth()-pet.getWidth()));pet.setY(y*Math.max(0,field.getHeight()-pet.getHeight()));}
    private void sync(){
        boolean ok=Settings.canDrawOverlays(this),active=MiniService.running&&ok;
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
        prefs.edit().putFloat("x",x).putFloat("y",y).putInt("size",size).apply();
        try{startForegroundService(new Intent(this,MiniService.class));}
        catch(RuntimeException e){Toast.makeText(this,tr("Could not activate","No se pudo activar"),Toast.LENGTH_LONG).show();}
        handler.postDelayed(this::sync,400);
    }
    @Override protected void onResume(){
        super.onResume();sync();pet.update();
        if(pending){pending=false;if(Settings.canDrawOverlays(this))activate();}
    }
    @Override protected void onSaveInstanceState(Bundle b){
        b.putFloat("x",x);b.putFloat("y",y);b.putInt("size",size);b.putBoolean("pending",pending);super.onSaveInstanceState(b);
    }
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}