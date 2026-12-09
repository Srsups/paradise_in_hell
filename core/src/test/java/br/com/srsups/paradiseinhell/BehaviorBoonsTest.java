package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BehaviorBoonsTest {
    private static final CombatEffects.LineOfSight CLEAR=(x,y,tx,ty)->true;
    private static AdvancedCombatTest.Target target(float x,float y){return new AdvancedCombatTest.Target(x,y);}
    private static String json(JsonValue value){return value.toJson(JsonWriter.OutputType.json);}
    private static JsonValue copy(JsonValue value){return new JsonReader().parse(json(value));}
    private static CombatEffects tracking(EnumMap<DamageSource,Float> damage){
        return new CombatEffects((target,amount,source)->{float before=target.health();target.hurt(amount);damage.merge(source,before-target.health(),Float::sum);});
    }
    @Test void parryIsOfferedOnlyToMeleeWeaponsAndTheSorceressButTheOtherNewBoonsAreUniversal(){
        for(Profession profession:Profession.values()) {
            RunSession run=RunSession.demo(profession);
            boolean eligible=profession.weapon.isMelee()||profession==Profession.FEITICEIRA;
            assertEquals(eligible,Upgrade.APARO.availableIn(run));
            assertTrue(Upgrade.RASTRO_DE_BRASA.availableIn(run));assertTrue(Upgrade.FOCO_DE_APOLO.availableIn(run));
            if(eligible){Upgrade.APARO.apply(run.player());assertEquals(1,run.player().boons().rank(Upgrade.APARO));}
            else assertThrows(IllegalArgumentException.class,()->Upgrade.APARO.apply(run.player()));
            for(int draw=0;draw<100;draw++)
                if(!eligible)assertFalse(UpgradeChoices.draw(run,3,new Random(draw)).contains(Upgrade.APARO));
        }
        PlayerState farmer=new PlayerState(Profession.FAZENDEIRO);farmer.switchTool();
        assertTrue(Upgrade.parryEligible(farmer.getWeapon()));
    }
    @Test void fireTrailSpawnsOncePerEligibleDashAndUsesCapturedDps(){
        PlayerState player=new PlayerState();Upgrade.RASTRO_DE_BRASA.apply(player);player.tryDash();
        float expected=player.dps()*.35f;player.aumentarDano(1);
        CombatEffects effects=new CombatEffects();effects.dash(player,10,20);effects.dash(player,30,40);
        assertEquals(1,effects.zones().size());var zone=effects.zones().getFirst();
        assertEquals(10,zone.x);assertEquals(20,zone.y);assertEquals(expected,zone.dps,.0001f);
        player.advance(1);player.tryDash();effects.dash(player,0,0);assertEquals(1,effects.zones().size());
        player.advance(2);player.tryDash();effects.dash(player,50,60);assertEquals(2,effects.zones().size());
    }
    @Test void fireTrailDamageIsClampedToItsLifetimeAndSkipsWallsRangeAndUntargetableBodies(){
        PlayerState player=new PlayerState();Upgrade.RASTRO_DE_BRASA.apply(player);player.tryDash();
        var edge=target(26,0);var far=target(27,0);var blocked=target(0,20);
        var airborne=new AdvancedCombatTest.Target(5,0){@Override public boolean targetable(){return false;}};
        var damage=new EnumMap<DamageSource,Float>(DamageSource.class);CombatEffects effects=tracking(damage);effects.dash(player,0,0);
        effects.update(10,List.of(edge,far,blocked,airborne),(x,y,tx,ty)->ty==0);
        assertEquals(player.dps()*.35f*2,1000-edge.hp,.001f);
        assertEquals(1000,far.hp);assertEquals(1000,blocked.hp);assertEquals(1000,airborne.hp);
        assertTrue(effects.zones().isEmpty());assertEquals(1,damage.size());assertTrue(damage.containsKey(DamageSource.BURN));
        effects.update(10,List.of(edge),CLEAR);assertEquals(player.dps()*.35f*2,1000-edge.hp,.001f);
    }
    @Test void fireZonesClearAtRoomExitAndCannotProduceWeaponProcs(){
        PlayerState player=new PlayerState();Upgrade.RASTRO_DE_BRASA.apply(player);player.addShock();player.addBurn();player.tryDash();
        var victim=target(0,0);CombatEffects effects=new CombatEffects();effects.dash(player,0,0);
        effects.update(.5f,List.of(victim),CLEAR);assertFalse(effects.burning(victim));assertFalse(effects.cursed(victim));
        assertTrue(effects.flashes().stream().noneMatch(f->f.kind==CombatEffects.Kind.SHOCK||f.kind==CombatEffects.Kind.ASH_STORM));
        float before=victim.hp;effects.clear();effects.update(10,List.of(victim),CLEAR);assertEquals(before,victim.hp);
        assertTrue(effects.zones().isEmpty());effects.dash(player,0,0);assertTrue(effects.zones().isEmpty());
    }
    @Test void fireZonesHaveABoundedLiveCountEvenWithoutArenaUpdates(){
        PlayerState player=new PlayerState();Upgrade.RASTRO_DE_BRASA.apply(player);CombatEffects effects=new CombatEffects();
        for(int dash=0;dash<20;dash++){
            player.advance(3);player.tryDash();effects.dash(player,dash,0);
        }
        assertEquals(CombatEffects.FIRE_TRAIL_LIMIT,effects.zones().size());
    }
    @Test void tideRequiresThePairHitsAtTheCurrentPositionAndSharesTheEchoCooldown(){
        PlayerState player=new PlayerState();Upgrade.ECO_DO_ESTIGE.apply(player);Upgrade.POSEIDON.apply(player);player.tryDash();
        var current=target(30,0);var tideEdge=target(86,0);var far=target(87,0);
        var damage=new EnumMap<DamageSource,Float>(DamageSource.class);CombatEffects effects=tracking(damage);
        effects.dash(player,0,0,30,0,List.of(current,tideEdge,far),CLEAR);
        assertEquals(player.dps()*.35f,1000-current.hp,.001f);assertEquals(player.dps()*.35f,1000-tideEdge.hp,.001f);assertEquals(1000,far.hp);
        assertEquals(1,effects.echoes().size());assertTrue(effects.flashes().stream().anyMatch(f->f.kind==CombatEffects.Kind.TIDE));
        effects.update(.36f,List.of(current,tideEdge,far),CLEAR);
        assertEquals(player.dps()*(.35f+.6f),1000-current.hp,.001f);assertEquals(player.dps()*.35f,1000-tideEdge.hp,.001f);
        float before=current.hp;player.advance(1);player.tryDash();effects.dash(player,0,0,30,0,List.of(current),CLEAR);
        assertEquals(before,current.hp);assertTrue(effects.echoes().isEmpty());
        PlayerState solo=new PlayerState();Upgrade.ECO_DO_ESTIGE.apply(solo);solo.tryDash();CombatEffects single=new CombatEffects();
        single.dash(solo,0,0,30,0,List.of(current),CLEAR);assertEquals(before,current.hp);assertEquals(1,single.echoes().size());
    }
    @Test void tideAlsoRespectsWallsAndAirborneImmunity(){
        PlayerState player=new PlayerState();Upgrade.POSEIDON.apply(player);Upgrade.ECO_DO_ESTIGE.apply(player);player.tryDash();
        var blocked=target(10,10);var airborne=new AdvancedCombatTest.Target(5,0){@Override public boolean targetable(){return false;}};
        CombatEffects effects=new CombatEffects();effects.dash(player,0,0,0,0,List.of(blocked,airborne),(x,y,tx,ty)->ty==0);
        assertEquals(1000,blocked.hp);assertEquals(1000,airborne.hp);
    }
    @Test void focusChargesWhileStationaryLosesChargeOnMovementAndCannotBeKeptDuringCooldown(){
        PlayerState player=new PlayerState();Upgrade.FOCO_DE_APOLO.apply(player);
        player.boons().observeMotion(.74f,false);assertFalse(player.boons().focusReady());
        player.boons().observeMotion(.02f,false);assertTrue(player.boons().focusReady());
        player.boons().observeMotion(.01f,true);assertEquals(0,player.boons().focusProgress());
        player.boons().observeMotion(.75f,false);assertTrue(player.boons().tryFocus());
        player.boons().observeMotion(1,false);assertFalse(player.boons().focusReady());
        player.advance(3);player.boons().observeMotion(.75f,false);assertTrue(player.boons().focusReady());
    }
    @Test void focusConsumesOnlyAWeaponImpactHasOneGlobalCooldownAndCannotRecurse(){
        PlayerState player=new PlayerState();Upgrade.FOCO_DE_APOLO.apply(player);player.boons().observeMotion(.75f,false);
        var a=target(0,0);var edge=target(28,0);var far=target(29,0);var blocked=target(0,20);var targets=List.of(a,edge,far,blocked);
        var damage=new EnumMap<DamageSource,Float>(DamageSource.class);CombatEffects effects=tracking(damage);
        CombatEffects.LineOfSight line=(x,y,tx,ty)->ty==0;
        effects.onHit(player,a,targets,-20,0,line,false);assertTrue(player.boons().focusReady());assertFalse(damage.containsKey(DamageSource.SPELL));
        effects.onHit(player,a,targets,-20,0,line,true);assertFalse(player.boons().focusReady());
        assertEquals(player.dps()*.45f*2,damage.get(DamageSource.SPELL),.001f);assertEquals(1000,far.hp);assertEquals(1000,blocked.hp);
        for(int hit=0;hit<100;hit++)effects.onHit(player,a,targets,-20,0,line,true);
        assertEquals(player.dps()*.45f*2,damage.get(DamageSource.SPELL),.001f);
    }
    @Test void ashStormConsumesAnExistingBurnOnceAndDoesNotAppearFromFirstHitsOrTicks(){
        PlayerState player=new PlayerState();player.addBurn();player.addShock();var a=target(0,0);var b=target(20,0);var targets=List.of(a,b);
        var damage=new EnumMap<DamageSource,Float>(DamageSource.class);CombatEffects effects=tracking(damage);
        effects.onHit(player,a,targets,-20,0,CLEAR,true);assertTrue(effects.burning(a));
        assertTrue(effects.flashes().stream().noneMatch(f->f.kind==CombatEffects.Kind.ASH_STORM));
        effects.onHit(player,a,targets,-20,0,CLEAR,false);assertTrue(effects.burning(a));
        assertTrue(effects.flashes().stream().noneMatch(f->f.kind==CombatEffects.Kind.ASH_STORM));
        float before=damage.get(DamageSource.SHOCK);
        effects.onHit(player,a,targets,-20,0,CLEAR,true);
        assertFalse(effects.burning(a));assertEquals(player.dps()*.45f*2,damage.get(DamageSource.SHOCK)-before,.001f);
        for(int hit=0;hit<50;hit++)effects.onHit(player,a,targets,-20,0,CLEAR,true);
        assertEquals(1,effects.flashes().stream().filter(f->f.kind==CombatEffects.Kind.ASH_STORM).count());
        effects.update(2,targets,CLEAR);assertEquals(player.dps()*.45f*2,damage.get(DamageSource.SHOCK)-before,.001f);
    }
    @Test void ashStormSkipsWallsRangeAndAirborneTargetsAndNeverCreatesAnotherStorm(){
        PlayerState player=new PlayerState();player.addBurn();player.addShock();var a=target(0,0);var near=target(20,0);var far=target(33,0);var blocked=target(0,20);
        var airborne=new AdvancedCombatTest.Target(5,0){@Override public boolean targetable(){return false;}};
        var targets=List.of(a,near,far,blocked,airborne);CombatEffects effects=new CombatEffects();CombatEffects.LineOfSight line=(x,y,tx,ty)->ty==0;
        effects.onHit(player,a,targets,-20,0,line,true);float nearBefore=near.hp,farBefore=far.hp;
        effects.onHit(player,a,targets,-20,0,line,true);
        assertEquals(player.dps()*.45f,nearBefore-near.hp,.001f);assertEquals(farBefore,far.hp);
        assertEquals(1000,blocked.hp);assertEquals(1000,airborne.hp);assertFalse(effects.burning(near));
        assertEquals(1,effects.flashes().stream().filter(f->f.kind==CombatEffects.Kind.ASH_STORM).count());
    }
    @Test void pendingTrailFocusAndCooldownsRoundTripWithoutRearmingConsumedEffects(){
        PlayerState player=new PlayerState();Upgrade.RASTRO_DE_BRASA.apply(player);Upgrade.FOCO_DE_APOLO.apply(player);
        player.tryDash();player.boons().observeMotion(.75f,false);player.boons().tryAshStorm();
        BoonState restored=new BoonState();restored.restoreCheckpointState(copy(player.boons().checkpointState()));
        assertEquals(json(player.boons().checkpointState()),json(restored.checkpointState()));assertTrue(restored.focusReady());
        assertEquals(player.boons().takeFireTrail(),restored.takeFireTrail());assertEquals(0,restored.takeFireTrail());
        assertTrue(restored.tryFocus());assertFalse(restored.tryFocus());assertFalse(restored.tryAshStorm());
        BoonState consumed=new BoonState();consumed.restoreCheckpointState(copy(restored.checkpointState()));
        assertEquals(0,consumed.takeFireTrail());assertFalse(consumed.tryFocus());assertFalse(consumed.tryAshStorm());
    }
    @Test void legacyBoonStatesUseDefaultsAndFutureOrInconsistentStatesDoNotMutateTheReceiver(){
        BoonState legacy=new BoonState();legacy.learn(Upgrade.FUROR);JsonValue old=copy(legacy.checkpointState());
        for(String field:List.of("version","fireTrailCooldown","pendingFireTrail","focusCharge","focusCooldown","ashStormCooldown"))old.remove(field);
        BoonState restored=new BoonState();restored.restoreCheckpointState(old);assertEquals(1,restored.rank(Upgrade.FUROR));assertFalse(restored.focusReady());assertEquals(0,restored.takeFireTrail());
        String before=json(restored.checkpointState());JsonValue future=copy(restored.checkpointState());future.get("version").set(2L,null);
        assertThrows(BoonState.UnsupportedVersion.class,()->restored.restoreCheckpointState(future));assertEquals(before,json(restored.checkpointState()));
        JsonValue invalid=copy(restored.checkpointState());invalid.get("focusCharge").set(.5d,null);
        assertThrows(IllegalArgumentException.class,()->restored.restoreCheckpointState(invalid));assertEquals(before,json(restored.checkpointState()));
        JsonValue duplicate=copy(restored.checkpointState());duplicate.addChild("version",new JsonValue(1L));
        assertThrows(IllegalArgumentException.class,()->restored.restoreCheckpointState(duplicate));
    }
    @Test void synergyDescriptionsTrackBothRequiredPowersAndNeverSpendAnything(){
        PlayerState player=new PlayerState();var locked=BoonSynergies.entries(player);assertEquals(2,locked.size());assertTrue(locked.stream().noneMatch(BoonSynergies.Entry::active));
        Upgrade.POSEIDON.apply(player);Upgrade.ECO_DO_ESTIGE.apply(player);player.addBurn();player.addShock();
        String before=json(player.checkpointState());assertTrue(BoonSynergies.entries(player).stream().allMatch(BoonSynergies.Entry::active));
        assertEquals(before,json(player.checkpointState()));assertThrows(UnsupportedOperationException.class,()->BoonSynergies.entries(player).clear());
    }
    @Test void offerTagsNameOnlyTheStillIncompleteCombinationThatWouldBeUnlocked(){
        PlayerState player=new PlayerState();assertTrue(BoonSynergies.completes(player,Upgrade.POSEIDON).isEmpty());
        Upgrade.ECO_DO_ESTIGE.apply(player);assertEquals(List.of("Maré do Estige"),BoonSynergies.completes(player,Upgrade.POSEIDON));
        Upgrade.POSEIDON.apply(player);assertTrue(BoonSynergies.completes(player,Upgrade.ECO_DO_ESTIGE).isEmpty());
        Upgrade.QUEIMADURA.apply(player);assertEquals(List.of("Tempestade de Cinzas"),BoonSynergies.completes(player,Upgrade.CHOQUE));
        String before=json(player.checkpointState());BoonSynergies.completes(player,Upgrade.CHOQUE);assertEquals(before,json(player.checkpointState()));
        Upgrade.CHOQUE.apply(player);assertTrue(BoonSynergies.completes(player,Upgrade.QUEIMADURA).isEmpty());
    }
}
