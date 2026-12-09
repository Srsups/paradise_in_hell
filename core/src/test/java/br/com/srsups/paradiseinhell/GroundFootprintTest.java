package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GroundFootprintTest {
    @Test void aGroundCircleTouchesOpaquePixelsInsteadOfTheSpritePadding(){
        SpriteHitbox body=new SpriteHitbox(SpriteHitbox.Shape.fromAlpha(16,16,(x,y)->x>=6&&x<10&&y>=4&&y<12?255:0))
            .place(0,0,16,16,false,false);
        assertFalse(body.overlapsCircle(0,8,5.5f));
        assertTrue(body.overlapsCircle(0,8,6.1f));
        assertTrue(body.overlapsCircle(8,8,0));
        assertFalse(body.overlapsCircle(8,30,4));
    }
    @Test void scaleFlipsAndTransparentHolesRemainConsistentWithTheDisplayedFrame(){
        SpriteHitbox body=new SpriteHitbox(SpriteHitbox.Shape.fromAlpha(4,4,(x,y)->x==0&&y==0?255:0))
            .place(100,50,32,32,false,false);
        assertTrue(body.overlapsCircle(104,78,1));assertFalse(body.overlapsCircle(128,54,1));
        body.place(100,50,32,32,true,true);
        assertFalse(body.overlapsCircle(104,78,1));assertTrue(body.overlapsCircle(128,54,1));
        SpriteHitbox ring=new SpriteHitbox(SpriteHitbox.Shape.fromAlpha(16,16,(x,y)->x<2||x>=14||y<2||y>=14?255:0))
            .place(0,0,16,16,false,false);
        assertFalse(ring.overlapsCircle(8,8,5));assertTrue(ring.overlapsCircle(8,8,6.1f));
        assertThrows(IllegalArgumentException.class,()->ring.overlapsCircle(8,8,Float.NaN));
    }
}
