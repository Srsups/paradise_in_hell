package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DiagnosticReportTest {
    private static final String ID="f6ba0da7-77c9-4cd7-b7f8-d683942e4dce";
    private static final Instant EXPORTED=Instant.parse("2026-11-28T13:14:15Z");
    static FrameDiagnostics observations() {
        FrameDiagnostics frames=new FrameDiagnostics();frames.recordFrame(-10_000_000_000L,1_500_000,128);
        frames.recordFrame(-9_983_500_000L,2_250_000,256);
        frames.recordFrame(-5_000_000_000L,3_000_000,512);return frames;
    }
    private static DiagnosticReport report(Map<String,String> environment) {
        return DiagnosticReport.create(observations().snapshot(),environment,EXPORTED,ID);
    }

    @Test void jsonDeclaresSchemaUnitsWindowLimitsAndExportMomentWithoutInventingGpuOrProcessRam() {
        var report=report(Map.of("appVersion","0.test","glRenderer","test driver"));var json=new JsonReader().parse(report.json());
        assertEquals(ID,report.id());assertEquals(EXPORTED.toString(),report.exportedAtUtc());
        assertEquals(1,json.getInt("version"));assertEquals("paradise-in-hell-session-diagnostic",json.getString("type"));
        assertEquals(ID,json.getString("id"));assertEquals(EXPORTED.toString(),json.getString("exportedAtUtc"));
        assertEquals(512,json.getInt("frameLimit"));assertEquals(60,json.getInt("heapLimit"));assertEquals(5,json.getDouble("heapPeriodSeconds"));
        assertTrue(json.getString("frameIntervalDefinition").contains("including pacing/wait"));
        assertTrue(json.getString("renderCpuDefinition").contains("not GPU execution time"));
        assertTrue(json.getString("heapDefinition").contains("Not total process RAM"));
        assertEquals(3,json.get("summary").getLong("totalObservedFrames"));
        assertEquals(1,json.get("summary").getLong("totalIntervalsAtLeast50ms"));
        assertEquals(2,json.get("summary").get("recentIntervals").getInt("samples"));
        assertEquals(2.25,json.get("summary").get("recentRenderCpu").getDouble("medianMillis"));
        assertTrue(json.get("frames").get(0).get("intervalMillis").isNull());
        assertEquals(16.5,json.get("frames").get(1).getDouble("intervalMillis"));
        assertEquals(2,json.get("heaps").size);assertEquals(512,json.get("heaps").get(1).getLong("javaHeapUsedBytes"));
        assertEquals("test driver",json.get("environment").getString("glRenderer"));
    }

    @Test void environmentUsesOnlyExplicitAllowlistAndNeverReadsAdditionalMetadata() {
        Map<String,String> values=new LinkedHashMap<>();
        for(String key:DiagnosticReport.ENVIRONMENT_KEYS)values.put(key," value of "+key+" ");
        values.put("username","secret-user");values.put("savePath","C:/Users/secret-user/saves");
        values.put("profile","secret-story");values.put("HOME","personal-path");values.put("apiKey","secret-token");
        var report=report(values);assertEquals(15,report.environment().size());
        assertEquals("value of appVersion",report.environment().get("appVersion"));
        for(String secret:new String[]{"secret-user","secret-story","personal-path","secret-token"})assertFalse(report.json().contains(secret));
        values.put("appVersion","changed");assertEquals("value of appVersion",report.environment().get("appVersion"));
        assertThrows(UnsupportedOperationException.class,()->report.environment().put("appVersion","changed"));
    }

    @Test void metadataIsTrimmedBoundedAndSafeForJsonControlCharactersAndUnicode() {
        Map<String,String> values=new LinkedHashMap<>();values.put("glRenderer","  \"driver\"\nwith\u0000control  ");
        values.put("glVendor","a".repeat(511)+"😀tail");values.put("glVersion","x".repeat(9999));values.put("javaVersion",null);
        var report=report(values);
        assertEquals("\"driver\" with control",report.environment().get("glRenderer"));
        assertEquals(511,report.environment().get("glVendor").length());assertEquals(512,report.environment().get("glVersion").length());
        assertFalse(report.environment().containsKey("javaVersion"));
        assertEquals(report.environment().get("glRenderer"),new JsonReader().parse(report.json()).get("environment").getString("glRenderer"));
    }

    @Test void csvNumbersUseInvariantDecimalsAndUndefinedFirstIntervalIsEmpty() {
        Locale before=Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);var report=report(Map.of());
            String[] rows=report.framesCsv().split("\r\n");
            assertEquals("frame_sequence,elapsed_seconds,frame_interval_ms,render_cpu_ms",rows[0]);
            assertEquals("1,0.0,,1.5",rows[1]);assertEquals("2,0.0165,16.5,2.25",rows[2]);
            assertEquals("elapsed_seconds,java_heap_used_bytes\r\n0.0,128\r\n5.0,512\r\n",report.heapsCsv());
        } finally {Locale.setDefault(before);}
    }

    @Test void exportsAreDetachedUuidBundlesAndKeepOnlyRecentObservations() {
        FrameDiagnostics frames=new FrameDiagnostics();for(int i=0;i<2000;i++)frames.recordFrame(i*5_000_000_000L,1,i);
        var first=DiagnosticReport.create(frames.snapshot(),Map.of());
        var second=DiagnosticReport.create(frames.snapshot(),Map.of());
        assertDoesNotThrow(()->UUID.fromString(first.id()));assertNotEquals(first.id(),second.id());
        frames.recordFrame(10_000_000_000_000L,1,2000);
        assertEquals(2000,first.snapshot().totalFrames());assertEquals(512,first.snapshot().frames().size());
        assertEquals(513,first.framesCsv().split("\r\n").length);assertEquals(61,first.heapsCsv().split("\r\n").length);
        assertEquals(512,new JsonReader().parse(first.json()).get("frames").size);
        assertEquals(60,new JsonReader().parse(first.json()).get("heaps").size);
    }

    @Test void emptyReportsRemainReadableAndDocumentationNamesAllFourFilesAndMetricLimits() {
        var report=DiagnosticReport.create(new FrameDiagnostics().snapshot(),Map.of());var json=new JsonReader().parse(report.json());
        assertEquals(0,json.get("frames").size);assertEquals(0,json.get("heaps").size);
        assertEquals(0,json.get("summary").get("recentIntervals").getInt("samples"));
        for(String name:new String[]{DiagnosticReport.JSON_FILE,DiagnosticReport.FRAMES_FILE,DiagnosticReport.HEAPS_FILE,DiagnosticReport.README_FILE})
            assertTrue(report.readme().contains(name));
        assertTrue(report.readme().contains("512"));assertTrue(report.readme().contains("60"));
        assertTrue(report.readme().contains("não mede a execução da GPU"));
        assertTrue(report.readme().contains("não inclui memória nativa"));
        assertFalse(report.json().contains("NaN"));assertFalse(report.json().contains("Infinity"));
    }

    @Test void creationRejectsMissingSnapshotEnvironmentTimeAndMalformedIdentifier() {
        var snapshot=observations().snapshot();
        assertThrows(NullPointerException.class,()->DiagnosticReport.create(null,Map.of()));
        assertThrows(NullPointerException.class,()->DiagnosticReport.create(snapshot,null));
        assertThrows(NullPointerException.class,()->DiagnosticReport.create(snapshot,Map.of(),null,ID));
        assertThrows(IllegalArgumentException.class,()->DiagnosticReport.create(snapshot,Map.of(),EXPORTED,"../escape"));
    }
}
