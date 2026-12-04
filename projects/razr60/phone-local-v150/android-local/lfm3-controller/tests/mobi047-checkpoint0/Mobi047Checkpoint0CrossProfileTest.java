import org.trillionnium.hepta.local.Mobi047Contract;
import org.trillionnium.hepta.local.Mobi047ContractCheckpoint1;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
/** Synthetic schema/count boundary only. No model or Phone execution. */
public final class Mobi047Checkpoint0CrossProfileTest {
 private interface Case {void run()throws Exception;}
 private static int checks;
 private static void yes(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
 private static void no(Case c,String label)throws Exception{boolean rejected=false;try{c.run();}catch(IllegalArgumentException expected){rejected=true;}yes(rejected,label);}
 private static Object field(String n)throws Exception{Field f=Mobi047ContractHostTest.class.getDeclaredField(n);f.setAccessible(true);return f.get(null);}
 @SuppressWarnings("unchecked")
 private static Map<String,Object> obj(String n)throws Exception{Method m=Mobi047ContractHostTest.class.getDeclaredMethod(n);m.setAccessible(true);return (Map<String,Object>)m.invoke(null);}
 @SuppressWarnings("unchecked")
 private static Map<String,Object> receipt()throws Exception{Method m=Mobi047ContractHostTest.class.getDeclaredMethod("receipt",int.class);m.setAccessible(true);return (Map<String,Object>)m.invoke(null,5000);}
 private static byte[] ids()throws Exception{Method m=Mobi047ContractHostTest.class.getDeclaredMethod("ids",int.class);m.setAccessible(true);return (byte[])m.invoke(null,5000);}
 public static void main(String[]args)throws Exception{
  Mobi047Contract.Task current=(Mobi047Contract.Task)field("T");Mobi047Contract.Request req=(Mobi047Contract.Request)field("R");
  Mobi047ContractCheckpoint1.Task old=new Mobi047ContractCheckpoint1.Task(current.taskId,current.generation,current.uid,current.parentPid,current.displayId,current.leaseSha,current.runtimeSha);
  Mobi047ContractCheckpoint1.Request oldReq=new Mobi047ContractCheckpoint1.Request(old,req.requestId,req.sequence,req.observationSha,(byte[])field("PROMPT"),(byte[])field("SYSTEM"),(byte[])field("GRAMMAR"),req.maximumTokens,req.timeoutMillis);
  Map<String,Object> ready=obj("ready"),oldReady=new LinkedHashMap<String,Object>(ready);oldReady.remove("context_checkpoints");oldReady.put("schema",Mobi047ContractCheckpoint1.CONTROL);
  Mobi047ContractCheckpoint1.ready(oldReady,old,4321);yes(true,"original512 checkpoint1 positive");
  Mobi047Contract.ready(ready,current,4321);yes(true,"checkpoint0 positive");
  no(()->Mobi047Contract.ready(oldReady,current,4321),"new rejects old READY");
  no(()->Mobi047ContractCheckpoint1.ready(ready,old,4321),"old rejects new READY");
  byte[] raw=(byte[])field("RAW"),formatted=(byte[])field("FORMATTED"),tokens=ids();
  Map<String,Object> rec=receipt(),oldRec=new LinkedHashMap<String,Object>(rec);oldRec.remove("context_checkpoints");oldRec.put("schema",Mobi047ContractCheckpoint1.REQUEST);
  Mobi047ContractCheckpoint1.receipt(Mobi047ContractCheckpoint1.json(oldRec),oldReq,4321,raw,formatted,tokens);yes(true,"original receipt positive");
  Mobi047Contract.receipt(Mobi047Contract.json(rec),req,4321,raw,formatted,tokens);yes(true,"new receipt positive");
  no(()->Mobi047Contract.receipt(Mobi047Contract.json(oldRec),req,4321,raw,formatted,tokens),"new rejects old request receipt");
  no(()->Mobi047ContractCheckpoint1.receipt(Mobi047ContractCheckpoint1.json(rec),oldReq,4321,raw,formatted,tokens),"old rejects new request receipt");
  Map<String,Object> term=obj("terminal"),oldTerm=new LinkedHashMap<String,Object>(term);oldTerm.remove("context_checkpoints");oldTerm.put("schema","hepta.mobi047.prefill512.task-terminal.v1");
  Mobi047ContractCheckpoint1.terminal(Mobi047ContractCheckpoint1.json(oldTerm),old,4321,1,1,0);yes(true,"original terminal positive");
  Mobi047Contract.terminal(Mobi047Contract.json(term),current,4321,1,1,0);yes(true,"new terminal positive");
  no(()->Mobi047Contract.terminal(Mobi047Contract.json(oldTerm),current,4321,1,1,0),"new rejects old terminal");
  no(()->Mobi047ContractCheckpoint1.terminal(Mobi047ContractCheckpoint1.json(term),old,4321,1,1,0),"old rejects new terminal");
  for(Object bad:new Object[]{1,-1,"0",Boolean.FALSE,null}){
   Map<String,Object> a=new LinkedHashMap<String,Object>(ready),b=new LinkedHashMap<String,Object>(rec),c=new LinkedHashMap<String,Object>(term);
   if(bad==null){a.remove("context_checkpoints");b.remove("context_checkpoints");c.remove("context_checkpoints");}
   else{a.put("context_checkpoints",bad);b.put("context_checkpoints",bad);c.put("context_checkpoints",bad);}
   no(()->Mobi047Contract.ready(a,current,4321),"exact checkpoint READY");
   no(()->Mobi047Contract.receipt(Mobi047Contract.json(b),req,4321,raw,formatted,tokens),"exact checkpoint request");
   no(()->Mobi047Contract.terminal(Mobi047Contract.json(c),current,4321,1,1,0),"exact checkpoint terminal");
  }
  Map<String,Object> floating=new LinkedHashMap<String,Object>(ready);floating.put("context_checkpoints",0.0);
  no(()->Mobi047Contract.ready(floating,current,4321),"floating zero is not integer");
  for(String k:new String[]{"bank","batch","ubatch","cache_slots"}){
   Map<String,Object>a=new LinkedHashMap<String,Object>(ready);a.put(k,0);
   no(()->Mobi047Contract.ready(a,current,4321),"unchanged exact profile "+k);
  }
  yes(!Mobi047Contract.CONTROL.equals(Mobi047ContractCheckpoint1.CONTROL)&&!Mobi047Contract.REQUEST.equals(Mobi047ContractCheckpoint1.REQUEST),"separate experiment schema");
  System.out.println("Mobi047Checkpoint0CrossProfileTest PASS "+checks+" checks; synthetic=true; phone_operations=0");
 }
}
