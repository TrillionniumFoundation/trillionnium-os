package org.trillionnium.hepta.local;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.ProfileNotesTarget;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.ExplicitProfileTarget;

/** Real production workflow and proof readers, with explicit in-memory IO ports.
 * Synthetic records are HOST fixtures, never evidence that a phone task ran. */
public final class MotoNoteHistoryHost {
    static final String TITLE="历史核验样本 006228";
    static final String BODY="订单编号 006228，预算 199.00 元，数量 2。";
    static final JSONArray cases=new JSONArray();
    static int checks;
    interface Check {void run()throws Exception;}
    interface Change {void apply(Fixture f)throws Exception;}
    static void need(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static void test(String name,Check check)throws Exception {
        int before=checks;check.run();cases.put(new JSONObject().put("name",name).put("checks",checks-before).put("passed",true));
    }
    static void rejects(String name,Change change)throws Exception {
        test(name,()->{Fixture f=new Fixture(true,BODY,"",null);change.apply(f);boolean rejected=false;
            try{f.read();}catch(Exception expected){rejected=true;}need(rejected,"must reject "+name);});
    }
    static void positive(boolean replacement,String body)throws Exception {
        Fixture f=new Fixture(replacement,body,"",null);
        GeneralAppVerifiedNote note=f.read();
        need(TITLE.equals(note.title)&&body.equals(note.body),"exact original owner values");
        need(note.target instanceof ProfileTarget&&"Moto笔记".equals(note.applicationLabel()),"Moto target/label");
        need(f.source.lastCount==(replacement?11:10),"original bounded record count");
        need(f.work.getJSONArray("steps").length()==(replacement?4:3),"actual workflow step count");
        need(f.work.getJSONObject("progress").getBoolean("body_replacement_accepted")==replacement,"real optional type");
        need(f.work.getBoolean("goal_verified")&&f.work.getJSONObject("progress").getBoolean("retired"),"producer terminal");
        JSONArray reads=f.work.getJSONArray("reads");
        JSONObject early=f.get("observation-"+reads.getJSONObject(reads.length()-2).getString("observation_id")+".json");
        need(!early.getBoolean("goal_verified")&&!early.getJSONObject("goal_proof").getBoolean("verified"),"early raw reads precede retirement");
        need(f.finalObservation().getBoolean("goal_verified"),"third Session-style raw read after retirement");
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("full production JAR, output");
        Path jar=Paths.get(args[0]).toRealPath(),output=Paths.get(args[1]);
        for(Class<?> c:new Class<?>[]{MotoNotesWriteWorkflow.class,GeneralAppNotes.class,NotallyWriteWorkflow.class,GeneralAppNoteFields.class})
            need(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"real complete-JAR CodeSource "+c.getName());
        for(Class<?> c:new Class<?>[]{GeneralAppMotoNoteHistory.class,GeneralAppVerifiedNote.class,GeneralAppNoteResultStore.class,GeneralAppNoteResultUi.class})
            need(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar),"real complete-JAR CodeSource "+c.getName());
        need("hepta.general-moto-notes-workflow.v3-strict-body".equals(MotoNotesWriteWorkflow.SCHEMA),"strict producer");
        test("exact_unmodified_draft_three_real_steps",()->positive(false,BODY));
        test("forty_LF_draft_one_literal_replacement_four_real_steps",()->positive(true,BODY));
        test("original_terminal_CR_LF_preserved_without_replacement",()->positive(false,BODY+"\r\n"));
        test("original_terminal_CR_LF_preserved_with_replacement",()->positive(true,BODY+"\r\n"));
        test("unicode_spaces_digits_and_interior_newlines_preserved",()->positive(true,"  订单 001234\n第二行 Ω😀\t199.00 元\r\n"));
        for(String suffix:new String[]{"\n",extra(""),"\r\n"}){
            test("actual_workflow_rejects_final_extra_"+suffix.length()+"_characters",()->{
                Fixture f=new Fixture(true,BODY,suffix,null);
                need(f.failure!=null&&!f.work.getBoolean("goal_verified"),"actual workflow rejects changed final body");
                need(!f.work.getJSONObject("progress").getBoolean("two_fresh_reopen_reads_verified"),"no producer success");
            });
        }
        test("actual_workflow_rejects_changed_final_title",()->{
            Fixture f=new Fixture(true,BODY,"","另一个标题");need(f.failure!=null&&!f.work.getBoolean("goal_verified"),"wrong title fails real workflow");
        });
        rejects("terminal_goal_false",f->{JSONObject t=f.terminal();t.put("goal_verified",false);f.terminal(t);});
        rejects("terminal_cleanup_unknown",f->{JSONObject t=f.terminal();t.put("cleanup_known",false);f.terminal(t);});
        rejects("model_cleanup_nonzero_exit",f->{JSONObject t=f.terminal();t.getJSONObject("model_cleanup").put("exit_code",15);f.terminal(t);});
        rejects("model_cleanup_boolean_is_not_zero",f->{JSONObject t=f.terminal();t.getJSONObject("model_cleanup").put("exit_code",false);f.terminal(t);});
        rejects("terminal_two_model_rounds",f->{JSONObject t=f.terminal();t.put("model_rounds",2);f.terminal(t);});
        rejects("legacy_v2_tolerant_workflow_is_not_new_card_success",f->{f.work.put("schema","hepta.general-moto-notes-workflow.v2");f.syncWork();});
        rejects("legacy_v1_workflow_is_not_new_card_success",f->{f.work.put("schema","hepta.general-moto-notes-workflow.v1");f.syncWork();});
        rejects("workflow_goal_false",f->{f.work.put("goal_verified",false);f.syncWork();});
        rejects("workflow_automatic_retry_true",f->{f.work.put("automatic_retry",true);f.syncWork();});
        rejects("wrong_owner_original_hash",f->{JSONObject o=f.get("task-owner.json");o.put("owner_sha256",hash("other"));f.put("task-owner.json",o);});
        rejects("owner_compute_gpu",f->{JSONObject o=f.get("task-owner.json");o.put("compute","gpu");f.put("task-owner.json",o);});
        rejects("owner_compute_missing",f->{JSONObject o=f.get("task-owner.json");o.remove("compute");f.put("task-owner.json",o);});
        rejects("foreign_target_domain",f->{JSONObject o=f.get("task-owner.json");o.put("target_wire",otherTarget().wire());f.put("task-owner.json",o);});
        rejects("missing_original_workflow",f->f.source.files.remove(f.workName()));
        rejects("missing_original_child_receipt",f->{JSONObject r=f.work.getJSONArray("steps").getJSONObject(1).getJSONObject("return");f.source.files.remove("attempt-"+r.getString("attempt_id")+".result.json");});
        rejects("accepted_child_false",f->f.changeReceipt(1,"accepted",false));
        rejects("physical_input_child",f->f.changeReceipt(1,"physical_input",true));
        rejects("replayable_child",f->f.changeReceipt(1,"replay_allowed",true));
        rejects("model_issued_child",f->f.changeReceipt(1,"model_issued",true));
        rejects("foreign_model_child",f->f.changeReceipt(1,"model_run_id",newId()));
        rejects("wrong_literal_type_sha",f->f.changeReceipt(1,"text_sha256",hash("changed")));
        rejects("typed_text_byte_count_changed",f->f.changeReceipt(1,"text_utf8_bytes",1));
        rejects("child_without_complete_graph_continuity",f->f.changeReceipt(1,"target_continuity","unknown"));
        rejects("replacement_progress_not_accepted",f->{f.work.getJSONObject("progress").put("body_replacement_accepted",false);f.syncWork();});
        rejects("final_whole_raw_hash_changed",f->{JSONObject t=f.terminal();t.put("last_observation_sha256",hash("other"));f.terminal(t);});
        rejects("duplicated_final_observation",f->{JSONObject t=f.terminal();JSONArray r=f.work.getJSONArray("reads");t.put("last_observation_id",r.getJSONObject(r.length()-1).getString("observation_id"));f.terminal(t);});
        rejects("final_raw_body_extra_one_LF",f->f.changeFinalBody(BODY+"\n"));
        rejects("final_raw_body_extra_forty_LF",f->f.changeFinalBody(extra(BODY)));
        rejects("final_raw_title_mismatch",f->{JSONObject o=f.finalObservation();o.getJSONArray("nodes").getJSONObject(1).put("text","不同");f.finalObservation(o);});
        rejects("final_goal_legacy_schema",f->{JSONObject o=f.finalObservation();o.getJSONObject("goal_proof").put("schema","hepta.general-moto-notes-saved-reopened-ax.v1");f.finalObservation(o);});
        rejects("final_foreign_uid",f->{JSONObject o=f.finalObservation();o.getJSONObject("window_after").put("full_uid",1019999);f.finalObservation(o);});
        rejects("final_foreign_task_token",f->{JSONObject o=f.finalObservation();o.getJSONObject("window_before").put("task_token_id","changed");o.getJSONObject("window_after").put("task_token_id","changed");f.finalObservation(o);});
        rejects("final_raw_body_node_noneditable",f->{JSONObject o=f.finalObservation();o.getJSONArray("nodes").getJSONObject(3).put("editable",false);f.finalObservation(o);});
        rejects("missing_original_final_AX",f->f.source.files.remove("observation-"+f.terminal().getString("last_observation_id")+".json"));
        rejects("invalid_UTF8_terminal",f->f.source.files.put("RESULT.json",new byte[]{(byte)0xc3,(byte)0x28}));
        test("existing_Notally_value_factory_and_label_preserved",()->{
            ExplicitProfileTarget t=notallyTarget();GeneralAppVerifiedNote n=GeneralAppVerifiedNote.ordinary(newId(),UUID.randomUUID().toString(),TITLE,BODY+"\r\n",t,new byte[]{1});
            need(n.target==t&&"Notally".equals(n.applicationLabel())&&n.body.equals(BODY+"\r\n")&&n.workflow==null,"Notally data unchanged");
        });
        test("existing_private_store_filename_boundary",()->{
            Method method=GeneralAppNoteResultStore.class.getDeclaredMethod("allowedName",String.class);method.setAccessible(true);
            String id=newId();
            for(String n:Arrays.asList("task-owner.json","RESULT.json","notally-plan-"+id+".json","notally-workflow-"+id+".json","moto-notes-plan-"+id+".json","moto-notes-workflow-"+id+".json"))
                need(Boolean.TRUE.equals(method.invoke(null,n)),"fixed allowed name "+n);
            for(String n:Arrays.asList("../RESULT.json","moto-notes-plan-../x.json","moto-notes-plan-"+id+".json/extra","moto-notes-child-"+id+".claim.json","moto-notes-plan-"+id.toUpperCase()+".json"))
                need(Boolean.FALSE.equals(method.invoke(null,n)),"reject non-original name "+n);
        });
        JSONObject result=new JSONObject().put("schema","hepta.moto-note-history.real-class-host.v1").put("passed",true)
                .put("cases",cases).put("case_count",cases.length()).put("checks",checks)
                .put("production_workflow_jar",jar.toString()).put("all_production_classes_from_complete_jar",true)
                .put("production_stubs",false).put("fixture_io","explicit HOST in-memory workflow ports; synthetic AX records")
                .put("phone_business_claimed",false).put("ui_device_execution_claimed",false).put("phone_operations",0);
        Files.write(output,result.toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println(result.toString());
    }

    static final class MemorySource implements GeneralAppVerifiedNote.Source {
        final Map<String,byte[]> files=new LinkedHashMap<>();
        int lastCount;
        public byte[] read(String name,int maximum)throws Exception {
            if(++lastCount>11||name.contains("/")||name.contains(".."))throw new IOException("bounded fixed source");
            byte[] value=files.get(name);
            if(value==null||value.length<1||value.length>maximum)throw new IOException("missing or oversized original "+name);
            return value.clone();
        }
    }
    interface ReceiptEdit {void apply(MotoNotesWriteWorkflow.Step step,JSONObject receipt)throws Exception;}
    static final class Fixture {
        final String task=newId(),generation=UUID.randomUUID().toString(),runtime=newId(),run=newId(),request=newId();
        final String auth=hash("authorization"),runtimeSha=hash("runtime"),modelReceipt=hash("model receipt");
        final String body,owner;
        final ProfileTarget target=motoTarget();
        final GeneralAppTaskIntent intent;
        final NotallyWriteWorkflow.Plan plan;
        final MotoNotesWriteWorkflow.Binding binding;
        final MotoNotesWriteWorkflow workflow;
        final GeneralAppNotes.Progress progress;
        final MemorySource source=new MemorySource();
        final TestIO io;
        JSONObject work;Exception failure;
        final ReceiptEdit receiptEdit;
        Fixture(boolean replace,String body,String finalSuffix,String finalTitle)throws Exception {
            this(replace,body,finalSuffix,finalTitle,null);
        }
        Fixture(boolean replace,String body,String finalSuffix,String finalTitle,ReceiptEdit receiptEdit)throws Exception {
            this.receiptEdit=receiptEdit;this.body=body;
            owner="新建笔记，标题为“"+TITLE+"”，正文为“"+body+"”。保存后离开编辑页，再从笔记列表重新打开，逐字核对标题和正文。";
            intent=GeneralAppTaskIntent.parse(owner);
            plan=NotallyWriteWorkflow.Plan.parse(new JSONObject().put("tool","write_note").put("title",TITLE).put("content",body).toString());
            plan.requireOwner(owner);
            binding=new MotoNotesWriteWorkflow.Binding(new Object(),target,task,owner,generation,auth,runtime,runtimeSha,
                    run,modelReceipt,request,10481,7,600000);
            workflow=new MotoNotesWriteWorkflow(binding,plan,1000);
            progress=new GeneralAppNotes.Progress(intent);progress.motoWorkflow=workflow;
            io=new TestIO(this,replace,finalSuffix,finalTitle);
            try{work=workflow.execute(io);}catch(Exception expected){failure=expected;work=workflow.result();}
            work=GeneralAppVerifiedNote.json(work.toString().getBytes(StandardCharsets.UTF_8));
            need(io.terminal!=null&&GeneralAppVerifiedNote.same(work,io.terminal),"actual producer terminal callback");
            if(failure!=null)return;
            TestFrame finalFrame=io.captureFrame();
            JSONObject finalAx=get("observation-"+finalFrame.id+".json");
            need(finalAx.getBoolean("goal_verified"),"real View.result success after retire");
            JSONObject ownerRecord=new JSONObject().put("schema","hepta.general-app-task.v1")
                    .put("task_id",task).put("generation",generation).put("owner",owner).put("owner_sha256",intent.ownerSha256)
                    .put("intent_sha256",intent.sha256).put("target_wire",target.wire()).put("model_profile",ModelProfile.QWEN35_4B.id)
                    .put("compute","npu").put("runtime_generation",runtime).put("runtime_config_sha256",runtimeSha)
                    .put("authorization",new JSONObject().put("authorization_sha256",auth).put("instruction_sha256",intent.ownerSha256));
            put("task-owner.json",ownerRecord);
            JSONObject qwen=new JSONObject().put("schema",GeneralAppQwenNoteProposal.SCHEMA).put("provider","original_qwen_npu_warm_task")
                    .put("task_id",task).put("model_run_id",run).put("runtime_generation",runtime).put("runtime_config_sha256",runtimeSha)
                    .put("model_profile",ModelProfile.QWEN35_4B.id).put("compute","npu").put("context_tokens",8192)
                    .put("proposal_only",true).put("grants_input_authority",false).put("business_success_proven",false)
                    .put("hardware_execution_independently_verified",false).put("app_receipt_sha256",modelReceipt);
            JSONObject proposal=new JSONObject().put("schema","hepta.general-moto-notes-model-binding.v1")
                    .put("binding",binding.evidence()).put("workflow_id",workflow.id).put("model_run_id",run)
                    .put("model_receipt_sha256",modelReceipt).put("raw_model_output",plan.raw).put("raw_model_output_sha256",plan.sha)
                    .put("proposal",plan.evidence()).put("qwen_note_proposal",qwen)
                    .put("external_model_used",false).put("context_observation_used_as_model_input",false)
                    .put("proposal_is_business_success",false).put("serialized_record_grants_authority",false)
                    .put("model_decisions",1).put("child_actor_kind","tool_workflow").put("physical_input_count",0);
            put("moto-notes-plan-"+workflow.id+".json",proposal);put(workName(),work);
            JSONObject cleanup=new JSONObject().put("task_id",task).put("cleanup_known",true).put("process_exit_observed",true)
                    .put("receipt_valid",true).put("exit_code",0);
            JSONObject terminal=new JSONObject().put("schema","hepta.general-app-task-terminal.v1")
                    .put("task_id",task).put("generation",generation).put("owner_sha256",intent.ownerSha256)
                    .put("intent_sha256",intent.sha256).put("target_sha256",target.sha256)
                    .put("model_profile",ModelProfile.QWEN35_4B.id).put("runtime_generation",runtime)
                    .put("goal_verified",true).put("tool_workflow_complete",true).put("cleanup_known",true)
                    .put("cancellation_worker_drained",true).put("visual_capture_drained",true)
                    .put("model_reported_complete",false).put("external_model_used",false).put("cancellation_worker_failed",false)
                    .put("error",JSONObject.NULL).put("physical_input_count",0).put("model_rounds",1)
                    .put("action_attempts",work.getJSONArray("steps").length()).put("model_cleanup",cleanup)
                    .put("moto_notes_tool_workflow",work)
                    .put("steps",new JSONArray().put(new JSONObject().put("actor_kind","tool_workflow").put("model_issued",false).put("workflow",work)))
                    .put("last_observation_id",finalFrame.id).put("last_observation_sha256",sha(source.files.get("observation-"+finalFrame.id+".json")))
                    .put("result_proof",finalAx.getJSONObject("goal_proof"));
            for(String key:Arrays.asList("notally_tool_workflow","calculator_tool_workflow","product_search_tool_workflow","product_detail_tool_workflow","calendar_date_tool"))
                terminal.put(key,JSONObject.NULL);
            terminal(terminal);
        }

        String workName(){return "moto-notes-workflow-"+workflow.id+".json";}
        void put(String name,JSONObject value)throws Exception{source.files.put(name,value.toString().getBytes(StandardCharsets.UTF_8));}
        JSONObject get(String name)throws Exception{return GeneralAppVerifiedNote.json(source.files.get(name));}
        JSONObject terminal()throws Exception{return get("RESULT.json");}
        void terminal(JSONObject value)throws Exception{put("RESULT.json",value);}
        JSONObject finalObservation()throws Exception{return get("observation-"+terminal().getString("last_observation_id")+".json");}
        void finalObservation(JSONObject value)throws Exception {
            JSONObject t=terminal();String name="observation-"+t.getString("last_observation_id")+".json";
            put(name,value);t.put("last_observation_sha256",sha(source.files.get(name))).put("result_proof",value.getJSONObject("goal_proof"));terminal(t);
        }
        void syncWork()throws Exception {
            put(workName(),work);JSONObject t=terminal();
            t.put("moto_notes_tool_workflow",work);t.getJSONArray("steps").getJSONObject(0).put("workflow",work);terminal(t);
            JSONObject o=finalObservation();o.getJSONObject("goal_proof").put("workflow",work);finalObservation(o);
        }
        void changeReceipt(int index,String key,Object value)throws Exception {
            JSONObject receipt=work.getJSONArray("steps").getJSONObject(index).getJSONObject("return");
            receipt.put(key,value);put("attempt-"+receipt.getString("attempt_id")+".result.json",receipt);syncWork();
        }
        void changeFinalBody(String value)throws Exception {
            JSONObject o=finalObservation();o.getJSONArray("nodes").getJSONObject(3).put("text",value);
            o.getJSONObject("goal_proof").put("raw_body",value).put("raw_body_sha256",hash(value));finalObservation(o);
        }
        GeneralAppVerifiedNote read()throws Exception {
            source.lastCount=0;return GeneralAppVerifiedNote.read(task,10481,source);
        }
    }
    static final class TestFrame extends MotoNotesWriteWorkflow.Frame {
        final GeneralAppNotes.View view;
        TestFrame(Fixture f,String id,long begin,long end,boolean home,boolean editor,String title,String body,int matches,GeneralAppNotes.View view){
            super(f.binding,id,view.graph,view.windowSet,41,71,72,"host-owned-token",f.target.fullUid,7,begin,end,
                    home,editor,editor,title,body,matches,home&&matches==1?"n5":null,home&&matches==1?TITLE:null,
                    home&&matches==1?ObservedTargetLabels.project(TITLE):null,editor?"n4":null,editor?"笔记正文":null);
            this.view=view;
        }
        public void close(){}
    }
    static final class TestIO implements MotoNotesWriteWorkflow.IO {
        final Fixture f;final boolean replace;final String suffix,finalTitle;
        long clock=1000;int phase;JSONObject terminal;
        TestIO(Fixture f,boolean replace,String suffix,String finalTitle){this.f=f;this.replace=replace;this.suffix=suffix;this.finalTitle=finalTitle;}
        public long now(){return clock;}
        public void requireCurrent(MotoNotesWriteWorkflow.Binding exact){
            need(exact==f.binding&&clock<f.binding.workDeadline,"same live test binding");
        }
        public void pause(long millis){clock+=millis;}
        public MotoNotesWriteWorkflow.Frame capture(MotoNotesWriteWorkflow.Binding exact)throws Exception{requireCurrent(exact);return captureFrame();}
        TestFrame captureFrame()throws Exception {
            boolean home=phase==0||phase==3,editor=!home;int matches=phase==3?1:0;
            String title=editor?(phase==4&&finalTitle!=null?finalTitle:TITLE):"";
            String body=editor?(phase==1&&replace?extra(f.body):phase==4?f.body+suffix:f.body):"";
            JSONArray nodes=editor?editorNodes(title,body):new JSONArray();
            String graph=hash(nodes.toString()),set=hash(windowSet(f.target).toString()),id=newId();
            GeneralAppNotes.View view=new GeneralAppNotes.View(f.progress,graph,set,f.target.sha256,41);
            view.supported=true;view.home=home;view.editor=editor;view.titleText=title;view.bodyText=body;
            view.titleNode=editor?"n2":null;view.bodyNode=editor?"n4":null;
            for(int i=0;i<nodes.length();i++){JSONObject n=nodes.getJSONObject(i);view.nodes.put(n.getString("id"),n);}
            long start=clock++,end=clock;
            TestFrame frame=new TestFrame(f,id,start,end,home,editor,title,body,matches,view);
            JSONObject raw=observation(f,frame,nodes,view.result());
            f.put("observation-"+id+".json",raw);return frame;
        }
        public void claim(MotoNotesWriteWorkflow.Step step)throws Exception {
            need(step.workflow==f.workflow&&step.source.binding==f.binding,"original workflow child claim");
        }
        public JSONObject dispatch(MotoNotesWriteWorkflow.Step step)throws Exception {
            step.enter(step.source,clock);step.requireEntered(clock);clock++;
            JSONObject receipt=new JSONObject().put("schema","hepta.general-app-action-attempt.v1")
                    .put("attempt_id",UUID.randomUUID().toString()).put("task_id",f.task).put("generation",f.generation)
                    .put("owner_sha256",f.intent.ownerSha256).put("authorization_sha256",f.auth).put("target_sha256",f.target.sha256)
                    .put("model_run_id",f.run).put("parent_model_run_id",f.run).put("model_receipt_sha256",f.modelReceipt)
                    .put("observation_id",step.source.id).put("action",step.action)
                    .put("actor_kind","tool_workflow").put("model_issued",false).put("tool_workflow",step.evidence())
                    .put("accepted",true).put("dispatch_attempted",true).put("physical_input",false).put("replay_allowed",false)
                    .put("requires_human_confirmation",false).put("confirmation_nonce",JSONObject.NULL)
                    .put("display_id",7).put("task_id_android",71).put("graph_sha256",step.source.graph)
                    .put("finished_elapsed_ms",clock);
            if("notes.create".equals(step.action)){
                receipt.put("root_notes_receipt",new JSONObject().put("validated",true).put("saved_note_verified",false));phase=1;
            }else if("type".equals(step.action)){
                receipt.put("node_id",step.node).put("text_sha256",hash(step.value)).put("text_utf8_bytes",step.value.getBytes(StandardCharsets.UTF_8).length)
                        .put("target_continuity","unchanged_complete_graph");
                f.progress.accepted(((TestFrame)step.source).view,new GeneralAppNotes.Meaning("n4",GeneralAppNotes.BODY,"笔记正文","n4","n3","n2"),"type",step.value);phase=2;
            }else if("back".equals(step.action)){phase=3;}
            else {receipt.put("node_id",step.node);phase=4;}
            if(f.receiptEdit!=null)f.receiptEdit.apply(step,receipt);
            f.put("attempt-"+receipt.getString("attempt_id")+".result.json",receipt);clock++;return receipt;
        }
        public void terminal(JSONObject value)throws Exception{terminal=GeneralAppVerifiedNote.json(value.toString().getBytes(StandardCharsets.UTF_8));}
    }

    static JSONObject observation(Fixture f,TestFrame frame,JSONArray nodes,JSONObject proof)throws Exception {
        return new JSONObject().put("schema","hepta.general-app-observation.v1").put("observation_id",frame.id)
                .put("task_id",f.task).put("generation",f.generation).put("owner_sha256",f.intent.ownerSha256)
                .put("authorization_sha256",f.auth).put("target_sha256",f.target.sha256).put("package",f.target.packageName)
                .put("complete",true).put("goal_verified",proof.getBoolean("verified"))
                .put("display_id",7).put("window_id",41).put("task_id_android",71)
                .put("physical_input_count",0).put("observation_alone_grants_input",false)
                .put("started_elapsed_ms",frame.began).put("finished_elapsed_ms",frame.finished)
                .put("graph_sha256",frame.graph).put("window_set_sha256",frame.windowSet)
                .put("window_set",windowSet(f.target))
                .put("window_before",ownership(f,frame.began,frame.finished)).put("window_after",ownership(f,frame.finished,frame.finished))
                .put("nodes",nodes).put("goal_proof",proof);
    }
    static JSONObject ownership(Fixture f,long observed,long finished)throws Exception {
        return new JSONObject().put("schema","hepta.profile-window-ownership.v1").put("generation",f.generation)
                .put("target_identity_sha256",f.target.sha256).put("user_id",10).put("user_serial",10).put("full_uid",f.target.fullUid)
                .put("display_id",7).put("window_id",41).put("task_id",71).put("parent_task_id",72).put("task_token_id","host-owned-token")
                .put("observed_elapsed_ms",observed).put("expires_elapsed_ms",finished+1000)
                .put("serialized_token_is_authority",false).put("grants_action_authority",false);
    }
    static JSONArray windowSet(ProfileTarget target)throws Exception {
        return new JSONArray().put(new JSONObject().put("id",41).put("task",71).put("display",7).put("type",1)
                .put("package",target.packageName).put("root_refreshed",true));
    }
    static JSONObject node(String id,String parent,String path,String kind,String resource,String text,boolean editable,int... actions)throws Exception {
        JSONArray list=new JSONArray();for(int action:actions)list.put(action);
        return new JSONObject().put("id",id).put("parent",parent).put("path",path).put("window",41)
                .put("class",kind).put("resource",resource).put("text",text).put("description","")
                .put("visible",true).put("enabled",true).put("password",false).put("editable",editable)
                .put("showing_hint_text",false).put("actions",list);
    }
    static JSONArray editorNodes(String title,String body)throws Exception {
        return new JSONArray().put(node("n1","","0","android.widget.LinearLayout","","",false))
                .put(node("n2","n1","0/0","android.widget.TextView","com.motorola.stylus:id/title",title,false,16))
                .put(node("n3","n1","0/1","android.webkit.WebView","","NoteEditor",false))
                .put(node("n4","n3","0/1/0","android.widget.EditText","",body,true,2097152));
    }
    static ProfileTarget motoTarget(){
        Map<String,String> apks=new TreeMap<>();apks.put("base",ProfileNotesTarget.BASE_APK_SHA256);
        return new ProfileTarget(profile(),1010001,ProfileTarget.NOTES,"com.motorola.stylus/com.motorola.stylus.MainActivity",1,apks,signers());
    }
    static ProfileTarget otherTarget(){
        Map<String,String> apks=new TreeMap<>();apks.put("base",hash("other APK"));
        return new ProfileTarget(profile(),1010002,ProfileTarget.XIAOMI,"com.xiaomi.shop/com.xiaomi.shop.MainActivity",1,apks,signers());
    }
    static ExplicitProfileTarget notallyTarget(){
        Map<String,String> apks=new TreeMap<>();apks.put("base",hash("Notally APK"));
        return new ExplicitProfileTarget(profile(),1010003,"com.philkes.notallyx","com.philkes.notallyx/com.philkes.notallyx.MainActivity",1,apks,signers());
    }
    static ProfileIdentity profile(){return new ProfileIdentity(10,10,0,ProfileIdentity.MANAGED);}
    static TreeSet<String> signers(){TreeSet<String> result=new TreeSet<>();result.add(hash("HOST fixture signer"));return result;}
    static String newId(){return UUID.randomUUID().toString().replace("-","");}
    static String extra(String body){StringBuilder value=new StringBuilder(body);for(int i=0;i<40;i++)value.append('\n');return value.toString();}
    static String hash(String value){return sha(value.getBytes(StandardCharsets.UTF_8));}
    static String sha(byte[] bytes){return GeneralAppVerifiedNote.sha(bytes);}
}
