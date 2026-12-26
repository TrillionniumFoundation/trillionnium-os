package org.trillionnium.hepta.local;

import android.os.StatFs;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Closed 29-member ordinary staging/import route. No caller supplies a file plan.
 * The receiver publishes external staging files only; the normal UI importer
 * owns private publication. The current model configuration is never changed.
 */
final class Mini5StagedImportBundle {
    static final long TOTAL_BYTES=6825993673L;
    private static final long IMPORT_RESERVE_BYTES=512L*1024*1024;
    private static final String EXPERTS="experts-htp-tiled/";
    static final class Member {
        final String relative,route,beginMethod;
        final LocalModelImportAsset asset;
        private Member(String relative,String route){
            this.relative=relative;this.route=route;
            beginMethod="begin_"+route.replace('-','_')+"_v1";
            asset=LocalModelImportAsset.mini5Member(relative);
        }
    }
    private static final List<Member> MEMBERS=create();
    private Mini5StagedImportBundle(){}
    private static List<Member> create(){
        List<Member> values=new ArrayList<Member>();
        values.add(new Member("minicpm5-les-hexagon.gguf","mini5-base"));
        values.add(new Member(EXPERTS+"manifest.json","mini5-manifest"));
        for(int index=1;index<=27;index++){
            String number=String.format(Locale.ROOT,"%03d",index);
            values.add(new Member(EXPERTS+"layer_"+number+".bin","mini5-layer-"+number));
        }
        long total=0;Set<String> paths=new HashSet<String>(),names=new HashSet<String>(),routes=new HashSet<String>();
        for(Member member:values){
            if(!paths.add(member.relative)||!names.add(member.asset.pin.filename)||!routes.add(member.route))
                throw new IllegalStateException("Mini5 fixed import members are not unique");
            total=Math.addExact(total,member.asset.pin.bytes);
        }
        if(values.size()!=29||Mini5MoePins.modelFiles().length!=29||total!=TOTAL_BYTES
                ||total!=Mini5MoeModelDescriptor.MODEL_REQUIRED_BYTES)
            throw new IllegalStateException("Mini5 fixed import member count or bytes differ");
        for(Mini5MoePins.FilePin pin:Mini5MoePins.modelFiles())
            if(!paths.contains(pin.path))throw new IllegalStateException("Mini5 fixed model member is not registered");
        return Collections.unmodifiableList(values);
    }
    static List<Member> members(){return MEMBERS;}
    static boolean isBundle(LocalModelImportAsset asset){
        return asset!=null&&asset==LocalModelImportAsset.named(LocalModelImportAsset.MINI5_STAGED_BUNDLE);
    }
    static LocalModelImportAsset memberById(String id){
        for(Member member:MEMBERS)if(member.asset.id.equals(id))return member.asset;
        return null;
    }
    static LocalModelImportAsset memberByRoute(String route){
        for(Member member:MEMBERS)if(member.route.equals(route))return member.asset;
        return null;
    }
    static LocalModelImportAsset memberByBeginMethod(String method){
        for(Member member:MEMBERS)if(member.beginMethod.equals(method))return member.asset;
        return null;
    }
    static boolean containsMember(LocalModelImportAsset asset){
        if(asset==null)return false;
        for(Member member:MEMBERS)if(member.asset==asset)return true;
        return false;
    }
    static String routeOf(LocalModelImportAsset asset){
        for(Member member:MEMBERS)if(member.asset==asset)return member.route;
        return null;
    }
    static void requireMemberPins(LocalModelImportAsset asset){
        if(!containsMember(asset)||asset.bundle||asset.pin==null)
            throw new IllegalArgumentException("Mini5 receiver asset identity differs");
        for(Member member:MEMBERS)if(member.asset==asset){
            LocalModelImportFile.Pin fixed=LocalModelImportFile.mini5Member(member.relative);
            if(!fixed.id.equals(asset.id)||!fixed.directory.equals(asset.pin.directory)
                    ||!fixed.filename.equals(asset.pin.filename)||fixed.bytes!=asset.pin.bytes
                    ||!fixed.sha256.equals(asset.pin.sha256))
                throw new IllegalStateException("Mini5 receiver fixed member differs");
            return;
        }
        throw new IllegalArgumentException("Mini5 receiver member is not registered");
    }
    static long requiredPrivateBytes(long missingBytes){
        if(missingBytes<0||missingBytes>TOTAL_BYTES)throw new IllegalArgumentException("Mini5 missing byte count differs");
        if(missingBytes==0)return 0;
        return Math.addExact(missingBytes,IMPORT_RESERVE_BYTES);
    }
    static void copy(LocalProbeApplication app,File files,ModelImportStream.Cancellation cancel,
            ModelImportStream.Progress progress,LocalModelImportBundle.Check check)throws Exception{
        if(app==null||files==null||check==null||cancel==null||progress==null)
            throw new IOException("Mini5 固定模型包导入参数不完整");
        check.require();ModelImportStream.check(cancel);
        long missing=0;
        for(Member member:MEMBERS){
            requireMemberPins(member.asset);ModelImportStream.check(cancel);
            if(!LocalModelImportFile.ready(files,member.asset.pin,cancel))
                missing=Math.addExact(missing,member.asset.pin.bytes);
        }
        if(new StatFs(files.getPath()).getAvailableBytes()<requiredPrivateBytes(missing))
            throw new IOException("空间不足：需要为 Mini5 尚未导入的固定文件保留完整容量和 512 MiB 余量");
        long completed=0;LocalModelImportFile.Stage active=null;
        try{
            for(Member member:MEMBERS){
                check.require();ModelImportStream.check(cancel);requireMemberPins(member.asset);
                final long before=completed;
                if(!LocalModelImportFile.ready(files,member.asset.pin,cancel)){
                    active=LocalModelImportFile.begin(files,member.asset.pin);
                    // Same ordinary staging open, held-directory/file identity and stream hash.
                    // The source is closed before the publication or lease can finish.
                    try(InputStream input=LocalModelStagedSource.open(app,member.asset)){
                        if(input==null)throw new IOException("Mini5 已传入文件无法读取");
                        active.copy(input,cancel,(copied,total)->
                                progress.copied(Math.addExact(before,copied),TOTAL_BYTES));
                    }
                    check.require();ModelImportStream.check(cancel);
                    active.publish(cancel);active=null;
                }
                completed=Math.addExact(completed,member.asset.pin.bytes);
                progress.copied(completed,TOTAL_BYTES);
            }
            check.require();ModelImportStream.check(cancel);
            if(completed!=TOTAL_BYTES)throw new IOException("Mini5 导入文件集尚未完整");
            Mini5MoeAssets.requireBundleLayout(new File(files,Mini5MoePins.MODEL_DIRECTORY));
        }catch(Exception failure){
            if(active!=null)try{active.abort();}catch(Exception cleanup){failure.addSuppressed(cleanup);}
            throw failure;
        }
    }
}
