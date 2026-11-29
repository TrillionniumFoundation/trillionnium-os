package org.trillionnium.hepta.local;

import android.content.Context;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Real adapter, private file checks and exact lease; no model/Android child launch. */
public final class Mobi047AdapterHostTest {
    private static final String TASK="11111111111111111111111111111111",OTHER="22222222222222222222222222222222";
    private static final String OWNER="请在后台写备忘录：明天带伞。",PACKAGE="com.example.notes";
    private static Path root;private static int assertions;
    private static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    private interface Work {void run()throws Exception;}
    private static void check(boolean value,String reason){assertions++;if(!value)throw new AssertionError(reason);}
    private static void rejects(Work work)throws Exception{boolean refused=false;try{work.run();}catch(IllegalArgumentException|IllegalStateException expected){refused=true;}check(refused,"expected refusal");}
    private static void test(String name,Work work)throws Exception{
        Map<String,Object> row=new LinkedHashMap<String,Object>();row.put("name",name);int before=assertions;
        try{work.run();row.put("passed",true);}finally{row.put("assertions",assertions-before);cases.add(row);}
    }
    private static Object get(Object target,String name)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}
    private static final class Manual extends AbstractExecutorService {
        final Queue<Runnable> work=new ArrayDeque<Runnable>();boolean stopped,reject;
        @Override public synchronized void execute(Runnable next){if(stopped||reject)throw new java.util.concurrent.RejectedExecutionException("synthetic queue refusal");work.add(next);notifyAll();}
        synchronized Runnable take()throws Exception{long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);while(work.isEmpty()&&System.nanoTime()<end)wait(5);
            if(work.isEmpty())throw new AssertionError("expected exact original queued work");return work.remove();}
        synchronized int size(){return work.size();}
        @Override public synchronized void shutdown(){stopped=true;}
        @Override public synchronized List<Runnable> shutdownNow(){stopped=true;List<Runnable> pending=new ArrayList<Runnable>(work);work.clear();return pending;}
        @Override public synchronized boolean isShutdown(){return stopped;}
        @Override public synchronized boolean isTerminated(){return stopped&&work.isEmpty();}
        @Override public boolean awaitTermination(long n,TimeUnit unit){return isTerminated();}
    }
    private static final class Callback implements LocalInference.Callback {
        int successes,failures;boolean known;String error;
        @Override public void onSuccess(String text,String run){successes++;}
        @Override public void onFailure(String message,boolean cleanup){failures++;known=cleanup;error=message;}
    }
    private static final class Environment implements AutoCloseable {
        final File files;final Context context;final Manual executor=new Manual();
        final LocalModelEngine engine;final Mobi047InferenceAdapter adapter;
        Environment(String name)throws Exception{
            LocalModelEngine.fixtureReset();OwnedGenerationScope.reset();android.system.Os.failFsyncPath=null;
            files=root.resolve(name).toFile();Files.createDirectories(files.toPath());context=new Context(files);
            engine=new LocalModelEngine(context,new LocalRuntimeConfig(ModelProfile.MOBI047_35B,"npu",8192,4,false),executor);
            adapter=new Mobi047InferenceAdapter(context,engine);
        }
        Object task()throws Exception{return get(adapter,"task");}
        File directory()throws Exception{return (File)get(task(),"directory");}
        LocalInference.TaskCleanup finish()throws Exception{
            FutureTask<LocalInference.TaskCleanup> future=new FutureTask<LocalInference.TaskCleanup>(()->adapter.endTask(TASK));
            Thread thread=new Thread(future,"mobi047-host-finish");thread.start();executor.take().run();
            LocalInference.TaskCleanup result=future.get(3,TimeUnit.SECONDS);thread.join(1000);check(!thread.isAlive(),"bounded finisher returned");return result;
        }
        @Override public void close(){
            android.system.Os.failFsyncPath=null;
            try{engine.fixtureAwaitCancel();}catch(Exception failure){Thread.currentThread().interrupt();throw new IllegalStateException("host cancellation queue did not drain",failure);}
            engine.close();executor.shutdownNow();LocalModelEngine.fixtureReset();
        }
    }
    private static LocalInference.CurrentObservation observation(final boolean current){
        byte[] owner=OWNER.getBytes(StandardCharsets.UTF_8);
        return new LocalInference.CurrentObservation(TASK,Mobi047Contract.hash(owner),"original-ax","background-generation",PACKAGE,789,
                android.os.SystemClock.elapsedRealtime()+120000,"{\"actual_host_fixture\":true}".getBytes(StandardCharsets.UTF_8),owner,
                new LocalInference.Currentness(){public void requireCurrent(){if(!current)throw new IllegalStateException("retired original task");}});
    }
    /** Explicit host fixture: original absolute task end already passed. */
    private static LocalInference.CurrentObservation expiredObservation(){
        byte[] owner=OWNER.getBytes(StandardCharsets.UTF_8);
        return new LocalInference.CurrentObservation(TASK,Mobi047Contract.hash(owner),"original-ax","background-generation",PACKAGE,789,
                1L,"{\"actual_host_fixture\":true}".getBytes(StandardCharsets.UTF_8),owner,
                new LocalInference.Currentness(){public void requireCurrent(){}});
    }
    private static DecisionGrammar grammar(){return new DecisionGrammar(TASK,OWNER,"original-ax",PACKAGE);}
    private static String prompt(){StringBuilder b=new StringBuilder();for(int i=0;i<5000;i++)b.append(" token");return b.toString();}

    private static IllegalStateException admissionRefused(Work work)throws Exception{
        try{work.run();throw new AssertionError("expected original admission refusal");}
        catch(IllegalStateException expected){
            check("Mobi request admission refused".equals(expected.getMessage()),"generic UI failure unchanged");
            check(expected.getCause()!=null,"original cause retained");return expected;
        }
    }
    private static File admissionPath(Environment e)throws Exception{
        return new File((File)get(e.task(),"taskDirectory"),"mobi047-admission-refusal.json");
    }
    private static JSONObject admission(Environment e,String stage,LocalInference.CurrentObservation original)throws Exception{
        JSONObject row=new JSONObject(new String(Files.readAllBytes(admissionPath(e).toPath()),StandardCharsets.UTF_8));
        check("hepta.mobi047.request-admission-refusal.v1".equals(row.getString("schema")),"separate diagnostic schema");
        check(stage.equals(row.getString("stage")),"exact failing admission stage");
        check(TASK.equals(row.getString("task_id"))&&original.taskId.equals(row.getString("proposed_task_id")),"actual/proposed task retained");
        check(original.observationId.equals(row.getString("proposed_observation_id"))
                &&original.observationSha256.equals(row.getString("proposed_observation_sha256")),"original observation never rewritten");
        check(original.ownerSha256.equals(row.getString("proposed_owner_sha256"))
                &&original.displayLeaseSha256.equals(row.getString("proposed_display_lease_sha256")),"original owner/display evidence retained");
        check(original.taskDeadlineElapsedMillis==row.getLong("proposed_task_deadline_elapsed_ms"),"original deadline unchanged");
        check(row.getBoolean("task_failed_after_refusal")&&row.getBoolean("lease_cancelled_after_refusal"),"original failure/cancel occurred first");
        check(row.getBoolean("diagnostics_only")&&!row.getBoolean("new_request_submitted")
                &&!row.getBoolean("native_request_receipt")&&!row.getBoolean("action_authorized")
                &&!row.getBoolean("native_inference_verified")&&!row.getBoolean("business_completion_verified")
                &&!row.getBoolean("automatic_retry")&&!row.getBoolean("historical_failures_reclassified"),"diagnostic never acquires authority");
        return row;
    }
    private static JSONObject admissionTerminal(Environment e,boolean unchanged)throws Exception{
        return admissionTerminal(e,unchanged,true);
    }
    private static JSONObject admissionTerminal(Environment e,boolean unchanged,boolean originalCleanupKnown)throws Exception{
        File directory=e.directory();LocalInference.TaskCleanup cleanup=e.finish();
        check(cleanup.cleanupKnown==originalCleanupKnown&&!cleanup.processStarted&&!cleanup.receiptValid,"diagnostic preserves original no-worker cleanup/success");
        JSONObject terminal=new JSONObject(new String(Files.readAllBytes(new File(directory,"mobi047-task-terminal.json").toPath()),StandardCharsets.UTF_8));
        JSONObject ref=terminal.getJSONObject("request_admission_refusal");
        check(ref.getBoolean("publication_attempted")&&ref.getBoolean("diagnostics_only")
                &&ref.getBoolean("receipt_unchanged")==unchanged,"terminal truthfully reports diagnostic publication");
        check(!ref.getBoolean("controls_native_contract_validity")&&!ref.getBoolean("controls_cleanup_known"),"diagnostic not a cleanup predicate");
        if(unchanged){
            JSONObject file=ref.getJSONObject("receipt");byte[] raw=Files.readAllBytes(Paths.get(file.getString("path")));
            check(file.getLong("bytes")==raw.length&&file.getString("sha256").equals(Mobi047Contract.hash(raw)),"terminal pins full durable diagnostic");
        }else check(ref.isNull("receipt"),"failed or changed evidence never gains a pinned receipt");
        return ref;
    }
    private static LocalInference.CurrentObservation failingObservation(final Exception failure){
        byte[] owner=OWNER.getBytes(StandardCharsets.UTF_8);
        return new LocalInference.CurrentObservation(TASK,Mobi047Contract.hash(owner),"original-ax","background-generation",PACKAGE,789,
                android.os.SystemClock.elapsedRealtime()+120000,"{\"actual_host_fixture\":true}".getBytes(StandardCharsets.UTF_8),owner,()->{throw failure;});
    }

    public static void main(String[] args)throws Exception{
        root=Paths.get(args[0]);Files.createDirectories(root);
        try{
            test("original_slot_and_foreign_task_refusal",()->{try(Environment e=new Environment("slot")){
                e.adapter.beginTask(TASK);check(e.engine.isBusy(),"begin reserves original global slot");
                rejects(()->e.adapter.beginTask(TASK));rejects(()->new Mobi047InferenceAdapter(e.context,e.engine).beginTask(OTHER));
                rejects(()->e.adapter.endTask(OTHER));check(e.engine.isBusy(),"foreign cleanup cannot release slot");
                LocalInference.TaskCleanup c=e.finish();check(c.cleanupKnown&&!c.processStarted&&!c.receiptValid&&!e.engine.isBusy(),"empty closure is clean but no model proof");
            }});
            test("canonical_generation_terminal_and_idempotent_finish",()->{try(Environment e=new Environment("terminal")){
                e.adapter.beginTask(TASK);String logical=((LocalModelEngine.TaskExternalLease)get(e.task(),"lease")).generation();
                LocalInference.TaskCleanup c=e.finish();File terminal=new File(new File(new File(e.files,"runs"),c.generation),"mobi047-task-terminal.json");
                byte[] raw=Files.readAllBytes(terminal.toPath());JSONObject body=new JSONObject(new String(raw,StandardCharsets.UTF_8));
                check(c.receiptSha256.equals(Mobi047Contract.hash(raw)),"cleanup SHA identifies actual child-generation terminal");
                check(logical.equals(body.getString("logical_task_generation"))&&!logical.equals(c.generation),"logical and actual child identities stay distinct");
                check(e.adapter.endTask(TASK)==c,"same captured task returns same immutable terminal");
                check(OTHER.equals(e.adapter.endTask(OTHER).taskId)&&!e.adapter.endTask(OTHER).processStarted,"old terminal never relabelled as another task");
            }});
            test("cancel_before_launch_remains_unqualified",()->{try(Environment e=new Environment("cancel")){
                e.adapter.beginTask(TASK);e.adapter.cancelTask();LocalInference.TaskCleanup c=e.finish();
                check(c.cleanupKnown&&!c.processStarted&&!c.receiptValid,"cancel without child never claims model success");
                check(OwnedGenerationScope.cleanupCalls==0,"no simulated helper called for never-started child");
            }});
            test("unbound_generate_has_no_queue_or_child",()->{try(Environment e=new Environment("unbound")){
                e.adapter.beginTask(TASK);rejects(()->e.adapter.generate("original","system",null,grammar(),256,1000,new Callback()));
                check(e.executor.size()==0&&get(e.task(),"process")==null,"ordinary unbound entry cannot launch Mobi");e.finish();
            }});
            test("retired_observation_refuses_before_submission",()->{try(Environment e=new Environment("retired")){
                e.adapter.beginTask(TASK);rejects(()->e.adapter.generateBound(prompt(),"system",observation(false),grammar(),256,1000,new Callback()));
                check(e.executor.size()==0&&get(e.task(),"process")==null,"live ownership refusal writes no native RUN");e.finish();
            }});
            test("missing_bundle_preserves_full_original_prompt_and_slot",()->{try(Environment e=new Environment("assets")){
                e.adapter.beginTask(TASK);Callback callback=new Callback();String original=prompt();
                e.adapter.generateBound(original,"system",observation(true),grammar(),256,1000,callback);e.executor.take().run();
                check(callback.failures==1&&callback.successes==0&&callback.known,"actual missing private model fails before ProcessBuilder");
                check(e.engine.isBusy()&&get(e.task(),"process")==null,"failure retains original task slot until terminal");
                File requests=new File(e.directory(),"requests");File[] dirs=requests.listFiles();check(dirs!=null&&dirs.length==1,"one original request directory");
                check(original.equals(new String(Files.readAllBytes(new File(dirs[0],"prompt.txt").toPath()),StandardCharsets.UTF_8)),"complete original prompt is byte-identical");
                check(!e.finish().receiptValid,"prelaunch failure is never successful inference");
            }});
            test("overlap_cancels_without_second_submission",()->{try(Environment e=new Environment("overlap")){
                e.adapter.beginTask(TASK);Callback callback=new Callback();LocalInference.CurrentObservation view=observation(true);
                e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,callback);
                rejects(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                check(e.executor.size()==1,"second request never queued");e.executor.take().run();
                check(callback.successes==0&&get(e.task(),"process")==null,"original queued work observes cancellation before child");e.finish();
            }});
            test("executor_refusal_clears_round_but_keeps_task_owned",()->{try(Environment e=new Environment("queue")){
                e.adapter.beginTask(TASK);e.executor.reject=true;Callback callback=new Callback();
                e.adapter.generateBound(prompt(),"system",observation(true),grammar(),256,1000,callback);
                check(callback.failures==1&&callback.successes==0&&e.engine.isBusy(),"submission refusal does not release task");
                check(get(e.task(),"current")==null&&e.executor.size()==0,"no phantom pending execution remains");
                e.executor.reject=false;check(e.finish().cleanupKnown,"original finisher can prove never-started request");
            }});
            test("worker_terminal_fsync_failure_retains_original_slot",()->{try(Environment e=new Environment("worker-fsync")){
                e.adapter.beginTask(TASK);android.system.Os.failFsyncPath=new File(e.directory(),"mobi047-worker-terminal.json").getPath();
                LocalInference.TaskCleanup c=e.finish();check(!c.cleanupKnown&&!c.receiptValid&&e.engine.isBusy(),"undurable worker terminal cannot release slot");
                android.system.Os.failFsyncPath=null;check(e.adapter.endTask(TASK)==c&&e.engine.isBusy(),"repeat finish cannot convert unknown terminal to success");
            }});
            test("aggregate_terminal_fsync_failure_retains_original_slot",()->{try(Environment e=new Environment("aggregate-fsync")){
                e.adapter.beginTask(TASK);android.system.Os.failFsyncPath=new File(e.directory(),"mobi047-task-terminal.json").getPath();
                LocalInference.TaskCleanup c=e.finish();check(!c.cleanupKnown&&!c.receiptValid&&e.engine.isBusy(),"aggregate publication failure retains exact task");
            }});
            test("changed_original_pending_refuses_cleanup_publication",()->{try(Environment e=new Environment("pending")){
                e.adapter.beginTask(TASK);File logical=(File)get(e.task(),"taskDirectory");
                Files.write(new File(logical,"mobi047-task-pending.json").toPath(),"{}".getBytes(StandardCharsets.UTF_8));
                LocalInference.TaskCleanup c=e.finish();check(!c.cleanupKnown&&e.engine.isBusy(),"changed original task identity never publishes releasable aggregate");
            }});

            test("admission_diagnostic_currentness_preserves_nested_original_cause",()->{try(Environment e=new Environment("diag-current")){
                e.adapter.beginTask(TASK);Exception original=new java.io.IOException("exact source failure",new IllegalStateException("original inner reason"));
                LocalInference.CurrentObservation view=failingObservation(original);
                IllegalStateException thrown=admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                check(thrown.getCause()==original,"diagnostic never replaces original exception object");
                JSONObject row=admission(e,"current_observation",view);
                org.json.JSONArray chain=row.getJSONObject("exception").getJSONArray("causes");
                check(chain.length()==2&&"java.io.IOException".equals(chain.getJSONObject(0).getString("class"))
                        &&"exact source failure".equals(chain.getJSONObject(0).getString("message"))
                        &&"original inner reason".equals(chain.getJSONObject(1).getString("message")),"original nested reason persisted");
                check(row.isNull("deadline_check_elapsed_ms")&&row.isNull("remaining_at_deadline_check_ms"),"deadline not guessed for earlier stage");
                check(e.executor.size()==0&&get(e.task(),"process")==null,"no executor/native side effect");admissionTerminal(e,true);
            }});
            test("admission_diagnostic_owner_binding_failure_is_not_timeout",()->{try(Environment e=new Environment("diag-owner")){
                e.adapter.beginTask(TASK);LocalInference.CurrentObservation view=observation(true);
                admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,new DecisionGrammar(TASK,OWNER+"改变","original-ax",PACKAGE),256,1000,new Callback()));
                JSONObject row=admission(e,"original_binding",view);
                check(row.getJSONObject("exception").getJSONArray("causes").getJSONObject(0).getString("message")
                        .equals("original owner, observation or grammar binding differs"),"binding reason retained verbatim");
                check(row.isNull("deadline_check_elapsed_ms")&&row.isNull("remaining_at_deadline_check_ms"),"binding failure cannot masquerade as deadline failure");
                check(e.executor.size()==0,"failed binding never submitted");admissionTerminal(e,true);
            }});
            test("admission_diagnostic_deadline_records_the_actual_exhausted_task_check",()->{try(Environment e=new Environment("diag-deadline")){
                e.adapter.beginTask(TASK);LocalInference.CurrentObservation view=expiredObservation();
                admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,240000,new Callback()));
                JSONObject row=admission(e,"original_task_deadline",view);long checked=row.getLong("deadline_check_elapsed_ms");
                check(checked>0&&row.getLong("remaining_at_deadline_check_ms")==view.taskDeadlineElapsedMillis-checked,"exact one clock sample retained");
                check(row.getLong("request_timeout_ms")==240000&&row.getLong("remaining_at_deadline_check_ms")<=0,"expired immutable task budget and original caller timeout retained");
                check(row.getJSONObject("exception").getJSONArray("causes").getJSONObject(0).getString("message")
                        .equals("original task budget exhausted before request admission"),"actual deadline cause retained");
                check(e.executor.size()==0,"deadline refusal never submitted");admissionTerminal(e,true);
            }});
            test("admission_diagnostic_overlap_is_once_only_without_second_round",()->{try(Environment e=new Environment("diag-overlap")){
                e.adapter.beginTask(TASK);LocalInference.CurrentObservation view=observation(true);Callback callback=new Callback();
                e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,callback);
                String first=(String)get(get(e.task(),"current"),"id");
                admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                JSONObject row=admission(e,"task_state",view);
                check(row.getInt("existing_round_count")==1&&first.equals(row.getString("existing_current_request_id")),"existing request is only a locator");
                byte[] initial=Files.readAllBytes(admissionPath(e).toPath());
                admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                check(java.util.Arrays.equals(initial,Files.readAllBytes(admissionPath(e).toPath())),"later refused call never overwrites first diagnostic");
                check(e.executor.size()==1,"no second or retry work");e.executor.take().run();
                check(callback.successes==0&&get(e.task(),"process")==null,"original queued call observes cancellation");admissionTerminal(e,true,false);
            }});
            test("admission_diagnostic_message_bound_retains_full_utf8_identity",()->{try(Environment e=new Environment("diag-message")){
                StringBuilder message=new StringBuilder();for(int i=0;i<520;i++)message.append("\ud83d\ude42");
                Exception original=new java.io.IOException(message.toString());LocalInference.CurrentObservation view=failingObservation(original);
                e.adapter.beginTask(TASK);admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                JSONObject cause=admission(e,"current_observation",view).getJSONObject("exception").getJSONArray("causes").getJSONObject(0);
                String retained=cause.getString("message");byte[] raw=message.toString().getBytes(StandardCharsets.UTF_8);
                check(retained.codePointCount(0,retained.length())==512&&cause.getBoolean("message_truncated"),"Unicode truncation preserves complete codepoints");
                check(cause.getInt("message_utf8_bytes")==raw.length&&cause.getString("message_sha256").equals(Mobi047Contract.hash(raw)),"full original message identity remains auditable");
                admissionTerminal(e,true);
            }});
            test("admission_diagnostic_cyclic_cause_is_bounded_and_explicit",()->{try(Environment e=new Environment("diag-cycle")){
                Exception first=new java.io.IOException((String)null),second=new IllegalStateException("cycle");first.initCause(second);second.initCause(first);
                LocalInference.CurrentObservation view=failingObservation(first);e.adapter.beginTask(TASK);
                admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                JSONObject cause=admission(e,"current_observation",view).getJSONObject("exception");
                check(cause.getJSONArray("causes").length()==2&&cause.getBoolean("cause_cycle_detected")
                        &&!cause.getBoolean("cause_chain_complete")&&cause.getJSONArray("causes").getJSONObject(0).isNull("message"),"cycle/null reason not fabricated");
                admissionTerminal(e,true);
            }});
            test("admission_diagnostic_fsync_failure_keeps_original_failure_and_cleanup",()->{try(Environment e=new Environment("diag-fsync")){
                e.adapter.beginTask(TASK);android.system.Os.failFsyncPath=admissionPath(e).getPath();
                Exception original=new java.io.IOException("original before write");LocalInference.CurrentObservation view=failingObservation(original);
                IllegalStateException thrown=admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                check(thrown.getCause()==original&&original.getSuppressed().length==1,"publication error only supplements original cause");
                check(e.executor.size()==0,"failed diagnostic cannot submit work");android.system.Os.failFsyncPath=null;
                check(!admissionTerminal(e,false).isNull("publication_failure"),"durable terminal reports diagnostic publication failure");
            }});
            test("admission_diagnostic_existing_path_never_overwrites_other_bytes",()->{try(Environment e=new Environment("diag-existing")){
                e.adapter.beginTask(TASK);byte[] original="existing private evidence".getBytes(StandardCharsets.UTF_8);
                Files.write(admissionPath(e).toPath(),original);
                admissionRefused(()->e.adapter.generateBound(prompt(),"system",observation(false),grammar(),256,1000,new Callback()));
                check(java.util.Arrays.equals(original,Files.readAllBytes(admissionPath(e).toPath())),"create-only path is never overwritten");
                check(!admissionTerminal(e,false).isNull("publication_failure"),"collision reported without borrowing existing file");
            }});
            test("admission_diagnostic_later_drift_is_rejected_without_changing_cleanup",()->{try(Environment e=new Environment("diag-drift")){
                e.adapter.beginTask(TASK);LocalInference.CurrentObservation view=observation(false);
                admissionRefused(()->e.adapter.generateBound(prompt(),"system",view,grammar(),256,1000,new Callback()));
                admission(e,"current_observation",view);Files.write(admissionPath(e).toPath(),"{}".getBytes(StandardCharsets.UTF_8));
                check(!admissionTerminal(e,false).isNull("verification_failure"),"full original diagnostic re-read rejects drift");
            }});
            test("admission_diagnostic_does_not_relabel_precondition_errors",()->{try(Environment e=new Environment("diag-precondition")){
                e.adapter.beginTask(TASK);
                rejects(()->e.adapter.generateBound(prompt(),"system",observation(true),grammar(),257,1000,new Callback()));
                check(!admissionPath(e).exists()&&!((Boolean)get(e.task(),"failed")).booleanValue()&&e.executor.size()==0,
                        "existing precondition outside admission keeps original semantics");e.finish();
            }});

            test("physical_and_cover_observations_are_rejected",()->{
                byte[] owner=OWNER.getBytes(StandardCharsets.UTF_8);for(int display:new int[]{0,1})rejects(()->new LocalInference.CurrentObservation(TASK,
                    Mobi047Contract.hash(owner),"ax","generation",PACKAGE,display,1,new byte[]{1},owner,()->{}));
            });
        }finally{LocalModelEngine.fixtureShutdownCancellation();}
        Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("all_pass",true);report.put("assertions",assertions);report.put("cases",cases);
        report.put("phone_operations",0);report.put("native_model_executed",false);report.put("native_process_launched",false);report.put("kernel_generation_absence_proven",false);
        Files.write(Paths.get(args[1]),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));
        System.out.println("Mobi047AdapterHostTest PASS "+cases.size()+" cases / "+assertions+" assertions; host fixtures only; no native child launched");
    }
}
