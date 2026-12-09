package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/** A room's disclosed encounter modifier and one-time completion bonus. Draws never consume combat or reward RNG. */
public enum RoomOmen {
    NONE("Sem presságio", "Composição habitual", 0, 0, HordeSchedule.Kind.FLYER),
    NINHADA("Ninhada do Estige", "Comuns podem virar morcegos.", 6, 0, HordeSchedule.Kind.FLYER),
    PROCISSAO("Procissão de Ferro", "Mais tanks nas ondas.", 8, 0, HordeSchedule.Kind.TANK),
    VIGILIA("Vigília dos Arqueiros", "Arqueiros mais frequentes.", 0, 20, HordeSchedule.Kind.COMMON);

    public static final float FLYER_CHANCE=.35f,ARCHER_CHANCE=.40f;
    public static final int MAX_FLYERS=10,MAX_FLYERS_PER_WAVE=1;
    public final String label,description;
    private final int bonusObols,bonusSouls;
    private final HordeSchedule.Kind firstHorde;

    RoomOmen(String label,String description,int bonusObols,int bonusSouls,HordeSchedule.Kind firstHorde) {
        this.label=label;this.description=description;this.bonusObols=bonusObols;this.bonusSouls=bonusSouls;this.firstHorde=firstHorde;
    }
    public int bonusObols(){return bonusObols;}
    public int bonusSouls(){return bonusSouls;}
    public String bonusLabel(){return bonusObols>0?"+"+bonusObols+" Óbolos base":bonusSouls>0?"+"+bonusSouls+" Almas base":"";}
    public HordeSchedule.Kind firstHorde(){return firstHorde;}
    public ArenaVariation effectiveVariation(ArenaVariation base) {
        Objects.requireNonNull(base);return this==PROCISSAO?ArenaVariation.TANK:base;
    }
    public static boolean eligible(RegionDefinition region,ArenaDefinition arena) {
        Objects.requireNonNull(region);Objects.requireNonNull(arena);
        return region.id().equals(RegionDefinition.PROTOTYPE_ID)&&arena.kind()==ArenaDefinition.Kind.COMBAT
            &&!arena.id().equals(region.start())&&arena.reward()!=ArenaReward.NONE;
    }
    /** Stable arena order makes draws independent of JSON ordering; each three-room deck has no duplicate omen. */
    public static Map<String,RoomOmen> draw(RegionDefinition region,long seed) {
        Objects.requireNonNull(region);
        var rooms=region.arenas().stream().filter(arena->eligible(region,arena)).sorted(Comparator.comparing(ArenaDefinition::id)).toList();
        Map<String,RoomOmen> result=new LinkedHashMap<>();Random random=new Random(seed);
        var deck=new ArrayList<RoomOmen>();
        for(int index=0;index<rooms.size();index++) {
            if(index%3==0) {
                deck.clear();deck.add(NINHADA);deck.add(PROCISSAO);deck.add(VIGILIA);Collections.shuffle(deck,random);
            }
            result.put(rooms.get(index).id(),deck.get(index%3));
        }
        return Collections.unmodifiableMap(result);
    }
}
