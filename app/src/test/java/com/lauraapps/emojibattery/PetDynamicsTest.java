package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;

public class PetDynamicsTest {
    @Test public void gazeTracksThenReleases(){
        for(int id=0;id<96;id++){
            PetDynamics d=new PetDynamics(id);
            d.frame(0,0,Mood.PLAY,1,0);
            d.look(2,-4,0);
            for(int ms=20;ms<=500;ms+=20)d.frame(ms,ms*.001f,Mood.PLAY,1,0);
            assertTrue(d.gazeX>.98f && d.gazeY<-.98f);
            for(int ms=520;ms<=2300;ms+=20)d.frame(ms,ms*.001f,Mood.ASLEEP,.06f,0);
            assertTrue(Math.abs(d.gazeX)<.05f&&Math.abs(d.gazeY)<.05f);
            assertEquals(0,d.reach,0);
        }
    }
    @Test public void reactionsStayBoundedAcrossPowerChanges(){
        java.util.Set<PetDynamics.Style> styles=new java.util.HashSet<>();
        for(int id=0;id<96;id++){
            PetDynamics d=new PetDynamics(id);
            styles.add(d.style);
            int ms=0;
            for(Mood mood:Mood.values()){
                for(int i=0;i<180;i++){
                    ms+=30;
                    d.frame(ms,ms*.001f,mood,1,i<30?1:0);
                    assertTrue(Math.abs(d.tilt)<10&&Math.abs(d.lift)<20);
                    assertTrue(d.reach>=0&&d.reach<=1);
                    assertTrue(Math.abs(d.gazeX)<=1&&Math.abs(d.gazeY)<=1);
                }
            }
        }
        assertEquals(7,styles.size());
    }
    @Test public void dogAndKittenHaveDistinctGreeting(){
        PetDynamics dog=new PetDynamics(27),cat=new PetDynamics(12);
        dog.frame(0,1,Mood.BRIGHT,1,1);cat.frame(0,1,Mood.BRIGHT,1,1);
        assertNotEquals(dog.style,cat.style);
        assertNotEquals(dog.limbTime,cat.limbTime,0);
    }
}
