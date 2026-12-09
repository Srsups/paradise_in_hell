package br.com.srsups.paradiseinhell;

/** Personal side choice: farther dashes trade frequency for distance, never grant invulnerability. */
public enum TraversalStyle {
    NORMAL("Passo normal", "Dash de 0,15 s; recarga de 1 s.", 1, 1),
    TRAVESSIA("Passo da Travessia", "Dash 25% mais longo; recarga 50% maior.\nMesmo custo de estamina e velocidade.\nNão concede invulnerabilidade.", 1.25f, 1.5f);

    public final String title,description;
    public final float durationMultiplier,cooldownMultiplier;
    TraversalStyle(String title,String description,float durationMultiplier,float cooldownMultiplier){
        this.title=title;this.description=description;this.durationMultiplier=durationMultiplier;this.cooldownMultiplier=cooldownMultiplier;
    }
}
