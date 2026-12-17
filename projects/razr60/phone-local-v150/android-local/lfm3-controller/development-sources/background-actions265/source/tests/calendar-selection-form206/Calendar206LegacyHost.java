package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.lang.reflect.*;import java.util.*;import org.json.*;
/** Unchanged existing ordinary publication fixture; exact bb36 read-only
 * comparison as declared opaque proof, not a new phone publication. */
public final class Calendar206LegacyHost {
 public static void main(String[] a)throws Exception{
  Path actual=Paths.get(a[0]),out=Paths.get(a[1]),jar=Paths.get(a[2]);Files.createDirectories(out);
  if(!Paths.get(HeptaAccessibilityService.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar.toRealPath()))throw new AssertionError("exact JAR");
  Field u=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");u.setAccessible(true);CtripForwardBaselineHostTest.unsafe=u.get(null);
  CtripFormPublicationActualHostTest.originalDir=actual;CtripFormPublicationActualHostTest.real=CtripFormPublicationActualHostTest.read("failed-native-census.json");
  Map<String,Object> raw=CtripFormPublicationActualHostTest.real;
  CtripFormPublicationActualHostTest.proof=NativeCtripFormObservation.compare(CtripFormPublicationActualHostTest.snapshot(CtripFormPublicationActualHostTest.map(raw.get("before"))),CtripFormPublicationActualHostTest.snapshot(CtripFormPublicationActualHostTest.map(raw.get("after"))));
  CtripFormPublicationActualHostTest.candidate();
  boolean passed=true;for(Map<String,Object> row:CtripFormPublicationActualHostTest.cases)passed&=Boolean.TRUE.equals(row.get("passed"));
  CtripFormPublicationActualHostTest.Contract contract=new CtripFormPublicationActualHostTest.Contract();CtripForwardBaselineHostTest.put(contract.product,"formPublishedWatermark",contract.now());
  Object evidence=CtripForwardBaselineHostTest.call(contract.product,"captureEvidence",new Class<?>[]{long.class},1140L);
  Files.write(out.resolve("ORDINARY-CAPTURE-METADATA.json"),new JSONObject((Map<?,?>)evidence).toString(2).getBytes(StandardCharsets.UTF_8));
  JSONObject report=new JSONObject().put("passed",passed).put("cases",CtripFormPublicationActualHostTest.cases.size()).put("assertions",CtripFormPublicationActualHostTest.assertions).put("case_details",CtripFormPublicationActualHostTest.cases).put("old_fixture_source_changed",false).put("Android_IO",false).put("phone_actions",0);
  Files.write(out.resolve("RESULT.json"),(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject().put("passed",passed).put("cases",CtripFormPublicationActualHostTest.cases.size()));if(!passed)throw new AssertionError("ordinary regression");
 }
}