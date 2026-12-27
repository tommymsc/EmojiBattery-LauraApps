package com.lauraapps.emojibattery;
import android.graphics.*;
import android.util.LruCache;

/** Artwork-local landmarks in 128 units. Palette variants share the same face. */
final class FaceArt {
    // Left eye, right eye, mouth centre and mouth radius. Zero leaves special muzzles intact.
    private static final int[][] MARKS={
        {59,61,100,49,82,64,8}, // atlas 0
        {43,59,84,45,70,65,7}, // atlas 1
        {42,62,78,71,60,77,5}, // atlas 2
        {50,41,88,34,72,50,9}, // atlas 3
        {63,58,100,48,86,63,6}, // atlas 4
        {55,57,97,49,78,56,0}, // atlas 5
        {36,44,77,45,55,52,6}, // atlas 6
        {44,27,86,39,58,52,11}, // atlas 7
        {58,50,99,38,82,53,7}, // atlas 8
        {54,56,95,50,75,55,0}, // atlas 9
        {64,38,93,26,77,39,0}, // atlas 10
        {51,42,82,46,66,52,5}, // atlas 11
        {44,59,79,56,62,66,6}, // strawberry
        {45,59,78,58,62,68,6}, // cotton_candy
        {46,54,80,54,63,62,5}, // princess
        {46,50,80,50,63,58,5}, // astronaut
        {45,60,79,59,62,67,6}, // sleepy
        {46,58,79,56,63,67,6}, // rainbow
        {45,59,79,58,62,68,6}, // chocolate
        {46,54,81,54,64,63,6}, // strawberry_original
        {51,57,86,50,70,63,7}, // strawberry_wave
        {52,54,88,47,72,61,6}, // cotton_wave
        {36,53,73,62,52,66,6}, // sleepy_star
        {60,47,87,42,77,52,5}, // astronaut_star
        {47,56,86,51,68,64,7}, // rainbow_cloud
        {55,56,87,49,73,62,5}, // princess_wave
        {51,51,78,50,64,62,6}, // dog_astronaut
        {48,54,78,53,63,65,6}, // dog_chocolate
        {47,55,79,55,64,65,6}, // dog_cotton_candy
        {49,56,79,55,64,66,6}, // dog_princess
        {49,50,78,50,64,62,6}, // dog_rainbow
        {43,60,74,50,61,62,7}, // dog_sleepy_moon
        {48,56,79,56,64,67,6}, // dog_strawberry
        {49,53,79,49,65,62,6}, // bear_polar
        {47,51,82,44,67,59,7}, // bear_teddy
        {46,55,82,51,66,65,7}, // panda_rainbow
        {48,55,82,49,68,67,7}, // koala_leaf
        {46,59,82,54,65,67,7}, // bear_honey
        {56,52,89,47,74,64,8}, // panda_red
        {47,52,75,50,63,58,6}, // fruit_avocado
        {49,69,79,66,64,74,7}, // fruit_grapes
        {44,67,81,65,63,74,7}, // fruit_orange
        {46,71,87,67,68,78,7}, // fruit_peach
        {47,78,80,74,65,84,7}, // fruit_pineapple
        {43,72,83,71,63,80,8}, // fruit_strawberry
        {42,68,78,70,60,79,8}, // fruit_watermelon
        {51,58,82,51,69,64,7}, // fantasy_ghost
        {58,52,87,59,69,68,6}, // fantasy_unicorn
        {53,53,77,49,68,59,5}, // fantasy_wizard
        {55,48,88,44,73,61,7}, // fantasy_dragon
        {57,43,84,41,72,50,6}, // fantasy_phoenix
        {60,39,83,37,73,44,4}, // fantasy_fairy
        {43,63,79,61,63,70,7}, // food_pizza
        {47,60,76,62,62,68,6}, // food_icecream
        {40,40,82,39,62,46,7}, // food_donut
        {45,77,78,77,62,83,7}, // food_boba
        {46,57,81,53,64,62,8}, // food_burger
        {48,72,81,75,63,82,7}, // food_cupcake
        {47,79,83,73,65,82,7}, // food_sushi
        {65,42,94,38,81,51,7}, // aquatic_dolphin
        {49,40,80,39,64,46,6}, // aquatic_jellyfish
        {48,55,78,54,64,64,6}, // aquatic_octopus
        {41,59,83,49,63,67,0}, // aquatic_shark
        {20,66,48,72,30,77,6}, // aquatic_tropical_fish
        {81,53,114,45,101,61,7}, // aquatic_turtle
        {49,53,78,51,64,62,6}, // space_alien
        {49,50,78,50,63,59,6}, // space_astronaut
        {29,90,57,85,44,95,6}, // space_comet
        {40,65,63,59,56,67,5}, // space_moon
        {47,58,80,58,64,67,7}, // space_planet
        {51,52,77,52,64,60,5}, // space_rocket
        {48,55,78,54,63,62,6}, // space_star
        {45,63,86,58,66,72,8}, // emotion_love
        {41,61,87,61,64,71,8}, // emotion_crystal
        {41,61,86,56,64,80,16}, // emotion_laugh
        {39,64,84,65,63,75,9}, // emotion_rainbow
        {47,82,85,71,72,89,8}, // emotion_sleepy
        {44,57,89,48,66,74,9}, // emotion_cool
        {50,49,88,54,66,63,8}, // emotion_hug
        {42,65,75,59,62,75,10}, // nature_sun
        {51,57,86,60,68,67,7}, // nature_blossom
        {41,54,70,53,55,62,6}, // nature_snow
        {64,64,94,55,83,68,6}, // winter_kitten
        {52,54,84,52,69,67,7}, // winter_reindeer
        {45,54,73,64,56,66,7}, // winter_penguin
        {54,60,87,53,73,66,6}, // spooky_bat
        {42,76,83,80,61,94,12}, // spooky_pumpkin
        {45,46,78,38,62,54,8}, // spooky_ghost
        {55,61,85,48,74,62,6}, // love_bunny
        {54,50,83,44,71,57,6}, // love_cupid
        {40,62,67,46,58,62,6}, // love_kitten
        {60,49,88,42,77,56,6}, // royal_dragon
        {76,43,98,33,92,49,5}, // royal_unicorn
        {69,48,90,38,83,57,5}, // royal_phoenix
        {45,61,83,61,64,71,6}, // moon bunny
        {45,61,83,61,64,71,6}, // sun lion
    };
    static int index(int theme){
        if(DailyArt.pet(theme)>=0)return 94+DailyArt.pet(theme);
        int i=ThemeCatalog.newIndex(theme);
        return i<0?ThemeCatalog.species(theme):12+i;
    }
    static int[] marks(int id){return MARKS[id];}
    private static final LruCache<Integer,Bitmap> faces=new LruCache<>(5);
    static void release(){faces.evictAll();}
    static Bitmap express(Bitmap source,int id,Mood mood){
        int key=id*16+mood.ordinal();
        Bitmap result=faces.get(key);
        if(result!=null)return result;
        int[] a=MARKS[id];
        result=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(result);c.scale(4,4);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(source,null,new RectF(0,0,128,128),p);
        p.setStrokeCap(Paint.Cap.ROUND);
        float angle=(float)Math.toDegrees(Math.atan2(a[3]-a[1],a[2]-a[0]));
        float span=(float)Math.hypot(a[2]-a[0],a[3]-a[1]);
        if(mood==Mood.PLAY){
            for(int i=0;i<=2;i+=2){
                float x=a[i]+(i==0?-6:6),y=a[i+1]+9;
                p.setShader(new RadialGradient(x,y,7,0xeaff5382,0x00ff5382,Shader.TileMode.CLAMP));
                c.drawOval(x-7,y-4,x+7,y+4,p);p.setShader(null);
                p.setColor(0xfaffffff);c.drawCircle(x-1,y-1,1.1f,p);c.drawCircle(x+2,y-1,.8f,p);
            }
            faces.put(key,result);return result;
        }
        if(mood==Mood.CHARGE||mood==Mood.BRIGHT||mood==Mood.FULL){
            glow(c,p,a,span,angle,mood);
            faces.put(key,result);return result;
        }
        if(mood!=Mood.REST && a[6]>0){
            float r=a[6];
            c.save();c.translate(a[4],a[5]);c.rotate(angle);
            if(mood==Mood.YAWN){
                p.setColor(0xff512038);c.drawOval(-r,-r*1.13f,r,r*1.18f,p);
                p.setColor(0xff9f3553);c.drawOval(-r*.78f,-r*.87f,r*.78f,r*.95f,p);
                p.setColor(0xffff879a);c.drawOval(-r*.61f,.22f*r,.61f*r,.93f*r,p);
            }else{
                // Blend the old smile into the surrounding fur before drawing a small pout.
                int color=skin(source,a);
                p.setShader(new RadialGradient(0,0,r*1.38f,new int[]{color,color,color&0xffffff},
                        new float[]{0,.73f,1},Shader.TileMode.CLAMP));
                c.drawCircle(0,0,r*1.38f,p);p.setShader(null);
                p.setColor(0xff49152c);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1.6f,r*.24f));
                if(mood==Mood.SAD)c.drawArc(-r*.67f,-r*.29f,r*.67f,r*.85f,199,142,false,p);
                else c.drawArc(-r*.45f,-r*.35f,r*.45f,r*.25f,17,146,false,p);
                p.setStyle(Paint.Style.FILL);
            }
            c.restore();
        }
        c.save();c.translate((a[0]+a[2])*.5f,(a[1]+a[3])*.5f);c.rotate(angle);
        c.scale(span/36,span/36);
        if(mood==Mood.ASLEEP){
            // A soft scalloped sleep mask, including closed eyelids, follows the actual eye line.
            Path mask=new Path();
            mask.moveTo(0,-11);mask.cubicTo(-18,-15,-34,-16,-31,3);
            mask.cubicTo(-28,19,-10,13,-5,7);mask.quadTo(0,2,5,7);
            mask.cubicTo(10,13,28,19,31,3);mask.cubicTo(34,-16,18,-15,0,-11);
            mask.close();
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setColor(0xff48204e);c.drawPath(mask,p);
            p.setStrokeWidth(2);p.setColor(0xffffdcff);c.drawPath(mask,p);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0,-13,0,13,0xffbd99ff,0xff6a49c8,Shader.TileMode.CLAMP));
            c.drawPath(mask,p);p.setShader(null);
            p.setColor(0xfffce8ff);c.drawCircle(0,-4,3.6f,p);
            p.setColor(0xffa27bed);c.drawCircle(1.6f,-5,3.1f,p);
            for(int side:new int[]{-1,1}){
                c.save();c.scale(side,1);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.3f);p.setColor(0xff301445);
                c.drawArc(10,-6,24,8,16,148,false,p);
                c.drawLine(22,2,25,4,p);c.drawLine(19,4,20,6,p);
                p.setStyle(Paint.Style.FILL);p.setColor(0x99ffffff);c.drawOval(14,-10,23,-8,p);
                c.restore();
            }
        }else if(mood==Mood.SAD){
            for(int side:new int[]{-1,1}){
                c.save();c.scale(side,1);
                p.setStyle(Paint.Style.STROKE);p.setColor(0xff4c1c39);p.setStrokeWidth(1.75f);
                c.drawArc(8,-16,23,-9,28,136,false,p);
                p.setStyle(Paint.Style.FILL);p.setColor(0xdd4bd9ff);c.drawOval(13,5,24,8.4f,p);
                p.setColor(0xffffffff);c.drawOval(16,5,21,6.6f,p);c.restore();
            }
        }else if(mood==Mood.REST){
            c.translate(26,-14);drop(c,p,1.12f);
        }else{
            p.setColor(0x88a1dcff);c.drawCircle(23,8,2.8f,p);
            p.setColor(Color.WHITE);c.drawCircle(22,7,1,p);
        }
        c.restore();faces.put(key,result);return result;
    }
    private static void glow(Canvas c,Paint p,int[] a,float span,float angle,Mood mood){
        int light=mood==Mood.CHARGE?0xff69fcff:mood==Mood.BRIGHT?0xffffafed:0xffffde57;
        for(int eye=0;eye<4;eye+=2){
            c.save();
            c.translate(a[eye],a[eye+1]);c.rotate(angle);
            float zoom=Math.min(1.2f,span/34);
            c.scale(eye==0?-zoom:zoom,zoom);
            p.setShader(new RadialGradient(4,9,9,0xacff67a3,0x00ff67a3,Shader.TileMode.CLAMP));
            c.drawOval(-6,3,14,14,p);p.setShader(null);
            if(mood==Mood.CHARGE){
                c.translate(5,9);
                Path bolt=new Path();bolt.moveTo(2,-5);bolt.lineTo(-3,1);bolt.lineTo(0,1);
                bolt.lineTo(-1,5);bolt.lineTo(4,-1);bolt.lineTo(1,-1);bolt.close();
                p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setColor(0xff27528b);
                c.drawPath(bolt,p);p.setColor(light);p.setStyle(Paint.Style.FILL);c.drawPath(bolt,p);
            }else{
                c.translate(8,-6);
                Path twinkle=new Path();twinkle.moveTo(0,-6);twinkle.quadTo(1,-1,5,0);
                twinkle.quadTo(1,1,0,6);twinkle.quadTo(-1,1,-5,0);twinkle.quadTo(-1,-1,0,-6);
                p.setColor(mood==Mood.FULL?0xffef9123:0xffed49aa);p.setStrokeWidth(1.5f);p.setStyle(Paint.Style.STROKE);
                c.drawPath(twinkle,p);p.setStyle(Paint.Style.FILL);p.setColor(light);c.drawPath(twinkle,p);
                p.setColor(Color.WHITE);c.drawCircle(0,0,1.8f,p);c.drawCircle(4,-4,1.25f,p);
            }
            c.restore();
        }
        if(mood!=Mood.FULL)return;
        // A golden crown is retained after the one-shot confetti, including on static lock images.
        c.save();c.translate(Math.max(20,a[0]-9),Math.max(17,a[1]-27));c.rotate(-17);
        Path crown=new Path();crown.moveTo(-11,8);crown.lineTo(-14,-7);crown.lineTo(-6,0);
        crown.lineTo(0,-11);crown.lineTo(6,0);crown.lineTo(14,-7);crown.lineTo(11,8);crown.close();
        p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xff792757);
        c.drawPath(crown,p);p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0,-10,0,8,new int[]{0xffffff96,0xffffbf23,0xffff8817,0xffffec5b},null,Shader.TileMode.CLAMP));
        c.drawPath(crown,p);p.setShader(null);
        p.setColor(0xffffed89);c.drawRoundRect(-11,4,11,7,1.5f,1.5f,p);
        for(int i=-1;i<=1;i++){
            float y=i==0?-11:-7;
            p.setColor(0xff85214b);c.drawCircle(14*i,y,2.8f,p);
            p.setColor(0xffffe046);c.drawCircle(14*i,y,1.95f,p);
            p.setColor(Color.WHITE);c.drawCircle(14*i-.5f,y-.6f,.72f,p);
        }
        p.setColor(0xffc32465);c.drawCircle(0,2,3.9f,p);p.setColor(0xffff649b);c.drawCircle(0,2,3,p);
        p.setColor(Color.WHITE);c.drawCircle(-.8f,.8f,1,p);c.restore();
    }
    private static int skin(Bitmap b,int[] a){
        int red=0,green=0,blue=0,n=0;
        for(int x:new int[]{-1,1})for(int dy=-2;dy<=2;dy++){
            int px=Math.max(0,Math.min(127,a[4]+x*(a[6]+1)));
            int color=b.getPixel(px*b.getWidth()/128,(a[5]+dy)*b.getHeight()/128);
            if(Color.alpha(color)<180)continue;
            red+=Color.red(color);green+=Color.green(color);blue+=Color.blue(color);n++;
        }
        return n==0?0xffffc2c8:Color.rgb(red/n,green/n,blue/n);
    }
    static void drop(Canvas c,Paint p,float scale){
        c.save();c.scale(scale,scale);p.setStyle(Paint.Style.FILL);
        p.setColor(0xff307ece);c.drawOval(-3,-4,3,4,p);
        p.setColor(0xff76eaff);c.drawOval(-2.5f,-4,2.5f,3.4f,p);
        p.setColor(Color.WHITE);c.drawCircle(-1,-1.4f,1,p);c.restore();
    }
}