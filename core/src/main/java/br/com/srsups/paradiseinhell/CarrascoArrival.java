package br.com.srsups.paradiseinhell;

import java.util.List;

/** Presentation-only entrance. Combat owns the actual mini-boss after the one-time landing commit. */
public final class CarrascoArrival {
    public static final String GUARDIAN_LINE="Quem ousa causar esse tumulto todo no meu território? Ei você, vai lá resolver isso";
    public static final float INPUT_DELAY=.2f,FLIGHT_SECONDS=.7f,LANDING_SECONDS=.45f;
    private static final float ARC_HEIGHT=68;
    public enum Phase { DIALOGUE,FLIGHT,LANDING,FINISHED,CANCELLED }
    public record Visual(float x,float y,float rotation,float progress,ActorAnimation.Direction direction) {}

    private final float startX,startY,landingX,landingY;
    private final ActorAnimation.Direction direction;
    private final DialoguePlayback playback;
    private Phase phase=Phase.DIALOGUE;
    private float elapsed,phaseElapsed,guardElapsed;
    private boolean paused,attackReleased,committed,impactTaken;

    public CarrascoArrival(float startX,float startY,float landingX,float landingY,boolean instantText) {
        finite(startX,startY);finite(landingX,landingY);
        this.startX=startX;this.startY=startY;this.landingX=landingX;this.landingY=landingY;
        double dx=(double)landingX-startX,dy=(double)landingY-startY,length=Math.hypot(dx,dy);
        direction=ActorAnimation.facing(length==0?0:(float)(dx/length),length==0?-1:(float)(dy/length));
        playback=new DialoguePlayback(List.of(new DialogueLine("Guardião do Tártaro",GUARDIAN_LINE,DialoguePortrait.GUARDIAN)),instantText);
    }
    public Phase phase(){return phase;}
    public boolean active(){return phase!=Phase.FINISHED&&phase!=Phase.CANCELLED;}
    public boolean finished(){return phase==Phase.FINISHED;}
    public boolean cancelled(){return phase==Phase.CANCELLED;}
    public boolean paused(){return paused;}
    public float elapsed(){return elapsed;}
    public float phaseElapsed(){return phaseElapsed;}
    public float landingX(){return landingX;}
    public float landingY(){return landingY;}
    public DialoguePlayback dialogue(){return phase==Phase.DIALOGUE?playback:null;}
    public boolean instantText(){return playback.instant();}
    public void instantText(boolean value){if(active()&&!paused)playback.instant(value);}
    public void observeAttackHeld(boolean held){if(active()&&!held)attackReleased=true;}
    public boolean ready(){return active()&&!paused&&guardElapsed>=INPUT_DELAY&&attackReleased;}
    /** Re-arm after a modal or focus change; a previous release cannot dismiss a newly resumed dialogue. */
    public void suspendInput(){guardElapsed=0;attackReleased=false;}
    public void togglePause(){if(active())paused=!paused;}
    public DialoguePlayback.Action accept() {
        if(phase!=Phase.DIALOGUE||!ready())return null;
        DialoguePlayback.Action action=playback.accept();
        if(action==DialoguePlayback.Action.FINISHED){phase=Phase.FLIGHT;phaseElapsed=0;}
        return action;
    }
    /** Skip the announcement/flight, never the spawn. Repeated skips cannot restart the landing. */
    public void skipToLanding() {
        if(!active()||paused||phase==Phase.LANDING)return;
        phase=Phase.LANDING;phaseElapsed=0;
    }
    public void advance(float delta) {
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid arrival time");
        if(!active()||paused)return;
        if(phase==Phase.DIALOGUE){clock(delta);playback.advance(delta);return;}
        float remaining=delta;
        while(remaining>0&&active()) {
            float duration=phase==Phase.FLIGHT?FLIGHT_SECONDS:LANDING_SECONDS;
            float step=Math.min(remaining,Math.max(0,duration-phaseElapsed));
            clock(step);remaining-=step;
            if(phaseElapsed<duration)return;
            if(phase==Phase.FLIGHT){phase=Phase.LANDING;phaseElapsed=0;}
            else {phase=Phase.FINISHED;paused=false;}
        }
    }
    private void clock(float delta){elapsed+=delta;phaseElapsed+=delta;guardElapsed=Math.min(INPUT_DELAY,guardElapsed+delta);}
    public Visual visual() {
        if(phase==Phase.FLIGHT) {
            float progress=Math.min(1,phaseElapsed/FLIGHT_SECONDS),smooth=progress*progress*(3-2*progress);
            return new Visual((float)(startX+((double)landingX-startX)*smooth),
                (float)(startY+((double)landingY-startY)*smooth+ARC_HEIGHT*Math.sin(Math.PI*progress)),
                -55*(1-smooth),progress,direction);
        }
        float progress=phase==Phase.LANDING?Math.min(1,phaseElapsed/LANDING_SECONDS):finished()?1:0;
        return new Visual(landingX,landingY,0,progress,direction);
    }
    /** Sound/impact observers consume a single presentation event without adding combat damage. */
    public boolean takeLandingImpact() {
        if(impactTaken||phase!=Phase.LANDING&&phase!=Phase.FINISHED)return false;
        impactTaken=true;return true;
    }
    public boolean takeLandingCommit() {
        if(phase!=Phase.FINISHED||committed)return false;
        committed=true;return true;
    }
    /** Disposal invalidates a pending commit and any unconsumed presentation events. */
    public void cancel(){phase=Phase.CANCELLED;paused=false;}
    private static void finite(float x,float y){if(!Float.isFinite(x)||!Float.isFinite(y))throw new IllegalArgumentException("Invalid arrival position");}
}
