package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Detached manual export of bounded observations; no saves, account identifiers or environment variables. */
public final class DiagnosticReport {
    public static final String JSON_FILE="session.json",FRAMES_FILE="frames.csv",HEAPS_FILE="heaps.csv",README_FILE="README.txt";
    public static final int ENVIRONMENT_VALUE_LIMIT=512;
    public static final List<String> ENVIRONMENT_KEYS=List.of("appVersion","balanceRevision","osName","osVersion",
        "architecture","javaVersion","processors","maxJavaHeapBytes","glVendor","glRenderer","glVersion",
        "windowWidth","windowHeight","fullscreen","screen");
    private final String id,exportedAtUtc;
    private final FrameDiagnostics.Snapshot snapshot;
    private final Map<String,String> environment;

    private DiagnosticReport(FrameDiagnostics.Snapshot snapshot,Map<String,String> environment,Instant exportedAt,String id) {
        this.snapshot=Objects.requireNonNull(snapshot);Objects.requireNonNull(environment);
        this.exportedAtUtc=Objects.requireNonNull(exportedAt).toString();this.id=UUID.fromString(id).toString();
        Map<String,String> selected=new LinkedHashMap<>();
        for(String key:ENVIRONMENT_KEYS) {
            String value=environment.get(key);
            if(value!=null)selected.put(key,clean(value));
        }
        this.environment=Collections.unmodifiableMap(selected);
    }
    public static DiagnosticReport create(FrameDiagnostics.Snapshot snapshot,Map<String,String> environment) {
        return create(snapshot,environment,Instant.now(),UUID.randomUUID().toString());
    }
    static DiagnosticReport create(FrameDiagnostics.Snapshot snapshot,Map<String,String> environment,Instant exportedAt,String id) {
        return new DiagnosticReport(snapshot,environment,exportedAt,id);
    }
    private static String clean(String value) {
        value=value.strip();int end=Math.min(value.length(),ENVIRONMENT_VALUE_LIMIT);
        if(end<value.length()&&end>0&&Character.isHighSurrogate(value.charAt(end-1)))end--;
        StringBuilder out=new StringBuilder(end);
        for(int i=0;i<end;i++){char character=value.charAt(i);out.append(Character.isISOControl(character)?' ':character);}
        return out.toString();
    }
    public String id(){return id;}
    public String exportedAtUtc(){return exportedAtUtc;}
    public FrameDiagnostics.Snapshot snapshot(){return snapshot;}
    public Map<String,String> environment(){return environment;}
    public String json() {
        JsonValue root=object();put(root,"version",1);put(root,"type","paradise-in-hell-session-diagnostic");
        put(root,"id",id);put(root,"exportedAtUtc",exportedAtUtc);
        put(root,"scope","Application observations including menus and paused gameplay, except diagnostics and focus suspension. Not a controlled benchmark.");
        put(root,"frameIntervalDefinition","Milliseconds between render starts, including pacing/wait. First interval and intervals after reset are null.");
        put(root,"renderCpuDefinition","Wall-clock milliseconds inside Main.render; includes CPU/driver work, not GPU execution time.");
        put(root,"heapDefinition","Sampled used Java heap only; excludes native memory and graphics memory. Not total process RAM.");
        put(root,"elapsedDefinition","Seconds since the first observed render, including pauses; not gameplay duration.");
        put(root,"percentileDefinition","Recent frame window; median averages the middle pair and p95 uses nearest rank. Zero samples means unknown.");
        put(root,"frameLimit",FrameDiagnostics.FRAME_LIMIT);put(root,"heapLimit",FrameDiagnostics.HEAP_LIMIT);
        put(root,"heapPeriodSeconds",FrameDiagnostics.HEAP_PERIOD_NANOS/1_000_000_000.0);
        JsonValue metadata=object();environment.forEach((key,value)->put(metadata,key,value));root.addChild("environment",metadata);
        JsonValue summary=object();put(summary,"totalObservedFrames",snapshot.totalFrames());put(summary,"totalIntervalsAtLeast50ms",snapshot.slowFrames());
        put(summary,"slowIntervalThresholdMs",FrameDiagnostics.SLOW_FRAME_MILLIS);
        summary.addChild("recentIntervals",timing(snapshot.intervals()));summary.addChild("recentRenderCpu",timing(snapshot.renders()));
        root.addChild("summary",summary);
        JsonValue frames=array();
        for(var frame:snapshot.frames()) {
            JsonValue sample=object();put(sample,"sequence",frame.sequence());put(sample,"elapsedSeconds",frame.elapsedSeconds());
            sample.addChild("intervalMillis",frame.intervalMillis()==null?new JsonValue(JsonValue.ValueType.nullValue):new JsonValue(frame.intervalMillis()));
            put(sample,"renderCpuMillis",frame.renderMillis());frames.addChild(sample);
        }
        root.addChild("frames",frames);JsonValue heaps=array();
        for(var heap:snapshot.heaps()) {
            JsonValue sample=object();put(sample,"elapsedSeconds",heap.elapsedSeconds());put(sample,"javaHeapUsedBytes",heap.usedBytes());heaps.addChild(sample);
        }
        root.addChild("heaps",heaps);return root.prettyPrint(JsonWriter.OutputType.json,100);
    }
    private static JsonValue timing(FrameDiagnostics.Timing timing) {
        JsonValue value=object();put(value,"samples",timing.samples());put(value,"medianMillis",timing.medianMillis());
        put(value,"p95Millis",timing.p95Millis());put(value,"maxMillis",timing.maxMillis());return value;
    }
    private static JsonValue object(){return new JsonValue(JsonValue.ValueType.object);}
    private static JsonValue array(){return new JsonValue(JsonValue.ValueType.array);}
    private static void put(JsonValue object,String key,String value){object.addChild(key,new JsonValue(value));}
    private static void put(JsonValue object,String key,long value){object.addChild(key,new JsonValue(value));}
    private static void put(JsonValue object,String key,double value){object.addChild(key,new JsonValue(value));}
    public String framesCsv() {
        StringBuilder out=new StringBuilder("frame_sequence,elapsed_seconds,frame_interval_ms,render_cpu_ms\r\n");
        for(var frame:snapshot.frames())out.append(frame.sequence()).append(',').append(frame.elapsedSeconds()).append(',')
            .append(frame.intervalMillis()==null?"":frame.intervalMillis()).append(',').append(frame.renderMillis()).append("\r\n");
        return out.toString();
    }
    public String heapsCsv() {
        StringBuilder out=new StringBuilder("elapsed_seconds,java_heap_used_bytes\r\n");
        for(var heap:snapshot.heaps())out.append(heap.elapsedSeconds()).append(',').append(heap.usedBytes()).append("\r\n");
        return out.toString();
    }
    public String readme() {
        return """
            PARADISE IN HELL — DIAGNÓSTICO LOCAL, ESQUEMA 1
            Exportação manual; nenhum arquivo é enviado pela rede.

            session.json: metadados técnicos permitidos, totais da sessão e amostras recentes.
            frames.csv: frame_sequence, elapsed_seconds, frame_interval_ms, render_cpu_ms.
            heaps.csv: elapsed_seconds, java_heap_used_bytes.
            README.txt: descrição dos dados e limites de interpretação.

            Os tempos são em milissegundos; elapsed_seconds começa na primeira observação e inclui pausas.
            O intervalo entre frames inclui espera/limitação de frequência. O primeiro intervalo e o primeiro
            após suspensão, troca de vídeo ou tela de diagnóstico ficam vazios/null.
            render_cpu_ms mede o tempo decorrido dentro de Main.render, incluindo CPU e chamadas ao driver;
            não mede a execução da GPU. Os dados incluem menus e gameplay pausado, exceto diagnóstico e suspensão por foco.
            Não são um benchmark controlado nem uma medição de FPS mínimo.

            Mantemos no máximo 512 frames recentes e 60 amostras de heap Java, coletadas a cada 5 segundos
            quando há renderização. java_heap_used_bytes não inclui memória nativa, VRAM nem toda a RAM do processo.
            totalObservedFrames e totalIntervalsAtLeast50ms contam desde a primeira observação; as estatísticas
            e os CSVs cobrem apenas a janela recente. Um intervalo de pelo menos 50 ms conta como lento.
            Mediana usa a média dos dois valores centrais; p95 usa posto mais próximo (ceil(0,95*n)).
            Estatísticas com samples=0 não têm medição disponível; seus valores numéricos são zero.

            O instante exportedAtUtc é o momento da exportação, não o começo da partida.
            Os metadados são limitados a versão do jogo/balanceamento, SO, Java, hardware gráfico informado
            pelo driver e estado da janela. Não são incluídos saves, perfis, nomes de usuário, variáveis
            de ambiente, caminhos pessoais ou conteúdo de diálogos/partidas.
            """;
    }
}
