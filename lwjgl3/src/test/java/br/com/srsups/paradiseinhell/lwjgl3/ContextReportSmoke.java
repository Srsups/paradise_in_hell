package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real context/report UI with counted in-memory stores, including old checkpoints and history. */
public final class ContextReportSmoke {
    private ContextReportSmoke() {}

    private static final class Personal implements ProfileStore {
        String saved=new CampaignProfile().toJson();int writes;
        @Override public CampaignProfile load(){return CampaignProfile.fromJson(saved);}
        @Override public void save(CampaignProfile value){writes++;saved=value.toJson();}
    }
    private static final class Global implements SharedProgressStore {
        String saved=new SharedProgress().toJson();int writes;
        @Override public SharedProgress load(){return SharedProgress.fromJson(saved);}
        @Override public void save(SharedProgress value){writes++;saved=value.toJson();}
        void history(List<RunReport> reports) {
            JsonValue root=new JsonReader().parse(saved);root.get("souls").set(777L,null);
            for(RunReport report:reports)root.get("history").addChild(report.json());
            saved=root.toJson(JsonWriter.OutputType.json);
        }
    }
    private static final class Exports implements ReportExportStore {
        int calls;RunReportExport saved;
        @Override public String save(RunReportExport value){calls++;saved=value;return "memory/context-reports/"+value.id();}
    }
    private static final class Fixture implements AutoCloseable {
        final Personal[] personal=new Personal[SaveSlots.COUNT];
        final Global global=new Global();final Exports exports=new Exports();final Main game;
        final PermanentBonuses expected;
        Fixture(boolean evolved) {
            for(int i=0;i<personal.length;i++)personal[i]=new Personal();
            CampaignProfile profile=new CampaignProfile();profile.createCharacter(Profession.CACADOR,GameDifficulty.HARD);
            JsonValue root=new JsonReader().parse(profile.toJson());
            int[] ranks=evolved?new int[]{1,2,3,1,2,3}:new int[6];
            for(PermanentAttribute attribute:PermanentAttribute.values())root.get("attributes").get(attribute.name()).set((long)ranks[attribute.ordinal()],null);
            root.get("weaponRarity").set(evolved?"RARE":"COMMON");
            personal[0].saved=root.toJson(JsonWriter.OutputType.json);
            expected=new PermanentBonuses(ranks[0],ranks[1],ranks[2],ranks[3],ranks[4],ranks[5]);
            game=new Main(new SaveSlots(global,personal),AudioSettingsStore.memory(),new RecordedAudio(),
                VideoSettingsStore.memory(),VideoBackend.memory(),ControlSettingsStore.memory(),HudSettingsStore.memory(),exports);
            game.create();
        }
        RunSession start() {
            CampaignProfile profile=game.profiles().profile();
            RunSession run=RunSession.campaign(game.campaignRegion(),profile.profession(),profile.bonuses(),profile.difficulty());
            game.profiles().prepareRun(run);
            check(run.context()!=null,"A prepared real campaign captures its initial playtest context");
            check(run.context().initialBonuses().equals(expected),"The context records all six actual initial altar ranks");
            check(run.context().initialRarity()==profile.weaponRarity(),"Initial rarity is captured after the permanent forge is applied");
            check(game.profiles().saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START),"The prepared context enters a real first-room checkpoint");
            return run;
        }
        @Override public void close(){game.dispose();}
    }
    private record ProgressSnapshot(List<String> personal,List<String> durable,List<Integer> writes,
                                    String shared,String sharedDurable,int sharedWrites) {
        static ProgressSnapshot take(Fixture fixture) {
            List<String> values=new ArrayList<>(),durable=new ArrayList<>();List<Integer> writes=new ArrayList<>();
            for(int i=0;i<SaveSlots.COUNT;i++) {
                values.add(fixture.game.profileAt(i).profile().toJson());durable.add(fixture.personal[i].saved);writes.add(fixture.personal[i].writes);
            }
            return new ProgressSnapshot(List.copyOf(values),List.copyOf(durable),List.copyOf(writes),
                fixture.game.shared().progress().toJson(),fixture.global.saved,fixture.global.writes);
        }
        void unchanged(Fixture fixture) {
            check(equals(take(fixture)),"Context rendering, export and browsing never save or mutate any of the eight characters, checkpoints, currencies or shared history");
        }
    }

    public static void verify()throws Exception {
        verifyEvolvedContextAndLegacyHistory();
        verifyForgingDuringTheAttemptAndDemo();
        System.out.println("CONTEXT_REPORT_SMOKE_OK: prepared altar/forge context, known and legacy checkpoint resume, initial/final rarity, protected report export, read-only history, final context page and 800x600 captures");
    }

    private static void verifyEvolvedContextAndLegacyHistory()throws Exception {
        try(Fixture fixture=new Fixture(true)) {
            RunSession run=fixture.start();RunContext initial=run.context();
            RunCheckpoint checkpoint=fixture.game.profiles().profile().checkpoint();
            RunSession restored=checkpoint.restore(run.region());fixture.game.profiles().prepareRun(restored);
            check(initial.equals(restored.context()),"A real checkpoint retains its initial timestamp, revision, altar and rarity after preparing the resumed profile");
            JsonValue old=checkpoint.json();old.get("state").remove("context");
            RunSession legacy=RunCheckpoint.fromJson(old).restore(run.region());fixture.game.profiles().prepareRun(legacy);
            check(legacy.context()==null,"Preparing a checkpoint without context cannot invent initial data from the current profile or build");
            check(!legacy.checkpointState().has("context"),"A legacy checkpoint stays unknown when serialized again");
            run.advance(12.5f);run.end();RunReport known=run.report(RunOutcome.ABANDONED,0);
            check(initial.equals(known.context()),"The completed report retains the checkpoint's immutable initial context");
            JsonValue oldReport=known.json();oldReport.remove("context");oldReport.get("id").set(UUID.randomUUID().toString());
            RunReport unknown=RunReport.fromJson(oldReport);check(unknown.context()==null,"Old report JSON remains explicitly unknown");
            fixture.global.history(List.of(known,unknown));ProgressSnapshot before=ProgressSnapshot.take(fixture);

            RunReportScreen screen=open(fixture,known);
            press(screen,Input.Keys.E);check(fixture.exports.calls==0,"An export input carried into the report is blocked by its entry delay");
            screen.render(.3f);goToContext(screen);captureNpcDialogue(screen,"m7-run-context-evolved");
            press(screen,Input.Keys.E);
            check(fixture.exports.calls==1&&fixture.exports.saved!=null,"The report explicitly exports the recorded context to memory");
            verifyExport(fixture.exports.saved,known,unknown);
            press(screen,Input.Keys.DOWN);check(screen.report().id().equals(unknown.id()),"History navigation reaches the legacy report without synthesizing context");
            goToContext(screen);captureNpcDialogue(screen,"m7-run-context-legacy");
            check(screen.report().context()==null,"Drawing the legacy context page does not populate its missing metadata");
            press(screen,Input.Keys.UP);goToContext(screen);check(screen.report().context().equals(initial),"Returning to the newer history item restores its recorded context");
            before.unchanged(fixture);press(screen,Input.Keys.R);
            check(fixture.game.getScreen() instanceof MenuScreen,"Closing the read-only context report returns to its requested screen");
            before.unchanged(fixture);
        }
    }

    private static void verifyForgingDuringTheAttemptAndDemo()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            RunSession run=fixture.start();RunContext initial=run.context();run.advance(5);
            run.player().forgeWeapon();check(run.context().equals(initial)&&initial.initialRarity()==WeaponRarity.COMMON,
                "Forging during combat changes the current weapon without rewriting its initial rarity");
            run.end();RunReport forged=run.report(RunOutcome.ABANDONED,0);
            check(forged.rarity()==WeaponRarity.RARE&&forged.context().initialRarity()==WeaponRarity.COMMON,
                "The real result distinguishes a common initial weapon from its final rare state");
            fixture.global.history(List.of(forged));ProgressSnapshot before=ProgressSnapshot.take(fixture);
            RunReportScreen screen=open(fixture,forged);screen.render(.3f);goToContext(screen);
            captureNpcDialogue(screen,"m7-run-context-forged-during-run");press(screen,Input.Keys.E);
            check(csvField(fixture.exports.saved.attemptsCsv(),1,"weapon_rarity_initial").equals("COMMON")
                &&csvField(fixture.exports.saved.attemptsCsv(),1,"weapon_rarity_final").equals("RARE"),
                "The exported initial and final rarity remain distinct after an in-run forge");
            before.unchanged(fixture);

            RunSession demo=RunSession.demo(Profession.GUERREIRO,GameDifficulty.EASY);
            check(demo.context()!=null&&demo.context().initialBonuses().equals(PermanentBonuses.NONE)
                &&demo.context().initialRarity()==WeaponRarity.COMMON,"A new demo records its actual unupgraded initial state");
            demo.advance(2);demo.end();RunReport demonstration=demo.report(RunOutcome.ABANDONED,0);
            screen=open(fixture,demonstration);screen.render(.3f);goToContext(screen);captureNpcDialogue(screen,"m7-run-context-demo");
            before.unchanged(fixture);
        }
    }

    private static RunReportScreen open(Fixture fixture,RunReport report) {
        RunReportScreen screen=new RunReportScreen(fixture.game,report,()->new MenuScreen(fixture.game,true));fixture.game.setScreen(screen);return screen;
    }
    private static void goToContext(RunReportScreen screen)throws Exception {
        for(int i=0;i<screen.pageCount()+2;i++)press(screen,Input.Keys.RIGHT);
        check((int)field(screen,"page")==screen.pageCount()-1,"The new context page is last, preserving the previous report-page order");
    }
    private static void verifyExport(RunReportExport bundle,RunReport known,RunReport unknown) {
        JsonValue json=new JsonReader().parse(bundle.json());
        RunReport first=RunReport.fromJson(json.get("reports").get(0)),second=RunReport.fromJson(json.get("reports").get(1));
        check(first.equals(known)&&second.equals(unknown),"The exported JSON contains exact known and legacy contexts without inference");
        String csv=bundle.attemptsCsv();RunContext context=known.context();
        check(csvField(csv,1,"started_at_utc").equals(context.startedAtUtc())
            &&csvField(csv,1,"balance_revision").equals(context.balanceRevision())
            &&csvField(csv,1,"weapon_rarity_initial").equals("RARE"),"The exported date, revision and initial rarity match the recorded run");
        int[] ranks={1,2,3,1,2,3};String[] names={"vitality","strength","agility","endurance","recovery","armor"};
        for(int i=0;i<ranks.length;i++)check(csvField(csv,1,"initial_"+names[i]+"_rank").equals(Integer.toString(ranks[i])),
            "Every exported altar rank is the actual initial value");
        check(csvField(csv,1,"initial_permanent_bonuses").equals("vitality=1;strength=2;agility=3;endurance=1;recovery=2;armor=3"),
            "The aggregate altar field has stable rank names and values for baseline grouping");
        for(String name:List.of("started_at_utc","balance_revision","weapon_rarity_initial","initial_permanent_bonuses",
            "initial_vitality_rank","initial_strength_rank","initial_agility_rank","initial_endurance_rank","initial_recovery_rank","initial_armor_rank"))
            check(csvField(csv,2,name).isEmpty(),"Legacy context fields remain empty in CSV instead of inventing current-build values");
    }
    /** These authored fixtures have no commas/newlines inside their CSV values. General CSV escaping has core coverage. */
    private static String csvField(String csv,int row,String name) {
        String[] lines=csv.split("\\r?\\n"),header=lines[0].split(",",-1),values=lines[row].split(",",-1);
        for(int i=0;i<header.length;i++)if(header[i].equals('"'+name+'"'))return values[i].substring(1,values[i].length()-1).replace("\"\"","\"");
        throw new AssertionError("Missing context CSV column: "+name);
    }
}
