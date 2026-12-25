#include "adaptive-plan.h"
#include <fstream>
#include <iostream>
#include <iterator>

int main(int argc,char **argv) {
    using namespace hepta_mini5;
    try {
        need(argc==2,"one pinned manifest path required");
        std::ifstream in(argv[1],std::ios::binary);
        need(bool(in),"original manifest missing");
        const std::string raw((std::istreambuf_iterator<char>(in)),std::istreambuf_iterator<char>());
        require_manifest(raw);const auto original=Json::parse(raw);
        Json cases=Json::array();int checks=0;
        auto negative=[&](const char *id,const auto &fn){
            bool refused=false;try{fn();}catch(const std::exception&){refused=true;}
            need(refused,id);++checks;cases.push_back({{"id",id},{"expected","refuse"},{"passed",true}});
        };
        auto manifest_negative=[&](const char *id,const auto &change){auto changed=original;change(changed);negative(id,[&]{require_manifest_json(changed);});};
        manifest_negative("trained_top16_not_top8",[](auto &j){j["model"]["expert_used_count"]=8;});
        manifest_negative("all160_experts_required",[](auto &j){j["model"]["expert_count"]=159;});
        manifest_negative("all81_entries_required",[](auto &j){j["entries"].erase(j["entries"].begin());});
        manifest_negative("duplicate_family_refused",[](auto &j){j["entries"][1]=j["entries"][0];});
        manifest_negative("leading_dense_layer_not_expert",[](auto &j){j["entries"][0]["layer"]=0;});
        manifest_negative("wrong_shape_refused",[](auto &j){j["entries"][0]["shape"][2]=256;});
        manifest_negative("ordinary_tiled_not_compact",[](auto &j){j["backend_layout"]="hexagon-tiled-v1";});
        manifest_negative("wrong_stride_refused",[](auto &j){j["entries"][0]["expert_stride"]=1572864;});
        manifest_negative("missing_checksum_shard",[](auto &j){j["hexagon_conversion"]["expert_checksums"].erase("layer_027.bin");});
        manifest_negative("missing_expert_checksum",[](auto &j){auto &a=j["hexagon_conversion"]["expert_checksums"]["layer_001.bin"]["crc32"];a.erase(a.begin());});
        manifest_negative("invalid_checksum_width",[](auto &j){j["hexagon_conversion"]["expert_checksums"]["layer_001.bin"]["crc32"][0]=UINT64_C(4294967296);});
        manifest_negative("partial_expert_materialization_refused",[](auto &j){j["hexagon_conversion"]["expert_checksums"]["layer_001.bin"]["materialized_experts"]=Json::array({0,1});});
        negative("nonblock_compact_K_refused",[&]{compact_expert_bytes(513,2048);});
        negative("empty_compact_rows_refused",[&]{compact_expert_bytes(512,0);});
        negative("runtime_without_worker_or_weights_refused",[&]{require_registered_runtime();});
        // HOST-only opaque identity tags; no fake Android backend is loaded or
        // admitted. The pure upstream layout uses these only as grouping keys.
        int identity0=0,identity1=0;
        auto h0=reinterpret_cast<ggml_backend_dev_t>(&identity0);
        auto h1=reinterpret_cast<ggml_backend_dev_t>(&identity1);
        negative("same_HTP_identity_refused",[&]{physical_layout(h0,h0);});
        negative("missing_HTP_identity_refused",[&]{physical_layout(h0,nullptr);});
        negative("missing_memory_sample_refused",[&]{plan_static(0,15913943040LL,h0,h1);});
        negative("available_exceeds_total_refused",[&]{plan_static(15913943041LL,15913943040LL,h0,h1);});
        auto layout=physical_layout(h0,h1);
        need(compact_expert_bytes(2048,512)==450560 && compact_expert_bytes(512,2048)==450560,"real compact geometry");
        need(layout.layer_bytes.size()==27 && layout.layer_bytes.count(0)==0 && layout.groups.size()==6,"dense layer excluded");
        checks+=2;
        Json plans=Json::array();
        for(int available_mib:{5120,6144,6656,8192,10240,12288}) {
            const bool expected=available_mib>=6656;bool admitted=false;Json row={{"available_mib",available_mib},{"expected_admitted",expected}};
            try{auto plan=plan_static(int64_t(available_mib)*mib,15913943040LL,h0,h1);row["plan"]=json(plan);row["canonical"]=row["plan"].dump()+"\n";admitted=true;}
            catch(const std::exception &e){row["error"]=e.what();}
            need(admitted==expected,"static RAM scenario admission differs");row["admitted"]=admitted;plans.push_back(row);++checks;
        }
        need(plans.back().at("plan").at("total_slots")==160 && plans.back().at("plan").at("prefetch_slots")==0,
             "fullresident160 must not retain partial-window prefetch");++checks;
        Json result={{"schema","hepta.minicpm5-moe15b.native-planner-host.v1"},{"passed",true},{"checks",checks},
          {"negative_cases",cases},{"plans",plans},{"compact_family_bytes",450560},{"physical_groups",6},{"slot_bytes",layout.slot_bytes},
          {"bank_bytes",layout.bank_bytes(160)},{"upstream_planner_executed",true},{"upstream_planner_modified",false},
          {"authored_backend_identity_for_layout_only",true},{"static_ram_scenarios",true},{"model_loaded",false},
          {"phone_operations",0},{"hardware_execution_verified",false},{"actual_peak_memory_measured",false},
          {"descriptor",{{"model_id",model_id},{"arch",model_arch},{"model_revision",model_revision},
            {"source_commit",source_commit},{"model_directory",model_directory},{"worker",worker_name},
            {"worker_argument",worker_argument},{"control_schema",control_schema},{"request_schema",request_schema},
            {"terminal_schema",terminal_schema},{"plan_schema",plan_schema},{"worker_artifact_bound",false},
            {"base_sha256",base_sha256},{"manifest_sha256",manifest_sha256},{"base_bytes",base_file_bytes},
            {"dense_bytes",resident_dense_bytes},{"context_tokens",context_tokens},{"expert_count",expert_count},
            {"trained_top_k",trained_top_k},{"attention_layers",attention_layers},{"routed_layers",routed_layers},
            {"model_required_bytes",model_required_bytes}}}};
        std::cout<<result.dump(2)<<"\n";return 0;
    }catch(const std::exception &e){std::cerr<<e.what()<<"\n";return 1;}
}
