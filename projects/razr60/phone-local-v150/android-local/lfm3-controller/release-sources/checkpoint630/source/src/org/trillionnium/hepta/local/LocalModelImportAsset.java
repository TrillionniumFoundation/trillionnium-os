package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Fixed single files and one fixed model bundle; no caller-supplied path or pin. */
final class LocalModelImportAsset {
    static final String MOBI047_BUNDLE="mobi047-35b-a3b/bundle";
    final String id,label;
    final boolean bundle;
    final LocalModelImportFile.Pin pin;
    private LocalModelImportAsset(ModelProfile model,boolean projector){
        bundle=false;
        String directory=model.visual()?model.visualDirectory():"model";
        if(projector){
            VlmResultContract.Profile visual=VlmResultContract.named(model.id);
            label=model.displayName+" · 图像投影文件";
            pin=new LocalModelImportFile.Pin(model.id+"/projector",directory,visual.projectorFilename,
                    visual.projectorBytes,visual.projectorSha256);
        }else{
            label=model.displayName+" · 模型文件";
            pin=model==ModelProfile.GEMMA4_E2B_LITERT021?LocalModelImportFile.litert021Model():
                    new LocalModelImportFile.Pin(model.id+"/model",directory,model.fileName,model.bytes,model.sha256);
        }
        id=pin.id;
    }
    private LocalModelImportAsset(){
        id=MOBI047_BUNDLE;label="MiniCPM 35B-A3B · 35B MoE 模型包 ZIP（43 个文件）";pin=null;bundle=true;
    }
    String pickerHint(){return bundle?"请选择 35B MoE 模型包 ZIP（约 17.77 GB）。内含模型与 experts-htp-tiled 文件夹；无需逐个选择。":"请选择手机中的 "+pin.filename;}
    private static final List<LocalModelImportAsset> ALL=Collections.unmodifiableList(Arrays.asList(
            new LocalModelImportAsset(ModelProfile.LFM3,false),
            new LocalModelImportAsset(ModelProfile.GEMMA4_E2B_LITERT021,false),
            new LocalModelImportAsset(ModelProfile.LFM25_8B_A1B,false),
            new LocalModelImportAsset(ModelProfile.GUI_OWL_4B,false),
            new LocalModelImportAsset(ModelProfile.GUI_OWL_4B,true),
            new LocalModelImportAsset(ModelProfile.LFM3_VL_2B,false),
            new LocalModelImportAsset(ModelProfile.LFM3_VL_2B,true),
            new LocalModelImportAsset(ModelProfile.QWEN35_4B,false),
            new LocalModelImportAsset(ModelProfile.QWEN35_4B_FRAQTL_V2,false),
            new LocalModelImportAsset(),
            new LocalModelImportAsset(ModelProfile.GEMMA4_E2B_VL,false),
            new LocalModelImportAsset(ModelProfile.GEMMA4_E2B_VL,true),
            new LocalModelImportAsset(ModelProfile.SICO_GUI_4B,false),
            new LocalModelImportAsset(ModelProfile.SICO_GUI_4B,true),
            new LocalModelImportAsset(ModelProfile.SICO_GUI_2B,false),
            new LocalModelImportAsset(ModelProfile.SICO_GUI_2B,true),
            new LocalModelImportAsset(ModelProfile.GUI_OWL_2B_Q8,false),
            new LocalModelImportAsset(ModelProfile.GUI_OWL_2B_Q8,true)));
    static List<LocalModelImportAsset> all(){return ALL;}
    static LocalModelImportAsset named(String id){
        for(LocalModelImportAsset value:ALL)if(value.id.equals(id))return value;
        throw new IllegalArgumentException("请选择支持的本地模型文件");
    }
}

