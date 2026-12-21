package org.trillionnium.hepta.local;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.trillionnium.hepta.mobi048.AndroidQwen4FileOps;
import org.trillionnium.hepta.mobi048.Qwen4CompactV2Pins;
import org.trillionnium.hepta.mobi048.Qwen4Files;

/** Cheap UI/layout admission only. Loading still hashes every held model FD. */
final class Qwen4GeneralAssets {
    private Qwen4GeneralAssets(){}
    static String modelDirectory(){return Qwen4CompactV2Pins.BUNDLE_RELATIVE+"/models";}
    static boolean ready(File models){
        try{requireModelsDirectory(models);return true;}catch(Exception incomplete){return false;}
    }
    static void requireModelsDirectory(File models)throws Exception{
        Qwen4Files.Scope scope=Qwen4Files.Scope.productionCompactV2(new AndroidQwen4FileOps());
        need(models!=null&&models.equals(new File(scope.bundle,"models")),"fixed Qwen4 models directory required");
        requireBundleLayout(scope,scope.bundle);
    }
    static void requireBundleLayout(File bundle)throws Exception{
        requireBundleLayout(Qwen4Files.Scope.productionCompactV2(new AndroidQwen4FileOps()),bundle);
    }
    private static void requireBundleLayout(Qwen4Files.Scope scope,File bundle)throws Exception{
        need(bundle!=null&&bundle.equals(scope.bundle),"fixed Qwen4 Compact-v2 namespace required");
        scope.dir(bundle,true);
        need(new HashSet<String>(Arrays.asList(scope.ops.list(bundle))).equals(
                new HashSet<String>(Arrays.asList("models","experts-htp-tiled"))),"unrecognised Qwen4 root member");
        Map<String,Set<String>> names=new LinkedHashMap<String,Set<String>>();
        names.put("models",new HashSet<String>());names.put("experts-htp-tiled",new HashSet<String>());
        Qwen4Files.Pin[] pins=Qwen4CompactV2Pins.payloads();need(pins.length==43,"exact 43-member model required");
        long bytes=0;
        for(Qwen4Files.Pin pin:pins){
            String[] part=pin.path.split("/",-1);
            need(part.length==2&&names.containsKey(part[0])&&names.get(part[0]).add(part[1]),"fixed unique model path required");
            Qwen4Files.Stat stat=scope.owned(new File(bundle,pin.path),false,1);
            need((stat.mode&0777)==0600,"Qwen4 native worker requires private 0600 model members");
            need(stat.size==pin.bytes,"Qwen4 model member size differs");bytes=Math.addExact(bytes,pin.bytes);
        }
        need(bytes==Qwen4CompactV2Pins.TOTAL_BYTES,"Qwen4 model total differs");
        for(Map.Entry<String,Set<String>> row:names.entrySet()){
            File dir=new File(bundle,row.getKey());scope.dir(dir,true);
            need(new HashSet<String>(Arrays.asList(scope.ops.list(dir))).equals(row.getValue()),"partial or extra Qwen4 model member");
        }
    }
    private static void need(boolean value,String reason)throws IOException{if(!value)throw new IOException(reason);}
}
