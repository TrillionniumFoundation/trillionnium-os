package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;
import org.json.*;import org.trillionnium.hepta.background.*;
/** Calls the actual App cleanup entry with unchanged, full-JAR producer output.
 * Framework/Binder/clock inputs are explicit HOST carriers, never Phone receipts. */
public final class Contacts582AppCleanupHost {
 static void need(boolean x,String m){if(!x)throw new AssertionError(m);}
 static JSONObject copy(JSONObject x){return new JSONObject(x.toString());}
 static JSONObject response(JSONObject f)throws Exception {
  JSONObject c=f.getJSONObject("cleanup");
  return new JSONObject().put("readonly_launch_plan",f.getJSONObject("plan"))
   .put("profile_target_wire",f.getString("selected_wire")).put("ok",true).put("state","RELEASED")
   .put("version",BrokerProtocol.EXPLICIT_PROFILE_READONLY_VERSION).put("generation",c.getString("generation"))
   .put("display_id",c.getInt("display_id")).put("display_scope_sha256",f.getString("scope_sha256"))
   .put("public_scope_admission_retired",true).put("public_scope_closing",true)
   .put("profile_cleanup_known",true).put("profile_custody_retained",false).put("profile_cleanup",copy(c));
 }
 static JSONObject check(String name,JSONObject f,JSONObject r,boolean expected)throws Exception {
  PublicOwnGroupPolicy.Scope s=PublicOwnGroupPolicy.Scope.fromWire(f.getString("scope_wire"));
  ContactsReadOnlyPlan p=ContactsReadOnlyPlan.fromEvidence(f.getJSONObject("plan"),ExplicitProfileTarget.fromWire(f.getString("selected_wire")));
  android.os.SystemClock.setForHost(f.getLong("now_ms"));
  boolean accepted=false;String error=null;
  try {BackgroundSession.checkedContactsReadOnlyCleanup(r,p,s,s.generation,r.getInt("display_id"),true);accepted=true;}
  catch(Exception e){error=e.toString();}
  need(accepted==expected,name+" expected "+expected+" got "+accepted+" "+error);
  return new JSONObject().put("case",name).put("accepted",accepted).put("expected_accepted",expected)
   .put("error",error==null?JSONObject.NULL:error).put("passed",true);
 }
 public static void main(String[] args)throws Exception {
  JSONObject input=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
  boolean fixed="candidate".equals(args[3]);JSONArray rows=new JSONArray();
  need(input.getBoolean("passed")&&input.getBoolean("native_binders_authored")&&!input.getBoolean("actual_android_broker_executed"),"HOST fixture provenance");
  JSONArray fixtures=input.getJSONArray("cases");need(fixtures.length()==3,"exact original producer cases");
  JSONObject sources=new JSONObject();
  for(Class<?> c:new Class<?>[]{BackgroundSession.class,ContactsReadOnlyEvidence.class,Class.forName("org.trillionnium.hepta.background.ContactsReadOnlyGroup"),ContactsReadOnlyPlan.class,PublicOwnGroupPolicy.class,JSONObject.class,android.os.SystemClock.class}){
   String origin=Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();
   sources.put(c.getName(),origin);
   if(c==BackgroundSession.class)need(origin.equals(Paths.get(args[2]).toRealPath().toString()),"App actual CodeSource");
   else if(c!=JSONObject.class&&c!=android.os.SystemClock.class)need(origin.equals(Paths.get(args[4]).toRealPath().toString()),"producer actual full JAR "+c.getName());
  }
  for(int i=0;i<fixtures.length();i++){
   JSONObject f=fixtures.getJSONObject(i),r=response(f);
   PublicOwnGroupPolicy.Scope s=PublicOwnGroupPolicy.Scope.fromWire(f.getString("scope_wire"));
   ContactsReadOnlyPlan p=ContactsReadOnlyPlan.fromEvidence(f.getJSONObject("plan"),ExplicitProfileTarget.fromWire(f.getString("selected_wire")));
   Set<Integer> owned=ContactsReadOnlyEvidence.cleanup(r,p,s,s.generation,r.getInt("display_id"),true,f.getLong("now_ms"));
   need(!owned.isEmpty(),"full producer evidence accepted before common history");
   String schema=f.getJSONObject("cleanup").getString("schema");boolean v1=schema.endsWith(".v1");
   JSONObject row=check("original_producer_"+i+"_"+schema,f,r,fixed||v1).put("schema",schema).put("producer_evidence_passed",true);
   if(!fixed&&!v1)need(row.getString("error").contains("public profile cleanup scope differs"),"precise original regression");
   rows.put(row);
  }
  JSONObject f=fixtures.getJSONObject(0),r;
  r=response(f);r.getJSONObject("profile_cleanup").put("recents_absence_scope","owned_target_only_with_foreign_history_preserved");rows.put(check("wrong_declared_scope",f,r,false));
  r=response(f);r.getJSONObject("profile_cleanup").getJSONArray("owned_tasks").getJSONObject(0).put("full_uid",1010146);rows.put(check("wrong_logical_uid",f,r,false));
  r=response(f);r.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history").put("history_refusal_latched",true);rows.put(check("history_refusal_latched",f,r,false));
  r=response(f);r.getJSONObject("profile_cleanup").put("schema","hepta.contacts-readonly-cleanup.v3");rows.put(check("unknown_schema",f,r,false));
  r=response(f);r.getJSONObject("profile_cleanup").getJSONObject("public_foreign_recent_history").put("owned_target_absent",false);rows.put(check("history_not_absent",f,r,false));
  r=response(f);r.getJSONObject("profile_cleanup").getJSONObject("normal_cleanup_phase").put("grants_action_authority",true);rows.put(check("serialized_action_authority",f,r,false));
  JSONObject result=new JSONObject().put("schema","hepta.contacts582.app-cleanup-consumer-host.v1").put("passed",true)
   .put("mode",args[3]).put("cases",rows.length()).put("case_results",rows).put("code_sources",sources)
   .put("full_jar_producer_output_unchanged",true).put("phone_operations",0).put("android_binder_executed",false)
   .put("clock_is_host_carrier",true).put("app_installation_or_business_claimed",false);
  Files.write(Paths.get(args[1]),(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  System.out.println(new JSONObject().put("passed",true).put("mode",args[3]).put("cases",rows.length()));
 }
}
