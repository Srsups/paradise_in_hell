package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Objects;

/** Stage a complete, uniquely named diagnostic bundle before publishing it. */
public final class FileDiagnosticStore implements DiagnosticStore {
    @FunctionalInterface interface Writer {void write(Path file,String content)throws IOException;}
    private static final List<String> FILES=List.of(DiagnosticReport.JSON_FILE,DiagnosticReport.FRAMES_FILE,
        DiagnosticReport.HEAPS_FILE,DiagnosticReport.README_FILE);
    private final Path base;
    private final Writer writer;
    public FileDiagnosticStore(Path base){this(base,FileDiagnosticStore::write);}
    FileDiagnosticStore(Path base,Writer writer) {
        this.base=Objects.requireNonNull(base).toAbsolutePath().normalize();this.writer=Objects.requireNonNull(writer);
    }
    @Override public String save(DiagnosticReport report)throws IOException {
        Objects.requireNonNull(report);Files.createDirectories(base);
        Path destination=base.resolve("session-"+report.id());
        if(Files.exists(destination))throw new IOException("Diagnostic directory already exists");
        Path temporary=Files.createTempDirectory(base,".session-");
        try {
            writer.write(temporary.resolve(DiagnosticReport.JSON_FILE),report.json());
            writer.write(temporary.resolve(DiagnosticReport.FRAMES_FILE),report.framesCsv());
            writer.write(temporary.resolve(DiagnosticReport.HEAPS_FILE),report.heapsCsv());
            writer.write(temporary.resolve(DiagnosticReport.README_FILE),report.readme());
            try{Files.move(temporary,destination,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException unsupported){Files.move(temporary,destination);}
            return destination.toString();
        } catch(IOException|RuntimeException failure) {
            // Never recurse: remove only names this operation owns, preserving unexpected content.
            for(String name:FILES)try{Files.deleteIfExists(temporary.resolve(name));}catch(IOException|SecurityException cleanup){failure.addSuppressed(cleanup);}
            try{Files.deleteIfExists(temporary);}catch(IOException|SecurityException cleanup){failure.addSuppressed(cleanup);}
            throw failure;
        }
    }
    private static void write(Path file,String content)throws IOException {
        Files.writeString(file,content,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
    }
}
