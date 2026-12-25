#pragma once
#include "adaptive-plan.h"
#include "ggml-backend.h"
#include "gguf.h"
#include <fstream>
#include <memory>
#include <sstream>

namespace hepta_mini5 {
struct KernelMemory { int64_t available=0,total=0; };
inline KernelMemory fresh_kernel_memory() {
    std::ifstream input("/proc/meminfo",std::ios::binary);
    need(input.good(),"fresh kernel memory evidence unavailable");
    std::array<char,65537> bytes{};input.read(bytes.data(),bytes.size());
    const auto count=input.gcount();
    need(count>0&&count<=65536&&(input.eof()||input.good()),"bounded complete kernel memory evidence required");
    std::istringstream stream(std::string(bytes.data(),size_t(count)));
    std::string line;KernelMemory out;bool total=false,available=false;
    while(std::getline(stream,line)) {
        if(line.rfind("MemTotal:",0)!=0&&line.rfind("MemAvailable:",0)!=0)continue;
        std::istringstream row(line);std::string key,value,unit,extra;row>>key>>value>>unit;
        need(!value.empty()&&unit=="kB"&&!(row>>extra),"exact kernel memory units required");
        uint64_t n=0;for(char ch:value){need(ch>='0'&&ch<='9'&&n<=((1ULL<<30)-unsigned(ch-'0'))/10,"kernel memory integer range");n=n*10+unsigned(ch-'0');}
        need(n>0&&n<=(1ULL<<30),"bounded positive kernel memory required");
        if(key=="MemTotal:"){need(!total,"duplicate MemTotal");total=true;out.total=int64_t(n*1024);}
        else{need(!available,"duplicate MemAvailable");available=true;out.available=int64_t(n*1024);}
    }
    need(total&&available&&out.available<=out.total,"complete actual kernel memory pair required");return out;
}
inline void gguf_u32(const gguf_context * g,const char * key,uint32_t expected) {
    const auto i=gguf_find_key(g,key);
    need(i>=0&&gguf_get_kv_type(g,i)==GGUF_TYPE_UINT32&&gguf_get_val_u32(g,i)==expected,
         "fixed Mini5 integer metadata differs");
}
inline void gguf_string(const gguf_context * g,const char * key,const char * expected) {
    const auto i=gguf_find_key(g,key);
    need(i>=0&&gguf_get_kv_type(g,i)==GGUF_TYPE_STRING&&std::string(gguf_get_val_str(g,i))==expected,
         "fixed Mini5 string metadata differs");
}
inline int64_t admitted_resident_dense_bytes(const std::string & path) {
    const gguf_init_params params{true,nullptr};
    std::unique_ptr<gguf_context,decltype(&gguf_free)> g(gguf_init_from_file(path.c_str(),params),&gguf_free);
    need(bool(g),"admitted Mini5 GGUF metadata unavailable");
    gguf_string(g.get(),"general.architecture",model_arch);
    gguf_string(g.get(),"tokenizer.ggml.pre","minicpm5");
    gguf_u32(g.get(),"minicpm5_moe.block_count",28);
    gguf_u32(g.get(),"minicpm5_moe.leading_dense_block_count",1);
    gguf_u32(g.get(),"minicpm5_moe.embedding_length",2048);
    gguf_u32(g.get(),"minicpm5_moe.feed_forward_length",8192);
    gguf_u32(g.get(),"minicpm5_moe.expert_feed_forward_length",512);
    gguf_u32(g.get(),"minicpm5_moe.expert_count",160);
    gguf_u32(g.get(),"minicpm5_moe.expert_used_count",16);
    gguf_u32(g.get(),"minicpm5_moe.expert_shared_count",1);
    gguf_u32(g.get(),"minicpm5_moe.attention.head_count",32);
    gguf_u32(g.get(),"minicpm5_moe.attention.head_count_kv",2);
    gguf_u32(g.get(),"minicpm5_moe.attention.key_length",128);
    gguf_u32(g.get(),"minicpm5_moe.attention.value_length",128);
    gguf_u32(g.get(),"tokenizer.ggml.bos_token_id",0);
    gguf_u32(g.get(),"tokenizer.ggml.eos_token_id",1);
    const auto tokens=gguf_find_key(g.get(),"tokenizer.ggml.tokens");
    need(tokens>=0&&gguf_get_kv_type(g.get(),tokens)==GGUF_TYPE_ARRAY&&gguf_get_arr_n(g.get(),tokens)==130560,
         "complete fixed Mini5 vocabulary required");
    // The entire 986587680-byte base has already passed its held FD SHA gate.
    // Its 337 resident tensors contain no routed expert weights or draft layer.
    const auto count=gguf_get_n_tensors(g.get());need(count==337,"fixed Mini5 resident tensor count differs");
    int64_t total=0;
    for(int64_t i=0;i<count;++i) {
        const std::string name=gguf_get_tensor_name(g.get(),i);
        need(name.find("_exps.")==std::string::npos&&name.find("nextn")==std::string::npos,
             "routed expert or draft tensor appeared in resident base");
        const auto bytes=gguf_get_tensor_size(g.get(),i);
        need(bytes>0&&bytes<=uint64_t(resident_dense_bytes-total),"resident tensor byte range differs");total+=int64_t(bytes);
    }
    need(total==resident_dense_bytes,"fixed full resident tensor bytes differ");return total;
}

// Exercise the actual pinned backend, including its DSP compact capability bit.
// These are no-allocation tensor descriptors; no model or fake registry is used.
inline void require_runtime_geometry(ggml_backend_reg_t htp,ggml_backend_dev_t h0,ggml_backend_dev_t h1) {
    using arch_fn=int(*)(ggml_backend_reg_t);using dma_fn=bool(*)(ggml_backend_reg_t);
    using alloc_fn=ggml_backend_buffer_type_t(*)(size_t);
    using pack_fn=size_t(*)(void *,const void *,int,int64_t,int64_t);
    using mark_fn=bool(*)(ggml_backend_buffer_type_t,ggml_tensor *);
    using unmark_fn=void(*)(ggml_backend_buffer_type_t,ggml_tensor *);
    auto arch=reinterpret_cast<arch_fn>(ggml_backend_reg_get_proc_address(htp,"ggml_backend_hexagon_get_arch"));
    auto dma=reinterpret_cast<dma_fn>(ggml_backend_reg_get_proc_address(htp,"ggml_backend_hexagon_has_dma64"));
    auto alloc=reinterpret_cast<alloc_fn>(ggml_backend_reg_get_proc_address(htp,"ggml_backend_dev_buffer_type_alloc_only"));
    auto pack=reinterpret_cast<pack_fn>(ggml_backend_reg_get_proc_address(htp,"ggml_backend_pack_moe_expert_compact"));
    auto mark=reinterpret_cast<mark_fn>(ggml_backend_reg_get_proc_address(htp,"ggml_backend_mark_moe_expert_compact"));
    auto unmark=reinterpret_cast<unmark_fn>(ggml_backend_reg_get_proc_address(htp,"ggml_backend_unmark_moe_expert_compact"));
    need(arch&&dma&&alloc&&pack&&mark&&unmark&&arch(htp)==79&&!dma(htp),"fixed v79 compact API required");
    const ggml_init_params p{8*ggml_tensor_overhead()+4096,nullptr,true};
    std::unique_ptr<ggml_context,decltype(&ggml_free)> ctx(ggml_init(p),&ggml_free);
    need(bool(ctx),"compact descriptor context unavailable");
    const ggml_backend_dev_t devices[]={h0,h1};
    for(size_t d=0;d<2;++d) {
        auto buft=alloc(d);
        need(buft&&ggml_backend_buft_get_device(buft)==devices[d]&&ggml_backend_buft_get_alignment(buft)==tensor_alignment,
             "actual alloc-only session or tensor alignment differs");
        for(int family=0;family<2;++family) {
            const int64_t ne0=family?512:2048,ne1=family?2048:512;
            auto * t=ggml_new_tensor_3d(ctx.get(),GGML_TYPE_Q3_K,ne0,ne1,160);
            need(t&&t->data==nullptr&&t->buffer==nullptr&&pack(nullptr,nullptr,int(GGML_TYPE_Q3_K),ne0,ne1)==expert_bytes,
                 "runtime compact expert geometry differs");
            // mark also requires the real DSP compact-Q3K capability for this
            // actual alloc-only session and all of its peer sessions.
            need(mark(buft,t),"actual DSP compact Q3_K capability unavailable");
            const size_t allocated=ggml_backend_buft_get_alloc_size(buft,t);
            unmark(buft,t);
            need(allocated==size_t(expert_bytes)*160,"runtime complete expert-bank allocation differs");
        }
    }
    (void)physical_layout(h0,h1);
}
inline Json runtime_plan_json(const StaticPlan & p) {
    auto j=json(p);j["schema"]="hepta.minicpm5-moe15b.runtime-memory-plan.v1";
    j["static_available_ram_scenario"]=false;
    j["runtime_geometry_probed_on_phone"]=true;
    j["whole_model_sha256_verified"]=true;
    // The App independently hashes its installed worker before Process.start.
    // Native plan never claims to have independently hashed its own executable.
    j["worker_artifact_bound"]=false;
    return j;
}
}
