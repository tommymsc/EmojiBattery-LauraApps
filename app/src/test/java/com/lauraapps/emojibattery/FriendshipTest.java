package com.lauraapps.emojibattery;

import org.junit.Test;
import static org.junit.Assert.*;

public class FriendshipTest {
    @Test public void localDaysAndMilestones(){
        Friendship f=new Friendship("Luna",0,Long.MIN_VALUE);
        assertEquals(0,f.level());
        for(int day=1;day<=32;day++){
            long date=20000L+day*3;
            f=f.play(date);
            assertEquals(day,f.days);
            assertEquals("Luna",f.name);
            assertSame(f,f.play(date));
            assertSame(f,f.play(date-1));
            assertEquals(day>=30?5:day>=14?4:day>=7?3:day>=3?2:1,f.level());
            assertEquals(day>=30,f.remaining()==0);
            f=new Friendship(f.name,f.days,f.last);
        }
    }
    @Test public void eachPetHasOneKeyForAllColors(){
        java.util.Set<String> keys=new java.util.HashSet<>();
        for(int pet=0;pet<96;pet++){
            int theme=pet<12?pet:pet<94?ThemeCatalog.defaultNewTheme(pet-12):2000+(pet-94)*7;
            String key=Friendship.key(theme);
            assertTrue(keys.add(key));
            for(int p=0;p<7;p++)assertEquals(key,Friendship.key(ThemeCatalog.withPalette(theme,p)));
        }
        assertEquals(96,keys.size());
    }
    @Test public void namesKeepAccentsAndEmoji(){
        assertEquals("Lía 🐾",Friendship.clean("  Lía   🐾  "));
        assertEquals("",Friendship.clean(" \n\t "));
    }
}
