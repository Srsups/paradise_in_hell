package br.com.srsups.paradiseinhell;

/** Render-thread suspension facts. Availability and a fresh, released confirmation are independent. */
public final class FocusSuspension {
    public static final float READ_SECONDS=.2f;
    private boolean focused=true,minimized,lifecyclePaused,pending,released,confirming;
    private float remaining;

    public boolean available(){return focused&&!minimized&&!lifecyclePaused;}
    public boolean blocking(){return !available()||pending;}
    public boolean ready(){return pending&&available()&&!confirming&&remaining==0&&released;}
    public boolean confirming(){return confirming;}
    public float remaining(){return remaining;}

    /** Native focus and minimization are separate facts; restoring one cannot clear the other. */
    public void windowState(boolean focused,boolean minimized) {
        boolean before=available();this.focused=focused;this.minimized=minimized;
        if(before!=available())restart();
    }
    public void pause() {
        boolean before=available();lifecyclePaused=true;
        if(before!=available())restart();
    }
    public void resume() {
        boolean before=available();lifecyclePaused=false;
        if(before!=available())restart();
    }
    private void restart(){pending=true;released=false;confirming=false;remaining=READ_SECONDS;}

    /** The caller consumes the whole frame, including the frame on which blocking becomes false. */
    public void advance(float delta,boolean inputsHeld,boolean freshConfirm) {
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid suspension delta");
        if(!available()||!pending)return;
        if(confirming) {
            if(!inputsHeld&&!freshConfirm){pending=false;confirming=false;released=false;remaining=0;}
            return;
        }
        boolean accept=ready()&&freshConfirm;
        remaining=Math.max(0,remaining-delta);
        if(accept){confirming=true;return;}
        // A stale just-pressed event cannot both arm and accept the return in one render.
        if(remaining==0&&!inputsHeld&&!freshConfirm)released=true;
    }
}
