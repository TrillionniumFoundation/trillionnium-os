package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;
public final class InitialFocusHostTest {
 static boolean candidate;static int cases,checks;static final JSONArray results=new JSONArray();static final String PKG="ctrip.android.view";
 interface Work{void run()throws Exception;}
 static void need(boolean x,String m){checks++;if(!x)throw new AssertionError(m);}
 static void test(String n,Work w)throws Exception{int c=checks;w.run();cases++;results.put(new JSONObject().put("case",n).put("checks",checks-c).put("passed",true));}
 static Exception fail(Work w)throws Exception{try{w.run();}catch(Exception e){return e;}throw new AssertionError("expected refusal");}
 static void code(Work w,String c)throws Exception{Exception e=fail(w);need(c.equals(e.getMessage()),"wrong refusal "+e);}
 static JSONObject row(int id,boolean active,boolean focus)throws Exception{return new JSONObject().put("id",id).put("display",12).put("task",77).put("type",1).put("package",PKG).put("root_refreshed",true).put("root_window",id).put("active",active).put("focused",focus).put("layer",1).put("bounds","0 0 720 1280").put("title","");}
 static JSONArray one(JSONObject x){return new JSONArray().put(x);}
 static JSONArray pending()throws Exception{return one(row(7,false,false));}
 static JSONArray ready()throws Exception{return one(row(8,true,true));}
 static boolean waiting(JSONArray a,int d,String p)throws Exception{return GeneralAppInitialWindowReadiness.singleApplicationAwaitingFocus(a,d,p);}
 static void bad(String n,JSONArray a,int d,String p,String expected)throws Exception{test(n,()->{if(candidate)need(!waiting(a,d,p),"invalid identity became pending");code(()->GeneralAppWindowSet.checked(a,d,p),expected);});}
 static final class Probe implements GeneralAppInitialWindowReadiness.Carrier{
  long time=1000,started=-1,deadline=-1;int reads,pauses;boolean cancelled,cancelAfterRead,cancelAfterPause,clockBackAfterPause;
  final Object[] steps;long[] costs;GeneralAppWindowSet accepted;
  Probe(Object... s){steps=s;costs=new long[s.length];}
  public long now(){return time;}public void requireCurrent(){if(cancelled)throw new IllegalStateException("TEST_CURRENT_RETIRED");}
  public void begin(long s,long d){started=s;deadline=d;}
  public GeneralAppInitialWindowReadiness.Sample read()throws Exception{
   int n=Math.min(reads,steps.length-1);Object s=steps[n];reads++;time+=costs[n];if(cancelAfterRead)cancelled=true;
   if(s instanceof Exception)throw (Exception)s;
   if(s instanceof JSONArray){JSONArray a=(JSONArray)s;if(candidate&&waiting(a,12,PKG))return GeneralAppInitialWindowReadiness.Sample.APPLICATION_FOCUS_PENDING;accepted=GeneralAppWindowSet.checked(a,12,PKG);return GeneralAppInitialWindowReadiness.Sample.READY;}
   return (GeneralAppInitialWindowReadiness.Sample)s;
  }
  public void pause(long ms){need(ms>0&&ms<=100,"poll bound");pauses++;time+=ms;if(cancelAfterPause)cancelled=true;if(clockBackAfterPause)time-=101;}
 }
 static void await(Probe p,long d)throws Exception{GeneralAppInitialWindowReadiness.await(p,d);}
 static void ordinary()throws Exception{
  test("ordinary unfocused remains refused",()->code(()->GeneralAppWindowSet.checked(pending(),12,PKG),"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS"));
  for(boolean active:new boolean[]{false,true})test("focused active="+active,()->{JSONArray a=one(row(8,active,true));GeneralAppWindowSet w=GeneralAppWindowSet.checked(a,12,PKG);need(w.selectedId==8&&w.task==77&&w.display==12,"selected identity");if(candidate)need(!waiting(a,12,PKG),"focused not waiting");});
  test("original passive lower window",()->{JSONArray a=new JSONArray().put(row(8,true,true)).put(row(7,false,false).put("layer",0));need(GeneralAppWindowSet.checked(a,12,PKG).selectedId==8,"top selected");if(candidate)need(!waiting(a,12,PKG),"multiple not pending");});
  bad("null census",null,12,PKG,"GENERAL_APP_WINDOW_SET_UNSUPPORTED");bad("empty census",new JSONArray(),12,PKG,"GENERAL_APP_WINDOW_SET_UNSUPPORTED");
  JSONArray nine=new JSONArray();for(int i=0;i<9;i++)nine.put(row(i,false,false));bad("over bound",nine,12,PKG,"GENERAL_APP_WINDOW_SET_UNSUPPORTED");
  bad("physical zero",pending(),0,PKG,"GENERAL_APP_WINDOW_SET_UNSUPPORTED");bad("physical one",pending(),1,PKG,"GENERAL_APP_WINDOW_SET_UNSUPPORTED");bad("owner unknown",pending(),12,null,"GENERAL_APP_WINDOW_SET_UNSUPPORTED");
  Object[][] errors={{"id",-1},{"display",13},{"task",0},{"task",-2},{"type",2},{"type",3},{"package","foreign.example"},{"root_refreshed",false},{"root_window",9}};
  for(Object[] e:errors)bad("unfocused bad "+e[0]+"="+e[1],one(row(7,false,false).put((String)e[0],e[1])),12,PKG,"GENERAL_APP_WINDOW_OWNER_OR_TYPE");
  bad("active without focus",one(row(7,true,false)),12,PKG,"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");
  bad("multiple passive",new JSONArray().put(row(7,false,false)).put(row(8,false,false)),12,PKG,"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");
  bad("multiple focused",new JSONArray().put(row(7,true,true)).put(row(8,false,true)),12,PKG,"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");
  bad("duplicate id",new JSONArray().put(row(7,false,false)).put(row(7,false,false)),12,PKG,"GENERAL_APP_WINDOW_OWNER_OR_TYPE");
  bad("mixed tasks",new JSONArray().put(row(7,false,false)).put(row(8,false,false).put("task",78)),12,PKG,"GENERAL_APP_WINDOW_TASK_SET_CHANGED");
  bad("active lower window",new JSONArray().put(row(8,false,true)).put(row(7,true,false).put("layer",0)),12,PKG,"GENERAL_APP_LOWER_WINDOW_NOT_PASSIVE");
  test("missing root proof not pending",()->{JSONArray a=pending();a.getJSONObject(0).remove("root_refreshed");if(candidate)need(fail(()->waiting(a,12,PKG)) instanceof JSONException,"missing proof");need(fail(()->GeneralAppWindowSet.checked(a,12,PKG)) instanceof JSONException,"strict missing proof");});
 }
 static void originalWait()throws Exception{
  test("legacy samples share original deadline",()->{Probe p=new Probe(GeneralAppInitialWindowReadiness.Sample.EMPTY_WINDOWS,GeneralAppInitialWindowReadiness.Sample.MISSING_DISPLAY,GeneralAppInitialWindowReadiness.Sample.ROOT_REFRESH_STALE,ready());await(p,9999);need(p.reads==4&&p.pauses==3&&p.started==1000&&p.deadline==5000,"legacy");need(p.accepted.selectedId==8,"strict final");});
  test("immediate ready",()->{Probe p=new Probe(ready());await(p,9999);need(p.reads==1&&p.pauses==0,"no pause");});
  test("message matching exception never retried",()->{Exception e=new IllegalStateException("GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");Probe p=new Probe(e,ready());need(fail(()->await(p,9999))==e,"same error");need(p.reads==1&&p.pauses==0,"no text catch");});
  test("null sample",()->{Probe p=new Probe((Object)null);code(()->await(p,9999),"GENERAL_APP_INITIAL_WINDOW_SAMPLE_UNKNOWN");need(p.pauses==0,"no pause");});
  for(int cost:new int[]{4000,4001})test("ready read at or after deadline "+cost,()->{Probe p=new Probe(ready());p.costs[0]=cost;code(()->await(p,9999),"GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");need(p.reads==1&&p.pauses==0,"no extension");});
  test("clock regression inside read",()->{Probe p=new Probe(ready());p.costs[0]=-1;code(()->await(p,9999),"GENERAL_APP_INITIAL_WINDOW_CLOCK_CHANGED");});
  test("cancel before read",()->{Probe p=new Probe(ready());p.cancelled=true;code(()->await(p,9999),"TEST_CURRENT_RETIRED");need(p.reads==0,"no read");});
  test("cancel during ready read",()->{Probe p=new Probe(ready());p.cancelAfterRead=true;code(()->await(p,9999),"TEST_CURRENT_RETIRED");need(p.pauses==0,"no pause");});
  test("expired work deadline",()->{Probe p=new Probe(ready());code(()->await(p,1000),"GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");need(p.reads==0,"no read");});
  test("negative clock",()->{Probe p=new Probe(ready());p.time=-1;code(()->await(p,9999),"GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");need(p.reads==0,"no read");});
  test("deadline overflow",()->{Probe p=new Probe(ready());p.time=Long.MAX_VALUE-3999;code(()->await(p,Long.MAX_VALUE),"GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");need(p.reads==0,"no read");});
 }
 static void focusedWait()throws Exception{
  test("pending classification grants no selected window",()->{need(waiting(pending(),12,PKG),"pending");code(()->GeneralAppWindowSet.checked(pending(),12,PKG),"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");});
  test("startup-like progression reaches strict fresh focus",()->{Probe p=new Probe(GeneralAppInitialWindowReadiness.Sample.EMPTY_WINDOWS,GeneralAppInitialWindowReadiness.Sample.MISSING_DISPLAY,GeneralAppInitialWindowReadiness.Sample.MISSING_DISPLAY,GeneralAppInitialWindowReadiness.Sample.MISSING_DISPLAY,pending(),ready());p.costs=new long[]{2,2,2,2,26,3};await(p,9999);need(p.reads==6&&p.pauses==5&&p.deadline==5000,"one deadline");need(p.accepted.selectedId==8&&p.accepted.task==77,"fresh strict");});
  test("persistent pending expires at original 4s",()->{Probe p=new Probe(pending());code(()->await(p,9999),"GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");need(p.reads==40&&p.pauses==40&&p.time==5000&&p.deadline==5000,"bounded");need(p.accepted==null,"no window");});
  test("shorter work deadline wins",()->{Probe p=new Probe(pending());code(()->await(p,1150),"GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");need(p.reads==2&&p.pauses==2&&p.time==1150&&p.deadline==1150,"short work");});
  test("pending then foreign fails without third read",()->{Probe p=new Probe(pending(),one(row(8,true,true).put("package","foreign.example")),ready());code(()->await(p,9999),"GENERAL_APP_WINDOW_OWNER_OR_TYPE");need(p.reads==2&&p.pauses==1,"foreign refusal");});
  test("pending then root mismatch fails",()->{Probe p=new Probe(pending(),one(row(8,true,true).put("root_window",9)),ready());code(()->await(p,9999),"GENERAL_APP_WINDOW_OWNER_OR_TYPE");need(p.reads==2&&p.pauses==1,"root refusal");});
  test("pending then mixed task set fails",()->{Probe p=new Probe(pending(),new JSONArray().put(row(8,true,true)).put(row(7,false,false).put("task",78)),ready());code(()->await(p,9999),"GENERAL_APP_WINDOW_TASK_SET_CHANGED");need(p.reads==2&&p.pauses==1,"task refusal");});
  test("pending then multiple inactive fails",()->{Probe p=new Probe(pending(),new JSONArray().put(row(8,false,false)).put(row(7,false,false)),ready());code(()->await(p,9999),"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");need(p.reads==2&&p.pauses==1,"ambiguity refusal");});
  test("pending then active but unfocused fails",()->{Probe p=new Probe(pending(),one(row(8,true,false)),ready());code(()->await(p,9999),"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");need(p.reads==2&&p.pauses==1,"active refusal");});
  test("pending then root-stale shares same deadline",()->{Probe p=new Probe(pending(),GeneralAppInitialWindowReadiness.Sample.ROOT_REFRESH_STALE,ready());await(p,9999);need(p.reads==3&&p.pauses==2&&p.deadline==5000,"same deadline");});
  test("cancel during pending read",()->{Probe p=new Probe(pending(),ready());p.cancelAfterRead=true;code(()->await(p,9999),"TEST_CURRENT_RETIRED");need(p.reads==1&&p.pauses==0,"cancel read");});
  test("cancel during poll",()->{Probe p=new Probe(pending(),ready());p.cancelAfterPause=true;code(()->await(p,9999),"TEST_CURRENT_RETIRED");need(p.reads==1&&p.pauses==1,"cancel pause");});
  test("clock reversal during poll",()->{Probe p=new Probe(pending(),ready());p.clockBackAfterPause=true;code(()->await(p,9999),"GENERAL_APP_INITIAL_WINDOW_CLOCK_CHANGED");need(p.reads==1,"no next read");});
  test("carrier has only read-only callbacks",()->{Set<String> actual=new HashSet<>();for(java.lang.reflect.Method m:GeneralAppInitialWindowReadiness.Carrier.class.getDeclaredMethods())actual.add(m.getName());need(actual.equals(new HashSet<>(Arrays.asList("now","requireCurrent","begin","read","pause"))),"carrier API");need(GeneralAppInitialWindowReadiness.MAX_WAIT_MS==4000&&GeneralAppInitialWindowReadiness.POLL_MS==100,"constants");});
 }
 static String source(Class<?> c)throws Exception{return Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();}
 public static void main(String[] args)throws Exception{
  candidate="candidate".equals(args[0]);Path output=Paths.get(args[1]);String changed=Paths.get(args[2]).toRealPath().toString(),base=Paths.get(args[3]).toRealPath().toString();JSONObject sources=new JSONObject();
  for(String name:new String[]{"GeneralAppInitialWindowReadiness","GeneralAppInitialWindowReadiness$Sample","GeneralAppInitialWindowReadiness$Carrier","GeneralAppObservation","GeneralAppObservation$Window","GeneralAppWindowSet"}){
   Class<?> c=Class.forName("org.trillionnium.hepta.local."+name,false,InitialFocusHostTest.class.getClassLoader());String p=source(c);sources.put(c.getName(),p);need(p.equals("GeneralAppWindowSet".equals(name)?base:changed),"CodeSource "+name);
  }
  ordinary();originalWait();if(candidate)focusedWait();
  JSONObject result=new JSONObject().put("schema","hepta.initial-focus-host.v1").put("passed",true).put("mode",args[0]).put("cases",cases).put("checks",checks).put("results",results).put("production_code_sources",sources).put("clock_and_ax_transport","synthetic_host_ports").put("actual_device_graph_replayed",false).put("input_operations",0).put("model_executions",0).put("phone_operations",0).put("binder_hardware_executed",false);
  Files.write(output,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject().put("passed",true).put("mode",args[0]).put("cases",cases).put("checks",checks));
 }
}
