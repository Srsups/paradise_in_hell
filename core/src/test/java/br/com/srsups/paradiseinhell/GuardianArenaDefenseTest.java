package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianArenaDefenseTest {
    private static GuardianArena active(){
        GuardianArena arena=new GuardianArena();
        for(int frame=0;frame<60&&arena.phase()!=GuardianArena.Phase.ACTIVE;frame++)arena.advance(.05f,true,false);
        assertEquals(GuardianArena.Phase.ACTIVE,arena.phase());return arena;
    }
    private static void resolve(BossEncounter boss,PlayerState player,List<CombatHit> resolved){
        CombatHit floor=active().pollHit((x,y,r)->true);
        assertNotNull(floor);
        CombatDefense.resolve(player,List.of(new CombatHit(30,10,0,CombatHit.Kind.PROJECTILE),floor),
            0,0,boss,new Random(){@Override public double nextDouble(){return 0;}},DamageSink.DIRECT,
            (hit,blocked,actual,counter)->resolved.add(hit));
    }
    private static PlayerState guarded(){
        PlayerState player=new PlayerState(Profession.GUERREIRO);player.forgeWeapon();player.setGuard(true,1,0);
        assertTrue(player.guarding());return player;
    }
    @Test void lethalShieldRetaliationCancelsTheAlreadyQueuedOwnerFloorHit(){
        BossEncounter boss=new BossEncounter();boss.hurt(boss.maxHealth()-1);
        PlayerState player=guarded();float health=player.getVida();var resolved=new ArrayList<CombatHit>();
        resolve(boss,player,resolved);
        assertTrue(boss.defeated());assertEquals(health,player.getVida());
        assertEquals(1,resolved.size());assertEquals(CombatHit.Kind.PROJECTILE,resolved.getFirst().kind());
    }
    @Test void aNonlethalBlockedShotStillCannotHideTheActiveArenaFloor(){
        BossEncounter boss=new BossEncounter();boss.hurt(boss.maxHealth()/2);
        PlayerState player=guarded();float health=player.getVida();var resolved=new ArrayList<CombatHit>();
        resolve(boss,player,resolved);
        assertFalse(boss.defeated());assertEquals(health-GuardianArena.DAMAGE,player.getVida());
        assertEquals(List.of(CombatHit.Kind.PROJECTILE,CombatHit.Kind.GROUND),resolved.stream().map(CombatHit::kind).toList());
    }
}
