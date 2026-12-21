package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;

public class OpeningWindowTest {
    @Test public void exactDeadlineAndLateRequests(){
        OpeningWindow w=new OpeningWindow(100);
        assertTrue(w.request(200));
        assertFalse(w.show(12100,true));
        assertFalse(w.show(15000,true));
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
    @Test public void backgroundAndFailure(){
        OpeningWindow w=new OpeningWindow(120);
        assertTrue(w.request(130));
        assertFalse(w.show(140,false));
        assertTrue(w.close());
        assertFalse(w.show(150,true));
    }
}
