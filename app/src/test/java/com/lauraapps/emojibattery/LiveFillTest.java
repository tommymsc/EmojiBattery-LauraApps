package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class LiveFillTest {
    @Test public void followsChargeAndDischarge(){
        for(int step=0;step<=200;step++){
            int percent=100-Math.abs(step-100);
            int level=BatteryMath.percent(percent*2,200);
            assertEquals(365f-7.3f*percent,BatteryMath.fillTop(level,-365f,365f),0.001f);
        }
    }
}
