import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Pure prompt comparison over real production classes; no device calls. */
public final class FlightCurrentFormPromptHost {
    static int checks;static final JSONArray cases=new JSONArray(),sources=new JSONArray();
    static void need(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static final class Returned {JSONObject value;boolean inputUnchanged;Throwable error;}
    static final class Subject implements AutoCloseable {
        final String role;final URLClassLoader loader;final Constructor<?> json;final Method prompt;
        Subject(String role,Path jar,Path overlay,List<Path> deps)throws Exception{
            this.role=role;List<URL> urls=new ArrayList<>();if(overlay!=null)urls.add(overlay.toUri().toURL());
            urls.add(jar.toUri().toURL());for(Path p:deps)urls.add(p.toUri().toURL());
            loader=new URLClassLoader(urls.toArray(new URL[0]),ClassLoader.getPlatformClassLoader());
            Class<?> object=Class.forName("org.json.JSONObject",true,loader);json=object.getConstructor(String.class);
            Class<?> flight=Class.forName("org.trillionnium.hepta.local.GeneralAppFlightResult",true,loader);
            prompt=flight.getDeclaredMethod("prompt",object);prompt.setAccessible(true);
            for(String name:Arrays.asList("org.trillionnium.hepta.local.GeneralAppFlightResult",
                    "org.trillionnium.hepta.local.GeneralAppFlightResult$Spec",
                    "org.trillionnium.hepta.local.CtripFlightFields",
                    "org.trillionnium.hepta.local.GeneralAppObservation",
                    "org.trillionnium.hepta.local.GeneralLfmToolProtocol",
                    "org.trillionnium.hepta.background.GeneralAppContract")){
                Class<?> c=Class.forName(name,false,loader);
                provenance(c,overlay!=null&&name.startsWith("org.trillionnium.hepta.local.GeneralAppFlightResult")?overlay:jar);
            }
            provenance(object,deps.get(0));
        }
        void provenance(Class<?> c,Path expected)throws Exception{
            Path path=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            need(path.equals(expected.toRealPath()),role+" CodeSource "+c.getName());
            sources.put(new JSONObject().put("role",role).put("class",c.getName()).put("path",path.toString()));
        }
        Returned call(JSONObject source){
            Returned r=new Returned();try{
                Object original=json.newInstance(source.toString());String before=original.toString();
                r.value=new JSONObject(prompt.invoke(null,original).toString());
                r.inputUnchanged=before.equals(original.toString());
            }catch(Throwable t){while(t instanceof InvocationTargetException&&t.getCause()!=null)t=t.getCause();r.error=t;}
            return r;
        }
        public void close()throws IOException{loader.close();}
    }
    static void change(JSONObject root,String path,Object value)throws Exception{
        String[] parts=path.split("\\.");JSONObject x=root;
        for(int i=0;i<parts.length-1;i++)x=x.getJSONObject(parts[i]);
        x.put(parts[parts.length-1],value);
    }
    static String sha(Path path)throws Exception{
        MessageDigest d=MessageDigest.getInstance("SHA-256");
        try(InputStream in=Files.newInputStream(path)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}
        StringBuilder s=new StringBuilder();for(byte b:d.digest())s.append(String.format("%02x",b&255));return s.toString();
    }
    static List<String> family(Path root)throws Exception{
        List<String> out=new ArrayList<>();
        try(java.util.stream.Stream<Path> walk=Files.walk(root)){walk.filter(p->p.toString().endsWith(".class")).forEach(p->{
            String r=root.relativize(p).toString().replace(File.separatorChar,'/');
            out.add(r.substring(0,r.length()-6).replace('/','.'));
        });}Collections.sort(out);return out;
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=7)throw new IllegalArgumentException("PARENT_JAR SHA ACTUAL_JAR SHA DEPS FIXTURES NEW_RESULT required");
        Path jar=Paths.get(args[0]),actual=Paths.get(args[2]),out=Paths.get(args[6]);
        need(sha(actual).equals(args[3]),"actual1000 full JAR SHA");
        need(sha(jar).equals(args[1]),"actual997 full JAR SHA");
        JSONArray ds=new JSONArray(new String(Files.readAllBytes(Paths.get(args[4])),StandardCharsets.UTF_8));List<Path> deps=new ArrayList<>();
        for(int i=0;i<ds.length();i++)deps.add(Paths.get(ds.getString(i)));need(deps.size()==8,"original eight dependencies");
        JSONObject fixture=new JSONObject(new String(Files.readAllBytes(Paths.get(args[5])),StandardCharsets.UTF_8));
        JSONArray rows=fixture.getJSONArray("cases");JSONObject base=fixture.getJSONObject("base");
        JSONObject actualGuidance=null;int semanticStart=checks;
        try(Subject original=new Subject("actual997",jar,null,deps);Subject candidate=new Subject("actual1000",actual,null,deps)){
            semanticStart=checks;
            for(int index=0;index<rows.length();index++){
                JSONObject row=rows.getJSONObject(index),input=new JSONObject(base.toString());String id=row.getString("id");
                JSONArray modifications=row.getJSONArray("changes");
                for(int i=0;i<modifications.length();i++){JSONArray m=modifications.getJSONArray(i);change(input,m.getString(0),m.get(1));}
                int before=checks;Returned a=original.call(input),b=candidate.call(input);
                need(a.error==null&&b.error==null,id+" both real methods returned without linkage or semantic failure");
                need(a.inputUnchanged&&b.inputUnchanged,id+" caller proof unchanged");
                Set<String> extra=new TreeSet<>(b.value.keySet());extra.removeAll(a.value.keySet());
                boolean expected=row.getBoolean("expect_guidance");
                if(expected){
                    need(extra.equals(new TreeSet<>(Arrays.asList("current_form_values","observed_values_grant_input","next_requirement"))),id+" exact three new data fields");
                    JSONObject form=b.value.getJSONObject("current_form_values"),raw=input.getJSONObject("form"),request=input.getJSONObject("request");
                    need(form.keySet().equals(new HashSet<>(Arrays.asList("from","to","departure_date_text","year_inferred","from_matches_request","to_matches_request"))),id+" bounded literal data only");
                    need(form.getString("from").equals(raw.getJSONObject("from").getString("raw"))
                         &&form.getString("to").equals(raw.getJSONObject("to").getString("raw"))
                         &&form.getString("departure_date_text").equals(raw.getJSONObject("departure_date").getString("raw")),id+" exact observed strings");
                    need(Boolean.FALSE.equals(form.get("year_inferred"))&&Boolean.FALSE.equals(b.value.get("observed_values_grant_input")),id+" no year inference or input grant");
                    need(form.getBoolean("from_matches_request")==form.getString("from").equals(request.getString("from"))
                         &&form.getBoolean("to_matches_request")==form.getString("to").equals(request.getString("to")),id+" exact route comparisons");
                    String guidance=b.value.getString("next_requirement");
                    need(guidance.contains("allowed_click / editable_nodes")&&guidance.contains("partial/failure")&&guidance.contains("不得猜控件")
                         &&guidance.contains("订票或付款"),id+" existing menu and honest refusal retained");
                    if(index==0)actualGuidance=new JSONObject(b.value.toString());
                }else need(extra.isEmpty()&&a.value.similar(b.value),id+" original prompt entirely unchanged");
                JSONObject unchanged=new JSONObject(b.value.toString());
                for(String k:extra)unchanged.remove(k);
                need(a.value.similar(unchanged),id+" every original field and rule unchanged");
                need(b.value.get("actual_query_accepted").equals(a.value.get("actual_query_accepted"))
                     &&b.value.get("verified").equals(a.value.get("verified")),id+" no success/query proof rewrite");
                cases.put(new JSONObject().put("id",id).put("passed",true).put("checks",checks-before).put("guidance_present",expected));
            }
            JSONObject result=new JSONObject().put("schema","hepta.flight-current-form-prompt.real-class-boundaries.v1")
                .put("passed",true).put("case_count",cases.length()).put("checks",checks)
                .put("semantic_checks",checks-semanticStart).put("provenance_checks",semanticStart)
                .put("cases",cases).put("code_sources",sources).put("actual_failure_guidance",actualGuidance)
                .put("production_jar",actual.toString()).put("production_jar_sha256",args[3]).put("parent_production_jar",jar.toString()).put("parent_production_jar_sha256",args[1])
                .put("production_overlay_classes",new JSONArray()).put("production_overlay",false).put("production_sources_compiled_in_test",false)
                .put("full_application_qualified",false).put("phone_operations",0).put("model_executions",0)
                .put("actual_model_behavior_retested",false).put("original_success_verifier_changed",false);
            Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
            System.out.println(new JSONObject().put("passed",true).put("cases",cases.length()).put("checks",checks).put("sha256",sha(out)));
        }
    }
}
