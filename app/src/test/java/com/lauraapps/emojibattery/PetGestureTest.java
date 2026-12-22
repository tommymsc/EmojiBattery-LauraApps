package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class PetGestureTest {
    @Test public void touchClustersAndCancellation(){
        PetGesture.Chain chain=new PetGesture.Chain();
        assertEquals(PetGesture.HELLO,chain.tap(10,0,0,50,330));
        assertEquals(PetGesture.JUMP,chain.tap(130,4,6,50,330));
        assertEquals(PetGesture.TICKLE,chain.tap(460,5,9,50,330));
        assertEquals(PetGesture.HELLO,chain.tap(791,5,9,50,330));
        assertEquals(PetGesture.HELLO,chain.tap(800,99,9,50,330));
        chain.reset();assertEquals(PetGesture.HELLO,chain.tap(860,99,9,50,330));
    }
    @Test public void coordinates(){
        assertTrue(PetPosition.CENTER.contains(500,1015,1000,2000,false));
        assertFalse(PetPosition.CENTER.contains(500,1350,1000,2000,false));
        assertTrue(PetPosition.CENTER.contains(380,105,760,240,true));
        assertFalse(PetPosition.CENTER.contains(0,105,760,240,true));
        assertEquals(62,new PetPosition(180,0).x,0);
        assertEquals(-48,new PetPosition(180,-300).y,0);
    }
    @Test public void reactionsReleaseAllPets(){
        for(int i=0;i<ThemeCatalog.NEW_COUNT+ThemeCatalog.COUNT;i++){
            MascotMotion m=new MascotMotion(i<24?i:ThemeCatalog.defaultNewTheme(i-24));
            for(PetGesture g:PetGesture.values()){
                for(int level:new int[]{3,10,22,40,65,88,94,100}){
                    Mood.Timeline timer=new Mood.Timeline();
                    m.trigger(g,1,0);
                    for(int t=0;t<g.duration;t+=40){
                        m.perform(timer,t,level,level==94);
                        assertEquals(g,m.action);assertEquals(Mood.of(level,level==94),m.mood);
                        assertTrue(m.wide>.8f&&m.tall>.8f&&m.wide<1.25f&&m.tall<1.25f);
                    }
                    m.perform(timer,g.duration,level,level==94);assertNull(m.action);
                }
            }
        }
    }
}