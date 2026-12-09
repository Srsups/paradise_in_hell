package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrameDiagnosticsTest {
    @Test void emptySnapshotHasNoInventedTimingOrHeapMeasurements() {
        var snapshot=new FrameDiagnostics().snapshot();
        assertEquals(0,snapshot.totalFrames());assertEquals(0,snapshot.slowFrames());
        assertTrue(snapshot.frames().isEmpty());assertTrue(snapshot.heaps().isEmpty());
        assertEquals(new FrameDiagnostics.Timing(0,0,0,0),snapshot.intervals());
        assertEquals(snapshot.intervals(),snapshot.renders());
    }

    @Test void intervalsIncludeWaitingAndAreDistinctFromRenderCpuDurations() {
        FrameDiagnostics frames=new FrameDiagnostics();
        frames.recordFrame(-1_000_000_000L,2_000_000,128);
        frames.recordFrame(-984_000_000L,4_000_000,256);
        frames.recordFrame(-924_000_000L,6_000_000,512);
        var snapshot=frames.snapshot();
        assertEquals(3,snapshot.totalFrames());assertEquals(1,snapshot.slowFrames());
        assertNull(snapshot.frames().getFirst().intervalMillis());
        assertEquals(16,snapshot.frames().get(1).intervalMillis());
        assertEquals(60,snapshot.frames().getLast().intervalMillis());
        assertEquals(.076,snapshot.frames().getLast().elapsedSeconds(),1e-12);
        assertEquals(new FrameDiagnostics.Timing(2,38,60,60),snapshot.intervals());
        assertEquals(new FrameDiagnostics.Timing(3,4,6,6),snapshot.renders());
        assertEquals(128,snapshot.heaps().getFirst().usedBytes());
    }

    @Test void slowThresholdIncludesExactlyFiftyMilliseconds() {
        FrameDiagnostics frames=new FrameDiagnostics();frames.recordFrame(0,0,0);
        frames.recordFrame(49_999_999,0,0);frames.recordFrame(99_999_999,0,0);
        assertEquals(1,frames.snapshot().slowFrames());
    }

    @Test void resetDiscardsOnlyNextIntervalWhilePreservingSessionCountersAndHistory() {
        FrameDiagnostics frames=new FrameDiagnostics();frames.recordFrame(100,1_000_000,1);
        frames.recordFrame(50_000_100,2_000_000,2);frames.resetInterval();frames.resetInterval();
        frames.recordFrame(60_000_000_100L,3_000_000,3);
        frames.recordFrame(60_010_000_100L,4_000_000,4);
        var snapshot=frames.snapshot();
        assertEquals(4,snapshot.totalFrames());assertEquals(1,snapshot.slowFrames());
        assertNull(snapshot.frames().get(2).intervalMillis());assertEquals(10,snapshot.frames().getLast().intervalMillis());
        assertEquals(60,snapshot.frames().get(2).elapsedSeconds());assertEquals(2,snapshot.intervals().samples());
        assertEquals(2,snapshot.heaps().size());
    }

    @Test void signedMonotonicClockWrapIsValidAndDoesNotUseAnEpochSentinel() {
        FrameDiagnostics frames=new FrameDiagnostics();
        frames.recordFrame(Long.MAX_VALUE-4_999_999L,100,1);
        frames.recordFrame(Long.MIN_VALUE+5_000_000L,200,2);
        assertEquals(10,frames.snapshot().frames().getLast().intervalMillis());
        assertEquals(.01,frames.snapshot().frames().getLast().elapsedSeconds(),1e-12);
    }

    @Test void backwardsAndNegativeInputsDoNotPartiallyRecordAFrame() {
        FrameDiagnostics frames=new FrameDiagnostics();frames.recordFrame(100,1,1);
        assertThrows(IllegalArgumentException.class,()->frames.recordFrame(99,1,1));
        assertThrows(IllegalArgumentException.class,()->frames.recordFrame(101,-1,1));
        assertThrows(IllegalArgumentException.class,()->frames.recordFrame(101,1,-1));
        frames.resetInterval();assertThrows(IllegalArgumentException.class,()->frames.recordFrame(99,1,1));
        assertEquals(1,frames.snapshot().totalFrames());
        frames.recordFrame(101,1,1);assertEquals(2,frames.snapshot().totalFrames());
        assertNull(frames.snapshot().frames().getLast().intervalMillis());
    }

    @Test void framesAreBoundedChronologicalAndSessionSlowCountSurvivesEviction() {
        FrameDiagnostics frames=new FrameDiagnostics();
        for(int i=0;i<20_000;i++)frames.recordFrame(i*50_000_000L,(i%7)*1_000_000L,i);
        var snapshot=frames.snapshot();
        assertEquals(20_000,snapshot.totalFrames());assertEquals(19_999,snapshot.slowFrames());
        assertEquals(FrameDiagnostics.FRAME_LIMIT,snapshot.frames().size());
        assertEquals(20_000-FrameDiagnostics.FRAME_LIMIT+1,snapshot.frames().getFirst().sequence());
        assertEquals(20_000,snapshot.frames().getLast().sequence());
        assertEquals(FrameDiagnostics.FRAME_LIMIT,snapshot.intervals().samples());
        assertEquals(50,snapshot.intervals().medianMillis());assertEquals(50,snapshot.intervals().maxMillis());
    }

    @Test void heapIsPeriodicBoundedAndDoesNotPretendToObservePausedTime() {
        FrameDiagnostics frames=new FrameDiagnostics();frames.recordFrame(0,1,10);
        frames.recordFrame(FrameDiagnostics.HEAP_PERIOD_NANOS-1,1,11);
        assertEquals(1,frames.snapshot().heaps().size());
        for(int i=1;i<=100;i++)frames.recordFrame(i*FrameDiagnostics.HEAP_PERIOD_NANOS,1,100+i);
        var snapshot=frames.snapshot();
        assertEquals(FrameDiagnostics.HEAP_LIMIT,snapshot.heaps().size());
        assertEquals(205,snapshot.heaps().getFirst().elapsedSeconds());
        assertEquals(141,snapshot.heaps().getFirst().usedBytes());
        assertEquals(500,snapshot.heaps().getLast().elapsedSeconds());
        assertEquals(200,snapshot.heaps().getLast().usedBytes());
        frames.resetInterval();frames.recordFrame(1_000_000_000_000L,1,999);
        assertEquals(FrameDiagnostics.HEAP_LIMIT,frames.snapshot().heaps().size());
        assertEquals(999,frames.snapshot().heaps().getLast().usedBytes());
    }

    @Test void nearestRankP95AndEvenAndOddMediansAreDeterministic() {
        FrameDiagnostics frames=new FrameDiagnostics();long time=0;
        for(int i=0;i<=20;i++){frames.recordFrame(time,i*1_000_000L,0);time+=(i+1)*1_000_000L;}
        var snapshot=frames.snapshot();
        assertEquals(new FrameDiagnostics.Timing(20,10.5,19,20),snapshot.intervals());
        assertEquals(new FrameDiagnostics.Timing(21,10,19,20),snapshot.renders());
    }

    @Test void snapshotsAreDetachedAndListsAreImmutable() {
        FrameDiagnostics frames=new FrameDiagnostics();frames.recordFrame(0,0,0);var before=frames.snapshot();
        frames.recordFrame(10,20,30);
        assertEquals(1,before.frames().size());assertEquals(1,before.totalFrames());
        assertThrows(UnsupportedOperationException.class,()->before.frames().clear());
        assertThrows(UnsupportedOperationException.class,()->before.heaps().clear());
        var mutable=new ArrayList<>(before.frames());
        var copied=new FrameDiagnostics.Snapshot(1,0,mutable,before.heaps(),before.intervals(),before.renders());
        mutable.clear();assertEquals(1,copied.frames().size());
    }

    @Test void publicSampleAndSummaryRecordsRejectInvalidNumbers() {
        for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,-.1}) {
            assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.FrameSample(1,invalid,null,0));
            assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.FrameSample(1,0,invalid,0));
            assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.FrameSample(1,0,null,invalid));
            assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.HeapSample(invalid,0));
            assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Timing(1,invalid,0,0));
        }
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.FrameSample(0,0,null,0));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.HeapSample(0,-1));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Timing(-1,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Timing(0,1,1,1));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Timing(1,3,2,1));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Timing(513,1,1,1));
    }

    @Test void snapshotsRejectNullsOversizedListsAndInconsistentCounts() {
        var empty=new FrameDiagnostics().snapshot();
        assertThrows(NullPointerException.class,()->new FrameDiagnostics.Snapshot(0,0,null,List.of(),empty.intervals(),empty.renders()));
        assertThrows(NullPointerException.class,()->new FrameDiagnostics.Snapshot(0,0,List.of(),List.of(),null,empty.renders()));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Snapshot(-1,0,List.of(),List.of(),empty.intervals(),empty.renders()));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Snapshot(0,1,List.of(),List.of(),empty.intervals(),empty.renders()));
        var one=new FrameDiagnostics.FrameSample(1,0,null,0);
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Snapshot(0,0,List.of(one),List.of(),empty.intervals(),empty.renders()));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Snapshot(1,0,List.of(one),List.of(),empty.intervals(),empty.renders()));
        assertThrows(IllegalArgumentException.class,()->new FrameDiagnostics.Snapshot(0,0,List.of(),java.util.Collections.nCopies(61,
            new FrameDiagnostics.HeapSample(0,0)),empty.intervals(),empty.renders()));
    }
}
