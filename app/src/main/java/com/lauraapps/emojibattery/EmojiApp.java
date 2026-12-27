package com.lauraapps.emojibattery;

/** Drop only reusable cache references. Active wallpaper and widget images may still be in use. */
public final class EmojiApp extends android.app.Application {
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(level>=TRIM_MEMORY_RUNNING_LOW){
            BatteryArt.release();
            FaceArt.release();
            SeasonArt.release();
            StudioPhoto.release();
        }
    }
}
