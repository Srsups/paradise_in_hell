package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.Objects;
import java.util.function.Supplier;

/** Narrative previews borrow shared art and never open or modify a run. */
public final class SceneGalleryScreen extends ScreenAdapter {
    private static final int[] GUARDED_KEYS = {
        Input.Keys.ENTER, Input.Keys.ESCAPE, Input.Keys.NUM_1, Input.Keys.NUM_2,
        Input.Keys.NUMPAD_1, Input.Keys.NUMPAD_2, Input.Keys.I, Input.Keys.G
    };
    private final Main game;
    private final Supplier<Screen> returnTo;
    private final FitViewport viewport = new FitViewport(960, 540);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = UiTheme.bodyFont(), titleFont = UiTheme.titleFont();
    private final Rectangle opening = new Rectangle(40, 135, 432, 320);
    private final Rectangle guardian = new Rectangle(488, 135, 432, 320);
    private final Rectangle back = new Rectangle(358, 36, 244, 44);
    private final TextureRegion openingPreview, guardianPreview,openingHero,openingGuide;
    private float inputDelay = .2f;
    private boolean inputsReleased, disposed;

    public SceneGalleryScreen(Main game, Supplier<Screen> returnTo) {
        this.game = Objects.requireNonNull(game);
        this.returnTo = Objects.requireNonNull(returnTo);
        openingPreview = SceneryVisuals.cover(game.visuals().scenery().preview(SceneryTheme.STYX), 408, 140);
        guardianPreview = SceneryVisuals.cover(game.visuals().scenery().preview(SceneryTheme.GUARDIAN), 408, 140);
        openingHero=game.visuals().expanded().region(DialoguePortrait.PROTAGONIST.regionName());
        openingGuide=game.visuals().expanded().region(DialoguePortrait.CHARON_NEUTRAL.regionName());
    }

    public Rectangle boundsOpening() { return new Rectangle(opening); }
    public Rectangle boundsGuardian() { return new Rectangle(guardian); }
    public Rectangle boundsBack() { return new Rectangle(back); }

    @Override public void show() {
        Gdx.input.setInputProcessor(null);
        game.controls().blockUntilReleased();
        inputDelay = .2f;
        inputsReleased = false;
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }

    @Override public void render(float delta) {
        inputDelay = Math.max(0, inputDelay - (Float.isFinite(delta) ? Math.max(0, delta) : 0));
        inputsReleased |= !heldInput();
        Vector2 pointer = viewport.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        if (inputDelay <= 0 && inputsReleased && handleInput(pointer)) return;

        ScreenUtils.clear(UiTheme.INK);
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawPanel(opening, pointer);
        drawPanel(guardian, pointer);
        UiTheme.panel(shapes, back.x, back.y, back.width, back.height, back.contains(pointer));
        shapes.end();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.setColor(Color.WHITE);
        titleFont.getData().setScale(1.12f);
        titleFont.setColor(UiTheme.IVORY);
        GlyphLayout heading = new GlyphLayout(titleFont, "CENAS DO SUBMUNDO");
        titleFont.draw(batch, heading, (960 - heading.width) / 2, 518);
        centered("Reveja os pilotos narrativos fora da tentativa.", 480, 1, UiTheme.TEAL, 0, 960);
        drawCard(opening, openingPreview, "Abertura",
            "O encontro com Zeus que transforma uma vida comum em uma viagem ao Submundo.",
            "1 / I / Enter");
        drawCard(guardian, guardianPreview, "Encontro com o Guardião",
            "A chegada à arena, o diálogo e o desafio do Guardião. A prévia termina antes do combate.",
            "2 / G");
        centered("As prévias não alteram seu progresso.", 111, .94f, Color.LIGHT_GRAY, 0, 960);
        centered("Voltar [Esc]", back.y + 29, 1.02f, UiTheme.IVORY, back.x, back.width);
        batch.end();
    }

    private boolean heldInput() {
        for (int key : GUARDED_KEYS) if (Gdx.input.isKeyPressed(key)) return true;
        return Gdx.input.isButtonPressed(Input.Buttons.LEFT)
            || game.controls().physicallyPressed(ControlAction.ATTACK);
    }

    private boolean handleInput(Vector2 pointer) {
        boolean clicked = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || clicked && back.contains(pointer)) {
            game.controls().blockUntilReleased();
            game.setScreen(Objects.requireNonNull(returnTo.get(), "Gallery return screen"));
            return true;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.I)
            || Gdx.input.isKeyJustPressed(Input.Keys.NUM_1) || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_1)
            || clicked && opening.contains(pointer)) {
            game.controls().blockUntilReleased();
            game.openOpening(() -> new SceneGalleryScreen(game, returnTo), false);
            return true;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.G) || Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)
            || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_2) || clicked && guardian.contains(pointer)) {
            game.controls().blockUntilReleased();
            game.openGuardianPreview(() -> new SceneGalleryScreen(game, returnTo));
            return true;
        }
        return false;
    }

    private void drawPanel(Rectangle card, Vector2 pointer) {
        UiTheme.panel(shapes, card.x, card.y, card.width, card.height, card.contains(pointer));
        shapes.setColor(card.contains(pointer) ? UiTheme.TEAL : UiTheme.BRONZE);
        shapes.rect(card.x + 12, card.y + 12, card.width - 24, 36);
    }

    private void drawCard(Rectangle card, TextureRegion image, String title, String description, String shortcut) {
        batch.setColor(card==opening?Color.DARK_GRAY:Color.WHITE);
        batch.draw(image, card.x + 12, card.y + 166, card.width - 24, 140);
        batch.setColor(Color.WHITE);
        if(card==opening){
            batch.draw(openingHero,card.x+65,card.y+166,140,140);
            batch.draw(openingGuide,card.x+227,card.y+166,140,140);
        }
        centered(title, card.y + 147, 1.16f, UiTheme.IVORY, card.x + 12, card.width - 24);
        font.getData().setScale(.98f);
        font.setColor(Color.LIGHT_GRAY);
        font.draw(batch, description, card.x + 18, card.y + 115, card.width - 36, Align.left, true);
        centered(shortcut, card.y + 66, .9f, UiTheme.TEAL, card.x + 12, card.width - 24);
        centered("Assistir", card.y + 38, 1.08f, UiTheme.INK, card.x + 12, card.width - 24);
    }

    private void centered(String text, float y, float scale, Color color, float x, float width) {
        font.getData().setScale(scale);
        font.setColor(color);
        GlyphLayout layout = new GlyphLayout(font, text);
        font.draw(batch, layout, x + (width - layout.width) / 2, y);
    }

    @Override public void dispose() {
        if (disposed) return;
        disposed = true;
        batch.dispose();
        shapes.dispose();
        font.dispose();
        titleFont.dispose();
    }
}
