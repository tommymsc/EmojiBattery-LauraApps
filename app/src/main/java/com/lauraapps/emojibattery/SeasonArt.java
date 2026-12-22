package com.lauraapps.emojibattery;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

final class SeasonArt {
    private static final String[] FILES={"","snow","haunt","hearts","reef","sakura"};
    private static final android.util.LruCache<Integer,Bitmap> cache=new android.util.LruCache<>(FILES.length-1);
    static int selected(Context context){
        int id=context.getSharedPreferences("style",0).getInt("season",0);
        return id<0||id>=FILES.length?0:id;
    }
    static int identify(Bitmap image){
        if(image==null)return 0;
        for(int i=1;i<FILES.length;i++)if(cache.get(i)==image)return i;
        return 0;
    }
    static Bitmap current(Context context){return load(context,selected(context));}
    static synchronized Bitmap load(Context context,int id){
        if(id<=0||id>=FILES.length)return null;
        Bitmap b=cache.get(id);
        if(b!=null)return b;
        try(java.io.InputStream input=context.getAssets().open("scenes/"+FILES[id]+".webp")){
            b=BitmapFactory.decodeStream(input);
            if(b!=null)cache.put(id,b);
            return b;
        }catch(java.io.IOException ignored){return null;}
    }
}