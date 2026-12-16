package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

/** Actual production metadata IO and disk arithmetic over bounded host fixtures, never Android admission. */
public final class Qwen4PriorJournalDiskHostTest {
    static int checks;static File root;
    static final String A="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",B="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
    static final Qwen4Files.Guard LIVE=s->{};
    interface Op{void run()throws Exception;}
    static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static void reject(String why,Op action)throws Exception{checks++;try{action.run();}catch(Exception expected){return;}throw new AssertionError("accepted "+why);}
    static final class Fixture{
        final Qwen4Files.Scope s;final File journal,run;final HostNioFileOps ops;
        Fixture(String name)throws Exception{this(name,new HostNioFileOps());}
        Fixture(String name,HostNioFileOps o)throws Exception{
            ops=o;File f=Files.createTempDirectory(root.toPath(),name+"-").toFile();Qwen4FileComponentsHostTest.chmod(f,"rwx------");s=Qwen4Files.Scope.fixture(o,f);
            s.makeDirectory(s.path("mobi048-qwen4-app-owned"));s.makeDirectory(s.session(A));s.makeDirectory(s.session(B));
            journal=s.path("mobi048-qwen4-app-session.json");run=s.session(B);
        }
        Qwen4Files.Snapshot put(byte[]raw)throws Exception{Qwen4FileComponentsHostTest.raw(journal,raw);return Qwen4Files.read(s,journal,65536,LIVE);}
        File copy(){return new File(run,"prior-global-journal.bin");}
    }
    static final class FsyncFail extends HostNioFileOps{
        public Qwen4Files.Write createExclusiveNoFollow(final File f)throws Exception{
            final Qwen4Files.Write out=super.createExclusiveNoFollow(f);
            return new Qwen4Files.Write(){public java.io.OutputStream stream(){return out.stream();}public Qwen4Files.Stat fstat()throws Exception{return out.fstat();}
                public void sync()throws Exception{if(f.getName().equals("prior-global-journal.bin"))throw new java.io.IOException("preservation fsync failure");out.sync();}
                public void close()throws Exception{out.close();}};
        }
    }
    static void journals()throws Exception{
        byte[] original="{\"schema\":\"historical-test-only\",\"spacing\":   3}\n".getBytes(StandardCharsets.UTF_8);
        Fixture f=new Fixture("terminal-no-sidecars");Qwen4Files.Snapshot old=f.put(original);
        Qwen4SidecarTransaction.PriorJournal p=Qwen4SidecarTransaction.preservePriorJournal(f.s,B,old,LIVE);p.verifyBeforeReplacement();
        ok(Arrays.equals(original,Files.readAllBytes(f.journal.toPath())),"original global journal is not removed or rewritten");
        ok(Arrays.equals(original,Files.readAllBytes(f.copy().toPath())),"original spacing/newline bytes preserved exactly");
        ok(!Files.isSameFile(f.journal.toPath(),f.copy().toPath()),"independent archive inode; no second private link");
        ok(f.ops.lstat(f.journal).nlink==1&&f.ops.lstat(f.copy()).nlink==1,"private inputs retain single links");
        Map<String,Object> record=p.record();ok(Boolean.FALSE.equals(record.get("model_or_process_cleanup_proven")),"copy does not authorize old cleanup or slot release");
        Map<String,Object>proof=StrictJson.object(Qwen4Files.utf8(Files.readAllBytes(new File(f.run,"prior-global-journal-preservation.json").toPath())));
        ok(Boolean.FALSE.equals(proof.get("new_request_admitted_by_module"))&&B.equals(proof.get("next_nonce")),"preservation bound to new nonce without admitting request");
        reject("replay does not overwrite archive",()->Qwen4SidecarTransaction.preservePriorJournal(f.s,B,old,LIVE));
        Qwen4FileComponentsHostTest.raw(f.journal,"new current bytes".getBytes(StandardCharsets.UTF_8));
        reject("source changes before replacement",p::verifyBeforeReplacement);
        ok(Arrays.equals(original,Files.readAllBytes(f.copy().toPath())),"old bytes survive independent current journal replacement fixture");

        Fixture ack=new Fixture("ack-idle-no-sidecars");byte[]ackBytes="ack-idle\nopaque-history\n".getBytes(StandardCharsets.UTF_8);
        Qwen4SidecarTransaction.PriorJournal ap=Qwen4SidecarTransaction.preservePriorJournal(ack.s,B,ack.put(ackBytes),LIVE);ap.verifyBeforeReplacement();
        ok(Arrays.equals(ackBytes,Files.readAllBytes(ack.copy().toPath())),"acknowledged idle raw bytes preserved through same path");
        Qwen4FileComponentsHostTest.raw(ack.copy(),new byte[]{9});reject("saved copy changed before replacement",ap::verifyBeforeReplacement);
        ok(Arrays.equals(ackBytes,Files.readAllBytes(ack.journal.toPath())),"copy corruption leaves original source intact");

        Fixture empty=new Fixture("actual-absence");Qwen4SidecarTransaction.PriorJournal ep=Qwen4SidecarTransaction.preservePriorJournal(empty.s,B,null,LIVE);ep.verifyBeforeReplacement();
        ok(!empty.copy().exists()&&!empty.journal.exists(),"observed absence does not create fake empty original");
        empty.put(new byte[]{1});reject("new prior journal after absence proof",ep::verifyBeforeReplacement);
        Fixture present=new Fixture("false-absence");present.put(original);reject("null snapshot cannot imply actual absence",()->Qwen4SidecarTransaction.preservePriorJournal(present.s,B,null,LIVE));

        Fixture fail=new Fixture("copy-fsync",new FsyncFail());Qwen4Files.Snapshot fp=fail.put(original);
        reject("archive fsync failure",()->Qwen4SidecarTransaction.preservePriorJournal(fail.s,B,fp,LIVE));
        ok(Arrays.equals(original,Files.readAllBytes(fail.journal.toPath()))&&fail.copy().exists(),"failed archive keeps both original and partial candidate");
        ok(!new File(fail.run,"prior-global-journal-preservation.json").exists(),"failed copy never publishes a complete preservation receipt");
        Fixture cancel=new Fixture("guard-cancel");Qwen4Files.Snapshot cp=cancel.put(original);
        reject("guard refusal",()->Qwen4SidecarTransaction.preservePriorJournal(cancel.s,B,cp,s->{throw new java.io.IOException("not owned");}));
        ok(Arrays.equals(original,Files.readAllBytes(cancel.journal.toPath()))&&!cancel.copy().exists(),"guard failure makes no copy/source mutation");
        Fixture wrong=new Fixture("wrong-source");Qwen4Files.Snapshot ws=Qwen4Files.writeNew(wrong.s,new File(wrong.run,"other.json"),original,LIVE);
        reject("unrelated source cannot enter global journal archive",()->Qwen4SidecarTransaction.preservePriorJournal(wrong.s,B,ws,LIVE));
        Fixture raw=new Fixture("opaque-raw");byte[]opaque={0,(byte)255,13,10};Qwen4SidecarTransaction.preservePriorJournal(raw.s,B,raw.put(opaque),LIVE);
        ok(Arrays.equals(opaque,Files.readAllBytes(raw.copy().toPath())),"raw preservation does not silently reserialize arbitrary bytes");
        // The App's separately tested/reviewed terminal/ACK verifier rejects opaque history before calling this IO primitive.
    }
    static void disks()throws Exception{
        Qwen4Files.Stat dir=new Qwen4Files.Stat(1,2,4096,10481,10481,0040700,2,3,4);
        Qwen4DiskAdmission.Sample exact=Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,4096,10000000,3000000,2097152);
        exact.requireReserve();ok(exact.availableBytes==8589934592L,"8 GiB boundary uses actual available blocks");
        ok(Boolean.FALSE.equals(exact.record().get("blocks_reserved_by_module")),"sample is not a hard disk reservation");
        Qwen4DiskAdmission.Sample low=Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,4096,10000000,3000000,2097151);
        reject("one block below reserve",low::requireReserve);
        reject("zero available",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,4096,10000000,3000000,0).requireReserve());
        reject("available exceeds free",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,4096,10,2,3));
        reject("free exceeds total",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,4096,2,3,1));
        reject("negative blocks",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,4096,10,2,-1));
        reject("zero block size",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,0,10,2,1));
        reject("total overflow",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,1001,Long.MAX_VALUE,10,2,1));
        reject("clock rollback",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,999,4096,10,2,1));
        reject("stale sampling window",()->Qwen4DiskAdmission.validated("/fixture",dir,1000,3001,4096,10,2,1));
        reject("missing directory identity",()->Qwen4DiskAdmission.validated("/fixture",null,1000,1001,4096,10,2,1));
        Fixture fixture=new Fixture("not-android");reject("host scope cannot impersonate actual StatFs source",()->Qwen4DiskAdmission.capture(fixture.s));
    }
    public static void main(String[]args)throws Exception{
        root=new File(args[0]);journals();disks();
        System.out.println(StrictJson.write(Qwen4Files.map("passed",true,"checks",checks,"actual_production_methods",true,
            "real_host_metadata_files",true,"Android_StatFs_executed",false,"phone_operations",0,"model_bytes_written",0)));
    }
}
