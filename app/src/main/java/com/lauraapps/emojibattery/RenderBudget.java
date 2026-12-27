package com.lauraapps.emojibattery;

/** Milliseconds between draws. Interactive feedback uses the next display frame. */
final class RenderBudget {
    static int interval(boolean reacting,boolean compact){
        return reacting?0:compact?41:32;
    }
    static boolean near(int top,int bottom,int scroll,int height,int margin){
        return height>0 && bottom>=scroll-margin && top<=scroll+height+margin;
    }
}
