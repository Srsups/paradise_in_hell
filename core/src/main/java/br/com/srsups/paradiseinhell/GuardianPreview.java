package br.com.srsups.paradiseinhell;

import java.util.List;
import java.util.Map;

/** Presentation fixture, deliberately outside the campaign region and the character's saved attempt. */
public final class GuardianPreview {
    private static final RegionDefinition REGION=new RegionDefinition("guardian-presentation","Encontro com o Guardião","preview",
        List.of(new ArenaDefinition("preview","Prévia do encontro","",ArenaDefinition.Kind.BOSS_ROOM,140,Map.of(),List.of())));
    private GuardianPreview(){}
    public static RunSession session(Profession profession){
        return RunSession.campaign(REGION,java.util.Objects.requireNonNull(profession),PermanentBonuses.NONE,GameDifficulty.MEDIUM);
    }
}
