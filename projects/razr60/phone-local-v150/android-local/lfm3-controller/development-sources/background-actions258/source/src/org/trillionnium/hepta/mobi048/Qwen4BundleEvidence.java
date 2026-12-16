package org.trillionnium.hepta.mobi048;

import java.io.File;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Verifies actual full payload bytes and extracts GGUF metadata from the same open trunk descriptor. */
public final class Qwen4BundleEvidence {
    public static final class Verified {
        public final String manifestSha;public final long fullBytesRead;public final int fileCount;
        public final Map<String,Qwen4Files.Snapshot> files;private final byte[]template;
        private Verified(String sha,long bytes,Map<String,Qwen4Files.Snapshot>f,byte[]t){manifestSha=sha;fullBytesRead=bytes;fileCount=f.size();files=Collections.unmodifiableMap(new LinkedHashMap<String,Qwen4Files.Snapshot>(f));template=t.clone();}
        public byte[] template(){return template.clone();}
        public Map<String,Object> record(){
            Map<String,Object>rows=new LinkedHashMap<String,Object>();for(Map.Entry<String,Qwen4Files.Snapshot>e:files.entrySet())rows.put(e.getKey(),e.getValue().record());
            return Qwen4Files.map("schema","hepta.qwen4.full-payload-evidence.v1","manifest_sha256",manifestSha,"payload_file_count",fileCount,
                "payload_full_bytes_read",fullBytesRead,"payloads",rows,"template_sha256",Qwen4PayloadPins.TEMPLATE_SHA,"template_bytes",template.length,
                "template_source","same_open_fully_hashed_GGUF","native_backend_qualified",false,"process_exit_proven",false);
        }
    }
    public static Verified verifyPinned(Qwen4Files.Scope scope,Qwen4Files.Guard guard)throws Exception{
        Qwen4Files.need(scope.isProduction(),"exact production App path required");
        return verifyEntries(scope,Qwen4PayloadPins.FILES,Qwen4PayloadPins.MANIFEST_SHA,Qwen4PayloadPins.TOTAL_BYTES,guard);
    }
    /** Package-private seam for real filesystem fixtures; no public arbitrary manifest or model path. */
    static Verified verifyEntries(Qwen4Files.Scope scope,Qwen4Files.Pin[]pins,String manifest,long expectedBytes,Qwen4Files.Guard guard)throws Exception{
        Qwen4Files.need(pins.length==43&&guard!=null,"43 exact payload entries");scope.dir(scope.bundle,true);
        Map<String,Set<String>>expected=new LinkedHashMap<String,Set<String>>();expected.put("models",new HashSet<String>());expected.put("experts-htp-tiled",new HashSet<String>());
        Set<String>unique=new HashSet<String>();long total=0;
        for(Qwen4Files.Pin pin:pins){String[]p=pin.path.split("/",-1);Qwen4Files.need(p.length==2&&expected.containsKey(p[0])&&unique.add(pin.path),"payload relative path/duplicate");expected.get(p[0]).add(p[1]);total=Math.addExact(total,pin.bytes);}
        Qwen4Files.need(total==expectedBytes,"exact bundle total");
        for(Map.Entry<String,Set<String>>e:expected.entrySet()){
            File dir=new File(scope.bundle,e.getKey());scope.dir(dir,true);Set<String>actual=new HashSet<String>(Arrays.asList(scope.ops.list(dir)));
            if(e.getKey().equals("models"))actual.removeAll(new HashSet<String>(Arrays.asList("runtime.json","runtime.log","benchmark.jsonl","hepta-qwen4-owner.json")));
            Qwen4Files.need(actual.equals(e.getValue()),"payload inventory differs, including partial/unknown files: "+dir);
        }
        Map<String,Qwen4Files.Snapshot>snapshots=new LinkedHashMap<String,Qwen4Files.Snapshot>();byte[]template=null;long bytes=0;
        for(Qwen4Files.Pin pin:pins){
            guard.check("payload-before:"+pin.path);File file=new File(scope.bundle,pin.path);Qwen4Files.Stat before=scope.owned(file,true,1);
            Qwen4Files.need(before.size==pin.bytes,"payload length: "+pin.path);MessageDigest md=MessageDigest.getInstance("SHA-256");long count=0;
            try(Qwen4Files.Read read=scope.ops.openReadNoFollow(file)){
                Qwen4Files.need(before.stable(read.fstat()),"payload opened identity differs");byte[]buffer=new byte[1024*1024];int n;
                while((n=read.stream().read(buffer))!=-1){Qwen4Files.need(n>0,"payload read made no progress");count=Math.addExact(count,n);Qwen4Files.need(count<=pin.bytes,"payload grew");md.update(buffer,0,n);guard.check("payload-chunk");}
                String sha=Qwen4Files.hex(md.digest());Qwen4Files.need(count==pin.bytes&&sha.equals(pin.sha),"payload SHA: "+pin.path);
                if(pin.path.equals("models/qwen4-les-hexagon.gguf")){read.position(0);template=new Metadata(read,pin.bytes,guard).template();}
                Qwen4Files.need(before.stable(read.fstat())&&before.stable(scope.ops.lstat(file)),"payload changed during full hash/template read");
                snapshots.put(pin.path,new Qwen4Files.Snapshot(file,before,sha,null));bytes=Math.addExact(bytes,count);
            }
            scope.parents(file);guard.check("payload-after:"+pin.path);
        }
        Qwen4Files.need(template!=null&&template.length==11670&&Qwen4Files.sha(template).equals(Qwen4PayloadPins.TEMPLATE_SHA),"actual GGUF template pin");
        recheck(scope,snapshots,guard);return new Verified(manifest,bytes,snapshots,template);
    }
    public static void recheck(Qwen4Files.Scope s,Verified verified,Qwen4Files.Guard guard)throws Exception{recheck(s,verified.files,guard);}
    private static void recheck(Qwen4Files.Scope s,Map<String,Qwen4Files.Snapshot>files,Qwen4Files.Guard guard)throws Exception{
        for(Qwen4Files.Snapshot snap:files.values()){guard.check("payload-identity-recheck");Qwen4Files.need(snap.stat.stable(s.owned(snap.file,true,1)),"payload changed after verification");}
    }
    static final class Metadata {
        static final long MAX_OFFSET=128L*1024*1024,MAX_READ=16L*1024*1024,MAX_ITEMS=2000000;
        final Qwen4Files.Read input;final long fileSize;final Qwen4Files.Guard guard;long offset,readBytes,items;
        Metadata(Qwen4Files.Read i,long size,Qwen4Files.Guard g){input=i;fileSize=size;guard=g;}
        byte[] take(int n)throws Exception{
            Qwen4Files.need(n>=0&&readBytes+n<=MAX_READ&&offset+n<=MAX_OFFSET&&offset+n<=fileSize,"GGUF header read bound");
            byte[]b=new byte[n];int at=0;while(at<n){int k=input.stream().read(b,at,n-at);Qwen4Files.need(k>0,"GGUF truncated");at+=k;}
            offset+=n;readBytes+=n;return b;
        }
        long u32()throws Exception{byte[]b=take(4);long n=0;for(int i=0;i<4;i++)n|=((long)b[i]&255)<<(8*i);return n;}
        long u64()throws Exception{byte[]b=take(8);Qwen4Files.need((b[7]&128)==0,"GGUF unsigned length overflow");long n=0;for(int i=0;i<8;i++)n|=((long)b[i]&255)<<(8*i);return n;}
        String string()throws Exception{long n=u64();Qwen4Files.need(n<=65536,"GGUF string bound");return Qwen4Files.utf8(take((int)n));}
        void skip(long n)throws Exception{Qwen4Files.need(n>=0&&n<=MAX_OFFSET-offset&&n<=fileSize-offset,"GGUF skip bound");offset+=n;input.position(offset);}
        int width(long k){switch((int)k){case 0:case 1:case 7:return 1;case 2:case 3:return 2;case 4:case 5:case 6:return 4;case 10:case 11:case 12:return 8;default:return 0;}}
        void skipValue(long kind,int depth)throws Exception{
            Qwen4Files.need(kind<=12&&depth<=2&&++items<=MAX_ITEMS,"GGUF value/depth/item bound");int w=width(kind);
            if(w!=0)skip(w);else if(kind==8)skip(u64());else if(kind==9){long inner=u32(),count=u64();Qwen4Files.need(inner<=12&&count<=MAX_ITEMS,"GGUF array count/type");
                int iw=width(inner);if(iw!=0)skip(Math.multiplyExact(count,iw));else for(long i=0;i<count;i++){if((i&1023)==0)guard.check("gguf-array");skipValue(inner,depth+1);}}
            else throw new IllegalStateException("GGUF unknown type");
        }
        byte[] template()throws Exception{
            Qwen4Files.need(Arrays.equals(take(4),new byte[]{'G','G','U','F'})&&u32()==3,"GGUF v3 required");long tensors=u64(),count=u64();
            Qwen4Files.need(tensors>0&&tensors<=100000&&count>0&&count<=4096,"GGUF counts");Set<String>seen=new HashSet<String>();String template=null,arch=null;
            for(long i=0;i<count;i++){guard.check("gguf-metadata");String key=string();Qwen4Files.need(seen.add(key),"duplicate GGUF key");long kind=u32();
                if(key.equals("tokenizer.chat_template")||key.equals("general.architecture")){Qwen4Files.need(kind==8,"GGUF text type");String v=string();if(key.equals("general.architecture"))arch=v;else template=v;}
                else skipValue(kind,0);
            }
            Qwen4Files.need("qwen4exp".equals(arch)&&template!=null&&!template.trim().isEmpty(),"Qwen4 actual embedded template");return template.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
    }
    private Qwen4BundleEvidence(){}
}
