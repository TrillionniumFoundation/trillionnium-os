import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.iface.reference.*;
import org.jf.dexlib2.iface.debug.*;
import org.jf.dexlib2.iface.value.*;
import org.jf.dexlib2.builder.*;
import org.jf.dexlib2.builder.instruction.*;
import org.jf.dexlib2.immutable.*;
import org.jf.dexlib2.immutable.instruction.*;
import org.jf.dexlib2.immutable.reference.*;
import org.jf.dexlib2.writer.pool.DexPool;

/** Three declared method changes to actual fe888; all other methods conserved. */
public final class InsertPolicyRetry {
 static final String BASE_SHA="fe8881466f4f59458ea94b490493d416e9b80c991bc67a784f70bbdff048b540";
 static final String PREFIX="Lorg/trillionnium/hepta/displayprobe/";
 static final String E=PREFIX+"PolicyObservationExchange;", R=PREFIX+"PolicyObservationExchange$Request;";
 static final String P=PREFIX+"PolicyObservationExchange$Publication;", SI=PREFIX+"PolicyObservationExchange$Sink;";
 static final String CLOCK=PREFIX+"PolicyObservationExchange$Clock;";
 static final String V=PREFIX+"VirtualDisplayProbe;", S=PREFIX+"VirtualDisplayProbe$6;";
 static final String H=PREFIX+"PolicyPublicationRetry;", A=PREFIX+"PolicyPublicationRetry$Attempt;";
 static final String O=PREFIX+"PolicyPublicationRetry$Outcome;";
 static final Set<String> ADDED=new TreeSet<>(Arrays.asList(H,A,O,PREFIX+"PolicyPublicationRetry$TrackedSink;"));
 static void need(boolean ok,String why){if(!ok)throw new IllegalStateException(why);}
 static String key(Method m){return m.getName()+m.getParameterTypes().toString()+m.getReturnType();}
 static String full(MethodReference m){return m.getDefiningClass()+"->"+m.getName()+m.getParameterTypes()+m.getReturnType();}
 static Map<String,ClassDef> classes(DexFile d){Map<String,ClassDef> out=new TreeMap<>();for(ClassDef c:d.getClasses())need(out.put(c.getType(),c)==null,"duplicate class");return out;}
 static Map<String,Method> methods(ClassDef c){Map<String,Method> out=new TreeMap<>();for(Method m:c.getMethods())need(out.put(key(m),m)==null,"duplicate method");return out;}
 static String kind(Method m){
  if(m.getDefiningClass().equals(V)&&m.getName().equals("lambda$startPolicyControlAndWriter$4")&&m.getParameterTypes().equals(Arrays.asList(E))&&m.getReturnType().equals("V"))return"writer";
  if(m.getDefiningClass().equals(S)&&m.getName().equals("stageAndSync")&&m.getParameterTypes().equals(Arrays.asList(P))&&m.getReturnType().equals("V"))return"stage";
  if(m.getDefiningClass().equals(E)&&m.getName().equals("write")&&m.getParameterTypes().equals(Arrays.asList(P,SI))&&m.getReturnType().equals("Z"))return"diagnostics";
  return"";
 }
 static MethodReference mr(String owner,String name,List<String> args,String ret){return new ImmutableMethodReference(owner,name,args,ret);}
 static FieldReference retryField(){return new ImmutableFieldReference(O,"RETRY_FRESH_SAMPLE",O);}
 static int indexAt(MethodImplementation b,int address){int pc=0,i=0;for(Instruction x:b.getInstructions()){if(pc==address)return i;pc+=x.getCodeUnits();i++;}throw new IllegalStateException("instruction address absent:"+address);}
 static List<Instruction> list(MethodImplementation b){List<Instruction> out=new ArrayList<>();for(Instruction i:b.getInstructions())out.add(i);return out;}
 static boolean methodRef(Instruction i,String owner,String name,List<String> args,String ret){
  if(!(i instanceof ReferenceInstruction))return false;Reference r=((ReferenceInstruction)i).getReference();
  if(!(r instanceof MethodReference))return false;MethodReference m=(MethodReference)r;
  return m.getDefiningClass().equals(owner)&&m.getName().equals(name)&&m.getParameterTypes().equals(args)&&m.getReturnType().equals(ret);
 }
 static void invoke(Instruction i,Opcode opcode,int count,int c,int d,int e,String owner,String name,List<String> args,String ret){
  need(i.getOpcode()==opcode&&i instanceof FiveRegisterInstruction&&methodRef(i,owner,name,args,ret),"exact invocation differs:"+name);
  FiveRegisterInstruction f=(FiveRegisterInstruction)i;need(f.getRegisterCount()==count&&f.getRegisterC()==c&&(count<2||f.getRegisterD()==d)&&(count<3||f.getRegisterE()==e),"invocation registers differ:"+name);
 }
 static Method replace(Method m,MethodImplementation b){return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),b);}
 static Method patch(Method m){
  String k=kind(m);if(k.isEmpty())return m;MethodImplementation b=m.getImplementation();need(b!=null,"target body absent");
  MutableMethodImplementation changed=new MutableMethodImplementation(b);List<Instruction> old=list(b);
  if(k.equals("writer")){
   need(b.getRegisterCount()==6,"writer register count");int prepare=indexAt(b,0x16),write=indexAt(b,0x20),sleep=indexAt(b,0x59);
   invoke(old.get(prepare),Opcode.INVOKE_VIRTUAL,2,5,1,0,E,"prepare",Arrays.asList(R),P);
   invoke(old.get(write),Opcode.INVOKE_VIRTUAL,3,5,3,4,E,"write",Arrays.asList(P,SI),"Z");
   need(old.get(sleep).getOpcode()==Opcode.CONST_WIDE_16&&((OneRegisterInstruction)old.get(sleep)).getRegisterA()==3&&((WideLiteralInstruction)old.get(sleep)).getWideLiteral()==25,"original sleep anchor");
   Label backToSleep=changed.newLabelForIndex(sleep);
   changed.replaceInstruction(prepare,new BuilderInstruction35c(Opcode.INVOKE_STATIC,2,5,1,0,0,0,mr(H,"prepare",Arrays.asList(E,R),A)));
   changed.replaceInstruction(write,new BuilderInstruction35c(Opcode.INVOKE_STATIC,3,5,3,4,0,0,mr(H,"write",Arrays.asList(E,A,SI),O)));
   changed.addInstruction(write+1,new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,4));
   changed.addInstruction(write+2,new BuilderInstruction21c(Opcode.SGET_OBJECT,3,retryField()));
   changed.addInstruction(write+3,new BuilderInstruction22t(Opcode.IF_EQ,4,3,backToSleep));
  }else if(k.equals("stage")){
   need(b.getRegisterCount()==7,"sink register count");int drop=indexAt(b,0xb3);
   invoke(old.get(drop),Opcode.INVOKE_VIRTUAL,1,0,0,0,"Ljava/io/FileOutputStream;","getFD",Collections.emptyList(),"Ljava/io/FileDescriptor;");
   need(old.get(drop+1).getOpcode()==Opcode.MOVE_RESULT_OBJECT&&((OneRegisterInstruction)old.get(drop+1)).getRegisterA()==5,"getFD result register");
   invoke(old.get(drop+2),Opcode.INVOKE_VIRTUAL,1,5,0,0,"Ljava/io/FileDescriptor;","sync",Collections.emptyList(),"V");
   invoke(old.get(drop+3),Opcode.INVOKE_VIRTUAL,1,0,0,0,"Ljava/io/FileOutputStream;","close",Collections.emptyList(),"V");
   for(int i=0;i<3;i++)changed.removeInstruction(drop);
  }else{
   int count=0;
   for(int i=0;i<old.size();i++)if(old.get(i) instanceof ReferenceInstruction){
    Reference ref=((ReferenceInstruction)old.get(i)).getReference();if(!(ref instanceof StringReference))continue;
    String text=((StringReference)ref).getString(),replacement=null;
    if(text.equals("staging_and_fsync"))replacement="staging_ephemeral_response";
    if(text.equals("expired_or_stopping_after_fsync"))replacement="not_current_after_ephemeral_stage";
    if(replacement!=null){need(old.get(i).getOpcode()==Opcode.CONST_STRING,"diagnostic opcode");changed.replaceInstruction(i,new BuilderInstruction21c(Opcode.CONST_STRING,((OneRegisterInstruction)old.get(i)).getRegisterA(),new ImmutableStringReference(replacement)));count++;}
   }
   need(count==2,"exact two diagnostic strings required");
  }
  return replace(m,changed);
 }
 static int originalPc(String kind,int pc){
  if(kind.equals("writer")){need(pc<0x23||pc>=0x28,"old branch/debug/try boundary points into inserted retry branch");return pc>=0x28?pc-5:pc;}
  if(kind.equals("stage"))return pc>=0xb3?pc+7:pc;
  return pc;
 }
 static Map<String,Object> props(Object value)throws Exception{return new TreeMap<>(InsertActivation.properties(value,Collections.emptySet()));}
 static String inverseProof(Method method)throws Exception{
  String k=kind(method);need(!k.isEmpty(),"inverse target required");MethodImplementation b=method.getImplementation();
  TreeMap<String,Object> proof=new TreeMap<>(InsertActivation.properties(method,new HashSet<>(Arrays.asList("getImplementation"))));
  proof.put("registers",b.getRegisterCount());List<Object> ins=new ArrayList<>();int pc=0,branchParts=0,diagnostics=0,removedRestored=0,invokesRestored=0;
  for(Instruction actual:b.getInstructions()){
   Instruction i=actual;
   if(k.equals("writer")){
    if(pc==0x16){invoke(i,Opcode.INVOKE_STATIC,2,5,1,0,H,"prepare",Arrays.asList(E,R),A);i=new ImmutableInstruction35c(Opcode.INVOKE_VIRTUAL,2,5,1,0,0,0,mr(E,"prepare",Arrays.asList(R),P));invokesRestored++;}
    if(pc==0x20){invoke(i,Opcode.INVOKE_STATIC,3,5,3,4,H,"write",Arrays.asList(E,A,SI),O);i=new ImmutableInstruction35c(Opcode.INVOKE_VIRTUAL,3,5,3,4,0,0,mr(E,"write",Arrays.asList(P,SI),"Z"));invokesRestored++;}
    if(pc==0x23||pc==0x24||pc==0x26){
     if(pc==0x23)need(i.getOpcode()==Opcode.MOVE_RESULT_OBJECT&&((OneRegisterInstruction)i).getRegisterA()==4,"retry result register");
     if(pc==0x24)need(i.getOpcode()==Opcode.SGET_OBJECT&&((OneRegisterInstruction)i).getRegisterA()==3&&InsertActivation.data(((ReferenceInstruction)i).getReference()).equals(InsertActivation.data(retryField())),"exact typed retry enum");
     if(pc==0x26)need(i.getOpcode()==Opcode.IF_EQ&&((TwoRegisterInstruction)i).getRegisterA()==4&&((TwoRegisterInstruction)i).getRegisterB()==3&&pc+((OffsetInstruction)i).getCodeOffset()==0x5e,"retry must branch only to original 25ms sleep");
     branchParts++;pc+=i.getCodeUnits();continue;
    }
   }
   if(k.equals("stage")&&pc==0xb3){
    invoke(i,Opcode.INVOKE_VIRTUAL,1,0,0,0,"Ljava/io/FileOutputStream;","close",Collections.emptyList(),"V");
    ins.add(props(new ImmutableInstruction35c(Opcode.INVOKE_VIRTUAL,1,0,0,0,0,0,mr("Ljava/io/FileOutputStream;","getFD",Collections.emptyList(),"Ljava/io/FileDescriptor;"))));
    ins.add(props(new ImmutableInstruction11x(Opcode.MOVE_RESULT_OBJECT,5)));
    ins.add(props(new ImmutableInstruction35c(Opcode.INVOKE_VIRTUAL,1,5,0,0,0,0,mr("Ljava/io/FileDescriptor;","sync",Collections.emptyList(),"V"))));removedRestored++;
   }
   Map<String,Object> row=props(i);
   if(k.equals("diagnostics")&&i instanceof ReferenceInstruction&&((ReferenceInstruction)i).getReference() instanceof StringReference){
    String s=((StringReference)((ReferenceInstruction)i).getReference()).getString(),old=null;
    if(s.equals("staging_ephemeral_response"))old="staging_and_fsync";
    if(s.equals("not_current_after_ephemeral_stage"))old="expired_or_stopping_after_fsync";
    if(old!=null){need(i.getOpcode()==Opcode.CONST_STRING,"diagnostic const format");row.put("getReference",new ImmutableStringReference(old));diagnostics++;}
   }
   if(i instanceof OffsetInstruction){int target=pc+((OffsetInstruction)i).getCodeOffset();row.put("getCodeOffset",originalPc(k,target)-originalPc(k,pc));}
   ins.add(row);pc+=actual.getCodeUnits();
  }
  if(k.equals("writer"))need(branchParts==3&&invokesRestored==2&&pc==0x69,"only five retry code units and two invokes");
  if(k.equals("stage"))need(removedRestored==1&&pc==0xc9,"only seven sink sync code units removed");
  if(k.equals("diagnostics"))need(diagnostics==2,"only two diagnostic texts changed");
  proof.put("instructions",ins);proof.put("code_units",k.equals("writer")?pc-5:k.equals("stage")?pc+7:pc);
  List<Object> tries=new ArrayList<>();
  for(TryBlock<? extends ExceptionHandler> t:b.getTryBlocks()){
   Map<String,Object> row=props(t);int start=originalPc(k,t.getStartCodeAddress()),end=originalPc(k,t.getStartCodeAddress()+t.getCodeUnitCount());
   row.put("getStartCodeAddress",start);row.put("getCodeUnitCount",end-start);List<Object> handlers=new ArrayList<>();
   for(ExceptionHandler h:t.getExceptionHandlers()){Map<String,Object> hr=props(h);hr.put("getHandlerCodeAddress",originalPc(k,h.getHandlerCodeAddress()));handlers.add(hr);}
   row.put("getExceptionHandlers",handlers);tries.add(row);
  }
  proof.put("tries",tries);List<Object> debug=new ArrayList<>();
  for(DebugItem d:b.getDebugItems()){Map<String,Object> row=props(d);row.put("getCodeAddress",originalPc(k,d.getCodeAddress()));debug.add(row);}
  proof.put("debug",debug);return InsertActivation.data(proof);
 }
 static JSONObject pin(Path p)throws Exception{byte[] b=Files.readAllBytes(p);return new JSONObject().put("path",p.toString()).put("bytes",b.length).put("sha256",InsertActivation.hash(b));}
 static Method named(ClassDef c,String name){Method got=null;for(Method m:c.getMethods())if(m.getName().equals(name)){need(got==null,"single named method");got=m;}need(got!=null,"named method absent:"+name);return got;}
 static void getter(ClassDef c,String method,String field,String type)throws Exception{
  Method m=named(c,method);need(m.getAccessFlags()==0x1008&&m.getParameterTypes().equals(Arrays.asList(c.getType()))&&m.getReturnType().equals(type),"exact package static synthetic accessor flags/descriptor");
  List<Instruction> ins=list(m.getImplementation());need(m.getImplementation().getRegisterCount()==1&&m.getImplementation().getTryBlocks().isEmpty()&&ins.size()==2,"exact getter body");
  need(ins.get(0).getOpcode()==Opcode.IGET_OBJECT&&((TwoRegisterInstruction)ins.get(0)).getRegisterA()==0&&((TwoRegisterInstruction)ins.get(0)).getRegisterB()==0,"getter read only original field");
  need(InsertActivation.data(((ReferenceInstruction)ins.get(0)).getReference()).equals(InsertActivation.data(new ImmutableFieldReference(c.getType(),field,type))),"getter field binding");
  need(ins.get(1).getOpcode()==Opcode.RETURN_OBJECT&&((OneRegisterInstruction)ins.get(1)).getRegisterA()==0,"getter only returns original field");
 }
 static JSONArray verifyAbi(Map<String,ClassDef> base,Map<String,ClassDef> fresh)throws Exception{
  getter(base.get(E),"access$400","clock",CLOCK);getter(base.get(R),"access$200","writing","Ljava/util/concurrent/atomic/AtomicBoolean;");
  Map<String,Method> actualMethods=new TreeMap<>();Map<String,Field> actualFields=new TreeMap<>();
  for(ClassDef c:base.values()){for(Method m:c.getMethods())actualMethods.put(full(m),m);for(Field f:c.getFields())actualFields.put(f.getDefiningClass()+"->"+f.getName()+":"+f.getType(),f);}
  for(String constant:Arrays.asList("MAX_SAMPLE_AGE_MS","REQUEST_TIMEOUT_MS")){
   Field f=actualFields.get(E+"->"+constant+":J");need(f!=null&&f.getAccessFlags()==0x18&&f.getInitialValue() instanceof LongEncodedValue,"constant ABI flags/type");
   need(((LongEncodedValue)f.getInitialValue()).getValue()==(constant.equals("MAX_SAMPLE_AGE_MS")?1500:5000),"constant ABI value");
  }
  Set<String> seen=new TreeSet<>();
  for(ClassDef c:fresh.values())for(Method m:c.getMethods())if(m.getImplementation()!=null)for(Instruction i:m.getImplementation().getInstructions())if(i instanceof ReferenceInstruction){
   Reference rr=((ReferenceInstruction)i).getReference();
   if(rr instanceof MethodReference){MethodReference r=(MethodReference)rr;if(!r.getDefiningClass().startsWith(PREFIX+"PolicyObservationExchange"))continue;
    Method actual=actualMethods.get(full(r));need(actual!=null,"new adapter references absent original method:"+full(r));
    need((actual.getAccessFlags()&2)==0,"adapter directly references private original method");
    need((i.getOpcode()==Opcode.INVOKE_STATIC||i.getOpcode()==Opcode.INVOKE_STATIC_RANGE)==((actual.getAccessFlags()&8)!=0),"actual static invocation ABI");seen.add("method:"+full(r)+":flags="+actual.getAccessFlags());
   }else if(rr instanceof FieldReference){FieldReference r=(FieldReference)rr;if(!r.getDefiningClass().startsWith(PREFIX+"PolicyObservationExchange"))continue;
    String key=r.getDefiningClass()+"->"+r.getName()+":"+r.getType();Field actual=actualFields.get(key);
    need(actual!=null&&actual.getAccessFlags()==0x10,"exact package final instance field ABI:"+key);need(i.getOpcode().name().startsWith("IGET"),"adapter cannot write original fields");seen.add("field:"+key+":flags="+actual.getAccessFlags());
   }
  }
  need(seen.contains("method:"+E+"->access$400["+E+"]"+CLOCK+":flags=4104")&&seen.contains("method:"+R+"->access$200["+R+"]Ljava/util/concurrent/atomic/AtomicBoolean;:flags=4104"),"both actual fixed getters used");
  return new JSONArray(seen);
 }
 static Map<String,Integer> syncs(Map<String,ClassDef> classes){Map<String,Integer> out=new TreeMap<>();for(ClassDef c:classes.values())for(Method m:c.getMethods())if(m.getImplementation()!=null)for(Instruction i:m.getImplementation().getInstructions())if(methodRef(i,"Ljava/io/FileDescriptor;","sync",Collections.emptyList(),"V"))out.put(full(m),out.getOrDefault(full(m),0)+1);return out;}
 public static void main(String[] args)throws Exception{
  need(args.length==4,"fixed current DEX, new-only adapter DEX, absent output DEX and report required");
  Path basePath=Paths.get(args[0]),adapterPath=Paths.get(args[1]),output=Paths.get(args[2]),reportPath=Paths.get(args[3]);
  byte[] baseBytes=Files.readAllBytes(basePath),adapterBytes=Files.readAllBytes(adapterPath);
  need(baseBytes.length==101628&&InsertActivation.hash(baseBytes).equals(BASE_SHA),"only exact current fe888 DEX is allowed");
  need(!Files.exists(output)&&!Files.exists(reportPath),"create-only candidate output");
  DexFile baseFile=DexFileFactory.loadDexFile(basePath.toFile(),Opcodes.getDefault());
  Map<String,ClassDef> base=classes(baseFile),fresh=classes(DexFileFactory.loadDexFile(adapterPath.toFile(),Opcodes.getDefault()));
  need(fresh.keySet().equals(ADDED),"exact four new adapter classes, no ABI/reference shadows");
  for(String name:ADDED)need(!base.containsKey(name),"new namespace must not shadow original");
  JSONArray abi=verifyAbi(base,fresh);List<ClassDef> merged=new ArrayList<>();Set<String> targets=new TreeSet<>();int originalMethods=0;
  for(ClassDef c:base.values()){
   List<Method> ms=new ArrayList<>();for(Method m:c.getMethods()){
    originalMethods++;if(!kind(m).isEmpty())need(targets.add(kind(m)),"one target per declared kind");ms.add(patch(m));
   }
   merged.add(new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),ms));
  }
  need(targets.equals(new TreeSet<>(Arrays.asList("writer","stage","diagnostics"))),"exact three original methods required");
  merged.addAll(fresh.values());DexPool.writeTo(output.toString(),new ImmutableDexFile(baseFile.getOpcodes(),merged));
  Map<String,ClassDef> actual=classes(DexFileFactory.loadDexFile(output.toFile(),Opcodes.getDefault()));
  Set<String> expected=new TreeSet<>(base.keySet());expected.addAll(ADDED);need(actual.keySet().equals(expected),"complete final class closure");
  Set<String> headerExclude=new HashSet<>(Arrays.asList("getMethods","getDirectMethods","getVirtualMethods"));
  int unchanged=0,changed=0;JSONArray changes=new JSONArray(),classesProof=new JSONArray();
  for(ClassDef old:base.values()){
   ClassDef got=actual.get(old.getType());
   need(InsertActivation.data(InsertActivation.properties(old,headerExclude)).equals(InsertActivation.data(InsertActivation.properties(got,headerExclude))),"original class metadata/fields differ:"+old.getType());
   Map<String,Method> a=methods(old),b=methods(got);need(a.keySet().equals(b.keySet()),"original method set changed");
   for(String name:a.keySet()){
    Method before=a.get(name),after=b.get(name);String original=InsertActivation.methodProof(before,false);
    if(kind(before).isEmpty()){
     need(original.equals(InsertActivation.methodProof(after,false)),"non-target instructions/branches/tries/debug changed:"+full(before));unchanged++;
    }else{
     need(!original.equals(InsertActivation.methodProof(after,false)),"target did not change");
     need(original.equals(inverseProof(after)),"strict inverse failed:"+full(before));changed++;
     changes.put(new JSONObject().put("kind",kind(before)).put("method",full(before)).put("original_method_sha256",InsertActivation.hash(original.getBytes(StandardCharsets.UTF_8))).put("inverse_equal",true));
    }
   }
   classesProof.put(new JSONObject().put("class",old.getType()).put("header_fields_annotations_unchanged",true).put("original_methods",a.size()));
  }
  need(changed==3&&unchanged==originalMethods-3,"exact complete original method census");
  for(ClassDef c:fresh.values())need(InsertActivation.classProof(c,false).equals(InsertActivation.classProof(actual.get(c.getType()),false)),"actual adapter class changed during merge:"+c.getType());
  Map<String,Integer> oldSync=syncs(base),newSync=syncs(actual),wanted=new TreeMap<>(oldSync);
  String stage=S+"->stageAndSync["+P+"]V";need(wanted.getOrDefault(stage,0)==1,"one old instantaneous response sync");wanted.remove(stage);need(wanted.equals(newSync),"all other durable sync calls must remain exact");
  need(Arrays.equals(baseBytes,Files.readAllBytes(basePath))&&Arrays.equals(adapterBytes,Files.readAllBytes(adapterPath)),"fixed build inputs changed");
  JSONObject report=new JSONObject().put("schema","hepta.policy-ephemeral-fixed-dex-closure.v1").put("passed",true)
    .put("original_dex",pin(basePath)).put("adapter_dex",pin(adapterPath)).put("candidate_dex",pin(output))
    .put("original_classes",base.size()).put("added_classes",new JSONArray(ADDED)).put("final_classes",actual.size())
    .put("original_methods",originalMethods).put("changed_original_methods",changed).put("unchanged_original_methods",unchanged)
    .put("exact_original_class_headers_fields_annotations_preserved",true).put("exact_original_method_sets_preserved",true)
    .put("unchanged_methods_instructions_branches_tries_debug_equal",true).put("changed_methods_strict_inverse_equal",true)
    .put("method_changes",changes).put("original_class_proofs",classesProof).put("fixed_original_abi_verified",abi)
    .put("new_adapter_classes_identical_to_qualified_adapter_dex",true).put("abi_or_semantic_fixture_classes_packaged",false)
    .put("all_other_durable_sync_calls_preserved",true).put("original_sync_calls",new JSONObject(oldSync)).put("final_sync_calls",new JSONObject(newSync))
    .put("lease_activation_input_release_methods_unchanged",true).put("phone_operations",0).put("helper_executed",false)
    .put("android_api_executed",false).put("original_java_source_reconstructed",false);
  byte[] rb=(report.toString(2)+"\n").getBytes(StandardCharsets.UTF_8);Files.write(reportPath,rb,StandardOpenOption.CREATE_NEW);System.out.print(new String(rb,StandardCharsets.UTF_8));
 }
}
