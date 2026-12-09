package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianPreviewTest {
    @Test void everyProfessionCanBePresentedWithoutBindingOrCampaignProgress() {
        for(Profession profession:Profession.values()) {
            RunSession preview=GuardianPreview.session(profession);
            assertEquals(profession,preview.player().getProfession());
            assertNotEquals(RegionDefinition.PROTOTYPE_ID,preview.region().id());
            assertEquals(ArenaDefinition.Kind.BOSS_ROOM,preview.arena().kind());
            assertEquals("",preview.characterId());assertEquals(0,preview.attemptSequence());
            assertFalse(preview.questEnabled());assertFalse(preview.finished());assertFalse(preview.canSettle());
            assertFalse(preview.canClaimArenaReward());assertEquals(0,preview.earnedSouls());assertEquals(0,preview.earnedObols());
            assertEquals(RunSceneState.LEGACY,preview.guardianIntroState());
            assertThrows(IllegalStateException.class,()->preview.finishGuardianIntro(false));
        }
    }

    @Test void eachViewingHasFreshAttributesAndNoSharedMutableAttemptState() {
        RunSession first=GuardianPreview.session(Profession.CACADOR),second=GuardianPreview.session(Profession.CACADOR);
        assertNotEquals(first.id(),second.id());assertNotSame(first.player(),second.player());
        float life=second.player().getVida();first.player().sofrerDano(5);first.applyUpgrade(Upgrade.POSEIDON);
        assertEquals(life,second.player().getVida());assertEquals(0,second.rank(Upgrade.POSEIDON));
        assertThrows(NullPointerException.class,()->GuardianPreview.session(null));
    }
}
