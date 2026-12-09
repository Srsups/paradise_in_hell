package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Directional ward rupture. It deals no damage and never invokes weapon/status procs. */
public final class SparkCast {
    public static final float RANGE=100, HALF_ANGLE=55, VISUAL_SECONDS=.45f;
    public enum Result { NONE, LOCKED, COOLING, NO_TARGET, CAST }
    public record Crack(float x,float y,float size) {}
    private final List<Crack> cracks=new ArrayList<>(4);
    private final List<Crack> view=Collections.unmodifiableList(cracks);
    private float x,y,remaining,noticeRemaining;
    private Result result=Result.NONE;

    public Result tryCast(InsurgenceSpark spark,float x,float y,float aimX,float aimY,
                          List<? extends CombatTarget> targets,CombatEffects.LineOfSight line) {
        if(!spark.unlocked())return Result.LOCKED;
        if(!spark.ready())return Result.COOLING;
        float dx=aimX-x,dy=aimY-y,length=(float)Math.sqrt(dx*dx+dy*dy);
        var eligible=new ArrayList<CombatTarget>(4);
        Set<CombatTarget> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        if(Float.isFinite(length)&&length>.001f)for(CombatTarget target:targets) {
            DivineWard ward=target.divineWard();
            if(!seen.add(target)||!target.targetable()||ward==null||!ward.protectedNow())continue;
            float tx=target.centerX()-x,ty=target.centerY()-y,distance=(float)Math.sqrt(tx*tx+ty*ty);
            if(distance>RANGE || distance>.001f && (dx*tx+dy*ty)/(length*distance)<Math.cos(Math.toRadians(HALF_ANGLE)))continue;
            if(!line.clear(x,y,target.centerX(),target.centerY()))continue;
            eligible.add(target);
            if(eligible.size()==8)break;
        }
        if(eligible.isEmpty()){result=Result.NO_TARGET;noticeRemaining=1.4f;return result;}
        if(!spark.tryActivate())return Result.COOLING;
        cracks.clear();
        for(CombatTarget target:eligible)if(target.divineWard().breakOpen())
            cracks.add(new Crack(target.centerX(),target.centerY(),target.floorBoss()?BossEncounter.DRAW_SIZE:32));
        this.x=x;this.y=y;remaining=VISUAL_SECONDS;
        result=Result.CAST;noticeRemaining=1.4f;
        return result;
    }
    public void advance(float delta) {
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid spark visual time");
        remaining=Math.max(0,remaining-delta);noticeRemaining=Math.max(0,noticeRemaining-delta);
        if(remaining==0)cracks.clear();
    }
    public List<Crack> cracks(){return view;}
    public float x(){return x;}
    public float y(){return y;}
    public boolean visible(){return remaining>0;}
    public float progress(){return 1-remaining/VISUAL_SECONDS;}
    public String notice(){return noticeRemaining==0?"":result==Result.CAST?"Proteção rompida — aproveite a abertura!"
        :result==Result.NO_TARGET?"Mire na proteção dourada a curta distância, sem obstáculos.":"";}
    public void clear(){cracks.clear();remaining=noticeRemaining=0;result=Result.NONE;}
}
