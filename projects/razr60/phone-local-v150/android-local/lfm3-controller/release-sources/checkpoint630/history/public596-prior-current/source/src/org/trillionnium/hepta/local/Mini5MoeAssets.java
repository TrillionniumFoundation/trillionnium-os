package org.trillionnium.hepta.local;

import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Closed private text-bundle layout. Native still hashes every held model FD. */
final class Mini5MoeAssets {
    private Mini5MoeAssets() {}
    static void requireBundleLayout(File directory)throws Exception{
        directory(directory);Set<String> direct=new HashSet<String>(),experts=new HashSet<String>();
        for(Mini5MoePins.FilePin pin:Mini5MoePins.modelFiles()){
            File file=new File(directory,pin.path);need(file.equals(file.getCanonicalFile()),"private model path alias refused");
            StructStat stat=Os.lstat(file.getPath());
            need(OsConstants.S_ISREG(stat.st_mode)&&stat.st_nlink==1&&stat.st_size==pin.bytes
                    &&stat.st_uid==android.os.Process.myUid()&&(stat.st_mode&0777)==0600,
                    "private Mobi model member type, size, UID or mode differs");
            if(pin.path.startsWith("experts-htp-tiled/"))experts.add(pin.path.substring("experts-htp-tiled/".length()));else direct.add(pin.path);
        }
        direct.add("experts-htp-tiled");File expertDirectory=new File(directory,"experts-htp-tiled");directory(expertDirectory);
        String[] names=directory.list(),layers=expertDirectory.list();need(names!=null&&layers!=null
                &&new HashSet<String>(Arrays.asList(names)).equals(direct)&&new HashSet<String>(Arrays.asList(layers)).equals(experts),
                "private Mobi text bundle must contain exactly the pinned 29-member complete text bundle");
    }
    private static void directory(File path)throws Exception{
        need(path.equals(path.getCanonicalFile()),"private directory alias refused");StructStat st=Os.lstat(path.getPath());
        need(OsConstants.S_ISDIR(st.st_mode)&&st.st_uid==android.os.Process.myUid()&&(st.st_mode&0777)==0700,
                "private App-owned 0700 directory required");
    }
    private static void need(boolean ok,String reason)throws IOException{if(!ok)throw new IOException(reason);}
}
