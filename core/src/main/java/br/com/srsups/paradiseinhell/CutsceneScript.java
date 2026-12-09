package br.com.srsups.paradiseinhell;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** Immutable cinematic instructions. Coordinates are world units; clips are presentation names, never combat actions. */
public record CutsceneScript(String id,List<Action> actions,FinalState finalState) {
    public sealed interface Action permits Move,Face,Camera,Gesture,Say,WaitEvent,Prop,Sound,End {String id();}
    public record Move(String id,String actor,float x,float y,float speed) implements Action {
        public Move{identity(id);validateActor(actor);finite(x,y);positive(speed);}
    }
    public record Face(String id,String actor,ActorAnimation.Direction direction) implements Action {
        public Face{identity(id);validateActor(actor);Objects.requireNonNull(direction);}
    }
    public record Camera(String id,float x,float y,float zoom,float seconds) implements Action {
        public Camera{identity(id);finite(x,y);positive(zoom);positive(seconds);}
    }
    public record Gesture(String id,String actor,String clip,float seconds,String markerId,float markerAt) implements Action {
        public Gesture{identity(id);validateActor(actor);identity(clip);positive(seconds);identity(markerId);nonNegative(markerAt);if(markerAt>seconds)throw new IllegalArgumentException("Marker beyond gesture");}
    }
    public record Say(String id,String actorId,DialogueLine line,float minReadSeconds,float voiceFallbackSeconds) implements Action {
        public Say{identity(id);validateActor(actorId);Objects.requireNonNull(line);nonNegative(minReadSeconds);positive(voiceFallbackSeconds);}
        public Say(String id,DialogueLine line,float minReadSeconds,float voiceFallbackSeconds) {
            this(id,"player",line,minReadSeconds,voiceFallbackSeconds);
        }
    }
    public record WaitEvent(String id,String eventId,float timeoutSeconds) implements Action {
        public WaitEvent{identity(id);identity(eventId);positive(timeoutSeconds);}
    }
    public record Prop(String id,String propId,float x,float y,float seconds) implements Action {
        public Prop{identity(id);identity(propId);finite(x,y);positive(seconds);}
    }
    public record Sound(String id,SoundCue cue) implements Action {public Sound{identity(id);Objects.requireNonNull(cue);}}
    public record End(String id) implements Action {public End{identity(id);}}
    public record FinalState(float playerX,float playerY,ActorAnimation.Direction playerFacing,
                             float guardianX,float guardianY,ActorAnimation.Direction guardianFacing,
                             float cameraX,float cameraY,float zoom) {
        public FinalState{finite(playerX,playerY);finite(guardianX,guardianY);finite(cameraX,cameraY);positive(zoom);Objects.requireNonNull(playerFacing);Objects.requireNonNull(guardianFacing);}
    }
    public CutsceneScript {
        identity(id);actions=List.copyOf(actions);Objects.requireNonNull(finalState);
        if(actions.isEmpty()||actions.size()>128||!(actions.getLast() instanceof End))throw new IllegalArgumentException("Scene requires a final action");
        var ids=new HashSet<String>();
        for(int i=0;i<actions.size();i++) {
            Action action=Objects.requireNonNull(actions.get(i));
            if(!ids.add(action.id())||action instanceof End&&i!=actions.size()-1)throw new IllegalArgumentException("Repeated or premature scene action");
        }
    }
    private static void identity(String id){if(id==null||id.isBlank()||id.length()>100)throw new IllegalArgumentException("Invalid scene identity");}
    private static void validateActor(String id){if(!"player".equals(id)&&!"guardian".equals(id))throw new IllegalArgumentException("Unknown scene actor");}
    private static void finite(float x,float y){if(!Float.isFinite(x)||!Float.isFinite(y))throw new IllegalArgumentException("Invalid scene coordinate");}
    private static void positive(float value){if(!Float.isFinite(value)||value<=0)throw new IllegalArgumentException("Invalid scene duration or speed");}
    private static void nonNegative(float value){if(!Float.isFinite(value)||value<0)throw new IllegalArgumentException("Invalid scene time");}
}
