package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;

public class OpeningWindowTest {
    @Test public void exactDeadlineAndLateRequests(){
        OpeningWindow w=new OpeningWindow(100);
        assertTrue(w.request(200));
        assertFalse(w.show(27100,true));
        assertFalse(w.show(28000,true));
        assertTrue(w.close());
        assertFalse(w.close());
        assertFalse(new OpeningWindow(100).request(12100));
    }
    @Test public void oneShowBeforeTimeout(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(0));
        assertFalse(w.request(1));
        assertTrue(w.show(11999,true));
        assertFalse(w.waiting());
        assertTrue(w.showing());
        assertFalse(w.show(11999,true));
        assertTrue(w.close());
        assertFalse(w.request(11999));
    }
    @Test public void receivedWhileStillOnCover(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(6762));
        assertTrue(w.show(24834,true));
    }
    @Test public void slowColdStart(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(6800));
        assertTrue(w.show(20828,true));
        assertFalse(w.show(20829,true));
    }
    @Test public void boundedEvenAfterRecreation(){
        OpeningWindow w=new OpeningWindow(0);
        assertTrue(w.request(11999));
        assertEquals(27000,w.deadline());
        OpeningWindow restored=new OpeningWindow(w.start(),w.deadline());
        assertTrue(restored.request(25000));
        assertFalse(restored.show(27000,true));
        assertEquals(0,restored.remaining(27500));
    }
    @Test public void backgroundAndFailure(){
        OpeningWindow w=new OpeningWindow(120);
        assertTrue(w.request(130));
        assertFalse(w.show(140,false));
        assertTrue(w.close());
        assertFalse(w.show(150,true));
    }
}
