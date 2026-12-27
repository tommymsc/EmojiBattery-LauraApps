package com.lauraapps.emojibattery;

import android.content.Context;
import android.content.SharedPreferences;

/** One local profile per character, shared by all its palettes and surfaces. */
final class Friendship {
    private static final int[] MILESTONES={0,1,3,7,14,30};
    final int days;
    final long last;
    final String name;
    Friendship(String name,int days,long last){
        this.name=name;
        this.days=Math.max(0,days);
        this.last=last;
    }
    int level(){
        int level=0;
        while(level+1<MILESTONES.length&&days>=MILESTONES[level+1])level++;
        return level;
    }
    int remaining(){
        int next=level()+1;
        return next<MILESTONES.length?MILESTONES[next]-days:0;
    }
    Friendship play(long date){
        if(date<=last||days==Integer.MAX_VALUE)return this;
        return new Friendship(name,days+1,date);
    }
    static String clean(String raw){
        return raw.replaceAll("[\\p{Cc}\\p{Z}]+"," ")
            .replaceAll("[\\u202A-\\u202E\\u2066-\\u2069]","").trim();
    }
    static String key(int theme){
        int daily=DailyArt.pet(theme),pack=ThemeCatalog.newIndex(theme);
        if(daily>=0)return "daily_"+daily;
        if(pack>=0)return ThemeCatalog.NEW_MASCOTS[pack];
        return "original_"+(theme%ThemeCatalog.SPECIES);
    }
    static SharedPreferences store(Context c){return c.getSharedPreferences("pet_friendship",0);}
    static Friendship read(Context c,int theme){
        SharedPreferences p=store(c);
        String k=key(theme);
        return new Friendship(p.getString(k+"_name",""),p.getInt(k+"_days",0),
                p.getLong(k+"_last",Long.MIN_VALUE));
    }
    static void rename(Context c,int theme,String raw){
        String name=clean(raw);
        store(c).edit().putString(key(theme)+"_name",name.isEmpty()?null:name).apply();
    }
    static synchronized boolean interact(Context c,int theme){
        if(theme<0)return false;
        Friendship before=read(c,theme),after=before.play(DailyRewards.today());
        if(after==before)return false;
        String k=key(theme);
        store(c).edit().putInt(k+"_days",after.days).putLong(k+"_last",after.last).apply();
        return true;
    }
}
