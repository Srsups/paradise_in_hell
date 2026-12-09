package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** Normal-wave approaches, separate from the unchanged homogeneous-horde formations. */
public final class EncounterApproach {
    public static final float OFFSCREEN_RADIUS=22;
    public static final int ATTEMPTS_PER_BAND=18;
    @FunctionalInterface public interface Placement {boolean valid(float x,float y,boolean flyer);}
    private record Lane(int side,float along,boolean firstAdjacent,boolean wide){}
    private EncounterApproach(){}
    /** Preferred positions are pure data, rebased on today's camera even within the same packet. */
    public static List<EnemySpawner.SpawnPoint> points(OrthographicCamera camera,EncounterDirector.Plan plan){
        validate(camera,plan);Lane lane=lane(plan);
        List<EnemySpawner.SpawnPoint> result=new ArrayList<>(plan.slots().size());
        for(int index=0;index<plan.slots().size();index++)result.add(point(camera,plan,index,plan.slots().get(index).role(),lane,lane.side(),0));
        return List.copyOf(result);
    }
    public static EnemySpawner.SpawnPoint locate(OrthographicCamera camera,EncounterDirector.Plan plan,int slotIndex,
                                                 EncounterDirector.Role actualRole,Placement placement){
        validate(camera,plan);Objects.requireNonNull(placement);role(plan,slotIndex,actualRole);Lane lane=lane(plan);
        int[] sides={lane.side(),adjacent(lane.side(),lane.firstAdjacent()),adjacent(lane.side(),!lane.firstAdjacent()),lane.side()^1};
        EnemySpawner.SpawnPoint best=null;int most=-1,mostGround=-1;
        for(int side:sides){
            int count=0,ground=0;EnemySpawner.SpawnPoint selected=null;
            for(int slot=0;slot<plan.slots().size();slot++){
                var effective=slot==slotIndex?actualRole:plan.slots().get(slot).role();
                var point=find(camera,plan,slot,effective,placement,lane,side);
                if(point!=null){count++;if(effective!=EncounterDirector.Role.FLYER)ground++;}
                if(slot==slotIndex)selected=point;
            }
            // Prefer a complete approach; incomplete bands keep the most slots, then ground goal groups.
            if(count==plan.slots().size())return selected;
            if(count>most||count==most&&ground>mostGround){best=selected;most=count;mostGround=ground;}
        }
        return best;
    }
    /** Borrowed textures/art remain owned by the application. Difficulty is applied by the screen. */
    public static Inimigo spawn(OrthographicCamera camera,Texture atlas,TileMap map,EnemyNavigation navigation,PilotArt art,
                                 EncounterDirector.Plan plan,int slotIndex,EncounterDirector.Role actualRole){
        Objects.requireNonNull(atlas);Objects.requireNonNull(map);Objects.requireNonNull(navigation);
        var point=locate(camera,plan,slotIndex,actualRole,(x,y,flyer)->valid(map,navigation,x,y,flyer));
        if(point==null)return null;
        Inimigo enemy=new Inimigo(point.x(),point.y(),atlas,art);
        switch(actualRole){
            case BASE -> enemy.configurarTipo(plan.slots().get(slotIndex).type());
            case HERALD -> enemy.configureSupport();
            case ARCHER -> enemy.configureArcher();
            case DISTILLER -> enemy.configureController();
            case FLYER -> {enemy.configureFlyer();enemy.flightBounds(map::insideBounds);}
        }
        return enemy;
    }
    private static EnemySpawner.SpawnPoint find(OrthographicCamera camera,EncounterDirector.Plan plan,int slot,
                                                 EncounterDirector.Role role,Placement placement,Lane lane,int side){
        for(int attempt=0;attempt<ATTEMPTS_PER_BAND;attempt++){
            var point=point(camera,plan,slot,role,lane,side,attempt);
            if(outside(camera,point.x()+8,point.y()+8)&&placement.valid(point.x(),point.y(),role==EncounterDirector.Role.FLYER))return point;
        }
        return null;
    }
    private static EnemySpawner.SpawnPoint point(OrthographicCamera camera,EncounterDirector.Plan plan,int slot,
                                                 EncounterDirector.Role role,Lane lane,int side,int attempt){
        float halfWidth=camera.viewportWidth*camera.zoom/2,halfHeight=camera.viewportHeight*camera.zoom/2;
        float left=camera.position.x-halfWidth,bottom=camera.position.y-halfHeight;
        int index=Math.addExact(plan.slotOffset(),slot),column=index%6,row=index/6;
        float spacing=lane.wide()?36:24;
        int lateral=attempt%6;
        float jitter=switch(lateral){case 0->0;case 1->1;case 2->-1;case 3->2;case 4->-2;default->3;};
        float along=(column-2.5f)*spacing+jitter;
        float depth=row*40+(attempt/6)*64+(role==EncounterDirector.Role.HERALD?10:role==EncounterDirector.Role.DISTILLER?14:role==EncounterDirector.Role.ARCHER?8:0);
        float cx=switch(side){case 0->left-48-depth;case 1->left+halfWidth*2+48+depth;default->left+lane.along()*halfWidth*2+along;};
        float cy=switch(side){case 2->bottom-48-depth;case 3->bottom+halfHeight*2+48+depth;default->bottom+lane.along()*halfHeight*2+along;};
        return new EnemySpawner.SpawnPoint(cx-8,cy-8);
    }
    private static Lane lane(EncounterDirector.Plan plan){
        Random random=new Random(plan.formationSeed());
        boolean wide=plan.pattern()==EncounterDirector.Pattern.PATROL||plan.pattern()==EncounterDirector.Pattern.ARCHERS
            ||plan.pattern()==EncounterDirector.Pattern.FLOCK;
        for(var slot:plan.slots())if(slot.type()==EnemyType.FAST){wide=true;break;}
        return new Lane(random.nextInt(4),.2f+random.nextFloat()*.6f,random.nextBoolean(),wide);
    }
    private static int adjacent(int side,boolean first){return side<2?(first?2:3):(first?0:1);}
    private static boolean outside(OrthographicCamera camera,float x,float y){
        float halfWidth=camera.viewportWidth*camera.zoom/2,halfHeight=camera.viewportHeight*camera.zoom/2;
        return x+OFFSCREEN_RADIUS<camera.position.x-halfWidth||x-OFFSCREEN_RADIUS>camera.position.x+halfWidth
            ||y+OFFSCREEN_RADIUS<camera.position.y-halfHeight||y-OFFSCREEN_RADIUS>camera.position.y+halfHeight;
    }
    private static boolean valid(TileMap map,EnemyNavigation navigation,float x,float y,boolean flyer){
        if(flyer)return map.insideBounds(x+1,y+1)&&map.insideBounds(x+15,y+1)&&map.insideBounds(x+1,y+15)&&map.insideBounds(x+15,y+15);
        return navigation.canOccupy(x+8,y+8)&&navigation.reachable(x+8,y+8);
    }
    private static void validate(OrthographicCamera camera,EncounterDirector.Plan plan){
        Objects.requireNonNull(camera);Objects.requireNonNull(plan);
        if(!Float.isFinite(camera.position.x)||!Float.isFinite(camera.position.y)||!Float.isFinite(camera.viewportWidth)
            ||!Float.isFinite(camera.viewportHeight)||!Float.isFinite(camera.zoom)||camera.viewportWidth<=0||camera.viewportHeight<=0||camera.zoom<=0)
            throw new IllegalArgumentException("Invalid approach camera");
    }
    private static void role(EncounterDirector.Plan plan,int slot,EncounterDirector.Role actual){
        Objects.requireNonNull(actual);
        if(slot<0||slot>=plan.slots().size()||actual!=EncounterDirector.Role.BASE&&actual!=plan.slots().get(slot).role())
            throw new IllegalArgumentException("Invalid approach slot or role");
    }
}
