package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import org.json.*;
import org.trillionnium.hepta.background.*;

/** Current catalogue semantics on authored identities. No Android service or device runs. */
public final class CurrentProfileCatalogueHostTest {
    static int assertions;
    static final List<String> names=new ArrayList<String>();
    static final int OWNER=10245;
    static final String REQUEST="11111111-2222-4333-8444-555555555555";
    static final String HASH=String.join("",Collections.nCopies(64,"a"));
    interface Work { void run() throws Exception; }
    static void yes(boolean value,String why){assertions++;if(!value)throw new AssertionError(why);}
    static void test(String name,Work work)throws Exception{work.run();names.add(name);}
    static void no(Work work)throws Exception{try{work.run();}catch(Exception expected){assertions++;return;}throw new AssertionError("invalid catalogue accepted");}
    static ProfileTarget target(String pkg,int user,long serial){
        String component=ProfileTarget.NOTES.equals(pkg)?ProfileNotesTarget.CLASS:ProfileTarget.XIAOMI.equals(pkg)?"com.xiaomi.shop2.activity.MainActivity":"ctrip.android.view.SplashActivity";
        String apk=ProfileTarget.NOTES.equals(pkg)?ProfileNotesTarget.BASE_APK_SHA256:HASH;
        return new ProfileTarget(new ProfileIdentity(user,serial,0,ProfileIdentity.MANAGED),user*100000+10367,
            pkg,pkg+"/"+component,1,Collections.singletonMap("base",apk),Collections.singleton(HASH));
    }
    static JSONObject receipt(Object... rows){return new JSONObject().put("schema","hepta.profile-catalogue.v1").put("owner_uid",OWNER).put("request_id",REQUEST).put("targets",new JSONArray(Arrays.asList(rows)));}
    static List<ProfileTarget> decode(JSONObject value)throws Exception{return ProfileCatalogueClient.decode(value.toString(),OWNER,REQUEST);}
    public static void main(String[] args)throws Exception{
        ProfileTarget c=target(ProfileTarget.CTRIP,10,10),x=target(ProfileTarget.XIAOMI,10,10),n=target(ProfileTarget.NOTES,10,10);
        test("three_compiled_packages_same_profile_distinct",()->{
            List<ProfileTarget> got=decode(receipt(c.wire(),x.wire(),n.wire()));
            yes(got.size()==3&&got.get(0).same(c)&&got.get(1).same(x)&&got.get(2).same(n),"exact identities retained");
            yes("Moto笔记".equals(got.get(2).appLabel()),"compiled Notes label");
            try{got.clear();throw new AssertionError("mutable catalogue");}catch(UnsupportedOperationException expected){assertions++;}
        });
        test("four_profiles_eight_general_instances_plus_one_bound_notes",()->{
            List<Object> rows=new ArrayList<Object>();
            for(int u=10;u<14;u++)for(String pkg:Arrays.asList(ProfileTarget.CTRIP,ProfileTarget.XIAOMI))rows.add(target(pkg,u,u).wire());
            rows.add(n.wire());yes(decode(receipt(rows.toArray())).size()==9,"Notes support does not collapse distinct instances");
        });
        test("fifth_profile_rejected",()->{
            List<Object> rows=new ArrayList<Object>();for(int u=10;u<15;u++)rows.add(target(ProfileTarget.XIAOMI,u,u).wire());
            no(()->decode(receipt(rows.toArray())));
        });
        test("more_than_twelve_rows_rejected",()->{
            Object[] rows=new Object[13];Arrays.fill(rows,x.wire());no(()->decode(receipt(rows)));
        });
        test("same_instance_duplicate_rejected",()->no(()->decode(receipt(n.wire(),n.wire()))));
        test("duplicate_cannot_hide_different_apk",()->{
            ProfileTarget other=new ProfileTarget(x.profile,x.fullUid,x.packageName,x.component,x.versionCode,
                Collections.singletonMap("base",String.join("",Collections.nCopies(64,"b"))),x.signerSha256);
            no(()->decode(receipt(x.wire(),other.wire())));
        });
        test("one_user_two_serials_rejected",()->no(()->decode(receipt(c.wire(),target(ProfileTarget.XIAOMI,10,11).wire()))));
        test("one_serial_two_users_rejected",()->no(()->decode(receipt(c.wire(),target(ProfileTarget.XIAOMI,11,10).wire()))));
        test("notes_wrong_user_rejected",()->no(()->target(ProfileTarget.NOTES,11,10)));
        test("notes_wrong_serial_rejected",()->no(()->target(ProfileTarget.NOTES,10,11)));
        test("notes_wrong_apk_rejected",()->no(()->new ProfileTarget(n.profile,n.fullUid,n.packageName,n.component,n.versionCode,Collections.singletonMap("base",HASH),n.signerSha256)));
        test("notes_split_apk_not_silently_admitted",()->{
            Map<String,String> apks=new TreeMap<String,String>(n.apkHashes);apks.put("split:other",HASH);
            no(()->new ProfileTarget(n.profile,n.fullUid,n.packageName,n.component,n.versionCode,apks,n.signerSha256));
        });
        test("arbitrary_package_rejected",()->no(()->target("com.example.uncompiled",10,10)));
        test("owner_mismatch_rejected",()->no(()->decode(receipt(n.wire()).put("owner_uid",OWNER+1))));
        test("request_mismatch_rejected",()->no(()->decode(receipt(n.wire()).put("request_id",REQUEST+"0"))));
        test("nonwire_row_rejected",()->no(()->decode(receipt(7))));
        test("trailing_json_rejected",()->no(()->ProfileCatalogueClient.decode(receipt(n.wire()).toString()+"{}",OWNER,REQUEST)));
        test("empty_catalogue_has_no_substitution",()->yes(decode(receipt()).isEmpty(),"empty remains empty"));
        test("decoded_identity_does_not_grant_effect",()->{
            ProfileTarget got=decode(receipt(n.wire())).get(0);
            yes(Boolean.FALSE.equals(got.evidence().get("grants_action_authority")),"catalogue is not effect authority");
        });
        JSONObject report=new JSONObject().put("passed",true).put("cases",names.size()).put("assertions",assertions)
            .put("case_names",new JSONArray(names)).put("synthetic_identities",true).put("phone_operations",0).put("production_modified",false);
        Files.write(Paths.get(args[0]),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(report);
    }
}
