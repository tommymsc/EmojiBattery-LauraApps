package com.lauraapps.emojibattery;

/** Main-thread, single-use window. A late response can never reopen the gallery overlay. */
final class OpeningWindow {
    static final long LIMIT=12000L;
    private final long deadline;
    private boolean waiting=true,requested,showing;
    OpeningWindow(long start){deadline=start+LIMIT;}
    boolean request(long now){
        if(!waiting||requested||now>=deadline)return false;
        requested=true;
        return true;
    }
    boolean show(long now,boolean foreground){
        if(!waiting||!requested||!foreground||now>=deadline)return false;
        waiting=false;
        showing=true;
        return true;
    }
    boolean waiting(){return waiting;}
    boolean showing(){return showing;}
    boolean close(){
        if(!waiting&&!showing)return false;
        waiting=false;
        showing=false;
        return true;
    }
}
