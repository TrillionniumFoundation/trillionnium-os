package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.json.JSONObject;
import org.trillionnium.hepta.mobi048.StrictJson;

/** Actual profile, parser, importer-pin and pre-bootstrap entry contracts.
 * No file import, preference mutation, memory measurement or Android run occurs. */
public final class GeneralSico2BCohortQualification {
    static int cases,assertions;static final List<String> names=new ArrayList<>();
    interface Work{void run()throws Exception;}
    static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    static void reject(Work work,String why)throws Exception{
        assertions++;try{work.run();}catch(IllegalArgumentException|IllegalStateException|java.io.IOException expected){return;}
        throw new AssertionError("accepted "+why);
    }
    static void group(String name,Work work)throws Exception{work.run();cases++;names.add(name);}
    static Map<String,Object> fields(Object...v){Map<String,Object> out=new LinkedHashMap<>();for(int i=0;i<v.length;i+=2)out.put((String)v[i],v[i+1]);return out;}
    static LocalRuntimeConfig parse(byte[] raw){return LocalRuntimeConfig.fromFields(new JSONObject(new String(raw,StandardCharsets.UTF_8)).toMap());}
    static LocalRuntimeConfig two(boolean observation){return new LocalRuntimeConfig(ModelProfile.SICO_GUI_2B,"npu",8192,4,observation);}
    public static void main(String[]args)throws Exception{
        group("one_fixed_revision_and_matching_language_pins",()->{
            ModelProfile p=ModelProfile.SICO_GUI_2B;VlmResultContract.Profile v=VlmResultContract.SICO_GUI_2B;
            check(ModelProfile.named(p.id)==p&&VlmResultContract.named(p.id)==v,"closed profile lookup");
            check(p.id.equals("sico-gui-2b-q4_k_m")&&p.visual()&&p.architecture.equals("qwen35"),"independent visual profile");
            check(p.repository.equals("mradermacher/Sico-GUI-2B-GGUF")&&p.revision.equals("f71164168119b4504f46c244598cf29cc40407a0"),"fixed repository revision");
            check(p.bytes==1286904448L&&p.sha256.equals("17c2f3b6e21f91e6ed774569f4fafff2da89bd42ac83e405afb3d276b04cd5cc"),"fixed Q4_K_M language file");
            check(p.fileName.equals(v.modelFilename)&&p.bytes==v.modelBytes&&p.sha256.equals(v.modelSha256),"Java profile and native receipt expected model agree");
            check(v.projectorFilename.equals("Sico-GUI-2B.mmproj-f16.gguf")&&v.projectorBytes==668227200L
                    &&v.projectorSha256.equals("6bc03bb44991d30fb20021092429b05c2043974b4effd5c4071d7f9d5cb224f0"),"same-revision F16 projector");
            check(v.modelBytes+v.projectorBytes==1955131648L,"exact two-file total");
            reject(()->ModelProfile.named("sico-gui-2b"),"unfixed profile alias");
        });
        group("independent_storage_and_unchanged_original_4b_floor",()->{
            check(ModelProfile.SICO_GUI_2B.visualDirectory().equals("sico-gui-2b-model"),"separate private model directory");
            check(ModelProfile.SICO_GUI_4B.visualDirectory().equals("sico-gui-model"),"4B private model directory unchanged");
            check(ModelProfile.SICO_GUI_2B.minimumAvailableBytes==4831838208L,"explicit 4.5 GiB engineering prior");
            check(ModelProfile.SICO_GUI_4B.minimumAvailableBytes==(6L<<30),"original 6 GiB admission floor retained");
            check(ModelProfile.LFM3_VL_2B.minimumAvailableBytes==(4L<<30),"original LFM3VL floor retained");
            check(LocalRuntimeConfig.defaults().profile==ModelProfile.LFM3,"default model unchanged");
        });
        group("explicit_runtime_v3_tools_and_observe_roundtrip",()->{
            LocalRuntimeConfig tools=parse(RuntimeConfigTransaction.selectedVisualTools(ModelProfile.SICO_GUI_2B.id,"npu"));
            LocalRuntimeConfig observation=parse(RuntimeConfigTransaction.selectedVisualObservation(ModelProfile.SICO_GUI_2B.id,"npu"));
            check(tools.profile==ModelProfile.SICO_GUI_2B&&!tools.visualObservationOnly&&tools.expectedDevice().equals("HTP0"),"actual v3 tools roundtrip");
            check(observation.profile==ModelProfile.SICO_GUI_2B&&observation.visualObservationOnly,"actual v3 observe roundtrip");
            check(tools.generalSicoToolsConfiguration()&&!observation.generalSicoToolsConfiguration(),"explicit tools capability");
            RuntimeConfigTransaction.requireSupported(tools);RuntimeConfigTransaction.requireSupported(observation);
            reject(()->new LocalRuntimeConfig(ModelProfile.SICO_GUI_2B,"npu",8192,4),"implicit visual mode");
            reject(()->RuntimeConfigTransaction.selected(ModelProfile.SICO_GUI_2B.id,"npu"),"text selection API");
            reject(()->RuntimeConfigTransaction.selectedVisualTools(ModelProfile.SICO_GUI_2B.id,"gpu"),"vision-only fallback selection");
            reject(()->LocalRuntimeConfig.fromFields(fields("schema","hepta.local-runtime.v2","model_profile",ModelProfile.SICO_GUI_2B.id,
                    "compute","npu","context_tokens",8192,"threads",4)),"missing explicit visual schema");
            reject(()->LocalRuntimeConfig.fromFields(fields("schema","hepta.local-runtime.v3","model_profile",ModelProfile.SICO_GUI_2B.id,
                    "compute","npu","context_tokens",8192,"threads",4,"visual_mode","auto")),"automatic tools mode");
        });
        group("both_import_assets_use_original_fixed_pin_constructor",()->{
            LocalModelImportAsset model=LocalModelImportAsset.named(ModelProfile.SICO_GUI_2B.id+"/model");
            LocalModelImportAsset projector=LocalModelImportAsset.named(ModelProfile.SICO_GUI_2B.id+"/projector");
            check(!model.bundle&&!projector.bundle&&model.pin!=projector.pin,"two separate pinned file inputs");
            check(model.pin.directory.equals("sico-gui-2b-model")&&projector.pin.directory.equals(model.pin.directory),"both files use new private directory");
            check(model.pin.bytes==ModelProfile.SICO_GUI_2B.bytes&&model.pin.sha256.equals(ModelProfile.SICO_GUI_2B.sha256),"model picker carries original model pin");
            check(projector.pin.bytes==VlmResultContract.SICO_GUI_2B.projectorBytes&&projector.pin.sha256.equals(VlmResultContract.SICO_GUI_2B.projectorSha256),"projector picker carries original receipt pin");
            check(LocalModelImportFile.recoveryPin(model.id)==model.pin&&LocalModelImportFile.recoveryPin(projector.id)==projector.pin,"recovery resolves exact immutable assets");
            reject(()->LocalModelImportAsset.named(ModelProfile.SICO_GUI_2B.id+"/other"),"unlisted import member");
            reject(()->new LocalModelImportFile.Pin("test","../sico-gui-2b-model","x.gguf",1,"a".repeat(64)),"directory traversal");
            reject(()->new LocalModelImportFile.Pin("test","sico-gui-2b-model","../x.gguf",1,"a".repeat(64)),"filename traversal");
        });
        group("general_route_and_legacy_prebootstrap_rejection",()->{
            LocalRuntimeConfig tools=two(false),observation=two(true);
            check(GeneralAppSession.generalExplicitVisualToolsConfiguration(tools),"exact named-app General route");
            check(!GeneralAppSession.generalExplicitVisualToolsConfiguration(observation),"observe is not General tools");
            check(GeneralAppSession.generalMaximumTokens(tools)==256,"original output token limit");
            check(!tools.nativeCalendarToolsConfiguration()&&!tools.nativeCalendarPixelToolsConfiguration()
                    &&!tools.nativeCalendarOcrOnlyConfiguration(),"no legacy provider entry added");
            reject(()->LocalTaskController.requireLfm3VlToolsSelection(tools,"用备忘录查看",TaskAuthorization.parse("用备忘录查看"),null,null),"old controller before any bootstrap");
            TaskStartReadiness.Diagnostic d=TaskStartReadiness.manualVisualSelection(tools,"用备忘录查看",null);
            check(d!=null&&d.blocked&&d.target==TaskStartReadiness.Target.NONE&&d.nextStep.contains("通用后台任务"),"old UI explains the actual supported entry");
            check(!TaskStartReadiness.checksManualVisualSelection(observation),"observation mode retains original entry behavior");
        });
        group("exact_official_template_and_scoped_thinking_marker",()->{
            VlmResultContract.Profile p=VlmResultContract.SICO_GUI_2B;
            check(p.templateSha256.equals("273d8e0e683b885071fb17e08d71e5f2a5ddfb5309756181681de4f5a1822d80"),"2B distinct template pin");
            check(!p.templateSha256.equals(VlmResultContract.SICO_GUI_4B.templateSha256),"4B default-think difference not erased");
            String marked=GeneralSicoToolProtocol.MARKER+"root ::= \"done\"\n";
            check(VlmResultContract.generalSicoThinking(p,marked),"explicit General marker enables 2B thinking");
            check(!VlmResultContract.generalSicoThinking(p,"root ::= \"done\"\n"),"unmarked path stays closed");
            check(!VlmResultContract.generalSicoThinking(p," "+marked),"no loose marker detection");
            reject(()->VlmResultContract.generalSicoThinking(VlmResultContract.LFM3_VL_2B,marked),"foreign profile marker");
            check(VlmResultContract.sicoAssistantPrefix(true).equals("<|im_start|>assistant\n<think>\n"),"explicit open thinking prefix");
            check(VlmResultContract.sicoAssistantPrefix(false).equals("<|im_start|>assistant\n<think>\n\n</think>\n\n"),"explicit closed legacy prefix");
        });
        Map<String,Object> result=fields("schema","hepta.sico2b-cohort-contract-host-qualification.v1","passed",true,
                "cases",cases,"assertions",assertions,"case_names",names,"actual_production_contract_classes",true,
                "model_files_loaded",false,"native_worker_executed",false,"android_methods_executed",false,
                "device_peak_memory_measured",false,"minimum_available_bytes_is_engineering_prior",true,
                "phone_operations",0,"preferences_mutated",false,"model_import_performed",false);
        String json=StrictJson.write(result);if(args.length==1)Files.writeString(Path.of(args[0]),json+"\n");System.out.println(json);
    }
}
