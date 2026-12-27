package com.lauraapps.emojibattery;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

final class SeasonArt {
    static final int PHOTO=6,DREAM=15;
    private static final String[] FILES={"","snow","haunt","hearts","reef","sakura","","galaxy","rain","aurora","beach","forest","neon","clouds","volcano","dream","falls","lake","dunes","lavender"};
    // ID 6 belongs to private photos saved by the previous version.
    static final int LAST=19,OPTIONS=18;
    private static final int[] LABELS={R.string.scene_original,R.string.pack_snow,R.string.pack_haunt,
        R.string.pack_hearts,R.string.scene_reef,R.string.scene_sakura,R.string.studio_photo,
        R.string.scene_galaxy,R.string.scene_rain,R.string.scene_aurora,R.string.scene_beach,
        R.string.scene_forest,R.string.scene_neon,R.string.scene_clouds,R.string.scene_volcano,R.string.daily_sky,
        R.string.scene_falls,R.string.scene_lake,R.string.scene_dunes,R.string.scene_lavender};
    static int label(int id){return LABELS[id];}
    static int option(int index){int id=index<PHOTO?index:index+1;return id<DREAM?id:id+1;}
    private static final android.util.LruCache<Integer,Bitmap> cache=new android.util.LruCache<>(3);
    // Active wallpapers may outlive cache eviction as users browse the gallery.
    private static final java.util.Map<Bitmap,Integer> ids=java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    static int selected(Context context){
        DayPlan plan=DayPlan.read(context);
        int slot=plan.current();
        return slot<0?manual(context):available(context,plan.backgrounds[slot]);
    }
    static int manual(Context context){
        return available(context,context.getSharedPreferences("style",0).getInt("season",0));
    }
    static int available(Context context,int id){
        if(id==DREAM)return DailyRewards.read(context).has(4)?DREAM:0;
        if(id==PHOTO){
            java.io.File file=StudioPhoto.file(context,context.getSharedPreferences("style",0).getString("portraitFile",""));
            return file!=null&&file.isFile()?PHOTO:0;
        }
        return id<0||id>LAST?0:id;
    }
    static int identify(Bitmap image){
        if(image==null)return 0;
        Integer id=ids.get(image);
        return id==null?0:id;
    }
    static void release(){cache.evictAll();}
    static Bitmap current(Context context){return load(context,selected(context));}
    static synchronized Bitmap load(Context context,int id){
        if(id==PHOTO)return StudioPhoto.load(context,context.getSharedPreferences("style",0).getString("portraitFile",""));
        if(id<=0||id>LAST)return null;
        Bitmap b=cache.get(id);
        if(b!=null)return b;
        try(java.io.InputStream input=context.getAssets().open("scenes/"+FILES[id]+".webp")){
            b=BitmapFactory.decodeStream(input);
            if(b!=null){ids.put(b,id);cache.put(id,b);}
            return b;
        }catch(java.io.IOException ignored){return null;}
    }
}