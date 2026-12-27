package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class BatteryMathTest {
 @Test public void percentageBoundaries(){
  assertEquals(0,BatteryMath.percent(0,100));
  assertEquals(47,BatteryMath.percent(47,100));
  assertEquals(100,BatteryMath.percent(200,100));
  assertEquals(-1,BatteryMath.percent(-1,100));
  assertEquals(-1,BatteryMath.percent(4,0));
 }
 @Test public void moodBoundaries(){
  assertEquals(0,BatteryMath.mood(15,false));
  assertEquals(1,BatteryMath.mood(35,false));
  assertEquals(2,BatteryMath.mood(65,false));
  assertEquals(3,BatteryMath.mood(90,false));
  assertEquals(4,BatteryMath.mood(12,true));
 }
 @Test public void selectedMascotSurvivesPreviewAndCharging(){
  for(int id:new int[]{0,13,83,1000,ThemeCatalog.defaultNewTheme(81),2004,2010})
   for(int level=-1;level<=100;level++)
    for(boolean charging:new boolean[]{true,false})
     assertEquals(id,ThemeCatalog.resolve(null,id,level,charging));
 }
 @Test public void newMascotIdsRemainStable(){
  assertEquals(84,ThemeCatalog.TOTAL);
  for(int old=0;old<84;old++)assertEquals(old,ThemeCatalog.clamp(old));
  assertEquals(1000,ThemeCatalog.newTheme(0,0));
  for(int i=0;i<ThemeCatalog.NEW_COUNT;i++){
   for(int p=0;p<ThemeCatalog.PALETTES;p++){
    int id=ThemeCatalog.newTheme(i,p);
    assertEquals(id,ThemeCatalog.clamp(id));
    assertEquals(i,ThemeCatalog.newIndex(id));
    assertEquals(p,ThemeCatalog.palette(id));
    assertEquals(ThemeCatalog.newTheme(i,6),ThemeCatalog.withPalette(id,6));
    assertEquals("mascots/"+ThemeCatalog.NEW_MASCOTS[i]+".webp",ThemeCatalog.assetName(id));
    assertTrue(ThemeCatalog.gallerySelected(ThemeCatalog.defaultNewTheme(i),id));
   }
  }
 }
}