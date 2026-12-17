package org.trillionnium.hepta.local;
import java.nio.file.Path;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import org.trillionnium.hepta.mobi048.StrictJson;
/** Validates actual loaded classes and the actual complete repaired codec. */
public final class CodecNumberOrigin {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("class origin or exact coordinate conversion");}
    private static Path origin(Class<?> c)throws Exception{return Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();}
    public static void main(String[] args)throws Exception{
        check(args.length==3);
        check(origin(GeneralSicoToolProtocol.class).equals(Path.of(args[0]).toRealPath()));
        check(origin(ActionDecision.class).equals(Path.of(args[1]).toRealPath()));
        check(origin(GeneralAppVisualSemantics.class).equals(Path.of(args[1]).toRealPath()));
        check(origin(StrictJson.class).equals(Path.of(args[2]).toRealPath()));
        Method m=GeneralSicoToolProtocol.class.getDeclaredMethod("normalizedCoordinate",Object.class);m.setAccessible(true);
        Object number=StrictJson.parse("125");check(number instanceof java.math.BigDecimal);
        check(Integer.valueOf(125).equals(m.invoke(null,number)));
        boolean refused=false;try{m.invoke(null,StrictJson.parse("1.5"));}
        catch(InvocationTargetException expected){refused=expected.getCause() instanceof IllegalArgumentException;}
        check(refused);
        Map<String,Object> result=new LinkedHashMap<>();result.put("schema","hepta.sico-codec-class-origin.v1");
        result.put("passed",true);result.put("assertions",checks);result.put("actual_complete_production_codec_loaded",true);
        result.put("actual_production_StrictJson_loaded",true);result.put("phone_operations",0);
        System.out.println(StrictJson.write(result));
    }
}
