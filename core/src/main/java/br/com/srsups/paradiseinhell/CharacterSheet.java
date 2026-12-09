package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

/** Detached, read-only facts for the character sheet. No run, profile or resource owner is retained. */
public record CharacterSheet(Profession profession, WeaponType weapon, WeaponRarity rarity,
                             GameDifficulty difficulty, boolean inRun, boolean demo, boolean permanentKnown,
                             int level, float health, float stamina, List<Stat> stats, List<String> conditions,
                             String weaponPower, Resources resources, Progress progress) {
    public CharacterSheet {
        Objects.requireNonNull(profession);Objects.requireNonNull(weapon);Objects.requireNonNull(rarity);
        Objects.requireNonNull(difficulty);Objects.requireNonNull(weaponPower);Objects.requireNonNull(resources);
        stats=List.copyOf(stats);conditions=List.copyOf(conditions);
        if(level<1||!Float.isFinite(health)||!Float.isFinite(stamina)||stamina<0)
            throw new IllegalArgumentException("Invalid character reading");
        if(permanentKnown!=(progress!=null)||permanentKnown!=resources.available()||demo&&permanentKnown)
            throw new IllegalArgumentException("Inconsistent character progression reading");
    }

    /** Percentage readings already use 0..100; null permanent means unavailable, never zero. */
    public record Stat(String label, float base, Float permanent, float current, String unit) {
        public Stat {
            Objects.requireNonNull(label);Objects.requireNonNull(unit);
            if(!Float.isFinite(base)||!Float.isFinite(current)||base<0||current<0
                ||permanent!=null&&(!Float.isFinite(permanent)||permanent<0))
                throw new IllegalArgumentException("Invalid character attribute reading");
        }
    }
    /** available applies to personal balances; souls is null until shared progress is already loaded. */
    public record Resources(boolean available, int obols, Integer souls, int forgeMaterials,
                            int pendingObols, int pendingSouls, int pendingForgeMaterials) {
        public Resources {
            if(obols<0||souls!=null&&souls<0||forgeMaterials<0||pendingObols<0||pendingSouls<0||pendingForgeMaterials<0
                ||!available&&(obols!=0||souls!=null||forgeMaterials!=0))
                throw new IllegalArgumentException("Invalid resource reading");
        }
    }
    /** Immutable personal facts; nullable unlock flags distinguish unknown shared data from a locked class. */
    public record Progress(PermanentBonuses altar, FarmerQuest farmerQuest, int attempts, int deaths, int victories,
                           boolean materialAvailable, String materialRegionLabel, boolean sparkObtained,
                           Boolean necromancerUnlocked, Boolean farmerUnlocked) {
        public Progress {
            Objects.requireNonNull(altar);Objects.requireNonNull(farmerQuest);Objects.requireNonNull(materialRegionLabel);
            if(attempts<0||deaths<0||victories<0||deaths>attempts||victories>attempts)
                throw new IllegalArgumentException("Invalid progress reading");
        }
    }

    /** Demo and unbound/mismatched sessions never reveal a personal or shared profile. */
    public static CharacterSheet forRun(RunSession run, CampaignProfile profile, SharedProgress shared) {
        Objects.requireNonNull(run);
        boolean ownsProfile=!run.isDemo()&&profile!=null&&profile.professionChosen()
            &&!run.characterId().isEmpty()&&run.characterId().equals(profile.characterId())
            &&run.player().getProfession()==profile.profession()&&run.difficulty()==profile.difficulty();
        CampaignProfile personal=ownsProfile?profile:null;
        SharedProgress global=ownsProfile?shared:null;
        PlayerState current=run.player();
        PlayerState permanent=personal==null?null:preview(current.getProfession(),current.getWeapon(),personal.bonuses(),personal.weaponRarity());
        String regionId=run.isDemo()?null:run.region().id();
        String regionLabel=run.isDemo()?"":run.region().title();
        boolean pending=!run.isDemo()&&!run.finished();
        Resources resources=resources(personal,global,pending?run.earnedObols():0,pending?run.earnedSouls():0,
            pending?run.pendingForgeMaterials():0);
        FarmerQuest quest=personal==null?FarmerQuest.NOT_STARTED:personal.farmerQuest();
        if(run.questEnabled()&&run.farmerQuest().ordinal()>quest.ordinal())quest=run.farmerQuest();
        return capture(current,permanent,run.difficulty(),true,run.isDemo(),resources,
            progress(personal,global,regionId,regionLabel,!run.encounters().regionMaterialClaimed(),quest),conditions(current,personal));
    }

    /** Creates only a preview PlayerState; no fake attempt, random draw, clock advance or save is needed. */
    public static CharacterSheet forRefuge(CampaignProfile profile, SharedProgress shared) {
        Objects.requireNonNull(profile);
        if(!profile.professionChosen())throw new IllegalArgumentException("Character profession is not chosen");
        PlayerState permanent=preview(profile.profession(),profile.profession().weapon,profile.bonuses(),profile.weaponRarity());
        return capture(permanent,permanent,profile.difficulty(),false,false,resources(profile,shared,0,0,0),
            progress(profile,shared,RegionDefinition.PROTOTYPE_ID,"Submundo",true,profile.farmerQuest()),conditions(permanent,profile));
    }

    private static CharacterSheet capture(PlayerState current,PlayerState permanent,GameDifficulty difficulty,
                                          boolean inRun,boolean demo,Resources resources,Progress progress,List<String> conditions) {
        PlayerState base=preview(current.getProfession(),current.getWeapon(),PermanentBonuses.NONE,WeaponRarity.COMMON);
        List<Stat> stats=List.of(
            stat("Vida máxima",base,permanent,current,PlayerState::getVidaMaxima,""),
            stat("Dano da arma",base,permanent,current,PlayerState::getDano,""),
            stat("Ataques por segundo",base,permanent,current,PlayerState::attacksPerSecond,"/s"),
            stat("Caminhada normal",base,permanent,current,PlayerState::normalWalkingSpeed,"/s"),
            stat("Armadura",base,permanent,current,p->p.damageReduction()*100,"%"),
            stat("Estamina máxima",base,permanent,current,PlayerState::getEstaminaMaxima,""),
            stat("Recuperação normal",base,permanent,current,PlayerState::staminaRegeneration,"/s"),
            stat("XP recebida",base,permanent,current,p->p.xpGain(1),"x"),
            stat("Sorte",base,permanent,current,PlayerState::getLuckMultiplier,"x"),
            stat("Raio de coleta de XP",base,permanent,current,PlayerState::getRaioAtracaoXp,""));
        String power=current.getWeaponRarity()==WeaponRarity.RARE?WeaponRarity.power(current.getWeapon())
            :"A forja libera um poder especial permanente para esta arma.";
        return new CharacterSheet(current.getProfession(),current.getWeapon(),current.getWeaponRarity(),difficulty,
            inRun,demo,permanent!=null,current.getNivel(),current.getVida(),current.getEstaminaAtual(),stats,conditions,power,resources,progress);
    }
    private static Stat stat(String label,PlayerState base,PlayerState permanent,PlayerState current,
                             ToDoubleFunction<PlayerState> value,String unit) {
        return new Stat(label,(float)value.applyAsDouble(base),permanent==null?null:(float)value.applyAsDouble(permanent),
            (float)value.applyAsDouble(current),unit);
    }
    private static PlayerState preview(Profession profession,WeaponType weapon,PermanentBonuses altar,WeaponRarity rarity) {
        PlayerState preview=new PlayerState(profession);
        if(preview.getWeapon()!=weapon&&(!preview.switchTool()||preview.getWeapon()!=weapon))
            throw new IllegalArgumentException("Weapon does not belong to profession");
        altar.apply(preview);
        if(rarity==WeaponRarity.RARE)preview.forgeWeapon();
        return preview;
    }
    private static Resources resources(CampaignProfile profile,SharedProgress shared,int obols,int souls,int material) {
        return new Resources(profile!=null,profile==null?0:profile.obols(),profile==null||shared==null?null:shared.souls(),
            profile==null?0:profile.forgeMaterials(),obols,souls,material);
    }
    private static Progress progress(CampaignProfile profile,SharedProgress shared,String regionId,String regionLabel,
                                     boolean runMaterialAvailable,FarmerQuest quest) {
        if(profile==null)return null;
        return new Progress(profile.bonuses(),quest,profile.attempts(),profile.deaths(),profile.victories(),
            runMaterialAvailable&&profile.canClaimForgeMaterial(regionId),regionLabel,profile.has(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED),
            shared==null?null:shared.necromancerUnlocked(),shared==null?null:shared.farmerUnlocked());
    }
    private static List<String> conditions(PlayerState player,CampaignProfile profile) {
        List<String> result=new ArrayList<>();
        if(player.isDashing())result.add("Dash ativo: "+CombatNumbers.format(player.movementSpeed())+" de movimento/s.");
        else if(player.movementSpeed()<player.normalWalkingSpeed()-.0001f)
            result.add("Movimento neste instante: "+CombatNumbers.format(player.movementSpeed())+"/s (reduzido).");
        if(player.guarding())result.add("Escudo erguido: caminhada reduzida e recuperação de estamina suspensa.");
        else if(player.isExausto())result.add("Exausto: a caminhada e a recuperação de estamina ficam reduzidas.");
        if(player.boons().receivedMultiplier()<1)result.add("Amparo ativo: reduz o dano restante após a armadura.");
        if(player.isEscudoAtivo())result.add("Égide ativa: protege contra dano.");
        if(profile!=null&&profile.pendingSettlement()!=null)result.add("Há recompensas aguardando registro no refúgio.");
        return List.copyOf(result);
    }
}
