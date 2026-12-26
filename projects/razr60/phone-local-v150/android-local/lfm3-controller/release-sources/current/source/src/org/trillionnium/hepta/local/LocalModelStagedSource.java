package org.trillionnium.hepta.local;

import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.os.Build;
import android.os.Environment;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import android.util.Log;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** App-owned staging: eleven retained single sources plus one closed 29-member Mini5 bundle. */
final class LocalModelStagedSource {
    private static final List<LocalModelImportAsset> ASSETS=Collections.unmodifiableList(Arrays.asList(
            LocalModelImportAsset.named(ModelProfile.LFM3.id+"/model"),
            LocalModelImportAsset.named(ModelProfile.LFM25_8B_A1B.id+"/model"),
            LocalModelImportAsset.named(ModelProfile.SICO_GUI_2B.id+"/model"),
            LocalModelImportAsset.named(ModelProfile.SICO_GUI_2B.id+"/projector"),
            LocalModelImportAsset.named(ModelProfile.GUI_OWL_2B_Q8.id+"/model"),
            LocalModelImportAsset.named(ModelProfile.GUI_OWL_2B_Q8.id+"/projector"),
            LocalModelImportAsset.named(ModelProfile.LFM3_VL_2B.id+"/model"),
            LocalModelImportAsset.named(ModelProfile.LFM3_VL_2B.id+"/projector"),
            LocalModelImportAsset.named(ModelProfile.SICO_GUI_4B.id+"/model"),
            LocalModelImportAsset.named(ModelProfile.SICO_GUI_4B.id+"/projector"),
            LocalModelImportAsset.named(ModelProfile.GEMMA4_E2B_LITERT021.id+"/model"),
            LocalModelImportAsset.named(LocalModelImportAsset.MINI5_STAGED_BUNDLE)));
    private LocalModelStagedSource(){}
    static List<LocalModelImportAsset> assets(){return ASSETS;}
    static LocalModelImportAsset named(String id){
        for(LocalModelImportAsset asset:ASSETS)if(asset.id.equals(id))return asset;
        throw new IllegalArgumentException("请选择已传入的固定模型文件或 MiniCPM5 15B-A2.5B 完整模型包");
    }
    private static boolean singleSource(LocalModelImportAsset asset){
        if(asset==null||asset.bundle||asset.pin==null)return false;
        for(LocalModelImportAsset visible:ASSETS)if(visible==asset)return true;
        return Mini5StagedImportBundle.containsMember(asset);
    }
    /** Normal App lifecycle/button preparation; never repairs or adopts a foreign directory. */
    static void prepare(LocalProbeApplication app)throws IOException{
        File external=app.getExternalFilesDir(null);
        if(external==null)throw new IOException("模型传入目录尚不可用，请稍后重新打开“导入已传入模型”");
        String rootPath=external.getAbsolutePath(),phase="root_metadata";
        ParcelFileDescriptor root=null,imports=null;
        try{
            StructStat rootIdentity=ownedDirectory(Os.lstat(rootPath),"模型传入根目录");
            phase="root_open";root=holdDirectory(rootPath,rootIdentity);
            String importsPath=child(root,"imports");
            StructStat importsIdentity;
            phase="imports_metadata";
            try{importsIdentity=Os.lstat(importsPath);}
            catch(ErrnoException missing){
                if(missing.errno!=OsConstants.ENOENT)throw missing;
                requireDirectory(rootIdentity,Os.fstat(root.getFileDescriptor()));
                requireDirectory(rootIdentity,Os.lstat(rootPath));
                phase="imports_create";
                // Android storage may project different mode bits. The App owns creation;
                // never chmod/chown an existing directory or infer access from shell stat.
                Os.mkdir(importsPath,0700);
                phase="imports_verify";importsIdentity=Os.lstat(importsPath);
            }
            importsIdentity=ownedDirectory(importsIdentity,"imports");
            phase="imports_open";imports=holdDirectory(importsPath,importsIdentity);
            phase="directories_current";
            requireDirectory(rootIdentity,Os.fstat(root.getFileDescriptor()));
            requireDirectory(rootIdentity,Os.lstat(rootPath));
            requireDirectory(importsIdentity,Os.fstat(imports.getFileDescriptor()));
            requireDirectory(importsIdentity,Os.lstat(child(root,"imports")));
            phase="directories_close";
            ParcelFileDescriptor closing=imports;imports=null;closing.close();
            closing=root;root=null;closing.close();
        }catch(Exception failure){
            close(imports,failure);close(root,failure);
            throw diagnostic("无法准备模型传入目录",phase,failure);
        }
    }
    static InputStream open(LocalProbeApplication app,LocalModelImportAsset selected)throws Exception{
        if(!singleSource(selected))
            throw new IOException("已传入模型身份不符");
        File external=app.getExternalFilesDir(null);
        if(external==null)throw new IOException("模型传入目录尚不可用，请稍后重试");
        String rootPath=external.getAbsolutePath(),phase="root_metadata";
        ParcelFileDescriptor root=null,imports=null,ownedFile=null;FileDescriptor file=null;
        try{
            StructStat rootIdentity=ownedDirectory(Os.lstat(rootPath),"模型传入根目录");
            phase="root_open";root=holdDirectory(rootPath,rootIdentity);
            String importsPath=child(root,"imports");
            phase="imports_metadata";
            StructStat importsIdentity=ownedDirectory(Os.lstat(importsPath),"imports");
            phase="imports_open";imports=holdDirectory(importsPath,importsIdentity);
            String sourcePath=child(imports,selected.pin.filename);
            // O_NONBLOCK prevents a replacement FIFO from blocking before fstat rejects it.
            phase="source_open";
            file=Os.open(sourcePath,OsConstants.O_RDONLY|OsConstants.O_CLOEXEC
                    |OsConstants.O_NOFOLLOW|OsConstants.O_NONBLOCK,0);
            phase="source_metadata";
            StructStat fileIdentity=regular(Os.fstat(file),selected.pin.bytes);
            requireFile(fileIdentity,regular(Os.lstat(sourcePath),selected.pin.bytes));
            phase="source_duplicate";
            ownedFile=ParcelFileDescriptor.dup(file);
            phase="source_close";
            FileDescriptor closing=file;file=null;Os.close(closing);
            CheckedInput result=new CheckedInput(ownedFile,root,imports,rootPath,rootIdentity,importsIdentity,
                    selected.pin.filename,fileIdentity,selected.pin.bytes);
            ownedFile=null;root=null;imports=null;
            phase="source_current";
            try{result.requireCurrent();return result;}
            catch(Exception changed){try{result.close();}catch(Exception close){changed.addSuppressed(close);}throw changed;}
        }catch(Exception failure){
            if(file!=null)try{Os.close(file);}catch(Exception close){failure.addSuppressed(close);}
            close(ownedFile,failure);close(imports,failure);close(root,failure);
            throw diagnostic("无法导入已传入的 "+selected.pin.filename,phase,failure);
        }
    }
    /** Held ordinary-App external directory for the fixed receiver; no caller supplies a path. */
    static ReceiveDirectory receiveDirectory(LocalProbeApplication app)throws Exception{
        prepare(app);
        File external=app.getExternalFilesDir(null);
        if(external==null)throw new IOException("模型传入目录尚不可用");
        String path=external.getAbsolutePath(),phase="root_metadata";
        ParcelFileDescriptor root=null,imports=null;StructStat rootIdentity=null,importsIdentity=null;
        try{
            rootIdentity=Os.lstat(path);ownedDirectory(rootIdentity,"模型传入根目录");
            phase="root_open";
            root=holdDirectory(path,rootIdentity);
            phase="imports_metadata";
            importsIdentity=Os.lstat(child(root,"imports"));ownedDirectory(importsIdentity,"imports");
            phase="imports_access";
            requireReceiveAccess(app,path,importsIdentity);
            phase="imports_open";
            imports=holdDirectory(child(root,"imports"),importsIdentity);
            ReceiveDirectory value=new ReceiveDirectory(app,path,root,imports,rootIdentity,importsIdentity);
            phase="directories_current";
            value.requireCurrent();root=null;imports=null;return value;
        }catch(Exception failure){close(imports,failure);close(root,failure);
            throw receiveDiagnostic(phase,rootIdentity,importsIdentity,failure);}
    }
    /** Android app-specific external directories can have platform-managed group/ACL
     * permissions. Only the trusted Context's scoped emulated root may use that view.
     * No mode is changed and no caller supplies a directory or an access decision. */
    private static void requireReceiveAccess(LocalProbeApplication app,String path,StructStat imports)throws Exception{
        File current=app.getExternalFilesDir(null);
        if(current==null||!path.equals(current.getAbsolutePath()))
            throw new IOException("receiver Context directory changed");
        if((imports.st_mode&0777)==0700)return;
        if(Build.VERSION.SDK_INT<30||app.getApplicationInfo().targetSdkVersion<30
                ||!Environment.isExternalStorageEmulated(current)||Environment.isExternalStorageLegacy(current))
            throw new IOException("receiver requires private or scoped App external storage");
    }
    private static void requireReceiveIdentity(StructStat expected,StructStat current)throws IOException{
        requireDirectory(expected,current);
        if(expected.st_gid!=current.st_gid||expected.st_mode!=current.st_mode)
            throw new IOException("receiver directory access metadata changed");
    }
    /** Fixed phase and numeric metadata only; no path, model text or session token. */
    private static IOException receiveDiagnostic(String phase,StructStat root,StructStat imports,Exception failure){
        if(failure instanceof ReceiveDirectoryFailure)return (ReceiveDirectoryFailure)failure;
        String errno="";Throwable cause=failure;
        for(int i=0;i<8&&cause!=null;i++,cause=cause.getCause())if(cause instanceof ErrnoException){
            errno=";errno="+((ErrnoException)cause).errno;break;
        }
        String facts="phase="+phase+";root="+receiveStat(root)+";imports="+receiveStat(imports)+errno;
        try{Log.w("HeptaStagedImport","receiver directory refused ["+facts+"]");}
        catch(Throwable unavailable){/* Diagnostic output never changes the directory refusal. */}
        return new ReceiveDirectoryFailure("模型接收目录校验失败 ["+facts+"]",failure);
    }
    private static final class ReceiveDirectoryFailure extends IOException {
        ReceiveDirectoryFailure(String message,Exception cause){super(message,cause);}
    }
    private static String receiveStat(StructStat value){
        return value==null?"unobserved":"uid:"+value.st_uid+",gid:"+value.st_gid
                +",mode:0"+Integer.toOctalString(value.st_mode)+",dev:"+value.st_dev+",ino:"+value.st_ino;
    }
    static final class ReceiveDirectory implements AutoCloseable {
        final LocalProbeApplication app;
        final String rootPath;final ParcelFileDescriptor root,imports;
        final StructStat rootIdentity,importsIdentity;
        private boolean closed;
        private IOException closeFailure;
        ReceiveDirectory(LocalProbeApplication app,String path,ParcelFileDescriptor root,ParcelFileDescriptor imports,StructStat r,StructStat i){
            this.app=app;rootPath=path;this.root=root;this.imports=imports;rootIdentity=r;importsIdentity=i;
        }
        String child(String leaf)throws IOException{return LocalModelStagedSource.child(imports,leaf);}
        void requireCurrent()throws Exception{
            if(closed)throw new IOException("模型接收目录已关闭");
            String phase="root_fd";StructStat r=null,i=null;
            try{
                r=Os.fstat(root.getFileDescriptor());requireReceiveIdentity(rootIdentity,r);
                phase="root_path";r=Os.lstat(rootPath);requireReceiveIdentity(rootIdentity,r);
                phase="imports_fd";i=Os.fstat(imports.getFileDescriptor());requireReceiveIdentity(importsIdentity,i);
                phase="imports_path";i=Os.lstat(LocalModelStagedSource.child(root,"imports"));requireReceiveIdentity(importsIdentity,i);
                phase="imports_access";requireReceiveAccess(app,rootPath,i);
            }catch(Exception failure){throw receiveDiagnostic(phase,r,i,failure);}
        }
        void sync()throws Exception{requireCurrent();Os.fsync(imports.getFileDescriptor());requireCurrent();}
        @Override public void close()throws IOException{
            if(closed){if(closeFailure!=null)throw closeFailure;return;}Exception failure=null;
            try{requireCurrent();}catch(Exception e){failure=e;}closed=true;
            try{imports.close();}catch(Exception e){if(failure==null)failure=e;else failure.addSuppressed(e);}
            try{root.close();}catch(Exception e){if(failure==null)failure=e;else failure.addSuppressed(e);}
            if(failure!=null){closeFailure=new IOException("模型接收目录关闭未确认",failure);throw closeFailure;}
        }
    }
    private static IOException diagnostic(String message,String phase,Exception failure){
        Throwable cause=failure;ErrnoException error=null;
        for(int i=0;i<8&&cause!=null;i++,cause=cause.getCause())
            if(cause instanceof ErrnoException){error=(ErrnoException)cause;break;}
        String code=error==null?"":", errno="+error.errno;
        if(error!=null&&error.errno==OsConstants.EACCES)code+=" EACCES";
        else if(error!=null&&error.errno==OsConstants.ENOENT)code+=" ENOENT";
        Log.w("HeptaStagedImport",message+" ["+phase+code+"]",failure);
        String hint;
        if(failure instanceof ForeignDirectory)hint="目录不是由 Hepta 创建的。请保留模型原件，移走传入文件并删除空的 imports 目录，再重新打开 Hepta。";
        else if(error!=null&&error.errno==OsConstants.EACCES)hint="Hepta 无法读取传入目录或文件。请先由 Hepta 准备 imports 目录，再传入完整模型文件。";
        else if(error!=null&&error.errno==OsConstants.ENOENT&&phase.startsWith("source_"))hint="尚未找到所选模型文件。请将完整文件传入 Hepta 已准备的 imports 目录后重试。";
        else hint="请重新打开“导入已传入模型”准备目录，并确认其中是传输完成的普通模型文件，未替换目录或使用链接。";
        return new IOException(message+"："+hint,failure);
    }
    private static String child(ParcelFileDescriptor parent,String leaf)throws IOException{
        if(parent==null||parent.getFd()<0||leaf==null||!leaf.matches("[A-Za-z0-9._-]+")
                ||".".equals(leaf)||"..".equals(leaf))throw new IOException("模型来源名称无效");
        return "/proc/self/fd/"+parent.getFd()+"/"+leaf;
    }
    private static StructStat directory(StructStat value)throws IOException{
        if(value==null||!OsConstants.S_ISDIR(value.st_mode))throw new IOException("模型来源目录无效");
        return value;
    }
    private static StructStat ownedDirectory(StructStat value,String label)throws IOException{
        directory(value);
        if(value.st_uid!=Process.myUid())throw new ForeignDirectory(label,value.st_uid);
        return value;
    }
    private static final class ForeignDirectory extends IOException {
        ForeignDirectory(String label,int uid){super(label+" owner_uid="+uid+", app_uid="+Process.myUid());}
    }
    private static StructStat regular(StructStat value,long size)throws IOException{
        if(value==null||!OsConstants.S_ISREG(value.st_mode)||value.st_nlink!=1||value.st_size!=size)
            throw new IOException("模型来源不是完整的独立普通文件");
        return value;
    }
    private static void requireDirectory(StructStat expected,StructStat current)throws IOException{
        directory(current);
        if(expected.st_dev!=current.st_dev||expected.st_ino!=current.st_ino||expected.st_uid!=current.st_uid)
            throw new IOException("模型来源目录身份已变化");
    }
    private static void requireFile(StructStat expected,StructStat current)throws IOException{
        if(expected.st_dev!=current.st_dev||expected.st_ino!=current.st_ino
                ||expected.st_mode!=current.st_mode||expected.st_uid!=current.st_uid
                ||expected.st_gid!=current.st_gid||expected.st_nlink!=current.st_nlink
                ||expected.st_size!=current.st_size||expected.st_mtime!=current.st_mtime
                ||expected.st_ctime!=current.st_ctime)throw new IOException("模型来源文件已变化");
    }
    // Public Android OsConstants omits O_DIRECTORY. Bionic uses the ARM64
    // flag layout on this device and the generic layout for the HOST fixture.
    // Anchor the two reviewed layouts to the public, runtime O_NOFOLLOW value.
    private static int directoryOpenFlag()throws IOException{
        if(OsConstants.O_NOFOLLOW==0100000)return 040000;
        if(OsConstants.O_NOFOLLOW==00400000)return 00200000;
        throw new IOException("模型来源目录打开标志不受支持");
    }
    private static ParcelFileDescriptor holdDirectory(String path,StructStat expected)throws Exception{
        FileDescriptor original=Os.open(path,OsConstants.O_RDONLY|directoryOpenFlag()
                |OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0);
        ParcelFileDescriptor held=null;
        try{
            requireDirectory(expected,Os.fstat(original));
            requireDirectory(expected,Os.lstat(path));
            held=ParcelFileDescriptor.dup(original);
            FileDescriptor closing=original;original=null;Os.close(closing);
            return held;
        }catch(Exception failure){
            if(original!=null)try{Os.close(original);}catch(Exception close){failure.addSuppressed(close);}
            close(held,failure);throw failure;
        }
    }
    private static void close(ParcelFileDescriptor descriptor,Exception failure){
        if(descriptor!=null)try{descriptor.close();}catch(Exception close){failure.addSuppressed(close);}
    }
    private static final class CheckedInput extends ParcelFileDescriptor.AutoCloseInputStream {
        final ParcelFileDescriptor root,imports;
        final String rootPath,filename;
        final StructStat rootIdentity,importsIdentity,fileIdentity;
        final long bytes;
        private boolean closed;
        CheckedInput(ParcelFileDescriptor fd,ParcelFileDescriptor root,ParcelFileDescriptor imports,String rootPath,
                StructStat rootIdentity,StructStat importsIdentity,String filename,StructStat fileIdentity,long bytes){
            super(fd);this.root=root;this.imports=imports;this.rootPath=rootPath;this.rootIdentity=rootIdentity;
            this.importsIdentity=importsIdentity;this.filename=filename;this.fileIdentity=fileIdentity;this.bytes=bytes;
        }
        void requireCurrent()throws Exception{
            requireDirectory(rootIdentity,Os.fstat(root.getFileDescriptor()));
            requireDirectory(rootIdentity,Os.lstat(rootPath));
            requireDirectory(importsIdentity,Os.fstat(imports.getFileDescriptor()));
            requireDirectory(importsIdentity,Os.lstat(child(root,"imports")));
            requireFile(fileIdentity,regular(Os.fstat(getFD()),bytes));
            requireFile(fileIdentity,regular(Os.lstat(child(imports,filename)),bytes));
        }
        @Override public void close()throws IOException{
            if(closed)return;closed=true;Exception failure=null;
            try{requireCurrent();}catch(Exception changed){failure=changed;}
            try{super.close();}catch(Exception close){if(failure==null)failure=close;else failure.addSuppressed(close);}
            try{imports.close();}catch(Exception close){if(failure==null)failure=close;else failure.addSuppressed(close);}
            try{root.close();}catch(Exception close){if(failure==null)failure=close;else failure.addSuppressed(close);}
            if(failure!=null)throw new IOException("模型来源在读取结束前发生变化或未正常关闭",failure);
        }
    }
}
