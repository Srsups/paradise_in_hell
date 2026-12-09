package br.com.srsups.paradiseinhell;

/** Entrance positioning before a scene: no player timers, stamina, boons or combat state are advanced. */
public final class SceneApproach {
    private float x,y,dashRemaining,dashCooldown;
    public SceneApproach(float x,float y){this.x=x;this.y=y;}
    public float x(){return x;}
    public float y(){return y;}
    public boolean dashing(){return dashRemaining>0;}
    public void advance(float delta,float dx,float dy,boolean dash,float walkingSpeed,float dashSpeed){
        if(!Float.isFinite(delta)||delta<0||!Float.isFinite(dx)||!Float.isFinite(dy)
            ||!Float.isFinite(walkingSpeed)||walkingSpeed<=0||!Float.isFinite(dashSpeed)||dashSpeed<=0)
            throw new IllegalArgumentException("Invalid entrance motion");
        float length=(float)Math.sqrt(dx*dx+dy*dy);
        if(length>0){dx/=length;dy/=length;}
        if(dash&&length>0&&dashCooldown<=0){dashRemaining=.15f;dashCooldown=1;}
        float remaining=delta;
        while(remaining>0){
            float step=Math.min(remaining,1f/120);remaining-=step;
            float speed=dashRemaining>0?dashSpeed:walkingSpeed;
            x=Math.max(BossEncounter.MIN_X+8,Math.min(BossEncounter.MAX_X-8,x+dx*speed*step));
            y=Math.max(BossEncounter.MIN_Y+8,Math.min(BossEncounter.MAX_Y-8,y+dy*speed*step));
            dashRemaining=Math.max(0,dashRemaining-step);dashCooldown=Math.max(0,dashCooldown-step);
        }
    }
}
