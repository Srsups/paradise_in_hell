package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParryTest {
    private static PlayerState learned(Profession profession){
        PlayerState player=new PlayerState(profession);player.boons().learn(Upgrade.APARO);return player;
    }
    private static String json(JsonValue value){return value.toJson(JsonWriter.OutputType.json);}
    private static PlayerState reload(PlayerState player){return PlayerState.fromCheckpointState(new JsonReader().parse(json(player.checkpointState())));}
    private static CombatHit front(CombatHit.Kind kind){return new CombatHit(20,10,0,kind);}
    private static final class Target implements CombatTarget {
        float health=100;
        public float centerX(){return 10;}public float centerY(){return 0;}
        public float health(){return health;}public float maxHealth(){return 100;}public float strength(){return 1;}
        public void hurt(float damage){health=Math.max(0,health-damage);}
    }
    @Test void learnedParryUsesTheFiveEligibleProfessionsAndBothFarmerTools(){
        for(Profession profession:Profession.values()){
            PlayerState player=learned(profession);
            boolean eligible=profession.weapon.isMelee()||profession.weapon==WeaponType.WAND;
            assertEquals(eligible,player.canParry(),profession.name());
            assertEquals(eligible,player.tryParry(1,0),profession.name());
            if(!eligible){assertEquals(100,player.getEstaminaAtual());assertFalse(player.parry().active());}
        }
        PlayerState farmer=learned(Profession.FAZENDEIRO);farmer.switchTool();
        assertEquals(WeaponType.SCYTHE,farmer.getWeapon());assertTrue(farmer.tryParry(1,0));
        assertFalse(new PlayerState(Profession.FERREIRO).tryParry(1,0));
    }
    @Test void oneFrontalHitCostsSevenNetStaminaAndTheWindowCannotBeReused(){
        PlayerState player=learned(Profession.FERREIRO);float health=player.getVida();
        assertTrue(player.tryParry(1,0));assertEquals(85,player.getEstaminaAtual());
        assertFalse(player.tryParry(0,1));assertEquals(85,player.getEstaminaAtual());
        assertTrue(player.receive(front(CombatHit.Kind.CONTACT),0,0));
        assertEquals(health,player.getVida());assertEquals(93,player.getEstaminaAtual());assertEquals(1,player.parry().successes());
        assertFalse(player.parry().active());
        assertFalse(player.receive(front(CombatHit.Kind.PROJECTILE),0,0));assertEquals(health-20,player.getVida());
        assertEquals(93,player.getEstaminaAtual());assertEquals(1,player.parry().successes());
    }
    @Test void missedWindowAndCooldownRequireANewAttemptAfterTimeAdvances(){
        PlayerState player=learned(Profession.FEITICEIRA);assertTrue(player.tryParry(1,0));
        player.advance(.19f);assertFalse(player.parry().active());
        float health=player.getVida();assertFalse(player.receive(front(CombatHit.Kind.PROJECTILE),0,0));assertEquals(health-20,player.getVida());
        assertFalse(player.tryParry(1,0));player.advance(1.62f);assertTrue(player.tryParry(1,0));
    }
    @Test void backsideGroundAndIneffectiveHitsNeverGrantAParryRefund(){
        for(CombatHit hit:List.of(new CombatHit(20,-10,0,CombatHit.Kind.CONTACT),front(CombatHit.Kind.GROUND),
                new CombatHit(0,10,0,CombatHit.Kind.PROJECTILE))){
            PlayerState player=learned(Profession.APOSTADOR);assertTrue(player.tryParry(1,0));
            assertFalse(player.receive(hit,0,0));assertEquals(85,player.getEstaminaAtual());assertEquals(0,player.parry().successes());
        }
        ParryState edge=new ParryState();edge.start(1,0);
        assertTrue(edge.absorb(new CombatHit(1,5,(float)(5*Math.sqrt(3)),CombatHit.Kind.PROJECTILE),0,0));
        edge=new ParryState();edge.start(1,0);
        double angle=Math.toRadians(60.1);
        assertFalse(edge.absorb(new CombatHit(1,(float)Math.cos(angle)*10,(float)Math.sin(angle)*10,CombatHit.Kind.PROJECTILE),0,0));
    }
    @Test void aParriedProjectileCannotMaskAnOverlappingGroundHitAndObserverKeepsTheDistinction(){
        PlayerState player=learned(Profession.FERREIRO);player.tryParry(1,0);float health=player.getVida();
        List<Boolean> flags=new ArrayList<>();List<Float> damage=new ArrayList<>();
        CombatDefense.Observer observer=new CombatDefense.Observer(){
            public void resolved(CombatHit hit,boolean blocked,float actual,boolean retaliated){fail("The extended observer must receive per-hit parry status");}
            @Override public void resolved(CombatHit hit,boolean blocked,float actual,boolean retaliated,boolean parried){flags.add(parried);damage.add(actual);}
        };
        boolean retaliation=CombatDefense.resolve(player,List.of(new CombatHit(30,10,0,CombatHit.Kind.PROJECTILE),
            new CombatHit(10,0,0,CombatHit.Kind.GROUND)),0,0,new Target(),new Random(0),DamageSink.DIRECT,observer);
        assertEquals(List.of(true,false),flags);assertEquals(List.of(0f,10f),damage);
        assertEquals(health-10,player.getVida());assertFalse(retaliation);
    }
    @Test void rareShieldRetaliationRemainsForOrdinaryGuardAndIsNotRolledForParry(){
        PlayerState player=learned(Profession.GUERREIRO);player.forgeWeapon();player.setGuard(true,1,0);player.tryParry(1,0);
        Target target=new Target();Random neverRoll=new Random(){@Override public double nextDouble(){throw new AssertionError("Parry may not roll rare shield retaliation");}};
        assertFalse(CombatDefense.resolve(player,List.of(front(CombatHit.Kind.CONTACT)),0,0,target,neverRoll));
        assertEquals(100,target.health);assertTrue(player.guarding());
        Random alwaysRoll=new Random(){@Override public double nextDouble(){return 0;}};
        assertTrue(CombatDefense.resolve(player,List.of(front(CombatHit.Kind.CONTACT)),0,0,target,alwaysRoll));
        assertEquals(100-player.getDano()*1.5f,target.health,.00001f);
        assertEquals(81,player.getEstaminaAtual());assertTrue(player.tryShoot());
    }
    @Test void dashingCancelsAWindowAndLowOrExhaustedStaminaCannotStartAnother(){
        PlayerState player=learned(Profession.APOSTADOR);player.tryParry(1,0);player.tryDash();
        assertTrue(player.isDashing());assertFalse(player.parry().active());assertFalse(player.tryParry(1,0));
        PlayerState warrior=learned(Profession.GUERREIRO);warrior.setGuard(true,1,0);
        for(int hit=0;hit<8;hit++)assertTrue(warrior.receive(front(CombatHit.Kind.CONTACT),0,0));
        assertEquals(4,warrior.getEstaminaAtual());assertFalse(warrior.tryParry(1,0));
        warrior.advance(.01f);warrior.recuperarEstamina(12);
        assertTrue(warrior.isExausto());assertFalse(warrior.tryParry(1,0));assertTrue(warrior.parry().ready());
    }
    @Test void exactCostCanStillCompleteItsWindowAfterBecomingExhausted(){
        PlayerState player=learned(Profession.GUERREIRO);player.setGuard(true,1,0);
        for(int hit=0;hit<7;hit++)player.receive(front(CombatHit.Kind.CONTACT),0,0);
        player.setGuard(false,1,0);assertEquals(16,player.getEstaminaAtual());
        assertTrue(player.tryParry(1,0));player.advance(.01f);assertTrue(player.isExausto());
        assertTrue(player.receive(front(CombatHit.Kind.PROJECTILE),0,0));assertEquals(1,player.parry().successes());
    }
    @Test void checkpointRestoresOnlyRemainingWindowsAndDoesNotRepeatAConsumedRefund(){
        PlayerState player=learned(Profession.FEITICEIRA);player.tryParry(2,3);player.advance(.07f);
        PlayerState restored=reload(player);assertEquals(json(player.checkpointState()),json(restored.checkpointState()));
        CombatHit hit=new CombatHit(20,2,3,CombatHit.Kind.PROJECTILE);
        assertTrue(player.receive(hit,0,0));assertTrue(restored.receive(hit,0,0));
        assertEquals(json(player.checkpointState()),json(restored.checkpointState()));
        restored=reload(restored);float stamina=restored.getEstaminaAtual(),health=restored.getVida();
        assertFalse(restored.receive(hit,0,0));assertEquals(stamina,restored.getEstaminaAtual());assertEquals(health-20,restored.getVida());
        JsonValue legacy=new PlayerState(Profession.FERREIRO).checkpointState();legacy.get("version").set(1L,null);legacy.remove("parry");legacy.remove("traversalStyle");
        for(String field:java.util.List.of("version","fireTrailCooldown","pendingFireTrail","focusCharge","focusCooldown","ashStormCooldown"))legacy.get("boons").remove(field);
        PlayerState old=PlayerState.fromCheckpointState(legacy);assertFalse(old.parry().active());assertTrue(old.parry().ready());
    }
    @Test void malformedOrFutureStateIsRejectedWithoutMutatingExistingParry(){
        ParryState state=new ParryState();state.start(1,0);String original=json(state.checkpointState());
        JsonValue bad=new JsonReader().parse(original);bad.get("window").set(.5d,null);
        assertThrows(IllegalArgumentException.class,()->state.restoreCheckpointState(bad));assertEquals(original,json(state.checkpointState()));
        JsonValue future=new JsonReader().parse(original);future.get("version").set(2L,null);
        assertThrows(ParryState.UnsupportedVersion.class,()->state.restoreCheckpointState(future));
        JsonValue invalidDirection=new JsonReader().parse(original);invalidDirection.get("directionX").set(0d,null);
        assertThrows(IllegalArgumentException.class,()->state.restoreCheckpointState(invalidDirection));
        PlayerState player=learned(Profession.FERREIRO);JsonValue snapshot=player.checkpointState();snapshot.get("version").set((long)PlayerState.CURRENT_VERSION+1,null);
        assertThrows(PlayerState.UnsupportedVersion.class,()->PlayerState.fromCheckpointState(snapshot));
    }
}
