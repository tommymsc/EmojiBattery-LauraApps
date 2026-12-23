package com.lauraapps.emojibattery;
import org.junit.Test;
import static org.junit.Assert.*;
public class PetAlbumTest {
    @Test public void catalogIsPartitionedWithoutGaps(){
        int[] found=new int[6];int count=0;
        for(int g=0;g<PetAlbum.GROUPS;g++){
            for(int k=0;k<PetAlbum.size(g);k++){
                int id=PetAlbum.START[g]+k;
                assertEquals(count++,id);
                assertEquals(g,PetAlbum.group(id));
                assertEquals(g<12?-1:g-12,PremiumPacks.pack(id-ThemeCatalog.COUNT));
                found[PetAlbum.rarity(id)]++;
            }
        }
        assertEquals(ThemeCatalog.COUNT+ThemeCatalog.NEW_COUNT,count);
        for(int n:found)assertTrue(n>0);
    }
    @Test public void palettesDoNotCreateExtraDesigns(){
        for(int i=0;i<ThemeCatalog.NEW_COUNT;i++)
            for(int k=0;k<7;k++)assertEquals(24+i,PetAlbum.index(ThemeCatalog.withPalette(ThemeCatalog.defaultNewTheme(i),k)));
        for(int i=0;i<24;i++)assertEquals(i,PetAlbum.index(i));
    }
}