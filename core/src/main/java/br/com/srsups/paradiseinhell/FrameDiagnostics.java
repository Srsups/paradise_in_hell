package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Bounded, render-thread observations. Recording allocates nothing; sorting happens on demand. */
public final class FrameDiagnostics {
    public static final int FRAME_LIMIT=512,HEAP_LIMIT=60;
    public static final long HEAP_PERIOD_NANOS=5_000_000_000L;
    public static final double SLOW_FRAME_MILLIS=50;
    private final long[] sequences=new long[FRAME_LIMIT],intervalNanos=new long[FRAME_LIMIT],renders=new long[FRAME_LIMIT];
    private final double[] elapsed=new double[FRAME_LIMIT],heapElapsed=new double[HEAP_LIMIT];
    private final long[] heapBytes=new long[HEAP_LIMIT];
    private int frameCursor,frameCount,heapCursor,heapCount;
    private long totalFrames,slowFrames,origin,lastObserved,lastInterval,lastHeap;
    private boolean started,hasInterval;

    /** startNanos is an arbitrary signed monotonic-clock value, never an epoch timestamp. */
    public void recordFrame(long startNanos,long renderNanos,long javaHeapBytes) {
        if(renderNanos<0||javaHeapBytes<0)throw new IllegalArgumentException("Negative render duration or Java heap");
        if(started&&(startNanos-lastObserved<0||startNanos-origin<0))
            throw new IllegalArgumentException("Frame clock moved backwards");
        if(!started){origin=startNanos;started=true;}
        long interval=hasInterval?startNanos-lastInterval:-1;
        double seconds=(startNanos-origin)/1_000_000_000.0;
        sequences[frameCursor]=++totalFrames;elapsed[frameCursor]=seconds;
        intervalNanos[frameCursor]=interval;renders[frameCursor]=renderNanos;
        if(interval>=50_000_000L)slowFrames++;
        frameCursor=(frameCursor+1)%FRAME_LIMIT;frameCount=Math.min(FRAME_LIMIT,frameCount+1);
        if(heapCount==0||startNanos-lastHeap>=HEAP_PERIOD_NANOS) {
            heapElapsed[heapCursor]=seconds;heapBytes[heapCursor]=javaHeapBytes;
            heapCursor=(heapCursor+1)%HEAP_LIMIT;heapCount=Math.min(HEAP_LIMIT,heapCount+1);lastHeap=startNanos;
        }
        lastObserved=startNanos;lastInterval=startNanos;hasInterval=true;
    }

    /** Discard only the next interval, so suspending or opening diagnostics cannot create a false hitch. */
    public void resetInterval(){hasInterval=false;}

    public Snapshot snapshot() {
        List<FrameSample> frames=new ArrayList<>(frameCount);List<HeapSample> heaps=new ArrayList<>(heapCount);
        double[] intervals=new double[frameCount],renderTimes=new double[frameCount];int intervalCount=0;
        for(int i=0;i<frameCount;i++) {
            int index=(frameCursor-frameCount+i+FRAME_LIMIT)%FRAME_LIMIT;
            Double interval=intervalNanos[index]<0?null:intervalNanos[index]/1_000_000.0;
            double render=renders[index]/1_000_000.0;
            frames.add(new FrameSample(sequences[index],elapsed[index],interval,render));
            if(interval!=null)intervals[intervalCount++]=interval;
            renderTimes[i]=render;
        }
        for(int i=0;i<heapCount;i++) {
            int index=(heapCursor-heapCount+i+HEAP_LIMIT)%HEAP_LIMIT;
            heaps.add(new HeapSample(heapElapsed[index],heapBytes[index]));
        }
        return new Snapshot(totalFrames,slowFrames,frames,heaps,timing(intervals,intervalCount),timing(renderTimes,frameCount));
    }

    private static Timing timing(double[] values,int count) {
        if(count==0)return new Timing(0,0,0,0);
        Arrays.sort(values,0,count);
        double median=count%2==0?values[count/2-1]/2+values[count/2]/2:values[count/2];
        return new Timing(count,median,values[(int)Math.ceil(count*.95)-1],values[count-1]);
    }
    private static void nonnegative(double value) {
        if(!Double.isFinite(value)||value<0)throw new IllegalArgumentException("Non-finite or negative observation");
    }
    public record FrameSample(long sequence,double elapsedSeconds,Double intervalMillis,double renderMillis) {
        public FrameSample {
            if(sequence<=0)throw new IllegalArgumentException("Frame sequence must be positive");
            nonnegative(elapsedSeconds);nonnegative(renderMillis);if(intervalMillis!=null)nonnegative(intervalMillis);
        }
    }
    public record HeapSample(double elapsedSeconds,long usedBytes) {
        public HeapSample {nonnegative(elapsedSeconds);if(usedBytes<0)throw new IllegalArgumentException("Negative Java heap");}
    }
    /** Nearest-rank p95; median averages the middle pair. Zero samples means no measurement. */
    public record Timing(int samples,double medianMillis,double p95Millis,double maxMillis) {
        public Timing {
            nonnegative(medianMillis);nonnegative(p95Millis);nonnegative(maxMillis);
            if(samples<0||samples>FRAME_LIMIT||medianMillis>p95Millis||p95Millis>maxMillis
                ||samples==0&&(medianMillis!=0||p95Millis!=0||maxMillis!=0))
                throw new IllegalArgumentException("Invalid timing summary");
        }
    }
    public record Snapshot(long totalFrames,long slowFrames,List<FrameSample> frames,List<HeapSample> heaps,
                           Timing intervals,Timing renders) {
        public Snapshot {
            frames=List.copyOf(frames);heaps=List.copyOf(heaps);Objects.requireNonNull(intervals);Objects.requireNonNull(renders);
            if(totalFrames<0||slowFrames<0||slowFrames>totalFrames||frames.size()>FRAME_LIMIT||heaps.size()>HEAP_LIMIT
                ||frames.size()>totalFrames||renders.samples()!=frames.size()
                ||intervals.samples()!=frames.stream().filter(frame->frame.intervalMillis()!=null).count())
                throw new IllegalArgumentException("Invalid diagnostic snapshot");
        }
    }
}
