package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TraversalStyleTest {
    @Test void theLongerDashChangesTimeAndFrequencyWhilePreservingEveryProfessionsSpeedAndCost(){
        for(Profession profession:Profession.values()){
            PlayerState normal=new PlayerState(profession),crossing=new PlayerState(profession);
            crossing.setTraversalStyle(TraversalStyle.TRAVESSIA);
            normal.tryDash();crossing.tryDash();
            assertEquals(normal.movementSpeed(),crossing.movementSpeed(),.0001f);
            assertEquals(80,normal.getEstaminaAtual());assertEquals(normal.getEstaminaAtual(),crossing.getEstaminaAtual());
            assertEquals(.1875f,crossing.dashDuration(),.00001f);assertEquals(1.5f,crossing.dashCooldown());
            normal.advance(.16f);crossing.advance(.16f);
            assertFalse(normal.isDashing());assertTrue(crossing.isDashing());
            crossing.advance(.028f);assertFalse(crossing.isDashing());
            normal.advance(.85f);crossing.advance(.822f);
            assertTrue(normal.canDash());assertFalse(crossing.canDash());
            crossing.advance(.5f);assertTrue(crossing.canDash());
        }
    }
    @Test void aCrossingDashDoesNotMakeContactOrGroundDamageInvulnerable(){
        for(CombatHit.Kind kind:CombatHit.Kind.values()){
            PlayerState player=new PlayerState();player.setTraversalStyle(TraversalStyle.TRAVESSIA);player.tryDash();
            float health=player.getVida();assertFalse(player.receive(new CombatHit(10,10,0,kind),0,0));
            assertEquals(health-10,player.getVida());
        }
    }
    @Test void activeStyleSnapshotsRoundTripWithTheirOwnDashBoundsAndLegacyVersionTwoDefaultsToNormal(){
        PlayerState player=new PlayerState();player.setTraversalStyle(TraversalStyle.TRAVESSIA);player.tryDash();player.advance(.01f);
        PlayerState loaded=PlayerState.fromCheckpointState(player.checkpointState());
        assertEquals(TraversalStyle.TRAVESSIA,loaded.traversalStyle());assertTrue(loaded.isDashing());
        assertEquals(player.dashCooldownRemaining(),loaded.dashCooldownRemaining());
        JsonValue legacy=new PlayerState().checkpointState();legacy.remove("traversalStyle");legacy.get("version").set(2L,null);
        assertEquals(TraversalStyle.NORMAL,PlayerState.fromCheckpointState(legacy).traversalStyle());
        legacy.addChild("traversalStyle",new JsonValue("TRAVESSIA"));
        assertThrows(IllegalArgumentException.class,()->PlayerState.fromCheckpointState(legacy));
    }
    @Test void snapshotsRejectDashTimersOutsideTheSelectedStyle(){
        JsonValue normal=new PlayerState().checkpointState();normal.get("dashTimer").set(.17d,null);
        assertThrows(IllegalArgumentException.class,()->PlayerState.fromCheckpointState(normal));
        PlayerState crossing=new PlayerState();crossing.setTraversalStyle(TraversalStyle.TRAVESSIA);
        JsonValue longTimer=crossing.checkpointState();longTimer.get("dashTimer").set(.2d,null);
        assertThrows(IllegalArgumentException.class,()->PlayerState.fromCheckpointState(longTimer));
        JsonValue longCooldown=crossing.checkpointState();longCooldown.get("dashCooldownTimer").set(1.51d,null);
        assertThrows(IllegalArgumentException.class,()->PlayerState.fromCheckpointState(longCooldown));
        JsonValue invalidStyle=crossing.checkpointState();invalidStyle.get("traversalStyle").set("UNKNOWN");
        assertThrows(IllegalArgumentException.class,()->PlayerState.fromCheckpointState(invalidStyle));
    }
    @Test void changingTheStyleCannotRefreshAnActiveDashCooldownOrAttack(){
        PlayerState player=new PlayerState();player.setTraversalStyle(TraversalStyle.TRAVESSIA);player.tryDash();
        assertThrows(IllegalStateException.class,()->player.setTraversalStyle(TraversalStyle.NORMAL));
        float cooldown=player.dashCooldownRemaining();player.setTraversalStyle(TraversalStyle.TRAVESSIA);
        assertEquals(cooldown,player.dashCooldownRemaining());
        player.advance(.3f);assertThrows(IllegalStateException.class,()->player.setTraversalStyle(TraversalStyle.NORMAL));
        player.advance(2);player.setTraversalStyle(TraversalStyle.NORMAL);assertTrue(player.tryShoot());
        assertThrows(IllegalStateException.class,()->player.setTraversalStyle(TraversalStyle.TRAVESSIA));
    }
    @Test void personalSelectionNeedsTheUnlockAndOldProfilesRemainNormalWithoutLosingCurrencies(){
        CampaignProfile profile=new CampaignProfile();profile.chooseProfession(Profession.CACADOR);profile.credit(12);
        assertThrows(IllegalStateException.class,()->profile.selectTraversalStyle(TraversalStyle.TRAVESSIA));
        assertTrue(profile.unlockTraversalStyle());assertFalse(profile.unlockTraversalStyle());
        profile.selectTraversalStyle(TraversalStyle.TRAVESSIA);
        CampaignProfile loaded=profile.copy();assertTrue(loaded.traversalUnlocked());assertEquals(12,loaded.obols());
        assertEquals(TraversalStyle.TRAVESSIA,loaded.traversalStyle());
        JsonValue legacy=new com.badlogic.gdx.utils.JsonReader().parse(new CampaignProfile().toJson());legacy.remove("traversalStyle");
        assertEquals(TraversalStyle.NORMAL,CampaignProfile.fromJson(legacy.toString()).traversalStyle());
        JsonValue invalid=new com.badlogic.gdx.utils.JsonReader().parse(new CampaignProfile().toJson());invalid.get("traversalStyle").set("TRAVESSIA");
        assertThrows(IllegalArgumentException.class,()->CampaignProfile.fromJson(invalid.toString()));
    }
}
