package org.trillionnium.hepta.local;

import java.io.File;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Streaming payload import. ZIP metadata never supplies an output path or model identity.
 * Success means all 43 pinned model payloads passed; it does not authenticate the ZIP's central directory.
 * Verified publications survive interruption. Only the currently owned per-file stage is removed.
 */
final class LocalModelImportBundle {
    interface Check {void require()throws Exception;}
    private static final String ROOT=Mobi047Pins.MODEL_DIRECTORY+"/",EXPERTS="experts-htp-tiled/";
    private static final int HEADER_BYTES=2*65535+4096;
    private LocalModelImportBundle(){}
    static Map<String,LocalModelImportFile.Pin> members(){
        Map<String,LocalModelImportFile.Pin> values=new LinkedHashMap<String,LocalModelImportFile.Pin>();
        for(Mobi047Pins.FilePin member:Mobi047Pins.modelFiles()){
            if(values.put(member.path,LocalModelImportFile.mobi047Member(member.path))!=null)
                throw new IllegalStateException("固定模型包清单重复");
        }
        if(values.size()!=43)throw new IllegalStateException("固定模型包清单数量不符");
        return java.util.Collections.unmodifiableMap(values);
    }
    static long totalBytes(){
        long total=0;for(LocalModelImportFile.Pin pin:members().values())total=Math.addExact(total,pin.bytes);
        return total;
    }
    static void copy(File files,InputStream input,ModelImportStream.Cancellation cancel,
            ModelImportStream.Progress progress,Check check)throws Exception{
        copyMembers(files,input,members(),cancel,progress,check);
    }
    /** The only caller in the app supplies members() above; private to avoid a caller-defined file plan. */
    private static void copyMembers(File files,InputStream input,Map<String,LocalModelImportFile.Pin> members,
            ModelImportStream.Cancellation cancel,ModelImportStream.Progress progress,Check check)throws Exception{
        if(input==null||check==null||members.isEmpty())throw new IOException("固定模型包输入不可用");
        long sum=0;for(LocalModelImportFile.Pin pin:members.values())sum=Math.addExact(sum,pin.bytes);
        final long total=sum;
        long completed=0;int layout=-1,entries=0;
        Set<String> seen=new HashSet<String>(),filesSeen=new HashSet<String>();
        LocalModelImportFile.Stage stage=null;
        // Closing this wrapper releases the inflater, not the caller-owned provider.
        BoundedInput bounded=new BoundedInput(input,cancel);
        try(ZipInputStream zip=new ZipInputStream(bounded)){
            for(;;){
                ModelImportStream.check(cancel);bounded.budget(HEADER_BYTES);
                ZipEntry entry=zip.getNextEntry();
                ModelImportStream.check(cancel);
                if(entry==null)break;
                if(++entries>members.size()+2)throw new IOException("模型包条目过多");
                String name=entry.getName();
                if(!seen.add(name))throw new IOException("模型包成员重复");
                int found=name.startsWith(ROOT)?1:0;
                if(layout<0)layout=found;
                if(layout!=found)throw new IOException("模型包根目录混用");
                String relative=found==1?name.substring(ROOT.length()):name;
                if(entry.isDirectory()){
                    if(!((found==1&&relative.isEmpty())||EXPERTS.equals(relative)))
                        throw new IOException("模型包包含未知目录");
                    if(entry.getSize()>0)throw new IOException("模型包目录不是空条目");
                    bounded.budget(HEADER_BYTES);
                    if(zip.read()!=-1)throw new IOException("模型包目录含有内容");
                    continue;
                }
                LocalModelImportFile.Pin pin=members.get(relative);
                if(pin==null)throw new IOException("模型包包含未知文件："+name);
                if(!filesSeen.add(relative))throw new IOException("模型包成员重复");
                if(entry.getSize()!=-1&&entry.getSize()!=pin.bytes)
                    throw new IOException("模型包成员声明大小不符");
                check.require();ModelImportStream.check(cancel);
                // Even pathological streams of empty deflate blocks have a finite input allowance.
                bounded.budget(Math.addExact(Math.multiplyExact(pin.bytes,2),HEADER_BYTES));
                final long base=completed;
                ModelImportStream.Progress part=progress==null?null:(copied,ignored)->progress.copied(base+copied,total);
                if(LocalModelImportFile.ready(files,pin,cancel)){
                    // Never skip or closeEntry an existing member: consume, bound and hash its ZIP payload.
                    ModelImportStream.copy(zip,new OutputStream(){
                        @Override public void write(int value){}
                        @Override public void write(byte[] data,int offset,int length){}
                    },pin.bytes,pin.sha256,cancel,part);
                }else{
                    stage=LocalModelImportFile.begin(files,pin);
                    stage.copy(zip,cancel,part);
                }
                if(entry.getSize()!=pin.bytes||entry.getCompressedSize()<0||entry.getCrc()<0)
                    throw new IOException("模型包成员未完整读取");
                check.require();ModelImportStream.check(cancel);
                if(stage!=null){stage.publish(cancel);stage=null;}
                completed=Math.addExact(completed,pin.bytes);
                // ModelImportStream has read this entry's EOF, including the system ZIP CRC check.
                // getNextEntry therefore never drains an unconsumed entry.
            }
            if(filesSeen.size()!=members.size()||completed!=total)
                throw new IOException("模型包缺少固定成员（"+filesSeen.size()+"/"+members.size()+"）");
            ModelImportStream.check(cancel);check.require();
        }catch(Exception failure){
            if(stage!=null)try{stage.abort();}catch(Exception cleanup){failure.addSuppressed(cleanup);}
            throw failure;
        }
    }
    private static final class BoundedInput extends FilterInputStream {
        private final ModelImportStream.Cancellation cancel;
        private long remaining;
        BoundedInput(InputStream input,ModelImportStream.Cancellation cancel){super(input);this.cancel=cancel;}
        void budget(long value){remaining=value;}
        @Override public int read()throws IOException{
            ModelImportStream.check(cancel);
            if(remaining<=0)throw new IOException("模型包压缩输入超出成员上限");
            int value=in.read();ModelImportStream.check(cancel);
            if(value>=0)remaining--;return value;
        }
        @Override public int read(byte[] bytes,int offset,int length)throws IOException{
            if(length==0)return 0;
            ModelImportStream.check(cancel);
            if(remaining<=0)throw new IOException("模型包压缩输入超出成员上限");
            int count=in.read(bytes,offset,(int)Math.min(Math.min((long)length,remaining),ModelImportStream.BUFFER_BYTES));
            ModelImportStream.check(cancel);
            if(count==0)throw new IOException("模型包读取未前进");
            if(count>0){if(count>remaining||count>length)throw new IOException("模型包读取大小异常");remaining-=count;}
            return count;
        }
        @Override public void close(){/* The enclosing import owns provider close and its reservation. */}
    }
}
