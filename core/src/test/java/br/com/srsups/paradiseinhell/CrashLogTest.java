package br.com.srsups.paradiseinhell;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CrashLogTest {
    @TempDir Path directory;

    @Test void memoryReportWorksWithoutGraphicsAndIncludesOnlyUsefulRuntimeMetadata() {
        CrashLog log = CrashLog.memory();
        IllegalStateException failure = new IllegalStateException("Cannot start native window");
        failure.setStackTrace(new StackTraceElement[]{new StackTraceElement("game.Launcher", "main", "Launcher.java", 42)});
        assertEquals("", log.latest());
        assertTrue(log.capture("render-thread", failure));
        String text = log.latest();
        assertTrue(text.startsWith("Paradise in Hell - Java failure\nUTC: "));
        assertTrue(text.contains("Balance revision: " + RunContext.CURRENT_REVISION));
        assertTrue(text.contains("Java: ")); assertTrue(text.contains("OS: "));
        assertTrue(text.contains("Thread: render-thread\n"));
        assertTrue(text.contains("java.lang.IllegalStateException: Cannot start native window"));
        assertTrue(text.contains("game.Launcher.main(Launcher.java:42)"));
        assertFalse(text.contains("LOCALAPPDATA=")); assertFalse(text.contains("profile.json"));
    }

    @Test void capturesOriginalErrorsAndNullCannotReplaceTheLastReport() {
        CrashLog log = CrashLog.memory();
        assertTrue(log.capture("native", new UnsatisfiedLinkError("missing native library")));
        String text = log.latest();
        assertTrue(text.contains("java.lang.UnsatisfiedLinkError: missing native library"));
        assertFalse(log.capture("native", null)); assertEquals(text, log.latest());
    }

    @Test void duplicateDetectionUsesIdentityRatherThanTypeOrMessage() {
        AtomicInteger writes = new AtomicInteger();
        CrashLog log = new CrashLog(text -> writes.incrementAndGet(), null, null);
        Throwable first = new RuntimeException("same message");
        assertTrue(log.capture("first", first)); String text = log.latest();
        assertFalse(log.capture("second", first)); assertEquals(text, log.latest());
        assertTrue(log.capture("second", new RuntimeException("same message")));
        assertEquals(2, writes.get());
    }

    @Test void onlyTheLastEightSuccessfullyCapturedIdentitiesAreRetained() {
        CrashLog log = CrashLog.memory(); Throwable[] failures = new Throwable[9];
        for (int index = 0; index < failures.length; index++) {
            failures[index] = new RuntimeException("failure " + index);
            assertTrue(log.capture("main", failures[index]));
        }
        for (int index = 1; index < failures.length; index++) assertFalse(log.capture("main", failures[index]));
        assertTrue(log.capture("main", failures[0]));
        assertFalse(log.capture("main", failures[0]));
    }

    @Test void failedWritesDoNotHideTheOriginalFailureOrConsumeItsRetry() {
        AtomicInteger attempts = new AtomicInteger();
        CrashLog log = new CrashLog(text -> {
            if (attempts.getAndIncrement() == 0) throw new IOException("disk full");
        }, null, null);
        RuntimeException original = new RuntimeException("original gameplay failure");
        RuntimeException caught = assertThrows(RuntimeException.class, () -> {
            try { throw original; }
            catch (RuntimeException failure) { assertFalse(log.capture("main", failure)); throw failure; }
        });
        assertSame(original, caught); assertEquals("", log.latest());
        assertTrue(log.capture("main", original)); assertEquals(2, attempts.get());
        assertFalse(log.capture("main", original));
    }

    @Test void evenAnErrorInsideTheWriterCannotReplaceTheOriginalApplicationError() {
        CrashLog log = new CrashLog(text -> { throw new AssertionError("logger failure"); }, null, null);
        LinkageError original = new LinkageError("original native failure");
        LinkageError caught = assertThrows(LinkageError.class, () -> {
            try { throw original; }
            catch (LinkageError failure) { assertFalse(log.capture("main", failure)); throw failure; }
        });
        assertSame(original, caught); assertEquals("", log.latest());
    }

    @Test void anErrorInACustomThrowableAccessorIsContainedInsideTheLogger() {
        Throwable unusual = new RuntimeException() {
            @Override public String getMessage() { throw new AssertionError("broken accessor"); }
        };
        CrashLog log = CrashLog.memory();
        assertFalse(log.capture("main", unusual)); assertEquals("", log.latest());
        assertTrue(log.capture("main", new RuntimeException("subsequent report")));
    }

    @Test void aReentrantLoggerCallbackCannotRecurseOrReplaceTheOriginalReport() {
        AtomicReference<CrashLog> reference = new AtomicReference<>();
        CrashLog log = new CrashLog(text -> {
            assertFalse(reference.get().capture("recursive", new RuntimeException("callback failure")));
        }, null, null);
        reference.set(log);
        assertTrue(log.capture("main", new RuntimeException("original")));
        assertTrue(log.latest().contains("original")); assertFalse(log.latest().contains("callback failure"));
    }

    @Test void homeAndLocalAppDataPrefixesAreRedactedInEveryFreeTextField() {
        CrashLog log = new CrashLog(text -> {}, "C:\\Users\\Alice", "C:\\Users\\Alice\\AppData\\Local");
        Throwable failure = new RuntimeException("read C:\\Users\\Alice\\save and c:/users/alice/appdata/local/ParadiseInHell/cache");
        failure.setStackTrace(new StackTraceElement[]{new StackTraceElement("game.Code", "run",
            "C:\\Users\\Alice\\source\\Code.java", 7)});
        failure.initCause(new IOException("C:\\Users\\Alice\\AppData\\Local\\data"));
        failure.addSuppressed(new IOException("C:/Users/Alice/work"));
        assertTrue(log.capture("C:\\Users\\Alice\\thread", failure));
        String text = log.latest();
        assertFalse(text.toLowerCase().contains("alice"));
        assertTrue(text.contains("<user-home>\\save"));
        assertTrue(text.contains("<local-app-data>/ParadiseInHell/cache"));
        assertTrue(text.contains("<local-app-data>\\data"));
        assertTrue(text.contains("<user-home>/work"));
        assertTrue(text.contains("<user-home>\\source\\Code.java:7"));
        assertTrue(text.contains("Thread: <user-home>\\thread"));
    }

    @Test void normalFactoryAlsoRedactsTheActualHomeWithoutWritingThere() {
        String home = System.getProperty("user.home");
        CrashLog log = CrashLog.memory();
        assertTrue(log.capture("main", new IOException("open " + home + "/private/save")));
        assertTrue(log.latest().contains("<user-home>/private/save"));
        assertFalse(log.latest().contains(home));
    }

    @Test void cyclicCausesAndUnusualThrowableAccessorsCannotOverflowTheFormatter() {
        RuntimeException first = new RuntimeException("first"), second = new RuntimeException("second");
        first.initCause(second); second.initCause(first);
        first.addSuppressed(second);
        CrashLog log = CrashLog.memory();
        assertTrue(log.capture("main", first));
        assertTrue(log.latest().contains("[circular reference:"));
        Throwable unusual = new RuntimeException() {
            @Override public String getMessage() { throw new IllegalStateException("broken accessor"); }
            @Override public Throwable getCause() { return this; }
            @Override public StackTraceElement[] getStackTrace() { return new StackTraceElement[]{null}; }
        };
        assertTrue(log.capture("main", unusual));
        assertTrue(log.latest().contains("[message unavailable]"));
        assertTrue(log.latest().contains("[missing frame]"));
        assertTrue(log.latest().contains("[circular reference:"));
    }

    @Test void unreadableStackAndCauseStillProduceAnIdentifiableFailureReport() {
        Throwable unusual = new RuntimeException("intact original message") {
            @Override public Throwable getCause() { throw new IllegalArgumentException("broken cause"); }
            @Override public StackTraceElement[] getStackTrace() { throw new IllegalStateException("broken stack"); }
        };
        CrashLog log = CrashLog.memory(); assertTrue(log.capture("main", unusual));
        assertTrue(log.latest().contains("intact original message"));
        assertTrue(log.latest().contains("[stack unavailable]"));
        assertTrue(log.latest().contains("[cause unavailable]"));
    }

    @Test void depthFramesAndSuppressedBreadthHaveIndependentBounds() {
        CrashLog log = CrashLog.memory();
        Throwable root = new RuntimeException("root"), current = root;
        for (int index = 0; index < 40; index++) {
            Throwable next = new RuntimeException("cause " + index); current.initCause(next); current = next;
        }
        for (int index = 0; index < 30; index++) root.addSuppressed(new IOException("suppressed " + index));
        StackTraceElement[] frames = new StackTraceElement[100];
        java.util.Arrays.fill(frames, new StackTraceElement("game.Code", "update", "Code.java", 12));
        root.setStackTrace(frames);
        assertTrue(log.capture("main", root));
        String text = log.latest();
        assertTrue(text.contains("[frames omitted: 52]"));
        assertTrue(text.contains("[additional suppressed exceptions omitted]"));
        assertTrue(text.contains("[cause/suppressed depth limit]"));
        assertFalse(text.contains("cause 39")); assertFalse(text.contains("suppressed 29"));
    }

    @Test void throwableGraphNodeCountIsAlsoBounded() {
        RuntimeException root = new RuntimeException("root");
        // Isolate the graph limit: repeated JUnit stacks can hit the byte cap before 16 nodes.
        root.setStackTrace(new StackTraceElement[0]);
        for (int index = 0; index < 4; index++) {
            RuntimeException branch = new RuntimeException("branch " + index);
            branch.setStackTrace(new StackTraceElement[0]);
            for (int child = 0; child < 4; child++) {
                RuntimeException leaf = new RuntimeException("leaf " + index + ":" + child);
                leaf.setStackTrace(new StackTraceElement[0]); branch.addSuppressed(leaf);
            }
            root.addSuppressed(branch);
        }
        CrashLog log = CrashLog.memory(); assertTrue(log.capture("main", root));
        assertTrue(log.latest().contains("[exception count limit]"));
        assertFalse(log.latest().contains("[log truncated]"));
        assertEquals(16, log.latest().lines().filter(line -> line.contains("java.lang.RuntimeException:")).count());
    }

    @Test void hugeUnicodeMessagesAndFramesFitWithinSixtyFourKiBUtf8IncludingTheMarker() throws Exception {
        CrashLog log = CrashLog.file(directory);
        RuntimeException failure = new RuntimeException("\uD83D\uDCA5".repeat(100_000));
        StackTraceElement[] frames = new StackTraceElement[1000];
        java.util.Arrays.fill(frames, new StackTraceElement("\uD83D\uDCA5".repeat(1000), "\u754c".repeat(1000), "\u00e1".repeat(1000), 9));
        failure.setStackTrace(frames);
        assertTrue(log.capture("main", failure));
        byte[] bytes = log.latest().getBytes(StandardCharsets.UTF_8);
        assertTrue(bytes.length <= CrashLog.MAX_BYTES);
        assertTrue(log.latest().endsWith("\n[log truncated]\n"));
        assertTrue(log.latest().contains("[value truncated]"));
        assertEquals(log.latest(), new String(bytes, StandardCharsets.UTF_8));
        assertTrue(Files.size(directory.resolve("last-crash.log")) <= CrashLog.MAX_BYTES);
        assertEquals(log.latest(), Files.readString(directory.resolve("last-crash.log")));
    }

    @Test void malformedSurrogatesCannotMakeMemoryAndUtf8FileReportsDisagree() throws Exception {
        CrashLog log = CrashLog.file(directory);
        assertTrue(log.capture("main", new RuntimeException("bad \uD800 text \uDC00")));
        assertTrue(log.latest().contains("bad \uFFFD text \uFFFD"));
        assertEquals(log.latest(), Files.readString(directory.resolve("last-crash.log")));
    }

    @Test void onlyTwoReportsRotateUnderTheNormalizedDirectoryAndOtherFilesStayIntact() throws Exception {
        Path base = directory.resolve("unused/../diagnostics");
        Path normalized = base.toAbsolutePath().normalize(); Files.createDirectories(normalized);
        Path unrelated = normalized.resolve("read-me.txt"); Files.writeString(unrelated, "keep me");
        CrashLog log = CrashLog.file(base);
        Throwable first = new RuntimeException("first report");
        assertTrue(log.capture("main", first)); String firstText = log.latest();
        assertEquals(firstText, Files.readString(normalized.resolve("last-crash.log")));
        assertFalse(Files.exists(normalized.resolve("previous-crash.log")));
        assertTrue(log.capture("main", new RuntimeException("second report"))); String secondText = log.latest();
        assertEquals(firstText, Files.readString(normalized.resolve("previous-crash.log")));
        assertTrue(log.capture("main", new RuntimeException("third report")));
        assertEquals(secondText, Files.readString(normalized.resolve("previous-crash.log")));
        assertEquals(log.latest(), Files.readString(normalized.resolve("last-crash.log")));
        assertEquals("keep me", Files.readString(unrelated)); assertFalse(Files.exists(directory.resolve("unused")));
        try (var files = Files.list(normalized)) { assertEquals(3, files.count()); }
    }

    @Test void duplicateCaptureCannotRotateTheFileAgain() throws Exception {
        CrashLog log = CrashLog.file(directory); Throwable failure = new RuntimeException("first");
        assertTrue(log.capture("catch", failure)); String text = log.latest();
        assertFalse(log.capture("default handler", failure));
        assertFalse(Files.exists(directory.resolve("previous-crash.log")));
        assertEquals(text, Files.readString(directory.resolve("last-crash.log")));
    }

    @Test void anInvalidBaseIsToleratedAndTheSameFailureCanBeRetriedAfterRepair() throws Exception {
        Path base = directory.resolve("blocked"); Files.writeString(base, "unrelated data");
        CrashLog log = CrashLog.file(base); Throwable failure = new RuntimeException("original");
        assertFalse(log.capture("main", failure)); assertEquals("", log.latest());
        assertEquals("unrelated data", Files.readString(base));
        Files.delete(base); Files.createDirectory(base);
        assertTrue(log.capture("main", failure));
        assertTrue(Files.readString(base.resolve("last-crash.log")).contains("original"));
    }

    @Test void aDirectoryAtAReportDestinationIsNeverMovedDeletedOrTraversed() throws Exception {
        Path report = directory.resolve("last-crash.log"); Files.createDirectory(report);
        Path nested = report.resolve("user-data.txt"); Files.writeString(nested, "keep this directory");
        CrashLog log = CrashLog.file(directory);
        assertFalse(log.capture("main", new RuntimeException("original")));
        assertEquals("keep this directory", Files.readString(nested));
        assertFalse(Files.exists(directory.resolve("previous-crash.log")));
        try (var files = Files.list(directory)) { assertEquals(1, files.count()); }
    }

    @Test void installedHandlerIsIdempotentAndDelegatesEvenAnAlreadyCapturedFailure() {
        Thread.UncaughtExceptionHandler original = Thread.getDefaultUncaughtExceptionHandler();
        AtomicReference<Throwable> delegated = new AtomicReference<>(); AtomicInteger calls = new AtomicInteger();
        try {
            Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> { delegated.set(failure); calls.incrementAndGet(); });
            CrashLog log = CrashLog.memory(); log.install();
            Thread.UncaughtExceptionHandler installed = Thread.getDefaultUncaughtExceptionHandler();
            log.install(); assertSame(installed, Thread.getDefaultUncaughtExceptionHandler());
            Throwable failure = new RuntimeException("original");
            assertTrue(log.capture("catch", failure)); String text = log.latest();
            installed.uncaughtException(Thread.currentThread(), failure);
            assertSame(failure, delegated.get()); assertEquals(1, calls.get()); assertEquals(text, log.latest());
        } finally { Thread.setDefaultUncaughtExceptionHandler(original); }
    }

    @Test void absentPreviousHandlerStillPrintsTheOriginalStackTraceWhenWritingFails() throws Exception {
        Thread.UncaughtExceptionHandler original = Thread.getDefaultUncaughtExceptionHandler();
        PrintStream originalErr = System.err; ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream err = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setErr(err); Thread.setDefaultUncaughtExceptionHandler(null);
            CrashLog log = new CrashLog(text -> { throw new IOException("logger disk failure"); }, null, null);
            log.install();
            Thread.getDefaultUncaughtExceptionHandler().uncaughtException(Thread.currentThread(), new RuntimeException("original crash"));
            assertTrue(output.toString(StandardCharsets.UTF_8).contains("java.lang.RuntimeException: original crash"));
            assertFalse(output.toString(StandardCharsets.UTF_8).contains("logger disk failure"));
            assertEquals("", log.latest());
        } finally { System.setErr(originalErr); Thread.setDefaultUncaughtExceptionHandler(original); }
    }
}
