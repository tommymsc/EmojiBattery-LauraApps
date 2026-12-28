package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;

public class OpeningWindowTest {
    @Test public void exactDeadlineAndLateRequests(){
        OpeningWindow w=new OpeningWindow(100);
        assertTrue(w.request(200));
        assertFalse(w.show(4100,true));
        assertFalse(w.show(4200,true));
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
    @Test public void slowColdStart(){
        OpeningWindow w=new OpeningWindow(0);
        assertFalse(w.request(4100));
        assertFalse(w.show(4101,true));
        assertFalse(w.show(4102,true));
    }
    @Test public void boundedEvenAfterRecreation(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(3999));
        assertEquals(4000,w.deadline());
        OpeningWindow restored=new OpeningWindow(w.start(),w.deadline());
        assertTrue(restored.request(3999));
        assertFalse(restored.show(4000,true));
        assertEquals(0,restored.remaining(4500));
    }
    @Test public void backgroundAndFailure(){
        OpeningWindow w=new OpeningWindow(120);
        assertTrue(w.request(130));
        assertFalse(w.show(140,false));
        assertTrue(w.close());
        assertFalse(w.show(150,true));
    }
}
