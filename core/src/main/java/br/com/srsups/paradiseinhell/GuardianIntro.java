package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Authored encounter, started on arena entry; its logical actors resolve to dedicated dialogue portraits. */
public final class GuardianIntro {
    public static final String ID="guardian-intro-v1";
    private static final CutsceneScript SCRIPT=load();
    private GuardianIntro() {}
    public static SceneTrigger trigger() {
        return new SceneTrigger(ID+".entry",BossEncounter.MIN_X,72,BossEncounter.MAX_X-BossEncounter.MIN_X,12,
            SceneTrigger.EntryPolicy.INCLUDE_INITIAL_INSIDE);
    }
    public static CutsceneScript script() { return SCRIPT; }

    private static CutsceneScript load() {
        try(var stream=GuardianIntro.class.getResourceAsStream("/cinematics/guardian-intro.json")) {
            if(stream==null)throw new IllegalStateException("Missing guardian cinematic");
            int maximumBytes=CutsceneScriptJson.MAX_JSON_CHARACTERS*4;
            byte[] bytes=stream.readNBytes(maximumBytes+1);
            if(bytes.length>maximumBytes)throw new IllegalStateException("Guardian cinematic is too large");
            CutsceneScript script=CutsceneScriptJson.parse(new String(bytes,StandardCharsets.UTF_8));
            if(!ID.equals(script.id()))throw new IllegalStateException("Unexpected guardian cinematic identity");
            return script;
        } catch(IOException error) { throw new IllegalStateException("Cannot read guardian cinematic",error); }
    }
}
