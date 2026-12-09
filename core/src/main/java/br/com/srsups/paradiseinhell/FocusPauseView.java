package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.Objects;

/** Draws suspension without invoking, replacing or retaining the application's current screen. */
public final class FocusPauseView {
    private final FitViewport viewport = new FitViewport(960, 540);
    private final Rectangle resume = new Rectangle(280, 177, 400, 52);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = UiTheme.bodyFont(), title = UiTheme.titleFont();
    private boolean disposed;

    public FocusPauseView() { resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()); }

    public Rectangle boundsResume() { return new Rectangle(resume); }

    /** Pixel coordinates use the same top-left origin as Gdx.input.getX/getY. */
    public boolean containsResume(int screenX, int screenY) {
        Vector2 point = viewport.unproject(new Vector2(screenX, screenY));
        return resume.contains(point);
    }

    public void resize(int width, int height) {
        if (!disposed) viewport.update(width, height, true);
    }

    /** Input and lifecycle transitions belong to Main; drawing never advances the suspension model. */
    public void render(FocusSuspension suspension) {
        if (disposed) return;
        Objects.requireNonNull(suspension);
        boolean returning = !suspension.blocking();
        boolean ready = suspension.available() && suspension.ready() && !suspension.confirming();
        ScreenUtils.clear(UiTheme.INK);
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        UiTheme.panel(shapes, 90, 105, 780, 340, false);
        UiTheme.panel(shapes, resume.x, resume.y, resume.width, resume.height, ready);
        shapes.end();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        title.getData().setScale(1.45f);title.setColor(UiTheme.IVORY);
        center(title, "JOGO PAUSADO", 400);
        font.getData().setScale(1.1f);font.setColor(UiTheme.TEAL);
        String message = returning ? "Retomando..."
            : !suspension.available() ? "Volte à janela para continuar."
            : suspension.confirming() ? "Solte para voltar ao jogo."
            : ready ? "Enter / Esc ou clique: continuar."
            : "Solte os controles para continuar.";
        center(font, message, 337);
        font.getData().setScale(.95f);font.setColor(Color.LIGHT_GRAY);
        center(font, "A partida e os menus permanecem no mesmo ponto.", 298);
        font.getData().setScale(1);
        font.setColor(ready ? UiTheme.IVORY : Color.LIGHT_GRAY);
        center(font, returning ? "RETOMANDO"
            : !suspension.available() ? "AGUARDANDO A JANELA"
            : suspension.confirming() ? "AGUARDANDO LIBERAÇÃO"
            : "CONTINUAR [ENTER / ESC]", resume.y + 34);
        font.getData().setScale(.87f);font.setColor(Color.LIGHT_GRAY);
        center(font, "Confirme e solte a entrada antes de retomar.", 141);
        batch.end();
    }

    private void center(BitmapFont selected, String value, float y) {
        GlyphLayout layout = new GlyphLayout(selected, value);
        selected.draw(batch, layout, (960 - layout.width) / 2, y);
    }

    public void dispose() {
        if (disposed) return;
        disposed = true;
        batch.dispose();shapes.dispose();font.dispose();title.dispose();
    }
}
