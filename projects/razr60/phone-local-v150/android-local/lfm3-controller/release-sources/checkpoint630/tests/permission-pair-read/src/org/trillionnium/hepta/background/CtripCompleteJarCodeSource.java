package org.trillionnium.hepta.background;
import java.io.File;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.json.*;
public final class CtripCompleteJarCodeSource {
 public static void main(String[] a)throws Exception{
  File expected=new File(a[0]).getCanonicalFile();JSONObject sources=new JSONObject();
  for(String n:new String[]{"BackgroundDisplayBroker","ProfileOwnedTask","PublicOwnGroupPhysicalReader","ProfilePermissionTransient","GeneralAppPermissionRequest","PublicOwnGroupPhysicalFence","ProfileTaskPlatform"}){
   Class<?> c=Class.forName("org.trillionnium.hepta.background."+n,false,CtripCompleteJarCodeSource.class.getClassLoader());
   File actual=new File(c.getProtectionDomain().getCodeSource().getLocation().toURI()).getCanonicalFile();
   if(!expected.equals(actual))throw new AssertionError("production class loaded outside complete JAR: "+n);
   sources.put(c.getName(),actual.getPath());
  }
  Files.write(Paths.get(a[1]),(new JSONObject().put("passed",true).put("production_overlay",false).put("sources",sources).toString(2)+"\n").getBytes(StandardCharsets.UTF_8));
  CtripPreparePairCandidateHostTest.main(Arrays.copyOfRange(a,2,a.length));
 }
}
