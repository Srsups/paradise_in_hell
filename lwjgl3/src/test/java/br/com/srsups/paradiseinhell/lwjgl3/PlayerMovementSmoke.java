package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real actor/input updates against deliberately placed tiles; no profile or balance changes. */
public final class PlayerMovementSmoke {
    @FunctionalInterface private interface Solid { boolean at(float x,float y); }
    private PlayerMovementSmoke() {}

    private static final class Fixture implements AutoCloseable {
        final Input actual=Gdx.input;
        final Main game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio());
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        final Texture atlas;
        Jogador actor;
        PlayerState stats;

        Fixture() {
            Texture loaded=null;
            try {
                game.create();loaded=new Texture(Art.ATLAS);
                Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                    case "isKeyPressed" -> held.contains((int)args[0]);
                    case "isKeyJustPressed" -> pressed.contains((int)args[0]);
                    case "isButtonPressed","isButtonJustPressed" -> false;
                    default -> method.invoke(actual,args);
                });
                atlas=loaded;
            } catch(RuntimeException|Error failure) {
                Gdx.input=actual;
                if(loaded!=null)loaded.dispose();
                game.dispose();throw failure;
            }
        }
        void actor() {
            held.clear();pressed.clear();
            stats=new PlayerState(Profession.CACADOR);
            actor=new Jogador(0,0,atlas,stats,(x,y)->{},game.visuals(),game.controls());
        }
        TileMap map(Solid solid) {
            return new TileMap(atlas) {
                @Override public boolean ehSolido(float x,float y){return solid.at(x,y);}
            };
        }
        void step(TileMap map,float delta,Set<Integer> keys,boolean dash) {
            held.clear();held.addAll(keys);pressed.clear();
            if(dash){held.add(Input.Keys.SHIFT_LEFT);pressed.add(Input.Keys.SHIFT_LEFT);}
            actor.update(delta,map);pressed.clear();
        }
        @Override public void close(){try{game.dispose();}finally{try{atlas.dispose();}finally{Gdx.input=actual;}}}
    }

    public static void verify() {
        try(Fixture fixture=new Fixture()) {
            for(int dx:new int[]{1,-1})for(int dy:new int[]{1,-1}) {
                corner(fixture,dx,dy,false);
                corner(fixture,dx,dy,true);
            }
            cardinalAndSlide(fixture);
            openSpace(fixture);
        }
        System.out.println("PLAYER_MOVEMENT_SMOKE_OK: four real-input diagonal corners, walking/dash, wall sliding and escape, cardinal blocking and normalized open-space movement");
    }

    private static void corner(Fixture fixture,int dx,int dy,boolean dash) {
        fixture.actor();
        float left=dx>0?16:-16,bottom=dy>0?16:-16;
        TileMap map=fixture.map((x,y)->x>=left&&x<left+16&&y>=bottom&&y<bottom+16);
        Set<Integer> keys=Set.of(dx>0?Input.Keys.D:Input.Keys.A,dy>0?Input.Keys.W:Input.Keys.S);
        try {
            float distance=(dash?Profession.CACADOR.baseDashSpeed:Profession.CACADOR.baseSpeed)*.05f/(float)Math.sqrt(2);
            check(bodyClear(dx*distance,0,map)&&bodyClear(0,dy*distance,map)&&!bodyClear(dx*distance,dy*distance,map),
                "The regression fixture has two independently free axes whose combined destination would enter a tile corner");
            fixture.step(map,.05f,keys,dash);
            check(fixture.actor.x*dx>0,"The free horizontal axis moves when approaching a diagonal tile corner");
            check(fixture.actor.y==0,"The vertical test must use the horizontal position already applied this update: dx="+dx+", dy="+dy+", dash="+dash);
            clearBody(fixture.actor,map);
            for(int step=0;step<45;step++) {
                fixture.step(map,.05f,keys,false);clearBody(fixture.actor,map);
            }
            check(fixture.actor.x*dx>40&&fixture.actor.y*dy>20,
                "Holding a diagonal direction slides around the corner and resumes travel without becoming trapped");
        } finally {map.dispose();}
    }

    private static void cardinalAndSlide(Fixture fixture) {
        fixture.actor();TileMap map=fixture.map((x,y)->x>=16&&x<32&&y>=-64&&y<64);
        try {
            for(int step=0;step<12;step++)fixture.step(map,.05f,Set.of(Input.Keys.D),false);
            check(fixture.actor.x==0&&fixture.actor.y==0,"A cardinal movement into a wall remains blocked");
            for(int step=0;step<12;step++) {
                fixture.step(map,.05f,Set.of(Input.Keys.D,Input.Keys.W),false);clearBody(fixture.actor,map);
            }
            check(fixture.actor.x==0&&fixture.actor.y>20,"A blocked horizontal axis still permits sliding along the wall");
            fixture.step(map,.05f,Set.of(Input.Keys.A),false);clearBody(fixture.actor,map);
            check(fixture.actor.x<0,"Moving away from a wall works immediately after blocked and sliding input");
        } finally {map.dispose();}
    }

    private static void openSpace(Fixture fixture) {
        TileMap map=fixture.map((x,y)->false);
        try {
            fixture.actor();fixture.step(map,.05f,Set.of(Input.Keys.D),false);
            float cardinal=(float)Math.hypot(fixture.actor.x,fixture.actor.y);
            check(Math.abs(cardinal-Profession.CACADOR.baseSpeed*.05f)<.0001f,"Walking retains its profession base speed");
            fixture.actor();fixture.step(map,.05f,Set.of(Input.Keys.A,Input.Keys.S),false);
            check(Math.abs(Math.hypot(fixture.actor.x,fixture.actor.y)-cardinal)<.0001f,
                "Diagonal walking remains normalized rather than gaining extra speed");
            fixture.actor();fixture.step(map,.05f,Set.of(Input.Keys.D,Input.Keys.W),true);
            check(fixture.stats.isDashing()&&Math.abs(Math.hypot(fixture.actor.x,fixture.actor.y)-Profession.CACADOR.baseDashSpeed*.05f)<.0001f,
                "An open-space diagonal dash retains its existing normalized distance");
            check(fixture.stats.getEstaminaAtual()==80,"The movement correction preserves the existing dash stamina cost");
        } finally {map.dispose();}
    }

    private static void clearBody(Jogador actor,TileMap map) {
        check(bodyClear(actor.x,actor.y,map),
            "The player's existing collision footprint must remain outside every solid tile after a real update");
    }
    private static boolean bodyClear(float x,float y,TileMap map) {
        return !map.ehSolido(x+1,y+1)&&!map.ehSolido(x+15,y+1)
            &&!map.ehSolido(x+1,y+15)&&!map.ehSolido(x+15,y+15);
    }
}
