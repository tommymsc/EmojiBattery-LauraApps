package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;

public class RenderBudgetTest {
    @Test public void onlyVisibleRowsAndBuffer(){
        assertFalse(RenderBudget.near(0,200,0,0,220));
        assertFalse(RenderBudget.near(0,200,500,800,220));
        assertTrue(RenderBudget.near(400,600,500,800,220));
        assertTrue(RenderBudget.near(1400,1600,500,800,220));
        assertFalse(RenderBudget.near(1600,1800,500,800,220));
    }
    @Test public void interactionGetsNextFrame(){
        assertEquals(0,RenderBudget.interval(true,true));
        assertEquals(0,RenderBudget.interval(true,false));
        assertTrue(RenderBudget.interval(false,true)>RenderBudget.interval(false,false));
        assertTrue(RenderBudget.interval(false,false)>=30);
    }
}
