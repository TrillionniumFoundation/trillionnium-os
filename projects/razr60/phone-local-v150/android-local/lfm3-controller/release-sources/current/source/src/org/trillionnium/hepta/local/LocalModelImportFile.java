package org.trillionnium.hepta.local;

import android.os.ParcelFileDescriptor;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.json.JSONObject;

/** One private file transaction. Atomic no-replace rename never replaces an existing destination.
 * The source and destination directory stay open through publication and durability checks.
 * A durable marker lets a later, explicitly requested import remove only its exact interrupted temp.
 */
final class LocalModelImportFile {
    static final String PENDING="local-model-import.pending.json";
    private static final String SCHEMA="hepta.local-model-import-pending.v1";
    interface Pins {Pin named(String id);}
    private static final String MOBI_MEMBER_ID="mobi047-bundle/";
    private static final String MINI5_MEMBER_ID="mini5-bundle/";
    static final class Pin {
        final String id,directory,filename,sha256;final long bytes;
        Pin(String id,String directory,String filename,long bytes,String sha256){
            if(id==null||!id.matches("[a-zA-Z0-9._/-]{1,160}")
                    ||!("model".equals(directory)||"gui-owl-model".equals(directory)||"lfm3-vl-model".equals(directory)||"gemma4-e2b-vl-model".equals(directory)||"sico-gui-model".equals(directory)||"sico-gui-2b-model".equals(directory)||"gui-owl-2b-q8-model".equals(directory))
                    ||filename==null||!filename.matches("[a-zA-Z0-9._-]+[.]gguf")
                    ||bytes<=0||sha256==null||!sha256.matches("[0-9a-f]{64}"))
                throw new IllegalArgumentException("固定模型文件参数无效");
            this.id=id;this.directory=directory;this.filename=filename;this.bytes=bytes;this.sha256=sha256;
        }
        /** The only non-GGUF single file; no caller can supply its destination or identity. */
        private Pin(ModelProfile model){
            if(model!=ModelProfile.GEMMA4_E2B_LITERT021
                    ||!"gemma4-e2b-litert021-gpu-text".equals(model.id)
                    ||!"gemma-4-E2B-it.litertlm".equals(model.fileName)
                    ||model.bytes!=2481831936L
                    ||!"3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415".equals(model.sha256))
                throw new IllegalArgumentException("固定 LiteRT 模型身份无效");
            id=model.id+"/model";directory="model";filename=model.fileName;
            bytes=model.bytes;sha256=model.sha256;
        }
        private Pin(Mini5MoePins.FilePin member){
            int split=member.path.lastIndexOf('/');
            String parent=split<0?"":member.path.substring(0,split);
            if(!("".equals(parent)||"experts-htp-tiled".equals(parent)))
                throw new IllegalArgumentException("固定 Mini5 模型包目录无效");
            id=MINI5_MEMBER_ID+member.path;
            directory=Mini5MoePins.MODEL_DIRECTORY+(parent.isEmpty()?"":"/"+parent);
            filename=member.path.substring(split+1);bytes=member.bytes;sha256=member.sha256;
        }
        private Pin(Mobi047Pins.FilePin member){
            int split=member.path.lastIndexOf('/');
            String parent=split<0?"":member.path.substring(0,split);
            if(!("".equals(parent)||"experts-htp-tiled".equals(parent)))
                throw new IllegalArgumentException("固定模型包目录无效");
            id=MOBI_MEMBER_ID+member.path;
            directory=Mobi047Pins.MODEL_DIRECTORY+(parent.isEmpty()?"":"/"+parent);
            filename=member.path.substring(split+1);bytes=member.bytes;sha256=member.sha256;
        }
    }
    static Pin litert021Model(){return new Pin(ModelProfile.GEMMA4_E2B_LITERT021);}
    /** No URI, archive name, size or digest can supply a destination pin. */
    static Pin mobi047Member(String path){
        for(Mobi047Pins.FilePin member:Mobi047Pins.modelFiles())
            if(member.path.equals(path))return new Pin(member);
        throw new IllegalArgumentException("模型包成员不在固定清单中");
    }
    static Pin mini5Member(String path){
        for(Mini5MoePins.FilePin member:Mini5MoePins.modelFiles())
            if(member.path.equals(path))return new Pin(member);
        throw new IllegalArgumentException("Mini5 模型包成员不在固定清单中");
    }
    static Pin recoveryPin(String id){
        if(id!=null&&id.startsWith(MINI5_MEMBER_ID))return mini5Member(id.substring(MINI5_MEMBER_ID.length()));
        if(id!=null&&id.startsWith(MOBI_MEMBER_ID))return mobi047Member(id.substring(MOBI_MEMBER_ID.length()));
        LocalModelImportAsset asset=LocalModelImportAsset.named(id);
        if(asset.pin==null)throw new IllegalArgumentException("模型包记录必须绑定具体成员");
        return asset.pin;
    }
    private LocalModelImportFile(){}
    static boolean pending(File files)throws Exception{return MobiMindPrivateFiles.exists(new File(files,PENDING));}
    private static File directory(File files,Pin pin)throws Exception{
        if(!files.getAbsoluteFile().equals(files.getCanonicalFile()))throw new IOException("模型目录不可用");
        String bundleRoot=null;
        if(pin.directory.equals(Mobi047Pins.MODEL_DIRECTORY)
                ||pin.directory.equals(Mobi047Pins.MODEL_DIRECTORY+"/experts-htp-tiled"))bundleRoot=Mobi047Pins.MODEL_DIRECTORY;
        else if(pin.directory.equals(Mini5MoePins.MODEL_DIRECTORY)
                ||pin.directory.equals(Mini5MoePins.MODEL_DIRECTORY+"/experts-htp-tiled"))bundleRoot=Mini5MoePins.MODEL_DIRECTORY;
        if(bundleRoot!=null){
            // Match the framework Context root contract; only model subdirectories require 0700.
            StructStat contextRoot=Os.lstat(files.getPath());
            if(!OsConstants.S_ISDIR(contextRoot.st_mode)||contextRoot.st_uid!=android.os.Process.myUid())
                throw new IOException("应用文件根目录归属不符");
            File root=new File(files,bundleRoot);privateDirectory(root,true);
            if(!root.getCanonicalFile().getParentFile().equals(files))throw new IOException("模型包目录已变化");
            if(pin.directory.equals(bundleRoot))return root;
            File nested=new File(root,"experts-htp-tiled");privateDirectory(nested,true);
            if(!nested.getCanonicalFile().getParentFile().equals(root))throw new IOException("专家文件目录已变化");
            return nested;
        }
        File directory=new File(files,pin.directory);
        MobiMindPrivateFiles.directory(directory,false);
        if(!directory.getCanonicalFile().getParentFile().equals(files))throw new IOException("模型目录已变化");
        return directory;
    }
    private static void privateDirectory(File path,boolean create)throws Exception{
        if(!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("模型包目录不能是链接");
        if(create&&!MobiMindPrivateFiles.exists(path)){
            Os.mkdir(path.getPath(),0700);MobiMindPrivateFiles.syncDirectory(path.getParentFile());
        }
        StructStat value=Os.lstat(path.getPath());
        if(!OsConstants.S_ISDIR(value.st_mode)||value.st_uid!=android.os.Process.myUid()
                ||(value.st_mode&07777)!=0700)throw new IOException("模型包目录必须私有且归本应用所有");
    }
    private static StructStat regular(File file,long maximum)throws Exception{
        if(!file.getAbsoluteFile().equals(file.getCanonicalFile()))throw new IOException("模型文件不能是链接");
        StructStat value=Os.lstat(file.getPath());
        if(!OsConstants.S_ISREG(value.st_mode)||value.st_uid!=android.os.Process.myUid()
                ||(value.st_mode&07777)!=0600||value.st_size<0||value.st_size>maximum)
            throw new IOException("模型文件的归属、大小或权限不符");
        return value;
    }
    private static boolean inode(StructStat a,StructStat b){
        return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_uid==b.st_uid
                &&a.st_mode==b.st_mode;
    }
    private static boolean unchanged(StructStat a,StructStat b){
        return inode(a,b)&&a.st_size==b.st_size&&a.st_nlink==b.st_nlink
                &&a.st_mtime==b.st_mtime&&a.st_ctime==b.st_ctime;
    }
    static boolean ready(File files,Pin pin,ModelImportStream.Cancellation cancelled)throws Exception{
        File target=new File(directory(files,pin),pin.filename);
        if(!MobiMindPrivateFiles.exists(target))return false;
        StructStat before=regular(target,pin.bytes);
        if(before.st_nlink!=1||before.st_size!=pin.bytes)throw new IOException("同名模型文件已存在但未通过核验；原文件已保留");
        ModelImportStream.check(cancelled);
        FileDescriptor fd=Os.open(target.getPath(),OsConstants.O_RDONLY|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
        try(FileInputStream input=new FileInputStream(fd)){
            if(!unchanged(before,Os.fstat(fd)))throw new IOException("原模型文件身份已变化");
            ModelImportStream.copy(input,new OutputStream(){
                @Override public void write(int value){}
                @Override public void write(byte[] data,int offset,int count){}
            },pin.bytes,pin.sha256,cancelled,null);
            if(!unchanged(before,Os.fstat(fd)))throw new IOException("原模型文件在核验期间发生变化");
        }
        ModelImportStream.check(cancelled);
        if(!unchanged(before,regular(target,pin.bytes)))throw new IOException("原模型文件在核验期间发生变化");
        return true;
    }
    /** Never deletes a destination, including after an interrupted publication. */
    static void recover(File files,Pins pins)throws Exception{
        File pending=new File(files,PENDING);
        if(!MobiMindPrivateFiles.exists(pending))return;
        MobiMindPrivateFiles.Read held=MobiMindPrivateFiles.read(pending,4096,true);
        JSONObject value=new JSONObject(new String(held.bytes,StandardCharsets.UTF_8));
        if(value.length()!=6||!SCHEMA.equals(value.get("schema"))||!(value.get("token") instanceof String)
                ||!value.getString("token").matches("[0-9a-f]{32}")
                ||!(value.get("uid") instanceof Integer)||value.getInt("uid")!=android.os.Process.myUid()
                ||!(value.get("asset") instanceof String)||!((value.get("bytes") instanceof Integer)||(value.get("bytes") instanceof Long))
                ||!(value.get("sha256") instanceof String))throw new IOException("上次导入记录无法核验");
        Pin pin=pins.named(value.getString("asset"));
        if(value.getLong("bytes")!=pin.bytes||!pin.sha256.equals(value.getString("sha256")))
            throw new IOException("上次导入的模型版本不符");
        File dir=directory(files,pin),target=new File(dir,pin.filename);
        File temporary=new File(dir,".hepta-import-"+value.getString("token")+".partial");
        removeTemporary(temporary,target,pin,null);
        // Also durably settle a completed rename whose process died before retiring this marker.
        MobiMindPrivateFiles.syncDirectory(dir);
        held.unchangedPath();Os.remove(pending.getPath());MobiMindPrivateFiles.syncDirectory(files);
    }
    private static void removeTemporary(File temporary,File target,Pin pin,StructStat owned)throws Exception{
        if(MobiMindPrivateFiles.exists(temporary)){
            StructStat actual=regular(temporary,pin.bytes);
            if(owned!=null&&!inode(owned,actual))throw new IOException("导入临时文件身份已变化");
            if(actual.st_nlink!=1){
                if(actual.st_nlink!=2||!MobiMindPrivateFiles.exists(target)
                        ||!inode(actual,regular(target,pin.bytes)))
                    throw new IOException("导入临时文件仍有未知引用");
            }
            Os.remove(temporary.getPath());MobiMindPrivateFiles.syncDirectory(temporary.getParentFile());
        }
        if(MobiMindPrivateFiles.exists(temporary))throw new IOException("导入临时文件尚未清理");
    }
    static Stage begin(File files,Pin pin)throws Exception{
        File dir=directory(files,pin),target=new File(dir,pin.filename);
        if(MobiMindPrivateFiles.exists(target))throw new IOException("同名模型已经存在，原文件已保留");
        if(pending(files))throw new IOException("上次导入尚未清理");
        String token=UUID.randomUUID().toString().replace("-","");
        File marker=new File(files,PENDING),temp=new File(dir,".hepta-import-"+token+".partial");
        JSONObject value=new JSONObject().put("schema",SCHEMA).put("asset",pin.id).put("token",token)
                .put("uid",android.os.Process.myUid()).put("bytes",pin.bytes).put("sha256",pin.sha256);
        MobiMindPrivateFiles.writeNew(marker,value.toString().getBytes(StandardCharsets.UTF_8));
        return new Stage(files,dir,target,temp,pin,MobiMindPrivateFiles.read(marker,4096,true));
    }
    private static void requirePublicationDirectory(FileDescriptor fd,File path,StructStat before)throws Exception{
        StructStat held=Os.fstat(fd),named=Os.lstat(path.getPath());
        if(!path.getAbsoluteFile().equals(path.getCanonicalFile())||!OsConstants.S_ISDIR(held.st_mode)
                ||held.st_uid!=android.os.Process.myUid()||(held.st_mode&07777)!=0700
                ||!inode(before,held)||!inode(held,named))
            throw new IOException("模型发布目录的描述符、路径或归属已变化");
    }
    /** Only the installed APK's small libc-only bridge is loaded; there is no worker or shell. */
    private static final class AtomicPublication {
        static{System.loadLibrary("hepta_model_import");}
        private static native int renameNoReplace(int directoryFd,int sourceFd,String temporary,
                String destination,long expectedBytes);
    }
    static final class Stage {
        final File files,directory,target,temporary;final Pin pin;
        final MobiMindPrivateFiles.Read marker;final StructStat directoryIdentity;
        private StructStat owned,complete;private boolean copied,published,finished,markerRemoved,publicationAttempted;
        Stage(File files,File directory,File target,File temporary,Pin pin,MobiMindPrivateFiles.Read marker)throws Exception{
            this.files=files;this.directory=directory;this.target=target;this.temporary=temporary;this.pin=pin;this.marker=marker;
            directoryIdentity=Os.lstat(directory.getPath());
            if(!OsConstants.S_ISDIR(directoryIdentity.st_mode)||directoryIdentity.st_uid!=android.os.Process.myUid()
                    ||(directoryIdentity.st_mode&07777)!=0700)throw new IOException("模型导入的原目录身份不符");
        }
        void copy(InputStream input,ModelImportStream.Cancellation cancelled,ModelImportStream.Progress progress)throws Exception{
            if(copied||owned!=null||finished)throw new IOException("本次导入已开始");
            marker.unchangedPath();ModelImportStream.check(cancelled);
            FileDescriptor fd=Os.open(temporary.getPath(),OsConstants.O_WRONLY|OsConstants.O_CREAT
                    |OsConstants.O_EXCL|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
            try(FileOutputStream output=new FileOutputStream(fd)){
                owned=Os.fstat(fd);
                if(!inode(owned,regular(temporary,pin.bytes))||owned.st_nlink!=1||owned.st_size!=0)
                    throw new IOException("新建导入文件身份不符");
                ModelImportStream.copy(input,output,pin.bytes,pin.sha256,cancelled,progress);
                output.flush();Os.fsync(fd);ModelImportStream.check(cancelled);
                complete=Os.fstat(fd);
                if(!inode(owned,complete)||complete.st_nlink!=1||complete.st_size!=pin.bytes
                        ||!unchanged(complete,regular(temporary,pin.bytes)))throw new IOException("导入文件在写入期间发生变化");
                copied=true;
            }
        }
        void publish(ModelImportStream.Cancellation cancelled)throws Exception{
            if(!copied||finished||published)throw new IOException("导入文件尚未完整核验");
            ModelImportStream.check(cancelled);marker.unchangedPath();
            if(!unchanged(complete,regular(temporary,pin.bytes)))throw new IOException("待导入文件身份已变化");
            FileDescriptor directoryFd=Os.open(directory.getPath(),OsConstants.O_RDONLY
                    |OsConstants.O_NONBLOCK|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
            try{
                requirePublicationDirectory(directoryFd,directory,directoryIdentity);
                FileDescriptor sourceFd=Os.open(temporary.getPath(),OsConstants.O_RDONLY
                        |OsConstants.O_NONBLOCK|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
                try{
                    if(!unchanged(complete,Os.fstat(sourceFd))
                            ||!unchanged(complete,regular(temporary,pin.bytes)))
                        throw new IOException("待导入文件描述符或路径已变化");
                    try(ParcelFileDescriptor heldDirectory=ParcelFileDescriptor.dup(directoryFd);
                            ParcelFileDescriptor heldSource=ParcelFileDescriptor.dup(sourceFd)){
                        ModelImportStream.check(cancelled);marker.unchangedPath();
                        requirePublicationDirectory(directoryFd,directory,directoryIdentity);
                        publicationAttempted=true;
                        final int error;
                        try{
                            error=AtomicPublication.renameNoReplace(heldDirectory.getFd(),heldSource.getFd(),
                                    temporary.getName(),target.getName(),pin.bytes);
                        }catch(LinkageError unavailable){
                            throw new IOException("原子模型发布组件不可用；原文件已保留",unavailable);
                        }
                        if(error!=0)throw new ErrnoException("renameat2(RENAME_NOREPLACE)",error);
                        published=true;
                        requirePublished(sourceFd);
                        requirePublicationDirectory(directoryFd,directory,directoryIdentity);
                        Os.fsync(directoryFd);
                        requirePublished(sourceFd);
                        requirePublicationDirectory(directoryFd,directory,directoryIdentity);
                    }
                }finally{Os.close(sourceFd);}
            }finally{Os.close(directoryFd);}
            finishMarker();finished=true;
        }
        void abort()throws Exception{
            if(finished)return;
            // If exclusive create failed, a pre-existing path is not ours to remove.
            if(owned==null&&MobiMindPrivateFiles.exists(temporary))throw new IOException("临时文件创建归属未确认");
            // Never retire the marker after an unconfirmed native outcome consumed the source.
            if(publicationAttempted&&!published&&!MobiMindPrivateFiles.exists(temporary))
                throw new IOException("模型发布结果尚未确认；原文件和导入记录已保留");
            removeTemporary(temporary,target,pin,owned);
            if(published){
                StructStat result=regular(target,pin.bytes);
                if(!inode(complete,result)||result.st_size!=pin.bytes||result.st_nlink!=1)
                    throw new IOException("已发布模型的完整状态未确认");
                MobiMindPrivateFiles.syncDirectory(directory);
            }
            finishMarker();finished=true;
        }
        private void requirePublished(FileDescriptor sourceFd)throws Exception{
            StructStat held=Os.fstat(sourceFd),actual=regular(target,pin.bytes);
            if(!inode(complete,held)||held.st_size!=pin.bytes||held.st_nlink!=1
                    ||held.st_mtime!=complete.st_mtime||!unchanged(held,actual)
                    ||!unchanged(held,Os.fstat(sourceFd))||MobiMindPrivateFiles.exists(temporary))
                throw new IOException("模型原子发布的文件身份或单链接状态不符");
        }
        private void finishMarker()throws Exception{
            if(!markerRemoved){marker.unchangedPath();Os.remove(marker.path.getPath());markerRemoved=true;}
            MobiMindPrivateFiles.syncDirectory(files);
            if(MobiMindPrivateFiles.exists(marker.path))throw new IOException("导入记录尚未完成");
        }
    }
}

