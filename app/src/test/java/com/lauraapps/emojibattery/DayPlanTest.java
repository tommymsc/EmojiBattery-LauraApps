package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class DayPlanTest {
    @Test public void everyMinuteAndBoundaries(){
        DayPlan d=new DayPlan();
        assertTrue(d.valid());assertEquals(-1,d.current());
        for(int m=0;m<1440;m++){
            assertEquals(m<360?3:m<720?0:m<1140?1:2,d.at(m));
        }
        d.starts[3]=85;
        assertTrue(d.valid());assertEquals(2,d.at(0));assertEquals(2,d.at(84));assertEquals(3,d.at(85));
        d.starts[3]=1400;
        assertTrue(d.valid());assertEquals(3,d.at(0));assertEquals(3,d.at(1439));
    }
    @Test public void invalidSchedules(){
        DayPlan d=new DayPlan();
        for(int invalid:new int[]{-1,360,1140,1199,1440}){
            d.starts[1]=invalid;assertFalse(d.valid());
        }
    }
    @Test public void chargingTemporarilyPreemptsSleep(){
        assertEquals(Mood.BRIGHT,DayPlan.mood(0,90,false,false));
        assertEquals(Mood.PLAY,DayPlan.mood(1,90,false,false));
        assertEquals(Mood.REST,DayPlan.mood(2,90,false,false));
        assertEquals(Mood.ASLEEP,DayPlan.mood(3,90,false,false));
        assertEquals(Mood.CHARGE,DayPlan.mood(3,90,true,true));
        assertEquals(Mood.ASLEEP,DayPlan.mood(3,90,true,false));
        assertEquals(Mood.FULL,DayPlan.mood(3,100,true,true));
        assertEquals(Mood.SAD,DayPlan.mood(1,15,true,false));
        assertEquals(Mood.ASLEEP,DayPlan.mood(1,3,false,false));
        for(int n=0;n<=100;n++){
            assertEquals(Mood.of(n,true),DayPlan.mood(-1,n,true,false));
            assertEquals(n<=15,DayPlan.low(n));
        }
    }
}