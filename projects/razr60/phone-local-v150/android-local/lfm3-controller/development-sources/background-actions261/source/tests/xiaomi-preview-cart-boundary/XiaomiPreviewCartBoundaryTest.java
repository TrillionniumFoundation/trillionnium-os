package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** Historical production-parser regression. No input, navigation, inference or SKU success. */
public final class XiaomiPreviewCartBoundaryTest {
    private static final String[] OBS = {
        "cdc20dede9994575b6bc1c08b0e1a193", "2e3db1c680414462969c28e5cd226f90"
    };
    private static final String[] SHA = {
        "b9e90d02a84dd10bbcaaaa8c5aa40579e7d76eb8539f7f2ad77bc6199cfa9d5f",
        "9695a68170af2474996861de229f1f189e6b020d3eb2ae5e9bcd019b1893309b"
    };
    private static final List<JSONObject> cases = new ArrayList<JSONObject>();
    private static int assertions;
    private static boolean candidate;
    private interface Work { void run() throws Exception; }
    private static void check(boolean value,String why) {
        assertions++; if(!value)throw new AssertionError(why);
    }
    private static boolean refused(Work work) throws Exception {
        try { work.run(); return false; }
        catch(IllegalArgumentException | IllegalStateException expected) { return true; }
    }
    private static void one(String name,Work work) {
        JSONObject row=new JSONObject().put("name",name);cases.add(row);
        try { work.run();row.put("passed",true); }
        catch(Throwable e) { row.put("passed",false).put("error",e.toString());e.printStackTrace(); }
    }
    private static String sha(byte[] raw) throws Exception {
        StringBuilder b=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))
            b.append(String.format(Locale.ROOT,"%02x",v&255));return b.toString();
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object value) {
        if(!(value instanceof Map))throw new IllegalArgumentException("actual object required");
        return (Map<String,Object>)value;
    }
    private static byte[] read(Path path) throws Exception { return Files.readAllBytes(path); }
    private static JSONObject json(byte[] raw) { return new JSONObject(new String(raw,StandardCharsets.UTF_8)); }

    public static void main(String[] args) throws Exception {
        if(args.length!=3)throw new IllegalArgumentException("candidate|baseline OUTPUT_JSON ORIGINAL_TASK_DIR");
        candidate="candidate".equals(args[0]);check(candidate||"baseline".equals(args[0]),"explicit comparison mode");
        Path output=Paths.get(args[1]),dir=Paths.get(args[2]);
        final JSONObject owner=json(read(dir.resolve("owner.json")));
        final JSONObject result=json(read(dir.resolve("result.json")));
        one("historical_task_remains_failed_and_not_a_sku_or_confirmation_positive",()->{
            check("failed".equals(result.getString("status"))&&!result.getBoolean("completion_verified"),
                    "original failed business result must not be converted into success");
            check(owner.getString("instruction").contains("不提交订单，不支付"),"original preview limits");
        });
        for(int i=0;i<OBS.length;i++) {
            final int index=i;final String obs=OBS[i];
            final byte[] raw=read(dir.resolve(obs+"-native-ax.json"));
            final JSONObject frame=json(read(dir.resolve("native-app-frame-"+obs+".json")));
            final Map<String,Object> receipt=json(raw).toMap();
            final ObservationCaptureEvidence capture=ObservationCaptureEvidence.fromSealedNativeAx(receipt,raw,sha(raw));
            final Map<String,Object> census=capture.sealedNativeAxCensus();
            one("original_"+obs+"_complete_native_pair_and_publication_bytes",()->{
                check(SHA[index].equals(sha(raw)),"pinned original receipt bytes");
                check(frame.getJSONObject("capture").getString("receipt_sha256").equals(sha(raw)),
                        "same actual published frame and receipt");
                check(frame.getJSONObject("capture").getInt("receipt_bytes")==raw.length,"original byte count");
                Map<String,Object> binding=map(receipt.get("binding"));
                check(obs.equals(binding.get("observation_id"))
                        &&"com.xiaomi.shop".equals(binding.get("package"))
                        &&owner.getString("instruction_utf8_sha256").equals(binding.get("owner_sha256")),
                        "original owner, observation and application");
                check(((Number)binding.get("display_id")).intValue()>1,"historical background-only capture");
                Map<String,Object> identity=map(binding.get("profile_action_identity"));
                check(((Number)identity.get("profile_user_id")).intValue()==10
                        &&((Number)identity.get("profile_full_uid")).intValue()==1010485,"actual managed instance");
                check(Boolean.TRUE.equals(census.get("complete"))&&Boolean.FALSE.equals(census.get("truncated")),
                        "complete real census, not synthetic SKU facts");
            });
            one("original_"+obs+"_changed_persistence_refused",()->{
                byte[] bad=raw.clone();bad[bad.length-1]^=1;
                check(refused(()->ObservationCaptureEvidence.fromSealedNativeAx(receipt,bad,sha(bad))),
                        "a changed original is not a new successful fixture");
            });
            Map<String,NativeActionSnapshotCheck.Node> rows=new TreeMap<String,NativeActionSnapshotCheck.Node>();
            for(Object value:(List<?>)census.get("nodes")) {
                NativeActionSnapshotCheck.Node node=new NativeActionSnapshotCheck.Node(map(value));
                check(rows.put(node.path,node)==null,"real census has unique paths");
            }
            for(final String path:Arrays.asList("0/9","0/10")) {
                final NativeActionSnapshotCheck.Node node=rows.get(path);
                check(node!=null&&node.click()&&node.label.contains("购物车"),"actual visible cart control");
                final String nodeId="0/9".equals(path)?"n9":"n10";
                one("original_"+obs+"_"+path.replace('/','_')+"_cart_target_and_route_boundary",()->{
                    boolean targetRefused=refused(()->new NativeXiaomiOrderPreviewProtocol.Target(
                            nodeId,node.label,node.path,(String)node.v.get("ref_signature_sha256"),false));
                    boolean routeRefused=refused(()->new NativeXiaomiOrderPreviewProtocol.NavigationRoute(
                            SHA[index],SHA[index],node.path,node.label));
                    check(targetRefused==candidate&&routeRefused==candidate,
                            candidate?"captured cart controls cannot become preview targets/routes":
                            "baseline permissive value constructors reproduced; no action was performed");
                    check(NativeXiaomiOrderPreviewProtocol.safeTargetLabel(node.label)!=candidate,
                            "the action comparator shares the same boundary");
                });
            }
        }
        if(candidate) {
            for(final String label:Arrays.asList("加入购物车","购物车","加购","移入购物车","加入购物袋",
                    "Add to Cart","ADD TO BASKET","Add to Bag","Shopping Cart","加\u200b入 购物车",
                    "Ａｄｄ ｔｏ Ｃａｒｔ","提交订单","去支付","确认下单","Pay Now","Submit Order")) {
                one("explicit_host_label_negative_"+Integer.toHexString(label.hashCode()),()->{
                    check(refused(()->new NativeXiaomiOrderPreviewProtocol.Target("n1",label,"0/1",SHA[0],false)),
                            "normalized forbidden target cannot enter the protocol");
                    check(refused(()->new NativeXiaomiOrderPreviewProtocol.NavigationRoute(SHA[0],SHA[1],"0/1",label)),
                            "normalized forbidden route cannot enter the protocol");
                });
            }
            one("value_level_variant_and_quantity_support_is_preserved_without_qualifying_a_page",()->{
                NativeXiaomiOrderPreviewProtocol.Target variant=
                        new NativeXiaomiOrderPreviewProtocol.Target("n1","白色","0/1",SHA[0],false);
                NativeXiaomiOrderPreviewProtocol.Target quantity=
                        new NativeXiaomiOrderPreviewProtocol.Target("n2","数量","0/2",SHA[1],true);
                check(!variant.editable&&quantity.editable,"existing bounded preview values remain representable");
                check(NativeXiaomiOrderPreviewProtocol.safeTargetLabel("立即购买"),
                        "text alone is not a qualified route; a future actual page adapter is still mandatory");
            });
        }
        boolean passed=true;for(JSONObject row:cases)passed&=row.getBoolean("passed");
        JSONObject report=new JSONObject().put("schema","hepta.xiaomi-preview-cart-boundary.host.v1")
                .put("mode",args[0]).put("passed",passed).put("case_count",cases.size()).put("assertions",assertions)
                .put("phone_effects",0).put("native_model_executed",false).put("sku_reader_qualified",false)
                .put("confirmation_reached",false).put("business_verified",false).put("cases",cases);
        Files.write(output,(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
        System.out.println(report.toString(2));if(!passed)System.exit(1);
    }
}
