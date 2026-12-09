package br.com.srsups.paradiseinhell;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SparkCastTest {
    private static final class Target implements CombatTarget {
        final float x,y;final DivineWard ward=new DivineWard();float health=100;boolean targetable=true;
        Target(float x,float y){this.x=x;this.y=y;ward.enable(true);ward.advance(2);}
        public float centerX(){return x;}public float centerY(){return y;}
        public float health(){return health;}public float maxHealth(){return 100;}public float strength(){return 1;}
        public void hurt(float value){health-=value;}
        public boolean targetable(){return targetable;}
        public DivineWard divineWard(){return ward;}
    }
    private static InsurgenceSpark earned(){var value=new InsurgenceSpark();value.setUnlocked(true);return value;}
    @Test void ruptureOpensTheWardWithoutDamageAndConsumesOnlyOneCooldown() {
        var spark=earned();var cast=new SparkCast();var target=new Target(60,0);
        assertEquals(SparkCast.Result.CAST,cast.tryCast(spark,0,0,100,0,List.of(target,target),(x,y,tx,ty)->true));
        assertFalse(target.ward.protectedNow());assertEquals(100,target.health());
        assertEquals(DivineWard.EXPOSED_SECONDS,target.ward.exposedRemaining());
        assertEquals(InsurgenceSpark.COOLDOWN,spark.cooldownRemaining());assertEquals(1,cast.cracks().size());
        assertEquals(SparkCast.Result.COOLING,cast.tryCast(spark,0,0,100,0,List.of(target),(x,y,tx,ty)->true));
        assertEquals(InsurgenceSpark.COOLDOWN,spark.cooldownRemaining());
    }
    @Test void rangeDirectionAndWallsMustEachPermitTheCastBeforeSpendingAnything() {
        var spark=earned();var cast=new SparkCast();
        for(Target target:List.of(new Target(101,0),new Target(-30,0),new Target(10,70))) {
            assertEquals(SparkCast.Result.NO_TARGET,cast.tryCast(spark,0,0,100,0,List.of(target),(x,y,tx,ty)->true));
            assertEquals(0,spark.cooldownRemaining());assertTrue(target.ward.protectedNow());
        }
        var target=new Target(60,0);
        assertEquals(SparkCast.Result.NO_TARGET,cast.tryCast(spark,0,0,100,0,List.of(target),(x,y,tx,ty)->false));
        assertEquals(0,spark.cooldownRemaining());
        assertEquals(SparkCast.Result.NO_TARGET,cast.tryCast(spark,0,0,0,0,List.of(target),(x,y,tx,ty)->true));
        assertEquals(0,spark.cooldownRemaining());
    }
    @Test void aLockedPowerAndAnAirborneOrUnprotectedEnemyCannotBeUsedAsATarget() {
        var cast=new SparkCast();var target=new Target(60,0);
        assertEquals(SparkCast.Result.LOCKED,cast.tryCast(new InsurgenceSpark(),0,0,100,0,List.of(target),(x,y,tx,ty)->true));
        var spark=earned();target.targetable=false;
        assertEquals(SparkCast.Result.NO_TARGET,cast.tryCast(spark,0,0,100,0,List.of(target),(x,y,tx,ty)->true));
        target.targetable=true;target.ward.breakOpen();
        assertEquals(SparkCast.Result.NO_TARGET,cast.tryCast(spark,0,0,100,0,List.of(target),(x,y,tx,ty)->true));
        assertTrue(spark.ready());
    }
    @Test void onlyProtectedEnemiesInsideTheConeAreAffectedByOnePulse() {
        var spark=earned();var cast=new SparkCast();var first=new Target(60,0);var second=new Target(40,30);var behind=new Target(-20,0);
        assertEquals(SparkCast.Result.CAST,cast.tryCast(spark,0,0,100,0,List.of(first,second,behind),(x,y,tx,ty)->true));
        assertEquals(2,cast.cracks().size());assertFalse(first.ward.protectedNow());assertFalse(second.ward.protectedNow());
        assertTrue(behind.ward.protectedNow());assertEquals(100,behind.health());
    }
    @Test void transientPresentationExpiresWithoutChangingTheRunCooldownOrKeepingTargets() {
        var spark=earned();var cast=new SparkCast();
        cast.tryCast(spark,0,0,100,0,List.of(new Target(60,0)),(x,y,tx,ty)->true);
        assertTrue(cast.visible());assertFalse(cast.notice().isEmpty());
        cast.advance(2);assertFalse(cast.visible());assertTrue(cast.cracks().isEmpty());assertEquals("",cast.notice());
        assertEquals(InsurgenceSpark.COOLDOWN,spark.cooldownRemaining());
        cast.clear();assertTrue(cast.cracks().isEmpty());
    }
}
