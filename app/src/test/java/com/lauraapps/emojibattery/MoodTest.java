package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class MoodTest {
    @Test public void boundariesBothWays(){
        for(int n=0;n<=200;n++){
            int level=100-Math.abs(n-100);
            int expected=level<=4?0:level<=14?1:level<=29?2:level<=49?3:level<=79?4:level<=99?5:6;
            assertEquals(expected,Mood.of(level,false).ordinal());
            assertEquals(level==100?Mood.FULL:Mood.CHARGE,Mood.of(level,true));
        }
        assertEquals(Mood.PLAY,Mood.of(-1,false));
    }
    @Test public void fullIsOneShot(){
        Mood.Timeline t=new Mood.Timeline();
        t.tick(0,Mood.CHARGE);assertEquals(-1,t.celebration,0);
        t.tick(200,Mood.FULL);assertEquals(0,t.celebration,0);
        t.tick(2700,Mood.FULL);assertEquals(-1,t.celebration,0);
        t.tick(3000,Mood.FULL);assertEquals(-1,t.celebration,0);
        t.tick(3200,Mood.BRIGHT);t.tick(3500,Mood.FULL);assertEquals(0,t.celebration,0);
    }
    @Test public void allDesigns(){
        for(int i=0;i<ThemeCatalog.COUNT+ThemeCatalog.NEW_COUNT;i++){
            int theme=i<24?i:ThemeCatalog.defaultNewTheme(i-24);
            MascotMotion m=new MascotMotion(theme);
            assertEquals(m.id,FaceArt.index(theme));
            int[] a=FaceArt.marks(m.id);
            assertTrue(a[2]>a[0]&&a[6]>=0);
            for(int v:a)assertTrue(v>=0&&v<128);
            Mood.Timeline t=new Mood.Timeline();
            for(int f=0;f<630;f++){
                m.perform(t,40L*f,Math.min(f/5,100),f>=525);
                assertTrue(Math.abs(m.x)<=70&&m.y>=-90&&m.y<=35&&Math.abs(m.angle)<=22);
                assertTrue(m.wide>.86&&m.tall>.86&&m.tall<=1.15);
            }
        }
    }
}