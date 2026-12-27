package com.lauraapps.emojibattery;
import android.graphics.*;
import java.io.*;

/** Debug emulator capture. Triggered only by a marker in private app storage. */
final class MotionReview {
    private static int themeFor(int id){
        if(id>=94)return 2000+7*(id-94);
        if(id>=12)return ThemeCatalog.defaultNewTheme(id-12);
        for(int i=0;i<ThemeCatalog.SPECIES;i++)if(ThemeCatalog.species(i)==id)return i;
        throw new AssertionError("no theme "+id);
    }
    static void render(android.content.Context context){
        int[] list={0,48,44,73,15,53};
        Bitmap[] art=new Bitmap[list.length];
        MascotMotion[] poses=new MascotMotion[list.length];
        for(int i=0;i<list.length;i++){
            if(i>0)list[i]=ThemeCatalog.defaultNewTheme(list[i]);
            art[i]=BatteryArt.portrait(context,list[i]);poses[i]=new MascotMotion(list[i]);
        }
        Mood.Timeline[] clocks=new Mood.Timeline[list.length];
        for(int i=0;i<list.length;i++)clocks[i]=new Mood.Timeline();
        int frames=60;
        Bitmap sheet=Bitmap.createBitmap(720,1080,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(sheet);
        File dest=new File(context.getFilesDir(),"review");
        if(!dest.isDirectory()&&!dest.mkdirs())return;
        try{
            // Exercise the same launch clock and artist as the production cover.
            Bitmap launch=Bitmap.createBitmap(720,1440,Bitmap.Config.ARGB_8888);
            Canvas viewport=new Canvas(launch);
            Bitmap crown=BatteryArt.portrait(context,ThemeCatalog.defaultNewTheme(Sapphire.INDEX));
            if(crown==null||PremiumPacks.pack(Sapphire.INDEX)!=3)throw new AssertionError("missing premium art");
            StartupCharge charge=new StartupCharge();
            RoyalIntro intro=new RoyalIntro(context.getString(R.string.startup_charge));
            int last=-1;
            for(int i=0;i<192;i++){
                long at=i*1000L/60;
                if(i==153)charge.complete();
                int pct=charge.tick(at,true);
                if(pct<last||pct>100||(pct==100&&i<153))throw new AssertionError("charge sequence");
                last=pct;
                intro.draw(viewport,720,1440,crown,pct,at,true);
                try(FileOutputStream out=new FileOutputStream(new File(dest,"intro"+i+".jpg"))){
                    launch.compress(Bitmap.CompressFormat.JPEG,94,out);
                }
            }
            if(last!=100)throw new AssertionError("launch incomplete");
            // Exercise the actual articulated renderer without world translation or charge effects.
            Bitmap samples=Bitmap.createBitmap(1920,2880,Bitmap.Config.ARGB_8888);
            Canvas proof=new Canvas(samples);
            samples.eraseColor(0xff352853);
            Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            int[] tests=new int[96];for(int i=0;i<tests.length;i++)tests[i]=i;
            Bitmap local=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888);
            Canvas scene=new Canvas(local);
            int[] before=new int[14400],after=new int[14400];
            for(int row=0;row<tests.length;row++){
                int id=tests[row],theme=themeFor(id);
                Bitmap image=BatteryArt.portrait(context,theme);
                MascotMotion pose=new MascotMotion(theme);
                if(pose.id!=id||image==null)throw new AssertionError("wrong pet "+id);
                // At a constant 67%, verify the actual renderer changes the face without any gesture.
                if(FaceArt.express(image,id,Mood.PLAY)==image)throw new AssertionError("missing play portrait "+id);
                if(id!=91){
                    LiveFace face=new LiveFace(id);
                    for(int step=0;step<2;step++){
                        local.eraseColor(0);
                        face.draw(scene,image,Mood.PLAY,step==0?0:1.86f,null,0);
                        local.getPixels(step==0?before:after,0,120,0,0,120,120);
                    }
                    if(java.util.Arrays.equals(before,after))throw new AssertionError("static face "+id);
                }
                int best=0;
                for(int k=0;k<4;k++){
                    local.eraseColor(0xff352853);
                    pose.sample(k*430L);
                    pose.wide=pose.tall=1;
                    scene.save();scene.translate(60,60);pen.setColor(Color.WHITE);
                    pose.draw(scene,pen,image,54,54,0);scene.restore();
                    local.getPixels(k==0?before:after,0,120,0,0,120,120);
                    if(k>0){
                        int count=0;
                        for(int q=0;q<before.length;q++)if(before[q]!=after[q])count++;
                        best=Math.max(best,count);
                    }
                    proof.drawBitmap(local,(row%4*4+k)*120,row/4*120,null);
                }
                if(best<40)throw new AssertionError("static joint pose "+id);
            }
            try(FileOutputStream out=new FileOutputStream(new File(dest,"rigs.jpg"))){
                samples.compress(Bitmap.CompressFormat.JPEG,93,out);
            }
            android.util.Log.i("MotionReview","96 joint checks passed");
            for(int n=0;n<frames*6;n++){
                for(int i=0;i<list.length;i++){
                    canvas.save();canvas.translate((i%2)*360,(i/2)*360);canvas.clipRect(0,0,360,360);
                    canvas.translate(180,180);canvas.scale(1.17f,1.17f);canvas.translate(-180,-388.8f);
                    int effect=1+n/frames,at=n%frames;
                    int level=effect==ChargeCue.FULL?100:68;
                    float u=(at>=2&&at<58)?(at-2)/56f:-1;
                    poses[i].perform(clocks[i],n*50L,level,true,effect,u);
                    BatteryLockWallpaper.animate(canvas,art[i],list[i],level,true,false,poses[i],u,360,720,null);
                    canvas.restore();
                }
                try(FileOutputStream file=new FileOutputStream(new File(dest,"frame"+n+".jpg"))){
                    sheet.compress(Bitmap.CompressFormat.JPEG,94,file);
                }
            }
            // Unobstructed motion reel. Render all 96 with the exact production pose clock.
            Paint backdrop=new Paint(Paint.ANTI_ALIAS_FLAG);
            backdrop.setShader(new LinearGradient(0,0,720,1080,0xff100f31,0xff512768,Shader.TileMode.CLAMP));
            Paint tile=new Paint(Paint.ANTI_ALIAS_FLAG);
            tile.setColor(0x19ffffff);
            int fps=24;
            for(int group=0;group<16;group++){
                for(int i=0;i<6;i++){
                    list[i]=themeFor(group*6+i);
                    art[i]=BatteryArt.portrait(context,list[i]);
                    poses[i]=new MascotMotion(list[i]);
                    clocks[i]=new Mood.Timeline();
                }
                for(int n=0;n<3*fps;n++){
                    canvas.drawRect(0,0,720,1080,backdrop);
                    for(int i=0;i<6;i++){
                        canvas.save();canvas.translate(i%2*360,i/2*360);
                        canvas.drawRoundRect(8,8,352,352,54,54,tile);
                        canvas.clipRect(0,0,360,360);
                        MascotMotion m=poses[i];m.perform(clocks[i],1000L*n/fps,67,false);
                        canvas.translate(180+m.x*.51f,183+m.y*.51f);
                        canvas.rotate(m.angle);pen.setColor(Color.WHITE);
                        m.draw(canvas,pen,art[i],134,134,0);canvas.restore();
                    }
                    try(FileOutputStream out=new FileOutputStream(new File(dest,"pet"+(group*3*fps+n)+".jpg"))){
                        sheet.compress(Bitmap.CompressFormat.JPEG,91,out);
                    }
                }
            }
            Bitmap grid=Bitmap.createBitmap(1200,1320,Bitmap.Config.ARGB_8888);
            Canvas tiles=new Canvas(grid);
            int[] check={3,10,22,40,65,88,94,100};
            for(int level:check){
                tiles.drawColor(0xff101020);
                for(int k=0;k<ThemeCatalog.COUNT+ThemeCatalog.NEW_COUNT;k++){
                    int theme=k<24?k:ThemeCatalog.defaultNewTheme(k-24);
                    Bitmap original=BatteryArt.portrait(context,theme);
                    if(original==null)throw new IllegalStateException("Missing pet "+k);
                    tiles.save();tiles.translate(k%10*120,k/10*120);tiles.clipRect(0,0,120,120);
                    tiles.drawBitmap(FaceArt.express(original,FaceArt.index(theme),Mood.of(level,level==94)),null,new RectF(0,0,120,120),new Paint(Paint.FILTER_BITMAP_FLAG));
                    tiles.restore();
                }
                try(FileOutputStream out=new FileOutputStream(new File(dest,"grid"+level+".jpg"))){
                    grid.compress(Bitmap.CompressFormat.JPEG,95,out);
                }
            }
            android.util.Log.i("MotionReview","ready");
        }catch(IOException e){android.util.Log.e("MotionReview","capture failed",e);}
    }
}