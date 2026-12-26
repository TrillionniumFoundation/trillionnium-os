package org.trillionnium.hepta.local;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Filesystem metadata tests against actual compiled production classes.
 * Sparse files contain no model weights. No inference, Android call or phone input. */
public final class LocalModelMenuAvailabilityTest {
    private static int checks;
    private static final List<String> failures=new ArrayList<>();
    private static long logicalBytesCreated;
    private static int sparseFilesCreated;
    private static void check(boolean value,String name){
        checks++;if(!value)failures.add(name);
    }
    private static void sparse(Path path,long bytes)throws Exception{
        Files.createDirectories(path.getParent());
        try(RandomAccessFile file=new RandomAccessFile(path.toFile(),"rw")){file.setLength(bytes);}
        logicalBytesCreated+=bytes;sparseFilesCreated++;
    }
    private static void erase(Path root)throws Exception{
        if(!Files.exists(root,LinkOption.NOFOLLOW_LINKS))return;
        List<Path> paths;
        try(Stream<Path> stream=Files.walk(root)){paths=stream.sorted(Comparator.reverseOrder()).collect(Collectors.toList());}
        for(Path path:paths)Files.delete(path);
    }
    private static LocalModelMenuAvailability.Result inspect(Path root,ModelProfile profile){
        return LocalModelMenuAvailability.inspect(root.toFile(),profile);
    }
    private static List<LocalModelMenuAvailability.RequiredFile> required(ModelProfile profile){
        return LocalModelMenuAvailability.requiredFiles(profile);
    }
    private static void materialize(Path root,List<LocalModelMenuAvailability.RequiredFile> files)throws Exception{
        for(LocalModelMenuAvailability.RequiredFile file:files)sparse(root.resolve(file.relative),file.bytes);
    }
    private static void missingProfiles(Path sandbox)throws Exception{
        ModelProfile[] profiles={ModelProfile.LFM3,ModelProfile.LFM25_8B_A1B,
            ModelProfile.GUI_OWL_4B,ModelProfile.LFM3_VL_2B,ModelProfile.QWEN35_4B,
            ModelProfile.MOBI047_35B,ModelProfile.GEMMA4_E2B_VL,ModelProfile.QWEN35_4B_FRAQTL_V2,
            ModelProfile.SICO_GUI_4B,ModelProfile.QWEN4_Q3_V2,ModelProfile.SICO_GUI_2B,
            ModelProfile.GUI_OWL_2B_Q8,ModelProfile.GEMMA4_E2B_LITERT021,ModelProfile.GEMMA4_E2B_LITERT021_2K};
        Set<ModelProfile> distinct=Collections.newSetFromMap(new IdentityHashMap<ModelProfile,Boolean>());
        distinct.addAll(Arrays.asList(profiles));check(distinct.size()==14,"14 distinct menu profile identities");
        for(int i=0;i<profiles.length;i++){
            Path root=sandbox.resolve("missing-"+i);
            LocalModelMenuAvailability.Result result=inspect(root,profiles[i]);
            check(!result.filesPresent()&&result.total>0&&result.missing==result.total,
                    "missing profile has no present assets: "+profiles[i].id);
            check(!Files.exists(root,LinkOption.NOFOLLOW_LINKS),"inspection never creates a profile root: "+profiles[i].id);
        }
    }
    private static void ordinaryMetadata(Path sandbox)throws Exception{
        Path root=sandbox.resolve("ordinary");
        List<LocalModelMenuAvailability.RequiredFile> files=required(ModelProfile.QWEN35_4B);
        check(files.size()==1,"text Qwen needs one actual pinned asset");
        materialize(root,files);
        LocalModelMenuAvailability.Result complete=inspect(root,ModelProfile.QWEN35_4B);
        check(complete.filesPresent(),"actual logical byte length is present even with sparse dummy bytes");
        check(complete.label().contains("保存时校验"),"presence label retains later full verification");
        Path model=root.resolve(files.get(0).relative);long length=files.get(0).bytes;
        try(RandomAccessFile file=new RandomAccessFile(model.toFile(),"rw")){file.setLength(length-1);}
        check(!inspect(root,ModelProfile.QWEN35_4B).filesPresent(),"truncated file cannot be presented complete");
        Files.delete(model);Files.createDirectory(model);
        check(!inspect(root,ModelProfile.QWEN35_4B).filesPresent(),"directory at model path cannot be complete");
        Files.delete(model);
        Path outside=sandbox.resolve("symlink-target.gguf");sparse(outside,length);
        Files.createSymbolicLink(model,outside);
        check(!inspect(root,ModelProfile.QWEN35_4B).filesPresent(),"file symlink cannot be complete");
        Files.delete(model);Files.delete(model.getParent());
        Path outsideDir=sandbox.resolve("outside-model-dir");sparse(outsideDir.resolve(model.getFileName()),length);
        Files.createSymbolicLink(model.getParent(),outsideDir);
        check(!inspect(root,ModelProfile.QWEN35_4B).filesPresent(),"parent directory symlink cannot be complete");
        erase(root);erase(outsideDir);Files.delete(outside);
    }
    private static void pathBoundary(Path sandbox)throws Exception{
        Path root=sandbox.resolve("path-boundary");Path file=root.resolve("model/valid.gguf");sparse(file,64);
        List<LocalModelMenuAvailability.RequiredFile> absolute=Collections.singletonList(
                new LocalModelMenuAvailability.RequiredFile(file.toAbsolutePath().toString(),64));
        check(!LocalModelMenuAvailability.inspectFiles(root.toFile(),absolute).filesPresent(),"absolute path refused");
        Path outside=sandbox.resolve("escape.gguf");sparse(outside,64);
        List<LocalModelMenuAvailability.RequiredFile> escape=Collections.singletonList(
                new LocalModelMenuAvailability.RequiredFile("../escape.gguf",64));
        check(!LocalModelMenuAvailability.inspectFiles(root.toFile(),escape).filesPresent(),"parent escape refused");
        List<LocalModelMenuAvailability.RequiredFile> normalizedAlias=Collections.singletonList(
                new LocalModelMenuAvailability.RequiredFile("model/../model/valid.gguf",64));
        check(!LocalModelMenuAvailability.inspectFiles(root.toFile(),normalizedAlias).filesPresent(),
                "parent path segment refused even when normalization remains inside root");
        erase(root);Files.delete(outside);
    }
    private static void visualPair(Path sandbox)throws Exception{
        Path root=sandbox.resolve("visual");List<LocalModelMenuAvailability.RequiredFile> files=required(ModelProfile.LFM3_VL_2B);
        check(files.size()==2,"actual visual profile requires model and projector");
        sparse(root.resolve(files.get(0).relative),files.get(0).bytes);
        LocalModelMenuAvailability.Result partial=inspect(root,ModelProfile.LFM3_VL_2B);
        check(!partial.filesPresent()&&partial.present==1&&partial.missing==1,"missing projector remains incomplete");
        sparse(root.resolve(files.get(1).relative),files.get(1).bytes);
        check(inspect(root,ModelProfile.LFM3_VL_2B).filesPresent(),"actual visual pair sizes complete");erase(root);
    }
    private static void sharedGemma(Path sandbox)throws Exception{
        List<LocalModelMenuAvailability.RequiredFile> four=required(ModelProfile.GEMMA4_E2B_LITERT021);
        List<LocalModelMenuAvailability.RequiredFile> two=required(ModelProfile.GEMMA4_E2B_LITERT021_2K);
        check(four.size()==1&&two.size()==1&&four.get(0).relative.equals(two.get(0).relative)
                &&four.get(0).bytes==two.get(0).bytes,"actual Gemma 4K and 2K share one physical model");
        Path root=sandbox.resolve("gemma");materialize(root,four);
        check(inspect(root,ModelProfile.GEMMA4_E2B_LITERT021).filesPresent()
                &&inspect(root,ModelProfile.GEMMA4_E2B_LITERT021_2K).filesPresent(),"both Gemma contexts observe shared asset");
        Files.delete(root.resolve(four.get(0).relative));
        check(!inspect(root,ModelProfile.GEMMA4_E2B_LITERT021).filesPresent()
                &&!inspect(root,ModelProfile.GEMMA4_E2B_LITERT021_2K).filesPresent(),"shared asset deletion invalidates both fresh inspections");erase(root);
    }
    private static void bundle(Path sandbox,ModelProfile profile,String name)throws Exception{
        Path root=sandbox.resolve(name);List<LocalModelMenuAvailability.RequiredFile> files=required(profile);
        check(files.size()==43,name+" uses the actual 43 pinned production members");
        materialize(root,files.subList(0,files.size()-1));
        LocalModelMenuAvailability.Result partial=inspect(root,profile);
        check(!partial.filesPresent()&&partial.present==42&&partial.missing==1,name+" one missing member remains incomplete");
        LocalModelMenuAvailability.RequiredFile last=files.get(files.size()-1);sparse(root.resolve(last.relative),last.bytes);
        LocalModelMenuAvailability.Result complete=inspect(root,profile);
        check(complete.filesPresent()&&complete.present==43&&complete.label().contains("保存时校验"),name+" metadata completion retains full-save verification");
        Files.delete(root.resolve(files.get(7).relative));
        LocalModelMenuAvailability.Result removed=inspect(root,profile);
        check(!removed.filesPresent()&&removed.present==42&&removed.missing==1,name+" fresh inspection sees deletion instead of using previous result");erase(root);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("explicit scratch parent required");
        Path parent=Paths.get(args[0]).toAbsolutePath();Files.createDirectories(parent);
        Path sandbox=Files.createTempDirectory(parent,"asset-menu-filesystem-");
        Throwable error=null;
        try{
            missingProfiles(sandbox);ordinaryMetadata(sandbox);pathBoundary(sandbox);visualPair(sandbox);sharedGemma(sandbox);
            bundle(sandbox,ModelProfile.MOBI047_35B,"minicpm43");bundle(sandbox,ModelProfile.QWEN4_Q3_V2,"qwen4compact43");
        }catch(Throwable failure){error=failure;}
        finally{erase(sandbox);}
        check(!Files.exists(sandbox,LinkOption.NOFOLLOW_LINKS),"all sparse test files and symlinks removed");
        for(String failure:failures)System.out.println("FAIL "+failure);
        System.out.println("LocalModelMenuAvailabilityTest checks="+checks+" failures="+failures.size()
                +" sparse_files="+sparseFilesCreated+" logical_bytes_created="+logicalBytesCreated
                +" model_weight_bytes_read=0 phone_operations=0 android_operations=0 temp_removed=true");
        if(error!=null)throw new RuntimeException("filesystem suite aborted after cleanup",error);
        if(!failures.isEmpty())throw new AssertionError(failures.size()+" filesystem expectations failed");
    }
}
