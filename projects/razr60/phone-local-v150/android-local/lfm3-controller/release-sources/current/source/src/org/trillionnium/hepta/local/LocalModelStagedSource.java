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
            // Cache only this successful ordinary preparation, after both held FDs closed.
            cleanupPrepared=new CleanupPrepared(app,Process.myUid(),rootPath,rootIdentity,importsIdentity);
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
    /** Metadata-only refusal before reserving the model slot. No FD, mkdir or write. */
    static void requireMini5CleanupPresent(LocalProbeApplication app)throws Exception{
        if(app==null)throw new IOException("Mini5 清理应用上下文不可用");
        File files=cleanupContextFiles(app);
        cleanupNamedDirectory(files,false);
        File model=new File(files,Mini5MoePins.MODEL_DIRECTORY);
        File experts=new File(model,"experts-htp-tiled");
        cleanupNamedDirectory(model,true);cleanupNamedDirectory(experts,true);
        for(Mini5StagedImportBundle.Member member:Mini5StagedImportBundle.members()){
            Mini5StagedImportBundle.requireMemberPins(member.asset);
            LocalModelImportFile.Pin pin=LocalModelImportFile.mini5Member(member.relative);
            File value=new File(new File(files,pin.directory),pin.filename);
            if(!value.getAbsoluteFile().equals(value.getCanonicalFile()))
                throw new IOException("Mini5 私有模型路径不是原目录中的普通文件");
            cleanupRegular(Os.lstat(value.getPath()),pin.bytes,true);
        }
        if(LocalModelImportFile.pending(files))throw new IOException("请先完成已有模型导入，再清理传入副本");
        File external=cleanupExternalRoot(app);
        StructStat imports=ownedDirectory(Os.lstat(new File(external,"imports").getAbsolutePath()),"imports");
        requireCleanupReceiveAccess(app,external,imports);
    }
    /** Trusted ordinary-prepare observation; cleanup never reconstructs an external storage path. */
    private static volatile CleanupPrepared cleanupPrepared;
    private static final class CleanupPrepared {
        final LocalProbeApplication app;final int uid;final String rootPath;
        final StructStat root,imports;
        CleanupPrepared(LocalProbeApplication app,int uid,String path,StructStat root,StructStat imports){
            this.app=app;this.uid=uid;rootPath=path;this.root=root;this.imports=imports;
        }
    }
    private static volatile CleanupFilesPrepared cleanupFilesPrepared;
    private static final class CleanupFilesPrepared {
        final LocalProbeApplication app;final int uid;final File files;final StructStat identity;
        CleanupFilesPrepared(LocalProbeApplication app,File files,StructStat identity){
            this.app=app;uid=Process.myUid();this.files=files;this.identity=identity;
        }
    }
    /** Called only with the existing Import constructor's Context result; no cleanup path parameter. */
    static void rememberCleanupFiles(LocalProbeApplication app,File files)throws Exception{
        if(app==null||files==null)throw new IOException("Mini5 原应用文件目录未知");
        android.content.pm.ApplicationInfo info=app.getApplicationInfo();
        if(info==null||info.uid!=Process.myUid()||info.dataDir==null
                ||!app.getPackageName().equals(info.packageName)
                ||!files.equals(new File(info.dataDir,"files").getCanonicalFile()))
            throw new IOException("Mini5 记录只接受当前应用原 files 目录");
        cleanupNamedDirectory(files,false);
        StructStat identity=ownedDirectory(Os.lstat(files.getAbsolutePath()),"应用文件目录");
        StructStat contextNamed=ownedDirectory(Os.lstat(new File(info.dataDir,"files").getAbsolutePath()),"应用原 files 目录");
        requireReceiveIdentity(identity,contextNamed);
        cleanupFilesPrepared=new CleanupFilesPrepared(app,files,identity);
    }
    static File cleanupContextFiles(LocalProbeApplication app)throws Exception{
        CleanupFilesPrepared value=cleanupFilesPrepared;
        if(value==null||value.app!=app||value.uid!=Process.myUid())
            throw new IOException("请先正常打开模型导入界面，再清理传入副本");
        StructStat current=ownedDirectory(Os.lstat(value.files.getAbsolutePath()),"应用文件目录");
        requireReceiveIdentity(value.identity,current);return value.files;
    }
    private static CleanupPrepared cleanupPrepared(LocalProbeApplication app)throws IOException{
        CleanupPrepared value=cleanupPrepared;
        if(value==null||value.app!=app||value.uid!=Process.myUid())
            throw new IOException("请先正常打开模型导入界面准备传入目录，再清理副本");
        return value;
    }
    private static File cleanupExternalRoot(LocalProbeApplication app)throws Exception{
        CleanupPrepared value=cleanupPrepared(app);
        StructStat current=ownedDirectory(Os.lstat(value.rootPath),"模型传入根目录");
        requireReceiveIdentity(value.root,current);
        return new File(value.rootPath);
    }
    private static void requireCleanupReceiveAccess(LocalProbeApplication app,File root,StructStat imports)throws Exception{
        CleanupPrepared prepared=cleanupPrepared(app);
        if(!root.getAbsolutePath().equals(prepared.rootPath))
            throw new CleanupIdentityUnknown("Mini5 清理原应用外部目录已变化");
        requireReceiveIdentity(prepared.root,ownedDirectory(Os.lstat(prepared.rootPath),"模型传入根目录"));
        requireReceiveIdentity(prepared.imports,imports);
        if((imports.st_mode&0777)==0700)return;
        if(Build.VERSION.SDK_INT<30||app.getApplicationInfo().targetSdkVersion<30
                ||!Environment.isExternalStorageEmulated(root)||Environment.isExternalStorageLegacy(root))
            throw new CleanupIdentityUnknown("Mini5 清理要求私有或受限应用外部存储");
    }
    private static void cleanupNamedDirectory(File value,boolean privateMode)throws Exception{
        if(!value.getAbsoluteFile().equals(value.getCanonicalFile()))
            throw new IOException("Mini5 清理目录不能是链接");
        StructStat info=ownedDirectory(Os.lstat(value.getPath()),"Mini5 清理目录");
        if(privateMode&&(info.st_mode&07777)!=0700)throw new IOException("Mini5 私有模型目录权限不符");
    }
    /** Fixed Mini5 cleanup only. No caller supplies a path, member list or model pin. */
    interface CleanupProgress {void changed(String phase,int verified,int deleted,int absent);}
    static final class CleanupResult {
        int privateVerified,externalVerified,deleted,absent,deleteAttempts;
        long deletedBytes;
        boolean completed,privateCurrent,resourcesClosed,outcomesKnown=true,receiptDurable;
        String error,receipt;
        boolean storageKnown(){return resourcesClosed&&outcomesKnown&&receiptDurable
                &&(privateCurrent||(privateVerified<29&&deleted==0&&externalVerified==0&&absent==0));}
    }
    static CleanupResult cleanupMini5(LocalProbeApplication app,ModelImportStream.Cancellation cancel,
            LocalModelImportBundle.Check check,CleanupProgress progress){
        CleanupResult result=new CleanupResult();
        CleanupPrivateBundle privateBundle=null;CleanupExternalDirectory external=null;
        CleanupFile source=null;CleanupJournal journal=null;
        String phase="private_bundle";boolean unlinkAttempted=false;
        try{
            if(app==null||cancel==null||check==null||progress==null)
                throw new IOException("Mini5 清理参数不完整");
            check.require();ModelImportStream.check(cancel);
            File files=cleanupContextFiles(app);
            if(LocalModelImportFile.pending(files))throw new IOException("已有模型导入记录未完成；传入文件保持原样");
            privateBundle=CleanupPrivateBundle.open(app);
            phase="receipt";journal=new CleanupJournal(privateBundle.root);result.receipt=journal.filename;
            journal.record("begin_private_verification",-1,null,result);
            phase="private_bundle";
            for(Mini5StagedImportBundle.Member member:Mini5StagedImportBundle.members()){
                check.require();ModelImportStream.check(cancel);
                Mini5StagedImportBundle.requireMemberPins(member.asset);
                privateBundle.addAndHash(member,cancel);
                result.privateVerified++;
                progress.changed("private",result.privateVerified,0,0);
            }
            if(result.privateVerified!=29||privateBundle.files.size()!=29)
                throw new IOException("Mini5 私有模型文件集尚未完整核验");
            privateBundle.verified=true;privateBundle.requireCurrent();
            check.require();ModelImportStream.check(cancel);
            phase="receipt";journal.record("private29_verified",-1,null,result);
            phase="external_directory";external=cleanupDirectory(app);
            for(int index=0;index<Mini5StagedImportBundle.members().size();index++){
                Mini5StagedImportBundle.Member member=Mini5StagedImportBundle.members().get(index);
                phase="before_source";check.require();ModelImportStream.check(cancel);
                privateBundle.requireCurrent();external.requireCurrent();
                if(LocalModelImportFile.pending(files))throw new IOException("模型导入记录已变化；尚未清理的传入文件保持原样");
                String name=member.asset.pin.filename;
                if(cleanupAbsent(external.child(name))){
                    privateBundle.requireCurrent();external.requireCurrent();
                    result.absent++;journal.record("already_absent",index,member,result);
                    progress.changed("external",result.externalVerified,result.deleted,result.absent);continue;
                }
                phase="source_open";
                source=CleanupFile.open(external.imports,name,member.asset.pin.bytes,member.asset.pin.sha256,false);
                phase="source_hash";source.hash(cancel);result.externalVerified++;
                phase="before_unlink";check.require();ModelImportStream.check(cancel);
                privateBundle.requireCurrent();external.requireCurrent();source.requireCurrent();
                journal.record("before_unlink",index,member,result,source);
                // The settings/import reservation excludes other App receiver/import operations.
                // Recheck the held file and basename immediately before this one fixed unlink.
                ModelImportStream.check(cancel);privateBundle.requireCurrent();
                external.requireCurrent();source.requireCurrent();
                phase="unlink";unlinkAttempted=true;result.deleteAttempts++;
                Os.remove(external.child(name));source.unlinked=true;
                phase="unlink_confirmation";source.requireDeleted();
                external.sync();source.requireDeleted();privateBundle.requireCurrent();
                result.deleted++;result.deletedBytes=Math.addExact(result.deletedBytes,member.asset.pin.bytes);
                unlinkAttempted=false;
                phase="receipt";journal.record("deleted",index,member,result,source);
                phase="source_close";source.close();source=null;
                progress.changed("external",result.externalVerified,result.deleted,result.absent);
            }
            phase="final";check.require();ModelImportStream.check(cancel);
            privateBundle.requireCurrent();external.requireCurrent();
            for(Mini5StagedImportBundle.Member member:Mini5StagedImportBundle.members())
                if(!cleanupAbsent(external.child(member.asset.pin.filename)))
                    throw new CleanupIdentityUnknown("Mini5 清理结束时固定传入文件仍存在；现存文件已保留");
            external.requireCurrent();privateBundle.requireCurrent();
            if(result.deleted+result.absent!=29)throw new IOException("Mini5 传入文件清理尚未完成");
            result.completed=true;
        }catch(Exception failure){
            result.error=phase+"："+HeptaAccessibilityService.message(failure);
            if(unlinkAttempted||failure instanceof CleanupIdentityUnknown)result.outcomesKnown=false;
        }finally{
            Exception closing=null;
            if(source!=null)try{source.close();}catch(Exception failure){closing=failure;}
            if(external!=null)try{external.close();}catch(Exception failure){closing=cleanupSuppressed(closing,failure);}
            if(privateBundle!=null){
                try{privateBundle.requireCurrent();result.privateCurrent=privateBundle.verified;}
                catch(Exception failure){closing=cleanupSuppressed(closing,failure);}
                try{privateBundle.close();}catch(Exception failure){closing=cleanupSuppressed(closing,failure);}
            }
            result.resourcesClosed=closing==null;
            if(closing!=null){
                result.completed=false;result.outcomesKnown=false;
                result.error=cleanupMessage(result.error,"文件或目录关闭未确认："+HeptaAccessibilityService.message(closing));
            }
            if(journal!=null){
                try{
                    journal.record(result.completed?"completed":"stopped",-1,null,result);
                    journal.close();result.receiptDurable=true;
                }catch(Exception failure){
                    result.completed=false;result.outcomesKnown=false;
                    result.error=cleanupMessage(result.error,"清理记录关闭未确认："+HeptaAccessibilityService.message(failure));
                    try{journal.close();}catch(Exception ignored){/* The unknown receipt is retained. */}
                }
            }
        }
        return result;
    }
    private static Exception cleanupSuppressed(Exception first,Exception next){
        if(first==null)return next;if(first!=next)first.addSuppressed(next);return first;
    }
    private static String cleanupMessage(String first,String next){return first==null?next:first+"；"+next;}
    private static final class CleanupIdentityUnknown extends IOException {
        CleanupIdentityUnknown(String message){super(message);}
        CleanupIdentityUnknown(String message,Exception cause){super(message,cause);}
    }
    /** Existing external directories only: no prepare(), mkdir(), mode or ownership repair. */
    private static CleanupExternalDirectory cleanupDirectory(LocalProbeApplication app)throws Exception{
        File external=cleanupExternalRoot(app);
        String path=external.getAbsolutePath();ParcelFileDescriptor root=null,imports=null;
        try{
            StructStat rootIdentity=ownedDirectory(Os.lstat(path),"模型传入根目录");
            root=holdDirectory(path,rootIdentity);
            StructStat importsIdentity=ownedDirectory(Os.lstat(child(root,"imports")),"imports");
            requireCleanupReceiveAccess(app,external,importsIdentity);
            imports=holdDirectory(child(root,"imports"),importsIdentity);
            CleanupExternalDirectory value=new CleanupExternalDirectory(app,path,root,imports,rootIdentity,importsIdentity);
            value.requireCurrent();root=null;imports=null;return value;
        }catch(Exception failure){
            close(imports,failure);close(root,failure);
            throw new CleanupIdentityUnknown("Mini5 传入目录归属或身份未确认；原文件保持原样",failure);
        }
    }
    /** Cleanup-only view: no Context getter that ensures or recreates a directory. */
    private static final class CleanupExternalDirectory implements AutoCloseable {
        final LocalProbeApplication app;final String rootPath;
        final ParcelFileDescriptor root,imports;final StructStat rootIdentity,importsIdentity;
        private boolean closed;private IOException closeFailure;
        CleanupExternalDirectory(LocalProbeApplication app,String path,ParcelFileDescriptor root,
                ParcelFileDescriptor imports,StructStat rootIdentity,StructStat importsIdentity){
            this.app=app;this.rootPath=path;this.root=root;this.imports=imports;
            this.rootIdentity=rootIdentity;this.importsIdentity=importsIdentity;
        }
        String child(String leaf)throws IOException{return LocalModelStagedSource.child(imports,leaf);}
        void requireCurrent()throws Exception{
            if(closed)throw new CleanupIdentityUnknown("Mini5 清理目录已关闭");
            if(!rootPath.equals(cleanupExternalRoot(app).getAbsolutePath()))
                throw new CleanupIdentityUnknown("Mini5 清理应用外部目录已变化");
            requireReceiveIdentity(rootIdentity,Os.fstat(root.getFileDescriptor()));
            requireReceiveIdentity(rootIdentity,Os.lstat(rootPath));
            requireReceiveIdentity(importsIdentity,Os.fstat(imports.getFileDescriptor()));
            requireReceiveIdentity(importsIdentity,Os.lstat(LocalModelStagedSource.child(root,"imports")));
            requireCleanupReceiveAccess(app,new File(rootPath),importsIdentity);
        }
        void sync()throws Exception{requireCurrent();Os.fsync(imports.getFileDescriptor());requireCurrent();}
        @Override public void close()throws IOException{
            if(closed){if(closeFailure!=null)throw closeFailure;return;}
            Exception failure=null;try{requireCurrent();}catch(Exception e){failure=e;}
            closed=true;
            try{imports.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            try{root.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            if(failure!=null){closeFailure=new IOException("Mini5 清理目录关闭未确认",failure);throw closeFailure;}
        }
    }
    private static boolean cleanupAbsent(String path)throws Exception{
        try{Os.lstat(path);return false;}
        catch(ErrnoException failure){if(failure.errno==OsConstants.ENOENT)return true;throw failure;}
    }
    private static StructStat cleanupRegular(StructStat value,long size,boolean privateModel)throws IOException{
        regular(value,size);
        if(value.st_uid!=Process.myUid()||(privateModel&&(value.st_mode&07777)!=0600))
            throw new CleanupIdentityUnknown("Mini5 文件归属或私有权限未确认");
        return value;
    }
    private static void requireCleanupFile(StructStat expected,StructStat current)throws IOException{
        requireFile(expected,current);
        if(expected.st_mtim==null||current.st_mtim==null||expected.st_ctim==null||current.st_ctim==null
                ||expected.st_mtim.tv_sec!=current.st_mtim.tv_sec||expected.st_mtim.tv_nsec!=current.st_mtim.tv_nsec
                ||expected.st_ctim.tv_sec!=current.st_ctim.tv_sec||expected.st_ctim.tv_nsec!=current.st_ctim.tv_nsec)
            throw new CleanupIdentityUnknown("Mini5 核验文件的完整时间身份已变化");
    }
    private static final class CleanupDirectory implements AutoCloseable {
        final ParcelFileDescriptor held,parent;final String rootPath,leaf;
        final StructStat identity;final boolean privateMode;
        private boolean closed;private IOException closeFailure;
        private CleanupDirectory(ParcelFileDescriptor held,ParcelFileDescriptor parent,String rootPath,
                String leaf,StructStat identity,boolean privateMode){
            this.held=held;this.parent=parent;this.rootPath=rootPath;this.leaf=leaf;
            this.identity=identity;this.privateMode=privateMode;
        }
        static CleanupDirectory root(File path)throws Exception{
            if(path==null||!path.getAbsoluteFile().equals(path.getCanonicalFile()))
                throw new CleanupIdentityUnknown("Mini5 应用目录不是固定原目录");
            String name=path.getAbsolutePath();
            StructStat before=ownedDirectory(Os.lstat(name),"应用文件目录");
            ParcelFileDescriptor fd=holdDirectory(name,before);
            CleanupDirectory value=new CleanupDirectory(fd,null,name,null,before,false);
            try{value.requireCurrent();return value;}
            catch(Exception failure){try{value.close();}catch(Exception close){failure.addSuppressed(close);}throw failure;}
        }
        static CleanupDirectory nested(CleanupDirectory parent,String leaf)throws Exception{
            parent.requireCurrent();
            String name=child(parent.held,leaf);
            StructStat before=ownedDirectory(Os.lstat(name),"Mini5 私有目录");
            if((before.st_mode&07777)!=0700)throw new CleanupIdentityUnknown("Mini5 私有目录权限不符");
            ParcelFileDescriptor fd=holdDirectory(name,before);
            CleanupDirectory value=new CleanupDirectory(fd,parent.held,null,leaf,before,true);
            try{value.requireCurrent();parent.requireCurrent();return value;}
            catch(Exception failure){try{value.close();}catch(Exception close){failure.addSuppressed(close);}throw failure;}
        }
        String path()throws Exception{return parent==null?rootPath:child(parent,leaf);}
        void requireCurrent()throws Exception{
            if(closed)throw new CleanupIdentityUnknown("Mini5 核验目录已关闭");
            try{
                StructStat fd=Os.fstat(held.getFileDescriptor()),named=Os.lstat(path());
                requireReceiveIdentity(identity,fd);requireReceiveIdentity(identity,named);
                if(identity.st_uid!=Process.myUid()||(privateMode&&(identity.st_mode&07777)!=0700))
                    throw new IOException("Mini5 私有目录归属变化");
            }catch(Exception failure){throw new CleanupIdentityUnknown("Mini5 核验目录身份已变化",failure);}
        }
        @Override public void close()throws IOException{
            if(closed){if(closeFailure!=null)throw closeFailure;return;}
            Exception failure=null;try{requireCurrent();}catch(Exception e){failure=e;}
            closed=true;try{held.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            if(failure!=null){closeFailure=new IOException("Mini5 核验目录关闭未确认",failure);throw closeFailure;}
        }
    }
    private static final class CleanupFile implements AutoCloseable {
        final ParcelFileDescriptor held,parent;final String leaf,digest;
        final StructStat identity;final long bytes;final boolean privateModel;
        boolean unlinked;private boolean closed;private IOException closeFailure;
        private CleanupFile(ParcelFileDescriptor held,ParcelFileDescriptor parent,String leaf,long bytes,String digest,
                StructStat identity,boolean privateModel){
            this.held=held;this.parent=parent;this.leaf=leaf;this.bytes=bytes;this.digest=digest;
            this.identity=identity;this.privateModel=privateModel;
        }
        static CleanupFile open(ParcelFileDescriptor parent,String leaf,long bytes,String digest,boolean privateModel)throws Exception{
            String path=child(parent,leaf);FileDescriptor raw=null;ParcelFileDescriptor held=null;
            try{
                StructStat before=cleanupRegular(Os.lstat(path),bytes,privateModel);
                raw=Os.open(path,OsConstants.O_RDONLY|OsConstants.O_CLOEXEC|OsConstants.O_NOFOLLOW|OsConstants.O_NONBLOCK,0);
                requireCleanupFile(before,cleanupRegular(Os.fstat(raw),bytes,privateModel));
                requireCleanupFile(before,cleanupRegular(Os.lstat(path),bytes,privateModel));
                held=ParcelFileDescriptor.dup(raw);
                FileDescriptor closing=raw;raw=null;Os.close(closing);
                CleanupFile value=new CleanupFile(held,parent,leaf,bytes,digest,before,privateModel);
                value.requireCurrent();held=null;return value;
            }catch(Exception failure){
                if(raw!=null)try{Os.close(raw);}catch(Exception close){failure.addSuppressed(close);}
                LocalModelStagedSource.close(held,failure);throw new CleanupIdentityUnknown("Mini5 核验文件打开或关闭身份未确认",failure);
            }
        }
        void requireCurrent()throws Exception{
            if(closed||unlinked)throw new CleanupIdentityUnknown("Mini5 核验文件状态已变化");
            try{
                requireCleanupFile(identity,cleanupRegular(Os.fstat(held.getFileDescriptor()),bytes,privateModel));
                requireCleanupFile(identity,cleanupRegular(Os.lstat(child(parent,leaf)),bytes,privateModel));
            }catch(Exception failure){throw new CleanupIdentityUnknown("Mini5 核验文件身份已变化",failure);}
        }
        void hash(ModelImportStream.Cancellation cancel)throws Exception{
            requireCurrent();ModelImportStream.check(cancel);
            InputStream input=new ParcelFileDescriptor.AutoCloseInputStream(ParcelFileDescriptor.dup(held.getFileDescriptor()));
            Exception failure=null;
            try{
                ModelImportStream.copy(input,new java.io.OutputStream(){
                    @Override public void write(int value){}
                    @Override public void write(byte[] data,int offset,int count){}
                },bytes,digest,cancel,null);
            }catch(Exception problem){failure=problem;}
            finally{
                try{input.close();}
                catch(Exception close){
                    if(failure!=null)close.addSuppressed(failure);
                    throw new CleanupIdentityUnknown("Mini5 完整核验输入关闭未确认",close);
                }
            }
            if(failure!=null)throw failure;
            requireCurrent();ModelImportStream.check(cancel);
        }
        void requireDeleted()throws Exception{
            if(closed||!unlinked||privateModel)throw new CleanupIdentityUnknown("Mini5 删除状态未确认");
            StructStat now=Os.fstat(held.getFileDescriptor());
            if(now.st_dev!=identity.st_dev||now.st_ino!=identity.st_ino||now.st_uid!=identity.st_uid
                    ||now.st_gid!=identity.st_gid||now.st_mode!=identity.st_mode||now.st_size!=identity.st_size
                    ||now.st_mtime!=identity.st_mtime||now.st_mtim==null||identity.st_mtim==null
                    ||now.st_mtim.tv_sec!=identity.st_mtim.tv_sec||now.st_mtim.tv_nsec!=identity.st_mtim.tv_nsec
                    ||now.st_nlink!=0||!cleanupAbsent(child(parent,leaf)))
                throw new CleanupIdentityUnknown("Mini5 已删除文件的描述符或原名称状态未确认");
        }
        @Override public void close()throws IOException{
            if(closed){if(closeFailure!=null)throw closeFailure;return;}
            Exception failure=null;
            try{if(unlinked)requireDeleted();else requireCurrent();}catch(Exception e){failure=e;}
            closed=true;try{held.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            if(failure!=null){closeFailure=new IOException("Mini5 清理文件关闭未确认",failure);throw closeFailure;}
        }
    }
    private static final class CleanupPrivateBundle implements AutoCloseable {
        final CleanupDirectory root,model,experts;
        final java.util.List<CleanupFile> files=new java.util.ArrayList<CleanupFile>();
        boolean verified;
        private CleanupPrivateBundle(CleanupDirectory root,CleanupDirectory model,CleanupDirectory experts){
            this.root=root;this.model=model;this.experts=experts;
        }
        static CleanupPrivateBundle open(LocalProbeApplication app)throws Exception{
            CleanupDirectory root=null,model=null,experts=null;
            try{
                root=CleanupDirectory.root(cleanupContextFiles(app));
                model=CleanupDirectory.nested(root,Mini5MoePins.MODEL_DIRECTORY);
                experts=CleanupDirectory.nested(model,"experts-htp-tiled");
                return new CleanupPrivateBundle(root,model,experts);
            }catch(Exception failure){
                if(experts!=null)try{experts.close();}catch(Exception close){failure.addSuppressed(close);}
                if(model!=null)try{model.close();}catch(Exception close){failure.addSuppressed(close);}
                if(root!=null)try{root.close();}catch(Exception close){failure.addSuppressed(close);}
                throw failure;
            }
        }
        void addAndHash(Mini5StagedImportBundle.Member member,ModelImportStream.Cancellation cancel)throws Exception{
            if(verified||files.size()>=29)throw new IOException("Mini5 私有模型核验状态重复");
            root.requireCurrent();model.requireCurrent();experts.requireCurrent();
            LocalModelImportFile.Pin fixed=LocalModelImportFile.mini5Member(member.relative);
            if(!fixed.id.equals(member.asset.pin.id)||fixed.bytes!=member.asset.pin.bytes
                    ||!fixed.sha256.equals(member.asset.pin.sha256)||!fixed.filename.equals(member.asset.pin.filename)
                    ||!fixed.directory.equals(member.asset.pin.directory))
                throw new IOException("Mini5 私有模型固定清单不一致");
            ParcelFileDescriptor parent;
            if(fixed.directory.equals(Mini5MoePins.MODEL_DIRECTORY))parent=model.held;
            else if(fixed.directory.equals(Mini5MoePins.MODEL_DIRECTORY+"/experts-htp-tiled"))parent=experts.held;
            else throw new IOException("Mini5 私有模型目录不在固定清单");
            CleanupFile file=CleanupFile.open(parent,fixed.filename,fixed.bytes,fixed.sha256,true);
            files.add(file);file.hash(cancel);
            root.requireCurrent();model.requireCurrent();experts.requireCurrent();file.requireCurrent();
        }
        void requireCurrent()throws Exception{
            root.requireCurrent();model.requireCurrent();experts.requireCurrent();
            if(verified&&files.size()!=29)throw new CleanupIdentityUnknown("Mini5 私有模型描述符集合不完整");
            for(CleanupFile file:files)file.requireCurrent();
        }
        @Override public void close()throws Exception{
            Exception failure=null;
            try{requireCurrent();}catch(Exception e){failure=e;}
            for(int i=files.size()-1;i>=0;i--)try{files.get(i).close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            try{experts.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            try{model.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            try{root.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            if(failure!=null)throw failure;
        }
    }
    /** One bounded append-only App receipt; never replaces a receiver receipt or model file. */
    private static final class CleanupJournal implements AutoCloseable {
        final CleanupDirectory directory;final String filename;
        final FileDescriptor fd;final StructStat identity;
        private long written;private boolean closed,failed;private IOException closeFailure;
        CleanupJournal(CleanupDirectory original)throws Exception{
            original.requireCurrent();
            if(original.parent!=null||original.rootPath==null)throw new IOException("Mini5 清理记录只能使用固定应用目录");
            CleanupDirectory owned=CleanupDirectory.root(new File(original.rootPath));
            FileDescriptor opened=null;
            filename="mini5-staging-cleanup-"+java.util.UUID.randomUUID().toString().replace("-","")+".jsonl";
            try{
                requireReceiveIdentity(original.identity,owned.identity);
                opened=Os.open(child(owned.held,filename),OsConstants.O_WRONLY|OsConstants.O_CREAT
                        |OsConstants.O_EXCL|OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
                StructStat value=cleanupRegular(Os.fstat(opened),0,true);
                requireFile(value,cleanupRegular(Os.lstat(child(owned.held,filename)),0,true));
                Os.fsync(owned.held.getFileDescriptor());owned.requireCurrent();original.requireCurrent();
                directory=owned;fd=opened;identity=value;
            }catch(Exception failure){
                if(opened!=null)try{Os.close(opened);}catch(Exception close){failure.addSuppressed(close);}
                try{owned.close();}catch(Exception close){failure.addSuppressed(close);}
                throw new CleanupIdentityUnknown("Mini5 清理记录创建或关闭未确认",failure);
            }
        }
        private void requireCurrent()throws Exception{
            if(closed)throw new IOException("Mini5 清理记录已关闭");
            directory.requireCurrent();
            StructStat held=cleanupRegular(Os.fstat(fd),written,true);
            StructStat named=cleanupRegular(Os.lstat(child(directory.held,filename)),written,true);
            if(held.st_dev!=identity.st_dev||held.st_ino!=identity.st_ino||held.st_uid!=identity.st_uid
                    ||held.st_gid!=identity.st_gid||held.st_mode!=identity.st_mode)
                throw new CleanupIdentityUnknown("Mini5 清理记录身份已变化");
            requireFile(held,named);
        }
        void record(String phase,int index,Mini5StagedImportBundle.Member member,CleanupResult result)throws Exception{
            record(phase,index,member,result,null);
        }
        void record(String phase,int index,Mini5StagedImportBundle.Member member,CleanupResult result,CleanupFile source)throws Exception{
            if(failed)throw new CleanupIdentityUnknown("Mini5 清理记录此前写入未确认，禁止追加");
            try{
            requireCurrent();
            org.json.JSONObject value=new org.json.JSONObject().put("schema","hepta.mini5.staging-cleanup.v1")
                    .put("phase",phase).put("uid",Process.myUid()).put("member_index",index)
                    .put("private_verified",result.privateVerified).put("external_verified",result.externalVerified)
                    .put("deleted",result.deleted).put("already_absent",result.absent).put("deleted_bytes",result.deletedBytes)
                    .put("delete_attempts",result.deleteAttempts)
                    .put("completed",result.completed).put("outcomes_known",result.outcomesKnown)
                    .put("private_current",result.privateCurrent).put("resources_closed",result.resourcesClosed);
            if(member!=null)value.put("filename",member.asset.pin.filename).put("bytes",member.asset.pin.bytes).put("sha256",member.asset.pin.sha256);
            if(source!=null)value.put("source_before",statRecord(source.identity)).put("held_now",statRecord(Os.fstat(source.held.getFileDescriptor())));
            if(result.error!=null)value.put("error",result.error);
            byte[] bytes=(value.toString()+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if(bytes.length>16384||written+bytes.length>262144)throw new IOException("Mini5 清理记录超过固定界限");
            int at=0;
            while(at<bytes.length){int n=Os.write(fd,bytes,at,bytes.length-at);if(n<=0)throw new IOException("Mini5 清理记录写入不完整");at+=n;written+=n;}
            Os.fsync(fd);requireCurrent();
            }catch(Exception problem){failed=true;throw new CleanupIdentityUnknown("Mini5 清理记录写入或身份未确认",problem);}
        }
        private static org.json.JSONObject statRecord(StructStat value)throws Exception{
            return new org.json.JSONObject().put("device",value.st_dev).put("inode",value.st_ino)
                    .put("mode",value.st_mode).put("uid",value.st_uid).put("gid",value.st_gid)
                    .put("nlink",value.st_nlink).put("bytes",value.st_size).put("mtime",value.st_mtime).put("ctime",value.st_ctime)
                    .put("mtime_ns",value.st_mtim==null?org.json.JSONObject.NULL:value.st_mtim.tv_nsec)
                    .put("ctime_ns",value.st_ctim==null?org.json.JSONObject.NULL:value.st_ctim.tv_nsec);
        }
        @Override public void close()throws IOException{
            if(closed){if(closeFailure!=null)throw closeFailure;return;}
            Exception failure=failed?new CleanupIdentityUnknown("Mini5 清理记录此前写入未确认"):null;
            try{requireCurrent();Os.fsync(fd);}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            closed=true;try{Os.close(fd);}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            try{directory.close();}catch(Exception e){failure=cleanupSuppressed(failure,e);}
            if(failure!=null){closeFailure=new IOException("Mini5 清理记录未正常关闭",failure);throw closeFailure;}
        }
    }

}
