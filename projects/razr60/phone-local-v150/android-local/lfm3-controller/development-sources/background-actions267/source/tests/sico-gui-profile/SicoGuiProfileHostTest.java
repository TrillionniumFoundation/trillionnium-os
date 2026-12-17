package org.trillionnium.hepta.local;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.lang.reflect.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Pure configuration/selection qualification. No platform input or inference. */
public final class SicoGuiProfileHostTest {
    static int assertions;
    static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    interface Work {void run()throws Exception;}
    static void check(boolean v,String why){assertions++;if(!v)throw new AssertionError(why);}
    static void one(String name,Work w){Map<String,Object> row=new LinkedHashMap<>();cases.add(row);row.put("name",name);int n=assertions;
        try{w.run();row.put("passed",true);}catch(Throwable x){row.put("passed",false);row.put("error",x.toString());x.printStackTrace();}row.put("assertions",assertions-n);}
    static void refuses(Work w)throws Exception{try{w.run();}catch(IllegalArgumentException|java.io.IOException|ActionDecision.InvalidActionException x){assertions++;return;}throw new AssertionError("expected refusal");}
    static String text(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
    static JSONObject json(Path p)throws Exception{return new JSONObject(text(p));}
    static LocalRuntimeConfig config(byte[] b)throws Exception{JSONObject o=new JSONObject(new String(b,StandardCharsets.UTF_8));Map<String,Object> m=new LinkedHashMap<>();
        for(Iterator<String> i=o.keys();i.hasNext();){String k=i.next();m.put(k,o.get(k));}return LocalRuntimeConfig.fromFields(m);}
    static String system(LocalRuntimeConfig c)throws Exception{Method m=LocalTaskController.class.getDeclaredMethod("systemPrompt",LocalRuntimeConfig.class,boolean.class);m.setAccessible(true);
        try{return(String)m.invoke(null,c,true);}catch(InvocationTargetException x){Throwable t=x.getCause();if(t instanceof Exception)throw(Exception)t;throw(Error)t;}}
    static final class F {
        final String owner;final BackgroundAutoTargetPreferences.Snapshot original,selected;
        final BackgroundAutoTargetPreferences.Entry entry;
        final BackgroundTaskTarget target;final BackgroundSession.Selection selection;final TaskAuthorization authorization;
        F(Path ownerPath,Path settings,LocalRuntimeConfig runtime,byte[] runtimeBytes)throws Exception{
            JSONObject o=json(ownerPath);owner=o.getString("instruction");original=BackgroundAutoTargetPreferences.decode(text(settings));
            JSONObject a=o.getJSONObject("task_authorization").getJSONObject("execution_target").getJSONObject("automatic_target_resolution");
            check(original.sha256.equals(a.getString("saved_target_list_sha256")),"actual original owner/settings digest");
            String chosen=a.getString("selected_instance");BackgroundAutoTargetPreferences.Entry old=original.entry(chosen);
            check(old!=null,"actual selected installed instance exists");
            entry=old.withModel(ModelProfile.SICO_GUI_4B);
            check(entry.choice==old.choice&&entry.instanceKey.equals(old.instanceKey)&&entry.displayMode.equals(old.displayMode)
                &&entry.compute.equals(old.compute)&&!entry.identitySha256.equals(old.identitySha256),"only explicit preferred model changes; installed identity/display preserved");
            List<BackgroundAutoTargetPreferences.Entry> items=new ArrayList<>();
            for(BackgroundAutoTargetPreferences.Entry e:original.targets)items.add(e==old?entry:e);
            selected=new BackgroundAutoTargetPreferences.Snapshot(original.automatic,items);
            BackgroundAutoTargetPreferences.Snapshot decoded=BackgroundAutoTargetPreferences.decode(BackgroundAutoTargetPreferences.encode(selected));
            check(decoded.sha256.equals(selected.sha256)&&decoded.entry(chosen).identitySha256.equals(entry.identitySha256),"actual preference encoder/decoder binds new model choice");
            TaskAuthorization initial=TaskAuthorization.parse(owner);
            BackgroundAutoTargetResolver.Resolution r=BackgroundAutoTargetResolver.resolve(owner,selected,initial);
            // Authored host-only selection identities. They are not live runtime generations.
            String nonce=NativeAppEvidence.hash("host Sico selection "+chosen).substring(0,32);
            String generation=NativeAppEvidence.hash("host Sico runtime "+chosen).substring(0,32);
            BackgroundAutoTargetResolver.StartSelection selectedTarget=r.confirm(r.choose(chosen),nonce,generation,MobiMindContract.sha(runtimeBytes));
            target=BackgroundTaskTarget.resolveAutomaticSelection(owner,selectedTarget);
            selection=new BackgroundSession.Selection(target,true,false);authorization=initial.forExecutionSelection(selection);
            check(entry.matches(runtime)&&target.nativeGoal!=null&&selection.allowedPackages.size()==1
                    &&selection.allowedPackages.contains(entry.packageName()),"same original singleton native target with explicit Sico runtime");
            LocalTaskController.requireLfm3VlToolsSelection(runtime,owner,authorization,selection,target.nativeGoal);
        }
    }
    public static void main(String[] args)throws Exception{
        Path out=Paths.get(args[0]),xiaomi=Paths.get(args[1]),xiaomiSettings=Paths.get(args[2]),ctrip=Paths.get(args[3]),ctripSettings=Paths.get(args[4]),actualRequest=Paths.get(args[5]);
        ModelProfile p=ModelProfile.SICO_GUI_4B;VlmResultContract.Profile v=VlmResultContract.named(p.id);
        byte[] tools=RuntimeConfigTransaction.selectedVisualTools(p.id,"npu"),observe=RuntimeConfigTransaction.selectedVisualObservation(p.id,"npu");
        LocalRuntimeConfig tc=config(tools),oc=config(observe);
        F xf=new F(xiaomi.resolve("owner.json"),xiaomiSettings,tc,tools),cf=new F(ctrip.resolve("owner.json"),ctripSettings,tc,tools);
        one("closed_import_catalogue_initializes_and_both_verified_files_match",()->{
            List<LocalModelImportAsset> all=LocalModelImportAsset.all();int count=0;
            for(LocalModelImportAsset a:all)if(a.id.startsWith(p.id+"/"))count++;
            LocalModelImportFile.Pin m=LocalModelImportAsset.named(p.id+"/model").pin,q=LocalModelImportAsset.named(p.id+"/projector").pin;
            check(count==2&&"sico-gui-model".equals(m.directory)&&m.directory.equals(q.directory),"closed import catalogue admits exactly both Sico files");
            check(m.filename.equals(p.fileName)&&m.filename.equals(v.modelFilename)&&m.bytes==p.bytes&&m.bytes==v.modelBytes
                    &&m.sha256.equals(p.sha256)&&m.sha256.equals(v.modelSha256),"model profile/import/native-result pins agree");
            check(q.filename.equals(v.projectorFilename)&&q.bytes==v.projectorBytes&&q.sha256.equals(v.projectorSha256),"projector is pinned independently");
            refuses(()->LocalModelImportAsset.named(p.id+"/other"));refuses(()->new LocalModelImportFile.Pin("test","../sico-gui-model","bad.gguf",1,p.sha256));
            check(LocalModelImportAsset.named(ModelProfile.LFM3.id+"/model")!=null&&LocalModelImportAsset.named(ModelProfile.LFM3_VL_2B.id+"/projector")!=null,"old import entries preserved");
        });
        one("explicit_observe_tools_serialization_and_old_defaults",()->{
            check(tc.profile==p&&!tc.visualObservationOnly&&tc.nativeCalendarToolsConfiguration(),"tools explicit");
            check(oc.profile==p&&oc.visualObservationOnly&&!oc.nativeCalendarToolsConfiguration(),"observe cannot advertise tool mode");
            check(tc.expectedDevice().equals("HTP0")&&tc.contextTokens==8192&&tc.threads==4,"explicit LM backend and original context");
            check(LocalRuntimeConfig.defaults().profile==ModelProfile.LFM3,"default unchanged");
            RuntimeConfigTransaction.requireSupported(tc);RuntimeConfigTransaction.requireSupported(oc);
            refuses(()->RuntimeConfigTransaction.selected(p.id,"npu"));
            refuses(()->new LocalRuntimeConfig(p,"npu",8192,4));
            refuses(()->new LocalRuntimeConfig(p,"gpu",8192,4,false));
            refuses(()->new LocalRuntimeConfig(p,"npu",4096,4,false));
            refuses(()->new LocalRuntimeConfig(p,"npu",8192,2,false));
            JSONObject bad=new JSONObject(new String(tools,StandardCharsets.UTF_8));bad.put("visual_mode","auto");refuses(()->config(bad.toString().getBytes(StandardCharsets.UTF_8)));
            bad.put("visual_mode","tools").put("schema","hepta.local-runtime.v2");refuses(()->config(bad.toString().getBytes(StandardCharsets.UTF_8)));
            check(config(RuntimeConfigTransaction.selectedVisualObservation("npu")).profile==ModelProfile.LFM3_VL_2B,"old observation selection unchanged");
        });
        one("actual_xiaomi_and_ctrip_preference_roundtrip_keeps_owned_instances",()->{
            check(xf.target.nativeGoal.xiaomiVisualNavigationRequested()&&cf.target.nativeGoal.ctripReadOnlyQuery(),"same complete actual preview and read-only flight goals");
            check(!xf.entry.matches(oc)&&!cf.entry.matches(oc),"automatic tools preference cannot silently accept observe mode");
            check(xf.selected.sha256.equals(cf.selected.sha256)==false,"separate authored model choices bind their own saved snapshots");
            String x=BackgroundAutoTargetPreferences.encode(xf.selected);
            String tampered=x.replace(p.id,ModelProfile.LFM3.id);refuses(()->BackgroundAutoTargetPreferences.decode(tampered));
            Files.write(out.resolve("authored-xiaomi-preference.json"),x.getBytes(StandardCharsets.UTF_8));
            Files.write(out.resolve("authored-ctrip-preference.json"),BackgroundAutoTargetPreferences.encode(cf.selected).getBytes(StandardCharsets.UTF_8));
        });
        one("new_profile_cannot_bypass_existing_precise_controller_scope",()->{
            refuses(()->LocalTaskController.requireLfm3VlToolsSelection(tc,xf.owner,xf.authorization,null,xf.target.nativeGoal));
            refuses(()->LocalTaskController.requireLfm3VlToolsSelection(tc,cf.owner,cf.authorization,null,cf.target.nativeGoal));
            refuses(()->LocalTaskController.requireLfm3VlToolsSelection(tc,xf.owner+" ",xf.authorization,xf.selection,xf.target.nativeGoal));
            refuses(()->LocalTaskController.requireLfm3VlToolsSelection(tc,xf.owner,xf.authorization,cf.selection,xf.target.nativeGoal));
            refuses(()->LocalTaskController.requireLfm3VlToolsSelection(tc,cf.owner,cf.authorization,cf.selection,null));
            check(xf.selection.profileTarget.profile.userId==10&&xf.selection.profileTarget.profile.serial==10L,"original Xiaomi profile remains10/10");
        });
        one("sico_does_not_enable_generic_named_app_or_notes_route",()->{
            String generic="打开"+cf.entry.choice.profileTarget.appLabel();
            refuses(()->BackgroundAutoTargetResolver.resolve(generic,cf.selected,TaskAuthorization.parse(generic)));
            Map<String,BackgroundUiPreferences.Installed> installed=new TreeMap<>();
            installed.put(BackgroundAutoTargetPreferences.NOTES,new BackgroundUiPreferences.Installed(10001,Collections.singleton(NativeAppEvidence.hash("authored negative signer"))));
            BackgroundUiPreferences.Selection notes=new BackgroundUiPreferences.Selection(BackgroundAutoTargetPreferences.NOTES,installed);
            Constructor<BackgroundAutoTargetPreferences.Entry> ctor=BackgroundAutoTargetPreferences.Entry.class.getDeclaredConstructor(BackgroundUiPreferences.Selection.class,String.class,String.class,String.class);
            ctor.setAccessible(true);
            refuses(()->{try{ctor.newInstance(notes,BackgroundAutoTargetPreferences.PERSONAL,p.id,"npu");}catch(InvocationTargetException x){throw(Exception)x.getCause();}});
        });
        one("original_node_json_parser_stays_strict_and_rejects_sico_coordinates",()->{
            JSONObject source=json(xiaomi.resolve("step-07-visual-prompt-source-0.json"));
            String schema=source.getJSONObject("original_controller_data").getString("action_schema");
            String raw=json(xiaomi.resolve("step-07-model-0.json")).getString("raw_text");
            ActionDecision a=ActionDecision.parse(raw,schema);check(a.nodeId!=null&&"click".equals(a.action),"original archived node proposal still parses");
            refuses(()->ActionDecision.parse("<tool_call>{\"name\":\"click\",\"arguments\":{\"x\":500,\"y\":500}}</tool_call>",schema));
            JSONObject coordinate=new JSONObject(raw);coordinate.put("x",500).put("y",500);refuses(()->ActionDecision.parse(coordinate.toString(),schema));
        });
        one("only_the_single_generated_system_lf_changes_before_sealing",()->{
            byte[] old=Files.readAllBytes(actualRequest.resolve("system.txt"));String original=new String(old,StandardCharsets.UTF_8);
            check(old.length==5214&&MobiMindContract.sha(old).equals("ae2808bed142ba0769775415acd791abdef23a146926a4ce13a5c787dc591915")
                    &&original.equals(VisualPromptProjection.SYSTEM),"real sealed system is the compiled original constant");
            check(old[old.length-1]==10&&old[old.length-2]!=(byte)10&&old[old.length-2]!=(byte)13,"exact one generated LF");
            byte[] fresh=system(tc).getBytes(StandardCharsets.UTF_8);
            check(fresh.length==5213&&Arrays.equals(fresh,Arrays.copyOf(old,old.length-1))
                    &&MobiMindContract.sha(fresh).equals("3739ff52e9a9d8d3d1e158f0b40e06032468b6a4244ae53a20a94fa45719f568"),"exact new Sico pre-seal system bytes");
            check(system(new LocalRuntimeConfig(ModelProfile.GUI_OWL_4B,"npu",8192,4,false)).equals(original)
                    &&system(new LocalRuntimeConfig(ModelProfile.LFM3_VL_2B,"npu",8192,4,false)).equals(original),"other visual systems are byte unchanged");
            byte[] prompt=Files.readAllBytes(actualRequest.resolve("prompt.txt"));
            check(prompt.length==10200&&MobiMindContract.sha(prompt).equals("1e64a1e7378e1231081d74da377e6e4678b839dddcc01e3f499f7e274be02288"),"actual prompt remains completely unchanged");
            Files.write(out.resolve("selected-system.txt"),fresh);Files.write(out.resolve("unchanged-actual-prompt.txt"),prompt);
        });
        Files.write(out.resolve("tools-runtime-config.json"),tools);Files.write(out.resolve("observe-runtime-config.json"),observe);
        boolean pass=true;for(Map<String,Object> c:cases)pass&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> result=new LinkedHashMap<>();result.put("passed",pass);result.put("cases",cases);result.put("case_count",cases.size());result.put("assertions",assertions);
        result.put("profile",p.id);result.put("model_file",p.fileName);result.put("model_bytes",p.bytes);result.put("model_sha256",p.sha256);
        result.put("projector_file",v.projectorFilename);result.put("projector_bytes",v.projectorBytes);result.put("projector_sha256",v.projectorSha256);
        result.put("template_sha256",v.templateSha256);result.put("architecture",v.architecture);result.put("tokenizer_pre",v.tokenizerPre);result.put("tokenizer_model",v.tokenizerModel);
        result.put("authored_model_choices",true);result.put("phone_operations",0);result.put("inference_executed",false);
        result.put("native_jinja_executed",false);result.put("device_compatibility_proved",false);result.put("fixture_scope","actual owner/settings identities; host-authored Sico preference and runtime generation; no live device admission");
        Files.write(out.resolve("java-result.json"),(new JSONObject(result).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(result).toString());if(!pass)throw new AssertionError("Sico profile qualification failed");
    }
}
