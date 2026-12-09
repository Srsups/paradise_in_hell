package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CharacterSheetTest {
    private static RegionDefinition region() {
        return new RegionDefinition(RegionDefinition.PROTOTYPE_ID,"Submundo de teste","estige",List.of(
            new ArenaDefinition("estige","Estige","",ArenaDefinition.Kind.COMBAT,0,
                Map.of(EnemyType.COMMON,1),List.of("portoes")),
            new ArenaDefinition("portoes","Tártaro","",ArenaDefinition.Kind.BOSS_ROOM,0,Map.of(),List.of())));
    }
    private static CampaignProfile profile(Profession profession) {
        CampaignProfile profile=new CampaignProfile();profile.createCharacter(profession,GameDifficulty.MEDIUM);return profile;
    }
    private static RunSession run(CampaignProfile profile) {
        RunSession run=RunSession.campaign(region(),profile.profession(),profile.bonuses(),profile.difficulty(),new RunRandom(19));
        run.bindCharacter(profile.characterId());
        if(profile.weaponRarity()==WeaponRarity.RARE)run.player().forgeWeapon();
        run.prepareFarmerQuest(profile.farmerQuest());
        return run;
    }
    private static void buy(CampaignProfile profile,PermanentAttribute attribute,int count) {
        profile.credit(500);
        for(int i=0;i<count;i++)assertTrue(profile.buy(attribute));
    }
    private static void forge(CampaignProfile profile) {
        assertTrue(profile.claimForgeMaterial(RegionDefinition.PROTOTYPE_ID));profile.forgeWeapon();
    }
    private static CharacterSheet.Stat stat(CharacterSheet sheet,String name) {
        return sheet.stats().stream().filter(value->value.label().equals(name)).findFirst().orElseThrow();
    }
    private static String json(JsonValue value){return value.toJson(JsonWriter.OutputType.json);}

    @Test void allNineClassesCompareTheActualWeaponAgainstTheirOwnClassAndPermanentBases() {
        for(Profession profession:Profession.values()) {
            CampaignProfile profile=profile(profession);
            buy(profile,PermanentAttribute.STRENGTH,2);buy(profile,PermanentAttribute.AGILITY,1);
            forge(profile);RunSession run=run(profile);run.applyUpgrade(Upgrade.FORCA);run.applyUpgrade(Upgrade.CADENCIA);
            CharacterSheet sheet=CharacterSheet.forRun(run,profile,new SharedProgress());
            assertTrue(sheet.permanentKnown());assertTrue(sheet.inRun());assertFalse(sheet.demo());
            assertEquals(profession,sheet.profession());assertEquals(profession.weapon,sheet.weapon());
            assertEquals(WeaponRarity.RARE,sheet.rarity());assertEquals(10,sheet.stats().size());
            CharacterSheet.Stat damage=stat(sheet,"Dano da arma");
            assertEquals(profession.weapon.damage,damage.base(),.0001f);
            assertEquals(profession.weapon.damage*1.25f*1.1f,damage.permanent(),.0001f);
            assertEquals(run.player().getDano(),damage.current(),.0001f);
            assertEquals(1/profession.weapon.interval,stat(sheet,"Ataques por segundo").base(),.0001f);
            assertEquals(run.player().attacksPerSecond(),stat(sheet,"Ataques por segundo").current(),.0001f);
            assertEquals(profession.baseSpeed*1.03f,stat(sheet,"Caminhada normal").permanent(),.0001f);
            assertEquals(WeaponRarity.power(profession.weapon),sheet.weaponPower());
        }
    }

    @Test void farmersCurrentToolChangesAllThreeColumnsWithoutChangingTheLiveCooldownOrTool() {
        CampaignProfile profile=profile(Profession.FAZENDEIRO);buy(profile,PermanentAttribute.STRENGTH,1);forge(profile);
        RunSession run=run(profile);run.applyUpgrade(Upgrade.CADENCIA);assertTrue(run.player().tryShoot());
        for(WeaponType weapon:List.of(WeaponType.RAKE,WeaponType.SCYTHE)) {
            if(run.player().getWeapon()!=weapon)assertTrue(run.player().switchTool());
            String before=json(run.checkpointState());CharacterSheet sheet=CharacterSheet.forRun(run,profile,null);
            assertEquals(weapon,sheet.weapon());
            assertEquals(weapon.damage,stat(sheet,"Dano da arma").base());
            assertEquals(weapon.damage*1.25f*1.05f,stat(sheet,"Dano da arma").permanent(),.0001f);
            assertEquals(1/weapon.interval,stat(sheet,"Ataques por segundo").base(),.0001f);
            assertEquals(run.player().attacksPerSecond(),stat(sheet,"Ataques por segundo").current());
            assertEquals(WeaponRarity.power(weapon),sheet.weaponPower());assertEquals(before,json(run.checkpointState()));
        }
    }

    @Test void armorHealthStaminaAndTemporaryBonusesAreReportedByTheirRealStateApis() {
        CampaignProfile profile=profile(Profession.CACADOR);
        for(PermanentAttribute attribute:PermanentAttribute.values())buy(profile,attribute,2);
        RunSession run=run(profile);
        for(Upgrade upgrade:List.of(Upgrade.VIDA,Upgrade.RESISTENCIA,Upgrade.VELOCIDADE,Upgrade.INTELIGENCIA,Upgrade.MAGNETISMO))run.applyUpgrade(upgrade);
        run.player().sofrerDano(10);run.player().tryDash();
        CharacterSheet sheet=CharacterSheet.forRun(run,profile,null);
        assertEquals(profile.profession().baseHealth*1.2f,stat(sheet,"Vida máxima").permanent(),.0001f);
        assertEquals(run.player().getVidaMaxima(),stat(sheet,"Vida máxima").current());
        assertEquals(profile.profession().baseHealth,sheet.stats().getFirst().base());
        assertEquals(6,stat(sheet,"Armadura").permanent(),.0001f);
        assertEquals(16,stat(sheet,"Armadura").current(),.0001f);
        assertEquals(110,stat(sheet,"Estamina máxima").permanent(),.0001f);
        assertEquals(11.6f,stat(sheet,"Recuperação normal").permanent(),.0001f);
        assertEquals(2.5f,stat(sheet,"XP recebida").current(),.0001f);
        assertEquals(68,stat(sheet,"Raio de coleta de XP").current(),.0001f);
        assertEquals(run.player().getVida(),sheet.health());assertEquals(run.player().getEstaminaAtual(),sheet.stamina());
        assertTrue(sheet.conditions().stream().anyMatch(line->line.startsWith("Dash ativo:")));
    }

    @Test void transientMovementPressureIsSeparateFromNormalWalkingAndShieldRegenerationIsDescribedAccurately() {
        CampaignProfile profile=profile(Profession.GUERREIRO);RunSession run=run(profile);
        run.player().setWalkingSpeedLimit(24);
        CharacterSheet pressure=CharacterSheet.forRun(run,profile,null);
        assertEquals(Profession.GUERREIRO.baseSpeed,stat(pressure,"Caminhada normal").current());
        assertTrue(pressure.conditions().stream().anyMatch(line->line.contains("24/s (reduzido)")));
        run.player().setGuard(true,1,0);String before=json(run.checkpointState());
        CharacterSheet guarding=CharacterSheet.forRun(run,profile,null);
        assertTrue(guarding.conditions().stream().anyMatch(line->line.contains("recuperação de estamina suspensa")));
        assertEquals(before,json(run.checkpointState()));
    }

    @Test void readingLowHealthFuryActiveAmparoAndDashMagnetNeverConsumesOrAdvancesThoseWindows() {
        CampaignProfile profile=profile(Profession.CACADOR);RunSession run=run(profile);
        for(Upgrade upgrade:List.of(Upgrade.FUROR,Upgrade.AMPARO,Upgrade.RASTRO))run.applyUpgrade(upgrade);
        run.player().sofrerDano(70);run.player().tryDash();
        String before=json(run.checkpointState());
        CharacterSheet sheet=CharacterSheet.forRun(run,profile,new SharedProgress());
        for(int i=0;i<20;i++)assertEquals(sheet,CharacterSheet.forRun(run,profile,new SharedProgress()));
        assertEquals(run.player().getDano(),stat(sheet,"Dano da arma").current());
        assertEquals(132,stat(sheet,"Raio de coleta de XP").current(),.0001f);
        assertTrue(sheet.conditions().stream().anyMatch(line->line.startsWith("Amparo ativo:")));
        assertEquals(before,json(run.checkpointState()),"The clocks, random generators, attacks, effect windows and statistics remain identical");
    }

    @Test void resourcesAndProgressKeepPersonalSharedAndPendingAmountsDistinctWithoutCollectingThem() {
        CampaignProfile profile=profile(Profession.CACADOR);profile.credit(23);profile.acceptFarmerQuest();
        SharedProgress shared=new SharedProgress();shared.credit(1200);shared.unlockNecromancer();shared.preserveFarmerUnlock();
        long seed=0;
        for(;seed<100_000;seed++){RunRandom random=new RunRandom(seed);random.nextFloat();if(random.nextFloat()<RunEncounters.MATERIAL_CHANCE)break;}
        assertTrue(seed<100_000);
        RunSession run=RunSession.campaign(region(),profile.profession(),profile.bonuses(),profile.difficulty(),new RunRandom(seed));
        run.bindCharacter(profile.characterId());run.prepareFarmerQuest(profile.farmerQuest());run.addChestObols(7);
        run.recordKill(EnemyType.COMMON);run.advance(45);run.markMiniBossSpawned();assertTrue(run.recordMiniBossDefeat());
        String runBefore=json(run.checkpointState()),profileBefore=profile.toJson(),sharedBefore=shared.toJson();
        CharacterSheet sheet=CharacterSheet.forRun(run,profile,shared);
        assertEquals(23,sheet.resources().obols());assertEquals(200,sheet.resources().souls().intValue());
        assertEquals(0,sheet.resources().forgeMaterials());assertEquals(1,sheet.resources().pendingForgeMaterials());
        assertEquals(run.earnedObols(),sheet.resources().pendingObols());assertEquals(run.earnedSouls(),sheet.resources().pendingSouls());
        assertFalse(sheet.progress().materialAvailable());assertEquals(FarmerQuest.SEED_FOUND,sheet.progress().farmerQuest());
        assertTrue(sheet.progress().necromancerUnlocked());assertTrue(sheet.progress().farmerUnlocked());
        assertEquals(profileBefore,profile.toJson());assertEquals(sharedBefore,shared.toJson());assertEquals(runBefore,json(run.checkpointState()));
    }

    @Test void refugeContainsOnlyPermanentStateAndACollectedRegionMaterialStaysUnavailableAfterSpendingIt() {
        CampaignProfile profile=profile(Profession.SACERDOTE);buy(profile,PermanentAttribute.ARMOR,3);forge(profile);
        profile.finishConversation(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED);
        profile.recordReturn(RunOutcome.DEATH,8);profile.recordReturn(RunOutcome.VICTORY,10);
        SharedProgress shared=new SharedProgress();shared.credit(321);
        String personal=profile.toJson(),global=shared.toJson();CharacterSheet sheet=CharacterSheet.forRefuge(profile,shared);
        assertFalse(sheet.inRun());assertFalse(sheet.demo());assertTrue(sheet.permanentKnown());
        assertEquals(WeaponRarity.RARE,sheet.rarity());assertEquals(1,sheet.level());
        for(var stat:sheet.stats())assertEquals(stat.permanent().floatValue(),stat.current());
        assertEquals(0,sheet.resources().pendingObols());assertEquals(0,sheet.resources().pendingSouls());
        assertEquals(0,sheet.resources().forgeMaterials());assertFalse(sheet.progress().materialAvailable());
        assertEquals(2,sheet.progress().attempts());assertEquals(1,sheet.progress().deaths());assertEquals(1,sheet.progress().victories());
        assertTrue(sheet.progress().sparkObtained());assertEquals("Submundo",sheet.progress().materialRegionLabel());
        assertEquals(personal,profile.toJson());assertEquals(global,shared.toJson());
    }

    @Test void demoCannotExposeAProfileEvenWhenTheCallerSuppliesOne() {
        CampaignProfile profile=profile(Profession.APOSTADOR);profile.credit(999);forge(profile);
        SharedProgress shared=new SharedProgress();shared.credit(1000);
        RunSession demo=RunSession.demo(Profession.NECROMANTE);demo.applyUpgrade(Upgrade.FORCA);
        CharacterSheet sheet=CharacterSheet.forRun(demo,profile,shared);
        assertTrue(sheet.demo());assertFalse(sheet.permanentKnown());assertNull(sheet.progress());
        assertFalse(sheet.resources().available());assertNull(sheet.resources().souls());assertEquals(0,sheet.resources().obols());
        assertEquals(0,sheet.resources().pendingObols());assertEquals(0,sheet.resources().pendingSouls());
        assertEquals(Profession.NECROMANTE,sheet.profession());assertTrue(sheet.stats().stream().allMatch(stat->stat.permanent()==null));
        assertEquals(demo.player().getDano(),stat(sheet,"Dano da arma").current());
    }

    @Test void missingSharedDataIsUnknownWhileKnownZeroReallyIsZeroAndNoUnlockIsInvented() {
        CampaignProfile profile=profile(Profession.CACADOR);RunSession run=run(profile);
        CharacterSheet unknown=CharacterSheet.forRun(run,profile,null);
        assertTrue(unknown.resources().available());assertNull(unknown.resources().souls());
        assertNull(unknown.progress().necromancerUnlocked());assertNull(unknown.progress().farmerUnlocked());
        CharacterSheet known=CharacterSheet.forRun(run,profile,new SharedProgress());
        assertEquals(0,known.resources().souls().intValue());assertFalse(known.progress().necromancerUnlocked());assertFalse(known.progress().farmerUnlocked());
    }

    @Test void foreignUnboundOrWrongClassProfilesCannotProvideAFalsePermanentComparisonOrRevealTheirBalances() {
        CampaignProfile owner=profile(Profession.CACADOR),foreign=profile(Profession.CACADOR);foreign.credit(999);
        SharedProgress shared=new SharedProgress();shared.credit(888);
        RunSession live=run(owner);
        for(CharacterSheet sheet:List.of(CharacterSheet.forRun(live,foreign,shared),CharacterSheet.forRun(live,null,shared),
            CharacterSheet.forRun(RunSession.campaign(region()),owner,shared))) {
            assertFalse(sheet.permanentKnown());assertNull(sheet.progress());assertFalse(sheet.resources().available());
            assertNull(sheet.resources().souls());assertEquals(0,sheet.resources().obols());
            assertTrue(sheet.stats().stream().allMatch(stat->stat.permanent()==null));
        }
        CampaignProfile changedClass=CampaignProfile.fromJson(owner.toJson());
        JsonValue value=new com.badlogic.gdx.utils.JsonReader().parse(changedClass.toJson());
        value.remove("profession");value.addChild("profession",new JsonValue(Profession.FERREIRO.name()));
        changedClass=CampaignProfile.fromJson(value.toJson(JsonWriter.OutputType.json));
        assertFalse(CharacterSheet.forRun(live,changedClass,shared).permanentKnown());
    }

    @Test void snapshotsAreDetachedAndTheirListsCannotBeChangedByTheCaller() {
        CampaignProfile profile=profile(Profession.VIGILANTE);RunSession run=run(profile);SharedProgress shared=new SharedProgress();
        CharacterSheet sheet=CharacterSheet.forRun(run,profile,shared);float health=sheet.health(),damage=stat(sheet,"Dano da arma").current();
        run.player().sofrerDano(9);run.applyUpgrade(Upgrade.FORCA);profile.credit(5);shared.credit(6);
        assertEquals(health,sheet.health());assertEquals(damage,stat(sheet,"Dano da arma").current());
        assertEquals(0,sheet.resources().obols());assertEquals(0,sheet.resources().souls().intValue());
        assertThrows(UnsupportedOperationException.class,()->sheet.stats().clear());
        assertThrows(UnsupportedOperationException.class,()->sheet.conditions().add("changed"));
    }

    @Test void emptyRefugeProfilesAreRejectedAndFinishedAttemptsDoNotOfferTheirRewardsAgain() {
        assertThrows(IllegalArgumentException.class,()->CharacterSheet.forRefuge(new CampaignProfile(),null));
        assertThrows(NullPointerException.class,()->CharacterSheet.forRun(null,null,null));
        assertThrows(NullPointerException.class,()->CharacterSheet.forRefuge(null,null));
        CampaignProfile profile=profile(Profession.CACADOR);RunSession run=run(profile);run.addChestObols(10);run.recordKill(EnemyType.COMMON);run.end();
        CharacterSheet sheet=CharacterSheet.forRun(run,profile,null);
        assertEquals(0,sheet.resources().pendingObols());assertEquals(0,sheet.resources().pendingSouls());assertEquals(0,sheet.resources().pendingForgeMaterials());
    }
}
