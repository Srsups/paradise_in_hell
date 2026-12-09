package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;

/** One voluntary crossing pact. Its destination and consumption belong to the attempt, never to a screen. */
public final class PactTrial {
    public static final float DAMAGE_MULTIPLIER=1.25f;
    public static final int REWARD_OBOLS=15;
    public enum Status { AVAILABLE,OFFERED,DECLINED,ACCEPTED,ACTIVE,READY,CLAIMED,FAILED,LEGACY }
    private Status status;
    private String destination;

    public PactTrial(){this(Status.AVAILABLE,"");}
    private PactTrial(Status status,String destination){
        validate(status,destination);this.status=status;this.destination=destination;
    }
    /** Old checkpoints cannot acquire an offer that did not exist when they were saved. */
    public static PactTrial legacy(){return new PactTrial(Status.LEGACY,"");}
    public Status status(){return status;}
    public String destination(){return destination;}

    public void offer(String destination){
        if(!eligible(destination))throw new IllegalArgumentException("Pact destination must be Cinzas or Sombras");
        require(Status.AVAILABLE);this.destination=destination;status=Status.OFFERED;
    }
    public void accept(){require(Status.OFFERED);status=Status.ACCEPTED;}
    public void decline(){require(Status.OFFERED);status=Status.DECLINED;}
    /** Room hooks may run for ordinary attempts; an accepted offer can enter only its announced room. */
    public void enterRoom(String arenaId){
        if(status!=Status.ACCEPTED)return;
        requireDestination(arenaId);status=Status.ACTIVE;
    }
    public void completeRoom(String arenaId){
        if(status!=Status.ACTIVE)return;
        requireDestination(arenaId);status=Status.READY;
    }
    /** Returns true only for the first claim; a reopened reward cannot grant another credit. */
    public boolean claim(){
        if(status==Status.CLAIMED)return false;
        require(Status.READY);status=Status.CLAIMED;return true;
    }
    /** Death or abandonment forfeits an unresolved pact; already committed rewards remain committed. */
    public void finish(){
        switch(status){
            case OFFERED,ACCEPTED,ACTIVE,READY->status=Status.FAILED;
            default->{ }
        }
    }
    public float riskMultiplier(String arenaId){
        return switch(status){
            case ACTIVE,READY,CLAIMED->destination.equals(arenaId)?DAMAGE_MULTIPLIER:1;
            default->1;
        };
    }
    /** Fixed bonus: difficulty scaling is deliberately outside this entitlement. */
    public int rewardObols(){return status==Status.CLAIMED?REWARD_OBOLS:0;}

    public JsonValue checkpointState(){
        JsonValue value=new JsonValue(JsonValue.ValueType.object);
        SnapshotJson.put(value,"status",status.name());SnapshotJson.put(value,"destination",destination);
        return value;
    }
    public static PactTrial fromCheckpointState(JsonValue value){
        SnapshotJson.object(value,"status","destination");
        return new PactTrial(SnapshotJson.enumValue(value,"status",Status.class),SnapshotJson.text(value,"destination"));
    }
    /** Parse and validate before mutating, including when a retry restores an existing attempt. */
    public void restoreState(JsonValue value){
        PactTrial restored=fromCheckpointState(value);status=restored.status;destination=restored.destination;
    }
    private void require(Status expected){
        if(status!=expected)throw new IllegalStateException("Pact transition unavailable from "+status);
    }
    private void requireDestination(String arenaId){
        if(!destination.equals(arenaId))throw new IllegalStateException("Pact belongs to another room");
    }
    private static boolean eligible(String destination){return "cinzas".equals(destination)||"sombras".equals(destination);}
    private static void validate(Status status,String destination){
        if(status==null||destination==null
            ||(status==Status.AVAILABLE||status==Status.LEGACY?!destination.isEmpty():!eligible(destination)))
            throw SnapshotJson.invalid("pacto da travessia");
    }
}
