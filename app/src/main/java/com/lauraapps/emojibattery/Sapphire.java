package com.lauraapps.emojibattery;

import android.graphics.*;

/** Cutout animation in native 512px portrait coordinates. The gold wing
 * joints sit behind the neck. Eyes close by occlusion, never by scaling. */
final class Sapphire {
    static final int INDEX=79;
    private final java.util.IdentityHashMap<Path,Bitmap> layers=new java.util.IdentityHashMap<>();
    private final java.util.IdentityHashMap<Path,RectF> areas=new java.util.IdentityHashMap<>();
    private Bitmap source;
    private void prepare(Bitmap art){
        if(art==source)return;
        source=art;layers.clear();areas.clear();
        Paint cut=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        BitmapShader texture=new BitmapShader(art,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
        Matrix transform=new Matrix();transform.setScale(512f/art.getWidth(),512f/art.getHeight());
        texture.setLocalMatrix(transform);cut.setShader(texture);
        for(Path part:new Path[]{head,body,left,right,tail}){
            RectF bounds=new RectF();part.computeBounds(bounds,true);
            Rect area=new Rect();bounds.roundOut(area);area.inset(-1,-1);
            Bitmap layer=Bitmap.createBitmap(area.width(),area.height(),Bitmap.Config.ARGB_8888);
            Canvas offscreen=new Canvas(layer);offscreen.translate(-area.left,-area.top);
            offscreen.drawPath(part,cut);
            layers.put(part,layer);areas.put(part,new RectF(area));
        }
    }
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path head=new Path(),left=new Path(),right=new Path(),tail=new Path(),body=new Path();
    private final Path lid=new Path(),edge=new Path();
    private final Shader eyelid=new LinearGradient(0,-30,0,32,0xff197cea,0xff64d4ff,Shader.TileMode.CLAMP);
    private final Path shine=new Path();
    Sapphire(){
        head.moveTo(68,0);head.lineTo(429,0);head.lineTo(429,215);
        head.lineTo(389,216);head.quadTo(374,251,320,269);
        head.quadTo(260,280,207,269);head.lineTo(176,274);
        head.lineTo(180,257);head.lineTo(155,247);head.lineTo(151,231);
        head.lineTo(119,219);head.lineTo(68,212);head.close();
        left.moveTo(6,221);left.lineTo(124,221);left.lineTo(155,234);
        left.lineTo(159,266);left.lineTo(216,295);left.lineTo(209,321);
        left.lineTo(183,356);left.lineTo(162,345);left.lineTo(119,342);left.lineTo(101,375);
        left.lineTo(11,375);left.close();
        right.moveTo(331,280);right.lineTo(373,245);right.lineTo(388,216);
        right.lineTo(507,212);right.lineTo(507,378);right.lineTo(421,366);right.lineTo(411,354);right.lineTo(374,351);
        right.lineTo(355,364);right.lineTo(348,311);right.close();
        tail.moveTo(68,383);tail.lineTo(115,355);tail.lineTo(161,351);tail.lineTo(185,365);
        tail.lineTo(176,392);tail.quadTo(171,422,207,437);
        tail.lineTo(200,476);tail.lineTo(69,483);tail.close();
        body.moveTo(220,273);body.quadTo(268,277,323,268);
        body.lineTo(329,276);body.lineTo(338,281);body.lineTo(346,298);
        body.lineTo(359,315);body.lineTo(353,329);body.lineTo(362,365);
        body.lineTo(379,357);body.lineTo(410,358);body.lineTo(440,377);body.lineTo(445,476);body.lineTo(213,482);
        body.lineTo(207,439);body.quadTo(166,422,181,373);body.lineTo(212,330);
        body.lineTo(207,322);body.lineTo(215,300);body.lineTo(208,290);body.close();
        shine.moveTo(0,-1);shine.quadTo(.09f,-.09f,.78f,0);
        shine.quadTo(.09f,.09f,0,1);shine.quadTo(-.09f,.09f,-.78f,0);
        shine.quadTo(-.09f,-.09f,0,-1);shine.close();
    }
    private static float sin(float v){return (float)Math.sin(v);}
    private static float ease(float f){f=Math.min(1,Math.max(0,f));return f*f*(3-2*f);}
    private static float pulse(float t,float center,float span){return ease(1-Math.abs(t-center)/span);}
    private void piece(Canvas c,Bitmap art,Path part,float x,float y,float degrees){
        c.save();c.rotate(degrees,x,y);c.drawBitmap(layers.get(part),null,areas.get(part),brush);c.restore();
    }
    void spark(Canvas c,float x,float y,float size,float rotation){
        if(size<=.1f)return;
        c.save();c.translate(x,y);c.rotate(rotation);c.scale(size,size);
        brush.setColor(0xfffff6c7);c.drawPath(shine,brush);
        brush.setColor(Color.WHITE);c.drawCircle(0,0,.18f,brush);c.restore();
    }
    private void blink(Canvas c,float x,float y,float w,float h,float tilt,float amount){
        if(amount<.015f)return;
        c.save();c.translate(x,y);c.rotate(tilt);c.scale(w/34f,h/33f);
        float z=-34+amount*43;
        lid.rewind();lid.addOval(-35,-34,35,34,Path.Direction.CW);c.clipPath(lid);
        edge.rewind();edge.moveTo(-37,z-8);edge.quadTo(0,z+9,37,z-8);
        lid.rewind();lid.addPath(edge);lid.lineTo(37,-39);lid.lineTo(-37,-39);lid.close();
        brush.setColor(Color.WHITE);brush.setShader(eyelid);c.drawPath(lid,brush);brush.setShader(null);
        brush.setColor(0xff10133b);brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(5);
        c.drawPath(edge,brush);brush.setStyle(Paint.Style.FILL);
        // Lower lid meets the upper arc without changing iris proportions.
        float low=36-27*amount;
        lid.rewind();lid.moveTo(-37,low-8);lid.quadTo(0,low+9,37,low-8);
        lid.lineTo(37,38);lid.lineTo(-37,38);lid.close();
        brush.setColor(0xff78d4ff);c.drawPath(lid,brush);
        c.restore();
    }
    void draw(Canvas c,Bitmap art,float t,float energy,float hello,boolean sleeping){
        prepare(art);
        float cycle=t%6.8f;
        float inhale=sin(t*2.34f+.23f*sin(t*1.17f))*energy;
        float peek=pulse(cycle,.87f,.75f)-.9f*pulse(cycle,3.74f,1.12f);
        float flap=t*7.1f+.4f*sin(t*3.55f);
        float lift=(.31f+.69f*pulse(cycle,1.25f,1.24f)+.6f*pulse(cycle,4.69f,1.23f))*energy;
        float raise=lift*(12+15*sin(flap))+hello*10;
        brush.setColor(Color.WHITE);
        // Flexible shoulder roots remain behind the gold breastplate throughout each stroke.
        brush.setColor(0xff071641);
        c.drawOval(186,300,232,341,brush);c.drawOval(332,294,368,336,brush);
        brush.setColor(0xff1558ae);
        c.drawOval(189,302,230,337,brush);c.drawOval(334,296,365,333,brush);
        brush.setColor(Color.WHITE);
        piece(c,art,tail,187,415,energy*(6*sin(t*2.7f-.73f)+2*sin(t*5.4f)));
        piece(c,art,left,209,307,raise);
        piece(c,art,right,343,303,-raise-1.6f*inhale);
        // Draw the original breastplate over the moving wing roots.
        brush.setColor(0xff144b96);c.drawOval(227,248,322,289,brush);
        brush.setColor(0xffeda749);c.drawOval(258,250,314,282,brush);
        brush.setColor(Color.WHITE);piece(c,art,body,0,0,0);
        c.save();c.translate(0,-4*inhale-3*energy*peek);
        c.rotate(energy*(5.4f*peek+1.55f*sin(t*2.35f-.36f))+5*hello,272,263);
        piece(c,art,head,0,0,0);
        if(!sleeping){
            float closed=pulse(cycle,1.11f,.143f)+pulse(cycle,4.25f,.145f)+pulse(cycle,4.57f,.115f);
            blink(c,235,196,37,34,-9,closed);
            blink(c,351,171,17,28,-14,closed);
            spark(c,246,50,energy*14*pulse(cycle,1.65f,.65f),t*40);
        }
        c.restore();
        spark(c,311,331,energy*11*(.5f+.5f*sin(t*4.1f)),t*32);
    }
}
