package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** HOST source-resolution fixtures. These do not claim a phone frame, actual
 * calendar selection, provider pass, native inference, or business completion. */
public final class RetainedFrameSourceHostTest {
    static final String TASK="11111111111111111111111111111111", ID="22222222222222222222222222222222";
    interface Case {void run(F f)throws Exception;}
    static int cases;
    static void need(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    static String sha(byte[] b)throws Exception{
        StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))
            s.append(Character.forDigit((v&255)>>>4,16)).append(Character.forDigit(v&15,16));return s.toString();
    }
    static final class F {
        final Path root=Files.createTempDirectory("ctrip-retained-original-host-").toRealPath();
        final Map<String,Object> binding=new LinkedHashMap<String,Object>(),frame=new LinkedHashMap<String,Object>();
        final JSONObject publication=new JSONObject(),selection=new JSONObject();
        final byte[] raw=("{\"observation_id\":\""+ID+"\",\"fixture_scope\":\"HOST_source_resolution_only\"}").getBytes(StandardCharsets.UTF_8);
        F()throws Exception{
            Files.createDirectory(root.resolve("task"));binding.put("task_id",TASK);
            frame.put("observation_id",ID);frame.put("task_id",TASK);frame.put("phone_observation_record_sha256",sha(raw));
            publication.put("schema","hepta.native-calendar-form-publication.v1").put("frame",new JSONObject(frame))
                    .put("source_record_sha256",sha(raw)).put("record","native-calendar-selection-frame.json")
                    .put("private_actual_service_producer",true).put("date_selection_verified",false);
            selection.put("schema","hepta.native-calendar-selection-evidence.v1").put("task_id",TASK)
                    .put("single_effect_causal_chain",true).put("date_selection_verified",true)
                    .put("query_executed",false).put("business_verified",false).put("actual_form_publication",publication);
        }
        void ordinary()throws Exception{Files.write(root.resolve("task/native-app-frame-"+ID+".json"),raw);}
        void typed()throws Exception{
            Files.write(root.resolve("task/native-calendar-selection-frame.json"),raw);
            Files.write(root.resolve("task/native-calendar-selection-evidence.json"),selection.toString(2).getBytes(StandardCharsets.UTF_8));
        }
        byte[] read()throws Exception{return NativeFrameReplay.retainedFrame(root,binding,frame);}
        void close()throws Exception{
            try(java.util.stream.Stream<Path> stream=Files.walk(root)){
                for(Path p:stream.sorted(java.util.Comparator.reverseOrder()).toArray(Path[]::new))Files.delete(p);
            }
        }
    }
    static void test(String name,boolean accepted,Case action)throws Exception{
        F f=new F();boolean rejected=false;
        try{action.run(f);try{need(java.util.Arrays.equals(f.raw,f.read()),"whole original bytes");}
            catch(IllegalArgumentException|java.nio.file.NoSuchFileException expected){rejected=true;}
            need(rejected!=accepted,name+" admission differs");cases++;
        }finally{f.close();}
    }
    public static void main(String[] args)throws Exception{
        need(args.length==1,"exact actual production SDK path");
        need(java.nio.file.Paths.get(NativeAppEvidence.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(java.nio.file.Paths.get(args[0]).toRealPath()),"actual production evidence implementation CodeSource");
        test("ordinary original",true,f->f.ordinary());
        test("typed original",true,f->f.typed());
        test("no synthetic alias",false,f->Files.write(f.root.resolve("task/native-calendar-selection-frame.json"),f.raw));
        test("conflicting originals",false,f->{f.typed();f.ordinary();});
        test("wrong publication hash",false,f->{f.publication.put("source_record_sha256","0".repeat(64));f.typed();});
        test("wrong page source hash",false,f->{f.frame.put("phone_observation_record_sha256","0".repeat(64));f.typed();});
        test("foreign task",false,f->{f.selection.put("task_id","3".repeat(32));f.typed();});
        test("wrong fixed record",false,f->{f.publication.put("record","step-03-after.json");f.typed();});
        test("foreign observation",false,f->{f.publication.getJSONObject("frame").put("observation_id","3".repeat(32));f.typed();});
        test("unverified selection",false,f->{f.selection.put("date_selection_verified",false);f.typed();});
        need(cases==10,"complete focused case membership");
        System.out.println(new JSONObject().put("schema","hepta.typed-form-source-resolution.host-tests.v1")
                .put("passed",true).put("cases",cases).put("positive_paths",2).put("rejected_cases",8)
                .put("actual_production_sdk_used",true).put("phone_operations",0).put("actual_archive_consumed",false)
                .put("business_qualified",false).toString());
    }
}
