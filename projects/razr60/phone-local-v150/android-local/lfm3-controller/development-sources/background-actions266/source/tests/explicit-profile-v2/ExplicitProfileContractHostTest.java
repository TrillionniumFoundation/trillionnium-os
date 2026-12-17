package org.trillionnium.hepta.background;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.json.JSONObject;

/** HOST-authored contract vectors plus direct byte-for-byte comparison with the
 * frozen actual202 application JAR. This test supplies no Android/PM observations. */
public final class ExplicitProfileContractHostTest {
    private static int assertions,cases;
    private interface Attempt {void run()throws Exception;}
    private static void need(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    private static void rejects(String name,Attempt action)throws Exception{
        cases++;try{action.run();throw new AssertionError("accepted "+name);}catch(IllegalArgumentException|BrokerProtocol.Refusal expected){assertions++;}
    }
    private static String repeat(char c){char[] a=new char[64];Arrays.fill(a,c);return new String(a);}
    private static String unknownSchema(String wire)throws Exception{
        byte[] original=java.util.Base64.getUrlDecoder().decode(wire);
        java.io.DataInputStream in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(original));String schema=in.readUTF();
        int prefix=original.length-in.available();java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
        java.io.DataOutputStream out=new java.io.DataOutputStream(bytes);out.writeUTF(schema+".unknown");out.write(original,prefix,original.length-prefix);out.flush();
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
    }
    private static final ProfileIdentity PROFILE=new ProfileIdentity(10,10L,0,ProfileIdentity.MANAGED);
    private static final Set<String> SIGNERS=Collections.singleton(repeat('2'));
    private static ExplicitProfileTarget target(){return new ExplicitProfileTarget(PROFILE,1010170,"com.zui.filemanager",
            "com.zui.filemanager/fixture.ReadOnlyHome",77090227L,Collections.singletonMap("base",repeat('1')),SIGNERS);}
    private static BrokerProtocol.Config config(ProfileInstallation target,boolean explicit,String cleanup)throws Exception{
        String gen="12345678-1234-1234-1234-123456789abc";
        PublicOwnGroupPolicy.Scope scope=new PublicOwnGroupPolicy.Scope(repeat('a').substring(0,32),repeat('b'),gen,10481,target,1000,61000,7);
        return BrokerProtocol.Config.parse(new String[]{"--socket","hepta-bg-"+gen,"--owner-uid","10481","--generation",gen,
                "--allowed-packages",target.packageName,"--ttl-ms","60000","--expires-elapsed-ms","61000",
                explicit?"--explicit-profile-target-v2":"--profile-target",target.wire(),"--public-own-group-scope",scope.wire(),
                "--retained-cleanup-token-sha256",cleanup});
    }
    private static byte[] request(BrokerProtocol.Config config,int version,String op)throws Exception{
        JSONObject j=new JSONObject().put("version",version).put("request_id",UUID.randomUUID().toString())
                .put("generation",config.generation).put("deadline_elapsed_ms",5000).put("op",op)
                .put("target_sha256",config.profileTarget.sha256).put("display_scope_sha256",config.publicOwnGroupScope.sha256);
        if(Arrays.asList("launch","back","prepare","window").contains(op))j.put("package",config.profileTarget.packageName);
        if("window".equals(op))j.put("window_id",3).put("task_id",3001);
        return j.toString().getBytes(StandardCharsets.UTF_8);
    }
    private static byte[] retained(BrokerProtocol.Config config,int version,String op,String nonce)throws Exception{
        return new JSONObject().put("version",version).put("op",op).put("request_id",UUID.randomUUID().toString())
                .put("generation",config.generation).put("task_id",config.publicOwnGroupScope.taskId)
                .put("display_scope_sha256",config.publicOwnGroupScope.sha256).put("profile_target_sha256",config.profileTarget.sha256)
                .put("nonce",nonce).put("started_elapsed_ms",64000).put("deadline_elapsed_ms",65000)
                .toString().getBytes(StandardCharsets.UTF_8);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("qualified202 jar required");
        try(URLClassLoader old=new URLClassLoader(new URL[]{new java.io.File(args[0]).toURI().toURL()},null)){
            Class<?> identity=old.loadClass("org.trillionnium.hepta.background.ProfileIdentity");
            Class<?> legacy=old.loadClass("org.trillionnium.hepta.background.ProfileTarget");
            Object oldProfile=identity.getConstructor(int.class,long.class,int.class,String.class).newInstance(10,10L,0,ProfileIdentity.MANAGED);
            for(String pkg:ProfileTarget.PACKAGES){
                cases++;String apk=ProfileTarget.NOTES.equals(pkg)?ProfileNotesTarget.BASE_APK_SHA256:repeat('1');
                Map<String,String> hashes=Collections.singletonMap("base",apk);String component=pkg+"/fixture.Launcher";
                Object before=legacy.getConstructor(identity,int.class,String.class,String.class,long.class,Map.class,Set.class)
                        .newInstance(oldProfile,1010367,pkg,component,123L,hashes,SIGNERS);
                ProfileTarget after=new ProfileTarget(PROFILE,1010367,pkg,component,123L,hashes,SIGNERS);
                need(after.wire().equals(legacy.getMethod("wire").invoke(before)),"legacy canonical bytes "+pkg);
                need(after.sha256.equals(legacy.getField("sha256").get(before)),"legacy sha "+pkg);
                need(after.apkSetSha256.equals(legacy.getField("apkSetSha256").get(before)),"legacy APK-set hash "+pkg);
                need(after.evidence().equals(legacy.getMethod("evidence").invoke(before)),"legacy evidence "+pkg);
                need(after.appLabel().equals(legacy.getMethod("appLabel").invoke(before)),"legacy label "+pkg);
                need(after.same(ProfileTarget.fromWire(after.wire())),"legacy round trip "+pkg);
            }
        }
        ExplicitProfileTarget explicit=target();ProfileTarget legacy=new ProfileTarget(PROFILE,1010367,ProfileTarget.CTRIP,
                ProfileTarget.CTRIP+"/fixture.Launcher",123L,Collections.singletonMap("base",repeat('1')),SIGNERS);
        cases++;need(explicit.same(ExplicitProfileTarget.fromWire(explicit.wire())),"explicit round trip");
        need(!explicit.same(legacy),"cross domain differs");need(!ProfileTarget.supportsPackage(explicit.packageName),"old package set unchanged");
        rejects("new wire in legacy decoder",()->ProfileTarget.fromWire(explicit.wire()));
        rejects("legacy wire in new decoder",()->ExplicitProfileTarget.fromWire(legacy.wire()));
        rejects("unknown schema legacy",()->ProfileTarget.fromWire(unknownSchema(legacy.wire())));
        rejects("unknown schema explicit",()->ExplicitProfileTarget.fromWire(unknownSchema(explicit.wire())));
        rejects("padding explicit wire",()->ExplicitProfileTarget.fromWire(explicit.wire()+"="));
        rejects("unknown package legacy constructor",()->new ProfileTarget(PROFILE,1010170,explicit.packageName,explicit.component,1,
                explicit.apkHashes,SIGNERS));
        for(String pkg:ProfileTarget.PACKAGES)rejects("legacy provider via new domain "+pkg,()->new ExplicitProfileTarget(PROFILE,1010170,pkg,pkg+"/fixture.Launcher",1,explicit.apkHashes,SIGNERS));
        rejects("controller selected",()->new ExplicitProfileTarget(PROFILE,1010481,"org.trillionnium.hepta.local","org.trillionnium.hepta.local/fixture.Launcher",1,explicit.apkHashes,SIGNERS));
        rejects("cross user UID",()->new ExplicitProfileTarget(PROFILE,10170,explicit.packageName,explicit.component,1,explicit.apkHashes,SIGNERS));
        rejects("foreign component",()->new ExplicitProfileTarget(PROFILE,1010170,explicit.packageName,"other.pkg/Other",1,explicit.apkHashes,SIGNERS));
        rejects("missing base",()->new ExplicitProfileTarget(PROFILE,1010170,explicit.packageName,explicit.component,1,Collections.singletonMap("split:x",repeat('1')),SIGNERS));
        rejects("unknown signer",()->new ExplicitProfileTarget(PROFILE,1010170,explicit.packageName,explicit.component,1,explicit.apkHashes,Collections.singleton("bad")));
        ExplicitProfileChoice choice=new ExplicitProfileChoice(PROFILE,explicit.fullUid,explicit.packageName,explicit.component,explicit.versionCode,"File manager fixture");
        rejects("unknown catalogue choice schema",()->ExplicitProfileChoice.fromWire(unknownSchema(choice.wire())));
        cases++;need(choice.wire().equals(ExplicitProfileChoice.fromWire(choice.wire()).wire()),"choice round trip");choice.requireTarget(explicit);assertions++;
        rejects("label control",()->new ExplicitProfileChoice(PROFILE,explicit.fullUid,explicit.packageName,explicit.component,explicit.versionCode,"line\nsecond"));
        rejects("choice UID changed",()->choice.requireTarget(new ExplicitProfileTarget(PROFILE,1010171,explicit.packageName,explicit.component,explicit.versionCode,explicit.apkHashes,SIGNERS)));
        rejects("choice serial changed",()->choice.requireTarget(new ExplicitProfileTarget(new ProfileIdentity(10,11,0,ProfileIdentity.MANAGED),explicit.fullUid,explicit.packageName,explicit.component,explicit.versionCode,explicit.apkHashes,SIGNERS)));
        rejects("choice version changed",()->choice.requireTarget(new ExplicitProfileTarget(PROFILE,explicit.fullUid,explicit.packageName,explicit.component,explicit.versionCode+1,explicit.apkHashes,SIGNERS)));
        String nonce=repeat('5'),commit=ProfileIdentity.sha(nonce);
        BrokerProtocol.Config v5=config(explicit,true,commit),v4=config(legacy,false,commit);
        cases++;need(v5.protocolVersion()==5&&v4.protocolVersion()==4,"distinct protocol versions");
        rejects("new target under old argument",()->config(explicit,false,commit));
        rejects("old target under new argument",()->config(legacy,true,commit));
        for(String op:Arrays.asList("create","launch","state","display_policy","window","close")){
            cases++;BrokerProtocol.Request r=BrokerProtocol.Request.parse(request(v5,5,op));r.authenticate(v5,10481);assertions++;
            rejects("foreign peer "+op,()->r.authenticate(v5,10482));rejects("old domain request "+op,()->r.authenticate(v4,10481));
        }
        for(String op:Arrays.asList("back","prepare","prepare_done","permission_window","calendar_date","calendar_probe","profile_notes_target","profile_notes_create","tap","swipe","home","notes.create"))
            rejects("read-only blocks "+op,()->BrokerProtocol.Request.parse(request(v5,5,op)));
        cases++;BrokerProtocol.RetainedCleanupRequest.parse(retained(v5,2,"cleanup_retained_explicit_readonly",nonce)).authenticate(v5,10481,64001);assertions++;
        cases++;BrokerProtocol.RetainedCleanupRequest.parse(retained(v4,1,"cleanup_retained_profile",nonce)).authenticate(v4,10481,64001);assertions++;
        rejects("old retained cannot reach explicit",()->BrokerProtocol.RetainedCleanupRequest.parse(retained(v5,1,"cleanup_retained_profile",nonce)).authenticate(v5,10481,64001));
        rejects("explicit retained cannot reach old",()->BrokerProtocol.RetainedCleanupRequest.parse(retained(v4,2,"cleanup_retained_explicit_readonly",nonce)).authenticate(v4,10481,64001));
        rejects("wrong retained preimage",()->BrokerProtocol.RetainedCleanupRequest.parse(retained(v5,2,"cleanup_retained_explicit_readonly",repeat('6'))).authenticate(v5,10481,64001));
        rejects("unexpired retained",()->BrokerProtocol.RetainedCleanupRequest.parse(retained(v5,2,"cleanup_retained_explicit_readonly",nonce)).authenticate(v5,10481,60000));
        System.out.println(new JSONObject().put("passed",true).put("cases",cases).put("assertions",assertions)
                .put("legacy202_byte_comparison",true).put("android_io_executed",false).put("phone_operations",0));
    }
}
