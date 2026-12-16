package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;

/** Actual production recovery methods over real bounded host files. No census, Android or native claim. */
public final class Qwen4ModelRecoveryHostTest {
    static int checks;static File output;
    static final Qwen4Files.Guard LIVE=s->{};
    static final String A="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",B="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",C="cccccccccccccccccccccccccccccccc",D="dddddddddddddddddddddddddddddddd";
    interface Op{void run()throws Exception;}
    static void ok(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
    static void reject(String name,Op op)throws Exception{checks++;try{op.run();}catch(Exception expected){return;}throw new AssertionError("accepted "+name);}
    static final class Fixture {
        final Qwen4Files.Scope s;final File models;final HostNioFileOps ops;
        Fixture(String label)throws Exception{
            File root=Files.createTempDirectory(output.toPath(),label+"-").toFile();Qwen4FileComponentsHostTest.chmod(root,"rwx------");
            ops=new HostNioFileOps();s=Qwen4Files.Scope.fixture(ops,root);
            for(String part:new String[]{"mobi048-qwen4-model",Qwen4Files.BUNDLE_RELATIVE,Qwen4Files.BUNDLE_RELATIVE+"/models","mobi048-qwen4-acknowledgements"})s.makeDirectory(s.path(part));
            models=new File(s.bundle,"models");
        }
        void tx(String id)throws Exception{s.makeDirectory(s.path(Qwen4SidecarRecovery.ACKS+id));}
        File archive(String id,String leaf)throws Exception{return s.path(Qwen4SidecarRecovery.ACKS+id+"/model-sidecars/"+leaf);}
        void originals()throws Exception{for(String name:Qwen4SidecarRecovery.LEAVES)
            Qwen4FileComponentsHostTest.raw(new File(models,name),new byte[]{0,(byte)255,123,(byte)name.length()});}
    }
    public static void main(String[]args)throws Exception{
        output=new File(args[0]);
        Fixture unknown=new Fixture("unknown");unknown.originals();unknown.tx(A);
        Qwen4Files.Snapshot closure=Qwen4SidecarRecovery.recover(unknown.s,A,B,LIVE);
        Qwen4SidecarRecovery.verifyClosure(unknown.s,A,closure.sha,LIVE);
        Map<String,Object>closed=StrictJson.object(Qwen4Files.utf8(closure.data));
        ok("unknown".equals(closed.get("old_native_cleanup"))&&Boolean.FALSE.equals(closed.get("app_slot_released_by_module")),"opaque original bytes never become an exit/success claim");
        for(String name:Qwen4SidecarRecovery.LEAVES){
            ok(unknown.s.absent(new File(unknown.models,name)),"only archived fixed source removed: "+name);
            ok(Arrays.equals(new byte[]{0,(byte)255,123,(byte)name.length()},Files.readAllBytes(unknown.archive(A,name).toPath())),"invalid UTF8 preserved exactly: "+name);
            ok(unknown.ops.lstat(unknown.archive(A,name)).nlink==1,"private archive single link: "+name);
        }
        ok(new File(unknown.s.files,Qwen4SidecarRecovery.PREFIX+B+".record").isFile(),"model module never removes aggregate pending marker");
        reject("same transaction replay",()->Qwen4SidecarRecovery.recover(unknown.s,A,C,LIVE));
        File saved=unknown.archive(A,"runtime.json");byte[]old=Files.readAllBytes(saved.toPath());Qwen4FileComponentsHostTest.raw(saved,new byte[]{9});
        reject("archived bytes changed",()->Qwen4SidecarRecovery.verifyClosure(unknown.s,A,closure.sha,LIVE));
        Qwen4FileComponentsHostTest.raw(saved,old);
        // Restoring identical bytes still changes inode-time evidence; do not manufacture a valid prior closure.
        reject("same bytes with changed metadata",()->Qwen4SidecarRecovery.verifyClosure(unknown.s,A,closure.sha,LIVE));

        Fixture interrupted=new Fixture("interrupted");interrupted.originals();interrupted.tx(A);
        final int[]removals={0};reject("interruption before second exact source removal",()->Qwen4SidecarRecovery.recover(interrupted.s,A,B,stage->{
            if(stage.equals("copy-archive-before-unlink-known-source")&&++removals[0]==2)throw new java.io.IOException("injected cancellation");}));
        ok(interrupted.s.absent(new File(interrupted.models,"runtime.json"))&&interrupted.archive(A,"runtime.json").isFile(),"first archived original survives interrupted later copy");
        ok(new File(interrupted.models,"runtime.log").isFile()&&interrupted.archive(A,"runtime.log").isFile(),"interrupted copy retains source and destination");
        byte[]partial=Files.readAllBytes(interrupted.archive(A,"runtime.log").toPath());
        interrupted.tx(C);Qwen4Files.Snapshot second=Qwen4SidecarRecovery.recover(interrupted.s,C,D,LIVE);
        Qwen4SidecarRecovery.verifyClosure(interrupted.s,C,second.sha,LIVE);
        ok(Arrays.equals(partial,Files.readAllBytes(interrupted.archive(A,"runtime.log").toPath())),"fresh acknowledgement preserves previous independent copy");
        ok(interrupted.archive(A,"runtime.json").isFile()&&interrupted.archive(C,"runtime.log").isFile(),"new closure retains originals split across attempts");
        Qwen4FileComponentsHostTest.raw(interrupted.archive(A,"runtime.json"),new byte[]{1});
        reject("old removed source archive corruption",()->Qwen4SidecarRecovery.verifyClosure(interrupted.s,C,second.sha,LIVE));

        Fixture lost=new Fixture("lost");lost.originals();lost.tx(A);
        reject("first removal interruption",()->Qwen4SidecarRecovery.recover(lost.s,A,B,stage->{if(stage.equals("copy-archive-before-unlink-known-source"))throw new java.io.IOException("interrupt");}));
        Files.delete(new File(lost.models,"runtime.json").toPath());Qwen4FileComponentsHostTest.raw(lost.archive(A,"runtime.json"),new byte[]{1});lost.tx(C);
        reject("missing original and incomplete older copy",()->Qwen4SidecarRecovery.recover(lost.s,C,D,LIVE));
        ok(lost.archive(A,"runtime.json").length()==1,"failed recovery does not repair or overwrite old partial");

        Fixture hard=new Fixture("hardlink");hard.originals();hard.tx(A);File source=new File(hard.models,"runtime.log");Files.createLink(new File(hard.s.files,"linked").toPath(),source.toPath());
        reject("unrecognized two-link metadata",()->Qwen4SidecarRecovery.recover(hard.s,A,B,LIVE));ok(source.isFile(),"unknown hardlink left intact");
        Fixture alias=new Fixture("symlink");alias.tx(A);File outside=new File(alias.s.files,"outside");Qwen4FileComponentsHostTest.raw(outside,new byte[]{3});Files.createSymbolicLink(new File(alias.models,"runtime.json").toPath(),outside.toPath());
        reject("symlink model input",()->Qwen4SidecarRecovery.recover(alias.s,A,B,LIVE));ok(outside.length()==1,"symlink target untouched");
        Fixture noncanonical=new Fixture("unknown-pending");noncanonical.tx(A);Qwen4FileComponentsHostTest.raw(new File(noncanonical.s.files,Qwen4SidecarRecovery.PREFIX+"not-an-id.record"),new byte[]{1});
        reject("incomplete/corrupt pending filename inventory",()->Qwen4SidecarRecovery.recover(noncanonical.s,A,B,LIVE));
        Fixture cancelled=new Fixture("cancelled");cancelled.originals();cancelled.tx(A);
        reject("real reservation guard refusal",()->Qwen4SidecarRecovery.recover(cancelled.s,A,B,stage->{throw new java.io.IOException("not owned");}));
        ok(new File(cancelled.models,"runtime.json").isFile(),"guard failure precedes any removal");
        Fixture empty=new Fixture("empty");empty.tx(A);Qwen4Files.Snapshot emptyClosure=Qwen4SidecarRecovery.recover(empty.s,A,B,LIVE);
        Qwen4SidecarRecovery.verifyClosure(empty.s,A,emptyClosure.sha,LIVE);ok(true,"explicit all-five-absent closure");
        Qwen4FileComponentsHostTest.raw(new File(empty.models,"runtime.log"),new byte[]{5});
        reject("new sidecar after acknowledgement",()->Qwen4SidecarRecovery.verifyClosure(empty.s,A,emptyClosure.sha,LIVE));
        System.out.println(StrictJson.write(Qwen4Files.map("passed",true,"checks",checks,"actual_production_methods",true,"real_host_files",true,
            "Android_or_phone_execution",false,"process_census_claimed",false,"native_invocations",0,"slot_release_calls",0)));
    }
}
