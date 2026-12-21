package org.trillionnium.hepta.local;
import android.content.Context;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.IOException;
import org.json.JSONObject;

/** Framework roots may have Android parent aliases. App-created descendants may not. */
final class LiteRt021PrivatePaths {
    static File files(Context context)throws Exception{return RuntimeConfigTransaction.contextFiles(context);}
    static File cache(Context context)throws Exception{return frameworkCache(context,false);}
    static File codeCache(Context context)throws Exception{return frameworkCache(context,true);}
    private static File frameworkCache(Context context,boolean code)throws Exception{
        Context app=context.getApplicationContext();
        File path=app==null?null:code?app.getCodeCacheDir():app.getCacheDir();
        if(path==null||!path.isAbsolute())throw new IOException("private Context cache path unavailable");
        StructStat before=Os.lstat(path.getPath());
        if(!OsConstants.S_ISDIR(before.st_mode)||before.st_uid!=android.os.Process.myUid())
            throw new IOException("private Context cache identity unavailable");
        File canonical=path.getCanonicalFile();
        StructStat resolved=Os.lstat(canonical.getPath());
        if(!sameDirectory(before,resolved)||!sameDirectory(before,Os.lstat(path.getPath()))
                ||!canonical.equals(path.getCanonicalFile())
                ||!sameDirectory(resolved,Os.lstat(canonical.getPath())))
            throw new IOException("private Context cache identity changed");
        return canonical;
    }
    private static boolean sameDirectory(StructStat a,StructStat b){
        return a.st_dev==b.st_dev&&a.st_ino==b.st_ino&&a.st_uid==b.st_uid
                &&a.st_gid==b.st_gid&&a.st_mode==b.st_mode;
    }
    /** Preserve the canonical RPC identity; only the SDK copy uses its own Context spelling. */
    static JSONObject moduleConfig(Context context,JSONObject request)throws Exception{
        Context app=context.getApplicationContext();
        if(app==null)throw new IOException("Application Context required");
        File files=files(app),cache=cache(app);
        File expected=new File(new File(files,"model"),ModelProfile.GEMMA4_E2B_LITERT021.fileName);
        if(!expected.getCanonicalFile().equals(expected.getAbsoluteFile())
                ||!expected.getPath().equals(request.getString("model_path")))
            throw new IOException("model path differs from closed canonical profile");
        File modelPath=new File(new File(app.getFilesDir(),"model"),ModelProfile.GEMMA4_E2B_LITERT021.fileName).getAbsoluteFile();
        File cachePath=new File(app.getCacheDir(),"litert021-gemma4").getAbsoluteFile();
        File expectedCache=new File(cache,"litert021-gemma4");
        if(!modelPath.getCanonicalFile().equals(expected)
                ||!cachePath.getCanonicalFile().equals(expectedCache))
            throw new IOException("fixed module child path is linked or changed");
        JSONObject copy=new JSONObject(request.toString());
        copy.put("model_path",modelPath.getPath()).put("cache_path",cachePath.getPath());
        return copy;
    }
    private LiteRt021PrivatePaths(){}
}
