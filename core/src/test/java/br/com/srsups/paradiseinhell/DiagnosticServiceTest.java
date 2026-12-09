package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DiagnosticServiceTest {
    @Test void reportIsAnExplicitReadOnlySnapshotAndDefaultStoreDoesNotTouchDisk() {
        FrameDiagnostics frames=DiagnosticReportTest.observations();
        DiagnosticService service=new DiagnosticService(frames,DiagnosticStore.memory());
        assertSame(frames,service.frames());assertEquals("",service.directory());assertEquals("",service.error());
        var report=service.report(Map.of("appVersion","fixture"));
        frames.recordFrame(0,1,1);assertEquals(3,report.snapshot().totalFrames());
        assertEquals("",service.directory());assertTrue(service.export(Map.of()));
        assertTrue(service.directory().startsWith("memória/diagnostics/session-"));assertEquals("",service.error());
    }

    @Test void failedExportPreservesSamplesAndCanBeRetriedWithAFreshIdentifier() {
        FrameDiagnostics frames=DiagnosticReportTest.observations();var before=frames.snapshot();
        List<DiagnosticReport> reports=new ArrayList<>();
        DiagnosticService service=new DiagnosticService(frames,report->{reports.add(report);if(reports.size()==1)throw new IOException("disk full");return "diagnostics/ok";});
        assertFalse(service.export(Map.of()));assertEquals("",service.directory());assertFalse(service.error().isBlank());
        assertEquals(before,frames.snapshot());assertTrue(service.export(Map.of()));assertEquals("diagnostics/ok",service.directory());
        assertEquals("",service.error());assertNotEquals(reports.get(0).id(),reports.get(1).id());assertEquals(before,frames.snapshot());
    }

    @Test void deniedWriteOrUnconfirmedDirectoryIsFailureWithoutPretendingExportSucceeded() {
        FrameDiagnostics frames=new FrameDiagnostics();
        for(DiagnosticStore store:List.<DiagnosticStore>of(report->{throw new SecurityException("denied");},report->null,report->"   ")) {
            DiagnosticService service=new DiagnosticService(frames,store);
            assertFalse(service.export(Map.of()));assertEquals("",service.directory());assertFalse(service.error().isBlank());
        }
    }

    @Test void failureKeepsLastConfirmedDirectoryAndDoesNotLeakExceptionDetails() {
        int[] attempts={0};DiagnosticService service=new DiagnosticService(new FrameDiagnostics(),report->{
            if(attempts[0]++==0)return "confirmed";throw new IOException("C:/Users/private-user/secret-save");});
        assertTrue(service.export(Map.of()));assertFalse(service.export(Map.of()));
        assertEquals("confirmed",service.directory());assertFalse(service.error().contains("private-user"));
        assertFalse(service.error().contains("secret-save"));
    }

    @Test void constructorsAndReportRejectMissingDependencies() {
        assertThrows(NullPointerException.class,()->new DiagnosticService(null,DiagnosticStore.memory()));
        assertThrows(NullPointerException.class,()->new DiagnosticService(new FrameDiagnostics(),null));
        var service=new DiagnosticService(new FrameDiagnostics(),DiagnosticStore.memory());
        assertThrows(NullPointerException.class,()->service.report(null));
    }
}
