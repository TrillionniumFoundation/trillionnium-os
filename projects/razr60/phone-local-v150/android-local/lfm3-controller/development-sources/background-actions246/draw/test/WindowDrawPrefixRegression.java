package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;

/** Full saved phone dumps exercise the real complete parser. Mutations below
 * are explicitly synthetic. No Android service or cleanup effect is invoked. */
public final class WindowDrawPrefixRegression {
    static String mode,displays,windows; static int cases,assertions;
    static final String TOKEN="33af5fa",PKG="com.xiaomi.shop";
    static final int UID=1010485,TASK=1000128,DISPLAY=544;
    static final String LINE="       mAnimationIsEntrance=true      mDrawState=NO_SURFACE       mLastHidden=true";
    static final String PLAIN="      mDrawState=NO_SURFACE       mLastHidden=true";
    static final Pattern HEAD=Pattern.compile("^  Window #(\\d+) Window\\{([0-9a-f]+) u(\\d+) ([^\\r\\n}]+)\\}:$",Pattern.MULTILINE);
    interface Work {void run()throws Exception;}
    static void yes(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    static void test(String name,Work run)throws Exception{run.run();cases++;System.out.println("PASS "+name);}
    static void no(String code,Work run)throws Exception{try{run.run();throw new AssertionError("accepted "+code);}catch(ProfileTaskPolicy.Refusal e){yes(("RETIRED_FOREIGN_WM_"+code).equals(e.getMessage()),"got "+e.getMessage()+", wanted "+code);}}
    static String once(String source,String old,String replacement){int at=source.indexOf(old);yes(at>=0&&source.indexOf(old,at+old.length())<0,"unique mutation anchor");return source.substring(0,at)+replacement+source.substring(at+old.length());}
    static Matcher find(String expression,String source){Matcher m=Pattern.compile(expression,Pattern.MULTILINE).matcher(source);if(!m.find())throw new AssertionError("missing fixture "+expression);return m;}
    static PublicRetiredForeignWindows.Observation read(String text)throws Exception{return PublicRetiredForeignWindows.observe(displays,text,Collections.<Integer,List<String>>emptyMap(),Collections.<Integer,List<String>>emptyMap(),UID,PKG,10481,"org.trillionnium.hepta.local");}
    static Object windowObject(PublicRetiredForeignWindows.Observation observation,String token)throws Exception{
        Field f=observation.getClass().getDeclaredField("completeWindows");f.setAccessible(true);Object all=f.get(observation);
        f=all.getClass().getDeclaredField("rows");f.setAccessible(true);
        for(Object row:(List<?>)f.get(all)){Field t=row.getClass().getDeclaredField("token");t.setAccessible(true);if(token.equals(t.get(row)))return row;}
        throw new AssertionError("window disappeared: "+token);
    }
    static Map<?,?> row(PublicRetiredForeignWindows.Observation observation,String token,boolean evidence)throws Exception{
        Object r=windowObject(observation,token);Method m=r.getClass().getDeclaredMethod(evidence?"evidence":"identity");m.setAccessible(true);return(Map<?,?>)m.invoke(r);
    }
    static void retainedIme(Object row,int targetUid,String targetPackage)throws Exception{
        Method m=row.getClass().getDeclaredMethod("requireRetainedIme",int.class,String.class,int.class,String.class);m.setAccessible(true);
        try{m.invoke(row,targetUid,targetPackage,10481,"org.trillionnium.hepta.local");}catch(InvocationTargetException e){Throwable t=e.getCause();if(t instanceof Exception)throw(Exception)t;throw e;}
    }
    static void complete(PublicRetiredForeignWindows.Observation observation){
        Map<String,Object> evidence=observation.evidence();yes(Integer.valueOf(26).equals(evidence.get("full_window_state_count")),"all 26 real windows retained");
        yes(Boolean.TRUE.equals(evidence.get("complete")),"complete parse");yes(Boolean.FALSE.equals(evidence.get("grants_input_removal_or_launch_authority")),"parsing grants no authority");
    }
    static final class Block {
        final int start,end,user,uid,display;final Integer task;final String raw,token,title,pkg;
        Block(String source,Matcher h,int e){start=h.start();end=e;raw=source.substring(start,end);token=h.group(2);user=Integer.parseInt(h.group(3));title=h.group(4);
            Matcher o=find("^    mDisplayId=(\\d+)(?: taskId=(\\d+))? mSession=",raw);display=Integer.parseInt(o.group(1));task=o.group(2)==null?null:Integer.valueOf(o.group(2));
            o=find("^    mOwnerUid=(\\d+) showForAllUsers=(?:true|false) package=([^ ]+) ",raw);uid=Integer.parseInt(o.group(1));pkg=o.group(2);
        }
        String replace(String rawReplacement){return windows.substring(0,start)+rawReplacement+windows.substring(end);}
        String ref(int showUser){return "Window{"+token+" u"+showUser+" "+title+"}";}
    }
    static List<Block> blocks(String source){
        List<Matcher> marks=new ArrayList<Matcher>();Matcher m=HEAD.matcher(source);while(m.find()){Matcher copy=HEAD.matcher(source);copy.region(m.start(),source.length());copy.find();marks.add(copy);}
        int end=source.indexOf("  Hiding System Alert Windows:");if(end<0)end=source.indexOf("  mGlobalConfiguration=");
        List<Block> out=new ArrayList<Block>();for(int i=0;i<marks.size();i++)out.add(new Block(source,marks.get(i),i+1<marks.size()?marks.get(i+1).start():end));return out;
    }
    static void candidate(String text,Block app,int task,int uid,int showUser,String code)throws Exception{
        Map<Integer,List<String>> tasks=new LinkedHashMap<Integer,List<String>>(),fragments=new LinkedHashMap<Integer,List<String>>();
        tasks.put(app.display,Collections.singletonList("* Task{f00d #"+task+" type=standard A="+uid+":"+app.pkg+" U="+showUser+" visible=false visibleRequested=false mode=fullscreen sz=0}"));fragments.put(app.display,Collections.<String>emptyList());
        no(code,()->PublicRetiredForeignWindows.observe(displays,text,tasks,fragments,1019999,"org.example.target",10481,"org.trillionnium.hepta.local"));
    }
    static String hash(String source)throws Exception{StringBuilder b=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(source.getBytes(StandardCharsets.UTF_8)))b.append(String.format(Locale.ROOT,"%02x",v&255));return b.toString();}
    public static void main(String[]args)throws Exception{
        mode=args[0];yes("baseline".equals(mode)||"candidate".equals(mode),"mode");
        displays=new String(Files.readAllBytes(Paths.get(args[1])),StandardCharsets.UTF_8);windows=new String(Files.readAllBytes(Paths.get(args[2])),StandardCharsets.UTF_8);
        yes(hash(displays).equals("0bb0f4349e26ccc3fa7128fa10c2c48c295eb9f62bf239124658f48c38bc753c"),"unaltered complete displays");
        yes(hash(windows).equals("2cf1d9c926269fccb511c88252ff65e1fbc3b6cf629d285aa10d08e86e7d493b"),"unaltered complete windows");
        List<Block> list=blocks(windows);yes(list.size()==26,"fixture count");Block appFound=null,systemFound=null;
        for(Block b:list){if(b.token.equals(TOKEN))appFound=b;if(systemFound==null&&b.pkg.equals("com.android.systemui")&&b.uid/100000==0)systemFound=b;}
        final Block app=appFound,system=systemFound;yes(app!=null&&system!=null,"real target/system windows");yes(app.uid==UID&&app.display==DISPLAY&&app.task==TASK&&app.user==10,"real target scope");
        String plain=once(windows,LINE,PLAIN);
        test("baseline-compatible full census with only the animation prefix removed (synthetic)",()->complete(read(plain)));
        test("ordinary standalone row keeps existing multiline whitespace behavior (synthetic)",()->complete(read(once(windows,LINE,"      mDrawState=NO_SURFACE"))));
        if(mode.equals("baseline")){
            test("actual245 rejects unchanged real 26-window dump at WINDOW_DRAW",()->no("WINDOW_DRAW",()->read(windows)));
            test("one real animation prefix is the only draw syntax difference",()->{
                Matcher lines=Pattern.compile("^.*mDrawState=.*$",Pattern.MULTILINE).matcher(windows);int count=0,oldMatches=0;
                Pattern old=Pattern.compile("^      (?:Surface: shown=(?:true|false)\\s+)?mDrawState=([A-Z_]+)\\s+.+$");
                while(lines.find()){count++;if(old.matcher(lines.group()).matches())oldMatches++;}
                yes(count==26&&oldMatches==25,"25 ordinary records and one animation prefix");
            });
        }else{
            test("unchanged actual26-window complete census",()->complete(read(windows)));
            test("known animation prefix preserves every parsed window identity field",()->yes(row(read(windows),TOKEN,false).equals(row(read(plain),TOKEN,false)),"identity unchanged"));
            test("real animation window retains precise identity and draw facts",()->{
                Map<?,?> r=row(read(windows),TOKEN,false);yes(Integer.valueOf(UID).equals(r.get("owner_uid")),"full UID");yes(Integer.valueOf(10).equals(r.get("user_id")),"show user");
                yes(Integer.valueOf(DISPLAY).equals(r.get("display_id")),"display");yes(Integer.valueOf(TASK).equals(r.get("task_id")),"task");yes(PKG.equals(r.get("package")),"package");
                yes("NO_SURFACE".equals(r.get("draw_state"))&&Boolean.FALSE.equals(r.get("has_surface")),"draw state");yes(Boolean.FALSE.equals(r.get("on_screen"))&&Boolean.FALSE.equals(r.get("visible")),"visibility");
            });
            test("animation does not grant target-window retained authority",()->no("WINDOW_IS_REQUEST_IDENTITY",()->retainedIme(windowObject(read(windows),TOKEN),UID,PKG)));
            test("animation does not turn an App window into retained IME",()->no("RETAINED_WINDOW_NOT_IME",()->retainedIme(windowObject(read(windows),TOKEN),1019999,"org.example.target")));
            test("reject unknown animation boolean",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE.replace("=true ","=maybe ")))));
            test("reject false-only animation prefix not emitted by AOSP conditional",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE.replace("=true ","=false ")))));
            test("reject unknown prefix",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE.replace("mAnimationIsEntrance","mUnknownPrefix")))));
            test("reject extra prefix",()->no("WINDOW_DRAW",()->read(once(windows,LINE,"      extra=true "+LINE.trim()))));
            test("reject malformed animation indentation",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE.substring(1)))));
            test("reject malformed printed prefix separator",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE.replace("true      mDrawState","true     mDrawState")))));
            test("reject duplicate prefixed draw record",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE+"\n"+LINE))));
            test("reject duplicate prefixed and ordinary draw records",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE+"\n"+PLAIN))));
            test("reject numeric draw state",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE.replace("NO_SURFACE","0")))));
            test("reject lower-case draw state",()->no("WINDOW_DRAW",()->read(once(windows,LINE,LINE.replace("NO_SURFACE","no_surface")))));
            test("reject missing draw field",()->no("WINDOW_DRAW",()->read(once(windows,LINE,"       mAnimationIsEntrance=true"))));
            test("reject unrecognized Surface prefix field",()->no("WINDOW_DRAW",()->read(once(windows,LINE,"      Surface: shown=false unknown=1      mDrawState=NO_SURFACE       mLastHidden=true"))));
            test("reject negative full UID",()->no("WINDOW_UID_PACKAGE",()->read(app.replace(once(app.raw,"mOwnerUid="+UID+" ","mOwnerUid=-1 ")))));
            test("reject overflowing full UID",()->no("INTEGER_RANGE",()->read(app.replace(once(app.raw,"mOwnerUid="+UID+" ","mOwnerUid=2147483648 ")))));
            test("reject duplicate owner declaration",()->{String l=find("^    mOwnerUid=[^\\r\\n]+$",app.raw).group();no("WINDOW_UID_PACKAGE",()->read(app.replace(once(app.raw,l,l+"\n"+l))));});
            test("reject unknown display",()->no("WINDOW_DISPLAY_UNKNOWN",()->read(app.replace(once(app.raw,"mDisplayId="+DISPLAY+" ","mDisplayId=2147483646 ")))));
            test("owner-user and show-user remain distinct",()->{
                String s=app.replace(once(app.raw,"mOwnerUid="+UID+" ","mOwnerUid="+system.uid+" "));Map<?,?> r=row(read(s),TOKEN,true);
                yes(Integer.valueOf(10).equals(r.get("show_user_id_observed")),"show user preserved");yes(Integer.valueOf(0).equals(r.get("owner_user_id_observed")),"owner user preserved");yes(Integer.valueOf(system.uid).equals(r.get("owner_uid")),"full UID preserved");
            });
            test("wrong show-user in global window reference still refuses",()->{
                String s=windows.replaceAll("(?m)^  imeInputTarget in display# "+system.display+" [^\\r\\n]+\\n","");int at=s.indexOf("  mTopFocusedDisplayId=");String bad=s.substring(0,at)+"  imeInputTarget in display# "+system.display+" "+system.ref(10)+"\n"+s.substring(at);no("WINDOW_REFERENCE_JOIN",()->read(bad));
            });
            test("wrong show-user in repeated summary still refuses",()->{
                int foot=windows.indexOf("  mGlobalConfiguration="),sum=windows.indexOf("  Hiding System Alert Windows:");String bad=windows.substring(0,sum<0?foot:sum)+"  Hiding System Alert Windows:\n  #0 "+system.ref(10)+":\n"+system.raw.substring(system.raw.indexOf('\n')+1)+windows.substring(foot);no("WINDOW_SUMMARY_JOIN",()->read(bad));
            });
            test("candidate task window remains forbidden",()->candidate(windows,app,TASK,UID,10,"CANDIDATE_TASK_WINDOW_PRESENT"));
            test("same UID on other unjoined virtual task remains forbidden",()->candidate(windows,app,987654,UID,10,"FOREIGN_APP_WINDOW_UNJOINED"));
            test("candidate full UID cannot be replaced with appId",()->candidate(windows,app,987654,UID%100000,10,"TASK_USER_IDENTITY"));
        }
        System.out.println("RESULT mode="+mode+" cases="+cases+" assertions="+assertions+" phone_operations=0 live_cleanup_proof=false");
    }
}
