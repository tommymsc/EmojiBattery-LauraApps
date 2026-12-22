package com.lauraapps.emojibattery;
import android.graphics.*;
import java.io.*;

/** Debug emulator capture. Triggered only by a marker in private app storage. */
final class MotionReview {
    static void render(android.content.Context context){
        int[] list={0,48,44,73,4,78};
        Bitmap[] art=new Bitmap[list.length];
        MascotMotion[] poses=new MascotMotion[list.length];
        for(int i=0;i<list.length;i++){
            if(i>0)list[i]=ThemeCatalog.defaultNewTheme(list[i]);
            art[i]=BatteryArt.portrait(context,list[i]);poses[i]=new MascotMotion(list[i]);
        }
        Bitmap sheet=Bitmap.createBitmap(720,1080,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(sheet);
        File dest=new File(context.getFilesDir(),"review");
        if(!dest.isDirectory()&&!dest.mkdirs())return;
        try{
            for(int n=0;n<144;n++){
                for(int i=0;i<list.length;i++){
                    canvas.save();canvas.translate((i%2)*360,(i/2)*360);canvas.clipRect(0,0,360,360);
                    canvas.translate(180,180);canvas.scale(1.17f,1.17f);canvas.translate(-180,-388.8f);
                    poses[i].sample(n*1000L/24);
                    BatteryLockWallpaper.animate(canvas,art[i],list[i],64,true,false,poses[i],-1,360,720,null);
                    canvas.restore();
                }
                try(FileOutputStream file=new FileOutputStream(new File(dest,"frame"+n+".jpg"))){
                    sheet.compress(Bitmap.CompressFormat.JPEG,94,file);
                }
            }
            android.util.Log.i("MotionReview","ready");
        }catch(IOException e){android.util.Log.e("MotionReview","capture failed",e);}
    }
}