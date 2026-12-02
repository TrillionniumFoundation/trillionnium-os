import org.trillionnium.hepta.local.Mobi047Contract;
import org.trillionnium.hepta.local.Mobi047Contract256;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/** Synthetic cross-profile protocol boundaries. No worker or Android action is launched. */
public final class Mobi047Prefill512CrossProfileTest {
    private interface Case { void run() throws Exception; }
    private static int checks;
    private static void yes(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
    private static void no(Case c,String label)throws Exception{
        boolean refused=false;try{c.run();}catch(IllegalArgumentException expected){refused=true;}
        yes(refused,label);
    }
    private static Object fixture(String name)throws Exception{
        Field f=Mobi047ContractHostTest.class.getDeclaredField(name);f.setAccessible(true);return f.get(null);
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> object(String name)throws Exception{
        Method m=Mobi047ContractHostTest.class.getDeclaredMethod(name);m.setAccessible(true);
        return (Map<String,Object>)m.invoke(null);
    }
    @SuppressWarnings("unchecked")
    private static Map<String,Object> receipt()throws Exception{
        Method m=Mobi047ContractHostTest.class.getDeclaredMethod("receipt",int.class);m.setAccessible(true);
        return (Map<String,Object>)m.invoke(null,5000);
    }
    private static byte[] ids()throws Exception{
        Method m=Mobi047ContractHostTest.class.getDeclaredMethod("ids",int.class);m.setAccessible(true);
        return (byte[])m.invoke(null,5000);
    }
    public static void main(String[] args)throws Exception{
        final Mobi047Contract.Task current=(Mobi047Contract.Task)fixture("T");
        final Mobi047Contract.Request request=(Mobi047Contract.Request)fixture("R");
        final Mobi047Contract256.Task oldTask=new Mobi047Contract256.Task(current.taskId,current.generation,
            current.uid,current.parentPid,current.displayId,current.leaseSha,current.runtimeSha);
        final Mobi047Contract256.Request oldRequest=new Mobi047Contract256.Request(oldTask,request.requestId,request.sequence,
            request.observationSha,(byte[])fixture("PROMPT"),(byte[])fixture("SYSTEM"),(byte[])fixture("GRAMMAR"),
            request.maximumTokens,request.timeoutMillis);
        final Map<String,Object> fresh=object("ready");
        final Map<String,Object> oldReady=new LinkedHashMap<String,Object>(fresh);
        oldReady.remove("batch");oldReady.remove("context_checkpoints");oldReady.put("ubatch",256);oldReady.put("schema",Mobi047Contract256.CONTROL);
        Mobi047Contract256.ready(oldReady,oldTask,4321);yes(true,"old256 positive control");
        Mobi047Contract.ready(fresh,current,4321);yes(true,"current512 positive control");
        no(()->Mobi047Contract.ready(oldReady,current,4321),"512 rejects original256 READY");
        no(()->Mobi047Contract256.ready(fresh,oldTask,4321),"original256 rejects 512 READY");
        for(String key:new String[]{"batch","ubatch"}){
            final Map<String,Object> wrong=object("ready");wrong.put(key,256);
            no(()->Mobi047Contract.ready(wrong,current,4321),"512 refuses wrong "+key);
        }
        final Map<String,Object> falseBank=object("ready");falseBank.put("bank",512);
        no(()->Mobi047Contract.ready(falseBank,current,4321),"512 does not widen expert bank");
        final byte[] raw=(byte[])fixture("RAW"), formatted=(byte[])fixture("FORMATTED"), tokens=ids();
        final Map<String,Object> newReceipt=receipt();
        final Map<String,Object> oldReceipt=new LinkedHashMap<String,Object>(newReceipt);
        oldReceipt.remove("context_checkpoints");oldReceipt.put("schema",Mobi047Contract256.REQUEST);
        Mobi047Contract256.receipt(Mobi047Contract256.json(oldReceipt),oldRequest,4321,raw,formatted,tokens);
        yes(true,"old256 original receipt positive control");
        no(()->Mobi047Contract.receipt(Mobi047Contract.json(oldReceipt),request,4321,raw,formatted,tokens),
            "512 refuses original256 request receipt");
        no(()->Mobi047Contract256.receipt(Mobi047Contract256.json(newReceipt),oldRequest,4321,raw,formatted,tokens),
            "original256 refuses 512 request receipt");
        final Map<String,Object> newTerminal=object("terminal");
        final Map<String,Object> oldTerminal=new LinkedHashMap<String,Object>(newTerminal);
        oldTerminal.remove("context_checkpoints");oldTerminal.put("schema","hepta.mobi047.task-terminal.v1");
        Mobi047Contract256.terminal(Mobi047Contract256.json(oldTerminal),oldTask,4321,1,1,0);
        yes(true,"old256 terminal positive control");
        no(()->Mobi047Contract.terminal(Mobi047Contract.json(oldTerminal),current,4321,1,1,0),
            "512 refuses original256 terminal");
        no(()->Mobi047Contract256.terminal(Mobi047Contract256.json(newTerminal),oldTask,4321,1,1,0),
            "original256 refuses 512 terminal");
        yes(!Mobi047Contract.CONTROL.equals(Mobi047Contract256.CONTROL)
            &&!Mobi047Contract.REQUEST.equals(Mobi047Contract256.REQUEST),"explicit experiment identity");
        System.out.println("Mobi047Prefill512CrossProfileTest PASS "+checks+" checks; synthetic=true; phone_operations=0");
    }
}
