import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Compare real configuration definitions; no device or runtime file is opened. */
public final class RuntimeDefaultBoundaryHost {
    static int checks; static final JSONArray cases=new JSONArray(),sources=new JSONArray();
    static void need(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    interface Call {Object run() throws Exception;}
    static final class Result {Map<String,Object> value;Throwable error;}
    static final class Subject implements AutoCloseable {
        final String role;final URLClassLoader loader;final Class<?> config,profile,snapshot;
        final Method defaults,fields,decode;final Constructor<?> ctor;
        Subject(String role,Path jar,Path overlay,List<Path> deps)throws Exception{
            this.role=role;List<URL> u=new ArrayList<>();if(overlay!=null)u.add(overlay.toUri().toURL());
            u.add(jar.toUri().toURL());for(Path p:deps)u.add(p.toUri().toURL());
            loader=new URLClassLoader(u.toArray(new URL[0]),ClassLoader.getPlatformClassLoader());
            config=type("LocalRuntimeConfig");profile=type("ModelProfile");snapshot=type("RuntimeConfigTransaction$Snapshot");
            defaults=config.getMethod("defaults");fields=config.getMethod("fromFields",Map.class);
            decode=type("RuntimeConfigTransaction").getDeclaredMethod("decode",snapshot);decode.setAccessible(true);
            ctor=snapshot.getDeclaredConstructor(File.class,boolean.class,byte[].class,type("MobiMindPrivateFiles$Read"));ctor.setAccessible(true);
            for(String n:Arrays.asList("LocalRuntimeConfig","ModelProfile","RuntimeConfigTransaction","RuntimeConfigTransaction$Snapshot",
                    "MobiMindPrivateFiles$Read","LiteRt021LowMemoryCandidate","Mini5MoeModelDescriptor","GuiOwlModelOnlyContract")){
                provenance(type(n),n.equals("LocalRuntimeConfig")&&overlay!=null?overlay:jar);
            }
            provenance(Class.forName("org.json.JSONObject",true,loader),deps.get(0));
        }
        Class<?> type(String n)throws Exception{return Class.forName("org.trillionnium.hepta.local."+n,false,loader);}
        void provenance(Class<?> c,Path expected)throws Exception{
            Path p=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            need(p.equals(expected.toRealPath()),role+" CodeSource "+c.getName());
            sources.put(new JSONObject().put("role",role).put("class",c.getName()).put("path",p.toString()));
        }
        String id(String constant)throws Exception{return (String)profile.getField("id").get(profile.getField(constant).get(null));}
        Map<String,Object> value(Object x)throws Exception{
            Map<String,Object> m=new LinkedHashMap<>();m.put("model_profile",profile.getField("id").get(config.getField("profile").get(x)));
            for(String f:Arrays.asList("compute","contextTokens","threads","visualObservationOnly"))m.put(f,config.getField(f).get(x));
            Field q=config.getDeclaredField("modelOnlyQualification");q.setAccessible(true);m.put(q.getName(),q.get(x));
            for(String n:Arrays.asList("expectedDevice","generalAppTextToolsConfiguration","nativeCalendarPixelToolsConfiguration"))
                m.put(n,config.getMethod(n).invoke(x));return m;
        }
        Result run(Call c){Result r=new Result();try{r.value=value(c.run());}catch(Throwable t){
            while(t instanceof InvocationTargetException&&t.getCause()!=null)t=t.getCause();r.error=t;}return r;}
        Result map(Map<String,Object> m){return run(()->fields.invoke(null,m));}
        Result raw(boolean exists,byte[] b){return run(()->decode.invoke(null,ctor.newInstance(new File("never-opened-runtime.fixture"),exists,b,null)));}
        public void close()throws IOException{loader.close();}
    }
    static Map<String,Object> fields(String schema,String id,String compute,int context,int threads,String mode){
        Map<String,Object> m=new LinkedHashMap<>();m.put("schema",schema);m.put("compute",compute);m.put("context_tokens",context);m.put("threads",threads);
        if(id!=null)m.put("model_profile",id);if(mode!=null)m.put("visual_mode",mode);return m;
    }
    static Map<String,Object> change(Map<String,Object> m,String k,Object v){Map<String,Object> x=new LinkedHashMap<>(m);x.put(k,v);return x;}
    static void done(String name,int before,String boundary){cases.put(new JSONObject().put("name",name).put("passed",true).put("checks",checks-before).put("boundary",boundary));}
    static void sameFailure(Result x,Result y,String n){
        need(x.error!=null&&y.error!=null,n+" rejects both");String k=x.error.getClass().getName();
        need(k.equals("java.lang.IllegalArgumentException")||k.equals("java.io.IOException")||k.equals("org.json.JSONException"),n+" semantic failure, not linkage");
        need(k.equals(y.error.getClass().getName())&&Objects.equals(x.error.getMessage(),y.error.getMessage()),n+" exact error unchanged");
    }
    static void reject(Subject a,Subject b,String n,Map<String,Object> m){int start=checks;Map<String,Object> copy=m==null?null:new LinkedHashMap<>(m);
        sameFailure(a.map(m),b.map(m),n);need(Objects.equals(m,copy),n+" caller unchanged");done(n,start,"strict fromFields");}
    static void rejectRaw(Subject a,Subject b,String n,byte[] bytes){int start=checks;byte[] copy=bytes.clone();
        sameFailure(a.raw(true,bytes),b.raw(true,bytes),n);need(Arrays.equals(bytes,copy),n+" bytes unchanged");done(n,start,"present file never falls back");}
    static void accept(Subject a,Subject b,String n,Map<String,Object> m,String profile,String compute,int context,int threads,boolean observe)throws Exception{
        int start=checks;Map<String,Object> copy=new LinkedHashMap<>(m);Result x=a.map(m),y=b.map(m);
        need(x.error==null&&y.error==null,n+" both accepted");need(x.value.equals(y.value),n+" saved tuple unchanged");
        need(profile.equals(y.value.get("model_profile"))&&compute.equals(y.value.get("compute"))&&Integer.valueOf(context).equals(y.value.get("contextTokens"))
            &&Integer.valueOf(threads).equals(y.value.get("threads"))&&Boolean.valueOf(observe).equals(y.value.get("visualObservationOnly")),n+" expected tuple");
        byte[] raw=new JSONObject(m).toString().getBytes(StandardCharsets.UTF_8);Result dx=a.raw(true,raw),dy=b.raw(true,raw);
        need(dx.error==null&&dy.error==null,n+" real production decoder accepted");need(dx.value.equals(x.value)&&dy.value.equals(y.value),n+" saved decoder same tuple");
        need(m.equals(copy),n+" caller map unchanged");done(n,start,"fromFields and real RuntimeConfigTransaction.decode");
    }
    static void devices(Subject a,Subject b,String n,Map<String,Object> m,String expected)throws Exception{
        int start=checks;for(Subject s:Arrays.asList(a,b)){Object x=s.fields.invoke(null,m);Method f=s.config.getMethod("matchesResolvedDevice",String.class,boolean.class,int.class);
            need(expected.equals(s.config.getMethod("expectedDevice").invoke(x)),n+" exact expected device");
            need(Boolean.TRUE.equals(f.invoke(x,expected,false,99)),n+" exact backend accepted");
            need(Boolean.FALSE.equals(f.invoke(x,expected,true,99)),n+" warning rejected");need(Boolean.FALSE.equals(f.invoke(x,expected,false,0)),n+" zero layers rejected");
            need(Boolean.FALSE.equals(f.invoke(x,"CPU",false,99)),n+" CPU fallback rejected");
            need(Boolean.FALSE.equals(f.invoke(x,expected.equals("HTP0")?"GPUOpenCL":"HTP0",false,99)),n+" wrong backend rejected");}
        done(n,start,"original device resolution gates");
    }
    static String sha(Path p)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=Files.newInputStream(p)){
        byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}StringBuilder s=new StringBuilder();for(byte b:d.digest())s.append(String.format("%02x",b&255));return s.toString();}
    public static void main(String[] args)throws Exception{
        if(args.length!=6)throw new IllegalArgumentException("PARENT_JAR SHA ACTUAL_JAR SHA DEPS_JSON NEW_RESULT required");
        Path jar=Paths.get(args[0]),actual=Paths.get(args[2]),out=Paths.get(args[5]);need(sha(jar).equals(args[1]),"actual997 full JAR SHA");
        need(sha(actual).equals(args[3]),"actual1000 full JAR SHA");
        JSONArray ds=new JSONArray(new String(Files.readAllBytes(Paths.get(args[4])),StandardCharsets.UTF_8));List<Path> deps=new ArrayList<>();
        for(int i=0;i<ds.length();i++)deps.add(Paths.get(ds.getString(i)));need(deps.size()==8,"eight original dependencies");
        try(Subject a=new Subject("actual997",jar,null,deps);Subject b=new Subject("actual1000",actual,null,deps)){
            String lfm=b.id("LFM3"),qwen=b.id("QWEN35_4B"),mini=b.id("MINICPM5_MOE_15B_Q3_COMPACT"),visual=b.id("LFM3_VL_2B"),gui=b.id("GUI_OWL_2B_Q8");
            int start=checks;Result old=a.run(()->a.defaults.invoke(null)),now=b.run(()->b.defaults.invoke(null));need(old.error==null&&now.error==null,"defaults callable");
            need(qwen.equals(old.value.get("model_profile")),"old default Qwen");need(lfm.equals(now.value.get("model_profile")),"new default LFM3");
            Map<String,Object> copy=new LinkedHashMap<>(now.value);copy.put("model_profile",qwen);need(copy.equals(old.value),"only default profile changed");
            need("npu".equals(now.value.get("compute"))&&Integer.valueOf(8192).equals(now.value.get("contextTokens"))&&Integer.valueOf(4).equals(now.value.get("threads"))
                &&"HTP0".equals(now.value.get("expectedDevice")),"new default NPU8192/4");done("fresh_defaults",start,"real defaults");
            start=checks;Result mx=a.raw(false,new byte[0]),my=b.raw(false,new byte[0]);need(mx.error==null&&my.error==null,"missing snapshot accepted");
            need(mx.value.equals(old.value)&&my.value.equals(now.value),"missing snapshot uses real defaults");done("missing_saved_config",start,"real production decoder");
            Map<String,Object> l=fields("hepta.local-runtime.v2",lfm,"npu",8192,4,null),q=change(l,"model_profile",qwen),g=change(q,"compute","gpu"),m=change(l,"model_profile",mini);
            Map<String,Object> v=fields("hepta.local-runtime.v3",visual,"npu",8192,4,"tools");
            accept(a,b,"saved_v1_gpu4096_2",fields("hepta.local-runtime.v1",null,"gpu",4096,2,null),lfm,"gpu",4096,2,false);
            accept(a,b,"saved_v2_lfm3",l,lfm,"npu",8192,4,false);accept(a,b,"saved_v2_qwen_npu",q,qwen,"npu",8192,4,false);
            accept(a,b,"saved_v2_qwen_gpu",g,qwen,"gpu",8192,4,false);accept(a,b,"saved_v2_mini5",m,mini,"npu",8192,4,false);
            accept(a,b,"saved_v3_tools",v,visual,"npu",8192,4,false);accept(a,b,"saved_v3_observe",change(v,"visual_mode","observe"),visual,"npu",8192,4,true);
            reject(a,b,"null",null);reject(a,b,"unknown_schema",change(l,"schema","unknown"));reject(a,b,"unknown_field",change(l,"extra",true));
            Map<String,Object> missing=new LinkedHashMap<>(l);missing.remove("threads");reject(a,b,"missing_field",missing);
            Object[][] invalid={{"context_long","context_tokens",Long.valueOf(8192)},{"context_double","context_tokens",Double.valueOf(8192)},
                {"context_string","context_tokens","8192"},{"context_boolean","context_tokens",true},{"threads_long","threads",Long.valueOf(4)},
                {"compute_boolean","compute",true},{"unknown_model","model_profile","unknown-model"},{"cpu","compute","cpu"},
                {"context2048","context_tokens",2048},{"threads0","threads",0},{"threads9","threads",9}};
            for(Object[] row:invalid)reject(a,b,(String)row[0],change(l,(String)row[1],row[2]));
            reject(a,b,"mini_gpu",change(m,"compute","gpu"));reject(a,b,"mini_context",change(m,"context_tokens",4096));reject(a,b,"mini_threads",change(m,"threads",2));
            reject(a,b,"visual_gpu",change(v,"compute","gpu"));reject(a,b,"visual_context",change(v,"context_tokens",4096));reject(a,b,"visual_threads",change(v,"threads",2));
            reject(a,b,"visual_v2",change(l,"model_profile",visual));reject(a,b,"text_v3",change(v,"model_profile",lfm));reject(a,b,"visual_mode",change(v,"visual_mode","auto"));
            reject(a,b,"gui2_observe",fields("hepta.local-runtime.v3",gui,"npu",4096,4,"observe"));
            rejectRaw(a,b,"present_empty",new byte[0]);rejectRaw(a,b,"present_oversized",new byte[4097]);rejectRaw(a,b,"present_malformed",new byte[]{'{'});
            rejectRaw(a,b,"present_unknown_field",new JSONObject(change(l,"extra",1)).toString().getBytes(StandardCharsets.UTF_8));
            devices(a,b,"npu_device",l,"HTP0");devices(a,b,"gpu_device",g,"GPUOpenCL");
            JSONObject r=new JSONObject().put("schema","hepta.lfm3-default.real-class-boundaries.v1").put("passed",true).put("case_count",cases.length()).put("checks",checks)
                .put("cases",cases).put("code_sources",sources).put("original_default",old.value).put("candidate_default",now.value)
                .put("production_jar",actual.toString()).put("production_jar_sha256",args[3]).put("parent_production_jar",jar.toString()).put("parent_production_jar_sha256",args[1]).put("production_overlay_classes",new JSONArray()).put("production_overlay",false).put("production_sources_compiled_in_test",false)
                .put("all_candidate_production_from_exact1000_jar",true).put("full_application_qualified",false).put("phone_operations",0).put("model_executions",0).put("apk_built",false);
            Files.write(out,(r.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
            System.out.println(new JSONObject().put("passed",true).put("cases",cases.length()).put("checks",checks).put("result",out.toString()).put("sha256",sha(out)));
        }
    }
}
