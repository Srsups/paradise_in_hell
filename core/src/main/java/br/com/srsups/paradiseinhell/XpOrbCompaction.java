package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.LongMap;
import java.util.List;
import java.util.Objects;

/** Arena-local consolidation of distant crystals. It never advances movement or awards experience. */
public final class XpOrbCompaction {
    public static final float CELL_SIZE=8f;
    public static final int ACTIVATION_COUNT=256;
    private static final double CELL_DIAGONAL=Math.sqrt(2)*CELL_SIZE;
    private static final float COLLECTION_RADIUS=14f;
    private final LongMap<OrbeXP> cells=new LongMap<>();

    /**
     * Compact an arena's mutable list in place, retaining its order and the first position in each cell.
     * Orb coordinates describe the lower-left corner; attraction and cell membership use their centers.
     * Returns the number of visual entities removed, not XP. Overflow retains another crystal.
     */
    public int compact(List<OrbeXP> orbs,float playerCenterX,float playerCenterY,float attractionRadius) {
        Objects.requireNonNull(orbs);
        if(!Float.isFinite(playerCenterX)||!Float.isFinite(playerCenterY)
            ||!Float.isFinite(attractionRadius)||attractionRadius<0)
            throw new IllegalArgumentException("Invalid XP attraction area");
        int size=orbs.size();
        if(size<=ACTIVATION_COUNT)return 0;
        double protectedRadius=Math.max(COLLECTION_RADIUS,attractionRadius)+CELL_DIAGONAL;
        double protectedDistanceSquared=protectedRadius*protectedRadius;
        int kept=0;
        try {
            for(int index=0;index<size;index++) {
                OrbeXP orb=orbs.get(index);
                double x=(double)orb.x+3,y=(double)orb.y+3,dx=x-playerCenterX,dy=y-playerCenterY;
                if(Float.isFinite(orb.x)&&Float.isFinite(orb.y)&&orb.valorXP>0
                    &&dx*dx+dy*dy>protectedDistanceSquared) {
                    double cellX=Math.floor(x/CELL_SIZE),cellY=Math.floor(y/CELL_SIZE);
                    // Out-of-range casts saturate in Java; preserve such entities rather than aliasing distant cells.
                    if(cellX>=Integer.MIN_VALUE&&cellX<=Integer.MAX_VALUE
                        &&cellY>=Integer.MIN_VALUE&&cellY<=Integer.MAX_VALUE) {
                        long key=((long)(int)cellX<<32)^((long)(int)cellY&0xffffffffL);
                        OrbeXP first=cells.get(key);
                        if(first!=null&&first.absorb(orb.valorXP))continue;
                        cells.put(key,orb);
                    }
                }
                if(kept!=index)orbs.set(kept,orb);
                kept++;
            }
            if(kept<size)orbs.subList(kept,size).clear();
            return size-kept;
        } finally {
            cells.clear();
        }
    }

    /** No orb references survive a call; this is also safe during an arena's disposal. */
    public void clear(){cells.clear();}
}
