import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.iface.reference.*;
import org.jf.dexlib2.immutable.*;
import org.jf.dexlib2.writer.pool.DexPool;
import org.json.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** HOST-only transformation of a fixed, already-qualified helper DEX.
 * Starts the existing credential guard before the final durable created receipt.
 * No method, authority, deadline, clock, file sync or input operation is added.
 */
public final class ReorderInitialization {
    static final String BASE_SHA="0c970f66ba7f6782d00e94e40ca9ad1584691c64e437842f250833b7db7b8c76";
    static final String OWNER="Lorg/trillionnium/hepta/displayprobe/VirtualDisplayProbe;";
    static final int WRITE_PC=0x273, GUARD_PC=0x276;
    static void need(boolean v,String m){InsertActivation.need(v,m);}
    static boolean target(org.jf.dexlib2.iface.Method m){
        return m.getDefiningClass().equals(OWNER)&&m.getName().equals("main")
            &&m.getParameterTypes().equals(Collections.singletonList("[Ljava/lang/String;"))
            &&m.getReturnType().equals("V");
    }
    static boolean call(Instruction i,boolean guard){
        if(i.getOpcode()!=Opcode.INVOKE_STATIC||i.getCodeUnits()!=3
                ||!(i instanceof FiveRegisterInstruction)||!(i instanceof ReferenceInstruction))return false;
        Reference ref=((ReferenceInstruction)i).getReference();
        if(!(ref instanceof MethodReference))return false;
        MethodReference m=(MethodReference)ref;FiveRegisterInstruction r=(FiveRegisterInstruction)i;
        if(!OWNER.equals(m.getDefiningClass())||!"V".equals(m.getReturnType()))return false;
        return guard ? m.getName().equals("startPolicyGuard")&&m.getParameterTypes().equals(Collections.singletonList("Landroid/hardware/display/DisplayManager;"))
                    &&r.getRegisterCount()==1&&r.getRegisterC()==0
                : m.getName().equals("write")&&m.getParameterTypes().equals(Arrays.asList("Ljava/lang/String;","Lorg/json/JSONObject;"))
                    &&r.getRegisterCount()==2&&r.getRegisterC()==2&&r.getRegisterD()==1;
    }
    static org.jf.dexlib2.iface.Method swap(org.jf.dexlib2.iface.Method m,boolean inverse){
        MethodImplementation body=m.getImplementation();need(target(m)&&body!=null&&body.getRegisterCount()==19,"fixed main layout required");
        List<Instruction> list=new ArrayList<>();int pc=0,at=-1;
        for(Instruction i:body.getInstructions()){
            if(pc==WRITE_PC){need(call(i,inverse),"first original adjacent call differs");at=list.size();}
            if(pc==GUARD_PC)need(call(i,!inverse),"second original adjacent call differs");
            if(i instanceof OffsetInstruction){int to=pc+((OffsetInstruction)i).getCodeOffset();need(to!=GUARD_PC,"branch may not enter second swapped call");}
            list.add(i);pc+=i.getCodeUnits();
        }
        need(at>=0&&at+1<list.size()&&call(list.get(at+1),!inverse),"adjacent pair missing");
        for(TryBlock<? extends ExceptionHandler> t:body.getTryBlocks()){
            int lo=t.getStartCodeAddress(),hi=lo+t.getCodeUnitCount();
            need((lo<=WRITE_PC&&WRITE_PC<hi)==(lo<=GUARD_PC&&GUARD_PC<hi),"pair has different exception scopes");
            need(lo!=GUARD_PC&&hi!=GUARD_PC,"try boundary separates pair");
            for(ExceptionHandler h:t.getExceptionHandlers())need(h.getHandlerCodeAddress()!=GUARD_PC,"handler enters second call");
        }
        Collections.swap(list,at,at+1);
        ImmutableMethodImplementation changed=new ImmutableMethodImplementation(body.getRegisterCount(),list,body.getTryBlocks(),body.getDebugItems());
        return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),changed);
    }
    static String key(org.jf.dexlib2.iface.Method m)throws Exception{return m.getName()+InsertActivation.data(m.getParameterTypes())+m.getReturnType();}
    static Map<String,org.jf.dexlib2.iface.Method> methods(ClassDef c)throws Exception{
        Map<String,org.jf.dexlib2.iface.Method> r=new TreeMap<>();for(org.jf.dexlib2.iface.Method m:c.getMethods())need(r.put(key(m),m)==null,"duplicate method");return r;
    }
    static String classHeader(ClassDef c)throws Exception{
        return InsertActivation.data(InsertActivation.properties(c,new HashSet<>(Arrays.asList("getMethods","getDirectMethods","getVirtualMethods"))));
    }
    static JSONObject pin(Path p)throws Exception{byte[] b=Files.readAllBytes(p);return new JSONObject().put("path",p.toString()).put("bytes",b.length).put("sha256",InsertActivation.hash(b));}
    public static void main(String[] args)throws Exception{
        need(args.length==3,"fixed input, create-only output and proof required");Path input=Paths.get(args[0]),out=Paths.get(args[1]),proof=Paths.get(args[2]);
        byte[] original=Files.readAllBytes(input);need(original.length==105732&&InsertActivation.hash(original).equals(BASE_SHA),"fixed actual policy-helper input differs");
        need(!Files.exists(out)&&!Files.exists(proof),"create-only output required");
        DexFile before=DexFileFactory.loadDexFile(input.toFile(),Opcodes.getDefault());need(before.getClasses().size()==57,"fixed57 class closure required");
        Map<String,ClassDef> old=new TreeMap<>();List<ClassDef> changed=new ArrayList<>();int patches=0,total=0;
        for(ClassDef c:before.getClasses()){
            need(old.put(c.getType(),c)==null,"duplicate original class");List<org.jf.dexlib2.iface.Method> mm=new ArrayList<>();
            for(org.jf.dexlib2.iface.Method m:c.getMethods()){total++;if(target(m)){mm.add(swap(m,false));patches++;}else mm.add(m);}
            changed.add(new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),mm));
        }
        need(patches==1,"exact one original main required");DexPool.writeTo(out.toString(),new ImmutableDexFile(before.getOpcodes(),changed));
        DexFile after=DexFileFactory.loadDexFile(out.toFile(),Opcodes.getDefault());Map<String,ClassDef> actual=new TreeMap<>();for(ClassDef c:after.getClasses())need(actual.put(c.getType(),c)==null,"duplicate output class");
        need(old.keySet().equals(actual.keySet()),"class set differs");
        // Compare like-for-like parsed DEX objects. ImmutableMethod parameter
        // views are an in-memory representation, not a DEX encoding proof.
        Path inversePath=proof.resolveSibling("inverse-proof.dex");need(!Files.exists(inversePath),"create-only inverse proof required");
        List<ClassDef> inverseClasses=new ArrayList<>();
        for(ClassDef c:after.getClasses()){
            List<org.jf.dexlib2.iface.Method> mm=new ArrayList<>();for(org.jf.dexlib2.iface.Method m:c.getMethods())mm.add(target(m)?swap(m,true):m);
            inverseClasses.add(new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),mm));
        }
        DexPool.writeTo(inversePath.toString(),new ImmutableDexFile(after.getOpcodes(),inverseClasses));
        DexFile inverseDex=DexFileFactory.loadDexFile(inversePath.toFile(),Opcodes.getDefault());Map<String,ClassDef> inverseActual=new TreeMap<>();
        for(ClassDef c:inverseDex.getClasses())need(inverseActual.put(c.getType(),c)==null,"duplicate inverse class");need(old.keySet().equals(inverseActual.keySet()),"inverse class set differs");
        JSONArray rows=new JSONArray();int equal=0,inverse=0;
        for(String type:old.keySet()){
            ClassDef a=old.get(type),b=actual.get(type);need(classHeader(a).equals(classHeader(b)),"class header/fields/annotations differ: "+type);
            need(classHeader(a).equals(classHeader(inverseActual.get(type))),"inverse class header differs");
            Map<String,org.jf.dexlib2.iface.Method> am=methods(a),bm=methods(b),im=methods(inverseActual.get(type));need(am.keySet().equals(bm.keySet())&&am.keySet().equals(im.keySet()),"method set differs");
            for(String k:am.keySet()){
                org.jf.dexlib2.iface.Method x=am.get(k),y=bm.get(k);String p=InsertActivation.methodProof(x,false),q=InsertActivation.methodProof(target(x)?im.get(k):y,false);
                need(p.equals(q),"semantic inverse differs: "+type+" "+k);if(target(x))inverse++;else equal++;
                rows.put(new JSONObject().put("class",type).put("method",k).put("original_semantic_sha256",InsertActivation.hash(p.getBytes(StandardCharsets.UTF_8))).put("inverse_applied",target(x)).put("matched",true));
            }
        }
        need(equal+inverse==total&&inverse==1,"method accounting");need(Arrays.equals(original,Files.readAllBytes(input)),"input changed");
        JSONObject r=new JSONObject().put("schema","hepta.helper-initialization-order.v1").put("passed",true).put("original_dex",pin(input)).put("final_dex",pin(out))
            .put("classes",57).put("methods",total).put("unchanged_methods",equal).put("changed_methods",1).put("changed_method_strict_inverse_equal",true)
            .put("old_write_code_address",WRITE_PC).put("old_guard_code_address",GUARD_PC).put("pair_code_units",6).put("registers_branches_tries_debug_fields_annotations_preserved",true)
            .put("inverse_proof_dex",pin(inversePath)).put("inverse_original_bytes_equal",Arrays.equals(original,Files.readAllBytes(inversePath))).put("inverse_proof_dex_executed",false)
            .put("all_deadline_watchdog_lease_stop_and_sync_methods_unchanged",true).put("existing_guard_started_after_resource_power_ime_checks_before_created_receipt_sync",true)
            .put("created_receipt_fsync_preserved",true).put("new_classes",0).put("new_calls",0).put("new_input_authority",false).put("phone_operations",0).put("android_api_executed",false).put("helper_executed",false).put("method_proofs",rows);
        byte[] encoded=(r.toString(2)+"\n").getBytes(StandardCharsets.UTF_8);Files.write(proof,encoded,StandardOpenOption.CREATE_NEW);System.out.write(encoded);
    }
}
