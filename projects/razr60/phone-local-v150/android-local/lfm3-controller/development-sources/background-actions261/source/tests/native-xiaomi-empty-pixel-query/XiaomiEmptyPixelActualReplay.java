package org.trillionnium.hepta.local;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Optional read-only replay of an externally supplied original task export.
 * No recorded node, screenshot, owner prompt or task ID is embedded here.
 * Reconstructed immutable history is never a live input permission. */
public final class XiaomiEmptyPixelActualReplay {
    interface Work { void run() throws Exception; }
    static int assertions; static final List<Map<String,Object>> cases=new ArrayList<Map<String,Object>>();
    static boolean candidate;
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void one(String name,Work work){
        int n=assertions;Map<String,Object> r=new LinkedHashMap<String,Object>();r.put("name",name);cases.add(r);
        try{work.run();r.put("passed",true);}catch(Throwable t){r.put("passed",false);r.put("error",t.toString());t.printStackTrace();}
        r.put("assertions",assertions-n);
    }
    static void rejects(Work work)throws Exception{
        boolean rejected=false;
        try{work.run();}catch(IllegalArgumentException|IllegalStateException|IOException e){rejected=true;}
        check(rejected,"production must refuse the specified invalid evidence");
    }
    static String sha(byte[] b)throws Exception{byte[] d=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();for(byte v:d)s.append(String.format("%02x",v&255));return s.toString();}
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object x){return(Map<String,Object>)x;}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> rows(Map<String,Object> x){return(List<Map<String,Object>>)x.get("nodes");}
    @SuppressWarnings("unchecked") static Object copy(Object x){
        if(x instanceof Map){Map<String,Object> n=new LinkedHashMap<String,Object>();for(Map.Entry<String,Object> e:((Map<String,Object>)x).entrySet())n.put(e.getKey(),copy(e.getValue()));return n;}
        if(x instanceof List){List<Object> n=new ArrayList<Object>();for(Object v:(List<?>)x)n.add(copy(v));return n;}return x;
    }
    static Map<String,Object> json(byte[] raw){String s=new String(raw,StandardCharsets.UTF_8);if(!Arrays.equals(raw,s.getBytes(StandardCharsets.UTF_8)))throw new IllegalArgumentException("UTF-8 input required");return new JSONObject(s).toMap();}
    static long num(Map<String,Object> m,String k){return((Number)m.get(k)).longValue();}
    static String str(Map<String,Object> m,String k){return(String)m.get(k);}
    static Map<String,Object> row(Map<String,Object> c,String path){for(Map<String,Object> r:rows(c))if(path.equals(r.get("path")))return r;throw new IllegalArgumentException("missing native path "+path);}
    static void empty(PixelNativeCensusEvidence p,String installed,String goal)throws Exception{
        Method m=PixelNativeCensusEvidence.class.getDeclaredMethod("requireEmptyQuerySource",String.class,String.class);m.setAccessible(true);
        try{m.invoke(p,installed,goal);}catch(InvocationTargetException e){Throwable c=e.getCause();if(c instanceof Exception)throw(Exception)c;throw e;}
    }
    static NativeActionSnapshotCheck.Snapshot snapshot(PixelNativeCensusEvidence p)throws Exception{
        Field f=PixelNativeCensusEvidence.class.getDeclaredField("snapshot");f.setAccessible(true);return(NativeActionSnapshotCheck.Snapshot)f.get(p);
    }
    static final class Original {
        final Path directory; final Map<String,Object> before,receipt,binding,census,timeline;
        final byte[] receiptBytes,pngBytes;final String id,installed,goal;
        Original(Path directory,int step)throws Exception{
            this.directory=directory;before=json(Files.readAllBytes(directory.resolve(String.format("step-%02d-before.json",step))));
            id=str(before,"observation_id");check(id!=null&&id.matches("[0-9a-f]{32}"),"actual original observation ID");
            receiptBytes=Files.readAllBytes(directory.resolve(id+"-pixels-native-census.json"));receipt=json(receiptBytes);
            pngBytes=Files.readAllBytes(directory.resolve(id+".png"));binding=map(receipt.get("binding"));census=map(receipt.get("census"));timeline=map(receipt.get("capture_stages"));
            installed=str(receipt,"installed_set_sha256");goal=str(map(census.get("identity")),"native_goal_sha256");
            check("pixels".equals(before.get("capture_kind"))&&"pixels".equals(receipt.get("capture_kind")),"actual ordinary PIXELS sources");
            check(rows(census).size()==154&&num(census,"visited")==154,"actual complete 154-node source");
            check(sha(pngBytes).equals(receipt.get("png_sha256"))&&pngBytes.length==num(receipt,"png_bytes"),"actual original PNG hash and size");
            Map<String,Object> summary=map(before.get("pixels_native_census"));
            check(sha(receiptBytes).equals(summary.get("receipt_sha256"))&&receiptBytes.length==num(summary,"receipt_bytes"),"actual published receipt hash and size");
            check(id.equals(binding.get("observation_id"))&&id.equals(str(receipt,"png_file").substring(0,32)),"one original frame/PNG identity");
        }
        PixelNativeCensusEvidence unpersisted(Map<String,Object> c,byte[] png)throws Exception{
            PixelNativeCensusEvidence.Png pixels=PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(png),(int)num(receipt,"png_width"),(int)num(receipt,"png_height"));
            return PixelNativeCensusEvidence.fromCapturedGraph(c,id,num(binding,"captured_elapsed_ms"),installed,pixels,timeline);
        }
        PixelNativeCensusEvidence seal()throws Exception{
            PixelNativeCensusEvidence p=unpersisted(census,pngBytes);
            check(Arrays.equals(p.receiptBytes(),receiptBytes),"production reconstruction equals every original persisted byte");
            return p.withPersistedReceipt(receiptBytes);
        }
        PixelNativeCensusEvidence mutation(Map<String,Object> c)throws Exception{
            PixelNativeCensusEvidence p=unpersisted(c,pngBytes);return p.withPersistedReceipt(p.receiptBytes());
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("candidate|baseline OUTPUT_JSON ORIGINAL_TASK_DIRECTORY");
        candidate="candidate".equals(args[0]);if(!candidate&&!"baseline".equals(args[0]))throw new IllegalArgumentException("explicit comparison mode");
        Path dir=Paths.get(args[2]);
        for(int step=3;step<=5;step++){
            final int n=step;final Original a=new Original(dir,n);
            one("original_"+n+"_full_png_receipt_reconstruction_and_readonly_contract",()->{
                PixelNativeCensusEvidence p=a.seal();check(p.receiptSha256.equals(sha(a.receiptBytes)),"original receipt fingerprint");
                NativeActionSnapshotCheck.Snapshot s=snapshot(p);check(s.sha.equals(a.receipt.get("snapshot_sha256")),"original full snapshot fingerprint");
                NativeXiaomiSearchInputObservation.compare(s,s);
                check("".equals(row(a.census,"0/1").get("text")),"actual empty query editor");
                check(Boolean.FALSE.equals(p.summary().get("grants_action_authority"))&&Boolean.FALSE.equals(p.summary().get("business_completion_verified")),"history never authorizes input or completion");
                if(candidate)empty(p,a.installed,a.goal);
                else{boolean absent=false;try{PixelNativeCensusEvidence.class.getDeclaredMethod("requireEmptyQuerySource",String.class,String.class);}catch(NoSuchMethodException expected){absent=true;}check(absent,"baseline has no pixel empty-query bridge");}
            });
            one("original_"+n+"_persisted_receipt_must_be_byte_exact",()->{
                PixelNativeCensusEvidence p=a.unpersisted(a.census,a.pngBytes);
                byte[] changed=a.receiptBytes.clone();changed[changed.length-1]^=1;
                rejects(()->p.withPersistedReceipt(changed));rejects(()->p.withPersistedReceipt(Arrays.copyOf(a.receiptBytes,a.receiptBytes.length-1)));
            });
            one("original_"+n+"_original_png_must_be_complete_and_have_same_geometry",()->{
                rejects(()->a.unpersisted(a.census,Arrays.copyOf(a.pngBytes,a.pngBytes.length-1)));
                byte[] invalid=a.pngBytes.clone();invalid[0]^=1;rejects(()->a.unpersisted(a.census,invalid));
                rejects(()->PixelNativeCensusEvidence.readPng(new ByteArrayInputStream(a.pngBytes),(int)num(a.receipt,"png_width")+1,(int)num(a.receipt,"png_height")));
            });
            if(candidate){
                one("original_"+n+"_wrong_install_goal_or_unpersisted_rejected",()->{
                    PixelNativeCensusEvidence p=a.seal();String wrong=NativeAppEvidence.hash("explicit host negative");
                    rejects(()->empty(p,wrong,a.goal));rejects(()->empty(p,a.installed,wrong));
                    rejects(()->empty(p,null,a.goal));rejects(()->empty(p,a.installed,null));
                    rejects(()->empty(a.unpersisted(a.census,a.pngBytes),a.installed,a.goal));
                });
                one("original_"+n+"_nonempty_editor_cannot_enter_empty_query_path",()->{
                    Map<String,Object> c=map(copy(a.census));row(c,"0/1").put("text","AX3000T");
                    rejects(()->empty(a.mutation(c),a.installed,a.goal));
                });
                one("original_"+n+"_missing_metadata_and_incomplete_source_rejected",()->{
                    for(String k:Arrays.asList("complete","truncated","pending","child_slots_omitted","node_budget_omissions","text_budget_omissions","ime_visibility")){
                        Map<String,Object> c=map(copy(a.census));c.put(k,"complete".equals(k)?Boolean.FALSE:"truncated".equals(k)?Boolean.TRUE:"ime_visibility".equals(k)?"unknown":Integer.valueOf(1));
                        rejects(()->empty(a.mutation(c),a.installed,a.goal));
                    }
                    Map<String,Object> c=map(copy(a.census));c.remove("profile_window");rejects(()->a.mutation(c));
                });
                one("original_"+n+"_selected_editor_identity_and_state_remain_required",()->{
                    for(String k:Arrays.asList("password","editable","enabled","focused","class","parent_class","path","package")){
                        Map<String,Object> c=map(copy(a.census));Map<String,Object> q=row(c,"0/1");Object old=q.get(k);
                        q.put(k,old instanceof Boolean?!((Boolean)old):"explicit_wrong_"+k);
                        rejects(()->empty(a.mutation(c),a.installed,a.goal));
                    }
                });
            }
            check(Arrays.equals(Files.readAllBytes(dir.resolve(a.id+"-pixels-native-census.json")),a.receiptBytes),"original receipt input unchanged");
            check(Arrays.equals(Files.readAllBytes(dir.resolve(a.id+".png")),a.pngBytes),"original PNG input unchanged");
        }
        boolean passed=true;for(Map<String,Object> c:cases)passed&=Boolean.TRUE.equals(c.get("passed"));
        Map<String,Object> out=new LinkedHashMap<String,Object>();out.put("schema","hepta.xiaomi-empty-pixel-actual-replay.v1");out.put("mode",args[0]);out.put("passed",passed);out.put("cases",cases);out.put("case_count",cases.size());out.put("assertions",assertions);out.put("phone_operations",0);out.put("recorded_history_is_live_permission",false);out.put("business_success_claimed",false);
        Files.write(Paths.get(args[1]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(new JSONObject(out).toString());if(!passed)throw new AssertionError("actual immutable replay failed");
    }
}
