package com.lauraapps.emojibattery;

import android.content.*;
import java.time.LocalDate;

/** The local calendar advances once on a strictly later date. No missed-day penalty. */
final class DailyRewards {
    static final int DAYS=7;
    static final int[] LABELS={R.string.daily_color,R.string.daily_stars,R.string.daily_blue,R.string.daily_frame,
        R.string.daily_sky,R.string.daily_dance,R.string.daily_gold};
    static final int[] COLORS={0xff64ffdf,0xfffee677,0xff7cdcff,0xffff92bc,0xffb898ff,0xffff995d,0xffffcf40};
    final int count,bonuses;
    final long last;
    DailyRewards(int count,long last,int bonuses){
        this.count=Math.max(0,Math.min(DAYS,count));this.last=last;
        this.bonuses=bonuses&((1<<this.count)-1);
    }
    static long today(){return LocalDate.now().toEpochDay();}
    static DailyRewards read(Context c){
        SharedPreferences p=c.getSharedPreferences("daily_rewards",0);
        return new DailyRewards(p.getInt("count",0),p.getLong("last",Long.MIN_VALUE),p.getInt("halos",0));
    }
    boolean ready(long date){return count<DAYS&&date>last;}
    boolean has(int i){return i>=0&&i<count;}
    boolean halo(int i){return has(i)&&(bonuses&(1<<i))!=0;}
    DailyRewards claim(int i,long date){
        return i==count&&ready(date)?new DailyRewards(count+1,date,bonuses):this;
    }
    DailyRewards bonus(int i,boolean earned){
        return earned&&has(i)&&!halo(i)?new DailyRewards(count,last,bonuses|(1<<i)):this;
    }
    private void save(Context c){
        c.getSharedPreferences("daily_rewards",0).edit().putInt("count",count)
            .putLong("last",last).putInt("halos",bonuses).apply();
    }
    static synchronized boolean collect(Context c,int i){
        DailyRewards before=read(c),after=before.claim(i,today());
        if(after==before)return false;
        after.save(c);return true;
    }
    static synchronized boolean grantHalo(Context c,int i){
        DailyRewards before=read(c),after=before.bonus(i,true);
        if(after==before)return false;
        after.save(c);return true;
    }
    static boolean active(Context c,int i){
        SharedPreferences p=c.getSharedPreferences("style",0);
        switch(i){
            case 0:return p.getBoolean("mintSky",false)&&SeasonArt.selected(c)==0;
            case 1:return p.getBoolean("fireflies",false);
            case 2:case 6:return !ThemeCatalog.isAuto(c)&&DailyArt.pet(ThemeCatalog.load(c))==(i==2?0:1);
            case 3:return p.getInt("albumFrame",0)==17&&p.getInt("studio6",1)==1&&p.getInt("studio7",0)==0;
            case 4:return SeasonArt.selected(c)==SeasonArt.DREAM;
            case 5:return p.getBoolean("happyDance",false);
            default:return false;
        }
    }
    static void apply(Context c,int i,boolean halo){
        DailyRewards state=read(c);
        if(!state.has(i))return;
        SharedPreferences p=c.getSharedPreferences("style",0);
        SharedPreferences.Editor e=p.edit();
        if(halo){
            if(!state.halo(i))return;
            e.putInt("halo",p.getInt("halo",0)==i+1?0:i+1);
        }else{
            boolean on=active(c,i);
            switch(i){
                case 0:e.putBoolean("mintSky",!on).putInt("season",0).putBoolean("useSchedule",false);break;
                case 1:e.putBoolean("fireflies",!on);break;
                case 2:case 6:e.putInt("theme",i==2?2004:2010).putBoolean("auto_mode",false);break;
                case 3:e.putInt("albumFrame",on?0:17).putInt("studio6",1).putInt("studio7",0);break;
                case 4:e.putInt("season",on?0:SeasonArt.DREAM).putBoolean("useSchedule",false);break;
                case 5:e.putBoolean("happyDance",!on);break;
                default:return;
            }
        }
        e.apply();
    }
}