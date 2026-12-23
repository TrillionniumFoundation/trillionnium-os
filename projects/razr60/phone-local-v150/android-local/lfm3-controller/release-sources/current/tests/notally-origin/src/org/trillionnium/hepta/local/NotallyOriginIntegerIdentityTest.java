package org.trillionnium.hepta.local;

import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppBudget;
import org.trillionnium.hepta.background.GeneralAppTaskIntent;

/** Host fixtures invoke the actual requireEdit path. No Android, model, or input runs.
 * Reflection only constructs the already-returned origin for this guard regression;
 * these fixtures do not establish live input authority or business success. */
public final class NotallyOriginIntegerIdentityTest {
    private static final String TASK="0123456789abcdef0123456789abcdef";
    private static final String GENERATION="01234567-89ab-4cde-8fab-0123456789ab";
    private static final String TOKEN="12345678-9abc-4def-8abc-123456789abc";
    private static int checks;
    interface Check { void run() throws Exception; }
    static String hash(char c){char[] a=new char[64];Arrays.fill(a,c);return new String(a);}
    static void pass(String name,Check c)throws Exception{c.run();checks++;System.out.println("PASS "+name);}
    static void refuse(String name,String code,Check c)throws Exception{
        try{c.run();}catch(Exception e){
            if(code!=null&&!code.equals(e.getMessage()))throw new AssertionError(name+": "+e,e);
            checks++;System.out.println("PASS "+name+" refused="+e.getMessage());return;
        }
        throw new AssertionError(name+": changed identity accepted");
    }
    static final class Fixture {
        final Object run=new Object();
        final GeneralAppNotes.Progress progress;
        final GeneralAppNotes.View view;
        final GeneralAppNotallyEditOrigin origin;
        final JSONObject current;
        final ActionDecision action;
        Fixture(long serial)throws Exception{
            String owner="在NotallyX中新建一条笔记，标题为“本地数值测试”，正文为“核对原始任务身份”。保存后返回笔记列表，重新打开这条笔记并核对标题和正文。";
            GeneralAppTaskIntent intent=GeneralAppTaskIntent.parse(owner,GeneralAppBudget.STANDARD);
            progress=new GeneralAppNotes.Progress(intent);
            if(!progress.exactTask())throw new AssertionError("fixture owner fields did not parse");
            progress.created=true;progress.newEditorObserved=true;progress.createGraph=hash('a');
            JSONObject owned=new JSONObject().put("schema","hepta.profile-window-ownership.v1")
                .put("source","observed_accessibility_task_id_and_fresh_privileged_leaf")
                .put("generation",GENERATION).put("target_identity_sha256",hash('b')).put("task_token_id",TOKEN)
                .put("display_id",119).put("window_id",379).put("task_id",3579).put("parent_task_id",284)
                .put("user_id",10).put("user_serial",serial).put("full_uid",1010490)
                .put("serialized_token_is_authority",false).put("grants_action_authority",false);
            JSONObject returned=new JSONObject().put("target_sha256",hash('b')).put("owner_sha256",intent.ownerSha256)
                .put("attempt_id",GENERATION).put("model_run_id",TASK).put("observation_id",TASK)
                .put("fresh_observation_id",TASK).put("graph_sha256",hash('a')).put("source_window_set_sha256",hash('c'))
                .put("display_id",119).put("task_id_android",3579).put("window_id",379).put("window_ownership",owned);
            Constructor<GeneralAppNotallyEditOrigin> ctor=GeneralAppNotallyEditOrigin.class.getDeclaredConstructor(
                Object.class,GeneralAppNotes.Progress.class,String.class,String.class,String.class,String.class,JSONObject.class);
            ctor.setAccessible(true);
            origin=ctor.newInstance(run,progress,TASK,GENERATION,hash('d'),TASK,returned);
            progress.ordinaryNotallyCreate=origin;
            view=new GeneralAppNotes.View(progress,hash('e'),hash('f'),hash('b'),380);
            view.supported=true;view.notally=true;view.editor=true;
            view.meanings.put("n1",new GeneralAppNotes.Meaning("n1",GeneralAppNotes.TITLE_VALUE,"笔记标题","n1"));
            current=new JSONObject(owned.toString()).put("window_id",380).put("user_serial",serial);
            action=ActionDecision.parse(new JSONObject().put("action","type").put("observation_id",TASK)
                .put("package","com.philkes.notallyx").put("node_id","n1").put("node_label","笔记标题")
                .put("text",progress.title).toString(),ActionDecision.GENERAL_APP_ACTION_SCHEMA);
        }
        void check()throws Exception{origin.requireEdit(run,progress,TASK,GENERATION,hash('d'),TASK,view,action,current);}
    }
    public static void main(String[] args)throws Exception{
        boolean baseline=args.length==1&&"baseline".equals(args[0]);
        Fixture small=new Fixture(10L);
        Object reparsed=new JSONObject(small.current.toString()).get("user_serial");
        if(!(reparsed instanceof Integer)||!(small.current.get("user_serial") instanceof Long))
            throw new AssertionError("JSON fixture does not reproduce Integer/Long representation");
        System.out.println("REPRESENTATION original="+reparsed.getClass().getSimpleName()+" current="+small.current.get("user_serial").getClass().getSimpleName());
        if(baseline){
            refuse("actual521 small Long serial falsely refused","GENERAL_NOTALLY_ORDINARY_ORIGIN_ORIGINAL_LEAF_CHANGED",small::check);
            Fixture parsed=new Fixture(10L);parsed.current.put("user_serial",10);
            pass("actual521 same Integer accepted",parsed::check);
            pass("actual521 large Long serial accepted",new Fixture(4294967306L)::check);
            System.out.println("RESULT baseline_bug_reproduced=true checks="+checks+" phone_operations=0");return;
        }
        pass("small Long serial after JSON round trip",small::check);
        Fixture parsed=new Fixture(10L);parsed.current.put("user_serial",10);
        pass("same Integer serial",parsed::check);
        pass("large Long serial preserved",new Fixture(4294967306L)::check);
        String[] numbers={"display_id","task_id","parent_task_id","user_id","user_serial","full_uid"};
        for(String key:numbers){
            Fixture f=new Fixture(10L);f.current.put(key,Long.valueOf(f.current.getLong(key)));
            pass("equal integral value "+key,f::check);
            Fixture changed=new Fixture(10L);changed.current.put(key,changed.current.getLong(key)+1L);
            refuse("changed "+key,null,changed::check);
        }
        Object[] invalid={"10",Double.valueOf(10.0),Float.valueOf(10.0f),new BigDecimal("10"),new BigInteger("10"),Boolean.TRUE,JSONObject.NULL};
        for(Object value:invalid){
            Fixture f=new Fixture(10L);f.current.put("user_serial",value);
            refuse("non-integral representation "+value.getClass().getSimpleName(),null,f::check);
        }
        Fixture absent=new Fixture(10L);absent.current.remove("user_serial");refuse("missing serial",null,absent::check);
        Fixture high=new Fixture(4294967306L);high.current.put("user_serial",10L);refuse("serial must not truncate to int",null,high::check);
        Fixture wrapped=new Fixture(10L);wrapped.current.put("display_id",4294967415L);refuse("display must not wrap to int",null,wrapped::check);
        for(String key:new String[]{"generation","target_identity_sha256","task_token_id"}){
            Fixture f=new Fixture(10L);f.current.put(key,"target_identity_sha256".equals(key)?hash('1'):"23456789-abcd-4efa-8bcd-23456789abcd");
            refuse("changed "+key,null,f::check);
        }
        Fixture sameRun=new Fixture(10L);
        refuse("different live run","GENERAL_NOTALLY_ORDINARY_ORIGIN_SAME_LIVE_RUN_REQUIRED",()->sameRun.origin.requireEdit(
            new Object(),sameRun.progress,TASK,GENERATION,hash('d'),TASK,sameRun.view,sameRun.action,sameRun.current));
        Fixture field=new Fixture(10L);field.progress.titleTyped=true;refuse("already accepted field","GENERAL_NOTALLY_ORDINARY_ORIGIN_FIELD_ALREADY_ACCEPTED",field::check);
        Fixture left=new Fixture(10L);left.progress.leftEditor=true;refuse("left editor","GENERAL_NOTALLY_ORDINARY_ORIGIN_SAME_NEW_EDITOR_REQUIRED",left::check);
        Fixture main=new Fixture(10L);main.current.put("display_id",0);refuse("physical display",null,main::check);
        Fixture personal=new Fixture(10L);personal.current.put("user_id",0).put("full_uid",10490);refuse("personal profile",null,personal::check);
        System.out.println("RESULT patched=true checks="+checks+" phone_operations=0 android_operations=0 model_operations=0");
    }
}
