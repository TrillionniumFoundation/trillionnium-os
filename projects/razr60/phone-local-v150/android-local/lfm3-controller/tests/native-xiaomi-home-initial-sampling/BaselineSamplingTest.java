package org.trillionnium.hepta.local;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.json.*;
public final class BaselineSamplingTest {
 public static void main(String[] args)throws Exception{
  Map<String,Object> out=ObserverPipelineHost.exerciseBaselineSampling();
  Files.write(Paths.get(args[0]),(new JSONObject(out).toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
  if(!Boolean.TRUE.equals(out.get("all_pass")))throw new AssertionError("baseline must retain original WAIT");
 }
}
