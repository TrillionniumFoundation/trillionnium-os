package org.trillionnium.hepta.local;
import android.content.Context;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Production root/directory/write helpers over real HOST POSIX files.
 * Only Android Context and syscall bindings are test fixtures. */
public final class AcceptedEffect252Regression {
    static int assertions,cases;static final JSONArray names=new JSONArray();
    static final String ID="018d1ad4c8314969b28fecc0343aaf7d";
    static Path out;static boolean candidate;static Method writer;static byte[] actual;
    interface Work {void run()throws Exception;}
    static void check(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception {cases++;try{work.run();names.put(name);}catch(Throwable t){throw new AssertionError(name,t);}}
    static String refuse(Work work)throws Exception {try{work.run();throw new AssertionError("expected refusal");}catch(AssertionError e){throw e;}catch(Exception e){assertions++;return e.toString();}}
    static final class App extends Context {
        final File files;App(Path value){files=value.toFile();}
        public Context getApplicationContext(){return this;}
        public File getFilesDir(){return files;}
    }
    static final class Scope {
        final Path base,files,runs,run;final App app;
        Scope(String name,boolean alias)throws Exception {
            base=out.resolve(name);files=base.resolve("real/app/files");runs=files.resolve("runs");run=runs.resolve(ID);
            Files.createDirectories(run);Path path=files;
            if(alias){Path link=base.resolve("android-parent-alias");Files.createSymbolicLink(link,base.resolve("real"));path=link.resolve("app/files");}
            app=new App(path);
        }
        Path receipt(){return run.resolve("accepted-effect.json");}
    }
    static void publish(App app,String id,JSONObject effect)throws Exception {
        if(candidate){try{writer.invoke(null,app,id,effect);}catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw (Exception)t;throw (Error)t;}}
        else MobiMindPrivateFiles.writeNew(new File(new File(new File(app.getFilesDir(),"runs"),id),"accepted-effect.json"),effect.toString().getBytes(StandardCharsets.UTF_8));
    }
    // Keep the actual phone serialization; HOST org.json may reorder fields.
    static JSONObject click(){return new JSONObject(new String(actual,StandardCharsets.UTF_8)){
        @Override public String toString(){return new String(actual,StandardCharsets.UTF_8);}
    };}
    static JSONObject waitEffect(){return new JSONObject().put("action","wait").put("accepted",true).put("phone_input",false);}
    static void exact(Scope s,JSONObject effect)throws Exception {
        byte[] bytes=effect.toString().getBytes(StandardCharsets.UTF_8);publish(s.app,ID,effect);
        MobiMindPrivateFiles.Read saved=MobiMindPrivateFiles.read(s.receipt().toFile(),65536,true);
        check(Arrays.equals(bytes,saved.bytes),"original returned effect serialization exact");saved.unchangedPath();
        if("click".equals(effect.getString("action")))check(Arrays.equals(actual,saved.bytes),"all 1816 actual input bytes preserved");
        Map<String,Object> st=Files.readAttributes(s.receipt(),"unix:mode,nlink",LinkOption.NOFOLLOW_LINKS);
        check((((Number)st.get("mode")).intValue()&0777)==0600&&((Number)st.get("nlink")).longValue()==1,"private single-link new original");
    }
    public static void main(String[] args)throws Exception {
        out=Paths.get(args[0]);Files.createDirectories(out);candidate=Boolean.parseBoolean(args[1]);actual=Files.readAllBytes(Paths.get(args[2]));
        if(candidate)writer=GeneralAppSession.class.getDeclaredMethod("writeAcceptedEffect",Context.class,String.class,JSONObject.class);
        JSONObject original=click();check(original.getBoolean("accepted")&&"click".equals(original.getString("action")),"actual Notes251 accepted click fixture");
        if(!candidate){
            test("251_real_parent_alias_exact_canonical_failure_before_write",()->{Scope s=new Scope("old-alias",true);String why=refuse(()->publish(s.app,ID,click()));check(why.contains("canonical new file required"),"actual first cause");check(!Files.exists(s.receipt()),"no file after canonical rejection");});
            test("251_canonical_input_receipt_still_writes",()->exact(new Scope("old-canonical",false),click()));
        }else{
            test("framework_parent_alias_actual_Notes251_accepted_input_bytes",()->exact(new Scope("input-alias",true),click()));
            test("framework_parent_alias_accepted_wait_bytes",()->exact(new Scope("wait-alias",true),waitEffect()));
            test("canonical_root_existing_path_unchanged",()->exact(new Scope("canonical",false),click()));
            test("files_leaf_symlink_rejected",()->{Scope s=new Scope("files-link",false);Path leaf=s.base.resolve("files-link");Files.createSymbolicLink(leaf,s.files);refuse(()->publish(new App(leaf),ID,click()));check(!Files.exists(s.receipt()),"files symlink writes nothing");});
            test("runs_symlink_outside_rejected",()->{Scope s=new Scope("runs-link",false);Files.delete(s.run);Files.delete(s.runs);Path foreign=s.base.resolve("foreign");Files.createDirectories(foreign.resolve(ID));Files.createSymbolicLink(s.runs,foreign);refuse(()->publish(s.app,ID,click()));check(!Files.exists(foreign.resolve(ID).resolve("accepted-effect.json")),"no outside write");});
            test("run_symlink_outside_rejected",()->{Scope s=new Scope("run-link",false);Files.delete(s.run);Path foreign=s.base.resolve("foreign");Files.createDirectory(foreign);Files.createSymbolicLink(s.run,foreign);refuse(()->publish(s.app,ID,click()));check(!Files.exists(foreign.resolve("accepted-effect.json")),"no outside write");});
            test("leaf_symlink_outside_rejected",()->{Scope s=new Scope("leaf-link",false);Path foreign=s.base.resolve("foreign.json");byte[] marker="unchanged".getBytes(StandardCharsets.UTF_8);Files.write(foreign,marker);Files.createSymbolicLink(s.receipt(),foreign);refuse(()->publish(s.app,ID,click()));check(Arrays.equals(marker,Files.readAllBytes(foreign)),"outside original intact");});
            test("exclusive_create_does_not_overwrite_original",()->{Scope s=new Scope("existing",true);exact(s,click());byte[] first=Files.readAllBytes(s.receipt());refuse(()->publish(s.app,ID,waitEffect()));check(Arrays.equals(first,Files.readAllBytes(s.receipt())),"first returned original not overwritten");});
            test("missing_original_run_is_not_created",()->{Scope s=new Scope("missing",true);Files.delete(s.run);refuse(()->publish(s.app,ID,click()));check(!Files.exists(s.run),"no invented run directory");});
            test("model_run_path_traversal_rejected",()->{Scope s=new Scope("invalid",true);for(String id:Arrays.asList("../outside","/tmp/outside",ID+"/child","",null))refuse(()->publish(s.app,id,click()));check(!Files.exists(s.receipt()),"no invalid-id write");});
        }
        JSONObject origins=new JSONObject();for(Class<?> c:new Class<?>[]{GeneralAppSession.class,RuntimeConfigTransaction.class,MobiMindPrivateFiles.class})origins.put(c.getName(),c.getProtectionDomain().getCodeSource().getLocation().toURI().toString());
        JSONObject result=new JSONObject().put("schema","hepta252.accepted-effect-posix-regression.v1").put("passed",true).put("candidate",candidate)
                .put("cases",cases).put("assertions",assertions).put("case_names",names).put("production_origins",origins)
                .put("actual_notes251_input_sha256",org.trillionnium.hepta.background.GeneralAppContract.sha(actual))
                .put("real_HOST_POSIX_syscalls",true).put("Android_framework_only_shim",true).put("phone_operations",0).put("model_executions",0)
                .put("fixture_scope_not_phone_authority",true).put("business_success_claimed",false);
        Files.write(out.resolve("RESULT.json"),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
    }
}
