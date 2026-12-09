package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Bounded room-local ground threats. Warning placement and damage use the same fixed centers and radius. */
public final class DistillerFields {
    public static final float WARNING_SECONDS=StygianDistiller.CAST_SECONDS,ACTIVE_SECONDS=3.4f,RADIUS=22;
    public static final float HIT_INTERVAL=.8f,ESCAPE_RADIUS=36,PLAYER_CLEARANCE=13;
    public static final int MAX_ZONES=2,ESCAPE_SAMPLES=16;
    public interface Member extends CombatTarget {
        boolean isController();
        StygianDistiller distiller();
        float fieldDamage();
    }
    @FunctionalInterface public interface Footprint {boolean overlaps(float x,float y,float radius);}
    public record Threat(CombatHit hit,CombatTarget source) {}
    public static final class Zone {
        private final Member owner;
        private final StygianDistiller model;
        private final long generation;
        private final float x,y,damage,originX,originY;
        private float age;
        private Zone(Member owner,float x,float y){
            this.owner=owner;model=owner.distiller();generation=model.generation();
            this.x=x;this.y=y;damage=owner.fieldDamage();originX=owner.centerX();originY=owner.centerY();
        }
        public Member owner(){return owner;}
        public float x(){return x;}
        public float y(){return y;}
        public float radius(){return RADIUS;}
        public float damage(){return damage;}
        public boolean valid(){return owner.targetable()&&owner.isController()&&owner.distiller()==model
            &&model.generation()==generation&&age<WARNING_SECONDS+ACTIVE_SECONDS;}
        public boolean warning(){return valid()&&age<WARNING_SECONDS;}
        public boolean active(){return valid()&&age>=WARNING_SECONDS;}
        public float progress(){return Math.max(0,Math.min(1,warning()?age/WARNING_SECONDS:(age-WARNING_SECONDS)/ACTIVE_SECONDS));}
        public float remaining(){return Math.max(0,WARNING_SECONDS+ACTIVE_SECONDS-age);}
        /** Visual origin captured separately from the target; it follows no later movement. */
        public float originX(){return originX;}
        public float originY(){return originY;}
    }
    private final List<Zone> zones=new ArrayList<>(MAX_ZONES);
    private final List<Zone> zoneView=Collections.unmodifiableList(zones);
    private final List<Member> newCasts=new ArrayList<>(1);
    private final List<Member> castsView=Collections.unmodifiableList(newCasts);
    private EnemyNavigation navigation;
    private float hitCooldown;
    public List<Zone> zones(){return zoneView;}
    public List<Member> newCasts(){return castsView;}
    public float hitCooldownRemaining(){return hitCooldown;}

    public <T extends Member> void advance(float delta,List<T> members,float playerX,float playerY,
                                           EnemyNavigation navigation,Predicate<? super T> visible,boolean allowed){
        if(!Float.isFinite(delta)||delta<0||!Float.isFinite(playerX)||!Float.isFinite(playerY))
            throw new IllegalArgumentException("Invalid distiller world time or position");
        Objects.requireNonNull(members);Objects.requireNonNull(navigation);Objects.requireNonNull(visible);
        this.navigation=navigation;newCasts.clear();hitCooldown=Math.max(0,hitCooldown-delta);
        refresh(members,navigation,visible,allowed);
        for(T source:members){
            if(!source.isController())continue;
            StygianDistiller model=Objects.requireNonNull(source.distiller());
            if(delta>0&&source.targetable()&&allowed&&visible.test(source)&&model.ready()&&zones.size()<MAX_ZONES
                &&canPlace(source,playerX,playerY,navigation)){
                if(model.tryCast(playerX,playerY)){zones.add(new Zone(source,playerX,playerY));newCasts.add(source);}
            }
            model.advance(delta);
        }
        for(Zone zone:zones)zone.age=Math.min(WARNING_SECONDS+ACTIVE_SECONDS,zone.age+delta);
        zones.removeIf(zone->!zone.valid());
        // A long/suspended frame cannot play an obsolete warning or queue a catch-up throw.
        newCasts.removeIf(source->!source.targetable()||!source.distiller().casting());
    }

    /** Refresh only cancels stale coverage; it never starts or advances a cast. */
    public <T extends Member> void refresh(List<T> members,EnemyNavigation navigation,Predicate<? super T> visible,boolean allowed){
        Objects.requireNonNull(members);Objects.requireNonNull(navigation);Objects.requireNonNull(visible);
        this.navigation=navigation;
        for(T source:members)if(source.isController()){
            StygianDistiller model=Objects.requireNonNull(source.distiller());
            if(!allowed||!source.targetable()||!visible.test(source))model.suspend();else model.resume();
        }
        zones.removeIf(zone->{
            if(!members.contains(zone.owner)){zone.model.suspend();return true;}
            return !zone.valid();
        });
        newCasts.removeIf(source->!source.targetable()||!source.isController()||!source.distiller().casting()||!members.contains(source));
        if(!allowed){zones.clear();newCasts.clear();}
    }
    private boolean canPlace(Member source,float x,float y,EnemyNavigation navigation){
        float dx=x-source.centerX(),dy=y-source.centerY();
        if(dx*dx+dy*dy>StygianDistiller.RANGE*StygianDistiller.RANGE||!navigation.canOccupy(x,y)
            ||!navigation.clearLine(source.centerX(),source.centerY(),x,y)
            ||!Float.isFinite(source.fieldDamage())||source.fieldDamage()<=0)return false;
        // Even the shielded Warrior travels farther than 36 units during the 1.5-second warning.
        // A destination must clear both geometry and every earlier circle, including warnings.
        for(int i=0;i<ESCAPE_SAMPLES;i++){
            double angle=i*Math.PI*2/ESCAPE_SAMPLES;
            float tx=x+(float)Math.cos(angle)*ESCAPE_RADIUS,ty=y+(float)Math.sin(angle)*ESCAPE_RADIUS;
            if(!navigation.canOccupy(tx,ty)||!navigation.clearLine(x,y,tx,ty))continue;
            boolean safe=true;
            for(Zone zone:zones)if(zone.valid()){
                if(!safeRoute(x,y,tx,ty,zone.x,zone.y,RADIUS+PLAYER_CLEARANCE)){safe=false;break;}
            }
            if(safe)return true;
        }
        return false;
    }
    /** A free endpoint is insufficient if getting there crosses another field. */
    static boolean safeRoute(float x,float y,float tx,float ty,float cx,float cy,float radius){
        if(!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(tx)||!Float.isFinite(ty)
            ||!Float.isFinite(cx)||!Float.isFinite(cy)||!Float.isFinite(radius)||radius<0)return false;
        double sx=(double)x-cx,sy=(double)y-cy,ex=(double)tx-cx,ey=(double)ty-cy;
        double r2=(double)radius*radius;
        if(ex*ex+ey*ey<=r2)return false;
        double dx=(double)tx-x,dy=(double)ty-y,dot=sx*dx+sy*dy;
        // Inside a previous circle, allow escape only while continuously moving away.
        if(sx*sx+sy*sy<=r2)return dot>=0;
        double length=dx*dx+dy*dy,t=length==0?0:Math.max(0,Math.min(1,-dot/length));
        double nearestX=sx+t*dx,nearestY=sy+t*dy;
        return nearestX*nearestX+nearestY*nearestY>r2;
    }
    /** Overlapping pools share one tick: only the strongest eligible hit is resolved. */
    public Threat pollHit(float playerX,float playerY,float playerRadius){
        if(!Float.isFinite(playerRadius)||playerRadius<0)
            throw new IllegalArgumentException("Invalid distiller hit footprint");
        return pollHit(playerX,playerY,(x,y,radius)->{
            float dx=playerX-x,dy=playerY-y,total=radius+playerRadius;return dx*dx+dy*dy<=total*total;
        });
    }
    /** Sprite masks may supply their actual opaque contact instead of a circular approximation. */
    public Threat pollHit(float playerX,float playerY,Footprint footprint){
        if(!Float.isFinite(playerX)||!Float.isFinite(playerY))throw new IllegalArgumentException("Invalid distiller hit position");
        Objects.requireNonNull(footprint);
        if(hitCooldown>0||navigation==null)return null;
        Zone selected=null;
        for(Zone zone:zones)if(zone.active()){
            if(footprint.overlaps(zone.x,zone.y,RADIUS)&&navigation.clearLine(zone.x,zone.y,playerX,playerY)
                &&(selected==null||zone.damage>selected.damage))selected=zone;
        }
        if(selected==null)return null;
        hitCooldown=HIT_INTERVAL;
        return new Threat(new CombatHit(selected.damage,selected.x,selected.y,CombatHit.Kind.GROUND,
            StygianDistiller.NAME+" (miasma)"),selected.owner);
    }
    public void clear(){
        for(Zone zone:zones)zone.model.cancel();
        zones.clear();newCasts.clear();hitCooldown=0;navigation=null;
    }
}
