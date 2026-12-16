import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.iface.reference.*;
import org.jf.dexlib2.iface.debug.*;
import org.jf.dexlib2.builder.MutableMethodImplementation;
import org.jf.dexlib2.builder.instruction.BuilderInstruction35c;
import org.jf.dexlib2.immutable.*;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;
import org.jf.dexlib2.writer.pool.DexPool;
import org.json.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** HOST only: one declared insertion, followed by independent semantic postguard. */
public final class InsertActivation {
 static final String OLD="c8ed04c561d1ac6b395b2c03ad48b998da743973fc82a140519fa2de4ed61c54";
 static final String VDP="Lorg/trillionnium/hepta/displayprobe/VirtualDisplayProbe;";
 static final String BRIDGE="Lorg/trillionnium/hepta/displayprobe/OrdinaryDisplayPowerActivationBridge;";
 static void need(boolean v,String m){if(!v)throw new IllegalStateException(m);}
 static String hash(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
 static boolean selected(org.jf.dexlib2.iface.Method m){return m.getDefiningClass().equals(VDP)&&m.getName().equals("acquireScreenPower")
   &&m.getParameterTypes().equals(Collections.singletonList("Landroid/hardware/display/DisplayManager;"))&&m.getReturnType().equals("V");}
 static boolean bridge(Instruction i){if(i.getOpcode()!=Opcode.INVOKE_STATIC||!(i instanceof FiveRegisterInstruction)||!(i instanceof ReferenceInstruction))return false;
   FiveRegisterInstruction r=(FiveRegisterInstruction)i;Object ref=((ReferenceInstruction)i).getReference();if(!(ref instanceof MethodReference))return false;MethodReference m=(MethodReference)ref;
   return r.getRegisterCount()==1&&r.getRegisterC()==10&&m.getDefiningClass().equals(BRIDGE)&&m.getName().equals("activate")
      &&m.getParameterTypes().equals(Collections.singletonList("Ljava/lang/Object;"))&&m.getReturnType().equals("V");}
 static org.jf.dexlib2.iface.Method patch(org.jf.dexlib2.iface.Method m){
   MethodImplementation old=m.getImplementation();need(old!=null&&old.getRegisterCount()==11&&old.getTryBlocks().isEmpty(),"original insertion method layout differs");
   int pc=0,index=0,insert=-1,count=0;for(Instruction i:old.getInstructions()){
     if(pc==0x42){need(i.getOpcode()==Opcode.SPUT_OBJECT&&i instanceof ReferenceInstruction,"original lease-store opcode differs");
       Reference ref=((ReferenceInstruction)i).getReference();need(ref instanceof FieldReference,"lease-store ref");FieldReference f=(FieldReference)ref;
       need(f.getDefiningClass().equals(VDP)&&f.getName().equals("screenPowerLease")&&f.getType().equals("Lorg/trillionnium/hepta/displayprobe/OwnedDisplayPowerLease;"),"exact original lease assignment required");
       need(((OneRegisterInstruction)i).getRegisterA()==1&&i.getCodeUnits()==2,"lease-store register differs");insert=index+1;count++;}
     need(!bridge(i),"bridge already inserted");pc+=i.getCodeUnits();index++;}
   need(count==1&&insert>=0&&pc==0x66,"exact 102-unit original method required");
   MutableMethodImplementation changed=new MutableMethodImplementation(old);
   changed.addInstruction(insert,new BuilderInstruction35c(Opcode.INVOKE_STATIC,1,10,0,0,0,0,
       new ImmutableMethodReference(BRIDGE,"activate",Collections.singletonList("Ljava/lang/Object;"),"V")));
   return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),changed);
 }
 static void interfaces(Class<?> c,Set<Class<?>> out){if(c==null)return;for(Class<?> i:c.getInterfaces()){if(out.add(i))interfaces(i,out);}interfaces(c.getSuperclass(),out);}
 static Map<String,Object> properties(Object o,Set<String> excluded)throws Exception{
   TreeMap<String,java.lang.reflect.Method> methods=new TreeMap<String,java.lang.reflect.Method>();Set<Class<?>> is=new HashSet<Class<?>>();interfaces(o.getClass(),is);
   for(Class<?> i:is)if(i.getName().startsWith("org.jf.dexlib2.iface."))for(java.lang.reflect.Method m:i.getMethods())
     if(m.getParameterCount()==0&&(m.getName().startsWith("get")||m.getName().startsWith("is"))&&!excluded.contains(m.getName()))methods.put(m.getName(),m);
   need(!methods.isEmpty(),"unhandled DEX interface object: "+o.getClass().getName());TreeMap<String,Object> out=new TreeMap<String,Object>();
   for(Map.Entry<String,java.lang.reflect.Method> e:methods.entrySet())out.put(e.getKey(),e.getValue().invoke(o));return out;
 }
 static String data(Object o)throws Exception{
   if(o==null)return"null";if(o instanceof String||o instanceof Character)return JSONObject.quote(o.toString());
   if(o instanceof Number||o instanceof Boolean)return o.toString();if(o instanceof Enum<?>)return JSONObject.quote(((Enum<?>)o).name());
   if(o instanceof Map<?,?>){TreeMap<String,Object> map=new TreeMap<String,Object>();for(Map.Entry<?,?> e:((Map<?,?>)o).entrySet())map.put(e.getKey().toString(),e.getValue());StringBuilder b=new StringBuilder("{");boolean first=true;
     for(Map.Entry<String,Object> e:map.entrySet()){if(!first)b.append(',');first=false;b.append(JSONObject.quote(e.getKey())).append(':').append(data(e.getValue()));}return b.append('}').toString();}
   if(o instanceof Iterable<?>){List<String> values=new ArrayList<String>();for(Object v:(Iterable<?>)o)values.add(data(v));if(o instanceof Set<?>)Collections.sort(values);return"["+String.join(",",values)+"]";}
   if(o.getClass().isArray()){List<String> a=new ArrayList<String>();for(int i=0;i<java.lang.reflect.Array.getLength(o);i++)a.add(data(java.lang.reflect.Array.get(o,i)));return"["+String.join(",",a)+"]";}
   return data(properties(o,Collections.<String>emptySet()));
 }
 static int restore(int pc,boolean patched){if(!patched)return pc;need(pc<68||pc>=71,"branch/debug points inside injected call");return pc>=71?pc-3:pc;}
 static String methodProof(org.jf.dexlib2.iface.Method m,boolean patched)throws Exception{
   TreeMap<String,Object> proof=new TreeMap<String,Object>(properties(m,new HashSet<String>(Arrays.asList("getImplementation"))));MethodImplementation body=m.getImplementation();
   if(body==null){proof.put("body",null);return data(proof);}proof.put("registers",body.getRegisterCount());List<Object> instructions=new ArrayList<Object>();int pc=0,hooks=0;
   for(Instruction i:body.getInstructions()){
     if(patched&&pc==68){need(bridge(i)&&i.getCodeUnits()==3,"single exact hook required");hooks++;pc+=3;continue;}
     TreeMap<String,Object> item=new TreeMap<String,Object>(properties(i,Collections.<String>emptySet()));
     if(patched&&i instanceof OffsetInstruction){int target=pc+((OffsetInstruction)i).getCodeOffset();item.put("getCodeOffset",restore(target,true)-restore(pc,true));}
     instructions.add(item);pc+=i.getCodeUnits();}
   need(!patched||hooks==1,"hook count differs");proof.put("instructions",instructions);proof.put("code_units",pc-(patched?3:0));
   need(!patched||body.getTryBlocks().isEmpty(),"new try/catch around insertion");proof.put("tries",body.getTryBlocks());List<Object> debug=new ArrayList<Object>();
   for(DebugItem d:body.getDebugItems()){TreeMap<String,Object> row=new TreeMap<String,Object>(properties(d,Collections.<String>emptySet()));
     if(patched)row.put("getCodeAddress",restore(d.getCodeAddress(),true));debug.add(row);}proof.put("debug",debug);return data(proof);
 }
 static String classProof(ClassDef c,boolean patched)throws Exception{
   TreeMap<String,Object> proof=new TreeMap<String,Object>(properties(c,new HashSet<String>(Arrays.asList("getMethods","getDirectMethods","getVirtualMethods"))));
   TreeMap<String,String> methods=new TreeMap<String,String>();for(org.jf.dexlib2.iface.Method m:c.getMethods()){
      String key=m.getName()+data(m.getParameterTypes())+m.getReturnType();need(methods.put(key,methodProof(m,patched&&selected(m)))==null,"duplicate method");}
   proof.put("all_methods",methods);return data(proof);
 }
 public static void main(String[] args)throws Exception{
   need(args.length==4,"original, adapter, new output, report required");Path source=Paths.get(args[0]),adapter=Paths.get(args[1]),output=Paths.get(args[2]),report=Paths.get(args[3]);
   byte[] original=Files.readAllBytes(source),extra=Files.readAllBytes(adapter);need(original.length==58592&&hash(original).equals(OLD),"frozen original DEX changed");
   need(!Files.exists(output)&&!Files.exists(report),"create-only output required");DexFile before=DexFileFactory.loadDexFile(source.toFile(),Opcodes.getDefault()),add=DexFileFactory.loadDexFile(adapter.toFile(),Opcodes.getDefault());
   need(before.getClasses().size()==34,"original34 classes required");Map<String,ClassDef> oldByName=new TreeMap<String,ClassDef>();List<ClassDef> merged=new ArrayList<ClassDef>();int patched=0,totalMethods=0;
   for(ClassDef c:before.getClasses()){oldByName.put(c.getType(),c);List<org.jf.dexlib2.iface.Method> methods=new ArrayList<org.jf.dexlib2.iface.Method>();for(org.jf.dexlib2.iface.Method m:c.getMethods()){
       totalMethods++;if(selected(m)){methods.add(patch(m));patched++;}else methods.add(m);}
       merged.add(new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),methods));}
   need(patched==1&&totalMethods==150,"single insertion/150 original methods required");Set<String> newNames=new TreeSet<String>();
   for(ClassDef c:add.getClasses()){need(!oldByName.containsKey(c.getType())&&newNames.add(c.getType()),"adapter shadows original class");merged.add(c);}
   need(newNames.contains(BRIDGE),"actual bridge class missing");DexPool.writeTo(output.toString(),new ImmutableDexFile(before.getOpcodes(),merged));
   DexFile after=DexFileFactory.loadDexFile(output.toFile(),Opcodes.getDefault());Map<String,ClassDef> actual=new TreeMap<String,ClassDef>();for(ClassDef c:after.getClasses())need(actual.put(c.getType(),c)==null,"merged duplicate class");
   need(actual.size()==oldByName.size()+newNames.size(),"merged class closure");JSONArray proofRows=new JSONArray();
   for(Map.Entry<String,ClassDef> e:oldByName.entrySet()){
      String a=classProof(e.getValue(),false),b=classProof(actual.get(e.getKey()),e.getKey().equals(VDP));need(a.equals(b),"original semantic postguard differs: "+e.getKey());
      proofRows.put(new JSONObject().put("class",e.getKey()).put("original_semantic_sha256",hash(a.getBytes(StandardCharsets.UTF_8))).put("matched",true));}
   for(ClassDef c:add.getClasses())need(classProof(c,false).equals(classProof(actual.get(c.getType()),false)),"adapter class changed while merging");
   need(Arrays.equals(original,Files.readAllBytes(source))&&Arrays.equals(extra,Files.readAllBytes(adapter)),"build input changed");byte[] result=Files.readAllBytes(output);
   JSONObject r=new JSONObject().put("schema","hepta.helper-minimal-dex-insertion.v1").put("passed",true).put("original_sha256",OLD)
       .put("adapter_sha256",hash(extra)).put("result_sha256",hash(result)).put("result_bytes",result.length).put("original_classes",34).put("original_methods",150)
       .put("changed_original_methods",1).put("unchanged_original_methods",149).put("declared_insertions",1).put("insertion_old_code_address",68)
       .put("adapter_classes",newNames.size()).put("class_proofs",proofRows).put("helper_executed",false).put("android_executed",false).put("phone_operations",0)
       .put("original_java_source_reconstructed",false).put("all_original_semantics_after_removing_only_declared_call_equal",true);
   Files.write(report,(r.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);System.out.println(r.toString());
 }
}
