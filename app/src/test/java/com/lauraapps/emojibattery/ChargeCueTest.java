package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;
public class ChargeCueTest {
    @Test public void stickyBatteryDoesNotTriggerOrRestart(){
        ChargeCue s=new ChargeCue();
        assertFalse(s.update(0,true,66,2,true));
        assertFalse(s.update(500,false,66,2,true));
        assertTrue(s.update(1000,true,67,2,true));
        assertEquals(2,s.type);
        assertFalse(s.update(1100,true,67,2,true));
        assertFalse(s.update(2400,true,68,2,true));
        assertEquals(.5f,s.at(2400),.001f);
        assertEquals(-1,s.at(3800),0);
        assertFalse(s.update(9000,true,99,2,true));
        assertTrue(s.update(9200,true,100,2,true));
        assertEquals(6,s.type);
        assertFalse(s.update(9400,true,100,2,true));
        assertFalse(s.update(9500,false,100,2,true));
        assertEquals(-1,s.at(9600),0);
        assertTrue(s.update(9700,true,100,2,true));assertEquals(2,s.type);
    }
    @Test public void previewCannotChangeRealClock(){
        ChargeCue live=new ChargeCue(),demo=new ChargeCue();
        live.update(0,false,60,1,true);live.update(50,true,60,1,true);
        for(int id=0;id<=6;id++){demo.play(200,id);assertEquals(id,demo.type);}
        assertEquals(1,live.type);assertEquals(.5f,live.at(1450),.001f);
        assertFalse(live.update(1460,true,60,4,true));assertEquals(-1,live.at(1500),0);
    }
    @Test public void offAndCompletionAreIndependent(){
        for(int chosen=0;chosen<=5;chosen++)for(boolean enabled:new boolean[]{false,true}){
            ChargeCue s=new ChargeCue();
            assertFalse(s.update(10,false,98,chosen,enabled));
            assertEquals(chosen!=0,s.update(20,true,99,chosen,enabled));
            assertEquals(chosen,s.type);
            assertEquals(enabled,s.update(40,true,100,chosen,enabled));
            assertEquals(enabled?6:chosen,s.type);
            assertFalse(s.update(41,true,100,chosen,enabled));
        }
    }
    @Test public void everyPetReturnsToIdle(){
        for(int i=0;i<ThemeCatalog.COUNT+ThemeCatalog.NEW_COUNT;i++){
            MascotMotion pet=new MascotMotion(i<24?i:ThemeCatalog.defaultNewTheme(i-24));
            for(int fx=1;fx<=6;fx++){
                Mood.Timeline time=new Mood.Timeline();
                for(int frame=0;frame<70;frame++){
                    pet.perform(time,frame*40,fx==6?100:66,true,fx,frame/70f);
                    assertEquals(fx,pet.effect);
                    assertTrue(pet.tall>.69&&pet.wide>.69&&pet.tall<1.29&&pet.wide<1.29);
                }
                pet.perform(time,2800,65,true,fx,-1);assertEquals(0,pet.effect);assertEquals(-1,pet.burst,0);
            }
        }
    }
}