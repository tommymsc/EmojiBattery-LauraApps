package com.lauraapps.emojibattery;
import android.graphics.*;
import java.io.*;

final class LandscapeReview {
    static void render(android.content.Context ctx){
        File dir=new File(ctx.getFilesDir(),"worlds");
        if(!dir.isDirectory()&&!dir.mkdirs())return;
        Bitmap result=Bitmap.createBitmap(720,1440,Bitmap.Config.ARGB_8888);
        Canvas board=new Canvas(result);
        Bitmap pet=BatteryArt.portrait(ctx,0);
        Bitmap probe=Bitmap.createBitmap(300,600,Bitmap.Config.ARGB_8888);
        Canvas surface=new Canvas(probe);
        Atmosphere weather=new Atmosphere();
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        try{
            for(int id=1;id<=SeasonArt.LAST;id++){
                if(id==SeasonArt.PHOTO)continue;
                Bitmap bg=SeasonArt.load(ctx,id);
                if(bg==null||SeasonArt.identify(bg)!=id)throw new AssertionError("Missing "+id);
                int[][] pixels=new int[2][300*600];
                for(int j=0;j<2;j++){
                    probe.eraseColor(0xff13234b);
                    surface.save();surface.scale(.3f,.3f);
                    weather.paint(surface,p,2000,id,j*1.25f);surface.restore();
                    probe.getPixels(pixels[j],0,300,0,0,300,600);
                }
                if(java.util.Arrays.equals(pixels[0],pixels[1]))throw new AssertionError("Frozen "+id);
            }
            for(int group=0;group<3;group++){
                Bitmap[] backgrounds=new Bitmap[4];
                MascotMotion[] pets=new MascotMotion[4];
                Mood.Timeline[] clock=new Mood.Timeline[4];
                for(int i=0;i<4;i++){
                    backgrounds[i]=SeasonArt.load(ctx,(group==2?16+i:7+group*4+i));
                    pets[i]=new MascotMotion(0);clock[i]=new Mood.Timeline();
                }
                for(int n=-1;n<96;n++){
                    for(int i=0;i<4;i++){
                        if(SeasonArt.identify(backgrounds[i])!=(group==2?16+i:7+group*4+i))throw new AssertionError("Eviction");
                        board.save();board.translate(i%2*360,i/2*720);board.clipRect(0,0,360,720);
                        pets[i].perform(clock[i],n*50L,48,false,ChargeCue.OFF,-1);
                        pets[i].seconds=n*.05f;
                        BatteryLockWallpaper.animate(board,pet,0,48,false,false,n<0?null:pets[i],-1,360,720,backgrounds[i]);
                        board.restore();
                    }
                    try(FileOutputStream out=new FileOutputStream(new File(dir,"group"+group+"_"+n+".jpg"))){
                        result.compress(Bitmap.CompressFormat.JPEG,94,out);
                    }
                }
            }
            android.util.Log.i("Worlds","ready");
        }catch(IOException error){android.util.Log.e("Worlds","failed",error);}
    }
}