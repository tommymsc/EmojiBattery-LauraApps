package com.lauraapps.emojibattery;

import android.content.Context;
final class PremiumPacks {
    static final int FIRST=70, COUNT=4, SIZE=3;
    static int pack(int index){return index<FIRST||index>=FIRST+SIZE*COUNT?-1:(index-FIRST)/SIZE;}
    static boolean owned(Context context,int pack){
        return pack==-1 || context.getSharedPreferences("packs",0).getBoolean("owned_"+pack,false);
    }
    static void grant(Context context,int pack){
        if(pack>=0&&pack<COUNT)context.getSharedPreferences("packs",0).edit().putBoolean("owned_"+pack,true).apply();
    }
}
