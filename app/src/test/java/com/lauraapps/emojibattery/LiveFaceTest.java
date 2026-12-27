package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class LiveFaceTest {
    @Test public void naturalCadence(){
        for(int id=0;id<96;id++){
            int peaks=0;
            for(int i=0;i<600;i++){
                float value=LiveFace.blink(i/60f,id);
                assertTrue(value>=0&&value<=1);
                if(value>.95f)peaks++;
            }
            assertTrue(peaks>=4&&peaks<60);
        }
    }
}
