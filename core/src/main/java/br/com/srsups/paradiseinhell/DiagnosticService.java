package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/** Explicit export cannot mutate saves, unlocks or run settlement. */
public final class DiagnosticService {
    private final FrameDiagnostics frames;
    private final DiagnosticStore store;
    private String directory="",error="";
    public DiagnosticService(FrameDiagnostics frames,DiagnosticStore store) {
        this.frames=Objects.requireNonNull(frames);this.store=Objects.requireNonNull(store);
    }
    public FrameDiagnostics frames(){return frames;}
    public String directory(){return directory;}
    public String error(){return error;}
    public DiagnosticReport report(Map<String,String> environment){return DiagnosticReport.create(frames.snapshot(),environment);}
    public boolean export(Map<String,String> environment) {
        DiagnosticReport report=report(environment);
        try {
            String saved=store.save(report);
            if(saved==null||saved.isBlank())throw new IOException("Diagnostic store did not confirm a directory");
            directory=saved;error="";return true;
        } catch(IOException|SecurityException failure) {
            error="Não foi possível exportar o diagnóstico. As amostras foram preservadas; tente novamente.";return false;
        }
    }
}
