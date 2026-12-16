package org.trillionnium.hepta.local;
import java.util.Map;
import java.util.LinkedHashMap;
public final class Qwen4AppSessionContractTest {
    static int count;
    static void check(boolean value,String name){count++;if(!value)throw new AssertionError(name);}
    static Map<String,Object> terminal(){
        Map<String,Object>m=new LinkedHashMap<String,Object>();
        m.put("schema",Qwen4AppSessionContract.SCHEMA);m.put("request_id","0123456789abcdef0123456789abcdef");
        m.put("app_uid",10481);m.put("phase","terminal");m.put("pending",false);m.put("running",false);
        m.put("cleanup_known",true);m.put("model_sidecars_known_closed",true);m.put("automatic_resume",false);m.put("app_receipt_sha256",new String(new char[64]).replace('\0','a'));
        m.put("launch_attempted",true);m.put("process_started",true);m.put("process_exit_observed",true);m.put("exit_code",0);return m;
    }
    public static void main(String[]args){
        check(Qwen4AppSessionContract.cleanTerminal(terminal(),10481),"normal completed direct child");
        Map<String,Object>m=terminal();m.put("exit_code",70);check(Qwen4AppSessionContract.cleanTerminal(m,10481),"observed model failure can release");
        m=terminal();m.put("exit_code",137);check(Qwen4AppSessionContract.cleanTerminal(m,10481),"observed forced direct-child exit can release");
        m=terminal();m.put("launch_attempted",false);m.put("process_started",false);m.put("process_exit_observed",false);m.put("exit_code",null);
        check(Qwen4AppSessionContract.cleanTerminal(m,10481),"proved prelaunch failure can release");
        for(String key:new String[]{"phase","pending","running","cleanup_known","model_sidecars_known_closed","automatic_resume","app_receipt_sha256","request_id","app_uid","launch_attempted","process_started","process_exit_observed","exit_code"}){
            m=terminal();m.remove(key);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"missing "+key+" cannot clear startup barrier");
        }
        m=terminal();m.put("phase","launching");check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"crash between start and attach remains blocked");
        m=terminal();m.put("process_started",false);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"no worker claim is not never-started proof");
        m=terminal();m.put("process_exit_observed",false);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"destroy returning is not observed exit");
        m=terminal();m.put("cleanup_known",false);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"unknown cleanup stays blocked");
        m=terminal();m.put("app_uid",10482);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"wrong App UID");
        m=terminal();m.put("exit_code",Double.NaN);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"invalid exit");
        m=terminal();m.put("exit_code",Double.POSITIVE_INFINITY);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"infinite exit");
        m=terminal();m.put("exit_code",1.5);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"fractional exit");
        for(int bits=0;bits<16;bits++){
            boolean attempt=(bits&1)!=0,returned=(bits&2)!=0,observed=(bits&4)!=0,alive=(bits&8)!=0;
            boolean expected=bits==0||bits==7;
            check(Qwen4AppSessionContract.cleanupKnown(attempt,returned,observed,alive)==expected,"direct-child truth-table "+bits);
        }
        m=terminal();m.put("model_sidecars_known_closed",false);check(!Qwen4AppSessionContract.cleanTerminal(m,10481),"known Process exit cannot bypass unknown model metadata");
        for(int bits=0;bits<16;bits++)check(Qwen4AppSessionContract.canRelease((bits&1)!=0,(bits&2)!=0,(bits&4)!=0,(bits&8)!=0)==(bits==7),"physical exit/model metadata/terminal publication/recovery barrier truth-table "+bits);
        check(Qwen4AppSessionContract.cleanupKnown(false,false,false,false),"no child is separate physical-cleanup evidence");
        check(!Qwen4AppSessionContract.canRelease(true,true,true,true),"prior-journal refusal retains original External slot despite no child and absent model sidecars");
        check(!Qwen4AppSessionContract.canRelease(true,true,false,false),"receipt write failure cannot release");
        check(Qwen4AppSessionContract.canRelease(true,true,true,false),"ordinary known prelaunch failure may release after terminal persistence");
        check(!Qwen4AppSessionContract.cleanTerminal(null,10481),"missing journal");
        System.out.println("PASS "+count+" startup/lifecycle contract cases; no Android/phone/NPU execution claimed");
    }
}

