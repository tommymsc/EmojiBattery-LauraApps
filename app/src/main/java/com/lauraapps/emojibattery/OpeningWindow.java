package com.lauraapps.emojibattery;

/** Main-thread, single-use window. A late response can never reopen the gallery overlay. */
final class OpeningWindow {
    static final long LIMIT=12000L;
    static final long TOTAL_LIMIT=27000L;
    private final long start;
    private long deadline;
    long start(){return start;}
    long remaining(long now){return Math.max(0,deadline-now);}
    private boolean waiting=true,requested,showing;
    OpeningWindow(long start){this(start,start+LIMIT);}
    OpeningWindow(long start,long deadline){this.start=start;this.deadline=Math.min(deadline,start+TOTAL_LIMIT);}
    long deadline(){return deadline;}
    boolean preparing(long now){
        if(!waiting || requested || now>=deadline)return false;
        deadline=start+TOTAL_LIMIT;
        return true;
    }
    boolean request(long now){
        if(!waiting||requested||now>=deadline)return false;
        requested=true;
        // Preparation and network time are separate, with one absolute cap across recreation.
        if(deadline==start+LIMIT)deadline=start+TOTAL_LIMIT;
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
