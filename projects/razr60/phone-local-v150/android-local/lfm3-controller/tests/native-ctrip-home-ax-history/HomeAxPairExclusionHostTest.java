package org.trillionnium.hepta.local;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

/** Exercises the CURRENT compiled CaptureIdentity.matches on detached synthetic
 * value objects. No Service constructor, observer, IPC, model or device runs. */
public final class HomeAxPairExclusionHostTest {
 static Object unsafe;
 static Object empty(Class<?> c)throws Exception{return unsafe.getClass().getMethod("allocateInstance",Class.class).invoke(unsafe,c);}
 static void put(Object o,String name,Object value)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
 static void yes(boolean x){if(!x)throw new AssertionError("pair exclusion failed");}
 public static void main(String[]args)throws Exception{
  Class<?>u=Class.forName("sun.misc.Unsafe");Field uf=u.getDeclaredField("theUnsafe");uf.setAccessible(true);unsafe=uf.get(null);
  Class<?> graphType=Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$Graph");
  Class<?> identityType=Class.forName("org.trillionnium.hepta.local.HeptaAccessibilityService$CaptureIdentity");
  Object rect=empty(Class.forName("android.graphics.Rect"));for(String n:Arrays.asList("left","top"))put(rect,n,0);put(rect,"right",1224);put(rect,"bottom",2992);
  Object b=empty(graphType);put(b,"packageName","ctrip.android.view");put(b,"displayId",90);put(b,"windowId",498);put(b,"rotation",0);put(b,"bounds",rect);put(b,"digest","B");put(b,"truncated",false);
  String gen="11111111-1111-1111-1111-111111111111";put(b,"backgroundGeneration",gen);
  ObservationStabilityGate.FrameKey aKey=new ObservationStabilityGate.FrameKey("ctrip.android.view",498,0,0,0,1224,2992,"A",false);
  ObservationStabilityGate.FrameKey bKey=new ObservationStabilityGate.FrameKey("ctrip.android.view",498,0,0,0,1224,2992,"B",false);
  Object a=empty(identityType),same=empty(identityType);
  for(Object x:Arrays.asList(a,same)){put(x,"displayId",90);put(x,"generation",gen);}
  put(a,"frame",aKey);put(same,"frame",bKey);
  Method matches=identityType.getDeclaredMethod("matches",graphType);matches.setAccessible(true);
  yes(!(Boolean)matches.invoke(a,b));yes((Boolean)matches.invoke(same,b));
  ObservationStabilityGate gate=new ObservationStabilityGate(100,10000);
  yes(gate.sample(200,aKey,true)==ObservationStabilityGate.Result.WAIT);
  yes(gate.sampleClassifiedPair(500,aKey,200,bKey,true)==ObservationStabilityGate.Result.READY);
  // The original exact NativeAxSamplePair requires previous.identity.matches(B).
  // The classified initial HOME branch requires different A/B FrameKeys.
  // These current compiled predicates are mutually exclusive; B is then sealed afresh.
  yes(!aKey.equals(bKey)&&!(Boolean)matches.invoke(a,b));
  Map<String,Object> report=new LinkedHashMap<String,Object>();report.put("schema","hepta.ctrip-home-ax-pair-exclusion-host.v1");report.put("all_pass",true);
  report.put("actual_compiled_capture_identity_matches_invoked",true);report.put("actual_compiled_stability_gate_invoked",true);report.put("synthetic_detached_value_fixture",true);
  report.put("service_constructor_or_observer_invoked",false);report.put("production_stubs",false);report.put("phone_contacted",false);report.put("runtime_scope_admission_proved",false);
  report.put("assertions",5);Files.write(Paths.get(args[0]),new JSONObject(report).toString(2).getBytes(StandardCharsets.UTF_8));System.out.println(new JSONObject(report).toString());
 }
}
