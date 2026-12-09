package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Read-only, paged list of the boons already chosen in this attempt. */
public final class BoonPanel {
    private static final int PER_PAGE = 6;
    private final RunSession session;
    private final GameControls controls;
    private final Supplier<CharacterSheet> sheetSource;
    private final Rectangle sheetButton=new Rectangle(760,486,165,35);
    private final Rectangle synergiesButton=new Rectangle(555,486,190,35);
    private boolean open;
    private boolean showingSynergies;
    private CharacterSheet sheet;
    private int page;
    public BoonPanel(RunSession session) { this(session,new GameControls()); }
    public BoonPanel(RunSession session,GameControls controls) { this(session,controls,null); }
    public BoonPanel(RunSession session,GameControls controls,Supplier<CharacterSheet> sheetSource) {
        this.session=Objects.requireNonNull(session);this.controls=Objects.requireNonNull(controls);this.sheetSource=sheetSource;
    }
    public boolean open() { return open; }
    public void toggle() { open = !open; page = 0;sheet=null;showingSynergies=false; }
    public void close() { open = false;page=0;sheet=null;showingSynergies=false; }
    public boolean hasSheet(){return sheetSource!=null;}
    public boolean showingSheet(){return sheet!=null;}
    public Rectangle boundsSheet(){return new Rectangle(sheetButton);}
    public Rectangle boundsSynergies(){return new Rectangle(synergiesButton);}
    public boolean showingSynergies(){return showingSynergies;}
    public void toggleSynergies(){if(open){showingSynergies=!showingSynergies;sheet=null;page=0;}}
    public void toggleSheet() {
        if(!open||!hasSheet())return;
        sheet=sheet==null?Objects.requireNonNull(sheetSource.get(),"Character sheet snapshot"):null;
        page=0;showingSynergies=false;
    }
    public List<Upgrade> acquired() { return Arrays.stream(Upgrade.values()).filter(u -> session.rank(u) > 0).toList(); }
    public int pageCount() { return showingSynergies?1:showingSheet()?CharacterSheetView.PAGE_COUNT:Math.max(1, (acquired().size() + PER_PAGE - 1) / PER_PAGE); }
    public int page() { return page; }
    public void movePage(int direction) { page = Math.max(0, Math.min(pageCount() - 1, page + direction)); }
    public void draw(SpriteBatch batch, ShapeRenderer shapes, BitmapFont font) {draw(batch,shapes,font,null);}
    public void draw(SpriteBatch batch, ShapeRenderer shapes, BitmapFont font,PilotArt art) {
        if(showingSynergies){drawSynergies(batch,shapes,font);return;}
        if(showingSheet()) {
            CharacterSheetView.draw(batch,shapes,font,sheet,page,controls.label(ControlAction.BOONS)+" ou ESC: fechar | C: dádivas | Jogo pausado");
            shapes.begin(ShapeRenderer.ShapeType.Filled);drawSheetButton(shapes);
            UiTheme.panel(shapes,synergiesButton.x,synergiesButton.y,synergiesButton.width,synergiesButton.height,false);shapes.end();
            batch.begin();drawSheetButton(batch,font);drawSynergiesButton(batch,font);batch.end();return;
        }
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0, 0, 0, .94f); shapes.rect(0, 0, 960, 540);
        shapes.setColor(.13f, .16f, .23f, 1);
        List<Upgrade> boons = acquired();
        for (int i = page * PER_PAGE; i < Math.min(boons.size(), (page + 1) * PER_PAGE); i++) {
            int slot = i % PER_PAGE;
            shapes.rect(35 + slot % 2 * 455, 300 - slot / 2 * 105, 435, 92);
        }
        if(hasSheet())drawSheetButton(shapes);
        UiTheme.panel(shapes,synergiesButton.x,synergiesButton.y,synergiesButton.width,synergiesButton.height,false);
        shapes.end(); Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin(); font.getData().setScale(1.4f); font.setColor(Color.GOLD);
        font.draw(batch, "DÁDIVAS DA TENTATIVA", 35, 505);
        if(hasSheet())drawSheetButton(batch,font);
        drawSynergiesButton(batch,font);
        font.getData().setScale(1); font.setColor(Color.WHITE);
        PlayerState player = session.player();
        font.getData().setScale(.9f);
        font.draw(batch, player.getProfession().title + " | "+player.getWeapon().label+" ("+player.getWeaponRarity().label+")"
            +" | Vida: "+CombatNumbers.format(Math.max(0,player.getVida()))+"/"+CombatNumbers.format(player.getVidaMaxima())
            +" | Dano: "+CombatNumbers.format(player.getDano())+" | Ataques/s: "+CombatNumbers.formatRate(player.attacksPerSecond()),35,462);
        font.draw(batch,"Movimento: "+CombatNumbers.format(player.movementSpeed())+" | Sorte: "+CombatNumbers.format(player.getLuckMultiplier())+"x"
            +" | Estamina: "+CombatNumbers.format(player.getEstaminaAtual())+"/"+CombatNumbers.format(player.getEstaminaMaxima())
            +" | Nível "+player.getNivel()+" | XP: "+CombatNumbers.format(player.getXpAtual())+"/"+player.getXpParaProximoNivel(),35,441);
        font.draw(batch,"Tempo: "+RunProgress.formatTime(session.progress().elapsed())+" | Abates: "+session.progress().kills()
            +(session.isDemo()?"": " | Ao retornar: "+session.earnedObols()+" Óbolos e "+session.earnedSouls()+" Almas | "+session.variation().label)
            +(player.getProfession()==Profession.NECROMANTE?" | Aliados: "+session.necromancy().allies().size()+"/6":""),35,420);
        font.getData().setScale(1);
        if (boons.isEmpty()) font.draw(batch, "Você ainda não escolheu dádivas nesta tentativa.", 190, 280);
        for (int i = page * PER_PAGE; i < Math.min(boons.size(), (page + 1) * PER_PAGE); i++) {
            Upgrade boon = boons.get(i); int slot = i % PER_PAGE;
            float x = 48 + slot % 2 * 455, y = 376 - slot / 2 * 105;
            if(art!=null){batch.setColor(Color.WHITE);batch.draw(art.boonIcon(boon),x,y-28,32,32);x+=43;}
            font.setColor(boon.rarity.red, boon.rarity.green, boon.rarity.blue, 1);
            font.getData().setScale(.9f);
            font.draw(batch, boon.title + " | " + boon.rarity.label, x, y);
            font.setColor(Color.WHITE); font.getData().setScale(.9f);
            font.draw(batch, boon.description, x, y - 22, art==null?405:360, 8, true);
            font.getData().setScale(1);
            String rank = boon.maxRank == Integer.MAX_VALUE ? "Escolhida " + session.rank(boon) + " vez(es)"
                : "Nível " + session.rank(boon) + "/" + boon.maxRank;
            if (boon == Upgrade.RESSURREICAO && !player.possuiRessurreicao()) rank += " | Consumida";
            if (boon == Upgrade.CURA) rank += " | Cura já aplicada";
            if (boon == Upgrade.ECO_DO_ESTIGE) rank += " | "+boon.originLabel();
            font.draw(batch, rank, x, y - 60);
        }
        font.setColor(Color.LIGHT_GRAY);
        font.getData().setScale(.88f);
        if(session.questEnabled() && session.farmerQuest()!=FarmerQuest.NOT_STARTED)
            font.draw(batch,"Promessa: "+session.farmerQuest().description,35,82,890,8,true);
        else if(player.getProfession()==Profession.FAZENDEIRO)
            font.draw(batch,controls.label(ControlAction.SWITCH_TOOL)+" no combate: alternar ancinho e foice. As ferramentas compartilham a recarga.",35,82);
        font.getData().setScale(1);
        font.draw(batch, controls.label(ControlAction.BOONS)+" ou ESC: fechar | Setas: página " + (page + 1) + "/" + pageCount()
            + (hasSheet()?" | C: ficha":"")+" | Jogo pausado", 35, 45,890,8,true);
        batch.end();
    }
    private void drawSynergies(SpriteBatch batch,ShapeRenderer shapes,BitmapFont font) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(UiTheme.INK);shapes.rect(0,0,960,540);
        UiTheme.panel(shapes,synergiesButton.x,synergiesButton.y,synergiesButton.width,synergiesButton.height,true);
        if(hasSheet())drawSheetButton(shapes);
        List<BoonSynergies.Entry> entries=BoonSynergies.entries(session);
        for(int i=0;i<entries.size();i++)UiTheme.panel(shapes,35,250-i*175,890,150,entries.get(i).active());
        shapes.end();
        batch.begin();font.getData().setScale(1.4f);font.setColor(Color.GOLD);
        font.draw(batch,"COMBINAÇÕES",35,505);drawSynergiesButton(batch,font);
        if(hasSheet())drawSheetButton(batch,font);
        font.getData().setScale(.95f);font.setColor(UiTheme.IVORY);
        font.draw(batch,"Obtenha as duas dádivas: o efeito se ativa automaticamente.",35,454);
        for(int i=0;i<entries.size();i++) {
            BoonSynergies.Entry entry=entries.get(i);float y=375-i*175;
            font.getData().setScale(1.1f);font.setColor(entry.active()?Color.GOLD:UiTheme.IVORY);
            font.draw(batch,entry.title()+" — "+(entry.active()?"ATIVA":"INCOMPLETA"),52,y);
            font.getData().setScale(.93f);font.setColor(Color.LIGHT_GRAY);
            font.draw(batch,entry.requirements(),52,y-28,852,8,true);
            font.setColor(UiTheme.IVORY);font.draw(batch,entry.description(),52,y-59,852,8,true);
        }
        font.getData().setScale(.92f);font.setColor(Color.LIGHT_GRAY);
        font.draw(batch,controls.label(ControlAction.BOONS)+" ou ESC: fechar | J: dádivas"+(hasSheet()?" | C: ficha":"")+" | Jogo pausado",35,38,890,8,true);
        font.getData().setScale(1);font.setColor(Color.WHITE);batch.end();
    }
    private void drawSynergiesButton(SpriteBatch batch,BitmapFont font) {
        font.getData().setScale(.85f);font.setColor(UiTheme.IVORY);
        GlyphLayout label=new GlyphLayout(font,showingSynergies?"DÁDIVAS [J]":"COMBINAÇÕES [J]");
        font.draw(batch,label,synergiesButton.x+(synergiesButton.width-label.width)/2,synergiesButton.y+24);
        font.getData().setScale(1);font.setColor(Color.WHITE);
    }
    private void drawSheetButton(ShapeRenderer shapes) {
        UiTheme.panel(shapes,sheetButton.x,sheetButton.y,sheetButton.width,sheetButton.height,showingSheet());
    }
    private void drawSheetButton(SpriteBatch batch,BitmapFont font) {
        font.getData().setScale(.9f);font.setColor(UiTheme.IVORY);
        GlyphLayout label=new GlyphLayout(font,showingSheet()?"DÁDIVAS [C]":"FICHA [C]");
        font.draw(batch,label,sheetButton.x+(sheetButton.width-label.width)/2,sheetButton.y+24);
        font.getData().setScale(1);font.setColor(Color.WHITE);
    }
}

