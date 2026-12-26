package org.trillionnium.hepta.local;

import android.content.Context;
import dalvik.system.DexClassLoader;
import java.io.*;
import java.lang.reflect.*;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;

/** Only shipped, pinned code is materialized; never a model-provided code path. */
final class LiteRt021Assets {
    static final class Module {
        final Object instance;final ClassLoader loader;
        final Method prepare,generate,cancel,close;
        Module(Object object,ClassLoader loader)throws Exception{
            instance=object;this.loader=loader;Class<?> type=object.getClass();
            prepare=type.getMethod("prepare",String.class);generate=type.getMethod("generate",String.class);
            cancel=type.getMethod("cancel");close=type.getMethod("close");
            LiteRt021Contract.require(prepare.getReturnType()==String.class&&generate.getReturnType()==String.class
                    &&close.getReturnType()==String.class&&cancel.getReturnType()==Void.TYPE,"module ABI must use Java strings");
        }
        String invoke(Method method,String json)throws Exception{
            Thread thread=Thread.currentThread();ClassLoader before=thread.getContextClassLoader();
            try{thread.setContextClassLoader(loader);return (String)(json==null?method.invoke(instance):method.invoke(instance,json));}
            catch(InvocationTargetException failure){Throwable cause=failure.getCause();if(cause instanceof Exception)throw (Exception)cause;throw new IllegalStateException(cause);}
            finally{thread.setContextClassLoader(before);}
        }
        void cancel(){
            Thread thread=Thread.currentThread();ClassLoader before=thread.getContextClassLoader();
            try{thread.setContextClassLoader(loader);cancel.invoke(instance);}catch(Exception ignored){}
            finally{thread.setContextClassLoader(before);}
        }
    }
    static Module load(Context context)throws Exception{
        LiteRt021Pins.requireBuilt();
        File root=new File(new File(LiteRt021PrivatePaths.codeCache(context),"litert021"),LiteRt021Pins.MODULE_SHA256);
        directory(root);
        for(LiteRt021Pins.Pin pin:LiteRt021Pins.FILES)materialize(context,root,pin);
        ClassLoader boot=Context.class.getClassLoader();
        LiteRt021Contract.require(boot!=context.getClassLoader(),"framework parent required for SDK isolation");
        File module=new File(root,LiteRt021Pins.MODULE);
        DexClassLoader loader=new DexClassLoader(module.getAbsolutePath(),null,new File(root,"native").getAbsolutePath(),boot);
        Class<?> entry=loader.loadClass(LiteRt021Pins.ENTRY_CLASS);
        for(String name:new String[]{LiteRt021Pins.ENTRY_CLASS,"com.google.ai.edge.litertlm.Engine","kotlin.jvm.internal.Intrinsics"})
            LiteRt021Contract.require(loader.loadClass(name).getClassLoader()==loader,"SDK dependency escaped isolated module: "+name);
        return new Module(entry.getConstructor(Context.class).newInstance(context),loader);
    }
    private static void directory(File path)throws IOException{
        if(!path.getCanonicalFile().equals(path.getAbsoluteFile()))throw new IOException("module directory is linked");
        if(!path.isDirectory()&&!path.mkdirs())throw new IOException("cannot create private module directory");
        if(!path.getCanonicalFile().equals(path.getAbsoluteFile()))throw new IOException("module directory is linked");
    }
    private static String digest(File file)throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(file)){byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)md.update(buffer,0,n);}
        StringBuilder out=new StringBuilder();for(byte b:md.digest())out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();
    }
    private static void verify(File file,LiteRt021Pins.Pin pin)throws Exception{
        LiteRt021Contract.require(file.getCanonicalFile().equals(file.getAbsoluteFile())&&file.isFile()&&file.length()==pin.bytes
                &&pin.sha256.equals(digest(file)),"shipped module payload identity differs");
    }
    private static void materialize(Context context,File root,LiteRt021Pins.Pin pin)throws Exception{
        LiteRt021Contract.require(pin.path.matches("(?:native/)?[A-Za-z0-9._-]+")&&pin.bytes>0&&pin.sha256.matches("[0-9a-f]{64}"),"closed module asset pin required");
        File file=new File(root,pin.path);directory(file.getParentFile());
        if(file.exists()){verify(file,pin);LiteRt021Contract.require(file.setReadOnly(),"module must be read-only");return;}
        File tmp=new File(file.getParentFile(),".pending-"+UUID.randomUUID().toString());
        try{
            try(FileOutputStream out=new FileOutputStream(tmp);InputStream in=context.getAssets().open("litert021/"+pin.path)){
                // Android 14+ requires read-only code before content is written.
                if(!tmp.setReadOnly())throw new IOException("cannot mark module read-only");
                byte[] buffer=new byte[65536];long total=0;int n;
                while((n=in.read(buffer))!=-1){total+=n;if(total>pin.bytes)throw new IOException("asset exceeds pinned length");out.write(buffer,0,n);}
                out.getFD().sync();if(total!=pin.bytes)throw new IOException("asset is incomplete");
            }
            verify(tmp,new LiteRt021Pins.Pin(tmp.getName(),pin.bytes,pin.sha256));
            if(file.exists()||!tmp.renameTo(file))throw new IOException("cannot publish fixed module asset");
            verify(file,pin);
        }finally{if(tmp.exists())tmp.delete();}
    }
    private LiteRt021Assets(){}
}
