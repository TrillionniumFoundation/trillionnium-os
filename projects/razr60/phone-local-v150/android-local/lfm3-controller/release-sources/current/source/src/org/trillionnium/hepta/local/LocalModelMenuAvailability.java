package org.trillionnium.hepta.local;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import org.trillionnium.hepta.mobi048.Qwen4CompactV2Pins;
import org.trillionnium.hepta.mobi048.Qwen4Files;

/** Menu metadata only. No model bytes are read and no directory is created.
 * The existing settings transaction still performs full verification on Save. */
final class LocalModelMenuAvailability {
    static final class RequiredFile {
        final String relative;
        final long bytes;
        RequiredFile(String relative,long bytes){this.relative=relative;this.bytes=bytes;}
    }
    static final class Result {
        final int total,present,missing,incomplete,unknown;
        Result(int total,int present,int missing,int incomplete,int unknown){
            this.total=total;this.present=present;this.missing=missing;
            this.incomplete=incomplete;this.unknown=unknown;
        }
        boolean filesPresent(){return total>0&&present==total;}
        String label(){
            if(filesPresent())return "本机文件齐备 · 保存时校验";
            if(unknown>0)return "文件状态暂不可读 · 保存时校验";
            if(incomplete>0)return "文件不完整 · 请重新检查导入";
            if(missing==total)return "尚未导入本机";
            return "尚缺 "+missing+" 个文件 · 请补齐导入";
        }
    }
    static Result inspect(File files,ModelProfile profile){
        try{return inspectFiles(files,requiredFiles(profile));}
        catch(Exception unavailable){return new Result(1,0,0,0,1);}
    }
    static List<RequiredFile> requiredFiles(ModelProfile profile){
        if(profile==null)throw new IllegalArgumentException("model profile required");
        List<RequiredFile> result=new ArrayList<>();
        if(profile.mini5Moe()){
            for(Mini5MoePins.FilePin pin:Mini5MoePins.modelFiles())
                result.add(new RequiredFile(Mini5MoePins.MODEL_DIRECTORY+"/"+pin.path,pin.bytes));
        }else if(profile.mobi047()){
            for(Mobi047Pins.FilePin pin:Mobi047Pins.modelFiles())
                result.add(new RequiredFile(Mobi047Pins.MODEL_DIRECTORY+"/"+pin.path,pin.bytes));
        }else if(profile.qwen4CompactV2()){
            for(Qwen4Files.Pin pin:Qwen4CompactV2Pins.payloads())
                result.add(new RequiredFile(Qwen4CompactV2Pins.BUNDLE_RELATIVE+"/"+pin.path,pin.bytes));
        }else{
            String directory=profile.visual()?profile.visualDirectory():"model";
            result.add(new RequiredFile(directory+"/"+profile.fileName,profile.bytes));
            if(profile.visual()){
                VlmResultContract.Profile visual=VlmResultContract.named(profile.id);
                result.add(new RequiredFile(directory+"/"+visual.projectorFilename,visual.projectorBytes));
            }
        }
        return result;
    }
    static Result inspectFiles(File files,List<RequiredFile> required){
        if(files==null||required==null||required.isEmpty()||required.size()>64)
            return new Result(1,0,0,0,1);
        Path root=files.toPath().toAbsolutePath().normalize();
        int present=0,missing=0,incomplete=0,unknown=0;
        for(RequiredFile item:required){
            try{
                if(item==null||item.relative==null||item.relative.isEmpty()||item.bytes<=0){incomplete++;continue;}
                Path relative=new File(item.relative).toPath();
                boolean cleanPath=true;
                for(Path part:relative){
                    if(part.toString().equals("..")||part.toString().equals(".")){cleanPath=false;break;}
                }
                if(!cleanPath){incomplete++;continue;}
                Path target=root.resolve(relative).normalize();
                if(relative.isAbsolute()||!target.startsWith(root)||target.equals(root)){incomplete++;continue;}
                Path cursor=root;
                boolean valid=true;
                Path inside=root.relativize(target);
                for(int i=0;i<inside.getNameCount();i++){
                    cursor=cursor.resolve(inside.getName(i));
                    BasicFileAttributes attrs=Files.readAttributes(cursor,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
                    if(i+1<inside.getNameCount()){
                        if(!attrs.isDirectory()){valid=false;break;}
                    }else if(!attrs.isRegularFile()||attrs.size()!=item.bytes){valid=false;}
                }
                if(valid)present++;else incomplete++;
            }catch(NoSuchFileException absent){missing++;}
            catch(Exception unavailable){unknown++;}
        }
        return new Result(required.size(),present,missing,incomplete,unknown);
    }
}
