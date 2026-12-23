package com.lauraapps.emojibattery;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.activity.result.contract.ActivityResultContracts;
import java.util.concurrent.*;
import java.io.*;

public final class ShareActivity extends androidx.activity.ComponentActivity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Future<?> work;
    private int generation;
    private boolean es;
    private TextView status,make,send,save,close;
    private ProgressBar progress;
    private ImageView still;
    private VideoView player;
    private File png,clip,document;
    private DesignScene scene;
    private PetPosition snapshot;
    private boolean include;
    private final java.util.Set<File> shared=new java.util.HashSet<>();
    private final androidx.activity.result.ActivityResultLauncher<Intent> picker=registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),r->{
            File source=document;document=null;
            if(r.getResultCode()==RESULT_OK && r.getData()!=null && r.getData().getData()!=null && source!=null){
                Uri destination=r.getData().getData();
                if(png==null){ // Activity recreated by Android while the picker was open.
                    work.cancel(true);
                }
                busy(tr("Saving…","Guardando…"));close.setVisibility(View.GONE);
                int token=generation;
                work=worker.submit(()->{
                    try(InputStream in=new FileInputStream(source);
                        OutputStream out=getContentResolver().openOutputStream(destination,"wt")){
                        if(out==null)throw new IOException();
                        byte[] buffer=new byte[32768];
                        for(int n;(n=in.read(buffer))!=-1;)out.write(buffer,0,n);
                    }catch(Exception e){failure(token);return;}
                    post(token,()->{if(png==null){create(false);return;}ready();status.setText(tr("Saved","Guardado"));});
                });
            }
        });
    @Override protected void attachBaseContext(Context c){super.attachBaseContext(AppLanguage.wrap(c));}
    private String tr(String en,String spanish){return es?spanish:en;}
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView label(LinearLayout parent,String title,int size){
        TextView v=new TextView(this);v.setText(title);v.setTextColor(Color.WHITE);v.setTextSize(size);
        v.setGravity(Gravity.CENTER);v.setPadding(dp(10),dp(7),dp(10),dp(7));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(5);
        parent.addView(v,lp);return v;
    }
    private TextView button(LinearLayout parent,String title,boolean primary,Runnable job){
        TextView v=label(parent,title,16);v.setTypeface(Typeface.DEFAULT_BOLD);v.setMinHeight(dp(48));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            primary?new int[]{0xffad2670,0xff6738cd}:new int[]{0xff25356d,0xff443080});
        bg.setCornerRadius(dp(20));bg.setStroke(dp(1),primary?0xffffa3d8:0xff9183dc);
        v.setBackground(bg);v.setFocusable(true);v.setOnClickListener(view->job.run());return v;
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        es="es".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        ScrollView scroll=new ScrollView(this);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff10183e,0xff39256b,0xff111539}));
        scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22),dp(8),dp(22),dp(24));body.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(body);setContentView(scroll);
        label(body,tr("Share your design","Comparte tu diseño"),23).setTypeface(Typeface.DEFAULT_BOLD);
        int w=Math.min(getResources().getDisplayMetrics().widthPixels-dp(56),
            Math.max(dp(125),getResources().getDisplayMetrics().heightPixels/4));
        FrameLayout preview=new FrameLayout(this);
        body.addView(preview,Math.max(1,w),Math.max(1,w*16/9));
        still=new ImageView(this);preview.addView(still,-1,-1);
        player=new VideoView(this);preview.addView(player,-1,-1);player.setVisibility(View.GONE);
        player.setOnPreparedListener(mp->{mp.setLooping(true);if(hasWindowFocus())player.start();});
        player.setOnErrorListener((mp,a,c)->{player.setVisibility(View.GONE);status.setText(tr("Video preview unavailable","Vista previa de video no disponible"));return true;});
        status=label(body,"",14);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);body.addView(progress,-1,dp(8));
        send=button(body,"",true,this::share);
        save=button(body,tr("Save a copy","Guardar una copia"),false,this::saveCopy);
        make=button(body,"",false,()->{
            if(png==null)create(false);
            else if(clip==null)create(true);
            else{player.stopPlayback();player.setVisibility(View.GONE);discard(clip);clip=null;ready();}
        });
        close=button(body,"",false,()->{
            if(progress.getVisibility()!=View.VISIBLE || png==null){finish();return;}
            generation++;work.cancel(true);ready();
        });
        if(b!=null && b.getString("document")!=null)document=new File(getCacheDir(),"designs/"+b.getString("document"));
        snapshot=PetPosition.read(this);
        boolean photo=snapshot.design.v[StudioDesign.SCENE]==SeasonArt.PHOTO;
        include=photo && b!=null && snapshot.design.photo.equals(b.getString("authorizedPhoto",null));
        if(photo&&!include){
            busy(tr("Select a background","Elige un fondo"));
            new android.app.AlertDialog.Builder(this)
                .setTitle(tr("Include your photo?","¿Incluir tu foto?"))
                .setMessage(tr("Your background photo will be visible in the exported image and video.",
                    "Tu foto de fondo será visible en la imagen y el video que guardes o compartas."))
                .setPositiveButton(tr("Include photo","Incluir foto"),(dialog,id)->{include=true;create(false);})
                .setNegativeButton(tr("Use classic","Usar clásico"),(dialog,id)->{
                    snapshot.design.v[StudioDesign.SCENE]=0;create(false);
                })
                .setNeutralButton(android.R.string.cancel,(dialog,id)->finish())
                .setOnCancelListener(dialog->finish()).show();
        }else create(false);
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        if(include)b.putString("authorizedPhoto",snapshot.design.photo);
        if(document!=null)b.putString("document",document.getName());
    }
    private void busy(String message){
        generation++;status.setText(message);progress.setVisibility(View.VISIBLE);progress.setProgress(0);
        make.setVisibility(View.GONE);send.setVisibility(View.GONE);save.setVisibility(View.GONE);
        close.setText(tr("Cancel","Cancelar"));
    }
    private void ready(){
        boolean video=clip!=null;
        progress.setVisibility(View.GONE);
        send.setVisibility(png==null?View.GONE:View.VISIBLE);save.setVisibility(send.getVisibility());
        send.setText(video?tr("Share video","Compartir video"):tr("Share image","Compartir imagen"));
        status.setText(video?"MP4  ·  720 × 1280  ·  8 s":"PNG  ·  1080 × 1920");
        make.setVisibility(View.VISIBLE);
        make.setText(png==null?tr("Retry","Reintentar"):video?tr("Back to image","Volver a la imagen"):tr("Create video  ·  8 s","Crear video  ·  8 s"));
        close.setVisibility(View.VISIBLE);close.setText(tr("Back to editor","Volver al editor"));
    }
    private void post(int token,Runnable change){
        runOnUiThread(()->{if(token==generation&&!isDestroyed()&&!isFinishing())change.run();});
    }
    private void failure(int token){
        post(token,()->{ready();status.setText(tr("Could not finish. Check free space and try again.","No se pudo completar. Revisa el espacio disponible y vuelve a intentarlo."));});
    }
    private void create(boolean video){
        busy(video?tr("Creating video…","Creando video…"):tr("Preparing image…","Preparando imagen…"));
        int token=generation;
        work=worker.submit(()->{
            File target=null;
            try{
                File dir=new File(getCacheDir(),"designs");
                if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
                File[] old=dir.listFiles();
                if(old!=null)for(File item:old)if(item.lastModified()<System.currentTimeMillis()-86400000L)item.delete();
                target=File.createTempFile("EmojiBattery-",video?".mp4":".png",dir);
                File result=target;
                if(video){
                    new ShareMovie().write(scene,result,n->post(token,()->{
                        progress.setProgress(n);status.setText(tr("Creating video","Creando video")+"  ·  "+n+"%");
                    }));
                    post(token,()->{clip=result;ready();player.setVisibility(View.VISIBLE);player.setVideoPath(result.getAbsolutePath());player.start();});
                }else{
                    Intent i=getIntent();
                    scene=new DesignScene(this,i.getIntExtra("theme",0),i.getIntExtra("level",-1),i.getBooleanExtra("charging",false),snapshot);
                    Bitmap image=Bitmap.createBitmap(1080,1920,Bitmap.Config.ARGB_8888);
                    scene.new Sequence().frame(new Canvas(image),0);
                    try(OutputStream out=new BufferedOutputStream(new FileOutputStream(result))){
                        if(!image.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                    }
                    post(token,()->{png=result;still.setImageBitmap(image);ready();});
                }
            }catch(Exception|OutOfMemoryError e){
                if(target!=null)target.delete();
                android.util.Log.w("EmojiExport","Export interrupted",e);
                failure(token);
            }
        });
    }
    private String mime(){return clip==null?"image/png":"video/mp4";}
    private void saveCopy(){
        document=clip==null?png:clip;
        try{picker.launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(mime()).putExtra(Intent.EXTRA_TITLE,clip==null?"EmojiBattery.png":"EmojiBattery.mp4"));}
        catch(ActivityNotFoundException e){document=null;failure(generation);}
    }
    private void share(){
        Uri uri=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".wallpaper",clip==null?png:clip);
        Intent intent=new Intent(Intent.ACTION_SEND).setType(mime()).putExtra(Intent.EXTRA_STREAM,uri)
            .putExtra(Intent.EXTRA_TEXT,"https://play.google.com/store/apps/details?id=com.lauraapps.EmojiBatteryDIYWidgets")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.setClipData(ClipData.newUri(getContentResolver(),"Emoji Battery",uri));
        try{shared.add(clip==null?png:clip);startActivity(Intent.createChooser(intent,send.getText()));}catch(ActivityNotFoundException e){failure(generation);}
    }
    @Override protected void onPause(){player.pause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(clip!=null)player.start();}
    private void discard(File file){
        if(file!=null && !shared.contains(file) && file!=document)file.delete();
    }
    @Override protected void onDestroy(){
        generation++;worker.shutdownNow();player.stopPlayback();
        discard(png);discard(clip);super.onDestroy();
    }
}