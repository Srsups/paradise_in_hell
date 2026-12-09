package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Bounded presentation data parser. It needs neither a running game nor a graphics context. */
public final class CutsceneScriptJson {
    static final int MAX_JSON_CHARACTERS=131_072;
    private CutsceneScriptJson() {}

    public static CutsceneScript parse(String json) {
        if(json==null||json.isBlank()||json.length()>MAX_JSON_CHARACTERS)
            throw new IllegalArgumentException("Invalid cinematic data size");
        JsonValue root;
        try { root=new JsonReader().parse(json); }
        catch(RuntimeException error) { throw new IllegalArgumentException("Invalid cinematic JSON",error); }
        fields(root,"id","actions","finalState");
        JsonValue array=root.get("actions");
        if(!array.isArray()||array.size<1||array.size>128)
            throw new IllegalArgumentException("Cinematic requires one to 128 actions");
        var actions=new ArrayList<CutsceneScript.Action>(array.size);
        for(JsonValue action:array)actions.add(action(action));
        return new CutsceneScript(text(root,"id",100),actions,finalState(root.get("finalState")));
    }

    private static CutsceneScript.Action action(JsonValue value) {
        if(value==null||!value.isObject())throw new IllegalArgumentException("Expected cinematic action object");
        String type=text(value,"type",32);
        return switch(type) {
            case "MOVE" -> {
                fields(value,"type","id","actor","x","y","speed");
                yield new CutsceneScript.Move(text(value,"id",100),text(value,"actor",100),number(value,"x"),number(value,"y"),number(value,"speed"));
            }
            case "FACE" -> {
                fields(value,"type","id","actor","direction");
                yield new CutsceneScript.Face(text(value,"id",100),text(value,"actor",100),enumeration(value,"direction",ActorAnimation.Direction.class));
            }
            case "CAMERA" -> {
                fields(value,"type","id","x","y","zoom","seconds");
                yield new CutsceneScript.Camera(text(value,"id",100),number(value,"x"),number(value,"y"),number(value,"zoom"),number(value,"seconds"));
            }
            case "GESTURE" -> {
                fields(value,"type","id","actor","clip","seconds","markerId","markerAt");
                yield new CutsceneScript.Gesture(text(value,"id",100),text(value,"actor",100),text(value,"clip",100),number(value,"seconds"),text(value,"markerId",100),number(value,"markerAt"));
            }
            case "SAY" -> {
                fields(value,"type","id","actorId","line","minReadSeconds","voiceFallbackSeconds");
                JsonValue line=value.get("line");
                fields(line,"speaker","text","portrait");
                DialogueLine copy=new DialogueLine(text(line,"speaker",100),text(line,"text",600),enumeration(line,"portrait",DialoguePortrait.class));
                yield new CutsceneScript.Say(text(value,"id",100),text(value,"actorId",100),copy,number(value,"minReadSeconds"),number(value,"voiceFallbackSeconds"));
            }
            case "WAIT_EVENT" -> {
                fields(value,"type","id","eventId","timeoutSeconds");
                yield new CutsceneScript.WaitEvent(text(value,"id",100),text(value,"eventId",100),number(value,"timeoutSeconds"));
            }
            case "PROP" -> {
                fields(value,"type","id","propId","x","y","seconds");
                yield new CutsceneScript.Prop(text(value,"id",100),text(value,"propId",100),number(value,"x"),number(value,"y"),number(value,"seconds"));
            }
            case "SOUND" -> {
                fields(value,"type","id","cue");
                yield new CutsceneScript.Sound(text(value,"id",100),enumeration(value,"cue",SoundCue.class));
            }
            case "END" -> {
                fields(value,"type","id");
                yield new CutsceneScript.End(text(value,"id",100));
            }
            default -> throw new IllegalArgumentException("Unknown cinematic action: "+type);
        };
    }

    private static CutsceneScript.FinalState finalState(JsonValue value) {
        fields(value,"playerX","playerY","playerFacing","guardianX","guardianY","guardianFacing","cameraX","cameraY","zoom");
        return new CutsceneScript.FinalState(number(value,"playerX"),number(value,"playerY"),enumeration(value,"playerFacing",ActorAnimation.Direction.class),
            number(value,"guardianX"),number(value,"guardianY"),enumeration(value,"guardianFacing",ActorAnimation.Direction.class),
            number(value,"cameraX"),number(value,"cameraY"),number(value,"zoom"));
    }

    private static void fields(JsonValue object,String... names) {
        if(object==null||!object.isObject())throw new IllegalArgumentException("Expected cinematic object");
        Set<String> expected=Set.of(names);
        var found=new HashSet<String>();
        for(JsonValue child:object)
            if(!expected.contains(child.name)||!found.add(child.name))
                throw new IllegalArgumentException("Unknown or duplicate cinematic field: "+child.name);
        if(!found.equals(expected))throw new IllegalArgumentException("Missing cinematic fields");
    }

    private static String text(JsonValue object,String name,int maximum) {
        JsonValue value=object.get(name);
        if(value==null||!value.isString()||value.asString().isBlank()||value.asString().length()>maximum)
            throw new IllegalArgumentException("Invalid cinematic text: "+name);
        return value.asString();
    }

    private static float number(JsonValue object,String name) {
        JsonValue value=object.get(name);
        if(value==null||!value.isNumber()||!Float.isFinite(value.asFloat()))
            throw new IllegalArgumentException("Invalid cinematic number: "+name);
        return value.asFloat();
    }

    private static <E extends Enum<E>> E enumeration(JsonValue object,String name,Class<E> type) {
        return Enum.valueOf(type,text(object,name,100));
    }
}
