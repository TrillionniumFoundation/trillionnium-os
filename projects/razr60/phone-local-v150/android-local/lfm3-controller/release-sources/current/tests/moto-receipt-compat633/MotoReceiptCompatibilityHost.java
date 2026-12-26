package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.json.JSONArray;
import org.json.JSONObject;

/** Synthetic HOST receipt contracts against the complete production JAR. */
public final class MotoReceiptCompatibilityHost {
    static final JSONArray cases=new JSONArray();
    interface Check {void run()throws Exception;}
    static void need(boolean value,String message){MotoNoteHistoryHost.need(value,message);}
    static void test(String name,Check run)throws Exception {
        int before=MotoNoteHistoryHost.checks;run.run();
        cases.put(new JSONObject().put("name",name).put("checks",MotoNoteHistoryHost.checks-before).put("passed",true));
    }
    static void ordinary(MotoNotesWriteWorkflow.Step step,JSONObject receipt)throws Exception {
        if("notes.create".equals(step.action))return;
        receipt.remove("replay_allowed");
        receipt.put("target_continuity","unchanged_complete_graph")
                .put("source_graph_sha256",step.source.graph)
                .put("source_window_set_sha256",step.source.windowSet);
    }
    static MotoNoteHistoryHost.Fixture fixture(boolean replacement,MotoNoteHistoryHost.ReceiptEdit edit)throws Exception {
        return new MotoNoteHistoryHost.Fixture(replacement,MotoNoteHistoryHost.BODY,"",null,edit);
    }
    static void positive(boolean replacement)throws Exception {
        MotoNoteHistoryHost.Fixture f=fixture(replacement,MotoReceiptCompatibilityHost::ordinary);
        need(f.failure==null&&f.work.getBoolean("goal_verified"),"original live workflow accepted exact ordinary AX child");
        GeneralAppVerifiedNote card=f.read();
        need(card.body.equals(MotoNoteHistoryHost.BODY)&&card.title.equals(MotoNoteHistoryHost.TITLE),"history readback remains exact");
        JSONArray rows=f.work.getJSONArray("steps");
        need(rows.length()==(replacement?4:3),"original step count retained");
        for(int i=1;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i),receipt=row.getJSONObject("return");
            need(!receipt.has("replay_allowed")&&!row.getJSONObject("child").getBoolean("replay_allowed"),"actual ordinary route omits top flag; child forbids replay");
        }
        need(f.source.lastCount==(replacement?11:10),"bounded history source reads retained");
    }
    static void rejectLive(String name,String action,MotoNoteHistoryHost.ReceiptEdit mutate)throws Exception {
        test(name,()->{
            MotoNoteHistoryHost.Fixture f=fixture(true,(step,receipt)->{
                ordinary(step,receipt);if(action.equals(step.action))mutate.apply(step,receipt);
            });
            need(f.failure!=null&&!f.work.getBoolean("goal_verified"),"invalid return must fail original workflow");
            need(!f.work.getJSONObject("progress").getBoolean("two_fresh_reopen_reads_verified"),"invalid return cannot reach saved success");
            need(!f.work.getBoolean("automatic_retry"),"failure cannot enable automatic replay");
        });
    }
    static void rejectHistory(String name,String field,Object value)throws Exception {
        test(name,()->{
            MotoNoteHistoryHost.Fixture f=fixture(true,MotoReceiptCompatibilityHost::ordinary);
            need(f.failure==null&&f.work.getBoolean("goal_verified"),"original successful producer required before history tamper");
            f.changeReceipt(1,field,value);boolean rejected=false;
            try{f.read();}catch(Exception expected){rejected=true;}
            need(rejected,"tampered original receipt must not produce history success");
        });
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("complete JAR and fresh CASES path required");
        Path jar=Paths.get(args[0]).toRealPath(),out=Paths.get(args[1]);
        JSONObject origins=new JSONObject();
        for(Class<?> c:new Class<?>[]{MotoNotesWriteWorkflow.class,GeneralAppMotoNoteHistory.class,GeneralAppVerifiedNote.class,GeneralAppNotes.class}){
            Path origin=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            need(origin.equals(jar),"complete production CodeSource: "+c.getName());origins.put(c.getName(),origin.toString());
        }
        need("hepta.general-moto-notes-workflow.v3-strict-body".equals(MotoNotesWriteWorkflow.SCHEMA),"strict v3 producer required");
        test("ordinary_AX_three_steps_and_history_accept",()->positive(false));
        test("ordinary_AX_literal_replacement_four_steps_and_history_accept",()->positive(true));
        rejectLive("top_replay_true_rejected","type",(s,r)->r.put("replay_allowed",true));
        rejectLive("top_replay_string_false_rejected","type",(s,r)->r.put("replay_allowed","false"));
        rejectLive("ordinary_source_graph_missing_rejected","type",(s,r)->r.remove("source_graph_sha256"));
        rejectLive("ordinary_source_window_set_wrong_rejected","type",(s,r)->r.put("source_window_set_sha256",MotoNoteHistoryHost.hash("foreign")));
        rejectLive("ordinary_input_route_collision_rejected","type",(s,r)->r.put("input_route","claimed_ax"));
        rejectLive("ordinary_image_collision_rejected","type",(s,r)->r.put("image_sha256",s.source.graph));
        rejectLive("ordinary_window_set_collision_rejected","type",(s,r)->r.put("window_set_sha256",s.source.windowSet));
        rejectLive("foreign_parent_model_run_rejected","type",(s,r)->r.put("parent_model_run_id",MotoNoteHistoryHost.newId()));
        rejectLive("foreign_parent_receipt_hash_rejected","type",(s,r)->r.put("model_receipt_sha256",MotoNoteHistoryHost.hash("foreign receipt")));
        rejectLive("altered_child_evidence_rejected","type",(s,r)->r.getJSONObject("tool_workflow").put("ordinal",77));
        rejectLive("create_cannot_claim_missing_replay_AX_exception","notes.create",(s,r)->r.remove("replay_allowed"));
        rejectHistory("history_ordinary_source_graph_changed_rejected","source_graph_sha256",MotoNoteHistoryHost.hash("foreign graph"));
        rejectHistory("history_parent_model_run_changed_rejected","parent_model_run_id",MotoNoteHistoryHost.newId());
        rejectHistory("history_ordinary_input_route_collision_rejected","input_route","claimed_ax");
        int caseChecks=0;for(int i=0;i<cases.length();i++)caseChecks+=cases.getJSONObject(i).getInt("checks");
        JSONObject result=new JSONObject().put("schema","hepta632.moto-receipt-compat.host-cases.v1")
                .put("passed",true).put("case_count",cases.length()).put("cases",cases)
                .put("checks",MotoNoteHistoryHost.checks).put("case_checks",caseChecks).put("global_checks",5)
                .put("production_code_sources",origins).put("all_production_classes_from_complete_jar",true)
                .put("production_stubs",false).put("production_overlay",false)
                .put("fixture_io","authored HOST receipt variants and explicit in-memory workflow ports")
                .put("phone_business_claimed",false).put("phone_operations",0).put("model_executions",0);
        if(cases.length()!=16||MotoNoteHistoryHost.checks!=caseChecks+5)throw new AssertionError("exact case accounting");
        Files.write(out,result.toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
