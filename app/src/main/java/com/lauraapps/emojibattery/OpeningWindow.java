package com.lauraapps.emojibattery;

/** Main-thread, single-use window. A late response can never reopen the gallery overlay. */
final class OpeningWindow {
    static final long LIMIT=OpenPolicy.START_MS;
    private final long start;
    private long deadline;
    long start(){return start;}
    long remaining(long now){return Math.max(0,deadline-now);}
    private boolean waiting=true,requested,showing;
    OpeningWindow(long start){this(start,start+LIMIT);}
    OpeningWindow(long start,long deadline){this.start=start;this.deadline=Math.min(deadline,start+OpenPolicy.MAX_START_MS);}
    long deadline(){return deadline;}
    boolean request(long now){return request(now,true);}
    boolean request(long now,boolean needsLoad){
        if(!waiting||requested||now>=deadline)return false;
        if(needsLoad)deadline=OpenPolicy.requestDeadline(start,deadline,now);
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
