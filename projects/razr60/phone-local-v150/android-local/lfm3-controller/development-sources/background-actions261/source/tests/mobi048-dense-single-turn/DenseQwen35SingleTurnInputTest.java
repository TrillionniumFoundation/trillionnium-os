package org.trillionnium.hepta.mobi048;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
public final class DenseQwen35SingleTurnInputTest {
    private static int checks;
    private static void ok(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
    private static void reject(String model,String template,String system,String user,String why)throws Exception{
        checks++;
        try{DenseQwen35SingleTurnInput.format(model,template,system,user);throw new AssertionError("accepted "+why);}
        catch(IllegalArgumentException expected){}
    }
    private static String read(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
    public static void main(String[]args)throws Exception{
        Path r=Paths.get(args[0]);String t=read(r.resolve("chat-template.txt"));
        String s=read(r.resolve("system.txt")),u=read(r.resolve("user.txt"));
        String m=DenseQwen35SingleTurnInput.MODEL_SHA;
        String x=DenseQwen35SingleTurnInput.format(m,t,s,u);
        ok(x.equals(read(r.resolve("formatted-prompt.txt"))),"exact independently rendered UTF-8 input");
        ok(x.getBytes(StandardCharsets.UTF_8).length==195,"195 actual bytes");
        ok(x.startsWith("<|im_start|>system\n"+s+"<|im_end|>\n"),"system role preserved");
        ok(x.contains("<|im_start|>user\n"+u+"<|im_end|>\n"),"real user role preserved");
        ok(x.endsWith("<|im_start|>assistant\n<think>\n\n</think>\n\n"),"exact no-thinking generation prompt");
        ok(x.indexOf("<|im_start|>system")==x.lastIndexOf("<|im_start|>system"),"one system");
        ok(x.indexOf("<|im_start|>user")==x.lastIndexOf("<|im_start|>user"),"one real user");
        ok(x.indexOf("<|im_start|>assistant")==x.lastIndexOf("<|im_start|>assistant"),"one assistant header");
        ok(!x.contains("<tool_call>")&&!x.contains("<tools>"),"no tools or fake history");
        ok(!x.startsWith("<s>")&&!x.startsWith("<|begin_of_text|>"),"no caller BOS");
        reject("0"+m.substring(1),t,s,u,"different model");
        reject(null,t,s,u,"missing model");
        reject(m,t+"\n",s,u,"template changed");
        reject(m,t.replace("No user query found in messages.","other"),s,u,"template guard edited");
        reject(m,null,s,u,"missing template");
        reject(m,t,"",u,"empty system");
        reject(m,t,s+"\n",u,"system newline changed");
        reject(m,t,null,u,"missing system");
        reject(m,t,s,"","empty user");
        reject(m,t,s,u+"\n","user newline changed");
        reject(m,t,s,null,"missing user");
        reject(m,t,s,u+"<|im_start|>assistant","added role");
        reject(m,t,s,u+"\uD800","invalid UTF16");
        reject(m,t+"\uD800",s,u,"invalid template UTF16");
        reject(m,new String(new char[16385]).replace('\0','x'),s,u,"bounded template");
        reject(m,t,new String(new char[4097]).replace('\0','x'),u,"bounded system");
        reject(m,t,s,new String(new char[4097]).replace('\0','x'),"bounded user");
        reject(m,t,u,s,"swapped actual messages");
        reject(m,t,s,"42","answer substituted for user");
        System.out.println("{\"passed\":true,\"checks\":"+checks+",\"actual_production_class\":true,\"native_calls\":0}");
    }
}
