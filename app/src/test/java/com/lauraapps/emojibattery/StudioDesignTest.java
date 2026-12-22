package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.lauraapps.emojibattery.StudioDesign.*;
public class StudioDesignTest {
    @Test public void draftIsIndependent(){
        StudioDesign a=new StudioDesign(),b=new StudioDesign(a);
        assertTrue(a.same(b));
        b.v[SIZE]=72;b.photo="photo123.jpg";b.v[SOLO]=1;
        assertFalse(a.same(b));assertFalse(a.solo());assertEquals(100,a.v[SIZE]);assertEquals("",a.photo);
    }
    @Test public void cropCoversCanvasAtAllEdges(){
        StudioDesign d=new StudioDesign();
        for(int width:new int[]{200,1080,1920})for(int zoom:new int[]{100,150,300})for(int edge:new int[]{0,50,100}){
            d.v[ZOOM]=zoom;d.v[CROP_X]=edge;d.v[CROP_Y]=100-edge;
            float k=d.cropScale(1000,2200,width,1080);
            float x=k*width-1000,y=k*1080-2200;
            assertTrue(x>=-.01&&y>=-.01);
            assertTrue(d.offset(x,true)<=.01&&d.offset(x,true)+x>=-.01);
            assertTrue(d.offset(y,false)<=.01&&d.offset(y,false)+y>=-.01);
        }
    }
}