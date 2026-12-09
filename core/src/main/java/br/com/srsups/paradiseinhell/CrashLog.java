package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.IdentityHashMap;
import java.util.Objects;

/** Small, local failure reports that also work before graphics and native libraries start. */
public final class CrashLog {
    public static final int MAX_BYTES = 64 * 1024;
    private static final int REMEMBERED_FAILURES = 8;
    private static final int MAX_DEPTH = 8;
    private static final int MAX_THROWABLES = 16;
    private static final int MAX_FRAMES = 48;
    private static final int MAX_SUPPRESSED = 4;
    private static final String TRUNCATED = "\n[log truncated]\n";

    @FunctionalInterface interface Sink { void write(String text) throws IOException; }
    private final Sink sink;
    private final String[] privatePrefixes;
    private final String[] replacementPrefixes;
    private final Throwable[] remembered = new Throwable[REMEMBERED_FAILURES];
    private int nextRemembered;
    private boolean capturing;
    private String latest = "";
    private Thread.UncaughtExceptionHandler installedHandler;

    private CrashLog(Sink sink) {
        this(sink, property("user.home"), environment("LOCALAPPDATA"));
    }

    // Explicit prefixes let tests verify privacy and failed writes without touching user directories.
    CrashLog(Sink sink, String userHome, String localAppData) {
        this.sink = Objects.requireNonNull(sink);
        String home = prefix(userHome), local = prefix(localAppData);
        boolean localFirst = local.length() >= home.length();
        privatePrefixes = localFirst ? new String[]{local, home} : new String[]{home, local};
        replacementPrefixes = localFirst ? new String[]{"<local-app-data>", "<user-home>"}
            : new String[]{"<user-home>", "<local-app-data>"};
    }

    public static CrashLog memory() { return new CrashLog(text -> {}); }

    public static CrashLog file(Path diagnosticBase) {
        Path base = Objects.requireNonNull(diagnosticBase).toAbsolutePath().normalize();
        return new CrashLog(text -> writeFile(base, text));
    }

    /** Returns false for duplicates or a failed report; the original failure is never rethrown here. */
    public synchronized boolean capture(String threadName, Throwable failure) {
        if (failure == null || capturing) return false;
        for (Throwable previous : remembered) if (previous == failure) return false;
        capturing = true;
        try {
            String report = format(threadName, failure);
            sink.write(report);
            latest = report;
            remembered[nextRemembered] = failure;
            nextRemembered = (nextRemembered + 1) % REMEMBERED_FAILURES;
            return true;
        } catch (Throwable logFailure) {
            // This boundary covers only report creation/writing, never the failing application code.
            // Even an Error in an accessor or writer must not replace the original crash.
            return false;
        } finally {
            capturing = false;
        }
    }

    public synchronized String latest() { return latest; }

    /** Keep the previous handler (and the standard stderr trace when none was installed). */
    public synchronized void install() {
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        if (previous == installedHandler && installedHandler != null) return;
        Thread.UncaughtExceptionHandler handler = (thread, failure) -> {
            capture(thread == null ? "unknown" : thread.getName(), failure);
            if (previous == null) {
                failure.printStackTrace(System.err);
            } else {
                boolean delegated = false;
                try {
                    previous.uncaughtException(thread, failure);
                    delegated = true;
                } finally {
                    // Even a broken prior handler must not erase the original exception from stderr.
                    if (!delegated) failure.printStackTrace(System.err);
                }
            }
        };
        Thread.setDefaultUncaughtExceptionHandler(handler);
        installedHandler = handler;
    }

    private String format(String threadName, Throwable failure) {
        Text text = new Text();
        text.append("Paradise in Hell - Java failure\nUTC: ");
        text.value(Instant.now().toString(), 128);
        text.append("\nBalance revision: "); text.value(RunContext.CURRENT_REVISION, 128);
        text.append("\nJava: "); text.value(property("java.version"), 128);
        text.append("\nOS: "); text.value(property("os.name"), 128);
        text.append(" "); text.value(property("os.version"), 128);
        text.append(" "); text.value(property("os.arch"), 64);
        text.append("\nThread: "); text.value(threadName, 256);
        text.append("\n\n");
        describe(text, failure, "", 0, new IdentityHashMap<>());
        return text.finish();
    }

    private void describe(Text text, Throwable failure, String label, int depth,
                          IdentityHashMap<Throwable, Boolean> visited) {
        if (text.full()) return;
        text.append(label);
        if (visited.containsKey(failure)) {
            text.append("[circular reference: "); text.value(failure.getClass().getName(), 512);
            text.append("]\n"); return;
        }
        if (visited.size() >= MAX_THROWABLES) { text.append("[exception count limit]\n"); return; }
        visited.put(failure, Boolean.TRUE);
        text.value(failure.getClass().getName(), 512);
        String message;
        try { message = failure.getMessage(); }
        catch (Exception inaccessible) { message = "[message unavailable]"; }
        if (message != null) { text.append(": "); text.value(message, 4096); }
        text.append("\n");
        StackTraceElement[] stack;
        try { stack = failure.getStackTrace(); }
        catch (Exception inaccessible) { stack = null; }
        if (stack == null) text.append("\t[stack unavailable]\n");
        else {
            for (int index = 0; index < Math.min(stack.length, MAX_FRAMES) && !text.full(); index++) {
                StackTraceElement frame = stack[index];
                text.append("\tat ");
                if (frame == null) text.append("[missing frame]");
                else {
                    text.value(frame.getClassName(), 512); text.append(".");
                    text.value(frame.getMethodName(), 512); text.append("(");
                    if (frame.isNativeMethod()) text.append("Native Method");
                    else if (frame.getFileName() == null) text.append("Unknown Source");
                    else {
                        text.value(frame.getFileName(), 512);
                        if (frame.getLineNumber() >= 0) {
                            text.append(":"); text.append(Integer.toString(frame.getLineNumber()));
                        }
                    }
                    text.append(")");
                }
                text.append("\n");
            }
            if (stack.length > MAX_FRAMES) {
                text.append("\t[frames omitted: "); text.append(Integer.toString(stack.length - MAX_FRAMES));
                text.append("]\n");
            }
        }
        if (depth >= MAX_DEPTH) { text.append("[cause/suppressed depth limit]\n"); return; }
        Throwable[] suppressed = failure.getSuppressed();
        for (int index = 0; index < Math.min(suppressed.length, MAX_SUPPRESSED) && !text.full(); index++)
            describe(text, suppressed[index], "Suppressed: ", depth + 1, visited);
        if (suppressed.length > MAX_SUPPRESSED) text.append("[additional suppressed exceptions omitted]\n");
        Throwable cause;
        try { cause = failure.getCause(); }
        catch (Exception inaccessible) { text.append("[cause unavailable]\n"); return; }
        if (cause != null) describe(text, cause, "Caused by: ", depth + 1, visited);
    }

    private static void writeFile(Path base, String text) throws IOException {
        Files.createDirectories(base);
        Path last = base.resolve("last-crash.log"), previous = base.resolve("previous-crash.log");
        if (Files.exists(last, LinkOption.NOFOLLOW_LINKS)
            && !Files.isRegularFile(last, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("The crash report destination is not a regular file");
        if (Files.exists(previous, LinkOption.NOFOLLOW_LINKS)
            && !Files.isRegularFile(previous, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("The previous crash report destination is not a regular file");
        Path temporary = Files.createTempFile(base, ".crash-", ".tmp");
        try {
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            if (Files.exists(last, LinkOption.NOFOLLOW_LINKS)) replace(last, previous);
            replace(temporary, last);
        } finally {
            // Delete only this operation's known temporary file; never traverse user directories.
            Files.deleteIfExists(temporary);
        }
    }

    private static void replace(Path source, Path destination) throws IOException {
        try { Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String property(String name) {
        try { return System.getProperty(name, "unknown"); }
        catch (SecurityException unavailable) { return "unknown"; }
    }

    private static String environment(String name) {
        try { return System.getenv(name); }
        catch (SecurityException unavailable) { return null; }
    }

    private static String prefix(String value) {
        if (value == null || value.isBlank() || value.equals("unknown")) return "";
        int end = value.length();
        while (end > 1 && separator(value.charAt(end - 1))) end--;
        return value.substring(0, end);
    }

    private static boolean separator(char value) { return value == '/' || value == '\\'; }

    private static boolean matches(String value, int offset, String prefix) {
        if (prefix.isEmpty() || prefix.length() > value.length() - offset) return false;
        for (int index = 0; index < prefix.length(); index++) {
            char actual = value.charAt(offset + index), expected = prefix.charAt(index);
            if (actual != expected && !(separator(actual) && separator(expected))
                && Character.toLowerCase(actual) != Character.toLowerCase(expected)) return false;
        }
        return true;
    }

    /** Counts UTF-8 while appending, without building an unbounded intermediate stack trace. */
    private final class Text {
        private final StringBuilder content = new StringBuilder(4096);
        private int bytes;
        private boolean truncated;
        private static final int LIMIT = MAX_BYTES - TRUNCATED.length(); // The suffix is ASCII.

        boolean full() { return truncated; }

        void append(String value) {
            if (value == null || truncated) return;
            for (int offset = 0; offset < value.length() && !truncated;) {
                int point = value.codePointAt(offset);
                appendPoint(point); offset += Character.charCount(point);
            }
        }

        private void appendPoint(int point) {
            // Malformed surrogate text still produces a valid, round-trippable UTF-8 report.
            if (point >= Character.MIN_SURROGATE && point <= Character.MAX_SURROGATE) point = 0xfffd;
            int size = point <= 0x7f ? 1 : point <= 0x7ff ? 2 : point <= 0xffff ? 3 : 4;
            if (bytes + size > LIMIT) { truncated = true; return; }
            content.appendCodePoint(point); bytes += size;
        }

        void value(String value, int maxChars) {
            if (value == null) { append("unknown"); return; }
            int end = Math.min(value.length(), maxChars);
            if (end < value.length() && end > 0 && Character.isHighSurrogate(value.charAt(end - 1))) end--;
            for (int offset = 0; offset < end && !truncated;) {
                boolean replaced = false;
                for (int index = 0; index < privatePrefixes.length; index++) {
                    if (matches(value, offset, privatePrefixes[index])) {
                        append(replacementPrefixes[index]); offset += privatePrefixes[index].length();
                        replaced = true; break;
                    }
                }
                if (!replaced) {
                    int point = value.codePointAt(offset);
                    appendPoint(point); offset += Character.charCount(point);
                }
            }
            if (end < value.length()) append("[value truncated]");
        }

        String finish() { return content.toString() + (truncated ? TRUNCATED : ""); }
    }
}
