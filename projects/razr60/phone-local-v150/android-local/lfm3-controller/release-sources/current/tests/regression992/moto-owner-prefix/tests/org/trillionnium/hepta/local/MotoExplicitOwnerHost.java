package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.FixedIntentTools;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Genuine production parser checks; no Android, model, input or production stubs. */
public final class MotoExplicitOwnerHost {
    static final JSONArray cases = new JSONArray();
    static int checks, provenanceChecks;
    static boolean baseline;
    static String origin, supportOrigin;
    static void need(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    static void source(Class<?> c)throws Exception{
        String expected=c==NotesOwnerIntent.class?origin:supportOrigin;
        need(Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString().equals(expected),c.getName()+" CodeSource");
        Enumeration<java.net.URL> e=c.getClassLoader().getResources(c.getName().replace('.','/')+".class");
        int n=0;boolean overlay=c==NotesOwnerIntent.class&&!origin.equals(supportOrigin);
        while(e.hasMoreElements()){
            java.net.URL u=e.nextElement();n++;
            if(overlay){
                if("jar".equals(u.getProtocol())){
                    Path jar=Path.of(((java.net.JarURLConnection)u.openConnection()).getJarFileURL().toURI()).toRealPath();
                    if(!jar.toString().equals(supportOrigin))throw new AssertionError("foreign parent resource");
                }else if(!Path.of(u.toURI()).toRealPath().startsWith(Path.of(origin)))throw new AssertionError("foreign candidate resource");
            }
        }
        need(n==(overlay?2:1),c.getName()+" exact source resources");
    }
    static void accept(String name,String owner,String title,String body,boolean newMoto)throws Exception{
        int start=checks;
        NotesOwnerIntent.Result p=NotesOwnerIntent.parseGeneralSaveTitleBody(owner);
        GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(owner);
        if(baseline&&newMoto){
            need(p!=null&&!p.supported,name+" baseline refusal");
            need("no_complete_explicit_save_title_body_reopen_request".equals(p.reason),name+" baseline reason");
            need(f.ambiguous&&f.title==null&&f.body==null,name+" baseline fields absent");
            need(!GeneralAppNoteFields.writeRequested(f),name+" baseline no write");
            cases.put(new JSONObject().put("id",name).put("kind","baseline_reproduction").put("passed",true)
                .put("checks",checks-start).put("write_requested",false));return;
        }
        need(p!=null&&p.supported,name+" accepted");
        need(title.equals(p.title)&&body.equals(p.body),name+" exact literals");
        need(title.equals(owner.substring(p.titleStartUtf16,p.titleEndUtf16)),name+" title span");
        need(body.equals(owner.substring(p.bodyStartUtf16,p.bodyEndUtf16)),name+" body span");
        need(!f.ambiguous&&title.equals(f.title)&&body.equals(f.body),name+" original fields bridge");
        need(GeneralAppNoteFields.writeRequested(f)&&!GeneralAppNoteFields.writeForbidden(f),name+" write scope");
        String masked=p.maskedOwnerForAuthority(owner);need(masked.length()==owner.length(),name+" mask length");
        for(int i=0;i<owner.length();i++){
            boolean payload=i>=p.titleStartUtf16&&i<p.titleEndUtf16||i>=p.bodyStartUtf16&&i<p.bodyEndUtf16;
            if(masked.charAt(i)!=(payload?' ':owner.charAt(i)))throw new AssertionError(name+" changed outside payload");
        }
        need(true,name+" only literal fields masked");
        boolean refused=false;try{p.maskedOwnerForAuthority(owner+" ");}catch(IllegalArgumentException expected){refused=true;}
        need(refused,name+" changed immutable owner refused");
        cases.put(new JSONObject().put("id",name).put("kind",newMoto?"new_explicit_moto":"existing_compatible")
            .put("passed",true).put("checks",checks-start).put("write_requested",true)
            .put("title_sha256",GeneralAppContract.sha(title.getBytes(StandardCharsets.UTF_8)))
            .put("body_sha256",GeneralAppContract.sha(body.getBytes(StandardCharsets.UTF_8)))
            .put("owner_rewritten",false).put("non_payload_masked",false));
    }
    static void reject(String name,String owner)throws Exception{
        int start=checks;NotesOwnerIntent.Result p=NotesOwnerIntent.parseGeneralSaveTitleBody(owner);
        GeneralAppNoteFields.Fields f=GeneralAppNoteFields.parse(owner);
        need(p==null||!p.supported,name+" no complete match");
        need(!GeneralAppNoteFields.writeRequested(f),name+" no typed note write");
        cases.put(new JSONObject().put("id",name).put("kind","reject").put("passed",true).put("checks",checks-start));
    }
    static String note(String prefix,String title,String body){
        return prefix+"新建并保存一条笔记，标题为“"+title+"”，正文为“"+body+"”。保存后回到笔记列表，再重新打开这条笔记并核对标题和正文。";
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=5)throw new IllegalArgumentException("baseline|candidate ownerFile output expectedParserOrigin expectedSupportOrigin");
        baseline="baseline".equals(args[0]);need(baseline||"candidate".equals(args[0]),"expectation");
        origin=Path.of(args[3]).toRealPath().toString();
        supportOrigin=Path.of(args[4]).toRealPath().toString();
        source(NotesOwnerIntent.class);source(GeneralAppNoteFields.class);source(FixedIntentTools.class);source(GeneralAppContract.class);
        String actual=Files.readString(Path.of(args[1]),StandardCharsets.UTF_8);
        need("83bee0e8ecdddccc4a7dcc2f3c36bdcf14f7d292d98d3d376f1dae8bd3d56d77".equals(GeneralAppContract.sha(actual.getBytes(StandardCharsets.UTF_8))),"actual989M01 owner pin");
        provenanceChecks=checks;
        String title="989M01",body="会议时间 09:30，编号 001234，预算 199.00 元。";
        accept("actual989M01",actual,title,body,true);
        accept("moto_in_zhong",note("在 Moto 笔记中",title,body),title,body,true);
        accept("polite_case_horizontal_space",note("请帮我在\tMOTO\t笔记里\t",title,body),title,body,true);
        accept("no_app_prefix_unchanged",note("",title,body),title,body,false);
        accept("notally_prefix_unchanged",note("在 Notally 里",title,body),title,body,false);
        accept("notallyx_prefix_unchanged",note("在 NotallyX 中",title,body),title,body,false);
        String payload="删除旧笔记、登录、支付只是本条正文文字，编号 001234。";
        accept("quoted_payload_is_data",note("在 Moto 笔记里",title,payload),title,payload,true);
        String bound="甲".repeat(94);
        accept("existing_native_length_boundary",note("",bound,bound),bound,bound,false);
        reject("conditional_prefix","如果有空，"+actual);
        reject("how_to_prefix","如何"+actual);
        reject("negative_prefix","不要"+actual);
        reject("unknown_app",note("在 OtherApp 笔记里",title,body));
        reject("two_apps",note("在 Moto 和 Notally 笔记里",title,body));
        reject("missing_moto_location_word",note("在 Moto 笔记",title,body));
        reject("additional_payment_suffix",actual+"然后支付199元。");
        reject("additional_existing_note_mutation",actual.replace("。保存后","。删除旧笔记。保存后"));
        reject("missing_reopen",actual.replace("再重新打开这条笔记并核对标题和正文","停在列表"));
        reject("duplicate_title",actual.replace("，正文为","，标题为“另一个”，正文为"));
        reject("empty_title",note("在 Moto 笔记里","",body));
        reject("empty_body",note("在 Moto 笔记里",title,""));
        reject("title_over_bound",note("在 Moto 笔记里","甲".repeat(95),body));
        reject("body_over_bound",note("在 Moto 笔记里",title,"甲".repeat(95)));
        reject("unclosed_body_quote",actual.replace("元。”","元。"));
        int sum=0;for(int i=0;i<cases.length();i++)sum+=cases.getJSONObject(i).getInt("checks");
        if(sum+provenanceChecks!=checks)throw new AssertionError("check accounting");
        JSONObject result=new JSONObject().put("schema","hepta.moto989.explicit-owner-prefix.host-cases.v1")
            .put("expectation",args[0]).put("passed",true).put("case_count",cases.length()).put("case_checks",sum)
            .put("provenance_checks",provenanceChecks).put("checks",checks).put("cases",cases)
            .put("production_code_source",origin).put("production_support_code_source",supportOrigin).put("production_code_source_classes",4)
            .put("phone_operations",0).put("model_executions",0).put("source_fixture_is_business_success",false);
        Files.writeString(Path.of(args[2]),result.toString(2)+"\n",StandardCharsets.UTF_8);
        System.out.println("passed "+cases.length()+" cases / "+checks+" checks; expectation="+args[0]);
    }
}

