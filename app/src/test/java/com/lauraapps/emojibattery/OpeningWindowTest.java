package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;

public class OpeningWindowTest {
    @Test public void exactDeadlineAndLateRequests(){
        OpeningWindow w=new OpeningWindow(100);
        assertTrue(w.request(200));
        assertFalse(w.show(8100,true));
        assertFalse(w.show(8200,true));
        assertTrue(w.close());
        assertFalse(w.close());
        assertFalse(new OpeningWindow(100).request(4100));
    }
    @Test public void oneShowBeforeTimeout(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(0));
        assertFalse(w.request(1));
        assertTrue(w.show(3999,true));
        assertFalse(w.waiting());
        assertTrue(w.showing());
        assertFalse(w.show(3999,true));
        assertTrue(w.close());
        assertFalse(w.request(3999));
    }
    @Test public void receivedWhileStillOnCover(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(2000));
        assertTrue(w.show(3900,true));
    }
    @Test public void useLateFillOnlyWhileCoverIsActive(){
        OpeningWindow cold=new OpeningWindow(0);
        assertTrue(cold.request(3500));
        assertTrue(cold.show(7999,true));
        OpeningWindow warm=new OpeningWindow(100,600);
        assertTrue(warm.request(110));
        assertFalse(warm.show(600,true));
    }
    @Test public void cacheHitNeedsNoExtraTime(){
        OpeningWindow w=new OpeningWindow(100);
        assertTrue(w.request(250,false));
        assertEquals(4100,w.deadline());
        assertTrue(w.show(260,true));
    }
    @Test public void slowColdStart(){
        OpeningWindow w=new OpeningWindow(0);
        assertFalse(w.request(4100));
        assertFalse(w.show(4101,true));
        assertFalse(w.show(4102,true));
    }
    @Test public void boundedEvenAfterRecreation(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(3999));
        assertEquals(8000,w.deadline());
        OpeningWindow restored=new OpeningWindow(w.start(),w.deadline());
        assertTrue(restored.request(7000));
        assertFalse(restored.show(8000,true));
        assertEquals(0,restored.remaining(8500));
    }
    @Test public void backgroundAndFailure(){
        OpeningWindow w=new OpeningWindow(120);
        assertTrue(w.request(130));
        assertFalse(w.show(140,false));
        assertTrue(w.close());
        assertFalse(w.show(150,true));
    }
}
