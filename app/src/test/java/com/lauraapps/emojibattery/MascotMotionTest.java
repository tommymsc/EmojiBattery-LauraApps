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
            float max=0;
            for(int t=0;t<m.period;t+=13){
                m.sample(t);
                assertTrue(Math.abs(m.x)<=68 && m.y>=-80 && m.y<=30 && Math.abs(m.angle)<=18);
                assertTrue(m.wide>=.88f&&m.wide<=1.12f&&m.tall>=.88f&&m.tall<=1.12f);
                m.pose(237,237,-65);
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
}