package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/** Read-only session snapshot. Only an explicit export writes a diagnostic bundle. */
public final class DiagnosticsScreen extends ScreenAdapter {
    private static final int[] GUARDED_KEYS = {
        Input.Keys.ENTER, Input.Keys.ESCAPE, Input.Keys.E, Input.Keys.D,
        Input.Keys.LEFT, Input.Keys.RIGHT
    };
    private final Main game;
    private final Supplier<Screen> returnTo;
    private final FitViewport viewport = new FitViewport(960, 540);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = UiTheme.bodyFont(), titleFont = UiTheme.titleFont();
    private final Rectangle export = new Rectangle(488, 26, 300, 42);
    private final Rectangle back = new Rectangle(172, 26, 300, 42);
    private Map<String, String> environment;
    private DiagnosticReport report;
    private float inputDelay;
    private boolean inputsReleased, exportRequested, disposed;
    private int page;

    public DiagnosticsScreen(Main game, Supplier<Screen> returnTo) {
        this.game = Objects.requireNonNull(game);
        this.returnTo = Objects.requireNonNull(returnTo);
    }

    public Rectangle boundsExport() { return new Rectangle(export); }
    public Rectangle boundsBack() { return new Rectangle(back); }

    @Override public void show() {
        Gdx.input.setInputProcessor(null);
        game.controls().blockUntilReleased();
        inputDelay = .2f;
        inputsReleased = false;
        environment = Map.copyOf(game.diagnosticEnvironment());
        report = game.diagnostics().report(environment);
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }

    @Override public void render(float delta) {
        inputDelay = Math.max(0, inputDelay - (Float.isFinite(delta) ? Math.max(0, delta) : 0));
        inputsReleased |= !heldInput();
        Vector2 pointer = viewport.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        if (inputDelay == 0 && inputsReleased && handleInput(pointer)) return;
        ScreenUtils.clear(UiTheme.INK);
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        UiTheme.panel(shapes, 32, 144, 896, 309, false);
        UiTheme.panel(shapes, back.x, back.y, back.width, back.height, back.contains(pointer));
        UiTheme.panel(shapes, export.x, export.y, export.width, export.height, export.contains(pointer));
        shapes.end();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        titleFont.getData().setScale(1.1f);
        titleFont.setColor(UiTheme.IVORY);
        GlyphLayout title = new GlyphLayout(titleFont, "DIAGNÓSTICO LOCAL");
        titleFont.draw(batch, title, (960 - title.width) / 2, 516);
        centered("Leitura congelada ao abrir esta tela. Nenhum save é incluído.", 480, .95f, Color.LIGHT_GRAY, 0, 960);
        if (page == 0) performance(); else environment();
        centered("Esquerda / direita: " + (page == 0 ? "Medições" : "Ambiente") + " (" + (page + 1) + "/2)",
            125, .9f, UiTheme.TEAL, 0, 960);
        if (exportRequested) {
            boolean failed = !game.diagnostics().error().isEmpty();
            text(failed ? game.diagnostics().error() : "Exportado: " + game.diagnostics().directory(),
                35, 102, .82f, failed ? Color.SALMON : UiTheme.TEAL, 890);
            text(failed ? "Tente novamente com E. Seu progresso não foi alterado." : "JSON, CSV de frames/heap e instruções. Exportação manual, somente neste computador.",
                35, 83, .8f, Color.LIGHT_GRAY, 890);
        }
        centered("Voltar [Esc]", back.y + 28, 1, UiTheme.IVORY, back.x, back.width);
        centered("Exportar [E]", export.y + 28, 1, UiTheme.IVORY, export.x, export.width);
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
            game.setScreen(Objects.requireNonNull(returnTo.get(), "Diagnostic return screen"));
            return true;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) page = 0;
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) page = 1;
        if (Gdx.input.isKeyJustPressed(Input.Keys.E) || clicked && export.contains(pointer)) {
            game.diagnostics().export(environment);
            exportRequested = true;
        }
        return false;
    }

    private void performance() {
        FrameDiagnostics.Snapshot values = report.snapshot();
        text("FRAMES DA SESSÃO", 52, 428, 1.05f, UiTheme.TEAL, 850);
        text("Registrados: " + values.totalFrames() + "   |   Intervalos de 50 ms ou mais: " + values.slowFrames(),
            52, 397, 1, UiTheme.IVORY, 850);
        timing("Intervalo entre frames", values.intervals(), 363);
        timing("Render: CPU / envio ao driver", values.renders(), 333);
        text("Mediana e p95 da janela recente (até " + FrameDiagnostics.FRAME_LIMIT + " frames). p95: 95% não passam desse tempo.",
            52, 304, .83f, Color.LIGHT_GRAY, 850);
        text("Intervalo inclui VSync/espera; menus também contam. Render não mede tempo da GPU.",
            52, 282, .83f, Color.LIGHT_GRAY, 850);
        text("HEAP JAVA", 52, 247, 1.05f, UiTheme.TEAL, 850);
        if (values.heaps().isEmpty()) text("Ainda sem amostras de memória.", 52, 217, 1, UiTheme.IVORY, 850);
        else {
            long peak = values.heaps().stream().mapToLong(FrameDiagnostics.HeapSample::usedBytes).max().orElse(0);
            text("Último: " + mib(values.heaps().getLast().usedBytes()) + "   |   Maior recente: " + mib(peak)
                + "   |   Amostras: " + values.heaps().size(), 52, 217, 1, UiTheme.IVORY, 850);
        }
        text("Heap usado pelo Java; não representa RAM total, memória nativa, texturas ou VRAM.",
            52, 185, .84f, Color.LIGHT_GRAY, 850);
        text("A coleta pausa nesta tela. Para outra leitura, volte ao jogo e abra o diagnóstico novamente.",
            52, 164, .82f, Color.LIGHT_GRAY, 850);
    }

    private void timing(String label, FrameDiagnostics.Timing value, float y) {
        text(label + ": " + (value.samples() == 0 ? "sem amostras" : "mediana " + ms(value.medianMillis())
            + "   |   p95 " + ms(value.p95Millis()) + "   |   " + value.samples() + " amostras"),
            52, y, .98f, UiTheme.IVORY, 850);
    }

    private void environment() {
        text("AMBIENTE DESTA ABERTURA", 52, 428, 1.05f, UiTheme.TEAL, 850);
        text("Jogo: " + value("appVersion") + "   |   Balanceamento: " + value("balanceRevision"), 52, 397, .94f, UiTheme.IVORY, 850);
        text("Sistema: " + value("osName") + " " + value("osVersion") + "   |   " + value("architecture"), 52, 366, .94f, UiTheme.IVORY, 850);
        text("Java: " + value("javaVersion") + "   |   Processadores disponíveis: " + value("processors"), 52, 335, .94f, UiTheme.IVORY, 850);
        text("GPU / driver: " + value("glRenderer"), 52, 304, .94f, UiTheme.IVORY, 850);
        text("Fabricante: " + value("glVendor"), 52, 273, .94f, UiTheme.IVORY, 850);
        text("OpenGL: " + value("glVersion"), 52, 242, .94f, UiTheme.IVORY, 850);
        text("Janela: " + value("windowWidth") + " × " + value("windowHeight")
            + "   |   Tela cheia: " + ("true".equals(value("fullscreen")) ? "sim" : "não"), 52, 211, .94f, UiTheme.IVORY, 850);
        text("Exportação local sem envio automático, personagens, moedas, checkpoints ou histórico de partidas.",
            52, 172, .83f, Color.LIGHT_GRAY, 850);
    }

    private String value(String key) { return report.environment().getOrDefault(key, "não disponível"); }
    private static String ms(double value) { return String.format(Locale.ROOT, "%.2f ms", value); }
    private static String mib(long bytes) { return String.format(Locale.ROOT, "%.1f MiB", bytes / 1048576d); }

    private void text(String value, float x, float y, float scale, Color color, float width) {
        font.getData().setScale(scale);
        font.setColor(color);
        font.draw(batch, fit(value, width), x, y);
    }

    private void centered(String value, float y, float scale, Color color, float x, float width) {
        font.getData().setScale(scale);
        font.setColor(color);
        GlyphLayout layout = new GlyphLayout(font, fit(value, width - 16));
        font.draw(batch, layout, x + (width - layout.width) / 2, y);
    }

    private String fit(String value, float width) {
        if (new GlyphLayout(font, value).width <= width) return value;
        int left = Math.min(38, value.length() / 3), right = value.length() - left;
        while (right > 0) {
            String candidate = value.substring(0, left) + "..." + value.substring(value.length() - right);
            if (new GlyphLayout(font, candidate).width <= width) return candidate;
            right--;
        }
        return "...";
    }

    @Override public void dispose() {
        if (disposed) return;
        disposed = true;
        batch.dispose(); shapes.dispose(); font.dispose(); titleFont.dispose();
    }
}
