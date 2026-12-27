package com.lauraapps.emojibattery;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

/** Only consumes sequences that start on the mascot. Vertical scroll belongs to the parent. */
final class PetTouch {
    interface Host {
        void react(PetGesture action,int side);
        void look(float x,float y);
        void move(PetPosition p,boolean commit);
    }
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Host host;
    private final PetGesture.Chain taps=new PetGesture.Chain();
    private final int slop,radius;
    private int pointer=-1,side;
    private float x,y,unit;
    private boolean moved,held,drag;
    private PetPosition origin;
    PetTouch(Context context,Host host){
        this.host=host;
        ViewConfiguration config=ViewConfiguration.get(context);
        slop=config.getScaledTouchSlop();radius=config.getScaledDoubleTapSlop();
    }
    private void follow(float px,float py,float w,float h,boolean compact){
        float radius=Math.max(1,unit*275*origin.design.v[StudioDesign.SIZE]/100f);
        float cx=w*.5f+unit*origin.x;
        float cy=h*(compact?.5f:.54f)+unit*(origin.y-(origin.design.solo()?0:65));
        host.look((px-cx)/radius,(py-cy)/radius);
    }
    private final Runnable hold=this::heldDown;
    private void heldDown(){
        if(pointer<0||moved||drag)return;
        held=true;taps.reset();host.react(PetGesture.LOVE,side);
    }
    void cancel(){
        handler.removeCallbacks(hold);
        if(pointer>=0&&drag&&moved)host.move(origin,false);
        pointer=-1;taps.reset();
    }
    boolean event(MotionEvent e,float w,float h,boolean compact,PetPosition pos,boolean editing){
        int type=e.getActionMasked();
        if(type==MotionEvent.ACTION_DOWN){
            if(pointer>=0)cancel();
            x=e.getX();y=e.getY();
            if(!pos.contains(x,y,w,h,compact)){cancel();return false;}
            pointer=e.getPointerId(0);unit=PetPosition.unit(w,h,compact);origin=pos;
            side=x<w*.5f+unit*pos.x?-1:1;drag=editing;held=moved=false;
            if(!drag){follow(x,y,w,h,compact);handler.postDelayed(hold,ViewConfiguration.getLongPressTimeout());}
            else taps.reset();
            return true;
        }
        if(pointer<0)return false;
        int index=e.findPointerIndex(pointer);
        if(type==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1||index<0){cancel();return true;}
        float dx=e.getX(index)-x,dy=e.getY(index)-y;
        boolean end=type==MotionEvent.ACTION_UP;
        if(!drag)follow(e.getX(index),e.getY(index),w,h,compact);
        if(!held&&!moved&&dx*dx+dy*dy>slop*slop){
            handler.removeCallbacks(hold);taps.reset();moved=true;
            if(!drag&&Math.abs(dx)>Math.abs(dy)*1.25f){
                host.react(PetGesture.STROKE,dx>0?1:-1);
            }
        }
        if(drag&&moved)host.move(new PetPosition(origin.x+dx/unit,origin.y+dy/unit),end);
        if(end){
            handler.removeCallbacks(hold);pointer=-1;
            if(!held&&!moved&&!drag)host.react(taps.tap(e.getEventTime(),x,y,radius,
                    Math.max(330,ViewConfiguration.getDoubleTapTimeout())),side);
        }
        return true;
    }
}