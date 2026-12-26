package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;

public class MascotMotionTest {
    @Test public void allDesignsStayInsideFrame(){
        java.util.Set<Integer> kinds=new java.util.HashSet<>();
        for(int id=0;id<ThemeCatalog.COUNT+ThemeCatalog.NEW_COUNT;id++){
            int theme=id<ThemeCatalog.COUNT?id:ThemeCatalog.newTheme(id-ThemeCatalog.COUNT,0);
            MascotMotion m=new MascotMotion(theme);
            kinds.add(m.kind);
            JointMotion joints=new JointMotion(m.id);
            float max=0;
            for(int t=0;t<m.period;t+=13){
                m.sample(t);
                assertTrue(Math.abs(m.x)<=68 && m.y>=-80 && m.y<=30 && Math.abs(m.angle)<=18);
                assertTrue(m.wide>=.88f&&m.wide<=1.12f&&m.tall>=.88f&&m.tall<=1.12f);
                joints.update(m.seconds,1,0,Mood.PLAY);
                max=Math.max(max,Math.abs(m.y));
            }
            assertTrue(max>19);
            m.sample(m.period);
            assertEquals(0f,m.x,0.001f);
            assertEquals(0f,m.y,0.001f);
            assertEquals(0f,m.angle,0.001f);
            if(theme>=1000)assertEquals(m.period,new MascotMotion(theme+6).period);
        }
        assertEquals(14,kinds.size());
    }

    @Test public void simultaneousMotionsKeepTriangleOrientation() throws ReflectiveOperationException {
        java.lang.reflect.Field coords=JointMotion.class.getDeclaredField("xy");
        coords.setAccessible(true);
        int line=(JointMotion.N+1)*2;
        for(int id=0;id<96;id++){
            JointMotion joints=new JointMotion(id);
            float[] xy=(float[])coords.get(joints);
            for(int t=0;t<660;t++){
                joints.update(t/30f,1,t<330?0:1,Mood.PLAY);
                // Verify eye and mouth regions remain rigid, including combined gestures.
                int[] points=FaceArt.marks(id);
                int first=-1;
                for(int q=0;q<6;q+=2){
                    int x=Math.round(points[q]*JointMotion.N/128f);
                    int y=Math.round(points[q+1]*JointMotion.N/128f);
                    int k=y*line+x*2;
                    if(first<0){first=k;continue;}
                    double actual=Math.hypot(xy[k]-xy[first],xy[k+1]-xy[first+1]);
                    double expected=128.0/JointMotion.N*Math.hypot(x-first%line/2,y-first/line);
                    assertEquals(expected,actual,.001);
                }
                for(int row=0;row<JointMotion.N;row++)for(int col=0;col<JointMotion.N;col++){
                    int a=row*line+col*2,b=a+2,c=a+line,d=c+2;
                    if(!(cross(xy,a,b,c)>0 && cross(xy,d,c,b)>0))
                        fail("Fold at id "+id+" frame "+t+" cell "+row+","+col);
                }
            }
        }
    }

    private static float cross(float[] v,int a,int b,int c){
        return (v[b]-v[a])*(v[c+1]-v[a+1])-(v[b+1]-v[a+1])*(v[c]-v[a]);
    }
}
