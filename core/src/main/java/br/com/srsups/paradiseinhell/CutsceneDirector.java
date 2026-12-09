package br.com.srsups.paradiseinhell;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Presentation-clock director. Its snapshots contain no textures, combat actors, rewards or save service. */
public final class CutsceneDirector {
    public record ActorState(float x,float y,ActorAnimation.Direction direction,String clip,float progress,boolean moving) {}
    public record CameraState(float x,float y,float zoom) {}
    public record PropState(String id,float x,float y,float progress) {}
    private static final float EPSILON=.00001f;
    private static final class Actor {
        float x,y,progress;ActorAnimation.Direction direction;String clip="idle";boolean moving;
        Actor(float x,float y,ActorAnimation.Direction direction){this.x=x;this.y=y;this.direction=direction;}
        ActorState snapshot(){return new ActorState(x,y,direction,clip,progress,moving);}
    }
    private final CutsceneScript script;
    private final String executionId=UUID.randomUUID().toString();
    private final Actor player,guardian;
    private final ArrayDeque<SoundCue> sounds=new ArrayDeque<>();
    private final ArrayDeque<String> events=new ArrayDeque<>();
    private final Set<String> allowed=new HashSet<>(),emitted=new HashSet<>();
    private final LinkedHashMap<String,Float> pendingVoices=new LinkedHashMap<>();
    private final LinkedHashMap<String,PropState> props=new LinkedHashMap<>();
    private CameraState camera=new CameraState(240,135,1);
    private DialoguePlayback dialogue;
    private int index;
    private float elapsed,local,duration,fromX,fromY,fromZoom;
    private boolean started,finished,skipped,cancelled,instant,paused;

    public CutsceneDirector(CutsceneScript script,float playerX,float playerY,float guardianX,float guardianY) {
        this.script=java.util.Objects.requireNonNull(script);
        if(!Float.isFinite(playerX)||!Float.isFinite(playerY)||!Float.isFinite(guardianX)||!Float.isFinite(guardianY))throw new IllegalArgumentException("Invalid actor position");
        player=new Actor(playerX,playerY,ActorAnimation.Direction.UP);guardian=new Actor(guardianX,guardianY,ActorAnimation.Direction.DOWN);
        for(var action:script.actions()) {
            allowed.add(action.id()+".finished");
            if(action instanceof CutsceneScript.Gesture gesture)allowed.add(gesture.markerId());
            if(action instanceof CutsceneScript.WaitEvent wait){allowed.add(wait.eventId());allowed.add(wait.id()+".timeout");}
            if(action instanceof CutsceneScript.Say say){allowed.add(say.id()+".voice-ended");allowed.add(say.id()+".confirmed");}
        }
        pump();
    }
    public String executionId(){return executionId;}
    public String scriptId(){return script.id();}
    public String currentActionId(){return finished?"":script.actions().get(index).id();}
    public float elapsed(){return elapsed;}
    public float elapsedInAction(){return local;}
    public boolean finished(){return finished;}
    public boolean skipped(){return skipped;}
    public boolean cancelled(){return cancelled;}
    public boolean paused(){return paused;}
    public void pause(boolean value){paused=value;}
    public ActorState player(){return player.snapshot();}
    public ActorState guardian(){return guardian.snapshot();}
    public CameraState camera(){return camera;}
    public List<PropState> props(){return List.copyOf(props.values());}
    public DialoguePlayback dialogue(){return dialogue;}
    public String speakerActor(){return dialogue==null?"":((CutsceneScript.Say)script.actions().get(index)).actorId();}
    public SoundCue pollSound(){return paused?null:sounds.poll();}
    public String pollEvent(){return paused?null:events.poll();}
    public void instantText(boolean value){instant=value;if(dialogue!=null)dialogue.instant(value);}
    public boolean instantText(){return instant;}
    public boolean canAccept(){
        return !finished&&!paused&&dialogue!=null
            &&local+EPSILON>=((CutsceneScript.Say)script.actions().get(index)).minReadSeconds();
    }

    /** Caller delivers external callbacks on the owning presentation thread, tagged with this execution's ID. */
    public boolean signal(String execution,String eventId) {
        if(finished||!executionId.equals(execution)||!allowed.contains(eventId)||emitted.contains(eventId))return false;
        pendingVoices.remove(eventId);emit(eventId);return true;
    }
    /** Null means a protected or non-dialogue input. Revealing text never signals voice completion. */
    public DialoguePlayback.Action accept() {
        if(!canAccept())return null;
        var say=(CutsceneScript.Say)script.actions().get(index);
        DialoguePlayback.Action action=dialogue.accept();
        if(action==DialoguePlayback.Action.FINISHED){emit(say.id()+".confirmed");next();pump();}
        return action;
    }
    public void advance(float delta) {
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid scene time");
        if(paused||finished)return;
        float remaining=delta;
        while(!finished) {
            pump();if(finished)return;
            var action=script.actions().get(index);
            if(action instanceof CutsceneScript.Say) {
                clock(remaining);local+=remaining;dialogue.advance(remaining);return;
            }
            if(action instanceof CutsceneScript.WaitEvent wait&&emitted.contains(wait.eventId())){next();continue;}
            if(remaining<=0)return;
            float step=Math.min(remaining,Math.max(0,duration-local));
            for(float due:pendingVoices.values())if(due>elapsed+EPSILON)step=Math.min(step,due-elapsed);
            clock(step);local+=step;remaining-=step;
            float progress=duration<=0?1:Math.min(1,local/duration);
            if(action instanceof CutsceneScript.Move move) {
                Actor actor=actor(move.actor());actor.x=lerp(fromX,move.x(),progress);actor.y=lerp(fromY,move.y(),progress);
                actor.progress=(actor.progress+step/.81f)%1;
            } else if(action instanceof CutsceneScript.Camera target) {
                float smooth=progress*progress*(3-2*progress);
                camera=new CameraState(lerp(fromX,target.x(),smooth),lerp(fromY,target.y(),smooth),lerp(fromZoom,target.zoom(),smooth));
            } else if(action instanceof CutsceneScript.Gesture gesture) {
                actor(gesture.actor()).progress=progress;
                if(local+EPSILON>=gesture.markerAt())emit(gesture.markerId());
            } else if(action instanceof CutsceneScript.Prop prop) {
                props.put(prop.propId(),new PropState(prop.propId(),prop.x(),prop.y()-18*progress*progress,progress));
            }
            if(local+EPSILON>=duration||action instanceof CutsceneScript.WaitEvent wait&&emitted.contains(wait.eventId())) {
                if(action instanceof CutsceneScript.WaitEvent wait&&!emitted.contains(wait.eventId()))emit(wait.id()+".timeout");
                if(action instanceof CutsceneScript.Move move){Actor actor=actor(move.actor());actor.x=move.x();actor.y=move.y();idle(actor);}
                if(action instanceof CutsceneScript.Gesture gesture)idle(actor(gesture.actor()));
                next();
            } else if(remaining<=0)return;
        }
    }
    public void skip() {
        if(finished)return;
        skipped=true;finish();sounds.clear();events.clear();
    }
    /** A disposed world invalidates callbacks without pretending the script was watched or skipped. */
    public void cancel() {
        if(cancelled)return;
        cancelled=true;finished=true;dialogue=null;props.clear();pendingVoices.clear();sounds.clear();events.clear();
    }
    private void clock(float delta) {
        elapsed+=delta;
        for(Actor actor:List.of(player,guardian))if(actor.clip.equals("idle"))actor.progress=(actor.progress+delta/.88f)%1;
        var iterator=pendingVoices.entrySet().iterator();
        while(iterator.hasNext()) {
            var voice=iterator.next();
            if(elapsed+EPSILON>=voice.getValue()){emit(voice.getKey());iterator.remove();}
        }
    }
    private void pump() {
        while(!finished) {
            var action=script.actions().get(index);
            if(started)return;
            started=true;local=0;
            if(action instanceof CutsceneScript.Face face){actor(face.actor()).direction=face.direction();next();}
            else if(action instanceof CutsceneScript.Sound sound){sounds.add(sound.cue());next();}
            else if(action instanceof CutsceneScript.End){finish();}
            else if(action instanceof CutsceneScript.Move move) {
                Actor actor=actor(move.actor());fromX=actor.x;fromY=actor.y;
                float dx=move.x()-actor.x,dy=move.y()-actor.y;duration=(float)Math.hypot(dx,dy)/move.speed();
                if(duration<=EPSILON){actor.x=move.x();actor.y=move.y();idle(actor);next();continue;}
                actor.direction=ActorAnimation.facing(dx,dy);actor.clip="walk";actor.moving=true;actor.progress=0;return;
            } else if(action instanceof CutsceneScript.Camera target) {
                fromX=camera.x();fromY=camera.y();fromZoom=camera.zoom();duration=target.seconds();return;
            } else if(action instanceof CutsceneScript.Gesture gesture) {
                Actor actor=actor(gesture.actor());actor.clip=gesture.clip();actor.progress=0;actor.moving=false;duration=gesture.seconds();
                if(gesture.markerAt()==0)emit(gesture.markerId());return;
            } else if(action instanceof CutsceneScript.Say say) {
                dialogue=new DialoguePlayback(List.of(say.line()),instant);
                String voice=say.id()+".voice-ended";
                if(!emitted.contains(voice))pendingVoices.put(voice,elapsed+say.voiceFallbackSeconds());return;
            } else if(action instanceof CutsceneScript.WaitEvent wait) {
                if(emitted.contains(wait.eventId())){next();continue;}
                duration=wait.timeoutSeconds();return;
            } else if(action instanceof CutsceneScript.Prop prop) {
                props.put(prop.propId(),new PropState(prop.propId(),prop.x(),prop.y(),0));duration=prop.seconds();return;
            }
        }
    }
    private void next() {
        emit(script.actions().get(index).id()+".finished");index++;started=false;local=0;dialogue=null;
        if(index>=script.actions().size())finish();
    }
    private void finish() {
        var end=script.finalState();
        player.x=end.playerX();player.y=end.playerY();player.direction=end.playerFacing();idle(player);
        guardian.x=end.guardianX();guardian.y=end.guardianY();guardian.direction=end.guardianFacing();idle(guardian);
        camera=new CameraState(end.cameraX(),end.cameraY(),end.zoom());
        finished=true;dialogue=null;props.clear();pendingVoices.clear();
    }
    private void emit(String event){if(emitted.add(event))events.add(event);}
    private Actor actor(String id){return id.equals("player")?player:guardian;}
    private static void idle(Actor actor){actor.clip="idle";actor.moving=false;actor.progress=0;}
    private static float lerp(float from,float to,float progress){return from+(to-from)*progress;}
}
