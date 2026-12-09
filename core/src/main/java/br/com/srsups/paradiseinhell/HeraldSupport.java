package br.com.srsups.paradiseinhell;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Room-local, bounded protection. Rebuilds coverage instead of accumulating modifiers on enemies. */
public final class HeraldSupport {
    public interface Member extends CombatTarget {
        EnemyType getType();
        boolean isArcher();
        boolean isFlyer();
        boolean isSupport();
        default boolean isController(){return false;}
        StygianHerald herald();
        void setSupportSource(StygianHerald source);
    }
    private HeraldSupport(){}
    public static <T extends Member> void advance(float delta,List<T> enemies,CombatEffects.LineOfSight line,Predicate<? super T> visible){
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid support time");
        Objects.requireNonNull(enemies);Objects.requireNonNull(line);Objects.requireNonNull(visible);
        for(T enemy:enemies)if(enemy.isSupport()){
            StygianHerald herald=Objects.requireNonNull(enemy.herald());
            if(!enemy.targetable()){herald.cancel();continue;}
            herald.advance(delta,visible.test(enemy),nearest(enemy,enemies,line,null)!=null);
        }
        refresh(enemies,line,visible);
    }
    /** Zero elapsed time: death/despawn/occlusion cleanup cannot re-arm a chant or spend its cooldown. */
    public static <T extends Member> void refresh(List<T> enemies,CombatEffects.LineOfSight line,Predicate<? super T> visible){
        Objects.requireNonNull(enemies);Objects.requireNonNull(line);Objects.requireNonNull(visible);
        for(T enemy:enemies)enemy.setSupportSource(null);
        for(T source:enemies){
            if(!source.isSupport())continue;
            StygianHerald herald=Objects.requireNonNull(source.herald());
            if(!source.targetable()||!visible.test(source)){herald.cancel();continue;}
            if(!herald.active())continue;
            T first=nearest(source,enemies,line,null);
            if(first==null){herald.cancel();continue;}
            first.setSupportSource(herald);
            T second=nearest(source,enemies,line,first);
            if(second!=null)second.setSupportSource(herald);
        }
    }
    private static boolean eligible(Member enemy){
        return enemy.targetable()&&!enemy.floorBoss()&&!enemy.isSupport()&&!enemy.isArcher()&&!enemy.isFlyer()&&!enemy.isController()
            &&(enemy.getType()==EnemyType.COMMON||enemy.getType()==EnemyType.TANK);
    }
    private static <T extends Member> T nearest(T source,List<T> enemies,CombatEffects.LineOfSight line,T excluded){
        T result=null;float best=StygianHerald.RANGE*StygianHerald.RANGE;
        for(T target:enemies){
            if(target==source||target==excluded||!eligible(target))continue;
            float dx=source.centerX()-target.centerX(),dy=source.centerY()-target.centerY(),distance=dx*dx+dy*dy;
            if(distance<=best&&line.clear(source.centerX(),source.centerY(),target.centerX(),target.centerY())){
                // Keep the original list order as the deterministic tie-breaker.
                if(result==null||distance<best){result=target;best=distance;}
            }
        }
        return result;
    }
}
