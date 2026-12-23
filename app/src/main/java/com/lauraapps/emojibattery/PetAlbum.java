package com.lauraapps.emojibattery;

import android.content.Context;
import android.content.SharedPreferences;

/** IDs are gallery entries, independent of the active palette and automatic battery mode. */
final class PetAlbum {
    static final int[] START={0,12,24,38,45,51,58,64,71,77,84,91,94,97,100,103,106};
    static final int GROUPS=16,FREE=12,TOTAL=106,FAVORITES=17;
    static final int[] TITLES={R.string.filter_signature,R.string.filter_pastel,R.string.filter_cats,
        R.string.filter_dogs,R.string.filter_bears,R.string.filter_fruits,R.string.filter_fantasy,
        R.string.filter_food,R.string.filter_aquatic,R.string.filter_space,R.string.filter_emotions,
        R.string.filter_nature,R.string.pack_snow,R.string.pack_haunt,R.string.pack_hearts,R.string.pack_royal};
    static final int[] LABELS={R.string.tier_common,R.string.tier_special,R.string.tier_rare,
        R.string.tier_epic,R.string.tier_legend,R.string.tier_myth};
    static final int[] COLORS={0xffe0e3ff,0xff73f6c5,0xff80dfff,0xffe1acff,0xffffdd77,0xffffa9cf};
    static final int[] EDGE={0xff79edff,0xffffa5d9,0xffffcf77,0xffa5eaff,0xffedc59a,0xffb3fa5e,0xffbb99ff,0xffff8173,
         0xff2de5f5,0xff8cbbff,0xffff6eb9,0xff75ffc6,0xff93ffff,0xffffa344,0xffff3270,0xffffce44};
    static final int[] GLEAM={0xff8971ff,0xff9ce9fb,0xffff699d,0xff28d694,0xffff7f43,0xffff506b,0xffff67ef,0xffffea72,
         0xff197bfe,0xff9843fc,0xffbe49ff,0xff08ae73,0xffed3755,0xff9d43f2,0xffffceee,0xffff783d};
    static int group(int id){
        if(id<0||id>=TOTAL)throw new IllegalArgumentException("Invalid design");
        int g=0;while(id>=START[g+1])g++;return g;
    }
    static int size(int g){return START[g+1]-START[g];}
    static int rarity(int id){
        int g=group(id),k=id-START[g];
        if(g==15)return 5;
        if(g>=FREE)return k==2?5:4;
        if(k==size(g)-1)return g>=6?4:3;
        if(k==size(g)-2)return g>=6?3:2;
        return Math.min(2,(g>=6?1:0)+k%3);
    }
    static int index(int theme){
        int n=ThemeCatalog.newIndex(theme);
        return n>=0?ThemeCatalog.COUNT+n:theme<ThemeCatalog.COUNT?theme:theme%ThemeCatalog.SPECIES;
    }
    static boolean accessible(Context c,int id){
        return PremiumPacks.owned(c,PremiumPacks.pack(id-ThemeCatalog.COUNT));
    }
    private static SharedPreferences data(Context c){return c.getSharedPreferences("pet_album",0);}
    static boolean favorite(Context c,int id){return data(c).getBoolean("favorite_"+id,false);}
    static boolean toggle(Context c,int id){
        boolean value=!favorite(c,id);
        data(c).edit().putBoolean("favorite_"+id,value).apply();return value;
    }
    static boolean seen(Context c,int id){return data(c).getBoolean("seen_"+id,false);}
    static int progress(Context c,int g){
        int n=0;
        for(int i=START[g];i<START[g+1];i++)if(seen(c,i))n++;
        return n;
    }
    static boolean earned(Context c,int g){
        return g>=0&&g<GROUPS&&data(c).getBoolean("earned_"+g,false);
    }
    static synchronized boolean collect(Context c,int id){
        int g=group(id);
        if(!accessible(c,id)||seen(c,id))return false;
        boolean award=progress(c,g)+1==size(g)&&!earned(c,g);
        SharedPreferences.Editor e=data(c).edit().putBoolean("seen_"+id,true);
        if(award)e.putBoolean("earned_"+g,true);
        e.apply();return award;
    }
    static void migrate(Context c){
        if(data(c).getBoolean("initialized",false))return;
        if(DailyArt.pet(ThemeCatalog.load(c))<0&&c.getSharedPreferences("style",0).contains("theme"))collect(c,index(ThemeCatalog.load(c)));
        data(c).edit().putBoolean("initialized",true).apply();
    }
}