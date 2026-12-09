package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Actual OpenGL diagnostics and navigation with no access to the player's files. */
public final class DiagnosticsSmoke {
    private DiagnosticsSmoke() {}

    private static final class Personal implements ProfileStore {
        String saved = new CampaignProfile().toJson();
        int writes;
        @Override public CampaignProfile load() { return CampaignProfile.fromJson(saved); }
        @Override public void save(CampaignProfile value) throws IOException {
            writes++;
            throw new IOException("Diagnostics may not save a character");
        }
    }
    private static final class Global implements SharedProgressStore {
        final String saved = new SharedProgress().toJson();
        int reads, writes;
        @Override public SharedProgress load() { reads++; return SharedProgress.fromJson(saved); }
        @Override public void save(SharedProgress value) throws IOException {
            writes++;
            throw new IOException("Diagnostics may not trigger global migrations");
        }
    }
    private static final class Exports implements DiagnosticStore {
        int calls;
        boolean fail;
        DiagnosticReport saved;
        @Override public String save(DiagnosticReport value) throws IOException {
            calls++;
            if (fail) throw new IOException("Synthetic diagnostic export failure");
            saved = value;
            return "memory/" + "very-long-local-diagnostic-folder/".repeat(20) + value.id();
        }
    }
    private static final class Fixture implements AutoCloseable {
        final Personal[] personal = new Personal[SaveSlots.COUNT];
        final Global global = new Global();
        final Exports exports = new Exports();
        final String[] durable = new String[SaveSlots.COUNT], live = new String[SaveSlots.COUNT];
        final Input actualInput = Gdx.input;
        final Application actualApp = Gdx.app;
        final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
        boolean leftHeld, leftPressed, exited;
        int mouseX, mouseY;
        final Main game;

        Fixture() throws Exception {
            for (int i = 0; i < personal.length; i++) {
                personal[i] = new Personal();
                CampaignProfile profile = new CampaignProfile();
                profile.createCharacter(i == personal.length - 1 ? Profession.NECROMANTE : Profession.CACADOR, GameDifficulty.MEDIUM);
                personal[i].saved = profile.toJson();
            }
            Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> switch (method.getName()) {
                case "isKeyPressed" -> held.contains((int) args[0]);
                case "isKeyJustPressed" -> pressed.contains((int) args[0]);
                case "isButtonPressed" -> (int) args[0] == Input.Buttons.LEFT && leftHeld;
                case "isButtonJustPressed" -> (int) args[0] == Input.Buttons.LEFT && leftPressed;
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(actualInput, args);
            });
            Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class}, (proxy, method, args) -> {
                if (method.getName().equals("exit")) { exited = true; return null; }
                return method.invoke(actualApp, args);
            });
            ControlSettingsStore controls = ControlSettingsStore.memory();
            controls.save(ControlSettings.DEFAULT.withBinding(ControlAction.ATTACK, 0, InputBinding.key(Input.Keys.F4)));
            game = new Main(new SaveSlots(global, personal), AudioSettingsStore.memory(), new RecordedAudio(),
                VideoSettingsStore.memory(), VideoBackend.memory(), controls, HudSettingsStore.memory(), ReportExportStore.memory(), exports) {
                @Override public Map<String, String> diagnosticEnvironment() {
                    Map<String, String> result = new LinkedHashMap<>(super.diagnosticEnvironment());
                    result.put("glRenderer", "Long synthetic GPU driver description ".repeat(30));
                    return result;
                }
            };
            try {
                game.create();
                for (int i = 0; i < personal.length; i++) {
                    durable[i] = personal[i].saved;
                    live[i] = game.profileAt(i).profile().toJson();
                }
            } catch (Exception | Error error) {
                game.dispose(); Gdx.input = actualInput; Gdx.app = actualApp; throw error;
            }
        }
        void frame(float delta, Set<Integer> keys, Set<Integer> taps, boolean mouse, boolean click) {
            held.clear(); held.addAll(keys); pressed.clear(); pressed.addAll(taps);
            leftHeld = mouse; leftPressed = click;
            game.getScreen().render(delta);
            pressed.clear(); leftPressed = false;
        }
        void quiet(float delta) { frame(delta, Set.of(), Set.of(), false, false); }
        void tap(int key) { frame(.01f, Set.of(key), Set.of(key), false, false); quiet(0); }
        void point(Rectangle bounds) throws Exception {
            FitViewport viewport = (FitViewport) field(game.getScreen(), "viewport");
            Vector2 pixel = viewport.project(new Vector2(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2));
            mouseX = Math.round(pixel.x); mouseY = Gdx.graphics.getHeight() - Math.round(pixel.y);
        }
        void click(Rectangle bounds) throws Exception { point(bounds); frame(.01f, Set.of(), Set.of(), true, true); quiet(0); }
        DiagnosticsScreen diagnostics() { return (DiagnosticsScreen) game.getScreen(); }
        void unchanged() {
            for (int i = 0; i < personal.length; i++) {
                check(personal[i].writes == 0 && personal[i].saved.equals(durable[i]), "Diagnostic screen/export never writes any of eight personal saves");
                check(game.profileAt(i).profile().toJson().equals(live[i]), "All loaded characters remain identical after diagnostic navigation");
            }
            check(global.reads == 0 && global.writes == 0, "Diagnostics must not initialize shared progress or trigger legacy unlock migration");
            check(game.activeSlot() == 0 && !exited, "Diagnostic navigation preserves selected slot and cannot accidentally exit");
        }
        @Override public void close() { try { game.dispose(); } finally { Gdx.input = actualInput; Gdx.app = actualApp; } }
    }

    public static void verify() throws Exception {
        emptySnapshotAndHeldInput();
        measuredSnapshotAndRetry();
        samplingBoundaries();
        System.out.println("DIAGNOSTICS_SMOKE_OK: empty/measured snapshots, real menu D/click, protected entry/return, remapped attack release, 800x600 pages, local export failure/retry and all-save/shared migration isolation");
    }

    private static void emptySnapshotAndHeldInput() throws Exception {
        try (Fixture fixture = new Fixture()) {
            fixture.frame(.01f, Set.of(Input.Keys.D), Set.of(Input.Keys.D), false, false);
            check(fixture.game.getScreen() instanceof DiagnosticsScreen, "Menu D opens local diagnostics");
            DiagnosticsScreen screen = fixture.diagnostics();
            for (int i = 0; i < 10; i++) fixture.frame(.05f, Set.of(Input.Keys.D, Input.Keys.E, Input.Keys.ENTER, Input.Keys.ESCAPE),
                Set.of(Input.Keys.E, Input.Keys.ESCAPE), true, true);
            check(fixture.game.getScreen() == screen && fixture.exports.calls == 0, "Carried keyboard/click cannot export or close diagnostics");
            fixture.quiet(.3f);
            DiagnosticReport report = (DiagnosticReport) field(screen, "report");
            check(report.snapshot().totalFrames() == 0 && report.snapshot().heaps().isEmpty(), "An empty session shows no invented timing or heap measurements");
            captureNpcDialogue(screen, "m8-diagnostics-empty");
            fixture.tap(Input.Keys.RIGHT); captureNpcDialogue(screen, "m8-diagnostics-environment");
            check((int) field(screen, "page") == 1, "The second diagnostic page shows environment details");
            verifyFit(screen);
            fixture.tap(Input.Keys.E);
            check(fixture.exports.calls == 1 && fixture.exports.saved.snapshot().totalFrames() == 0, "Only an explicit fresh E exports the empty diagnostic report");
            check(!fixture.exports.saved.environment().containsKey("userHome"), "Only allowlisted technical environment is exported");
            fixture.point(screen.boundsBack());
            fixture.frame(.01f, Set.of(), Set.of(), true, true);
            check(fixture.game.getScreen() instanceof MenuScreen && (boolean) field(screen, "disposed"), "Back click returns to a new menu and disposes the old screen");
            Screen menu = fixture.game.getScreen();
            Rectangle diagnosticButton = (Rectangle) field(menu, "diagnostic");
            fixture.point(diagnosticButton);
            for (int i = 0; i < 10; i++) fixture.frame(.05f, Set.of(Input.Keys.ENTER, Input.Keys.ESCAPE, Input.Keys.E, Input.Keys.D),
                Set.of(Input.Keys.ENTER, Input.Keys.ESCAPE, Input.Keys.E, Input.Keys.D), true, true);
            check(fixture.game.getScreen() == menu && !fixture.exited, "Held input through return cannot launch a run, exit or reopen diagnostics");
            fixture.quiet(.3f);
            fixture.click(diagnosticButton);
            check(fixture.game.getScreen() instanceof DiagnosticsScreen, "The diagnostic menu button remains usable after release");
            fixture.unchanged();
        }
    }

    private static void measuredSnapshotAndRetry() throws Exception {
        try (Fixture fixture = new Fixture()) {
            FrameDiagnostics collector = fixture.game.diagnostics().frames();
            long now = 1_000_000_000L;
            for (int i = 0; i < 600; i++) {
                now += i % 50 == 0 ? 60_000_000L : 16_000_000L;
                collector.recordFrame(now, 1_500_000L + i * 1_000L, 24_000_000L + i * 32_000L);
            }
            fixture.frame(.01f, Set.of(Input.Keys.D, Input.Keys.F4), Set.of(Input.Keys.D), false, false);
            DiagnosticsScreen screen = fixture.diagnostics();
            for (int i = 0; i < 10; i++) fixture.frame(.05f, Set.of(Input.Keys.F4, Input.Keys.E), Set.of(Input.Keys.E), false, false);
            check(fixture.exports.calls == 0 && fixture.game.getScreen() == screen, "A remapped physical attack held on entry also blocks export until fully released");
            fixture.quiet(.3f);
            DiagnosticReport report = (DiagnosticReport) field(screen, "report");
            check(report.snapshot().totalFrames() == 600 && report.snapshot().frames().size() == FrameDiagnostics.FRAME_LIMIT
                && report.snapshot().slowFrames() > 0 && !report.snapshot().heaps().isEmpty(), "Measured page uses actual bounded samples, interval spikes and Java heap readings");
            captureNpcDialogue(screen, "m8-diagnostics-measured");
            check(((DiagnosticReport) field(screen, "report")) == report, "Drawing and capture retain the immutable snapshot captured on entry");
            fixture.exports.fail = true;
            fixture.tap(Input.Keys.E);
            check(fixture.exports.calls == 1 && !fixture.game.diagnostics().error().isEmpty(), "Failed manual export remains visible without throwing or changing progress");
            captureNpcDialogue(screen, "m8-diagnostics-export-error");
            fixture.exports.fail = false;
            fixture.click(screen.boundsExport());
            check(fixture.exports.calls == 2 && fixture.game.diagnostics().error().isEmpty(), "A fresh explicit click retries a failed export");
            check(fixture.exports.saved.snapshot().equals(report.snapshot()), "The manual report contains the same collected window displayed on screen");
            for (String identity : fixture.live) {
                String id = CampaignProfile.fromJson(identity).characterId();
                check(!fixture.exports.saved.json().contains(id), "Diagnostic JSON excludes character identities and save contents");
            }
            captureNpcDialogue(screen, "m8-diagnostics-exported"); verifyFit(screen);
            fixture.tap(Input.Keys.ESCAPE);
            check(fixture.game.getScreen() instanceof MenuScreen, "Escape returns from diagnostics to the guarded menu");
            fixture.unchanged();
        }
    }

    private static void samplingBoundaries() throws Exception {
        try (Fixture fixture = new Fixture()) {
            fixture.game.render();
            long before = fixture.game.diagnostics().frames().snapshot().totalFrames();
            check(before == 1, "Production Main.render records a completed menu frame");
            fixture.tap(Input.Keys.D); fixture.quiet(.3f);
            for (int i = 0; i < 5; i++) fixture.game.render();
            check(fixture.game.diagnostics().frames().snapshot().totalFrames() == before, "Reading diagnostics never displaces the measured session with its own render frames");
            fixture.tap(Input.Keys.ESCAPE); fixture.quiet(.3f); fixture.game.render();
            FrameDiagnostics.Snapshot resumed = fixture.game.diagnostics().frames().snapshot();
            check(resumed.totalFrames() == before + 1 && resumed.frames().getLast().intervalMillis() == null,
                "The first frame after diagnostics starts a fresh interval instead of counting inspection time as a stall");

            fixture.game.setScreen(new ScreenAdapter() {
                private boolean applied;
                @Override public void render(float delta) {
                    if (applied) return;
                    applied = true;
                    check(fixture.game.video().preview(VideoSettings.DEFAULT.withVsync(!VideoSettings.DEFAULT.vsync())),
                        "A synchronous memory video preview starts inside the real production render path");
                }
            });
            long beforeVideo = fixture.game.diagnostics().frames().snapshot().totalFrames();
            long revision = fixture.game.video().transitionRevision();
            fixture.game.render();
            check(fixture.game.video().transitionRevision() > revision
                && fixture.game.diagnostics().frames().snapshot().totalFrames() == beforeVideo,
                "A frame containing synchronous video apply is excluded even after the backend busy flag clears");
            fixture.game.render();
            FrameDiagnostics.Snapshot afterPreview = fixture.game.diagnostics().frames().snapshot();
            check(afterPreview.totalFrames() == beforeVideo + 1 && afterPreview.frames().getLast().intervalMillis() == null,
                "The first steady frame after synchronous video apply begins a fresh measured interval");
            revision = fixture.game.video().transitionRevision();
            check(fixture.game.video().cancelPreview() && fixture.game.video().transitionRevision() > revision,
                "Restoring a preview between renders records a video transition revision");
            fixture.game.render();
            FrameDiagnostics.Snapshot afterRestore = fixture.game.diagnostics().frames().snapshot();
            check(afterRestore.totalFrames() == beforeVideo + 2 && afterRestore.frames().getLast().intervalMillis() == null,
                "A synchronous rollback between frames cannot become a false interval spike");
            fixture.game.render();
            check(fixture.game.diagnostics().frames().snapshot().frames().getLast().intervalMillis() != null,
                "Normal frame interval sampling resumes after the video transition boundary");
            fixture.unchanged();
        }
    }

    private static void verifyFit(DiagnosticsScreen screen) throws Exception {
        BitmapFont font = (BitmapFont) field(screen, "font"); font.getData().setScale(.94f);
        var fit = DiagnosticsScreen.class.getDeclaredMethod("fit", String.class, float.class); fit.setAccessible(true);
        for (String input : new String[]{"GPU driver ".repeat(80), "memory/very-long-directory/".repeat(30), "Erro: ".repeat(200)}) {
            String fitted = (String) fit.invoke(screen, input, 850f);
            check(new GlyphLayout(font, fitted).width <= 850, "Long driver names, export paths and failure notices fit inside the scaled 800x600 layout");
        }
    }
}
