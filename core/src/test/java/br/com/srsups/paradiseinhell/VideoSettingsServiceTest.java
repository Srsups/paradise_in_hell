package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VideoSettingsServiceTest {
    private static final VideoSettings HD=new VideoSettings(1280,720,VideoSettings.Mode.WINDOWED,false);
    private static final class Backend implements VideoBackend {
        VideoSettings live=VideoSettings.DEFAULT;
        VideoSettingsService service;
        boolean failApply,failRestore,supports=true;
        final List<String> transitions=new ArrayList<>();
        @Override public VideoSettings current(){return live;}
        @Override public boolean supportsFullscreen(){return supports;}
        @Override public boolean apply(VideoSettings next) {
            assertTrue(service.busy());transitions.add("apply:"+service.transitionRevision());
            if(failApply){failApply=false;throw new IllegalStateException("synthetic native apply failure");}
            live=next;return true;
        }
        @Override public boolean restore(Snapshot snapshot) {
            assertTrue(service.busy());transitions.add("restore:"+service.transitionRevision());
            if(failRestore){failRestore=false;return false;}
            live=snapshot.settings();return true;
        }
    }

    @Test void synchronousTransitionsExposeNewRevisionBeforeBackendCallsAndConfirmationDoesNotChangeIt() {
        Backend backend=new Backend();var service=new VideoSettingsService(VideoSettingsStore.memory(),backend);backend.service=service;
        assertEquals(0,service.transitionRevision());assertTrue(service.initialize());
        assertEquals(0,service.transitionRevision());assertFalse(service.preview(VideoSettings.DEFAULT));
        assertTrue(service.cancelPreview());assertFalse(service.confirm());assertEquals(0,service.transitionRevision());
        assertTrue(service.preview(HD));assertEquals(1,service.transitionRevision());assertFalse(service.busy());
        assertTrue(service.confirm());assertEquals(1,service.transitionRevision());
        assertTrue(service.preview(HD.withMode(VideoSettings.Mode.BORDERLESS)));assertEquals(2,service.transitionRevision());
        assertTrue(service.cancelPreview());assertEquals(3,service.transitionRevision());assertEquals(HD,backend.live);
        assertEquals(List.of("apply:1","apply:2","restore:3"),backend.transitions);
    }

    @Test void failedApplyRestoreAndSafeFallbackEachCountWithoutChangingRecoveryBehavior() {
        Backend backend=new Backend();backend.failApply=true;backend.failRestore=true;
        var service=new VideoSettingsService(VideoSettingsStore.memory(),backend);backend.service=service;
        assertFalse(service.preview(HD));
        assertEquals(List.of("apply:1","restore:2","apply:3"),backend.transitions);
        assertEquals(3,service.transitionRevision());assertEquals(VideoSettings.DEFAULT,backend.live);
        assertEquals(VideoSettings.DEFAULT,service.value());assertFalse(service.previewing());assertFalse(service.pendingSave());
        assertFalse(service.busy());assertFalse(service.error().isBlank());
    }

    @Test void initializationAndTimeoutRollbackAreTransitionsEvenWithoutGameplayClockUpdates()throws IOException {
        Backend backend=new Backend();VideoSettingsStore store=VideoSettingsStore.memory();store.save(HD);long[] now={0};
        var service=new VideoSettingsService(store,backend,()->now[0]);backend.service=service;
        assertTrue(service.initialize());assertEquals(1,service.transitionRevision());
        assertTrue(service.initialize());assertEquals(1,service.transitionRevision());
        assertTrue(service.preview(HD.withMode(VideoSettings.Mode.FULLSCREEN)));assertEquals(2,service.transitionRevision());
        now[0]=15_000_000_000L;service.tick();
        assertEquals(3,service.transitionRevision());assertEquals(HD,backend.live);assertEquals(HD,store.load());
        assertEquals(List.of("apply:1","apply:2","restore:3"),backend.transitions);
    }

    @Test void rejectedPreparationAndReadOnlyInspectionDoNotPretendNativeTransitionOccurred() {
        Backend backend=new Backend();backend.supports=false;
        var service=new VideoSettingsService(VideoSettingsStore.memory(),backend);backend.service=service;
        assertFalse(service.preview(HD.withMode(VideoSettings.Mode.FULLSCREEN)));
        service.current();service.value();service.remainingSeconds();service.tick();service.monitorDescription();
        assertEquals(0,service.transitionRevision());assertTrue(backend.transitions.isEmpty());
        assertFalse(service.previewing());assertEquals(VideoSettings.DEFAULT,backend.live);
    }
}
