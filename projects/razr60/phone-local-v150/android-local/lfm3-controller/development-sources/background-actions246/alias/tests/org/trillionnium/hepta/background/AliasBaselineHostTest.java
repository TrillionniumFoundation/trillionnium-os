package org.trillionnium.hepta.background;
import java.nio.file.*;import org.json.*;
/** Executes unchanged product245 with the same authored PM adapter fixtures. */
public final class AliasBaselineHostTest {
 public static void main(String[] args)throws Exception{
  AliasPmHostTest.output=Paths.get(args[0]);Files.createDirectories(AliasPmHostTest.output);
  android.os.SystemClock.clock=()->1000L;
  for(String pkg:new String[]{"com.motorola.mobiledesktop","com.netease.cloudmusic","com.qiyi.video","com.ss.android.ugc.aweme"}){
   AliasPmHostTest.FakePM p=AliasPmHostTest.saved(Paths.get(args[1]),Paths.get(args[2]),pkg);
   AliasPmHostTest.yes(p.service().explicitChoices(5000).isEmpty(),"actual245 excludes selected alias before choice");
   AliasPmHostTest.reject("PROFILE_LAUNCH_CAPABILITY_UNAVAILABLE",p::read);
   AliasPmHostTest.yes(p.realReads==0,"actual245 never resolves alias real ActivityInfo");
  }
  System.out.println(new JSONObject().put("schema","hepta.alias-baseline245-host-regression.v1").put("passed",true)
   .put("cases",4).put("assertions",AliasPmHostTest.checks).put("framework_services_synthetic",true).put("phone_operations",0));
 }
}
