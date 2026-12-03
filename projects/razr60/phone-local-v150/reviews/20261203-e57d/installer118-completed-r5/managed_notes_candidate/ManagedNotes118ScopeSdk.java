package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ProfileIdentity;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.ProfileNotesTarget;

/** Actual SDK118 parser and ProfileTarget checks only. No Android ports or
 * installed-package claims. The emitted fixture identity is explicitly synthetic. */
public final class ManagedNotes118ScopeSdk {
    static final String OWNER="在工作资料里的 Moto 笔记新建并保存一条笔记，正文为“HEPTA118 本地验收 20261203 R1”，从笔记列表重新打开核对正文。";
    static final String OWNER_SHA="e0531e59f52a499933c22da3250a60fdc0f7ac6713b74f70bc92ce67abf01b1b";
    static final String BODY="HEPTA118 本地验收 20261203 R1";
    static final String NOTES="com.motorola.stylus";
    static int checks=0;
    interface Work {void run()throws Exception;}
    static void need(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    static String sha(byte[] raw)throws Exception{StringBuilder b=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(raw))b.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return b.toString();}
    static void loaded(Class<?> c,Path sdk)throws Exception{
        need(c.getProtectionDomain().getCodeSource()!=null&&Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(sdk.toRealPath()),"actual production class from exact SDK118: "+c.getName());
    }
    static void rejects(Work action)throws Exception{
        boolean rejected=false;try{action.run();}catch(IllegalArgumentException|IllegalStateException expected){rejected=true;}
        need(rejected,"actual production rejection required");
    }
    static ProfileTarget fixture(int user,long serial,int uid,String apk)throws Exception{
        return new ProfileTarget(new ProfileIdentity(user,serial,0,ProfileIdentity.MANAGED),uid,NOTES,
            NOTES+"/com.motorola.stylus.SyntheticHostOnlyLauncher",360003421L,
            Collections.singletonMap("base",apk),Collections.singleton(sha("explicit synthetic managed Notes HOST signer".getBytes(StandardCharsets.UTF_8))));
    }
    public static void main(String[] args)throws Exception{
        need(args.length==3,"exact SDK, owner file, create-only output");Path sdk=Paths.get(args[0]),ownerFile=Paths.get(args[1]),out=Paths.get(args[2]);
        need(!Files.exists(out),"new output");need(sha(Files.readAllBytes(sdk)).equals("fcd20fe22b8bea6757427b704b6938277521208b673504fa47b0db0e9209ca92"),"complete SDK identity");
        byte[] raw=Files.readAllBytes(ownerFile);need(raw.length==156&&sha(raw).equals(OWNER_SHA)&&new String(raw,StandardCharsets.UTF_8).equals(OWNER),"whole exact owner UTF8");
        for(Class<?> c:new Class<?>[]{NotesOwnerIntent.class,TaskAuthorization.class,TaskCompletionGate.Contract.class,ProfileTarget.class,ProfileIdentity.class,ProfileNotesTarget.class})loaded(c,sdk);
        NotesOwnerIntent.Result note=NotesOwnerIntent.parse(OWNER);
        need(note.supported&&note.requiredManagedProfile10&&note.saveAndReopenRequested&&!note.draftOnly&&note.quotedBody&&!note.grantsToolAuthority,"actual managed save/reopen owner");
        need(BODY.equals(note.body)&&BODY.equals(OWNER.substring(note.bodyStartUtf16,note.bodyEndUtf16)),"whole exact literal body and spans");
        TaskAuthorization auth=TaskAuthorization.parse(OWNER);auth.requireOwner(OWNER);
        TaskCompletionGate.Contract contract=TaskCompletionGate.Contract.parse(OWNER,auth);
        need(TaskCompletionGate.NOTES.equals(contract.kind)&&BODY.equals(contract.body),"actual production persistence completion contract");
        need(!NotesOwnerIntent.parse(OWNER+"\n").supported,"newline owner rejected by real parser");
        need(!NotesOwnerIntent.parse(OWNER+"然后购物付款。").supported,"additional action refused by real Notes parser");
        NotesOwnerIntent.Result personal=NotesOwnerIntent.parse(OWNER.replace("工作资料里的 ",""));
        need(!personal.requiredManagedProfile10,"personal owner cannot prove managed Notes intent");
        NotesOwnerIntent.Result changed=NotesOwnerIntent.parse(OWNER.replace("20261203 R1","20261203 R2"));
        need(changed.supported&&!BODY.equals(changed.body),"real parser may support another body but this exact reviewed candidate does not");
        rejects(()->auth.requireOwner(OWNER+" "));
        rejects(()->TaskAuthorization.parse(OWNER.replace("20261203 R1","20261203 R2")).requireOwner(OWNER));
        ProfileTarget target=fixture(10,10L,1010888,ProfileNotesTarget.BASE_APK_SHA256);
        ProfileNotesTarget.requireTarget(target);ProfileTarget decoded=ProfileTarget.fromWire(target.wire());
        need(decoded.wire().equals(target.wire())&&decoded.sha256.equals(target.sha256)&&decoded.fullUid==1010888,"actual SDK canonical synthetic profile roundtrip");
        rejects(()->ProfileNotesTarget.requireTarget(fixture(10,11L,1010888,ProfileNotesTarget.BASE_APK_SHA256)));
        rejects(()->ProfileNotesTarget.requireTarget(fixture(11,11L,1110888,ProfileNotesTarget.BASE_APK_SHA256)));
        rejects(()->ProfileNotesTarget.requireTarget(fixture(10,10L,1010888,sha("wrong APK".getBytes(StandardCharsets.UTF_8)))));
        rejects(()->fixture(10,10L,1110888,ProfileNotesTarget.BASE_APK_SHA256));
        JSONObject result=new JSONObject().put("schema","hepta.actual118.managed-notes-selected-scope-sdk.v1").put("all_pass",true)
            .put("checks",checks).put("sdk_sha256",sha(Files.readAllBytes(sdk))).put("owner",OWNER).put("owner_sha256",OWNER_SHA)
            .put("body",BODY).put("recognition",note.recognition).put("required_managed_profile_10",note.requiredManagedProfile10)
            .put("owner_authorization",new JSONObject(auth.evidence())).put("completion",new JSONObject(contract.evidence()))
            .put("synthetic_profile_wire",target.wire()).put("synthetic_profile_sha256",target.sha256).put("synthetic_full_uid",target.fullUid)
            .put("fixture_is_actual_installed_identity",false).put("production_classes_loaded_from_exact_sdk",true)
            .put("production_classes_overlaid",false).put("android_ports",new JSONArray()).put("phone_operations",0)
            .put("grants_dispatch_authority",false).put("business_verified",false);
        Files.write(out,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
        System.out.println(new JSONObject().put("all_pass",true).put("checks",checks).put("phone_operations",0).toString());
    }
}
