package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import java.util.Locale;
import java.util.Objects;

/** Full-screen read-only view. The caller owns the projection, batch, shapes and font. */
public final class CharacterSheetView {
    public static final int PAGE_COUNT=2;
    private static final float LEFT=35,WIDTH=890;

    private CharacterSheetView() {}

    public static void draw(SpriteBatch batch,ShapeRenderer shapes,BitmapFont font,CharacterSheet sheet,int page,String footer) {
        Objects.requireNonNull(sheet);Objects.requireNonNull(footer);
        int selected=Math.max(0,Math.min(PAGE_COUNT-1,page));
        Gdx.gl.glEnable(GL20.GL_BLEND);Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(.035f,.05f,.06f,1);shapes.rect(0,0,960,540);
        if(selected==0) {
            UiTheme.panel(shapes,LEFT,146,WIDTH,278,false);
            for(int row=0;row<sheet.stats().size();row++)if(row%2==0) {
                shapes.setColor(.075f,.105f,.13f,1);shapes.rect(45,360-row*22,870,22);
            }
        } else {
            UiTheme.panel(shapes,35,231,425,204,false);UiTheme.panel(shapes,480,231,445,204,false);
            UiTheme.panel(shapes,35,93,425,127,false);UiTheme.panel(shapes,480,93,445,127,false);
        }
        shapes.end();Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        text(batch,font,"FICHA DO PERSONAGEM",35,505,1.4f,UiTheme.IVORY,680);
        String context=sheet.demo()?"Demo":sheet.inRun()?"Tentativa em andamento":"Refúgio — próxima tentativa";
        text(batch,font,sheet.profession().title+"  |  "+sheet.weapon().label+" ("+sheet.rarity().label+")  |  "
            +sheet.difficulty().label+"  |  "+context,35,467,.98f,UiTheme.TEAL,WIDTH);
        if(selected==0)attributes(batch,font,sheet);else progression(batch,font,sheet);
        text(batch,font,"Setas: página "+(selected+1)+"/"+PAGE_COUNT+"  |  "+footer,35,45,.9f,Color.LIGHT_GRAY,WIDTH);
        batch.end();font.getData().setScale(1);font.setColor(Color.WHITE);
    }

    private static void attributes(SpriteBatch batch,BitmapFont font,CharacterSheet sheet) {
        text(batch,font,sheet.weaponPower(),35,442,.9f,Color.LIGHT_GRAY,WIDTH);
        text(batch,font,"ATRIBUTOS",55,404,.96f,UiTheme.IVORY,270);
        centered(batch,font,"Base",345,404,160,.92f,Color.LIGHT_GRAY);
        centered(batch,font,"Permanente",535,404,170,.92f,Color.LIGHT_GRAY);
        centered(batch,font,sheet.inRun()?"Atual":"Prévia",735,404,170,.92f,UiTheme.TEAL);
        int index=0;
        for(CharacterSheet.Stat stat:sheet.stats()) {
            float y=376-index++*22;
            text(batch,font,stat.label(),55,y,.92f,UiTheme.IVORY,270);
            centered(batch,font,number(stat.base(),stat.unit()),345,y,160,.92f,Color.LIGHT_GRAY);
            centered(batch,font,stat.permanent()==null?"—":number(stat.permanent(),stat.unit()),535,y,170,.92f,UiTheme.IVORY);
            centered(batch,font,number(stat.current(),stat.unit()),735,y,170,.92f,UiTheme.TEAL);
        }
        text(batch,font,"Base: profissão e arma Comum. Permanente: altar e forja. "
            +(sheet.inRun()?"Atual: inclui efeitos da tentativa.":"Prévia: início da próxima tentativa."),
            35,128,.82f,Color.LIGHT_GRAY,WIDTH);
        text(batch,font,(sheet.inRun()?"Vida: ":"Vida inicial: ")+number(Math.max(0,sheet.health()),"")+"  |  Estamina: "+number(sheet.stamina(),"")
            +"  |  Nível: "+sheet.level()+(sheet.permanentKnown()?"":"  |  Permanente não registrado nesta consulta."),
            35,107,.88f,UiTheme.IVORY,WIDTH);
        font.getData().setScale(.82f);font.setColor(Color.GOLD);
        String conditions=sheet.conditions().isEmpty()?"Sem condições temporárias de movimento.":String.join("  |  ",sheet.conditions());
        font.draw(batch,conditions,35,86,WIDTH,Align.left,true);
    }

    private static void progression(SpriteBatch batch,BitmapFont font,CharacterSheet sheet) {
        CharacterSheet.Resources resources=sheet.resources();CharacterSheet.Progress progress=sheet.progress();
        text(batch,font,"RECURSOS",53,412,1,UiTheme.TEAL,388);
        entry(batch,font,"Óbolos guardados",resources.available()?Integer.toString(resources.obols()):"—",53,381,389);
        entry(batch,font,"Almas compartilhadas",resources.souls()==null?"Não disponível":resources.souls().toString(),53,357,389);
        entry(batch,font,"Material guardado",resources.available()?Integer.toString(resources.forgeMaterials()):"—",53,333,389);
        entry(batch,font,"Óbolos ao retornar",sheet.demo()?"—":Integer.toString(resources.pendingObols()),53,303,389);
        entry(batch,font,"Almas ao retornar",sheet.demo()?"—":Integer.toString(resources.pendingSouls()),53,279,389);
        entry(batch,font,"Material a registrar",sheet.demo()?"—":Integer.toString(resources.pendingForgeMaterials()),53,255,389);

        text(batch,font,"PROGRESSO",498,412,1,UiTheme.TEAL,408);
        if(progress==null) {
            paragraph(batch,font,sheet.demo()?"A demo não usa moedas, materiais ou desbloqueios da campanha."
                :"O progresso permanente não está associado a esta consulta.",498,380,.96f,Color.LIGHT_GRAY,408);
        } else {
            entry(batch,font,"Tentativas concluídas",Integer.toString(progress.attempts()),498,381,408);
            entry(batch,font,"Vitórias",Integer.toString(progress.victories()),498,357,408);
            entry(batch,font,"Mortes",Integer.toString(progress.deaths()),498,333,408);
            entry(batch,font,"Necromante",unlock(progress.necromancerUnlocked()),498,303,408);
            entry(batch,font,"Fazendeiro épico",unlock(progress.farmerUnlocked()),498,279,408);
            entry(batch,font,"Centelha",progress.sparkObtained()?"Obtida":"Ainda não obtida",498,255,408);
        }

        text(batch,font,"ALTAR PERMANENTE",53,197,.97f,UiTheme.TEAL,388);
        text(batch,font,"PROMESSA E MATERIAL",498,197,.97f,UiTheme.TEAL,408);
        if(progress==null) {
            paragraph(batch,font,sheet.demo()?"Melhorias permanentes não são usadas na demo.":"Níveis do altar não registrados.",
                53,169,.92f,Color.LIGHT_GRAY,389);
            paragraph(batch,font,sheet.demo()?"Missões e materiais pertencem aos personagens da campanha."
                :"Missão e limite regional não registrados.",498,169,.92f,Color.LIGHT_GRAY,408);
        } else {
            PermanentBonuses altar=progress.altar();
            text(batch,font,"Vitalidade: "+rank(altar.vitality())+"  |  Força: "+rank(altar.strength()),53,170,.92f,UiTheme.IVORY,389);
            text(batch,font,"Agilidade: "+rank(altar.agility())+"  |  Armadura: "+rank(altar.armor()),53,146,.92f,UiTheme.IVORY,389);
            text(batch,font,"Estamina: "+rank(altar.endurance())+"  |  Recuperação: "+rank(altar.recovery()),53,122,.92f,UiTheme.IVORY,389);
            paragraph(batch,font,progress.farmerQuest().description,498,170,.85f,UiTheme.IVORY,408);
            text(batch,font,"Material em "+progress.materialRegionLabel()+": "+(progress.materialAvailable()?"pode ser obtido":"já obtido"),
                498,112,.8f,Color.LIGHT_GRAY,408);
        }
        String note=sheet.demo()?"Demo: consulta dos atributos desta tentativa."
            :sheet.inRun()?"Recursos guardados e ganhos ao retornar são mostrados separadamente.":"Refúgio: os atributos e recursos permanentes pertencem a este personagem.";
        text(batch,font,note,35,75,.82f,Color.LIGHT_GRAY,WIDTH);
    }

    private static String rank(int value){return value+"/"+PermanentAttribute.MAX_RANK;}
    private static String unlock(Boolean value){return value==null?"Não disponível":value?"Liberado":"Bloqueado";}
    private static String number(float value,String unit) {
        String formatted=Math.abs(value)>=100_000?String.format(Locale.ROOT,"%.2e",value):CombatNumbers.formatRate(value);
        return formatted+unit;
    }
    private static void entry(SpriteBatch batch,BitmapFont font,String label,String value,float x,float y,float width) {
        text(batch,font,label,x,y,.9f,UiTheme.IVORY,width*.60f);
        font.getData().setScale(.88f);font.setColor(UiTheme.TEAL);
        GlyphLayout layout=new GlyphLayout(font,fit(font,value,width*.40f));font.draw(batch,layout,x+width-layout.width,y);
    }
    private static void paragraph(SpriteBatch batch,BitmapFont font,String value,float x,float y,float scale,Color color,float width) {
        font.getData().setScale(scale);font.setColor(color);font.draw(batch,value,x,y,width,Align.left,true);
    }
    private static void text(SpriteBatch batch,BitmapFont font,String value,float x,float y,float scale,Color color,float width) {
        font.getData().setScale(scale);font.setColor(color);font.draw(batch,fit(font,value,width),x,y);
    }
    private static void centered(SpriteBatch batch,BitmapFont font,String value,float x,float y,float width,float scale,Color color) {
        font.getData().setScale(scale);font.setColor(color);
        GlyphLayout layout=new GlyphLayout(font,fit(font,value,width));font.draw(batch,layout,x+(width-layout.width)/2,y);
    }
    /** Keep both the field name and its final value visible when a technical label is unusually long. */
    public static String fit(BitmapFont font,String value,float width) {
        Objects.requireNonNull(font);Objects.requireNonNull(value);
        if(new GlyphLayout(font,value).width<=width)return value;
        int[] codepoints=value.codePoints().toArray();int left=Math.min(30,codepoints.length/3),right=codepoints.length-left;
        while(right>=0) {
            String candidate=new String(codepoints,0,left)+"..."+new String(codepoints,codepoints.length-right,right);
            if(new GlyphLayout(font,candidate).width<=width)return candidate;
            if(right>0)right--;else if(left>0)left--;else return "";
        }
        return "";
    }
}
