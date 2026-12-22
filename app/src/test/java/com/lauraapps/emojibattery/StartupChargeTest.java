package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class StartupChargeTest {
 @Test public void slowNetwork(){StartupCharge m=new StartupCharge();int last=0;
    for(int t=0;t<27000;t+=16){int n=m.tick(t,true);assertTrue(n>=last&&n<100);last=n;}
    m.complete();m.tick(27000,true);assertEquals(100,m.tick(27420,true));}
 @Test public void readyBeforeDraw(){StartupCharge m=new StartupCharge();m.complete();
    assertEquals(0,m.tick(10,true));assertTrue(m.tick(1110,true)<100);assertEquals(100,m.tick(1530,true));}
 @Test public void reducedMotion(){StartupCharge m=new StartupCharge();assertEquals(0,m.tick(20,false));m.complete();assertEquals(100,m.tick(21,false));}
}