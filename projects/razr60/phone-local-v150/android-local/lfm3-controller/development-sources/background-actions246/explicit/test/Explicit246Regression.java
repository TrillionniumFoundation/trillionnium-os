package org.trillionnium.hepta.local;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
/** HOST-only synthetic immutable Offer/Entry fixtures and real production
 * TaskAuthorization gates. No live Android catalogue, model, or phone action. */
public final class Explicit246Regression {
 static int cases,assertions;static List<String> names=new ArrayList<>();
 interface Work{void run()throws Exception;}
 static void check(boolean b,String m){assertions++;if(!b)throw new AssertionError(m);}
 static void test(String n,Work w)throws Exception{cases++;names.add(n);try{w.run();}catch(Throwable t){throw new AssertionError(n,t);}}
 static void refuse(Work w)throws Exception{boolean r=false;try{w.run();}catch(IllegalArgumentException|IllegalStateException e){r=true;}check(r,"refusal");}
 static final class Fixture {
  final GeneralAppAutoSelection.Offer offer;final TaskAuthorization.Gate gate;
  Fixture(JSONObject actual,String owner,String catalogue)throws Exception{
   offer=Selector245Regression.fixture(actual,owner,catalogue);
   gate=TaskAuthorization.parse(owner).bind(offer.task);
   Selector245Regression.set(offer,"gate",gate);Selector245Regression.set(offer,"grammarClaimed",false);
  }
  GeneralAppAutoSelection.Entry explicit(){return offer.consumeExplicit(gate.frame());}
  void grammar(){DecisionGrammar.createGeneralAppSelection(offer,gate.frame());}
 }
 static String reply(GeneralAppAutoSelection.Offer o,String status,String id){return Selector245Regression.reply(o,status,id);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  String calcRaw=read(args[0]),noteRaw=read(args[1]);JSONObject c=new JSONObject(calcRaw),n=new JSONObject(noteRaw);
  String cat=Selector245Regression.array(calcRaw),owner=c.getString("owner");
  test("actual245_calculator_unique_owner_clause",()->{
   Fixture f=new Fixture(c,owner,cat);GeneralAppAutoSelection.Entry entry=f.explicit();
   check(entry==f.offer.entries.get(47)&&entry.id.equals("a047"),"original exact Entry");
   f.offer.requireDecisionSource(entry,false);assertions++;
   refuse(()->f.offer.requireDecisionSource(entry,true));
   check(f.offer.evidence().getJSONArray("candidates").length()==52,"full catalogue retained");
   check(f.offer.evidence().getString("catalogue_sha256").equals(c.getString("catalogue_sha256")),"full catalogue digest retained");
   refuse(()->f.explicit());refuse(()->f.grammar());
   refuse(()->f.offer.consume(reply(f.offer,"selected","a047")));
   refuse(()->f.offer.resolve(null,f.offer.entries.get(8)));
  });
  test("actual245_Notally_spaced_owner",()->{
   Fixture f=new Fixture(n,n.getString("owner"),Selector245Regression.array(noteRaw));
   check(f.explicit().id.equals("a008"),"actual literal spaced App name");
   f.offer.requireDecisionSource(f.offer.entries.get(8),false);assertions++;
  });
  test("exact_package_clause",()->{
   Fixture f=new Fixture(c,"在com.motorola.cn.calculator应用中计算137乘29。",cat);
   check(f.explicit().id.equals("a047"),"exact package name");
  });
  test("unprefixed_full_catalogue_keeps_model",()->{
   Fixture f=new Fixture(c,"计算137乘29并读取屏幕。",cat);check(f.explicit()==null,"no deterministic choice");
   f.grammar();GeneralAppAutoSelection.Entry entry=f.offer.consume(reply(f.offer,"selected","a047"));
   f.offer.requireDecisionSource(entry,true);assertions++;
   refuse(()->f.offer.requireDecisionSource(entry,false));refuse(()->f.explicit());
  });
  test("one_row_without_owner_name_still_needs_model",()->{
   JSONArray one=new JSONArray().put(new JSONArray(cat).getJSONObject(47));
   Fixture f=new Fixture(c,"计算137乘29并读取屏幕。",one.toString());
   check(f.explicit()==null,"catalogue size is not owner instruction");f.grammar();
   check(f.offer.consume(reply(f.offer,"selected","a047")).id.equals("a047"),"genuine model proposal remains required");
  });
  test("same_label_different_packages_not_first_match",()->{
   JSONArray rows=new JSONArray(cat);rows.getJSONObject(40).put("label","计算器");
   Fixture f=new Fixture(c,owner,rows.toString());check(f.explicit()==null,"ambiguous name");f.grammar();
   refuse(()->f.offer.consume(reply(f.offer,"selected","a047")));
  });
  test("same_package_multiple_components_keeps_model",()->{
   JSONArray rows=new JSONArray(cat);JSONObject second=new JSONObject(rows.getJSONObject(47).toString());
   second.put("candidate_id","a052").put("component","com.motorola.cn.calculator/SyntheticOtherActivity");rows.put(second);
   Fixture f=new Fixture(c,owner,rows.toString());check(f.explicit()==null,"two current components");f.grammar();
   GeneralAppAutoSelection.Entry entry=f.offer.consume(reply(f.offer,"selected","a052"));
   check(entry.id.equals("a052"),"preserve original model-selected component");f.offer.requireDecisionSource(entry,true);assertions++;
  });
  test("literal_payload_cannot_choose_app",()->{
   Fixture f=new Fixture(c,"写备忘录，正文为“打开计算器应用”。",cat);check(f.explicit()==null,"no note-body scan");
   Fixture g=new Fixture(c,"在NotallyX应用中新建笔记，正文为“打开计算器应用”。",cat);check(g.explicit().id.equals("a008"),"only initial App clause");
  });
  test("prefix_whitespace_boundary",()->{
   for(String text:new String[]{"在         NotallyX应用中记录。","在\nNotallyX应用中记录。","在\u00a0NotallyX应用中记录。","在计算器增强版中计算。"})
    check(new Fixture(c,text,cat).explicit()==null,"unsupported prefix is not deterministic");
   check(new Fixture(c,"在        NotallyX应用中记录。",cat).explicit().id.equals("a008"),"bounded eight spaces");
  });
  test("same_owner_new_gate_cannot_supply_authority",()->{
   Fixture f=new Fixture(c,owner,cat);TaskAuthorization.Gate other=TaskAuthorization.parse(owner).bind(f.offer.task);
   refuse(()->f.offer.consumeExplicit(other.frame()));
   check(f.explicit().id.equals("a047"),"failed foreign frame did not claim original");
  });
  test("owner_hash_and_task_are_bound",()->{
   Fixture f=new Fixture(c,owner,cat);Selector245Regression.set(f.offer,"ownerSha256",String.join("",Collections.nCopies(64,"0")));
   refuse(()->f.explicit());
   Fixture g=new Fixture(c,owner,cat);Selector245Regression.set(g.offer,"task","00000000000000000000000000000000");refuse(()->g.explicit());
  });
  test("open_deny_is_not_bypassed",()->{
   Fixture f=new Fixture(c,"在计算器应用中等待。只允许等待、结束。",cat);refuse(()->f.explicit());
  });
  test("find_app_prerequisite_is_not_bypassed",()->{
   Fixture f=new Fixture(c,"先查找手机上已安装的计算器应用，再打开该应用。",cat);
   check(f.gate.frame().authorization.requireFindAppBeforeOpen,"real parsed prerequisite");refuse(()->f.explicit());
  });
  test("model_request_cannot_be_relabelled_explicit",()->{
   Fixture f=new Fixture(c,owner,cat);f.grammar();refuse(()->f.explicit());
   GeneralAppAutoSelection.Entry entry=f.offer.consume(reply(f.offer,"selected","a047"));
   f.offer.requireDecisionSource(entry,true);assertions++;refuse(()->f.offer.requireDecisionSource(entry,false));
  });
  test("refusal_cannot_be_resolved_or_retried",()->{
   Fixture f=new Fixture(c,"计算137乘29并读取屏幕。",cat);check(f.explicit()==null,"model route");f.grammar();
   refuse(()->f.offer.consume(reply(f.offer,"unavailable",null)));
   refuse(()->f.offer.requireDecisionSource(f.offer.entries.get(47),true));
   refuse(()->f.offer.resolve(null,f.offer.entries.get(47)));refuse(()->f.explicit());
  });
  test("exact_entry_instance_required",()->{
   Fixture f=new Fixture(c,owner,cat);f.explicit();Fixture other=new Fixture(c,owner,cat);
   refuse(()->f.offer.requireDecisionSource(other.offer.entries.get(47),false));
   refuse(()->f.offer.resolve(null,other.offer.entries.get(47)));
  });
  test("actual_production_class_origins",()->{
   for(Class<?> type:new Class<?>[]{GeneralAppAutoSelection.class,GeneralAppAutoSelection.Offer.class,
      GeneralAppSession.class,DecisionGrammar.class,TaskAuthorization.class,TaskAuthorization.Gate.class}){
    check(Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString().equals(args[3]),"origin "+type.getName());
   }
  });
  JSONObject result=new JSONObject().put("schema","hepta246.explicit-owner-parser-host-regression.v1").put("passed",true)
      .put("cases",cases).put("assertions",assertions).put("names",new JSONArray(names))
      .put("fixture_Offer_Entry_objects_synthetic",true).put("authorization_gate_actual_production",true)
      .put("live_catalogue_resolve_or_phone_behavior_tested",false).put("phone_operations",0).put("model_executions",0);
  Files.write(Paths.get(args[2]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(result.toString());
 }
}
