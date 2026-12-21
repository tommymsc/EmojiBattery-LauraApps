package com.lauraapps.emojibattery;
public final class BatteryMath {
  private BatteryMath(){}
  public static int percent(int level,int scale){
    if(level<0||scale<=0)return -1;
    return Math.max(0,Math.min(100,Math.round(level*100f/scale)));
  }
  static float fillTop(int percent,float top,float bottom){
    return bottom-(bottom-top)*Math.max(0,Math.min(100,percent))/100f;
  }
  public static int fillColor(int level){
    if(level<0)return 0xFFA2B5DC;
    if(level<=20)return 0xFFFF334E;
    if(level<=40)return 0xFFFF8829;
    if(level<=60)return 0xFFFFD739;
    if(level<=80)return 0xFF9AED50;
    return 0xFF00DA87;
  }
  public static int mood(int value,boolean charging){
    if(charging)return 4;
    if(value<0)return 2;
    if(value<=20)return 0;
    if(value<=45)return 1;
    if(value>=85)return 3;
    return 2;
  }
  /** A different original mascot for each battery state; no system icon changes. */
  public static int automaticTheme(int level,boolean charging,int fallback){
    if(level<0)return Math.max(0,Math.min(23,fallback));
    if(charging)return 1;  // Mochi Dragon
    if(level<=20)return 7; // Sleepy Koala
    if(level<=45)return 9; // Panda Puff
    if(level<80)return 6;  // Mimi Kitten
    return 10;             // Lumi Unicorn
  }
}