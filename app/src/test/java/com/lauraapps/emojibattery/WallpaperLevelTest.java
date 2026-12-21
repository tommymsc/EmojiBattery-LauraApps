package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
public class WallpaperLevelTest {
    @Test public void tracksRealLevelAndThresholds(){
        int[] colors={0xFFFF334E,0xFFFF8829,0xFFFFD739,0xFF9AED50,0xFF00DA87};
        for(int level=0;level<=100;level++){
            assertEquals(365-7.3f*level,BatteryMath.fillTop(level,-365,365),0.001f);
            assertEquals(colors[Math.max(0,(level-1)/20)],BatteryMath.fillColor(level));
        }
    }
}
