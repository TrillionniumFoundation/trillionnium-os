package org.trillionnium.hepta.mobi048;

import android.system.Os;
import android.system.StructStat;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Executes the actual compiled production methods; no native code or device operations. */
public final class InstalledCodeContract143Test {
    interface Op {void run()throws Exception;}
    static final List<String> checks=new ArrayList<String>();
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks.add(label);}
    static void rejected(Op op,String label)throws Exception{
        boolean failed=false;try{op.run();}catch(IllegalStateException|IOException|SecurityException expected){failed=true;}
        check(failed,label);
    }
    static final class CodeFile extends File {
        private static final long serialVersionUID=1L;
        boolean read=true,write=false,absolute=true,security=false;
        String canonical;
        CodeFile(String path){super(path);canonical=path;}
        public boolean isAbsolute(){return absolute;}
        public String getCanonicalPath(){return canonical;}
        public boolean canRead(){if(security)throw new SecurityException("fixture permission unavailable");return read;}
        public boolean canWrite(){return write;}
    }
    static StructStat base(){return new StructStat(2097269,331999,0100555,3,1000,1000,52413734,100,100);}
    static void accepted(StructStat value,CodeFile file,String label)throws Exception{
        Os.bind(value,value.copy());check(AppOwnedBridgeMain.installedFile(file)==value,label);
        check(Os.calls==2,label+" rechecked identity after access");
    }
    static void metadataRejected(StructStat value,CodeFile file,String label)throws Exception{
        Os.bind(value,value.copy());rejected(()->AppOwnedBridgeMain.installedFile(file),label);
    }
    @SuppressWarnings("unchecked")
    public static void main(String[]args)throws Exception{
        Map<String,Object> evidence=StrictJson.object(new String(Files.readAllBytes(new File(args[0]).toPath()),StandardCharsets.UTF_8));
        Map<String,Object> audit=(Map<String,Object>)evidence.get("audit");
        Map<String,Object> shell=(Map<String,Object>)audit.get("shell_stat"),app=(Map<String,Object>)audit.get("app_stat");
        String line=((String)app.get("text")).trim();String[]v=line.split("\\|",9);
        check(v.length==9&&v[0].equals("regular file")&&((String)shell.get("text")).startsWith(line+"\n"),"actual140 shell and App stat are identical");
        StructStat actual=new StructStat(Long.parseLong(v[1]),Long.parseLong(v[2]),0100000|Integer.parseInt(v[5],8),Long.parseLong(v[6]),Integer.parseInt(v[3]),Integer.parseInt(v[4]),Long.parseLong(v[7]),100,100);
        // Root's stat receipt has no mtime/ctime. Equal synthetic values model a stable pair;
        // their individual change rejection is tested below, never claimed as phone observations.
        CodeFile file=new CodeFile(v[8]);file.read=Boolean.TRUE.equals(audit.get("app_can_read"));file.write=!Boolean.TRUE.equals(audit.get("app_cannot_write"));
        check(actual.st_nlink==3&&actual.st_uid==1000&&actual.st_mode==0100555,"actual140 trusted installed nlink3 fixture");
        if(args.length>1&&args[1].equals("baseline")){
            Os.bind(actual,actual.copy());rejected(()->AppOwnedBridgeMain.installedFile(file),"baseline141 reproduces actual140 rejection");
            System.out.println(StrictJson.write(AppOwnedBridgeMain.map("passed",true,"baseline_reproduction",true,"checks",checks.size(),"names",checks)));return;
        }
        accepted(actual,file,"actual140 installed APK nlink3 accepted");
        for(long links:new long[]{1,2,4}){StructStat s=base();s.st_nlink=links;accepted(s,file,"stable installed nlink"+links+" accepted");}
        StructStat root=base();root.st_uid=0;root.st_gid=0;root.st_mode=0100644;accepted(root,file,"root-owned installed native style accepted");
        for(long links:new long[]{0,-1}){StructStat s=base();s.st_nlink=links;metadataRejected(s,file,"nonpositive installed links "+links+" rejected");}
        for(int uid:new int[]{10481,2000,1001}){StructStat s=base();s.st_uid=uid;metadataRejected(s,file,"untrusted owner "+uid+" rejected");}
        for(int type:new int[]{0040000,0120000,0010000,0140000}){StructStat s=base();s.st_mode=type|0555;metadataRejected(s,file,"nonregular type "+type+" rejected");}
        for(int mode:new int[]{0100575,0100557,0100777}){StructStat s=base();s.st_mode=mode;metadataRejected(s,file,"group or other writable mode rejected "+mode);}
        CodeFile writable=new CodeFile(file.getPath());writable.write=true;metadataRejected(base(),writable,"actual App write access rejected despite owner/mode");
        CodeFile unreadable=new CodeFile(file.getPath());unreadable.read=false;metadataRejected(base(),unreadable,"actual App read denial rejected");
        CodeFile denied=new CodeFile(file.getPath());denied.security=true;metadataRejected(base(),denied,"unknown access permission rejected");
        CodeFile alias=new CodeFile(file.getPath());alias.canonical=file.getPath()+".target";metadataRejected(base(),alias,"symlink or noncanonical path rejected");
        CodeFile relative=new CodeFile(file.getPath());relative.absolute=false;metadataRejected(base(),relative,"relative path rejected");
        metadataRejected(base(),new CodeFile("/data/user/0/org.trillionnium.hepta.local/files/code.apk"),"private file cannot enter installed contract");
        metadataRejected(base(),new CodeFile("/data/application/base.apk"),"prefix lookalike rejected");
        Os.bind(base(),base());Os.throwRead=true;rejected(()->AppOwnedBridgeMain.installedFile(file),"lstat failure remains rejection");
        String[]fields={"st_dev","st_ino","st_uid","st_gid","st_mode","st_size","st_mtime","st_ctime","st_nlink"};
        for(String field:fields){
            StructStat first=base(),second=first.copy();java.lang.reflect.Field f=StructStat.class.getField(field);
            if(f.getType()==Integer.TYPE)f.setInt(second,f.getInt(second)+1);else f.setLong(second,f.getLong(second)+1);
            Os.bind(first,second);rejected(()->AppOwnedBridgeMain.installedFile(file),"access-check identity race "+field+" rejected");
            check(!AppOwnedBridgeMain.sameStat(first,second),"original live/hash sameStat rejects "+field);
        }
        StructStat privateOne=base();privateOne.st_uid=10481;privateOne.st_gid=10481;privateOne.st_mode=0100600;privateOne.st_nlink=1;
        Os.bind(privateOne,privateOne);check(AppOwnedBridgeMain.privateFile(file)==privateOne,"private single-link contract preserved");
        for(long links:new long[]{0,2,3}){StructStat s=privateOne.copy();s.st_nlink=links;Os.bind(s,s);rejected(()->AppOwnedBridgeMain.privateFile(file),"private nlink"+links+" still rejected");}
        StructStat wrong=privateOne.copy();wrong.st_uid=1000;Os.bind(wrong,wrong);rejected(()->AppOwnedBridgeMain.privateFile(file),"system owner cannot impersonate private request");
        File hashFile=File.createTempFile("preflight143-hash-",".txt");Files.write(hashFile.toPath(),"bound bytes".getBytes(StandardCharsets.UTF_8));
        Os.bind(privateOne,privateOne);String sha=AppOwnedBridgeMain.hash(hashFile);AppOwnedBridgeMain.checkHash(hashFile,sha);check(true,"production full byte SHA accepts exact bytes");
        Files.write(hashFile.toPath(),"changed bytes".getBytes(StandardCharsets.UTF_8));Os.bind(privateOne,privateOne);rejected(()->AppOwnedBridgeMain.checkHash(hashFile,sha),"production full byte SHA rejects tampered payload");
        Os.bind(privateOne,privateOne);rejected(()->AppOwnedBridgeMain.checkHash(hashFile,"invalid"),"production SHA syntax gate remains");
        check(hashFile.delete(),"own temporary hash fixture removed");
        System.out.println(StrictJson.write(AppOwnedBridgeMain.map("passed",true,"checks",checks.size(),"names",checks,"actual_compiled_production_methods",true,"Android_syscalls_are_test_ports",true,"Android_executed",false,"phone_operations",0,"native_inference",false)));
    }
}
