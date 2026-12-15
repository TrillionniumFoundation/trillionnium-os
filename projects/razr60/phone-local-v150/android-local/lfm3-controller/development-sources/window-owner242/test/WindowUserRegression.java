package org.trillionnium.hepta.background;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.reflect.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;
/** Saved raw dumps and explicitly synthetic mutations test parsing only.
 * No Android service, task operation, or cleanup proof is produced. */
public final class WindowUserRegression {
 static String mode,d,w;static int tests,assertions;
 static final Pattern H=Pattern.compile("^  Window #(\\d+) Window\\{([0-9a-f]+) u(\\d+) ([^\\r\\n}]+)\\}:$",Pattern.MULTILINE);
 interface Work{void run()throws Exception;}
 static void yes(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
 static void test(String name,Work x)throws Exception{x.run();tests++;System.out.println("PASS "+name);}
 static void no(String code,Work x)throws Exception{try{x.run();throw new AssertionError("accepted "+code);}catch(ProfileTaskPolicy.Refusal e){yes(("RETIRED_FOREIGN_WM_"+code).equals(e.getMessage()),"got "+e.getMessage());}}
 static Matcher m(String p,String s){Matcher x=Pattern.compile(p,Pattern.MULTILINE).matcher(s);if(!x.find())throw new AssertionError("missing "+p);return x;}
 static PublicRetiredForeignWindows.Observation read(String s)throws Exception{return PublicRetiredForeignWindows.observe(d,s,Collections.<Integer,List<String>>emptyMap(),Collections.<Integer,List<String>>emptyMap(),1019999,"org.example.target",10481,"org.trillionnium.hepta.local");}
 static final class B{
  int start,end,user,uid,display;Integer task;String raw,token,title,pkg,session,type;
  B(String s,Matcher h,int end){start=h.start();this.end=end;raw=s.substring(start,end);token=h.group(2);user=Integer.parseInt(h.group(3));title=h.group(4);
   Matcher a=m("^    mDisplayId=(\\d+)(?: taskId=(\\d+))? mSession=(Session\\{[^\\r\\n}]+\\}) ",raw);display=Integer.parseInt(a.group(1));task=a.group(2)==null?null:Integer.valueOf(a.group(2));session=a.group(3);
   a=m("^    mOwnerUid=(\\d+) showForAllUsers=(?:true|false) package=([^ ]+) ",raw);uid=Integer.parseInt(a.group(1));pkg=a.group(2);type=m("^    mAttrs=\\{[^\\r\\n]*? ty=([A-Z_]+)(?: |$)",raw).group(1);}
  String ref(int u){return "Window{"+token+" u"+u+" "+title+"}";}
  String in(String body){return w.substring(0,start)+body+w.substring(end);}
 }
 static List<B> blocks(String s){List<Matcher>a=new ArrayList<>();Matcher h=H.matcher(s);while(h.find()){Matcher c=H.matcher(s);c.region(h.start(),s.length());c.find();a.add(c);}int end=s.indexOf("  Hiding System Alert Windows:");if(end<0)end=s.indexOf("  mGlobalConfiguration=");List<B>out=new ArrayList<>();for(int i=0;i<a.size();i++)out.add(new B(s,a.get(i),i+1<a.size()?a.get(i+1).start():end));return out;}
 static Map<?,?> row(PublicRetiredForeignWindows.Observation o,String token,boolean evidence)throws Exception{
  Field f=o.getClass().getDeclaredField("completeWindows");f.setAccessible(true);Object all=f.get(o);f=all.getClass().getDeclaredField("rows");f.setAccessible(true);
  for(Object r:(List<?>)f.get(all)){Field t=r.getClass().getDeclaredField("token");t.setAccessible(true);if(token.equals(t.get(r))){Method q=r.getClass().getDeclaredMethod(evidence?"evidence":"identity");q.setAccessible(true);return(Map<?,?>)q.invoke(r);}}throw new AssertionError("lost row");}
 static void complete(PublicRetiredForeignWindows.Observation o,int n){yes(((Number)o.evidence().get("full_window_state_count")).intValue()==n,"complete census");yes(Boolean.FALSE.equals(o.evidence().get("grants_input_removal_or_launch_authority")),"no authority");}
 static String hash(String s)throws Exception{StringBuilder b=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)))b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();}
 static void cross(String name,String s,B b,int show,int uid)throws Exception{test(name,()->{if(mode.equals("baseline")){no("WINDOW_UID_USER",()->read(s));return;}PublicRetiredForeignWindows.Observation o=read(s);complete(o,blocks(w).size());Map<?,?>i=row(o,b.token,false),e=row(o,b.token,true);yes(Integer.valueOf(show).equals(i.get("user_id")),"show-user retained");yes(Integer.valueOf(uid).equals(i.get("owner_uid")),"full owner UID retained");yes(Integer.valueOf(show).equals(e.get("show_user_id_observed")),"show-user evidence");yes(Integer.valueOf(uid/100000).equals(e.get("owner_user_id_observed")),"owner-user evidence");});System.out.println("SYNTHETIC "+name+" sha256="+hash(s)+" token="+b.token+" show="+show+" owner="+uid+" task="+b.task);}
 static void candidate(String s,B b,int task,int uid,int user,String code)throws Exception{
  Map<Integer,List<String>>t=new LinkedHashMap<>(),f=new LinkedHashMap<>();t.put(b.display,Collections.singletonList("* Task{f00d #"+task+" type=standard A="+uid+":"+b.pkg+" U="+user+" visible=false visibleRequested=false mode=fullscreen sz=0}"));f.put(b.display,Collections.<String>emptyList());
  no(code,()->PublicRetiredForeignWindows.observe(d,s,t,f,1019999,"org.example.target",10481,"org.trillionnium.hepta.local"));}
 public static void main(String[]a)throws Exception{
  mode=a[0];yes(mode.equals("baseline")||mode.equals("candidate"),"mode");d=new String(Files.readAllBytes(Paths.get(a[1])),StandardCharsets.UTF_8);w=new String(Files.readAllBytes(Paths.get(a[2])),StandardCharsets.UTF_8);
  List<B>all=blocks(w);B app0=null,sys0=null;for(B b:all){if(b.uid==1010383&&b.task!=null&&b.display==531)app0=b;if(b.pkg.equals("com.android.systemui")&&b.uid/100000==0&&sys0==null)sys0=b;}
  final B app=app0,sys=sys0;yes(app!=null&&sys!=null,"fixture app/system");test("fresh_complete_snapshot",()->complete(read(w),all.size()));
  test("fresh_identity_fields",()->{Map<?,?>r=row(read(w),app.token,false);yes(Integer.valueOf(app.user).equals(r.get("user_id")),"show-user unchanged");yes(Integer.valueOf(app.uid).equals(r.get("owner_uid")),"owner unchanged");});
  String start=app.in(app.raw.replace("mOwnerUid="+app.uid+" ","mOwnerUid="+sys.uid+" ").replace(app.session,sys.session).replace("ty="+app.type,"ty=APPLICATION_STARTING"));
  cross("synthetic_starting_system_owner_work_show_user",start,app,app.user,sys.uid);
  cross("synthetic_non_target_system_work_show_user",w.replace(sys.ref(sys.user),sys.ref(10)),sys,10,sys.uid);
  final String other=w.replace(app.ref(app.user),app.ref(0));cross("synthetic_owner_user_not_show_user",other,app,0,app.uid);
  test("negative_owner_uid",()->no("WINDOW_UID_PACKAGE",()->read(app.in(app.raw.replace("mOwnerUid="+app.uid+" ","mOwnerUid=-1 ")))));
  test("overflow_owner_uid",()->no("INTEGER_RANGE",()->read(app.in(app.raw.replace("mOwnerUid="+app.uid+" ","mOwnerUid=2147483648 ")))));
  test("duplicate_owner_uid",()->{String line=m("^    mOwnerUid=[^\\r\\n]+$",app.raw).group();no("WINDOW_UID_PACKAGE",()->read(app.in(app.raw.replace(line,line+"\n"+line))));});
  test("unknown_display",()->no("WINDOW_DISPLAY_UNKNOWN",()->read(app.in(app.raw.replace("mDisplayId="+app.display+" ","mDisplayId=2147483646 ")))));
  test("reference_show_user_mismatch",()->{String s=w.replaceAll("(?m)^  imeInputTarget in display# "+sys.display+" [^\\r\\n]+\\n","");int at=s.indexOf("  mTopFocusedDisplayId=");String bad=s.substring(0,at)+"  imeInputTarget in display# "+sys.display+" "+sys.ref(10)+"\n"+s.substring(at);no("WINDOW_REFERENCE_JOIN",()->read(bad));});
  test("summary_show_user_mismatch",()->{int foot=w.indexOf("  mGlobalConfiguration="),sum=w.indexOf("  Hiding System Alert Windows:");String bad=w.substring(0,sum<0?foot:sum)+"  Hiding System Alert Windows:\n  #0 "+sys.ref(10)+":\n"+sys.raw.substring(sys.raw.indexOf('\n')+1)+w.substring(foot);no("WINDOW_SUMMARY_JOIN",()->read(bad));});
  test("candidate_task_window",()->candidate(w,app,app.task,app.uid,app.user,"CANDIDATE_TASK_WINDOW_PRESENT"));
  test("candidate_uid_other_virtual_task",()->candidate(w,app,987654,app.uid,app.user,"FOREIGN_APP_WINDOW_UNJOINED"));
  test("candidate_uid_wrong_user",()->candidate(w,app,987654,app.uid%100000,app.user,"TASK_USER_IDENTITY"));
  test("candidate_uid_with_other_show_user",()->{if(mode.equals("baseline"))no("WINDOW_UID_USER",()->read(other));else candidate(other,app,987654,app.uid,app.user,"FOREIGN_APP_WINDOW_UNJOINED");});
  System.out.println("RESULT mode="+mode+" cases="+tests+" assertions="+assertions+" phone_operations=0 live_cleanup_proof=false");
 }
}
