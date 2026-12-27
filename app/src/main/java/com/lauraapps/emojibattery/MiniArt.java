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
    private final RectF resting=new RectF(-30,-46,30,14);
    private long lastActivity,signalUntil,nextGesture=5500;
    private String signal="",percent="";
    private boolean sleeping;
    private long time(){return SystemClock.uptimeMillis()-start;}
    void petTap(){
        Friendship.interact(getContext(),theme);
        react(PetGesture.LOVE);
    }
    void react(PetGesture kind){
        long now=time();
        lastActivity=now;
        signalUntil=now+1600;
        signal=kind==PetGesture.LOVE?"♥":kind==PetGesture.JUMP?"★":"✦";
        pose.dynamics.look(0,-.65f,now);
        pose.trigger(kind,pose.direction<0?-1:1,now);
        nextGesture=now+6000+id*49;
        invalidate();
    }
    MiniArt(Context c){
        super(c);power=c.getSystemService(android.os.PowerManager.class);
        update();
    }
    void update(){
        Context c=getContext();
        BatteryState old=battery;
        battery=BatteryState.read(c);
        int next=ThemeCatalog.resolve(c,ThemeCatalog.load(c),battery.percent,battery.charging);
        if(theme!=next||art==null){
            theme=next;art=BatteryArt.portrait(c,next);id=FaceArt.index(next);
            pose=new MascotMotion(theme);clock=new Mood.Timeline();
        }
        percent=battery.percent<0?"–":battery.percent+"%";
        setContentDescription("Emoji Battery "+percent);
        if(old!=null){
            if(old.percent<100&&battery.percent==100){
                react(PetGesture.JUMP);
                if(BuildConfig.DEBUG)android.util.Log.d("MiniPet","full");
            }else if(!old.plugged&&battery.plugged){
                react(PetGesture.HELLO);signal="⚡";
                if(BuildConfig.DEBUG)android.util.Log.d("MiniPet","plugged");
            }
        }
        invalidate();
    }
    // FaceArt order, including original atlas, illustrated packs and two daily pets.
    private static final int[] TINT={
        0xfff8f2,0x60517b,0xffd6eb,0xffc18d,0xfff2b0,0x526995,0xb48fff,0x9de773,0xffb1d6,0xb9b3cb,0xf1f5ff,0x8de28e,
        0xffd7e6,0xffd4ef,0xfff9fc,0xffc6e4,0xf5d5ff,0xffebfb,0xffdfc2,0xffefeb,0xffc4de,0xffdfff,
        0xe4d5ff,0xf6ecff,0xfff6ee,0xffe1ed,0xffc087,0xb4714b,0xffdaef,0xffd58e,0xffe5bc,0xffc292,
        0xffc694,0xc6eeff,0xffaf57,0x54406e,0xc6bedd,0xffba65,0x8f4646,0x8bce41,0x9deb50,0xa3d73d,
        0x80d653,0x72c948,0x77cd43,0x8ee242,0xe5dbff,0xffe2f9,0xffcf81,0x89e137,0xffae29,0xe997ff,
        0xffca43,0xffddbe,0xff91c2,0xffd293,0x95dc44,0xffc2dc,0xffe4ce,0x71d6ff,0xff9bf0,0xfe83cb,
        0x71bfee,0xffbc49,0x71e6ae,0x85e8be,0xffeafd,0xff9ee4,0xfff0af,0xfabaff,0xffb6cf,0xffcb5d,
        0xff7094,0xf8d0ff,0xffd942,0xffb4dc,0xffdf73,0xffd341,0xffd238,0xffda4d,0xff9dd6,0x95ecff,
        0xfffaff,0xefbe90,0x444b78,0xa17beb,0xa9d944,0xeae6ff,0xffe3f2,0xffe8ac,0xfff8fd,0x5799ff,
        0xffe5fc,0xff992e,0xa9dfff,0xffb34d
    };
    static int tint(int id){return 0xff000000|TINT[id];}
    private void grip(Canvas c,int side,float bob,float sway){
        c.save();c.scale(side,1);
        boolean tentacle=id==60||id==61;
        boolean fin=id==59||id==62||id==63||id==64;
        boolean wing=id==5||id==6||id==49||id==50||id==51||id==84||id==85||id==89||id==91||id==93;
        boolean leaf=id==11||id>=39&&id<=45||id==80||id==86;
        boolean hoof=id==4||id==47||id==83||id==92;
        boolean mitten=id==10||id==15||id==23||id==26||id==66;
        int color=tint(id);
        int[] marks=FaceArt.marks(id);
        float anchor=Math.max(11,Math.min(21,side<0?(64-marks[0])*.48f:(marks[2]-64)*.48f));
        float shoulder=Math.max(-5,Math.min(4,(marks[5]-64)*.33f));
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        curve.rewind();curve.moveTo(anchor+side*sway,shoulder+bob);
        if(tentacle)curve.cubicTo(35,3+bob,36,30,24,22);
        else curve.quadTo(wing?34:29,3+bob,23,13);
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
        }else if(hoof){
            p.setColor(0xff452950);c.drawRoundRect(16,6,29,19,4,4,p);
            p.setColor(color);c.drawRoundRect(17.4f,7,27.6f,16,3,3,p);
            p.setColor(0xff985865);c.drawRoundRect(17.5f,14,27.5f,18,2,2,p);
        }else{
            c.translate(22,12);c.rotate(10);
            float h=6;
            p.setColor(0xff452950);c.drawOval(-7,-h,7,h,p);
            p.setColor(color);c.drawOval(-5.5f,-h+1.4f,5.5f,h-1.4f,p);
            p.setStrokeWidth(1.2f);p.setColor(0x99552358);
            if(mitten)c.drawRoundRect(-5,-4,5,-1,1,1,p);
            else if(id==7||id==8){
                for(int i=-1;i<=1;i++){p.setColor(color);c.drawCircle(i*3,4,1.9f,p);}
            }else{c.drawLine(-2,2,-2,4,p);c.drawLine(1,2,1,4,p);}
            p.setColor(0xddffffff);c.drawOval(-4,-4,0,-1,p);
        }
        c.restore();
    }
    @Override protected void onDraw(Canvas c){
        if(art==null||!isShown())return;
        long now=time();
        boolean active=android.animation.ValueAnimator.areAnimatorsEnabled()&&!power.isPowerSaveMode();
        boolean asleep=now-lastActivity>=45000;
        if(sleeping!=asleep){
            sleeping=asleep;
            if(BuildConfig.DEBUG)android.util.Log.d("MiniPet",asleep?"sleep":"awake");
        }
        if(active&&!asleep&&now>=nextGesture){
            pose.trigger(id%2==0?PetGesture.STROKE:PetGesture.HELLO,pose.direction<0?-1:1,now);
            nextGesture=now+9500+(id*173)%5300;
        }
        float bob=0,sway=0;
        c.save();c.scale(getWidth()/80f,getHeight()/88f);c.translate(40,50);
        p.setColor(Color.WHITE);
        if(active){
            pose.perform(clock,now,asleep?0:battery.percent,!asleep&&battery.charging);
            bob=Math.max(-2,Math.min(2,pose.y*.048f+(float)Math.sin(now*.002)*.85f));
            sway=Math.max(-2,Math.min(2,pose.x*.055f));
            c.save();c.translate(sway,bob);c.rotate(Math.max(-6,Math.min(6,pose.angle*.55f)),0,0);
            pose.draw(c,p,art,29,29,-16);
            c.restore();
        }else c.drawBitmap(FaceArt.express(art,id,asleep?Mood.ASLEEP:Mood.of(battery.percent,battery.charging)),null,resting,p);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff101328);
        c.drawRoundRect(-29,8,29,35,8,8,p);c.drawRoundRect(28,17,33,26,2,2,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(Color.WHITE);
        c.drawRoundRect(-29,8,29,35,8,8,p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(battery.charging?0xff23fadd:battery.percent<=15?0xffff516b:0xff93fa85);
        c.drawRoundRect(-24,30,-24+.48f*Math.max(0,battery.percent),33,1,1,p);
        p.setTextAlign(Paint.Align.CENTER);p.setTextSize(battery.percent==100?14:17);p.setFakeBoldText(true);
        c.drawText(percent,0,27,p);
        p.setFakeBoldText(false);
        grip(c,-1,bob,sway);grip(c,1,bob,sway);
        if(asleep||now<signalUntil){
            p.setTextAlign(Paint.Align.CENTER);p.setTextSize(asleep?10:14);p.setFakeBoldText(true);
            String glyph=asleep?"Zz":signal;
            float y=-32-(active&&!asleep?8*(1-(signalUntil-now)/1600f):0);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(0xff351b61);c.drawText(glyph,31,y,p);
            p.setStyle(Paint.Style.FILL);p.setColor("♥".equals(glyph)?0xffff78b7:0xffffef94);
            c.drawText(glyph,31,y,p);p.setFakeBoldText(false);
        }
        c.restore();
        if(getWindowVisibility()==VISIBLE){
            if(active)postInvalidateDelayed(asleep?350:now<signalUntil?42:85);
            else if(now<signalUntil)postInvalidateDelayed(signalUntil-now);
            else if(!asleep)postInvalidateDelayed(45000-(now-lastActivity));
        }
    }
}