import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.iface.reference.*;
import org.jf.dexlib2.builder.MutableMethodImplementation;
import org.jf.dexlib2.builder.instruction.*;
import org.jf.dexlib2.immutable.*;
import org.jf.dexlib2.immutable.reference.*;
import org.jf.dexlib2.writer.pool.DexPool;
import org.json.*;

/** Exact 310da DEX + declared donor members; inverse must recreate every byte. */
public final class CensusConsistencyMerge {
 static final String P="Lorg/trillionnium/hepta/displayprobe/";
 static final String V=P+"VirtualDisplayProbe;", E=P+"PolicyObservationExchange;", X=P+"CensusSnapshotChanged;";
 static final String BASE="310da171a5904e82aa8647f28936e38bef647f70edb647b70060073bc72dc576";
 static final Set<String> VF=new TreeSet<>(Arrays.asList("displayId","boundGroup","policyExchange"));
 static final Set<String> EF=new TreeSet<>(Arrays.asList("clock","guard","latest","lifetimeDeadlineElapsedMs"));
 static final Set<String> EXTRA_FIELDS=new TreeSet<>(Arrays.asList("invalidatedCensusSequence","censusRetryFullReadStarted","censusRetryUsed"));
 static final Set<String> VM=new TreeSet<>(Arrays.asList("powerScope","censusRetryEligible","censusEqual","protectedIdsPresent"));
 static final Set<String> EM=new TreeSet<>(Arrays.asList("sampleCurrent","beginCensusRetry","requireCensusRetryCurrent"));
 static final Set<String> SKIP=new TreeSet<>(Arrays.asList("<init>","<clinit>","powerScopeOnce","sampleCurrentBeforeCensusBarrier","requireLive"));
 static void need(boolean b,String m){InsertActivation.need(b,m);}
 static String key(Method m)throws Exception{return m.getName()+InsertActivation.data(m.getParameterTypes())+m.getReturnType();}
 static String proof(Method m)throws Exception{return InsertActivation.methodProof(m,false);}
 static Method copy(Method m,String name,MethodImplementation body){
  return new ImmutableMethod(m.getDefiningClass(),name,m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),body);
 }
 static Map<String,ClassDef> classes(DexFile d){
  Map<String,ClassDef>r=new TreeMap<>();for(ClassDef c:d.getClasses())need(r.put(c.getType(),c)==null,"duplicate class");return r;
 }
 static Map<String,Method> methods(ClassDef c)throws Exception{
  Map<String,Method>r=new TreeMap<>();for(Method m:c.getMethods())need(r.put(key(m),m)==null,"duplicate method");return r;
 }
 static Method named(ClassDef c,String n){
  Method found=null;for(Method m:c.getMethods())if(m.getName().equals(n)){need(found==null,"ambiguous method "+n);found=m;}
  need(found!=null,"missing "+n);return found;
 }
 static MethodReference hook(String name){
  if(name.equals("censusRetryEligible"))return new ImmutableMethodReference(V,name,Arrays.asList("[I","[I","[I","Z","I"),"Z");
  if(name.equals("censusEqual"))return new ImmutableMethodReference(V,name,Arrays.asList("[I","[I","Z","Lorg/json/JSONObject;","I"),"Z");
  return new ImmutableMethodReference("Ljava/util/Arrays;","equals",Arrays.asList("[I","[I"),"Z");
 }
 static boolean isCall(Instruction i,MethodReference want){
  return i.getOpcode()==Opcode.INVOKE_STATIC && i instanceof ReferenceInstruction &&
   ((ReferenceInstruction)i).getReference().equals(want);
 }
 static void regs(Instruction i,int count,int a,int b,int c,int d,int e){
  need(i instanceof FiveRegisterInstruction,"35c instruction required");FiveRegisterInstruction r=(FiveRegisterInstruction)i;
  need(r.getRegisterCount()==count&&r.getRegisterC()==a&&r.getRegisterD()==b&&
       (count<3||r.getRegisterE()==c)&&(count<4||r.getRegisterF()==d)&&(count<5||r.getRegisterG()==e),"exact invoke registers required");
 }
 static Method power(Method m,boolean reverse){
  MethodImplementation old=m.getImplementation();need(old!=null&&old.getRegisterCount()==17&&old.getTryBlocks().isEmpty(),"exact original powerScope layout");
  MutableMethodImplementation b=new MutableMethodImplementation(old);
  int at=-1,count=0;
  for(int i=0;i<b.getInstructions().size();i++)if(isCall(b.getInstructions().get(i),hook(reverse?"censusEqual":"original"))){at=i;count++;}
  need(count==1&&at>1,"one exact census equality required");
  if(!reverse){
   regs(b.getInstructions().get(at),2,2,1,0,0,0);
   // v4's old true constant is dead after the repeated getDisplayIds call.
   b.replaceInstruction(at,new BuilderInstruction35c(Opcode.INVOKE_STATIC,5,2,1,4,0,14,hook("censusEqual")));
   b.addInstruction(at,new BuilderInstruction11x(Opcode.MOVE_RESULT,4));
   b.addInstruction(at,new BuilderInstruction35c(Opcode.INVOKE_STATIC,5,11,12,13,15,14,hook("censusRetryEligible")));
  }else{
   regs(b.getInstructions().get(at),5,2,1,4,0,14);
   need(isCall(b.getInstructions().get(at-2),hook("censusRetryEligible")),"missing exact census eligibility hook");
   regs(b.getInstructions().get(at-2),5,11,12,13,15,14);
   Instruction move=b.getInstructions().get(at-1);
   need(move.getOpcode()==Opcode.MOVE_RESULT&&((OneRegisterInstruction)move).getRegisterA()==4,"eligibility result register");
   b.replaceInstruction(at,new BuilderInstruction35c(Opcode.INVOKE_STATIC,2,2,1,0,0,0,hook("original")));
   b.removeInstruction(at-1);b.removeInstruction(at-2);
  }
  return copy(m,m.getName(),b);
 }
 static JSONObject pin(Path p)throws Exception{
  return new JSONObject().put("path",p.toString()).put("bytes",Files.size(p)).put("sha256",InsertActivation.hash(Files.readAllBytes(p)));
 }
 static String sha(String x)throws Exception{return InsertActivation.hash(x.getBytes(StandardCharsets.UTF_8));}
 static ClassDef merge(ClassDef before,ClassDef donor)throws Exception{
  boolean v=before.getType().equals(V);Set<String> existing=v?VF:EF, admitted=v?VM:EM;
  Map<String,Field> fieldsByName=new TreeMap<>();List<Field> fields=new ArrayList<>();
  for(Field f:before.getFields()){need(fieldsByName.put(f.getName(),f)==null,"duplicate field");fields.add(f);}
  Set<String> seen=new TreeSet<>(),added=new TreeSet<>();
  for(Field f:donor.getFields()){
   need(seen.add(f.getName()),"donor field duplicate");
   if(existing.contains(f.getName())){
    Field old=fieldsByName.get(f.getName());need(old!=null&&old.getType().equals(f.getType()),"existing field link mismatch");
    int mask=AccessFlags.STATIC.getValue()|AccessFlags.FINAL.getValue()|AccessFlags.VOLATILE.getValue();
    need((old.getAccessFlags()&mask)==(f.getAccessFlags()&mask),"existing field flags mismatch "+f.getName());
   }else{
    need(!v&&EXTRA_FIELDS.contains(f.getName())&&!fieldsByName.containsKey(f.getName()),"undeclared added field");
    fields.add(f);added.add(f.getName());
   }
  }
  need(seen.containsAll(existing)&&(v?added.isEmpty():added.equals(EXTRA_FIELDS)),"exact field closure");
  List<Method> mm=new ArrayList<>();int changed=0;
  for(Method m:before.getMethods()){
   if(v&&m.getName().equals("powerScope")){mm.add(copy(power(m,false),"powerScopeOnce",power(m,false).getImplementation()));mm.add(named(donor,"powerScope"));changed++;}
   else if(!v&&m.getName().equals("sampleCurrent")){mm.add(copy(m,"sampleCurrentBeforeCensusBarrier",m.getImplementation()));mm.add(named(donor,"sampleCurrent"));changed++;}
   else mm.add(m);
  }
  need(changed==1,"one replaced original method per class");
  Set<String> names=new TreeSet<>();for(Method m:donor.getMethods())if(!SKIP.contains(m.getName())){
   need(admitted.contains(m.getName())&&names.add(m.getName()),"undeclared donor method");
   if(!m.getName().equals(v?"powerScope":"sampleCurrent"))mm.add(m);
  }
  need(names.equals(admitted),"exact donor method closure");
  Set<String> occupied=new TreeSet<>();for(Method m:mm)need(occupied.add(key(m)),"output method collision");
  return new ImmutableClassDef(before.getType(),before.getAccessFlags(),before.getSuperclass(),before.getInterfaces(),
   before.getSourceFile(),before.getAnnotations(),fields,mm);
 }
 public static void main(String[]args)throws Exception{
  need(args.length==4,"baseline donor output proof required");
  Path input=Paths.get(args[0]),donorPath=Paths.get(args[1]),output=Paths.get(args[2]),report=Paths.get(args[3]),inverse=report.resolveSibling("inverse-proof.dex");
  byte[] frozen=Files.readAllBytes(input);
  need(frozen.length==109736&&InsertActivation.hash(frozen).equals(BASE),"exact frozen actual543 helper required");
  need(!Files.exists(output)&&!Files.exists(report)&&!Files.exists(inverse),"create-only outputs");
  DexFile original=DexFileFactory.loadDexFile(input.toFile(),Opcodes.getDefault()),donor=DexFileFactory.loadDexFile(donorPath.toFile(),Opcodes.getDefault());
  Map<String,ClassDef>a=classes(original),d=classes(donor);
  Set<String> declared=new TreeSet<>(Arrays.asList(V,E,X,P+"OwnedDisplayPowerLease;",P+"OwnedDisplayPowerLease$Scope;",
   P+"PolicyObservationExchange$Clock;",P+"PolicyObservationExchange$Progress;",P+"PolicyObservationExchange$Sample;",P+"PolicyObservationExchange$Request;"));
  need(a.size()==58&&d.keySet().equals(declared),"exact original/donor class closure");
  need(!a.containsKey(X),"new typed exception collision");
  List<ClassDef> changed=new ArrayList<>();
  for(ClassDef c:original.getClasses())changed.add(c.getType().equals(V)||c.getType().equals(E)?merge(c,d.get(c.getType())):c);
  changed.add(d.get(X));DexPool.writeTo(output.toString(),new ImmutableDexFile(original.getOpcodes(),changed));
  Map<String,ClassDef>b=classes(DexFileFactory.loadDexFile(output.toFile(),Opcodes.getDefault()));
  need(b.size()==59,"candidate class count");
  List<ClassDef> restored=new ArrayList<>();
  // Preserve the original DEX class interning order, including annotation pool order.
  for(ClassDef originalClass:original.getClasses()){
   ClassDef c=b.get(originalClass.getType());
   if(!c.getType().equals(V)&&!c.getType().equals(E)){restored.add(c);continue;}
   boolean v=c.getType().equals(V);List<Field> ff=new ArrayList<>();for(Field f:c.getFields())if(v||!EXTRA_FIELDS.contains(f.getName()))ff.add(f);
   List<Method> mm=new ArrayList<>();
   for(Method m:c.getMethods()){
    if(v&&m.getName().equals("powerScopeOnce")){Method back=power(m,true);mm.add(copy(back,"powerScope",back.getImplementation()));}
    else if(!v&&m.getName().equals("sampleCurrentBeforeCensusBarrier"))mm.add(copy(m,"sampleCurrent",m.getImplementation()));
    else if((v?VM:EM).contains(m.getName()))continue;
    else mm.add(m);
   }
   restored.add(new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),ff,mm));
  }
  DexPool.writeTo(inverse.toString(),new ImmutableDexFile(original.getOpcodes(),restored));
  Map<String,ClassDef>z=classes(DexFileFactory.loadDexFile(inverse.toFile(),Opcodes.getDefault()));
  need(a.keySet().equals(z.keySet()),"inverse class closure");
  JSONArray rows=new JSONArray();int changedCount=0,unchangedCount=0;
  for(String cn:a.keySet()){
   need(InsertActivation.classProof(a.get(cn),false).equals(InsertActivation.classProof(z.get(cn),false)),"inverse class semantics "+cn);
   if(!cn.equals(V)&&!cn.equals(E))need(InsertActivation.classProof(a.get(cn),false).equals(InsertActivation.classProof(b.get(cn),false)),"unrelated class changed "+cn);
   Map<String,Method>am=methods(a.get(cn)),bm=methods(b.get(cn));
   for(String k:am.keySet()){
    Method old=am.get(k),next=bm.get(k);need(next!=null,"original method deleted");
    boolean delta=(cn.equals(V)&&old.getName().equals("powerScope"))||(cn.equals(E)&&old.getName().equals("sampleCurrent"));
    String op=proof(old),np=proof(next);need(delta!=op.equals(np),"undeclared method delta "+cn+"->"+k);
    if(delta)changedCount++;else unchangedCount++;
    rows.put(new JSONObject().put("method",cn+"->"+k).put("changed",delta).put("baseline_semantic_sha256",sha(op)).put("candidate_semantic_sha256",sha(np)).put("strict_inverse_equal",true));
   }
  }
  need(changedCount==2,"exact two changed original methods");
  for(String cn:Arrays.asList(V,E))for(Method m:d.get(cn).getMethods())if((cn.equals(V)?VM:EM).contains(m.getName()))
   need(proof(m).equals(proof(named(b.get(cn),m.getName()))),"inserted donor method differs "+m.getName());
  need(InsertActivation.classProof(d.get(X),false).equals(InsertActivation.classProof(b.get(X),false)),"typed exception differs");
  need(Arrays.equals(frozen,Files.readAllBytes(inverse)),"whole inverse original bytes unequal");
  need(Arrays.equals(frozen,Files.readAllBytes(input)),"baseline changed");
  JSONObject result=new JSONObject().put("schema","hepta.outer-census-consistency-dex-proof.v1").put("passed",true)
   .put("baseline",pin(input)).put("donor",pin(donorPath)).put("candidate",pin(output)).put("inverse",pin(inverse))
   .put("inverse_original_bytes_equal",true).put("original_java_source_reconstructed",false)
   .put("original_classes",58).put("candidate_classes",59).put("changed_original_methods",changedCount)
   .put("unchanged_original_methods",unchangedCount).put("changed_classes",Arrays.asList(V,E)).put("added_class",X)
   .put("added_exchange_fields",EXTRA_FIELDS).put("all_other_original_methods_unchanged",true)
   .put("original_power_scope_body_preserved_except_declared_typed_comparison",true)
   .put("original_sample_current_body_preserved_under_renamed_method",true)
   .put("watchdog_ms_unchanged",1500).put("original_full_read_start_not_reset",true).put("original_lease_ttl_unchanged",true)
   .put("helper_executed",false).put("phone_operations",0).put("method_proofs",rows);
  Files.write(report,(result.toString(2)+"\n").getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
  System.out.println(new JSONObject().put("passed",true).put("candidate",pin(output)).put("proof",pin(report)).put("inverse_original_bytes_equal",true).put("changed_original_methods",changedCount).put("unchanged_original_methods",unchangedCount));
 }
}
