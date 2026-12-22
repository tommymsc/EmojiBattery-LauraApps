package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class WidgetDesignTest {
    @Test public void clockReplacesDuplicateAndRestoresPreviousOptions(){
        for(int i=0;i<3;i++){
            WidgetDesign d=new WidgetDesign(i);
            assertTrue(d.showClock(true));
            assertEquals(i==2,d.showClock(false));
            assertEquals(i==2,d.showDate());
            d.clock=false;d.date=true;
            assertTrue(d.showClock(true));assertFalse(d.showClock(false));
            assertEquals(i!=0,d.showDate());
        }
    }
    @Test public void alphaRange(){
        WidgetDesign d=new WidgetDesign(1);
        assertEquals(255,d.opacity());
        d.transparency=50;assertEquals(127,d.opacity());
        d.transparency=100;assertEquals(0,d.opacity());
    }
}