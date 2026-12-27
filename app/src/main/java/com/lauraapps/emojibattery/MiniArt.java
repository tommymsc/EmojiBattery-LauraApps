package com.lauraapps.emojibattery;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.os.SystemClock;

/** Same tiny composition in setup and in the non-focusable window. */
final class MiniArt extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path curve=new Path();
    private final android.os.PowerManager power;
    private Bitmap art;
    private int id,theme=-1;
    private MascotMotion pose;
    private Mood.Timeline clock;
    private BatteryState battery;
    private final long start=SystemClock.uptimeMillis();
    MiniArt(Context c){
        super(c);power=c.getSystemService(android.os.PowerManager.class);
        update();
    }
    void update(){
        Context c=getContext();
        battery=BatteryState.read(c);
        int next=ThemeCatalog.resolve(c,ThemeCatalog.load(c),battery.percent,battery.charging);
        if(theme!=next||art==null){
            theme=next;art=BatteryArt.portrait(c,next);id=FaceArt.index(next);
            pose=new MascotMotion(theme);clock=new Mood.Timeline();
        }
        setContentDescription("Emoji Battery "+(battery.percent<0?"":battery.percent+"%"));
        invalidate();
    }
    private void grip(Canvas c,int side,float bob){
        c.save();c.scale(side,1);
        boolean tentacle=id==60||id==61;
        boolean fin=id==59||id==62||id==63||id==64;
        boolean wing=id==5||id==6||id==49||id==50||id==51||id==84||id==85||id==89||id==91||id==93;
        boolean leaf=id==11||id>=39&&id<=45||id==80;
        int color=tentacle?0xffff8acb:fin?0xff7de5ff:wing?0xff82baff:leaf?0xff8be699:
                id==8||id==12||id==88?0xffffbddb:id==1||id==9||id==24||id==35?0xff574770:0xfffff3ed;
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        curve.rewind();curve.moveTo(18,4+bob);
        if(tentacle)curve.cubicTo(38,3,36,30,24,22);
        else curve.quadTo(31,4+bob,23,13);
        p.setStrokeWidth(10);p.setColor(0xff452950);c.drawPath(curve,p);
        p.setStrokeWidth(7);p.setColor(color);c.drawPath(curve,p);
        p.setStyle(Paint.Style.FILL);
        if(tentacle){
            p.setColor(0xffffdaed);
            c.drawCircle(30,16,1.35f,p);c.drawCircle(28,21,1.2f,p);c.drawCircle(24,22,1,p);
        }else if(wing||fin||leaf){
            c.translate(24,10);
            curve.rewind();curve.moveTo(1,-6);
            if(wing){
                curve.cubicTo(-9,-5,-10,9,-6,6);curve.quadTo(-4,13,-1,7);
                curve.quadTo(6,13,5,0);
            }else if(fin){
                curve.quadTo(-6,-3,-8,10);curve.quadTo(6,7,5,-2);
            }else{
                curve.cubicTo(-8,-5,-8,4,-4,11);curve.cubicTo(5,6,8,-3,1,-6);
            }
            curve.close();p.setStyle(Paint.Style.STROKE);p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(2.8f);p.setColor(0xff452950);c.drawPath(curve,p);
            p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(curve,p);
            p.setColor(0x99552358);p.setStrokeWidth(1.2f);c.drawLine(1,-2,-3,5,p);
        }else{
            c.translate(22,12);c.rotate(10);
            float h=6;
            p.setColor(0xff452950);c.drawOval(-7,-h,7,h,p);
            p.setColor(color);c.drawOval(-5.5f,-h+1.4f,5.5f,h-1.4f,p);
            p.setStrokeWidth(1.2f);p.setColor(0x99552358);
            c.drawLine(-2,2,-2,4,p);c.drawLine(1,2,1,4,p);
            p.setColor(0xddffffff);c.drawOval(-4,-4,0,-1,p);
        }
        c.restore();
    }
    @Override protected void onDraw(Canvas c){
        if(art==null||!isShown())return;
        long now=SystemClock.uptimeMillis()-start;
        boolean active=android.animation.ValueAnimator.areAnimatorsEnabled()&&!power.isPowerSaveMode();
        float bob=active?1.6f*(float)Math.sin(now*.003):0;
        c.save();c.scale(getWidth()/80f,getHeight()/88f);c.translate(40,50);
        p.setColor(Color.WHITE);
        if(active){
            pose.perform(clock,now,battery.percent,battery.charging);
            pose.draw(c,p,art,31,31,-17+bob);
        }else c.drawBitmap(FaceArt.express(art,id,Mood.of(battery.percent,battery.charging)),null,new RectF(-31,-48,31,14),p);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff101328);
        c.drawRoundRect(-29,8,29,35,8,8,p);c.drawRoundRect(28,17,33,26,2,2,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(Color.WHITE);
        c.drawRoundRect(-29,8,29,35,8,8,p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(battery.charging?0xff23fadd:battery.percent<=15?0xffff516b:0xff93fa85);
        c.drawRoundRect(-24,30,-24+.48f*Math.max(0,battery.percent),33,1,1,p);
        p.setTextAlign(Paint.Align.CENTER);p.setTextSize(battery.percent==100?14:17);p.setFakeBoldText(true);
        c.drawText(battery.percent<0?"–":battery.percent+"%",0,27,p);
        p.setFakeBoldText(false);
        grip(c,-1,bob);grip(c,1,bob);
        c.restore();
        if(active&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(49);
    }
}