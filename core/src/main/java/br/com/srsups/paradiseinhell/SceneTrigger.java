package br.com.srsups.paradiseinhell;

/** A one-shot world-space entry trigger. Swept segments catch dashes that cross the entire region. */
public final class SceneTrigger {
    public enum EntryPolicy { CROSSING_ONLY, INCLUDE_INITIAL_INSIDE }
    private final String id;
    private final float x,y,width,height;
    private final EntryPolicy policy;
    private boolean consumed;

    public SceneTrigger(String id,float x,float y,float width,float height,EntryPolicy policy) {
        if(id==null||id.isBlank()||!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(width)
            ||!Float.isFinite(height)||width<=0||height<=0)throw new IllegalArgumentException("Invalid scene trigger");
        this.id=id;this.x=x;this.y=y;this.width=width;this.height=height;this.policy=java.util.Objects.requireNonNull(policy);
    }
    public SceneTrigger(float x,float y,float width,float height) {
        this("scene-entry",x,y,width,height,EntryPolicy.INCLUDE_INITIAL_INSIDE);
    }
    public SceneTrigger(float x,float y,float width,float height,boolean fireInside) {
        this("scene-entry",x,y,width,height,fireInside?EntryPolicy.INCLUDE_INITIAL_INSIDE:EntryPolicy.CROSSING_ONLY);
    }
    public String id(){return id;}
    public boolean consumed(){return consumed;}
    public boolean contains(float px,float py){finite(px,py);return px>=x&&px<=x+width&&py>=y&&py<=y+height;}
    /** Consumes exactly once; screen pixels, viewport dimensions and rendering never enter this calculation. */
    public boolean test(float beforeX,float beforeY,float afterX,float afterY) {
        finite(beforeX,beforeY);finite(afterX,afterY);
        if(consumed)return false;
        boolean inside=contains(beforeX,beforeY);
        if(inside) {
            if(policy==EntryPolicy.CROSSING_ONLY)return false;
            consumed=true;return true;
        }
        double enter=0,exit=1,dx=(double)afterX-beforeX,dy=(double)afterY-beforeY;
        if(dx==0) {if(beforeX<x||beforeX>x+width)return false;}
        else {double a=(x-beforeX)/dx,b=(x+width-beforeX)/dx;enter=Math.max(enter,Math.min(a,b));exit=Math.min(exit,Math.max(a,b));}
        if(dy==0) {if(beforeY<y||beforeY>y+height)return false;}
        else {double a=(y-beforeY)/dy,b=(y+height-beforeY)/dy;enter=Math.max(enter,Math.min(a,b));exit=Math.min(exit,Math.max(a,b));}
        if(enter>exit||exit<0||enter>1)return false;
        consumed=true;return true;
    }
    public boolean cross(float beforeX,float beforeY,float afterX,float afterY){return test(beforeX,beforeY,afterX,afterY);}
    private static void finite(float x,float y){if(!Float.isFinite(x)||!Float.isFinite(y))throw new IllegalArgumentException("Invalid trigger position");}
}
