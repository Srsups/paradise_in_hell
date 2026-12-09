package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import java.util.List;

/** Short, bounded damage labels. Weapon labels report health actually removed, never nominal overkill. */
public class DamageNumber {
    public static final int LIMIT = 64, REDUCED_LIMIT = 12;
    public float x, y;
    public String texto;
    private float remaining = .7f;
    private final WeaponType weapon;

    public DamageNumber(String texto, float x, float y) { this(texto,x,y,null); }
    private DamageNumber(String texto,float x,float y,WeaponType weapon) {
        this.texto=texto;this.x=x;this.y=y;this.weapon=weapon;
    }
    public static DamageNumber weapon(float actual,float x,float y,WeaponType weapon) {
        if(!Float.isFinite(actual)||actual<=0)throw new IllegalArgumentException("Invalid effective damage");
        return new DamageNumber(CombatNumbers.format(actual),x,y,java.util.Objects.requireNonNull(weapon));
    }
    public static void add(List<DamageNumber> numbers,DamageNumber number) {
        while(numbers.size()>=LIMIT)numbers.removeFirst();
        numbers.add(number);
    }
    public WeaponType weapon(){return weapon;}
    public void update(float delta) { y+=35*delta;remaining-=delta; }
    public boolean deveSerRemovido() { return remaining<=0; }
    public boolean visible(HudSettings.DamageNumbers mode) {
        return remaining>0 && mode!=HudSettings.DamageNumbers.HIDDEN
            && (mode!=HudSettings.DamageNumbers.REDUCED || remaining>.3f);
    }
    public static void drawAll(List<DamageNumber> numbers,SpriteBatch batch,BitmapFont font,HudSettings.DamageNumbers mode) {
        if(mode==HudSettings.DamageNumbers.HIDDEN)return;
        int first=mode==HudSettings.DamageNumbers.REDUCED?Math.max(0,numbers.size()-REDUCED_LIMIT):0;
        for(int i=first;i<numbers.size();i++)if(numbers.get(i).visible(mode))numbers.get(i).draw(batch,font);
    }
    public void draw(SpriteBatch batch,BitmapFont font) {
        float r=font.getColor().r,g=font.getColor().g,b=font.getColor().b,a=font.getColor().a;
        float sx=font.getData().scaleX,sy=font.getData().scaleY;
        Color tint=weapon==null?Color.WHITE:FeedbackVisuals.color(weapon);
        font.setColor(tint.r,tint.g,tint.b,Math.min(1,remaining/.18f));
        font.getData().setScale(.65f);
        font.draw(batch,texto,x,y,0,Align.center,false);
        font.getData().setScale(sx,sy);font.setColor(r,g,b,a);
    }
}
