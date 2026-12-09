package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FileDiagnosticStoreTest {
    @TempDir Path directory;
    private static DiagnosticReport report(){return DiagnosticReport.create(DiagnosticReportTest.observations().snapshot(),Map.of("appVersion","fixture"));}
    private static void write(Path path,String text)throws IOException {
        Files.writeString(path,text,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
    }

    @Test void commitsExactlyFourUtf8FilesInAUniqueCompleteDirectory()throws IOException {
        Path base=directory.resolve("diagnostics");var report=report();
        Path saved=Path.of(new FileDiagnosticStore(base).save(report));
        assertEquals(base.resolve("session-"+report.id()),saved);
        try(var files=Files.list(saved)){assertEquals(List.of("README.txt","frames.csv","heaps.csv","session.json"),files.map(path->path.getFileName().toString()).sorted().toList());}
        assertEquals(report.json(),Files.readString(saved.resolve(DiagnosticReport.JSON_FILE),StandardCharsets.UTF_8));
        assertEquals(report.framesCsv(),Files.readString(saved.resolve(DiagnosticReport.FRAMES_FILE),StandardCharsets.UTF_8));
        assertEquals(report.heapsCsv(),Files.readString(saved.resolve(DiagnosticReport.HEAPS_FILE),StandardCharsets.UTF_8));
        assertEquals(report.readme(),Files.readString(saved.resolve(DiagnosticReport.README_FILE),StandardCharsets.UTF_8));
        assertTrue(Files.readString(saved.resolve(DiagnosticReport.README_FILE)).contains("DIAGNÓSTICO LOCAL"));
        try(var files=Files.list(base)){assertEquals(1,files.count());}
    }

    @Test void duplicateExportNeverOverwritesExistingContent()throws IOException {
        var store=new FileDiagnosticStore(directory);var report=report();Path saved=Path.of(store.save(report));
        Files.writeString(saved.resolve(DiagnosticReport.JSON_FILE),"user-edited content");
        assertThrows(IOException.class,()->store.save(report));
        assertEquals("user-edited content",Files.readString(saved.resolve(DiagnosticReport.JSON_FILE)));
        try(var files=Files.list(directory)){assertEquals(1,files.count());}
    }

    @Test void failureOnAnyFileLeavesNoPublishedPartialBundleAndRetryWorks()throws IOException {
        for(int failedFile=1;failedFile<=4;failedFile++) {
            Path base=directory.resolve("attempt-"+failedFile);var report=report();int at=failedFile;int[] writes={0};
            var store=new FileDiagnosticStore(base,(path,text)->{write(path,text);if(++writes[0]==at)throw new IOException("fixture write failure");});
            IOException failure=assertThrows(IOException.class,()->store.save(report));
            assertEquals("fixture write failure",failure.getMessage());assertFalse(Files.exists(base.resolve("session-"+report.id())));
            try(var files=Files.list(base)){assertEquals(0,files.count());}
            Path saved=Path.of(new FileDiagnosticStore(base).save(report));assertTrue(Files.isDirectory(saved));
        }
    }

    @Test void stagingDoesNotPublishDestinationUntilAllFilesWereWritten()throws IOException {
        var report=report();Path destination=directory.resolve("session-"+report.id());int[] writes={0};
        var store=new FileDiagnosticStore(directory,(path,text)->{assertFalse(Files.exists(destination));write(path,text);writes[0]++;});
        assertEquals(destination.toString(),store.save(report));assertEquals(4,writes[0]);assertTrue(Files.isDirectory(destination));
    }

    @Test void failedCleanupPreservesUnexpectedFilesAndOriginalFailure()throws IOException {
        Path[] unexpected={null};var report=report();
        var store=new FileDiagnosticStore(directory,(path,text)->{
            write(path,text);unexpected[0]=path.resolveSibling("user-note.txt");Files.writeString(unexpected[0],"keep me");
            throw new IOException("original writer failure");
        });
        IOException failure=assertThrows(IOException.class,()->store.save(report));
        assertEquals("original writer failure",failure.getMessage());assertTrue(failure.getSuppressed().length>=1);
        assertEquals("keep me",Files.readString(unexpected[0]));
        assertFalse(Files.exists(unexpected[0].resolveSibling(DiagnosticReport.JSON_FILE)));
        assertFalse(Files.exists(directory.resolve("session-"+report.id())));
    }

    @Test void runtimeWriteFailureAlsoRemovesOnlyStagedKnownFiles()throws IOException {
        var store=new FileDiagnosticStore(directory,(path,text)->{write(path,text);throw new SecurityException("denied");});
        assertThrows(SecurityException.class,()->store.save(report()));
        try(var files=Files.list(directory)){assertEquals(0,files.count());}
    }

    @Test void ordinaryFileCannotBeUsedAsDirectoryAndNullDependenciesAreRejected()throws IOException {
        Path file=directory.resolve("file");Files.writeString(file,"preserve");
        assertThrows(IOException.class,()->new FileDiagnosticStore(file).save(report()));assertEquals("preserve",Files.readString(file));
        assertThrows(NullPointerException.class,()->new FileDiagnosticStore(null));
        assertThrows(NullPointerException.class,()->new FileDiagnosticStore(directory,null));
        assertThrows(NullPointerException.class,()->new FileDiagnosticStore(directory).save(null));
    }
}
