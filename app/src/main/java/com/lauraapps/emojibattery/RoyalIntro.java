package com.lauraapps.emojibattery;

import android.graphics.*;

/** Launch only. Never writes the selected theme, battery state or pack entitlement. */
final class RoyalIntro {
    private final Sapphire dragon=new Sapphire();
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Shader sky=new RadialGradient(0,-64,800,new int[]{0xff42369d,0xff241e61,0xff100e32,0xff09091c},new float[]{0,.45f,.84f,1},Shader.TileMode.CLAMP);
    private final Shader mist=new RadialGradient(0,-25,295,new int[]{0x9d28b9ff,0x543b82ff,0x002666ff},null,Shader.TileMode.CLAMP);
    private final Shader power=new LinearGradient(-227,0,227,0,new int[]{0xff8753ff,0xff427bff,0xff18e8ea},null,Shader.TileMode.CLAMP);
    private final Shader gold=new LinearGradient(0,-498,0,-435,0xfffffce7,0xffffcb61,Shader.TileMode.CLAMP);
    private final Shader ring=new SweepGradient(0,-30,new int[]{0xff967fff,0x1fcbf4ff,0x7c72cfff,0xff967fff},null);
    private final Typeface title=Typeface.create("sans-serif-rounded",Typeface.BOLD);
    private final Typeface label=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    private final String caption;
    private final String[] values=new String[101];
    private final Path bolt=new Path();
    private Bitmap backdrop;
    private final RectF backgroundBounds=new RectF(-800,-800,800,800);
    private void prepareBackground(){
        backdrop=Bitmap.createBitmap(1024,1024,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(backdrop);c.translate(512,512);c.scale(.64f,.64f);
        p.setShader(sky);c.drawPaint(p);p.setShader(mist);c.drawCircle(0,-25,295,p);p.setShader(null);
        p.setColor(Color.WHITE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.3f);
        p.setShader(ring);c.drawCircle(0,-30,263,p);p.setShader(null);
        p.setColor(0x387ebaff);c.drawCircle(0,-30,277,p);p.setStyle(Paint.Style.FILL);

    }
    private float displayed;
    private long first=-1,previous;
    RoyalIntro(String caption){
        this.caption=caption;
        for(int n=0;n<=100;n++)values[n]=n+"%";

        bolt.moveTo(5,-24);bolt.lineTo(-16,3);bolt.lineTo(-3,3);bolt.lineTo(-7,24);
        bolt.lineTo(16,-5);bolt.lineTo(2,-5);bolt.close();
    }
    private static float sin(float a){return (float)Math.sin(a);}
    void draw(Canvas c,int width,int height,Bitmap art,int value,long now,boolean animate){
        if(first<0){first=previous=now;displayed=value;}
        float t=animate?(now-first)*.001f:0;
        float dt=Math.max(0,now-previous);previous=now;
        displayed=!animate||value==100?value:displayed+(value-displayed)*(1-(float)Math.exp(-dt/38));
        c.save();c.translate(width*.5f,height*.5f);
        float scale=Math.min(width/720f,height/1150f);c.scale(scale,scale);
        if(backdrop==null)prepareBackground();
        c.drawColor(0xff09091c);p.setColor(Color.WHITE);
        c.drawBitmap(backdrop,null,backgroundBounds,p);
        for(int i=0;i<64;i++){
            float x=(i*229%811)-405;
            float y=745-((i*97+t*(6+i%8))%1490);
            p.setColor(0xffccdeff);p.setAlpha((int)(86+52*sin(t*1.8f+i)));
            c.drawCircle(x,y,1+i%3*.52f,p);
        }
        for(int i=0;i<3;i++){
            float a=t*.39f+i*2.0944f;
            dragon.spark(c,263*sin(a),-30+263*sin(a+1.5708f),10+4*sin(t*3+i),15);
        }
        p.setColor(0x50200f53);c.drawOval(-132,205,132,230,p);
        if(art!=null){
            c.save();c.translate(0,-29);c.scale(1.04f,1.04f);c.translate(-256,-247);
            dragon.draw(c,art,t,animate?1:0,0,false);c.restore();
        }
        p.setTextAlign(Paint.Align.CENTER);p.setTypeface(title);p.setTextSize(69);
        p.setColor(Color.WHITE);p.setShader(gold);c.drawText("Emoji Battery",0,-435,p);p.setShader(null);
        dragon.spark(c,-249,-463,14,9);dragon.spark(c,249,-463,14,9);
        p.setColor(0xff0c102e);c.drawRoundRect(-230,328,230,426,49,49,p);
        p.setColor(0xff8bbfff);p.setStrokeWidth(2.5f);p.setStyle(Paint.Style.STROKE);
        c.drawRoundRect(-230,328,230,426,49,49,p);p.setStyle(Paint.Style.FILL);
        p.setColor(0xff96caff);c.drawRoundRect(237,360,247,394,5,5,p);
        c.save();p.setColor(Color.WHITE);p.setShader(power);
        float edge=-222+4.44f*displayed;
        c.clipRect(-222,336,edge,418);c.drawRoundRect(-222,336,222,418,41,41,p);p.setShader(null);
        if(value>10&&value<90){p.setColor(0x80dbffff);c.drawRect(edge-3,336,edge,418,p);}
        c.restore();
        c.save();c.translate(-166,377);p.setColor(0xffffdb67);c.drawPath(bolt,p);c.restore();
        p.setColor(Color.WHITE);p.setTextSize(48);
        c.drawText(values[value],0,394,p);
        p.setTypeface(label);p.setTextSize(26);p.setColor(0xffd7d5ff);
        c.drawText(caption,0,487,p);
        c.restore();
    }
}
