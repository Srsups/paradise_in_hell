package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import java.time.Instant;
import java.time.DateTimeException;

/** Immutable starting conditions, distinct from the build and weapon recorded at the end of a run. */
public record RunContext(String startedAtUtc,String balanceRevision,PermanentBonuses initialBonuses,WeaponRarity initialRarity,
                         TraversalStyle initialTraversalStyle) {
    public static final String CURRENT_REVISION="submundo-2026-12-08-pacto-r1";
    public RunContext(String startedAtUtc,String balanceRevision,PermanentBonuses initialBonuses,WeaponRarity initialRarity){
        this(startedAtUtc,balanceRevision,initialBonuses,initialRarity,TraversalStyle.NORMAL);
    }
    public RunContext {
        if(startedAtUtc==null||startedAtUtc.length()>40||!startedAtUtc.endsWith("Z"))
            throw new IllegalArgumentException("Invalid run start timestamp");
        try {Instant.parse(startedAtUtc).atOffset(java.time.ZoneOffset.UTC);}
        catch(DateTimeException invalid){throw new IllegalArgumentException("Invalid run start timestamp",invalid);}
        if(balanceRevision==null||!balanceRevision.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,99}"))
            throw new IllegalArgumentException("Invalid balance revision");
        if(initialBonuses==null||initialRarity==null||initialTraversalStyle==null)throw new IllegalArgumentException("Missing starting conditions");
    }
    public JsonValue json() {
        JsonValue root=new JsonValue(JsonValue.ValueType.object);
        SnapshotJson.put(root,"startedAtUtc",startedAtUtc);SnapshotJson.put(root,"balanceRevision",balanceRevision);
        SnapshotJson.put(root,"initialRarity",initialRarity.name());
        SnapshotJson.put(root,"initialTraversalStyle",initialTraversalStyle.name());
        JsonValue bonuses=new JsonValue(JsonValue.ValueType.object);
        SnapshotJson.put(bonuses,"vitality",initialBonuses.vitality());SnapshotJson.put(bonuses,"strength",initialBonuses.strength());
        SnapshotJson.put(bonuses,"agility",initialBonuses.agility());SnapshotJson.put(bonuses,"endurance",initialBonuses.endurance());
        SnapshotJson.put(bonuses,"recovery",initialBonuses.recovery());SnapshotJson.put(bonuses,"armor",initialBonuses.armor());
        root.addChild("initialBonuses",bonuses);return root;
    }
    public static RunContext fromJson(JsonValue root) {
        if(root!=null&&root.has("initialTraversalStyle"))
            SnapshotJson.object(root,"startedAtUtc","balanceRevision","initialBonuses","initialRarity","initialTraversalStyle");
        else SnapshotJson.object(root,"startedAtUtc","balanceRevision","initialBonuses","initialRarity");
        JsonValue bonuses=SnapshotJson.required(root,"initialBonuses");
        SnapshotJson.object(bonuses,"vitality","strength","agility","endurance","recovery","armor");
        int max=PermanentAttribute.MAX_RANK;
        return new RunContext(SnapshotJson.text(root,"startedAtUtc"),SnapshotJson.text(root,"balanceRevision"),
            new PermanentBonuses(SnapshotJson.integer(bonuses,"vitality",0,max),SnapshotJson.integer(bonuses,"strength",0,max),
                SnapshotJson.integer(bonuses,"agility",0,max),SnapshotJson.integer(bonuses,"endurance",0,max),
                SnapshotJson.integer(bonuses,"recovery",0,max),SnapshotJson.integer(bonuses,"armor",0,max)),
            SnapshotJson.enumValue(root,"initialRarity",WeaponRarity.class),root.has("initialTraversalStyle")
                ?SnapshotJson.enumValue(root,"initialTraversalStyle",TraversalStyle.class):TraversalStyle.NORMAL);
    }
}
