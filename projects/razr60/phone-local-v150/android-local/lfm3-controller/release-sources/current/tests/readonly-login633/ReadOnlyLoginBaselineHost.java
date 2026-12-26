package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.GeneralAppTarget;

/** Actual632 policy replay; the known wrong-field allowance is the baseline,
 * not a claim that the Android operation is executed by this HOST harness. */
public final class ReadOnlyLoginBaselineHost {
    static int checks;
    static void need(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static JSONObject load(Path root,String name)throws Exception{return new JSONObject(new String(Files.readAllBytes(root.resolve(name)),StandardCharsets.UTF_8));}
    static JSONObject node(JSONObject o,String id)throws Exception{JSONArray a=o.getJSONArray("nodes");for(int i=0;i<a.length();i++)if(id.equals(a.getJSONObject(i).getString("id")))return a.getJSONObject(i);throw new AssertionError("node missing");}
    static String label(JSONObject n)throws Exception{for(String k:new String[]{"description","text","hint"})if(!n.getString(k).isEmpty())return n.getString(k);return "";}
    static GeneralAppActionPolicy.Verdict ordinary(JSONObject o,String owner,String id,String action)throws Exception{
        JSONObject n=node(o,id);return GeneralAppActionPolicy.classify(owner,o.getString("package"),action,label(n),n.getString("hint"),n.getString("resource"),n.getBoolean("password"));
    }
    static boolean readTask(JSONObject owner)throws Exception{
        GeneralAppTarget target=GeneralAppTarget.fromWire(owner.getJSONObject("application_selection").getString("selection_wire"));
        need(target.installation.wire().equals(owner.getString("target_wire")),"original selected installation");
        GeneralAppReadTaskResult.Progress p=new GeneralAppReadTaskResult.Progress(owner.getString("task_id"),owner.getString("owner"),owner.getString("owner_sha256"));
        p.bindSelected(target,target.installation,owner.getString("generation"),owner.getJSONObject("authorization").getString("authorization_sha256"),692,Long.MAX_VALUE);
        return p.matched();
    }
    static void origin(Class<?> c,Path expected)throws Exception{need(Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(expected.toRealPath()),"actual CodeSource "+c.getName());}
    public static void main(String[] args)throws Exception{
        Path evidence=Paths.get(args[0]),jar=Paths.get(args[1]),out=Paths.get(args[2]);origin(GeneralAppActionPolicy.class,jar);origin(GeneralAppReadTaskResult.class,jar);
        JSONObject owner=load(evidence,"task-owner.json"),source=load(evidence,"source-ax.json"),fresh=load(evidence,"fresh-ax.json"),after=load(evidence,"post-ax.json"),effect=load(evidence,"accepted-type.json");
        need(readTask(owner),"actual JD owner resolves as immutable read task");
        need(effect.getString("task_id").equals(owner.getString("task_id"))&&effect.getString("action").equals("type")&&effect.getString("node_id").equals("n20")&&effect.getBoolean("accepted")&&effect.getBoolean("dispatch_attempted")&&!effect.getBoolean("requires_human_confirmation"),"actual accepted plan");
        need(effect.getString("text_sha256").equals(GeneralAppContract.sha("小米手环".getBytes(StandardCharsets.UTF_8)))&&effect.getInt("text_utf8_bytes")==12,"actual literal hash");
        need(source.getString("graph_sha256").equals(fresh.getString("graph_sha256"))&&effect.getString("graph_sha256").equals(source.getString("graph_sha256")),"actual source/fresh/return graph");
        need(after.getLong("started_elapsed_ms")>effect.getLong("finished_elapsed_ms")&&node(after,"n20").getString("text").equals("小米手 环"),"actual post-value");
        JSONArray cases=new JSONArray();
        for(JSONObject o:new JSONObject[]{source,fresh,after}){
            int start=checks;JSONObject n=node(o,"n20");need(n.getString("hint").equals("请输入手机号")&&n.getString("resource").equals("com.jd.lib.login.feature:id/i_")&&n.getBoolean("editable"),"actual phone role");
            need(ordinary(o,owner.getString("owner"),"n20","type")==GeneralAppActionPolicy.Verdict.ALLOW,"baseline reproduces wrong-field allowance");
            cases.put(new JSONObject().put("name",o.getString("observation_id")).put("passed",true).put("checks",checks-start).put("wrong_field_type_allowed",true));
        }
        Files.write(out,new JSONObject().put("schema","hepta.read-only-login-guard.baseline-replay.v1").put("mode","original632").put("passed",true)
                .put("case_count",cases.length()).put("checks",checks).put("cases",cases).put("wrong_field_allowance_reproduced",true)
                .put("phone_operations",0).put("android_dispatch_executed",false).put("business_success_claimed",false).toString(2).getBytes(StandardCharsets.UTF_8));
    }
}
