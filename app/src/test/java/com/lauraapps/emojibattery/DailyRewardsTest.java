package com.lauraapps.emojibattery;
import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;
public class DailyRewardsTest {
    @Test public void sevenDaysSkipAndRestart(){
        DailyRewards r=new DailyRewards(0,Long.MIN_VALUE,0);
        long date=LocalDateTime.of(2026,12,31,23,59).toLocalDate().toEpochDay();
        for(int i=0;i<7;i++){
            assertTrue(r.ready(date));
            assertSame(r,r.claim(i+1,date));
            r=r.claim(i,date);
            assertEquals(i+1,r.count);
            assertSame(r,r.claim(i,date));
            assertSame(r,r.claim(i+1,date));
            assertFalse(r.ready(date-1));
            r=new DailyRewards(r.count,r.last,r.bonuses);
            assertTrue(r.has(i));
            date+=i==2?5:1;
        }
        assertFalse(r.ready(date));assertSame(r,r.claim(7,date));
    }
    @Test public void midnightAndLateAd(){
        long a=LocalDateTime.of(2026,12,31,23,59).toLocalDate().toEpochDay();
        long b=LocalDateTime.of(2027,1,1,0,0).toLocalDate().toEpochDay();
        DailyRewards r=new DailyRewards(1,a,0);
        assertFalse(r.ready(a));assertTrue(r.ready(b));
        assertSame(r,r.bonus(0,false));assertSame(r,r.bonus(1,true));
        r=r.claim(1,b).bonus(0,true);
        assertTrue(r.halo(0));assertFalse(r.halo(1));
        assertSame(r,r.bonus(0,true));assertEquals(2,r.count);assertEquals(b,r.last);
    }
    @Test public void eachBonusIsIndependent(){
        DailyRewards r=new DailyRewards(7,50,0);
        for(int i=6;i>=0;i--){r=r.bonus(i,true);assertSame(r,r.bonus(i,true));}
        assertEquals(127,r.bonuses);
        assertSame(r,r.bonus(7,true));assertSame(r,r.bonus(-1,true));
        for(int i=0;i<7;i++){
            assertEquals(0,DailyArt.pet(ThemeCatalog.withPalette(2004,i)));
            assertEquals(1,DailyArt.pet(ThemeCatalog.withPalette(2010,i)));
        }
    }
}