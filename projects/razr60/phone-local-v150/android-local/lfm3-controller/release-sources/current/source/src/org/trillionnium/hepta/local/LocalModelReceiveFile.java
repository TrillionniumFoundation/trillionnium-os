package org.trillionnium.hepta.local;

import android.os.Process;
import android.os.StatFs;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** External staging only. The ordinary UI importer remains the sole private-model publisher. */
final class LocalModelReceiveFile implements AutoCloseable {
    static final String PENDING="local-model-receive.pending.json";
    private static final String SCHEMA="hepta.fixed-model-receive.pending.v1";
    static final Object WRITER=new Object();
    static final LocalModelImportAsset ASSET=LocalModelImportAsset.named(ModelProfile.LFM3.id+"/model");
    static final long BYTES=1049615680L;
    static final String SHA256="43a7d09a0e9cba91b63eb7052488b9564569bddfd65754d2e426465e572a7452";
    static final String FILENAME="LFM3-1.7B-QAD-Q4_0.gguf";
    final LocalModelImportAsset asset;
    final LocalModelStagedSource.ReceiveDirectory directory;
    final File marker;
    final MobiMindPrivateFiles.Read record;
    final String token,temporary,target;
    private StructStat owned,complete;
    private boolean published,finished,closed,markerRemoved;
    private IOException closeFailure;
    private LocalModelReceiveFile(LocalModelStagedSource.ReceiveDirectory directory,File marker,
            MobiMindPrivateFiles.Read record,String token,LocalModelImportAsset asset)throws Exception{
        pins(asset);this.asset=asset;
        this.directory=directory;this.marker=marker;this.record=record;this.token=token;
        temporary=directory.child(".hepta-receive-"+token+".partial");target=directory.child(asset.pin.filename);
    }
    static void pins(){
        if(ASSET.bundle||ASSET.pin==null||ASSET.pin.bytes!=BYTES||!SHA256.equals(ASSET.pin.sha256)
                ||!FILENAME.equals(ASSET.pin.filename))throw new IllegalStateException("fixed receiver asset differs");
    }
    /** Eleven retained single assets and 29 fixed Mini5 members; no caller-supplied pins. */
    static LocalModelImportAsset fixedAsset(String id){
        LocalModelImportAsset mini5=Mini5StagedImportBundle.memberById(id);
        if(mini5!=null){Mini5StagedImportBundle.requireMemberPins(mini5);return mini5;}
        ModelProfile profile;boolean projector=false;
        if((ModelProfile.LFM3.id+"/model").equals(id))profile=ModelProfile.LFM3;
        else if((ModelProfile.LFM25_8B_A1B.id+"/model").equals(id))profile=ModelProfile.LFM25_8B_A1B;
        else if((ModelProfile.SICO_GUI_2B.id+"/model").equals(id))profile=ModelProfile.SICO_GUI_2B;
        else if((ModelProfile.SICO_GUI_2B.id+"/projector").equals(id)){profile=ModelProfile.SICO_GUI_2B;projector=true;}
        else if((ModelProfile.GUI_OWL_2B_Q8.id+"/model").equals(id))profile=ModelProfile.GUI_OWL_2B_Q8;
        else if((ModelProfile.GUI_OWL_2B_Q8.id+"/projector").equals(id)){profile=ModelProfile.GUI_OWL_2B_Q8;projector=true;}
        else if((ModelProfile.LFM3_VL_2B.id+"/model").equals(id))profile=ModelProfile.LFM3_VL_2B;
        else if((ModelProfile.LFM3_VL_2B.id+"/projector").equals(id)){profile=ModelProfile.LFM3_VL_2B;projector=true;}
        else if((ModelProfile.SICO_GUI_4B.id+"/model").equals(id))profile=ModelProfile.SICO_GUI_4B;
        else if((ModelProfile.SICO_GUI_4B.id+"/projector").equals(id)){profile=ModelProfile.SICO_GUI_4B;projector=true;}
        else if((ModelProfile.GEMMA4_E2B_LITERT021.id+"/model").equals(id))profile=ModelProfile.GEMMA4_E2B_LITERT021;
        else throw new IllegalArgumentException("receiver asset is not one of the eleven fixed files");
        LocalModelImportAsset value=LocalModelStagedSource.named(id);
        VlmResultContract.Profile visual=projector?VlmResultContract.named(profile.id):null;
        long bytes=projector?visual.projectorBytes:profile.bytes;
        String digest=projector?visual.projectorSha256:profile.sha256;
        String filename=projector?visual.projectorFilename:profile.fileName;
        if(value.bundle||value.pin==null||value.pin.bytes!=bytes
                ||!digest.equals(value.pin.sha256)||!filename.equals(value.pin.filename))
            throw new IllegalStateException("fixed receiver model profile differs");
        return value;
    }
    static void pins(LocalModelImportAsset selected){
        if(selected==null||fixedAsset(selected.id)!=selected)
            throw new IllegalArgumentException("receiver asset identity differs");
    }
    static File marker(LocalProbeApplication app)throws Exception{
        File root=RuntimeConfigTransaction.contextFiles(app);
        if(!root.getAbsoluteFile().equals(root.getCanonicalFile()))throw new IOException("receiver record root is aliased");
        StructStat s=Os.lstat(root.getPath());
        if(!OsConstants.S_ISDIR(s.st_mode)||s.st_uid!=Process.myUid())throw new IOException("receiver record root owner differs");
        return new File(root,PENDING);
    }
    static JSONObject pending(LocalProbeApplication app)throws Exception{
        File marker=marker(app);if(!MobiMindPrivateFiles.exists(marker))return null;
        return parse(MobiMindPrivateFiles.read(marker,4096,true));
    }
    private static JSONObject parse(MobiMindPrivateFiles.Read record)throws Exception{
        pins();JSONObject j=new JSONObject(new String(record.bytes,StandardCharsets.UTF_8));
        for(String name:new String[]{"schema","asset","token","sha256"})
            if(!(j.get(name) instanceof String))throw new IOException("receiver record string type differs");
        for(String name:new String[]{"uid","caller_uid","bytes","root_dev","root_ino","imports_dev","imports_ino","pid"}){
            Object number=j.get(name);if(!(number instanceof Integer)&&!(number instanceof Long))throw new IOException("receiver record integer type differs");
        }
        LocalModelImportAsset selected=fixedAsset(j.getString("asset"));
        if(j.length()!=12||!SCHEMA.equals(j.getString("schema"))
                ||j.getLong("bytes")!=selected.pin.bytes||!selected.pin.sha256.equals(j.getString("sha256"))
                ||j.getLong("uid")!=Process.myUid()||(j.getLong("caller_uid")!=2000&&j.getLong("caller_uid")!=Process.myUid()))
            throw new IOException("receiver record is not the fixed asset and owner");
        ModelReceiveState.requireToken(j.getString("token"));
        if(j.getLong("pid")<=0||j.getLong("pid")>Integer.MAX_VALUE||j.getLong("root_dev")<0||j.getLong("root_ino")<=0||j.getLong("imports_dev")<0||j.getLong("imports_ino")<=0)
            throw new IOException("receiver directory identity is invalid");
        return j;
    }
    static LocalModelReceiveFile begin(LocalProbeApplication app,String token,int callerUid)throws Exception{
        return begin(app,token,callerUid,ASSET);
    }
    static LocalModelReceiveFile begin(LocalProbeApplication app,String token,int callerUid,LocalModelImportAsset selected)throws Exception{
        synchronized(WRITER){
            pins();pins(selected);ModelReceiveState.requireToken(token);
            LocalModelStagedSource.ReceiveDirectory dir=LocalModelStagedSource.receiveDirectory(app);
            try{
                File marker=marker(app);
                if(MobiMindPrivateFiles.exists(marker))throw new IOException("an interrupted receiver must be cancelled by its original session");
                if(exists(dir.child(selected.pin.filename)))throw new IOException("staged model already exists; it is preserved");
                long required=Math.addExact(Math.multiplyExact(selected.pin.bytes,2L),512L*1024*1024);
                if(new StatFs(dir.rootPath+"/imports").getAvailableBytes()<required
                        ||new StatFs(marker.getParent()).getAvailableBytes()<required)
                    throw new IOException("insufficient space for staging plus ordinary model import");
                JSONObject j=new JSONObject().put("schema",SCHEMA).put("asset",selected.id).put("token",token)
                        .put("uid",Process.myUid()).put("caller_uid",callerUid).put("bytes",selected.pin.bytes).put("sha256",selected.pin.sha256)
                        .put("root_dev",dir.rootIdentity.st_dev).put("root_ino",dir.rootIdentity.st_ino)
                        .put("imports_dev",dir.importsIdentity.st_dev).put("imports_ino",dir.importsIdentity.st_ino)
                        .put("pid",Process.myPid());
                MobiMindPrivateFiles.writeNew(marker,j.toString().getBytes(StandardCharsets.UTF_8));
                LocalModelReceiveFile value=new LocalModelReceiveFile(dir,marker,MobiMindPrivateFiles.read(marker,4096,true),token,selected);
                dir=null;return value;
            }finally{if(dir!=null)dir.close();}
        }
    }
    static LocalModelReceiveFile interrupted(LocalProbeApplication app,String token,int uid)throws Exception{
        return interrupted(app,token,uid,null);
    }
    static LocalModelReceiveFile interrupted(LocalProbeApplication app,String token,int uid,LocalModelImportAsset expected)throws Exception{
        synchronized(WRITER){
            File marker=marker(app);MobiMindPrivateFiles.Read record=MobiMindPrivateFiles.read(marker,4096,true);
            JSONObject j=parse(record);
            if(!token.equals(j.getString("token"))||uid!=j.getInt("caller_uid"))throw new SecurityException("receiver recovery owner differs");
            LocalModelImportAsset selected=fixedAsset(j.getString("asset"));
            if(expected!=null){pins(expected);if(selected!=expected)throw new SecurityException("receiver recovery asset differs");}
            LocalModelStagedSource.ReceiveDirectory dir=LocalModelStagedSource.receiveDirectory(app);
            try{
                if(dir.rootIdentity.st_dev!=j.getLong("root_dev")||dir.rootIdentity.st_ino!=j.getLong("root_ino")
                        ||dir.importsIdentity.st_dev!=j.getLong("imports_dev")||dir.importsIdentity.st_ino!=j.getLong("imports_ino"))
                    throw new IOException("receiver recovery directory differs");
                LocalModelReceiveFile value=new LocalModelReceiveFile(dir,marker,record,token,selected);
                if(exists(value.temporary))value.owned=regular(Os.lstat(value.temporary),selected.pin.bytes);
                dir=null;return value;
            }finally{if(dir!=null)dir.close();}
        }
    }
    void copy(InputStream input,ModelImportStream.Cancellation cancelled,ModelImportStream.Progress progress)throws Exception{
        if(owned!=null||complete!=null||finished)throw new IOException("receiver data stream is single use");
        record.unchangedPath();directory.requireCurrent();
        FileDescriptor fd=Os.open(temporary,OsConstants.O_WRONLY|OsConstants.O_CREAT|OsConstants.O_EXCL
                |OsConstants.O_NOFOLLOW|OsConstants.O_CLOEXEC,0600);
        try(FileOutputStream output=new FileOutputStream(fd)){
            owned=regular(Os.fstat(fd),0);
            same(owned,regular(Os.lstat(temporary),0),true);
            ModelImportStream.copy(input,output,asset.pin.bytes,asset.pin.sha256,cancelled,progress);
            output.flush();Os.fsync(fd);ModelImportStream.check(cancelled);
            complete=regular(Os.fstat(fd),asset.pin.bytes);
            if(complete.st_size!=asset.pin.bytes)throw new IOException("receiver output size differs");
            same(owned,complete,false);same(complete,regular(Os.lstat(temporary),asset.pin.bytes),true);
        }
        directory.requireCurrent();record.unchangedPath();
    }
    void publish()throws Exception{
        synchronized(WRITER){
            if(complete==null||published||finished)throw new IOException("receiver has no verified file to publish");
            directory.requireCurrent();record.unchangedPath();same(complete,regular(Os.lstat(temporary),asset.pin.bytes),true);
            if(exists(target))throw new IOException("staged destination already exists; it is preserved");
            // This App holds its verified app-specific directory and serializes receiver publication/cleanup.
            // Other App import code only reads this external source. rename is atomic but is
            // NOT claimed to be kernel RENAME_NOREPLACE against an arbitrary same-UID writer.
            Os.rename(temporary,target);published=true;
            StructStat finalStat=regular(Os.lstat(target),asset.pin.bytes);same(complete,finalStat,false);
            if(finalStat.st_size!=asset.pin.bytes||exists(temporary))throw new IOException("receiver publication is incomplete");
            directory.sync();finishRecord();finished=true;
        }
    }
    void abort()throws Exception{
        synchronized(WRITER){
            if(finished)return;directory.requireCurrent();if(!markerRemoved)record.unchangedPath();
            if(exists(temporary)){
                if(owned==null)throw new IOException("receiver temporary creation owner was not confirmed");
                StructStat current=regular(Os.lstat(temporary),asset.pin.bytes);same(owned,current,false);
                Os.remove(temporary);directory.sync();
            }
            if(exists(temporary))throw new IOException("receiver temporary cleanup remains incomplete");
            if(published){
                StructStat finalStat=regular(Os.lstat(target),asset.pin.bytes);same(complete,finalStat,false);
                if(finalStat.st_size!=asset.pin.bytes)throw new IOException("published receiver file identity differs");
            }
            directory.sync();finishRecord();finished=true;
        }
    }
    private void finishRecord()throws Exception{
        if(!markerRemoved){record.unchangedPath();Os.remove(marker.getPath());markerRemoved=true;}
        MobiMindPrivateFiles.syncDirectory(marker.getParentFile());
        if(MobiMindPrivateFiles.exists(marker))throw new IOException("receiver record cleanup remains incomplete");
    }
    private static boolean exists(String path)throws Exception{
        try{Os.lstat(path);return true;}catch(ErrnoException e){if(e.errno==OsConstants.ENOENT)return false;throw e;}
    }
    private static StructStat regular(StructStat s,long maximum)throws IOException{
        if(s==null||!OsConstants.S_ISREG(s.st_mode)||s.st_uid!=Process.myUid()||s.st_nlink!=1||s.st_size<0||s.st_size>maximum)
            throw new IOException("receiver file owner/type/link count/size differs");return s;
    }
    private static void same(StructStat a,StructStat b,boolean contents)throws IOException{
        if(a==null||b==null||a.st_dev!=b.st_dev||a.st_ino!=b.st_ino||a.st_uid!=b.st_uid||a.st_gid!=b.st_gid
                ||a.st_mode!=b.st_mode||a.st_nlink!=b.st_nlink
                ||(contents&&(a.st_size!=b.st_size||a.st_mtime!=b.st_mtime||a.st_ctime!=b.st_ctime)))
            throw new IOException("receiver file identity changed");
    }
    @Override public void close()throws IOException{
        if(closed){if(closeFailure!=null)throw closeFailure;return;}closed=true;
        try{directory.close();}catch(IOException failure){closeFailure=failure;throw failure;}
    }
}
