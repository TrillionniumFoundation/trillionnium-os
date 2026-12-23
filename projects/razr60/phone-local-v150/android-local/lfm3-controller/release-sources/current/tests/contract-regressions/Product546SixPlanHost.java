package org.trillionnium.hepta.local;
import org.json.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.lang.reflect.*;import java.security.MessageDigest;import java.util.*;
public final class Product546SixPlanHost {
 static String sha(String s)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}
 static void need(boolean v,String s){if(!v)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{
  JSONObject p=new JSONObject(Files.readString(Path.of(args[0]),StandardCharsets.UTF_8));JSONArray rows=new JSONArray();
  for(Object x:p.getJSONArray("cases")){JSONObject c=(JSONObject)x;String id=c.getString("id"),o=c.getString("owner"),pkg=c.getString("package");
   need(sha(o).equals(c.getString("owner_sha256"))&&o.getBytes(StandardCharsets.UTF_8).length==c.getInt("owner_utf8_bytes"),"original PLAN owner");
   TaskAuthorization a=TaskAuthorization.parseForGeneralApp(o);need(a.immutableOwner().equals(o),"complete immutable owner");
   JSONObject r=new JSONObject().put("id",id).put("owner_sha256",sha(o)).put("general_authorization",true);
   if(id.equals("qwen_flight")){GeneralAppFlightResult.Spec s=GeneralAppFlightResult.Spec.parse(o);GeneralAppSearchProposal.Spec proposal=GeneralAppSearchProposal.Spec.parse(o,pkg);
    need(s.supported()&&"北京".equals(s.from)&&"上海".equals(s.to)&&"2027-01-20".equals(s.date.toString()),"flight original Spec");
    need(proposal!=null&&proposal.tool.equals("search_flights")&&proposal.owner.equals(o),"flight proposal");
    r.put("general_flight_spec_supported",true).put("query_evidence",s.evidence()).put("optional_native_goal_is_null",NativeAppGoal.parse(o,pkg)==null);
   }else if(id.equals("qwen_xiaomi_search_preview")){ProductRequest q=GeneralAppProductResult.request(o,pkg);GeneralAppSearchProposal.Spec s=GeneralAppSearchProposal.Spec.parse(o,pkg);
    need(q!=null&&s!=null&&q.query.equals("小米手环")&&s.query.equals(q.query)&&s.tool.equals("search_products")&&q.readOnlyToolsEligible,"actual ProductRequest and SearchProposalSpec");
    r.put("product_request",q.json()).put("search_proposal_spec",s.schema()).put("typed_search_owner_supported",true).put("live_installation_resource_and_dispatch_still_required",true);
   }else if(id.equals("qwen_calculator5232")){Class<?> k=Class.forName("org.trillionnium.hepta.local.GeneralAppCalculatorResult$Spec");
    Method m=k.getDeclaredMethod("fromOwner",String.class);m.setAccessible(true);Object s=m.invoke(null,o);
    Method ok=k.getDeclaredMethod("supported");ok.setAccessible(true);Method match=k.getDeclaredMethod("matchesNumber",String.class);match.setAccessible(true);
    need(Boolean.TRUE.equals(ok.invoke(s))&&Boolean.TRUE.equals(match.invoke(s,"5232")),"calculator actual Spec");
    r.put("calculator_spec_supported",true).put("expected_value_5232_matches",true);
   }else{NotesOwnerIntent.Result n=NotesOwnerIntent.parseForGeneralApp(o);need(n.supported,"original note literal");
    r.put("notes_owner_supported",true).put("recognition",n.recognition).put("title",n.title==null?JSONObject.NULL:n.title).put("body",n.body).put("grants_tool_authority",n.grantsToolAuthority);
    if(id.equals("qwen_moto_body_only")){TaskAuthorization manual=TaskAuthorization.parse(o);need(manual.immutableOwner().equals(o),"manual original owner");r.put("manual_authorization",true);}
   }
   rows.put(r);
  }
  need(rows.length()==6,"exact six original owners");
  System.out.println(new JSONObject().put("schema","hepta.host.product546.six-owner-parser.v1").put("passed",true).put("cases",6).put("rows",rows)
   .put("production_origin",ProductRequest.class.getProtectionDomain().getCodeSource().getLocation().toString()).put("phone_operations",0).put("model_calls",0)
   .put("scope","pure exact-owner parser/preflight only; no live resource, runtime or business result").toString(2));
 }
}
