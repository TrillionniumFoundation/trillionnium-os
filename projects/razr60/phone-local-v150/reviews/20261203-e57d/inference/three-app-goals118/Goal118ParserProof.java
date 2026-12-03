package org.trillionnium.hepta.local;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Parse exact immutable owners with the actual compiled SDK118 classes.
 * No Android ports, production overlays, target creation, model or device calls. */
public final class Goal118ParserProof {
    private static void need(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static String sha(byte[] raw)throws Exception{
        StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))
            out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();
    }
    private static String owner(Path file)throws Exception{
        byte[] raw=Files.readAllBytes(file);
        String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw)).toString();
        need(!text.isEmpty()&&text.charAt(0)!='\uFEFF'&&text.indexOf('\n')<0&&text.indexOf('\r')<0&&text.indexOf('\0')<0,
                "exact UTF8 owner without BOM/newline required");
        need(Arrays.equals(raw,text.getBytes(StandardCharsets.UTF_8)),"owner bytes unchanged");return text;
    }
    private static JSONObject file(Path p,String owner)throws Exception{
        byte[] raw=Files.readAllBytes(p);return new JSONObject().put("path",p.toString()).put("bytes",raw.length)
                .put("sha256",sha(raw)).put("owner",owner).put("trailing_newline",false);
    }
    private static void loadedFrom(Class<?> type,Path sdk)throws Exception{
        need(type.getProtectionDomain().getCodeSource()!=null,"actual SDK CodeSource required");
        Path actual=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        need(actual.equals(sdk.toRealPath()),"production class must be loaded from exact SDK118 jar: "+type.getName());
    }
    public static void main(String[] args)throws Exception{
        need(args.length==3,"tasks directory, exact SDK jar, result path required");
        Path tasks=Paths.get(args[0]),sdk=Paths.get(args[1]),output=Paths.get(args[2]);
        need(!Files.exists(output),"create-only result");
        for(Class<?> c:new Class<?>[]{NativeAppGoal.class,NotesOwnerIntent.class,TaskAuthorization.class,TaskCompletionGate.Contract.class})
            loadedFrom(c,sdk);
        JSONObject result=new JSONObject().put("schema","hepta.actual118.three-owner-parser-proof.v1")
                .put("phone_operations",0).put("android_runtime",false).put("model_inference",false)
                .put("business_verified",false).put("installed_identity_verified",false)
                .put("owned_display_verified",false).put("execution_target_binding_created",false)
                .put("production_classes_loaded_from_exact_sdk",true).put("production_classes_overlaid",false)
                .put("host_android_ports",new JSONArray()).put("all_pass",false);
        JSONArray rows=new JSONArray();
        String flightOwner=owner(tasks.resolve("ctrip.txt"));
        NativeAppGoal flight=NativeAppGoal.parse(flightOwner,NativeAppGoal.CTRIP_PACKAGE);
        need(flight!=null&&NativeAppGoal.FLIGHT_RESULTS.equals(flight.kind)&&flight.ctripReadOnlyQuery(),"actual read-only Ctrip goal");
        flight.requireBinding(flightOwner,NativeAppGoal.CTRIP_PACKAGE);
        need("北京".equals(flight.fromCity)&&"上海".equals(flight.toCity)
                &&LocalDate.of(2026,12,5).equals(flight.departureDate)&&flight.adults==1&&flight.children==0&&flight.infants==0,
                "exact literal route/date/passengers");
        need(flight.toolCeiling.equals(new TreeSet<String>(Arrays.asList("open","click","type","scroll","back","wait","done"))),
                "Ctrip exact no-submit ceiling");
        rows.put(file(tasks.resolve("ctrip.txt"),flightOwner).put("goal",new JSONObject(flight.evidence())));
        String shopOwner=owner(tasks.resolve("xiaomi.txt"));
        NativeAppGoal shop=NativeAppGoal.parse(shopOwner,NativeAppGoal.XIAOMI_PACKAGE);
        need(shop!=null&&NativeAppGoal.PRODUCT_ORDER_PREVIEW.equals(shop.kind)&&shop.orderPreview!=null,"actual Xiaomi preview goal");
        shop.requireBinding(shopOwner,NativeAppGoal.XIAOMI_PACKAGE);
        need("AX3000T".equals(shop.productModel)&&"白色".equals(shop.orderPreview.requestedVariant)
                &&shop.orderPreview.quantity==1&&"500".equals(shop.orderPreview.capYuan),"exact product/variant/quantity/budget");
        need(shop.toolCeiling.equals(new TreeSet<String>(Arrays.asList("open","click","type","scroll","back","wait","done"))),
                "Xiaomi exact no-submit ceiling");
        Map<String,Object> order=shop.evidence();
        rows.put(file(tasks.resolve("xiaomi.txt"),shopOwner).put("goal",new JSONObject(order)));
        String notesOwner=owner(tasks.resolve("notes.txt"));
        NotesOwnerIntent.Result note=NotesOwnerIntent.parse(notesOwner);
        need(note.supported&&note.requiredManagedProfile10&&note.saveAndReopenRequested&&!note.draftOnly
                &&note.quotedBody&&!note.grantsToolAuthority,"actual managed Notes persistence owner");
        need("HEPTA118 本地验收 20261203 R1".equals(note.body)
                &&note.body.equals(notesOwner.substring(note.bodyStartUtf16,note.bodyEndUtf16)),"exact Notes body span");
        TaskAuthorization authorization=TaskAuthorization.parse(notesOwner);authorization.requireOwner(notesOwner);
        TaskCompletionGate.Contract completion=TaskCompletionGate.Contract.parse(notesOwner,authorization);
        need(TaskCompletionGate.NOTES.equals(completion.kind)&&note.body.equals(completion.body),"actual save/list/reopen completion contract");
        JSONObject notes=file(tasks.resolve("notes.txt"),notesOwner).put("goal",new JSONObject(completion.evidence()))
                .put("body",note.body).put("required_managed_profile_10",note.requiredManagedProfile10)
                .put("note_owner_recognition",note.recognition).put("goal_tool_ceiling",JSONObject.NULL)
                .put("goal_tool_ceiling_reason","Notes parser supplies a persistence contract, not NativeAppGoal or a tool grant")
                .put("unbound_owner_authorization",new JSONObject(authorization.evidence()))
                .put("unbound_authorization_is_not_dispatch_authority",true);
        rows.put(notes);
        need(NativeAppGoal.parse(flightOwner,NativeAppGoal.XIAOMI_PACKAGE)==null,"wrong package refused");
        need(NativeAppGoal.parse(shopOwner+" 然后支付。",NativeAppGoal.XIAOMI_PACKAGE)==null,"additional purchase/payment owner refused");
        need(!NotesOwnerIntent.parse(notesOwner+"\n").supported,"trailing newline refused");
        boolean changed=false;try{flight.requireBinding(flightOwner+" ",NativeAppGoal.CTRIP_PACKAGE);}catch(IllegalArgumentException expected){changed=true;}
        need(changed,"immutable owner replacement refused");
        result.put("goals",rows).put("negative_checks",4).put("all_pass",true);
        Files.write(output,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),java.nio.file.StandardOpenOption.CREATE_NEW);
        System.out.println(result.toString());
    }
}
