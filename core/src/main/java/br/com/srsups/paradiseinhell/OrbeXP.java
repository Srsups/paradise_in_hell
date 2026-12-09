package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class OrbeXP {
    public float x, y;
    public int valorXP;
    private final TextureRegion textura;
    public OrbeXP(float x, float y, TextureRegion textura) { this(x, y, textura, 1); }
    public OrbeXP(float x, float y, TextureRegion textura, int valorXP) {
        if (valorXP <= 0) throw new IllegalArgumentException("XP must be positive");
        this.x = x; this.y = y; this.textura = textura; this.valorXP = valorXP;
    }
    /** Consolidate a nearby uncollected crystal without changing position or borrowing another texture. */
    boolean absorb(int amount) {
        if (amount <= 0 || valorXP <= 0) throw new IllegalArgumentException("XP must be positive");
        long combined=(long)valorXP+amount;
        if(combined>Integer.MAX_VALUE)return false;
        valorXP=(int)combined;return true;
    }
    public void draw(SpriteBatch batch) { batch.draw(textura, x, y, 6, 6); }
}
