package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** First frame while preparing the gallery and requesting the opening ad. */
final class LaunchView extends View {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF box=new RectF();
    private final long start=SystemClock.elapsedRealtime();
    private final String caption;
    private final Typeface bold=Typeface.create("sans-serif",Typeface.BOLD);
    private Bitmap mascot;
    private Shader sky,light,ribbon;
    private float unit;
    private static final int CYAN=0xff80ecff, GOLD=0xffffdc74;

    LaunchView(Context c){
        super(c);
        caption=c.getString(R.string.launch_caption);
        setContentDescription("Emoji Battery. "+caption);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setClickable(true);
        setFocusableInTouchMode(true);
        setBackgroundColor(0xff101437);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused)invalidate();
    }
    void setPortrait(Bitmap art){mascot=art;invalidate();}
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        unit=Math.min(w/360f,h/530f);
        sky=new LinearGradient(0,0,w,h,new int[]{0xff0c153d,0xff352272,0xff101837},null,Shader.TileMode.CLAMP);
        light=new RadialGradient(0,-54,174,0x996f61fb,0x006f61fb,Shader.TileMode.CLAMP);
        ribbon=new LinearGradient(-105,0,105,0,new int[]{CYAN,0xffce9dff,0xffffaece,GOLD},null,Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas c){
        if(unit<=0)return;
        long elapsed=SystemClock.elapsedRealtime()-start;
        float t=elapsed/1000f, wave=(float)Math.sin(3.6*t);
        float progress=.5f+.5f*(float)Math.sin(t*2.4);
        ink.setStyle(Paint.Style.FILL);
        ink.setShader(sky);
        c.drawRect(0,0,getWidth(),getHeight(),ink);
        c.save();
        c.translate(getWidth()*.5f,getHeight()*.5f);
        c.scale(unit,unit);
        ink.setShader(light);
        c.drawCircle(0,-54,174,ink);
        ink.setShader(null);
        ink.setColor(0x25ffffff);
        c.drawCircle(0,-54,107+wave*3,ink);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setStrokeWidth(2);
        box.set(-112,-166,112,58);
        ink.setShader(ribbon);
        for(int i=0;i<3;i++)c.drawArc(box,55*t+120*i,74,false,ink);
        ink.setShader(null);
        ink.setStyle(Paint.Style.FILL);
        for(int i=0;i<12;i++){
            double angle=i*Math.PI/6+t*.16;
            float rad=130+12*(i%3);
            float x=rad*(float)Math.cos(angle), y=-54+rad*.9f*(float)Math.sin(angle);
            ink.setColor(i%2==0?GOLD:CYAN);
            c.drawCircle(x,y,2.1f+(float)Math.sin(t*3+i),ink);
        }
        if(mascot!=null){
            float s=183f/Math.max(mascot.getWidth(),mascot.getHeight());
            float dx=mascot.getWidth()*s/2,dy=mascot.getHeight()*s/2;
            float mid=-54+wave*5;
            box.set(-dx,mid-dy,dx,mid+dy);
            ink.setColor(Color.WHITE);
            c.drawBitmap(mascot,null,box,ink);
        }
        ink.setColor(Color.WHITE);
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(bold);
        ink.setTextSize(31);
        c.drawText("Emoji Battery",0,118,ink);
        ink.setColor(0xffd5d3ff);
        ink.setTextSize(14);
        ink.setTypeface(Typeface.DEFAULT);
        c.drawText(caption,0,146,ink);
        ink.setColor(0x35ffffff);
        c.drawRoundRect(-105,169,105,177,4,4,ink);
        ink.setShader(ribbon);
        c.drawRoundRect(-105+148*progress,169,-43+148*progress,177,4,4,ink);
        ink.setShader(null);
        c.restore();
        if(isShown() && hasWindowFocus())postInvalidateDelayed(50);
    }
}
