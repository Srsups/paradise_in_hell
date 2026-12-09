package br.com.srsups.paradiseinhell;

import java.io.IOException;

/** Manual local storage, independent of profiles, game progression and network access. */
public interface DiagnosticStore {
    /** Confirm a directory only after all four files have committed. */
    String save(DiagnosticReport report)throws IOException;
    static DiagnosticStore memory(){return report->"memória/diagnostics/session-"+report.id();}
}
