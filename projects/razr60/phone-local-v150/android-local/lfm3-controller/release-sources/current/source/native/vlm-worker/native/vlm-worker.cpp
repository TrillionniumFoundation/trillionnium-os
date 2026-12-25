#define _GNU_SOURCE 1
#include "guard-io.h"
#include "admission.h"
#include "llama.h"
#include "ggml-backend.h"
#include "linked-backends.h"
#include "stage-clock.h"
#include "geniex013-selected.h"
#include "geniex013-engine.h"
#include "mtmd.h"
#include "mtmd-helper.h"
#include "common/chat.h"
#include "common/json.h"
#include <algorithm>
#include <array>
#include <atomic>
#include <cerrno>
#include <csignal>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <limits>
#include <memory>
#include <mutex>
#include <set>
#include <sstream>
#include <stdexcept>
#include <string>
#include <vector>
#include <fcntl.h>
#include <limits.h>
#include <malloc.h>
#include <poll.h>
#include <unistd.h>

// BEGIN HEPTA_MODEL_ONLY_CONTEXT_POLICY
namespace hepta_vlm_model_only {
constexpr uint32_t ordinary_context=8192,qualification_context=8192,general_context=4096;
constexpr const char *profile="gui-owl-1.5-2b-instruct-i1-q4_0-q8-projector";
constexpr const char *schema="hepta.gui-owl-model-only-context.v2";
constexpr const char *marker="# hepta.gui-owl-model-only-observation.v2\n";
constexpr const char *legacy_marker="# hepta.gui-owl-model-only-observation.v1\n";
constexpr const char *general_schema="hepta.gui-owl-general-context.v1";
constexpr const char *general_marker="# hepta.gui-owl-general-tools.v1\n";
/** Pure closed request-domain selection; no caller-supplied arbitrary capacity. */
inline bool choose(const std::string &model,const std::string &grammar,bool qualification,
                   uint32_t requested,bool output_dispatch,uint32_t &selected){
    selected=0;
    const bool marked=grammar.compare(0,std::string(marker).size(),marker)==0;
    const bool legacy_marked=grammar.compare(0,std::string(legacy_marker).size(),legacy_marker)==0;
    const bool general_marked=grammar.compare(0,std::string(general_marker).size(),general_marker)==0;
    if(!qualification){
        if(marked||legacy_marked||output_dispatch)return false;
        if(model==profile){
            if(!general_marked||requested!=general_context)return false;
            selected=general_context;return true;
        }
        if(general_marked||requested!=ordinary_context)return false;
        selected=ordinary_context;return true;
    }
    if(model!=profile||!marked||requested!=qualification_context||output_dispatch)return false;
    selected=qualification_context;return true;
}
/** A retained task may not switch ordinary/qualification context between requests. */
inline bool same_task_context(uint32_t first_context,bool first_qualification,
                              uint32_t current_context,bool current_qualification){
    return (first_context==ordinary_context||first_context==qualification_context
            ||(first_context==general_context&&!first_qualification))
        &&first_context==current_context&&first_qualification==current_qualification;
}
/** Legacy 8K admission stays unchanged. The separate GUI ordinary 4K and
 * model-only 8K domains check the same actual token/M-RoPE/output capacities. */
inline bool admit(size_t tokens,int64_t positions,size_t image_tokens,unsigned output,
                  uint32_t context,bool qualification){
    if(!qualification&&context==ordinary_context)return hepta_vlm_admit(tokens,positions,image_tokens,output,context);
    if((qualification?context!=qualification_context:context!=general_context)||!tokens||positions<=0||!image_tokens||image_tokens>1024
            ||output==0||output>256)return false;
    const size_t reserve=size_t(output)+16;
    return reserve<context&&tokens<=context-reserve&&uint64_t(positions)<=context-reserve
        &&image_tokens<=tokens;
}
}
// END HEPTA_MODEL_ONLY_CONTEXT_POLICY

namespace {
constexpr uint32_t kContext = 8192, kBatch = 256, kUbatch = 128;
constexpr size_t kRawLimit = 65536, kImageLimit = 32*1024*1024;
volatile sig_atomic_t interrupted = 0;
void signal_handler(int number) { interrupted = number; }
void need(bool value, const char *message) { if (!value) throw std::runtime_error(message); }

// BEGIN HEPTA_CAPACITY_DIAGNOSTICS
// A stderr-only observation. Result schemas, chunk publication and admission
// stay unchanged. Partial counts cover only fully validated previous chunks.
struct CapacityDiagnostics {
    const std::string &request_id,&task_id,&generation;
    uint32_t context;unsigned output;
    size_t total_chunks,reported_tokens;int64_t reported_positions;
    size_t counted_chunks=0,counted_tokens=0,counted_image_tokens=0;
    int64_t counted_positions=0;
    size_t next_index=0,next_tokens=0;int64_t next_positions=0;int next_type=-1;
    bool next_known=false;
    void next(size_t index,int type,size_t tokens,int64_t positions)noexcept{
        next_index=index;next_type=type;next_tokens=tokens;next_positions=positions;next_known=true;
    }
    void counted(size_t chunks,size_t tokens,int64_t positions,size_t image_tokens)noexcept{
        counted_chunks=chunks;counted_tokens=tokens;counted_positions=positions;counted_image_tokens=image_tokens;next_known=false;
    }
    void log(bool complete)const noexcept{
        try{
            const uint64_t reserve=uint64_t(output)+16;
            common_json record={{"schema","hepta.vlm.capacity-diagnostics.v1"},
                {"request_id",request_id},{"task_id",task_id},{"generation",generation},
                {"counts_scope",complete?"complete":"partial"},
                {"counted_chunks",uint64_t(counted_chunks)},{"total_chunks",uint64_t(total_chunks)},
                {"counted_prompt_tokens",uint64_t(counted_tokens)},{"counted_prompt_positions",counted_positions},
                {"counted_image_tokens",uint64_t(counted_image_tokens)},
                {"reported_helper_prompt_tokens",uint64_t(reported_tokens)},{"reported_helper_prompt_positions",reported_positions},
                {"reported_totals_match_counted",complete&&counted_tokens==reported_tokens&&counted_positions==reported_positions},
                {"context_tokens",context},{"output_reserved_tokens",output},{"native_reserved_tokens",16},
                {"maximum_input_tokens_and_positions",reserve<context?uint64_t(context)-reserve:0},
                {"diagnostic_only",true},{"admission_granted",false},{"action_authorized",false}};
            if(next_known){
                record["next_chunk"]={{"index",uint64_t(next_index)},{"type",next_type},{"tokens",uint64_t(next_tokens)},{"positions",next_positions}};
                record["next_chunk_included_in_counted_totals"]=false;
            }
            const std::string line=record.dump();std::fprintf(stderr,"HEPTA_VLM_CAPACITY %s\n",line.c_str());
        }catch(...){std::fputs("HEPTA_VLM_CAPACITY_UNAVAILABLE\n",stderr);}
    }
};
// END HEPTA_CAPACITY_DIAGNOSTICS
struct Failure : std::runtime_error {
    int code;
    Failure(int value, const char *why) : std::runtime_error(why), code(value) {}
};
std::string digest(const void *data, size_t size) {
    char out[65]; hv_hash(data,size,out); return out;
}
std::string digest(const std::string &text) { return digest(text.data(),text.size()); }
bool sha_valid(const std::string &s) {
    return s.size()==64 && std::all_of(s.begin(),s.end(),[](char c){return (c>='0'&&c<='9')||(c>='a'&&c<='f');});
}
uint64_t decimal(const char *s, uint64_t maximum) {
    need(s && *s && !(s[0]=='0'&&s[1]),"noncanonical integer");
    uint64_t n=0;
    for (const unsigned char *p=reinterpret_cast<const unsigned char *>(s); *p; ++p) {
        need(*p>='0'&&*p<='9' && n<=(maximum-(*p-'0'))/10,"integer out of range");
        n=n*10+(*p-'0');
    }
    return n;
}
std::string text(const common_json &j, const char *key, size_t maximum=256) {
    const auto &v=j.at(key); need(v.is_string(),"expected string field");
    auto s=v.get<std::string>();
    need(!s.empty()&&s.size()<=maximum&&s.find('\0')==std::string::npos,"invalid string field");
    return s;
}
int64_t integer(const common_json &j, const char *key, int64_t low, int64_t high) {
    const auto &v=j.at(key); need(v.is_number_integer(),"expected integer field");
    auto n=v.get<int64_t>(); need(n>=low&&n<=high,"integer field out of range"); return n;
}

struct Pin { const char *name; uint64_t bytes; const char *sha; };
struct Profile {
    const char *id, *directory, *architecture, *tokenizer_pre, *template_sha;
    Pin model, projector;
};
const Profile profiles[] = {
    {"ui-venus-2-9b-q4_0", "ui-venus-model", "qwen35", "qwen35",
     "4a3d47f53cc133e5dc859e9532fcb74baf0459ef426b8f107a3ac6e5926533e5",
     {"UI-Venus-2-9B-Q4_0.gguf",5482832672ULL,"2e881d6e74899b47b1f0c9052abeeb0a7ff55913dfb18d942a3de3cadb3d1adb"},
     {"mmproj-UI-Venus-2-9B-f16.gguf",918165664ULL,"6ef77c3bf87391664be7cd71c595352e7281dabe52f24e961e2deace550f3af2"}},
    {"gui-owl-1.5-2b-instruct-i1-q4_0-q8-projector", "gui-owl-2b-q8-model", "qwen3vl", "qwen2",
     "3636d0f0bd6bef02654cdffdc447b79cb2cef8ab02cc75267345946291a489e4",
     {"GUI-Owl-1.5-2B-Instruct.i1-Q4_0.gguf",1056784160ULL,"8562873885a8e90ac4541340f2ceb8b95407fa223741cac63afa9c0934b39c3a"},
     {"GUI-Owl-1.5-2B-Instruct.mmproj-Q8_0.gguf",445053216ULL,"16748786911f630d0c14869ac28999f77715053a62b2a00d2327021bd6d2afb7"}},
    {"gui-owl-1.5-4b-instruct-i1-q4_0", "gui-owl-model", "qwen3vl", "qwen2",
     "3636d0f0bd6bef02654cdffdc447b79cb2cef8ab02cc75267345946291a489e4",
     {"GUI-Owl-1.5-4B-Instruct.i1-Q4_0.gguf",2375774624ULL,"c71f372d2e2b71f173622f1966ac6a1bc60da1c2dbdd6d92534ab6f83724b8df"},
     {"GUI-Owl-1.5-4B-Instruct.mmproj-f16.gguf",836180288ULL,"eabdc0291d460f2e68874f51044030a7da8fe956c2a6b86abd69fd701227c105"}},
    {"lfm3-vl-2b-qad-q4_0", "lfm3-vl-model", "lfm3", "lfm2",
     "f45005c50cd2a97329722bf3a2dee9f16c04cdf825a589b280fb7e99e6827818",
     {"LFM3-VL-2B-QAD-Q4_0.gguf",1049615648ULL,"621c455376cb96a20891697deb9975c6fb47dd5ea98ed3ad1f3b7e8f24f0b1e6"},
     {"mmproj-LFM3-VL-2B-F16.gguf",378996032ULL,"1d8e6e58eefc093e09d6332f081516e1ddbd5b35cfca7f35463fb270db230b1e"}},
    {"sico-gui-2b-q4_k_m", "sico-gui-2b-model", "qwen35", "qwen35",
     "273d8e0e683b885071fb17e08d71e5f2a5ddfb5309756181681de4f5a1822d80",
     {"Sico-GUI-2B.Q4_K_M.gguf",1286904448ULL,"17c2f3b6e21f91e6ed774569f4fafff2da89bd42ac83e405afb3d276b04cd5cc"},
     {"Sico-GUI-2B.mmproj-f16.gguf",668227200ULL,"6bc03bb44991d30fb20021092429b05c2043974b4effd5c4071d7f9d5cb224f0"}},
    {"sico-gui-4b-q4_0", "sico-gui-model", "qwen35", "qwen35",
     "a4aee8afcf2e0711942cf848899be66016f8d14a889ff9ede07bca099c28f715",
     {"Sico-GUI-4B-Q4_0.gguf",2634336864ULL,"5038943f1ac81f928b3a99428bff791c9549200ff920a20d4bd98b93cb67cdc4"},
     {"mmproj-Sico-GUI-4B-f16.gguf",672423552ULL,"94a13556cfb9079d96a6e04787e587a18829cbb6b04f42e4831999e72b9777e3"}},
    {"gemma4-e2b-qat-q4_0-vl", "gemma4-e2b-vl-model", "gemma4", "",
     "0a2c8073c878ab1da004bee933a998606537bbb62016310352c7285c3f01c5b5",
     {"gemma-4-E2B_q4_0-it.gguf",3349516256ULL,"fa401b55b07ee70a54c6dae3903c783a6e65064312529ea57175cb5f8dec6634"},
     {"gemma-4-E2B-it-mmproj.gguf",986833664ULL,"021059cce659fe7f9170d5599761d7bbaf644b798dab9503aca30dc43e6beb14"}}
};
const Pin runtime_pins[] = {
    {"libllama.so",4452696,"5a023502fa2d897a52e8eac74aadb587320480ad91efb02abc4acdd0d289e7a0"},
    {"libmtmd.so",2080200,"a9fb2999e0c44ec30c404de18ceea4f371021795db472788560c6d694f3a6cee"},
    {"libllama-common.so",4347192,"d30c9ba96dac79cd8f21537215314452e07058a438b4dcce0366ded103d8a512"},
    {"libggml.so",30480,"a20514e249b324a609e8c3664d1518bf2c64c542085dcaf258f75b40fb0f5d47"},
    {"libggml-base.so",1064976,"4c13ee2d24b9783c95946944681976b6e0f074af16ff8276d26e90e33f1ff0ff"},
    {"libggml-cpu.so",898688,"b4dcf0ef76f5cf7f9b912e0abb8de3538dbfa59bf04e6078d9d6c822ed137ead"},
    {"libggml-hexagon.so",1177864,"fecd2378fe3cfb27c72fb0a87befe2233d3fb338623ec87d2fb664e76aba9c25"},
    {"libggml-htp-v79.so",1856564,"6e833345dc8f7d324b1544dabb960b1d187b8ca0961e0d1a1fe31b61b25ee350"},
    {"libggml-opencl.so",4829432,"28dd8cf3a83b1deade63734140dcbb76821dfa8f0240bc03e610bae1d60b7a8e"}
};

// BEGIN RESIDENT_V2_POLICY -- the host fixture compiles this exact production block.
namespace resident_v2_policy {
constexpr uint32_t maximum_requests=64;
constexpr uint64_t maximum_request_ns=120000000000ULL,maximum_close_ns=24000000000ULL;
constexpr size_t maximum_frame_bytes=256;
inline void require(bool value,const char *why){if(!value)throw std::runtime_error(why);}
inline bool identity(const std::string &s){
    return s.size()==32&&std::all_of(s.begin(),s.end(),[](char c){return(c>='0'&&c<='9')||(c>='a'&&c<='f');});
}
inline bool hash(const std::string &s){
    return s.size()==64&&std::all_of(s.begin(),s.end(),[](char c){return(c>='0'&&c<='9')||(c>='a'&&c<='f');});
}
inline uint64_t number(const std::string &s,uint64_t maximum){
    require(!s.empty()&&!(s.size()>1&&s.front()=='0'),"noncanonical resident integer");
    uint64_t value=0;
    for(char c:s){
        require(c>='0'&&c<='9',"nondecimal resident integer");
        const uint64_t digit=uint64_t(c-'0');
        require(digit<=maximum&&value<=(maximum-digit)/10,"resident integer overflow");
        value=value*10+digit;
    }
    return value;
}
struct Command{
    enum Kind{Run,Close}kind;
    std::string request,nonce,manifest_sha;
    uint32_t sequence=0;
    uint64_t close_deadline=0;
};
inline Command parse(const std::string &frame,const std::string &generation,const std::string &task){
    require(identity(generation)&&identity(task)&&generation!=task,"resident session identity invalid");
    require(!frame.empty()&&frame.size()<=maximum_frame_bytes&&frame.front()!=' '&&frame.back()!=' ',
            "resident control frame size or spacing");
    std::vector<std::string> fields;size_t begin=0;
    for(size_t i=0;i<=frame.size();++i){
        if(i<frame.size())require(frame[i]>=32&&frame[i]<=126,"non-ASCII resident control frame");
        if(i==frame.size()||frame[i]==' '){
            require(i>begin,"empty resident control field");fields.push_back(frame.substr(begin,i-begin));begin=i+1;
        }
    }
    require(fields.size()>=3&&fields[1]==generation&&fields[2]==task,"foreign resident control owner");
    Command result{};
    if(fields[0]=="RUN_V2"){
        require(fields.size()==7,"resident RUN field membership");result.kind=Command::Run;
        result.request=fields[3];result.sequence=uint32_t(number(fields[4],maximum_requests));
        result.nonce=fields[5];result.manifest_sha=fields[6];
        require(result.sequence>0&&identity(result.request)&&identity(result.nonce)&&hash(result.manifest_sha)
                &&result.request!=generation&&result.request!=task&&result.nonce!=generation
                &&result.nonce!=task&&result.nonce!=result.request,"resident RUN identity invalid");
    }else{
        require(fields[0]=="CLOSE_V2"&&fields.size()==5,"resident CLOSE field membership");
        result.kind=Command::Close;result.sequence=uint32_t(number(fields[3],maximum_requests));
        result.close_deadline=number(fields[4],uint64_t(INT64_MAX));
        require(result.close_deadline>0,"resident close deadline missing");
    }
    return result;
}
struct Counts{
    uint32_t model_hash_rounds=0,runtime_hash_rounds=0,model_loads=0,vision_loads=0;
    uint32_t contexts_created=0,contexts_freed=0,bitmaps_created=0,bitmaps_freed=0;
    uint32_t chunks_created=0,chunks_freed=0,samplers_created=0,samplers_freed=0;
    bool retired(uint32_t sequence)const{
        return sequence>0&&model_hash_rounds==sequence&&runtime_hash_rounds==sequence
            &&model_loads==1&&vision_loads==1
            &&contexts_created==sequence&&contexts_freed==sequence
            &&bitmaps_created==sequence&&bitmaps_freed==sequence
            &&chunks_created==sequence&&chunks_freed==sequence
            &&samplers_created==sequence&&samplers_freed==sequence;
    }
};
class Cycle{
public:
    enum Phase{Ready,Running,Retiring,Idle,Closing,Closed,Failed};
private:
    Phase phase_=Ready;
    uint32_t sequence_=0,pending_=0;
    uint64_t deadline_=0,last_now_=0,close_deadline_=0;
    std::set<std::string> requests_,nonces_;
    void time(uint64_t now,uint64_t deadline){
        require(now>0&&now>=last_now_&&now<deadline,"original resident deadline or clock expired");last_now_=now;
    }
public:
    Phase phase()const{return phase_;}
    uint32_t sequence()const{return sequence_;}
    uint32_t pending()const{return pending_;}
    uint64_t deadline()const{return deadline_;}
    void start(const Command &command,uint64_t original_deadline,uint64_t now){
        require(command.kind==Command::Run&&(phase_==Ready||phase_==Idle)
                &&sequence_<maximum_requests&&command.sequence==sequence_+1,
                "overlapping or stale resident request");
        require(!requests_.count(command.request)&&!nonces_.count(command.nonce),"reused resident request identity");
        require(now>0&&original_deadline>now&&original_deadline-now<=maximum_request_ns,
                "invalid original resident request deadline");
        time(now,original_deadline);
        requests_.insert(command.request);nonces_.insert(command.nonce);
        pending_=command.sequence;deadline_=original_deadline;phase_=Running;
    }
    void check(uint64_t now){require(phase_==Running||phase_==Retiring,"no active resident request");time(now,deadline_);}
    void begin_retirement(uint64_t now){require(phase_==Running,"resident request not running");time(now,deadline_);phase_=Retiring;}
    void retire(const Counts &counts,bool callback_owner_detached,uint64_t now){
        require(phase_==Retiring&&counts.retired(pending_)&&callback_owner_detached,
                "resident request resources or callback still active");
        time(now,deadline_);sequence_=pending_;pending_=0;phase_=Idle;
    }
    void begin_close(const Command &command,uint64_t now){
        require(command.kind==Command::Close&&(phase_==Ready||phase_==Idle)&&command.sequence==sequence_,
                "resident close while active or wrong sequence");
        require(now>0&&command.close_deadline>now&&command.close_deadline-now<=maximum_close_ns,
                "invalid original resident close deadline");
        time(now,command.close_deadline);close_deadline_=command.close_deadline;phase_=Closing;
    }
    void closed(uint64_t now){require(phase_==Closing,"resident close not begun");time(now,close_deadline_);phase_=Closed;}
    void fail()noexcept{phase_=Failed;}
};
} // namespace resident_v2_policy
// END RESIDENT_V2_POLICY

struct Held {
    std::string path;
    HeptaInput input{};
    explicit Held(std::string p) : path(std::move(p)) { input.fd=-1; }
    ~Held() { hv_free(&input); }
    Held(const Held &)=delete; Held &operator=(const Held &)=delete;
    std::string str() const { return {reinterpret_cast<const char *>(input.bytes),input.size}; }
    std::string fdpath() const { return "/proc/self/fd/"+std::to_string(input.fd); }
};
struct Directory { std::string path; struct stat before; };
struct Request {
    pid_t parent=0; uid_t uid=0;
    std::string files, generation, task, id, generation_dir, directory, native_dir;
    const Profile *profile=nullptr;
    std::vector<Directory> directories;
    std::vector<std::unique_ptr<Held>> held;
    std::vector<const Held *> task_held; // Empty for cold v1; borrowed immutable identities for resident v2.
    Held *manifest=nullptr,*owner=nullptr,*prompt=nullptr,*system=nullptr,*image=nullptr,*grammar=nullptr;
    Held *model=nullptr,*projector=nullptr,*generation_identity=nullptr;
    common_json binding;
    uint64_t began=0, deadline=0;
    int maximum=0,width=0,height=0;
    uint32_t context_tokens=kContext;bool model_only_qualification=false;
    bool bound=false;
    void check(bool clock=true,bool signals=true) const {
        if (signals && interrupted) throw Failure(130,"cancelled");
        if (clock && (!hv_now() || hv_now()>=deadline)) throw Failure(124,"deadline");
        need(hv_parent(parent,uid),"App parent identity changed");
        for (const auto &h:held) need(hv_unchanged(&h->input),"held input identity changed");
        for (const auto *h:task_held) need(h&&hv_unchanged(&h->input),"task-held input identity changed");
        for (const auto &d:directories) {
            struct stat now;
            need(hv_private_directory(d.path.c_str(),&now) && now.st_dev==d.before.st_dev
                && now.st_ino==d.before.st_ino && now.st_uid==d.before.st_uid
                && now.st_gid==d.before.st_gid && now.st_mode==d.before.st_mode,"private scope changed");
        }
    }
    void add_directory(const std::string &path) {
        Directory d{path,{}}; need(hv_private_directory(path.c_str(),&d.before),"nonprivate directory");
        directories.push_back(d);
    }
    Held *read(const char *name,size_t limit,bool is_text) {
        auto h=std::make_unique<Held>(directory+"/"+name);
        need(hv_read(&h->input,h->path.c_str(),limit,is_text),"request file rejected");
        auto p=h.get(); held.push_back(std::move(h)); return p;
    }
    static int progress(void *data) noexcept {
        try { static_cast<Request *>(data)->check(); return 1; } catch (...) { return 0; }
    }
    /* Hashing consumes no SDK input and publishes no model result. Keep the
     * original 1 MiB read/cancel/deadline cadence, but batch the expensive full
     * parent / held-path / directory walk. A full check runs before and after
     * each model pin, at every 16th callback, and at the first callback after
     * 8 ms. This is a checkpoint interval, not a real-time guarantee for a
     * blocking read. Request::progress remains unchanged for SDK callbacks. */
    struct HashFence {
        Request &request;
        const char *name;
        uint64_t last_seen=0,last_full=0,callbacks=0,full_checks=0,full_check_ns=0;
        unsigned since_full=0;
        bool failed=false;
        HashFence(Request &r,const char *n):request(r),name(n) {}
        uint64_t live() {
            if(interrupted)throw Failure(130,"cancelled");
            uint64_t now=hv_now();
            if(!now||now<request.began||now>=request.deadline
                    ||(last_seen&&now<last_seen))throw Failure(124,"deadline or clock");
            need(getuid()==request.uid&&geteuid()==request.uid&&getppid()==request.parent,
                    "App parent identity changed");
            last_seen=now;return now;
        }
        void full() {
            if(failed)throw Failure(130,"hash fence already failed");
            try {
                uint64_t start=live();++full_checks;
                request.check();
                uint64_t end=live();
                full_check_ns+=end-start;last_full=end;since_full=0;
            }catch(...){failed=true;throw;}
        }
        static int progress(void *data) noexcept {
            auto &f=*static_cast<HashFence *>(data);
            if(f.failed)return 0;
            try {
                uint64_t now=f.live();++f.callbacks;++f.since_full;
                if(!f.last_full||f.since_full>=16||now-f.last_full>=8000000ULL)f.full();
                return 1;
            }catch(...){f.failed=true;return 0;}
        }
        ~HashFence() {
            std::fprintf(stderr,"HEPTA_VLM_HASH_FENCE v=1 generation=%s request=%s file=%s "
                    "callbacks=%llu full_check_attempts=%llu completed_full_check_ns=%llu failed=%s\n",
                    request.generation.c_str(),request.id.c_str(),name,
                    (unsigned long long)callbacks,(unsigned long long)full_checks,
                    (unsigned long long)full_check_ns,failed?"true":"false");
        }
    };
    Held *pin(const std::string &dir,const Pin &pin,bool model_file) {
        auto h=std::make_unique<Held>(dir+"/"+pin.name);
        if(!model_file) {
            need(hv_pin(&h->input,h->path.c_str(),pin.bytes,pin.sha,model_file,progress,this),"pinned bytes differ or cancelled");
            auto p=h.get();held.push_back(std::move(h));return p;
        }
        HashFence fence(*this,pin.name);
        fence.full();
        need(hv_pin(&h->input,h->path.c_str(),pin.bytes,pin.sha,model_file,HashFence::progress,&fence)
                &&!fence.failed,"pinned bytes differ or cancelled");
        auto p=h.get();held.push_back(std::move(h));
        fence.full();
        return p;
    }
    void publish(const char *name,const std::string &bytes) const {
        need(hv_publish((directory+"/"+name).c_str(),id.c_str(),bytes.data(),bytes.size()),"create-only publication failed");
    }
};

// Only the typed General Sico transport requests the pinned template's open
// thinking prefix. Other profiles and the existing Sico native path stay closed.
bool general_sico_thinking(const Request &r) {
    need(r.profile&&r.grammar,"typed Sico profile and original grammar required");
    const std::string marker="# hepta.sico-gui-general-tools.v1\n";
    const bool selected=r.grammar->str().compare(0,marker.size(),marker)==0;
    need(!selected||std::string(r.profile->id)=="sico-gui-4b-q4_0"
            ||std::string(r.profile->id)=="sico-gui-2b-q4_k_m","Sico thinking grammar/profile mismatch");
    return selected;
}

void require_gui_owl_transport(const Request &r) {
    need(r.profile&&r.grammar,"typed GUI-Owl profile and original grammar required");
    const std::string marker="# hepta.gui-owl-general-tools.v1\n";
    const bool selected=r.grammar->str().compare(0,marker.size(),marker)==0;
    need(!selected||std::string(r.profile->id)=="gui-owl-1.5-2b-instruct-i1-q4_0-q8-projector",
            "GUI-Owl grammar/profile mismatch");
}

/** Each GUI capacity is explicit in immutable request bytes and grammar.
 * Legacy ordinary 8K fields stay unchanged; the two GUI domains cannot mix. */
void require_request_context(Request &r,const common_json &manifest){
    const bool qualified=manifest.contains("model_only_qualification");
    const bool general=manifest.contains("general_gui_owl_context");
    need(!(qualified&&general),"ordinary GUI and model-only request domains cannot mix");
    uint32_t requested=kContext;bool dispatch=false;
    if(general){
        const auto &g=manifest.at("general_gui_owl_context");
        need(g.is_object()&&g.size()==2&&text(g,"schema")==hepta_vlm_model_only::general_schema,
                "closed ordinary GUI-Owl context fields required");
        requested=uint32_t(integer(g,"context_tokens",4096,4096));
    }
    if(qualified){
        const auto &q=manifest.at("model_only_qualification");
        need(q.is_object()&&q.size()==3&&text(q,"schema")==hepta_vlm_model_only::schema,
                "closed model-only qualification fields required");
        requested=uint32_t(integer(q,"context_tokens",8192,8192));
        need(q.contains("model_output_dispatch_allowed")&&q.at("model_output_dispatch_allowed").is_boolean(),
                "model-only dispatch flag must be explicit boolean");
        dispatch=q.at("model_output_dispatch_allowed").get<bool>();
    }
    need(hepta_vlm_model_only::choose(r.profile->id,r.grammar->str(),qualified,requested,dispatch,r.context_tokens),
            "fixed visual profile/grammar/context/dispatch domain differs");
    r.model_only_qualification=qualified;
}

Request parse(int argc,char **argv) {
    need(argc==15,"exact worker arguments required");
    const char *keys[]={"--expected-parent-pid","--expected-app-uid","--app-files-dir",
        "--generation","--task-id","--request-id","--model-profile"};
    for (int i=0;i<7;++i) need(!std::strcmp(argv[i*2+1],keys[i]),"argument order differs");
    Request r;
    r.parent=static_cast<pid_t>(decimal(argv[2],INT_MAX)); r.uid=static_cast<uid_t>(decimal(argv[4],INT_MAX));
    need(r.parent>1 && r.uid>=10000,"ordinary App identity required");
    r.files=argv[6]; r.generation=argv[8];r.task=argv[10];r.id=argv[12];
    need(hv_id(r.generation.c_str())&&hv_id(r.task.c_str())&&hv_id(r.id.c_str()),"invalid task identity");
    for (const auto &p:profiles) if (!std::strcmp(p.id,argv[14])) r.profile=&p;
    need(r.profile,"unknown explicit model profile");
    need(hv_parent(r.parent,r.uid)&&hv_arm_parent(r.parent),"direct App parent required");
    r.generation_dir=r.files+"/runs/"+r.generation;
    r.directory=r.generation_dir+"/vlm/"+r.id;
    for (const auto &p:{r.files,r.files+"/runs",r.generation_dir,r.generation_dir+"/vlm",r.directory}) r.add_directory(p);
    need(hv_scope_enter(r.generation_dir.c_str(),r.generation.c_str(),r.task.c_str(),r.parent),"task generation scope unavailable");
    auto identity=std::make_unique<Held>(r.generation_dir+"/worker-generation.identity");
    need(hv_read(&identity->input,identity->path.c_str(),2047,1),"generation identity unreadable");
    r.generation_identity=identity.get();r.held.push_back(std::move(identity));
    r.manifest=r.read("request.json",16384,true);
    const std::string original=r.manifest->str();
    const common_json j=common_json::parse(original);
    need(j.is_object() && j.size()==14+(j.contains("model_only_qualification")?1:0)+(j.contains("general_gui_owl_context")?1:0)
            && (j.dump()==original || j.dump()+"\n"==original),"manifest must be canonical with exactly its closed request-domain fields");
    need(text(j,"schema")=="hepta.vlm.request.v1" && text(j,"profile")==r.profile->id
        && text(j,"request_id")==r.id && text(j,"generation")==r.generation && text(j,"task_id")==r.task,"manifest identity differs");
    r.maximum=static_cast<int>(integer(j,"max_tokens",1,256));
    r.width=static_cast<int>(integer(j,"image_width",1,8192)); r.height=static_cast<int>(integer(j,"image_height",1,8192));
    need(static_cast<int64_t>(r.width)*r.height<=24000000,"image pixel bound exceeded");
    r.began=hv_now();r.deadline=static_cast<uint64_t>(integer(j,"deadline_monotonic_ns",1,INT64_MAX));
    need(r.began && r.deadline>r.began && r.deadline-r.began<=300000000000ULL,"original monotonic deadline invalid");
    r.owner=r.read("owner.json",131072,true); r.prompt=r.read("prompt.txt",131072,true);
    r.system=r.read("system.txt",65536,true);r.image=r.read("screen.png",kImageLimit,false);
    r.grammar=r.read("decision.gbnf",262144,true);
    require_gui_owl_transport(r);
    require_request_context(r,j);
    const std::pair<const char *,Held *> hashes[]={{"owner_sha256",r.owner},{"prompt_sha256",r.prompt},
        {"system_sha256",r.system},{"image_sha256",r.image},{"grammar_sha256",r.grammar}};
    for (const auto &h:hashes) { auto sha=text(j,h.first); need(sha_valid(sha)&&sha==h.second->input.digest,"request content SHA differs"); }
    r.binding=common_json::parse(r.owner->str());
    const auto &o=r.binding;
    need(o.is_object() && text(o,"schema")=="hepta.vlm.current-frame.v1"
        && text(o,"task_id")==r.task && text(o,"generation")==r.generation && text(o,"request_id")==r.id
        && text(o,"scope_token")==std::getenv("HEPTA_WORKER_SCOPE_TOKEN")
        && text(o,"image_sha256")==r.image->input.digest && text(o,"grammar_sha256")==r.grammar->input.digest
        && integer(o,"image_width",1,8192)==r.width && integer(o,"image_height",1,8192)==r.height,"current frame owner differs");
    (void)text(o,"observation_id",128); (void)text(o,"background_generation",128);
    (void)text(o,"package_name",256); (void)text(o,"task_owner_sha256",64);
    need(sha_valid(text(o,"task_owner_sha256",64)),"task owner digest invalid");
    (void)integer(o,"display_id",1,INT_MAX); (void)integer(o,"window_id",0,INT_MAX);
    (void)integer(o,"rotation",0,3); (void)integer(o,"captured_elapsed_ms",1,INT64_MAX);
    const unsigned char *png=r.image->input.bytes;
    const unsigned char magic[]={137,80,78,71,13,10,26,10};
    need(r.image->input.size>=33&&!std::memcmp(png,magic,8)&&!std::memcmp(png+12,"IHDR",4),"original PNG required");
    auto be=[](const unsigned char *p){return (uint32_t(p[0])<<24)|(uint32_t(p[1])<<16)|(uint32_t(p[2])<<8)|p[3];};
    need(be(png+8)==13&&be(png+16)==uint32_t(r.width)&&be(png+20)==uint32_t(r.height),"PNG original geometry differs");
    const char *native=std::getenv("HEPTA_LOCAL_NATIVE_LIB_DIR"); char real[PATH_MAX],exe[PATH_MAX];
    need(native && realpath(native,real) && !std::strcmp(native,real),"native library directory is not canonical");
    ssize_t n=readlink("/proc/self/exe",exe,sizeof(exe)-1); need(n>0&&size_t(n)<sizeof(exe)-1,"native executable unavailable");
    exe[n]=0;char *slash=std::strrchr(exe,'/');need(slash,"native executable path invalid");*slash=0;
    need(!std::strcmp(exe,native),"worker outside installed native library directory");r.native_dir=native;
    r.add_directory(r.files+"/"+r.profile->directory);
    r.bound=true;r.check();return r;
}

std::string meta(llama_model *model,const char *key) {
    std::array<char,65537> buf{};int32_t n=llama_model_meta_val_str(model,key,buf.data(),buf.size());
    need(n>0 && size_t(n)<buf.size(),"required GGUF metadata absent"); return {buf.data(),size_t(n)};
}
bool load_progress(float,void *data) noexcept { return Request::progress(data); }
bool abort_compute(void *data) noexcept { return !Request::progress(data); }
struct Resources {
    llama_model *model=nullptr;llama_context *context=nullptr;mtmd_context *vision=nullptr;
    mtmd_bitmap *bitmap=nullptr;mtmd_input_chunks *chunks=nullptr;llama_sampler *sampler=nullptr;
    ggml_backend_t vision_backend=nullptr;
    ~Resources() {
        if(sampler)llama_sampler_free(sampler);
        if(chunks)mtmd_input_chunks_free(chunks);
        if(bitmap)mtmd_bitmap_free(bitmap);
        if(vision)mtmd_free(vision);
        // Keep the explicit OpenCL reference alive through all mtmd teardown.
        if(vision_backend)ggml_backend_free(vision_backend);
        if(context)llama_free(context);
        if(model)llama_model_free(model);
    }
};
struct BackendLifecycle {
    BackendLifecycle() { llama_backend_init(); }
    ~BackendLifecycle() { llama_backend_free(); }
};

void tokenize_once(Request &r, Resources &res, const common_chat_prompt &prompt) {
    struct Segment { std::string text; bool parse_special; bool media; };
    std::vector<Segment> segments;size_t markers=0;
    const std::string marker=mtmd_default_marker();
    for(const auto &part:prompt.parts) {
        size_t start=0,pos;
        while((pos=part.text.find(marker,start))!=std::string::npos) {
            segments.push_back({part.text.substr(start,pos-start),!part.is_input(),false});
            segments.push_back({"",false,true});++markers;start=pos+marker.size();
        }
        segments.push_back({part.text.substr(start),!part.is_input(),false});
    }
    need(markers==1,"exactly one original image marker required");
    std::vector<mtmd_input_text> texts(segments.size());
    std::vector<mtmd_input_part> parts(segments.size());
    std::vector<const mtmd_input_part *> pointers;
    for(size_t i=0;i<segments.size();++i) {
        auto &s=segments[i];
        if(s.media)parts[i]={nullptr,res.bitmap};
        else {texts[i]={s.text.c_str(),s.text.size(),false,s.parse_special};parts[i]={&texts[i],nullptr};}
        pointers.push_back(&parts[i]);
    }
    r.check();res.chunks=mtmd_input_chunks_init();need(res.chunks,"chunk allocation failed");
    need(mtmd_tokenize_from_parts(res.vision,res.chunks,pointers.data(),pointers.size(),true)==0,"multimodal tokenization failed");
}

void infer(Request &r,common_json &receipt,std::string &raw) {
    hepta_vlm::StageClock stages(hv_now,r.generation.c_str(),r.id.c_str());
    stages.enter("runtime_hash");
    for(const auto &pin:runtime_pins)r.pin(r.native_dir,pin,false);
    receipt["runtime_files_full_sha_verified"]=true;
    stages.enter("model_hash");
    r.model=r.pin(r.files+"/"+r.profile->directory,r.profile->model,true);
    r.projector=r.pin(r.files+"/"+r.profile->directory,r.profile->projector,true);
    receipt["model_files_full_sha_verified"]=true;
    r.check();stages.enter("backend_init");
    need(setenv("ADSP_LIBRARY_PATH",r.native_dir.c_str(),1)==0,"ADSP path setup failed");
    need(unsetenv("GGML_HEXAGON_NDEV")==0 && setenv("GGML_HEXAGON_DEVICES","1",1)==0,
        "single explicit HTP device setup failed");
    // Validate linked registration before llama_backend_init, whose empty-registry
    // branch would otherwise scan for dynamic plugins. No plugin loading/fallback.
    need(hepta_vlm013_configure_hexagon(),"explicit Hexagon configuration readback failed");
    const auto selected=hepta_vlm::require_linked_backends();
    BackendLifecycle backend_lifecycle;
    auto htp=selected.htp,gpu=selected.vision;
    need(htp && gpu && std::strcmp(ggml_backend_dev_name(htp),"HTP0")==0
        && std::strcmp(ggml_backend_dev_name(gpu),"GPUOpenCL")==0
        && ggml_backend_dev_type(htp)!=GGML_BACKEND_DEVICE_TYPE_CPU
        && ggml_backend_dev_type(gpu)!=GGML_BACKEND_DEVICE_TYPE_CPU,"strict device selection unavailable");
    receipt["lm_device"]=ggml_backend_dev_name(htp);receipt["vision_device"]=ggml_backend_dev_name(gpu);
    receipt["lm_device_description"]=ggml_backend_dev_description(htp);
    receipt["vision_device_description"]=ggml_backend_dev_description(gpu);
    Resources res;ggml_backend_dev_t devices[]={htp,nullptr};
    auto mp=llama_model_default_params();mp.devices=devices;mp.n_gpu_layers=-1;
    mp.split_mode=LLAMA_SPLIT_MODE_NONE;mp.main_gpu=0;mp.load_mode=LLAMA_LOAD_MODE_NONE;
    mp.progress_callback=load_progress;mp.progress_callback_user_data=&r;
    const auto model_fd=r.model->fdpath(),projector_fd=r.projector->fdpath();
    stages.enter("language_model_load");
    res.model=llama_model_load_from_file(model_fd.c_str(),mp);need(res.model,"HTP0 model load failed");r.check();
    stages.enter("language_metadata");
    need(meta(res.model,"general.architecture")==r.profile->architecture,"pinned architecture differs");
    std::string pre;
    if(!std::strcmp(r.profile->id,"gemma4-e2b-qat-q4_0-vl")) {
        // The exact pinned Gemma4 file has no pre-tokenizer key. A present
        // empty or arbitrary value is not equivalent to that recorded absence.
        std::array<char,2> absent{};
        need(llama_model_meta_val_str(res.model,"tokenizer.ggml.pre",absent.data(),absent.size())<0,
            "pinned Gemma4 pre-tokenizer key must be absent");
        need(meta(res.model,"tokenizer.ggml.model")=="gemma4","pinned Gemma4 tokenizer model differs");
    } else pre=meta(res.model,"tokenizer.ggml.pre");
    if(r.profile->tokenizer_pre)need(pre==r.profile->tokenizer_pre,"pinned tokenizer pre differs");
    const char *source=llama_model_chat_template(res.model,nullptr);need(source,"GGUF chat template unavailable");
    size_t source_bytes=strnlen(source,65537);need(source_bytes&&source_bytes<=65536,"chat template bound exceeded");
    const std::string source_sha=digest(source,source_bytes);
    if(r.profile->template_sha)need(source_sha==r.profile->template_sha,"GGUF template SHA differs");
    receipt["architecture"]=r.profile->architecture;receipt["tokenizer_pre"]=pre;
    receipt["tokenizer_model"]=meta(res.model,"tokenizer.ggml.model");
    receipt["chat_template_sha256"]=source_sha;receipt["chat_template_bytes"]=uint64_t(source_bytes);
    r.publish("gguf-chat-template.jinja",{source,source_bytes});
    auto cp=llama_context_default_params();cp.n_ctx=r.context_tokens;cp.n_batch=kBatch;cp.n_ubatch=kUbatch;
    cp.n_seq_max=1;cp.n_outputs_max=1;cp.n_outputs_max_per_seq=1;cp.n_threads=4;cp.n_threads_batch=4;
    cp.flash_attn_type=LLAMA_FLASH_ATTN_TYPE_ENABLED;cp.offload_kqv=true;cp.op_offload=true;
    cp.abort_callback=abort_compute;cp.abort_callback_data=&r;
    stages.enter("language_context_init");
    res.context=llama_init_from_model(res.model,cp);need(res.context,"HTP0 context load failed");
    need(llama_n_ctx(res.context)==r.context_tokens,"actual context differs");r.check();
    // The pinned mtmd loader allocates model buffers before constructing its
    // scheduler backends. OpenCL buffer alignment requires an initialized
    // backend context, so hold this exact selected GPU until after mtmd_free.
    stages.enter("vision_backend_init");r.check();
    res.vision_backend=ggml_backend_dev_init(gpu,nullptr);
    need(res.vision_backend && ggml_backend_get_device(res.vision_backend)==gpu,
        "explicit GPUOpenCL backend initialization failed; fallback forbidden");r.check();
    auto vp=mtmd_context_params_default();vp.use_gpu=true;vp.device=gpu;vp.n_threads=4;
    vp.warmup=false;vp.image_max_tokens=1024;vp.flash_attn_type=cp.flash_attn_type;
    vp.progress_callback=load_progress;vp.progress_callback_user_data=&r;
    stages.enter("vision_model_load");
    res.vision=mtmd_init_from_file(projector_fd.c_str(),res.model,vp);
    need(res.vision && mtmd_support_vision(res.vision),"GPUOpenCL vision load failed; fallback forbidden");r.check();
    receipt["vision_max_allocation_bytes"]=uint64_t(ggml_backend_buft_get_max_size(ggml_backend_dev_buffer_type(gpu)));
    stages.enter("original_image_decode");
    auto bitmap=mtmd_helper_bitmap_init_from_buf(res.vision,r.image->input.bytes,r.image->input.size,false,mtmd_helper_init_opt_default());
    res.bitmap=bitmap.bitmap;
    if(bitmap.video_ctx){mtmd_helper_video_free(bitmap.video_ctx);throw std::runtime_error("video input forbidden");}
    need(res.bitmap&&!mtmd_bitmap_is_audio(res.bitmap)&&mtmd_bitmap_get_data(res.bitmap)
        && mtmd_bitmap_get_nx(res.bitmap)==uint32_t(r.width)&&mtmd_bitmap_get_ny(res.bitmap)==uint32_t(r.height),"original image decode geometry differs");
    mtmd_bitmap_set_id(res.bitmap,r.image->input.digest);mtmd_bitmap_set_mergeable(res.bitmap,false);
    stages.enter("chat_template");
    auto templates=common_chat_templates_init(res.model,"");need(bool(templates),"GGUF chat template initialization failed");
    // Keep the pinned SDK C++ runtime; obtain wall time through the Android C ABI.
    struct timespec wall_time{};
    need(clock_gettime(CLOCK_REALTIME,&wall_time)==0,"template wall clock unavailable");
    const auto template_now=std::chrono::system_clock::time_point(
        std::chrono::duration_cast<std::chrono::system_clock::duration>(
            std::chrono::seconds(wall_time.tv_sec)+std::chrono::nanoseconds(wall_time.tv_nsec)));
    common_chat_templates_inputs chat{
        {}, {}, {}, true, COMMON_CHAT_CONTINUATION_NONE, true,
        {}, COMMON_CHAT_TOOL_CHOICE_AUTO, false, COMMON_REASONING_FORMAT_NONE,
        false, template_now, {}, false, false, true};
    chat.enable_thinking=general_sico_thinking(r);chat.force_pure_content=true;chat.use_jinja=true;
    chat.add_generation_prompt=true;
    receipt["template_now_unix_ms"]=int64_t(std::chrono::duration_cast<std::chrono::milliseconds>(chat.now.time_since_epoch()).count());
    common_chat_msg system;system.role="system";system.content=r.system->str();
    common_chat_msg user;user.role="user";const auto user_text=r.prompt->str();
    const std::string marker=mtmd_default_marker();
    need(system.content.find(marker)==std::string::npos&&user_text.find(marker)==std::string::npos,"input contains reserved media marker");
    user.content_parts={{"media_marker",marker,""},{"text",user_text,""}};
    chat.messages={std::move(system),std::move(user)};
    const auto rendered=common_chat_templates_apply(templates.get(),chat);
    const auto formatted=rendered.prompt.str();need(!formatted.empty()&&formatted.size()<=1048576,"formatted prompt bound exceeded");
    receipt["formatted_prompt_sha256"]=digest(formatted);r.publish("formatted-prompt.txt",formatted);
    stages.enter("tokenize_and_admit");
    tokenize_once(r,res,rendered.prompt);
    // BEGIN HEPTA_COLD_CAPACITY_COUNT
    const size_t n_tokens=mtmd_helper_get_n_tokens(res.chunks);const llama_pos n_pos=mtmd_helper_get_n_pos(res.chunks);
    size_t images=0,image_tokens=0,sum_tokens=0;llama_pos sum_pos=0;
    common_json chunks=common_json::array();
    CapacityDiagnostics capacity{r.id,r.task,r.generation,r.context_tokens,unsigned(r.maximum),mtmd_input_chunks_size(res.chunks),n_tokens,n_pos};
    try{
    for(size_t i=0;i<mtmd_input_chunks_size(res.chunks);++i) {
        const auto *c=mtmd_input_chunks_get(res.chunks,i);auto kind=mtmd_input_chunk_get_type(c);
        const auto nt=mtmd_input_chunk_get_n_tokens(c);const auto np=mtmd_input_chunk_get_n_pos(c);
        capacity.next(i,int(kind),nt,np);
        need(np>=0&&nt<=r.context_tokens&&sum_tokens<=r.context_tokens-nt&&sum_pos<=int(r.context_tokens)-np,"chunk bound exceeded");
        common_json item={{"index",uint64_t(i)},{"type",int(kind)},{"tokens",uint64_t(nt)},{"positions",np}};
        if(kind==MTMD_INPUT_CHUNK_TYPE_IMAGE){++images;image_tokens+=nt;const char *id=mtmd_input_chunk_get_id(c);
            need(id&&std::string(id)==r.image->input.digest,"chunk image identity differs");item["image_sha256"]=id;}
        else if(kind==MTMD_INPUT_CHUNK_TYPE_TEXT){size_t count=0;const auto *tokens=mtmd_input_chunk_get_tokens_text(c,&count);
            need(count==nt&&(tokens||!count),"text chunk mismatch");item["token_ids_sha256_le32"]=digest(tokens,count*sizeof(llama_token));}
        else throw std::runtime_error("non-image media chunk forbidden");
        sum_tokens+=nt;sum_pos+=np;chunks.push_back(item);
        capacity.counted(i+1,sum_tokens,sum_pos,image_tokens);
    }
    }catch(...){capacity.log(false);throw;}
    capacity.log(true);
    need(images>0&&n_tokens==sum_tokens&&n_pos==sum_pos
        && hepta_vlm_model_only::admit(n_tokens,n_pos,image_tokens,unsigned(r.maximum),r.context_tokens,r.model_only_qualification),
        "full multimodal context admission failed");
    receipt["prompt_tokens"]=uint64_t(n_tokens);receipt["prompt_positions"]=n_pos;
    receipt["image_tokens"]=uint64_t(image_tokens);receipt["output_reserved_tokens"]=r.maximum;
    const auto chunk_json=chunks.dump();r.publish("chunks.json",chunk_json+"\n");receipt["chunks_sha256"]=digest(chunk_json+"\n");
    receipt["full_multimodal_admission_passed"]=true;r.check();
    // END HEPTA_COLD_CAPACITY_COUNT
    // No re-tokenization, truncation, KV shifting, or second chunk object occurs
    // between admission and this exact evaluation call.
    llama_pos past=0;
    stages.enter("multimodal_prefill");
    const int eval_rc=mtmd_helper_eval_chunks(res.vision,res.context,res.chunks,0,0,kBatch,true,&past);
    receipt["prefill_return_code"]=eval_rc;receipt["prefill_positions"]=past;
    need(eval_rc==0&&past==n_pos,"same-chunk prefill failed or positions differ");r.check();
    receipt["same_chunks_counted_and_evaluated"]=true;
    stages.enter("constrained_decode");
    const auto *vocab=llama_model_get_vocab(res.model);need(vocab,"model vocabulary missing");
    res.sampler=llama_sampler_chain_init(llama_sampler_chain_default_params());need(res.sampler,"sampler allocation failed");
    auto grammar=llama_sampler_init_grammar(vocab,r.grammar->str().c_str(),"root");need(grammar,"current frame GBNF rejected");
    llama_sampler_chain_add(res.sampler,grammar);llama_sampler_chain_add(res.sampler,llama_sampler_init_greedy());
    std::unique_ptr<llama_batch_ext, decltype(&llama_batch_ext_free)> decode_batch(
        llama_batch_ext_init(res.context), llama_batch_ext_free);
    need(bool(decode_batch),"decode batch allocation failed");
    int generated=0;bool eog=false;
    for(int i=0;i<r.maximum;++i) {
        r.check();const llama_token token=llama_sampler_sample(res.sampler,res.context,-1);
        need(token>=0,"sampling failed");++generated;
        if(llama_vocab_is_eog(vocab,token)){eog=true;break;}
        std::vector<char> piece(256);int32_t n=llama_token_to_piece(vocab,token,piece.data(),int32_t(piece.size()),0,true);
        if(n<0){need(n!=INT32_MIN&&size_t(-n)<=kRawLimit,"token piece bound exceeded");piece.resize(size_t(-n));n=llama_token_to_piece(vocab,token,piece.data(),int32_t(piece.size()),0,true);}
        need(n>=0&&raw.size()+size_t(n)<=kRawLimit,"raw output bound exceeded");raw.append(piece.data(),size_t(n));
        need(past<int(r.context_tokens),"decoder context capacity exhausted");
        llama_batch_ext_clear(decode_batch.get());
        const int32_t idx=llama_batch_ext_add_token(decode_batch.get(),0,token);
        need(idx>=0,"decode token admission failed");
        llama_pos pos=past;
        need(llama_batch_ext_set_pos(decode_batch.get(),idx,&pos),"decode position admission failed");
        need(llama_batch_ext_set_output_logits(decode_batch.get(),idx,true),"decode logits admission failed");
        const int rc=llama_process(res.context,LLAMA_PROCESS_TYPE_DECODE,decode_batch.get());
        need(rc==0,"HTP0 decode failed");++past;
    }
    receipt["generated_tokens_including_eog"]=generated;receipt["eog_observed"]=eog;
    receipt["generation_completed"]=eog;receipt["final_position"]=past;
    need(hv_utf8(reinterpret_cast<const unsigned char *>(raw.data()),raw.size()),"raw output is not complete UTF-8");
    if(!eog)throw Failure(65,"token_limit");
    need(!raw.empty(),"empty model output");r.check();
    // Declared before the backend and Resources: the last interval includes
    // their existing destructors, rather than guessing teardown from totals.
    stages.enter("resource_teardown");
}

int execute(int argc,char **argv) {
    Request r=parse(argc,argv);
    common_json receipt={{"schema","hepta.vlm.result.v1"},{"request_id",r.id},{"task_id",r.task},
        {"generation",r.generation},{"scope_token",std::getenv("HEPTA_WORKER_SCOPE_TOKEN")},
        {"profile",r.profile->id},{"request_sha256",r.manifest->input.digest},{"owner_sha256",r.owner->input.digest},
        {"image_sha256",r.image->input.digest},{"grammar_sha256",r.grammar->input.digest},
        {"prompt_sha256",r.prompt->input.digest},{"system_sha256",r.system->input.digest},
        {"generation_identity_sha256",r.generation_identity->input.digest},
        {"app_uid",uint64_t(r.uid)},{"app_pid",int64_t(r.parent)},{"worker_pid",int64_t(getpid())},
        {"expected_app_uid",uint64_t(r.uid)},{"expected_parent_pid",int64_t(r.parent)},
        {"app_start_ticks",decimal(std::getenv("HEPTA_WORKER_SCOPE_PARENT_START"),UINT64_MAX)},
        {"boot_id",std::getenv("HEPTA_WORKER_SCOPE_BOOT")},{"parent_death_signal",int(SIGKILL)},
        {"parent_verified_before",true},{"private_scope_verified_before",true},
        {"observed_parent_pid_before",int64_t(getppid())},
        {"model_sha256",r.profile->model.sha},{"projector_sha256",r.profile->projector.sha},
        {"model_filename",r.profile->model.name},{"model_bytes",r.profile->model.bytes},
        {"projector_filename",r.profile->projector.name},{"projector_bytes",r.profile->projector.bytes},
        {"model_files_full_sha_verified",false},{"runtime_files_full_sha_verified",false},
        {"image_width",r.width},{"image_height",r.height},{"current_frame",r.binding},
        {"context_tokens",r.context_tokens},{"max_output_tokens",r.maximum},{"image_max_tokens",1024},
        {"started_monotonic_ns",r.began},{"deadline_monotonic_ns",r.deadline},
        {"sampler","current-frame-gbnf-then-greedy"},{"grammar_root","root"},
        {"template_enable_thinking",general_sico_thinking(r)},{"native_tools_argument",false},
        {"automatic_device_fallback",false},{"zero_cpu_operations_proven",false},
        {"same_chunks_counted_and_evaluated",false},{"context_shift_used",false},
        {"input_image_transformed_by_worker",false},{"mtmd_internal_image_preprocessing",true},
        {"actions_dispatched",false},{"action_authorized",false},{"business_completion_verified",false},
        {"generation_completed",false},{"full_multimodal_admission_passed",false},
        {"process_exit_observed",false},{"cleanup_known",false}};
    std::string raw,error="none";int rc=0;
    try { infer(r,receipt,raw); }
    catch(const Failure &f){rc=f.code;error=f.what();}
    catch(const std::exception &e){rc=interrupted?130:(hv_now()>=r.deadline?124:74);error=e.what();}
    // A receipt describes completed inference only. Java must separately wait
    // on its exact Process and seal the unchanged OwnedGenerationScope proof.
    bool parent_after=hv_parent(r.parent,r.uid);bool unchanged=true;
    try { r.check(false,false); } catch(...) { unchanged=false; }
    if(!parent_after||!unchanged){if(!rc)rc=78;receipt["generation_completed"]=false;}
    receipt["parent_verified_after"]=parent_after;receipt["scope_unchanged_after"]=unchanged;
    receipt["observed_parent_pid_after"]=int64_t(getppid());
    receipt["native_return_code"]=rc;receipt["error"]=error;receipt["cancel_signal"]=int(interrupted);
    receipt["ended_monotonic_ns"]=hv_now();receipt["raw_sha256"]=digest(raw);receipt["raw_bytes"]=uint64_t(raw.size());
    if(!parent_after||!unchanged){std::fputs("HEPTA_VLM_REFUSED final identity changed; no output publication\n",stderr);return 78;}
    r.publish("raw.txt",raw);r.publish("native-result.json",receipt.dump()+"\n");
    std::fprintf(stderr,"HEPTA_VLM_EXIT request=%s rc=%d raw_bytes=%zu action_authorized=false\n",r.id.c_str(),rc,raw.size());
    return rc;
}

// BEGIN RESIDENT_V2_REQUEST_RESOURCES -- exercised verbatim by host resource doubles.
struct ResidentCallbackOwner{
    std::mutex mutex;
    Request *active=nullptr;
    uint32_t attached=0,detached_count=0;
    std::atomic<bool> refused{false};
    void attach(Request &request){
        std::lock_guard<std::mutex> lock(mutex);
        need(active==nullptr&&!refused,"resident callback owner is not idle");
        active=&request;++attached;
    }
    bool detach(Request &request)noexcept{
        try{
            std::lock_guard<std::mutex> lock(mutex);
            if(active!=&request){refused=true;return false;}
            active=nullptr;++detached_count;return !refused;
        }catch(...){refused=true;return false;}
    }
    bool detached(){
        std::lock_guard<std::mutex> lock(mutex);
        return active==nullptr&&!refused&&attached==detached_count;
    }
    static bool progress(float,void *data)noexcept{
        auto &owner=*static_cast<ResidentCallbackOwner *>(data);
        try{
            std::lock_guard<std::mutex> lock(owner.mutex);
            if(owner.active==nullptr||owner.refused){owner.refused=true;return false;}
            const bool ok=Request::progress(owner.active)!=0;
            if(!ok)owner.refused=true;
            return ok;
        }catch(...){owner.refused=true;return false;}
    }
    static bool abort(void *data)noexcept{return !progress(0.0f,data);}
};
struct ResidentActiveRequest{
    ResidentCallbackOwner &owner;Request &request;bool retired=false;
    ResidentActiveRequest(ResidentCallbackOwner &o,Request &r):owner(o),request(r){owner.attach(request);}
    ~ResidentActiveRequest(){if(!retired)owner.detach(request);}
    void retire(){need(!retired&&owner.detach(request),"resident callback retirement failed");retired=true;}
};
struct ResidentRequestResources{
    resident_v2_policy::Counts &counts;
    llama_model *model=nullptr;mtmd_context *vision=nullptr; // borrowed task weights only
    llama_context *context=nullptr;mtmd_bitmap *bitmap=nullptr;
    mtmd_input_chunks *chunks=nullptr;llama_sampler *sampler=nullptr;
    llama_batch_ext *decode_batch=nullptr;
    bool synchronized=false;
    explicit ResidentRequestResources(resident_v2_policy::Counts &c):counts(c){}
    ~ResidentRequestResources(){
        // Drain before freeing any image/chunk/sampler buffers, including failure paths.
        if(context)llama_synchronize(context);
        // The fresh llama context destructor synchronizes its own scheduler.
        // mtmd's image encode already used its private synchronous graph API.
        if(decode_batch){llama_batch_ext_free(decode_batch);decode_batch=nullptr;}
        if(sampler){llama_sampler_free(sampler);sampler=nullptr;++counts.samplers_freed;}
        if(chunks){mtmd_input_chunks_free(chunks);chunks=nullptr;++counts.chunks_freed;}
        if(bitmap){mtmd_bitmap_free(bitmap);bitmap=nullptr;++counts.bitmaps_freed;}
        if(context){llama_free(context);context=nullptr;++counts.contexts_freed;}
    }
    void synchronize(){need(context!=nullptr,"resident context missing");llama_synchronize(context);synchronized=true;}
    ResidentRequestResources(const ResidentRequestResources&)=delete;
    ResidentRequestResources &operator=(const ResidentRequestResources&)=delete;
};
// END RESIDENT_V2_REQUEST_RESOURCES

common_json resident_memory_sample(const char *phase){
    common_json sample={{"phase",phase},{"sample_monotonic_ns",hv_now()},
        {"process_rss_bytes",nullptr},{"process_hwm_bytes",nullptr},{"system_mem_available_bytes",nullptr},
        {"source","proc-self-status-and-proc-meminfo"},{"is_model_peak_memory_proof",false}};
    const auto read=[&](const char *path,const char *prefix,const char *field){
        FILE *file=std::fopen(path,"re");if(!file)return;
        char line[512];size_t seen=0;
        while(std::fgets(line,sizeof(line),file)&&seen<16384){
            seen+=std::strlen(line);const size_t n=std::strlen(prefix);
            if(std::strncmp(line,prefix,n))continue;
            unsigned long long kib=0;char unit[8]={0},extra=0;
            if(std::sscanf(line+n," %llu %7s %c",&kib,unit,&extra)==2
                    &&!std::strcmp(unit,"kB")&&kib<=UINT64_MAX/1024)
                sample[field]=uint64_t(kib)*1024;
            break;
        }
        std::fclose(file);
    };
    read("/proc/self/status","VmRSS:","process_rss_bytes");
    read("/proc/self/status","VmHWM:","process_hwm_bytes");
    read("/proc/meminfo","MemAvailable:","system_mem_available_bytes");
    return sample;
}
// Diagnostics use stderr only: the v2 receipt/control schemas stay unchanged.
// VmHWM is process-lifetime RSS high water, not HTP/OpenCL or global peak proof.
void resident_log_memory(const Request &r,const char *phase)noexcept{
    try{
        auto sample=resident_memory_sample(phase);
        sample["generation"]=r.generation;sample["task_id"]=r.task;sample["request_id"]=r.id;
        sample["diagnostic_only"]=true;sample["memory_admission_granted"]=false;
        const auto bytes=sample.dump();
        std::fprintf(stderr,"HEPTA_VLM_MEMORY_POINT v=1 %s\n",bytes.c_str());
    }catch(...){
        std::fprintf(stderr,"HEPTA_VLM_MEMORY_POINT v=1 generation=%s request=%s phase=%s unavailable=true\n",
            r.generation.c_str(),r.id.c_str(),phase);
    }
}
// BEGIN RESIDENT_RETIREMENT_PURGE -- this exact function is exercised on host ports.
void resident_purge_idle_allocator(const Request &r)noexcept{
    resident_log_memory(r,"idle_before_allocator_purge");
    const uint64_t began=hv_now();
    const int result=mallopt(M_PURGE_ALL,0);
    const uint64_t ended=hv_now();
    const bool valid=began>0&&ended>=began;
    std::fprintf(stderr,"HEPTA_VLM_ALLOCATOR_PURGE v=1 generation=%s request=%s option=M_PURGE_ALL return=%d began_ns=%llu ended_ns=%llu elapsed_ns=%llu clock_valid=%s memory_admission_granted=false\n",
        r.generation.c_str(),r.id.c_str(),result,
        static_cast<unsigned long long>(began),static_cast<unsigned long long>(ended),
        static_cast<unsigned long long>(valid?ended-began:0),valid?"true":"false");
    resident_log_memory(r,"idle_after_allocator_purge");
}
// END RESIDENT_RETIREMENT_PURGE

common_json resident_counts(const resident_v2_policy::Counts &c){
    return {{"model_hash_rounds",c.model_hash_rounds},{"runtime_hash_rounds",c.runtime_hash_rounds},
        {"model_loads",c.model_loads},{"vision_loads",c.vision_loads},
        {"contexts_created",c.contexts_created},{"contexts_freed",c.contexts_freed},
        {"bitmaps_created",c.bitmaps_created},{"bitmaps_freed",c.bitmaps_freed},
        {"chunks_created",c.chunks_created},{"chunks_freed",c.chunks_freed},
        {"samplers_created",c.samplers_created},{"samplers_freed",c.samplers_freed}};
}

struct ResidentSession{
    // Declared first: all SDK objects and callback registrations die before their owner.
    ResidentCallbackOwner callbacks;
    pid_t parent=0;uid_t uid=0;
    std::string files,generation,task,task_generation,directory,native_dir;
    const Profile *profile=nullptr;
    std::vector<Directory> directories;
    std::unique_ptr<Held> identity_file;
    std::vector<std::unique_ptr<Held>> retained;
    resident_v2_policy::Cycle cycle;
    resident_v2_policy::Counts counts;
    std::unique_ptr<BackendLifecycle> backend;
    std::array<ggml_backend_dev_t,2> devices{{nullptr,nullptr}};
    llama_model *model=nullptr;mtmd_context *vision=nullptr;ggml_backend_t vision_backend=nullptr;
    ggml_backend_dev_t htp=nullptr,gpu=nullptr;
    uint32_t model_frees=0,vision_frees=0,backend_inits=0,backend_frees=0;
    std::vector<common_json> requests;
    uint32_t request_context_tokens=0;bool model_only_qualification=false;
    ResidentSession()=default;
    ResidentSession(const ResidentSession&)=delete;
    ResidentSession &operator=(const ResidentSession&)=delete;
    ~ResidentSession(){close_weights();}
    void add_directory(const std::string &path){
        Directory d{path,{}};need(hv_private_directory(path.c_str(),&d.before),"resident scope is not private");
        directories.push_back(d);
    }
    void check(bool signals=true)const{
        if(signals&&interrupted)throw Failure(130,"resident task cancelled");
        need(hv_parent(parent,uid),"resident App parent changed");
        need(identity_file&&hv_unchanged(&identity_file->input),"resident generation identity changed");
        for(const auto &h:retained)need(hv_unchanged(&h->input),"resident pinned file identity changed");
        for(const auto &d:directories){
            struct stat current{};
            need(hv_private_directory(d.path.c_str(),&current)&&current.st_dev==d.before.st_dev
                &&current.st_ino==d.before.st_ino&&current.st_uid==d.before.st_uid
                &&current.st_gid==d.before.st_gid&&current.st_mode==d.before.st_mode,"resident private directory changed");
        }
    }
    void close_weights(){
        if(vision){mtmd_free(vision);vision=nullptr;++vision_frees;}
        if(vision_backend){ggml_backend_free(vision_backend);vision_backend=nullptr;}
        if(model){llama_model_free(model);model=nullptr;++model_frees;}
        if(backend){backend.reset();++backend_frees;}
    }
    void bind_pins(Request &r,const std::vector<Held *> &fresh){
        const size_t runtime_count=sizeof(runtime_pins)/sizeof(runtime_pins[0]);
        need(fresh.size()==runtime_count+2,"complete resident runtime/model pin set required");
        for(size_t i=0;i<fresh.size();++i){
            const Pin &pin=i<runtime_count?runtime_pins[i]:i==runtime_count?profile->model:profile->projector;
            const std::string expected=(i<runtime_count?native_dir:files+"/"+profile->directory)+"/"+pin.name;
            need(fresh[i]&&fresh[i]->path==expected
                &&fresh[i]->input.before.st_size==static_cast<off_t>(pin.bytes)
                &&!std::strcmp(fresh[i]->input.digest,pin.sha),"resident ordered runtime/model pin membership differs");
        }
        if(retained.empty()){
            for(Held *value:fresh){
                auto found=std::find_if(r.held.begin(),r.held.end(),[&](const auto &p){return p.get()==value;});
                need(found!=r.held.end(),"original resident pin missing");
                retained.push_back(std::move(*found));r.held.erase(found);
                r.task_held.push_back(value);
            }
        }else{
            need(retained.size()==fresh.size(),"resident pin membership differs");
            for(size_t i=0;i<fresh.size();++i){
                const auto &old=*retained[i];const auto &now=*fresh[i];
                need(old.path==now.path&&hv_unchanged(&old.input)&&hv_unchanged(&now.input)
                    &&old.input.before.st_dev==now.input.before.st_dev
                    &&old.input.before.st_ino==now.input.before.st_ino
                    &&old.input.before.st_size==now.input.before.st_size
                    &&!std::strcmp(old.input.digest,now.input.digest),"resident full SHA no longer names held file");
            }
        }
        r.model=retained[runtime_count].get();r.projector=retained[runtime_count+1].get();r.check();check();
    }
};
void configure_resident(ResidentSession &s,int argc,char **argv){
    need(argc==16&&!std::strcmp(argv[1],"--serve-vlm-task-v2"),"exact resident arguments required");
    const char *keys[]={"--expected-parent-pid","--expected-app-uid","--app-files-dir","--generation",
        "--task-id","--model-profile","--task-generation"};
    for(int i=0;i<7;++i)need(!std::strcmp(argv[2+i*2],keys[i]),"resident argument order differs");
    s.parent=static_cast<pid_t>(decimal(argv[3],INT_MAX));s.uid=static_cast<uid_t>(decimal(argv[5],INT_MAX));
    s.files=argv[7];s.generation=argv[9];s.task=argv[11];s.task_generation=argv[15];
    need(s.parent>1&&s.uid>=10000&&hv_id(s.generation.c_str())&&hv_id(s.task.c_str())
        &&hv_id(s.task_generation.c_str())&&s.generation!=s.task&&s.task_generation!=s.task
        &&s.task_generation!=s.generation,"resident original identities invalid");
    for(const auto &p:profiles)if(!std::strcmp(p.id,argv[13]))s.profile=&p;
    need(s.profile&&hv_parent(s.parent,s.uid)&&hv_arm_parent(s.parent),"resident model or direct App parent invalid");
    s.directory=s.files+"/runs/"+s.generation;
    for(const auto &p:{s.files,s.files+"/runs",s.directory,s.directory+"/vlm",s.files+"/"+s.profile->directory})s.add_directory(p);
    need(hv_scope_enter(s.directory.c_str(),s.generation.c_str(),s.task.c_str(),s.parent),"resident generation scope unavailable");
    s.identity_file=std::make_unique<Held>(s.directory+"/worker-generation.identity");
    need(hv_read(&s.identity_file->input,s.identity_file->path.c_str(),2047,1),"resident generation identity unreadable");
    const char *native=std::getenv("HEPTA_LOCAL_NATIVE_LIB_DIR");char real[PATH_MAX],exe[PATH_MAX];
    need(native&&realpath(native,real)&&!std::strcmp(native,real),"resident installed library directory differs");
    ssize_t n=readlink("/proc/self/exe",exe,sizeof(exe)-1);need(n>0&&size_t(n)<sizeof(exe)-1,"resident executable unavailable");
    exe[n]=0;char *slash=std::strrchr(exe,'/');need(slash,"resident executable path invalid");*slash=0;
    need(!std::strcmp(exe,native),"resident worker outside installed library directory");s.native_dir=native;s.check();
}
std::string resident_read_control(ResidentSession &s){
    std::string line;
    while(true){
        s.check();need(s.callbacks.detached(),"resident control read with live/refused callback");
        pollfd fd{STDIN_FILENO,POLLIN,0};int ready=poll(&fd,1,100);
        if(ready<0&&errno==EINTR)continue;
        need(ready>=0,"resident control poll failed");if(!ready)continue;
        need(!(fd.revents&(POLLERR|POLLNVAL)),"resident control channel failed");
        unsigned char c=0;ssize_t n=read(STDIN_FILENO,&c,1);
        if(n<0&&errno==EINTR)continue;
        need(n==1,"resident control EOF or read failed");
        if(c=='\n'){need(!line.empty(),"empty resident control frame");return line;}
        need(c>=32&&c<=126&&line.size()<resident_v2_policy::maximum_frame_bytes,"resident control frame bound");
        line.push_back(char(c));
    }
}
void resident_send_control(const std::string &frame){
    need(!frame.empty()&&frame.size()<=resident_v2_policy::maximum_frame_bytes
        &&frame.find('\n')==std::string::npos,"invalid resident response frame");
    need(std::fwrite(frame.data(),1,frame.size(),stdout)==frame.size()&&std::fputc('\n',stdout)!=EOF
        &&std::fflush(stdout)==0,"resident response publication failed");
}
Request parse_resident_request(ResidentSession &s,const resident_v2_policy::Command &command){
    s.check();Request r;r.parent=s.parent;r.uid=s.uid;r.files=s.files;r.generation=s.generation;
    r.task=s.task;r.id=command.request;r.profile=s.profile;r.native_dir=s.native_dir;
    r.generation_dir=s.directory;r.directory=s.directory+"/vlm/"+r.id;
    for(const auto &p:{r.files,r.files+"/runs",r.generation_dir,r.generation_dir+"/vlm",r.directory,
            r.files+"/"+r.profile->directory})r.add_directory(p);
    for(const auto &h:s.retained)r.task_held.push_back(h.get());
    auto identity=std::make_unique<Held>(r.generation_dir+"/worker-generation.identity");
    need(hv_read(&identity->input,identity->path.c_str(),2047,1)
        &&!std::strcmp(identity->input.digest,s.identity_file->input.digest),"resident current generation identity differs");
    r.generation_identity=identity.get();r.held.push_back(std::move(identity));
    r.manifest=r.read("request.json",16384,true);
    need(command.manifest_sha==r.manifest->input.digest,"resident control manifest hash differs");
    const std::string original=r.manifest->str();const common_json j=common_json::parse(original);
    need(j.is_object()&&j.size()==17+(j.contains("model_only_qualification")?1:0)+(j.contains("general_gui_owl_context")?1:0)
            &&(j.dump()==original||j.dump()+"\n"==original),"resident manifest canonical membership");
    need(text(j,"schema")=="hepta.vlm.request.v2"&&text(j,"profile")==r.profile->id
        &&text(j,"request_id")==r.id&&text(j,"generation")==r.generation&&text(j,"task_id")==r.task
        &&text(j,"task_generation")==s.task_generation&&text(j,"request_nonce")==command.nonce
        &&integer(j,"request_sequence",1,64)==command.sequence,"resident request identity differs");
    r.maximum=int(integer(j,"max_tokens",1,256));r.width=int(integer(j,"image_width",1,8192));
    r.height=int(integer(j,"image_height",1,8192));need(int64_t(r.width)*r.height<=24000000,"resident image pixel bound");
    r.began=hv_now();r.deadline=uint64_t(integer(j,"deadline_monotonic_ns",1,INT64_MAX));
    need(r.began&&r.deadline>r.began&&r.deadline-r.began<=resident_v2_policy::maximum_request_ns,"original resident deadline invalid");
    r.owner=r.read("owner.json",131072,true);r.prompt=r.read("prompt.txt",131072,true);
    r.system=r.read("system.txt",65536,true);r.image=r.read("screen.png",kImageLimit,false);
    r.grammar=r.read("decision.gbnf",262144,true);
    require_gui_owl_transport(r);
    require_request_context(r,j);
    if(command.sequence==1){s.request_context_tokens=r.context_tokens;s.model_only_qualification=r.model_only_qualification;}
    else need(hepta_vlm_model_only::same_task_context(s.request_context_tokens,s.model_only_qualification,
                r.context_tokens,r.model_only_qualification),"resident request context/domain changed");
    const std::pair<const char *,Held *> hashes[]={{"owner_sha256",r.owner},{"prompt_sha256",r.prompt},
        {"system_sha256",r.system},{"image_sha256",r.image},{"grammar_sha256",r.grammar}};
    for(const auto &h:hashes){const auto sha=text(j,h.first);need(sha_valid(sha)&&sha==h.second->input.digest,"resident input content hash differs");}
    r.binding=common_json::parse(r.owner->str());const auto &o=r.binding;
    need(o.is_object()&&text(o,"schema")=="hepta.vlm.current-frame.v2"
        &&text(o,"task_id")==r.task&&text(o,"generation")==r.generation&&text(o,"request_id")==r.id
        &&text(o,"task_generation")==s.task_generation&&text(o,"request_nonce")==command.nonce
        &&integer(o,"request_sequence",1,64)==command.sequence
        &&text(o,"scope_token")==std::getenv("HEPTA_WORKER_SCOPE_TOKEN")
        &&text(o,"image_sha256")==r.image->input.digest&&text(o,"grammar_sha256")==r.grammar->input.digest
        &&integer(o,"image_width",1,8192)==r.width&&integer(o,"image_height",1,8192)==r.height,"resident frame owner differs");
    (void)text(o,"observation_id",128);(void)text(o,"background_generation",128);(void)text(o,"package_name",256);
    need(sha_valid(text(o,"task_owner_sha256",64)),"resident task owner digest invalid");
    (void)integer(o,"display_id",1,INT_MAX);(void)integer(o,"window_id",0,INT_MAX);
    (void)integer(o,"rotation",0,3);(void)integer(o,"captured_elapsed_ms",1,INT64_MAX);
    const unsigned char *png=r.image->input.bytes;const unsigned char magic[]={137,80,78,71,13,10,26,10};
    need(r.image->input.size>=33&&!std::memcmp(png,magic,8)&&!std::memcmp(png+12,"IHDR",4),"resident original PNG required");
    auto be=[](const unsigned char *p){return(uint32_t(p[0])<<24)|(uint32_t(p[1])<<16)|(uint32_t(p[2])<<8)|p[3];};
    need(be(png+8)==13&&be(png+16)==uint32_t(r.width)&&be(png+20)==uint32_t(r.height),"resident original PNG geometry differs");
    r.bound=true;r.check();s.check();return r;
}

void tokenize_resident(Request &r, ResidentRequestResources &per, const common_chat_prompt &prompt) {
    struct Segment { std::string text; bool parse_special; bool media; };
    std::vector<Segment> segments;size_t markers=0;
    const std::string marker=mtmd_default_marker();
    for(const auto &part:prompt.parts) {
        size_t start=0,pos;
        while((pos=part.text.find(marker,start))!=std::string::npos) {
            segments.push_back({part.text.substr(start,pos-start),!part.is_input(),false});
            segments.push_back({"",false,true});++markers;start=pos+marker.size();
        }
        segments.push_back({part.text.substr(start),!part.is_input(),false});
    }
    need(markers==1,"exactly one original image marker required");
    std::vector<mtmd_input_text> texts(segments.size());
    std::vector<mtmd_input_part> parts(segments.size());
    std::vector<const mtmd_input_part *> pointers;
    for(size_t i=0;i<segments.size();++i) {
        auto &s=segments[i];
        if(s.media)parts[i]={nullptr,per.bitmap};
        else {texts[i]={s.text.c_str(),s.text.size(),false,s.parse_special};parts[i]={&texts[i],nullptr};}
        pointers.push_back(&parts[i]);
    }
    r.check();per.chunks=mtmd_input_chunks_init();need(per.chunks,"chunk allocation failed");++per.counts.chunks_created;
    need(mtmd_tokenize_from_parts(per.vision,per.chunks,pointers.data(),pointers.size(),true)==0,"multimodal tokenization failed");
}

void infer_resident(Request &r,ResidentSession &s,common_json &output,std::string &raw){
    hepta_vlm::StageClock phase(hv_now,r.generation.c_str(),r.id.c_str());
    output["memory_samples"]=common_json::array();
    const auto memory=[&](const char *name){output["memory_samples"].push_back(resident_memory_sample(name));r.check();};
    memory("before_weights_load_or_reuse");
    phase.enter("runtime_hash");std::vector<Held *> fresh;
    for(const auto &pin:runtime_pins)fresh.push_back(r.pin(r.native_dir,pin,false));
    output["runtime_files_full_sha_verified"]=true;++s.counts.runtime_hash_rounds;
    phase.enter("model_hash");
    fresh.push_back(r.pin(r.files+"/"+r.profile->directory,r.profile->model,true));
    fresh.push_back(r.pin(r.files+"/"+r.profile->directory,r.profile->projector,true));
    output["model_files_full_sha_verified"]=true;++s.counts.model_hash_rounds;
    s.bind_pins(r,fresh);r.check();
    output["full_sha_descriptor_binding"]="fresh-held-fd-same-file-as-task-held-fd";
    const bool reuse=s.model!=nullptr;
    need(!reuse||(s.vision&&s.vision_backend&&s.backend),"partial resident model cannot be reused");
    output["weights_reused"]=reuse;output["kv_reused"]=false;output["image_embedding_reused"]=false;
    if(!s.backend){
        phase.enter("backend_init");
        need(setenv("ADSP_LIBRARY_PATH",r.native_dir.c_str(),1)==0,"resident ADSP path setup failed");
        need(unsetenv("GGML_HEXAGON_NDEV")==0&&setenv("GGML_HEXAGON_DEVICES","1",1)==0,
            "resident single HTP device setup failed");
        need(hepta_vlm013_configure_hexagon(),"explicit Hexagon configuration readback failed");
    const auto selected=hepta_vlm::require_linked_backends();
        s.backend=std::make_unique<BackendLifecycle>();++s.backend_inits;
        s.htp=selected.htp;s.gpu=selected.vision;s.devices={{s.htp,nullptr}};
    }
    need(s.htp&&s.gpu&&!std::strcmp(ggml_backend_dev_name(s.htp),"HTP0")
        &&!std::strcmp(ggml_backend_dev_name(s.gpu),"GPUOpenCL")
        &&ggml_backend_dev_type(s.htp)!=GGML_BACKEND_DEVICE_TYPE_CPU
        &&ggml_backend_dev_type(s.gpu)!=GGML_BACKEND_DEVICE_TYPE_CPU,"resident strict devices unavailable");
    output["lm_device"]=ggml_backend_dev_name(s.htp);output["vision_device"]=ggml_backend_dev_name(s.gpu);
    output["lm_device_description"]=ggml_backend_dev_description(s.htp);
    output["vision_device_description"]=ggml_backend_dev_description(s.gpu);
    const auto model_fd=r.model->fdpath(),projector_fd=r.projector->fdpath();
    if(!s.model){
        phase.enter("language_model_load");
        auto params=llama_model_default_params();params.devices=s.devices.data();params.n_gpu_layers=-1;
        params.split_mode=LLAMA_SPLIT_MODE_NONE;params.main_gpu=0;params.load_mode=LLAMA_LOAD_MODE_NONE;
        params.progress_callback=ResidentCallbackOwner::progress;params.progress_callback_user_data=&s.callbacks;
        s.model=llama_model_load_from_file(model_fd.c_str(),params);need(s.model,"resident HTP0 model load failed");
        ++s.counts.model_loads;r.check();memory("after_language_weights_load");
    }
    ResidentRequestResources per(s.counts);per.model=s.model;
    phase.enter("language_metadata");
    need(meta(per.model,"general.architecture")==r.profile->architecture,"pinned architecture differs");
    std::string pre;
    if(!std::strcmp(r.profile->id,"gemma4-e2b-qat-q4_0-vl")) {
        // The exact pinned Gemma4 file has no pre-tokenizer key. A present
        // empty or arbitrary value is not equivalent to that recorded absence.
        std::array<char,2> absent{};
        need(llama_model_meta_val_str(per.model,"tokenizer.ggml.pre",absent.data(),absent.size())<0,
            "pinned Gemma4 pre-tokenizer key must be absent");
        need(meta(per.model,"tokenizer.ggml.model")=="gemma4","pinned Gemma4 tokenizer model differs");
    } else pre=meta(per.model,"tokenizer.ggml.pre");
    if(r.profile->tokenizer_pre)need(pre==r.profile->tokenizer_pre,"pinned tokenizer pre differs");
    const char *source=llama_model_chat_template(per.model,nullptr);need(source,"GGUF chat template unavailable");
    size_t source_bytes=strnlen(source,65537);need(source_bytes&&source_bytes<=65536,"chat template bound exceeded");
    const std::string source_sha=digest(source,source_bytes);
    if(r.profile->template_sha)need(source_sha==r.profile->template_sha,"GGUF template SHA differs");
    output["architecture"]=r.profile->architecture;output["tokenizer_pre"]=pre;
    output["tokenizer_model"]=meta(per.model,"tokenizer.ggml.model");
    output["chat_template_sha256"]=source_sha;output["chat_template_bytes"]=uint64_t(source_bytes);
    r.publish("gguf-chat-template.jinja",{source,source_bytes});
    memory("before_context_init");
    auto context_params=llama_context_default_params();
    context_params.n_ctx=r.context_tokens;context_params.n_batch=kBatch;context_params.n_ubatch=kUbatch;
    context_params.n_seq_max=1;context_params.n_outputs_max=1;context_params.n_outputs_max_per_seq=1;
    context_params.n_threads=4;context_params.n_threads_batch=4;
    context_params.flash_attn_type=LLAMA_FLASH_ATTN_TYPE_ENABLED;
    context_params.offload_kqv=true;context_params.op_offload=true;
    context_params.abort_callback=ResidentCallbackOwner::abort;context_params.abort_callback_data=&s.callbacks;
    phase.enter("language_context_init");
    per.context=llama_init_from_model(per.model,context_params);need(per.context,"resident fresh HTP0 context failed");
    ++s.counts.contexts_created;need(llama_n_ctx(per.context)==r.context_tokens,"resident context capacity differs");
    r.check();memory("after_context_init");
    if(!s.vision){
        phase.enter("vision_backend_init");r.check();
        s.vision_backend=ggml_backend_dev_init(s.gpu,nullptr);
        need(s.vision_backend&&ggml_backend_get_device(s.vision_backend)==s.gpu,
            "resident explicit GPUOpenCL initialization failed");
        auto vision_params=mtmd_context_params_default();
        vision_params.use_gpu=true;vision_params.device=s.gpu;vision_params.n_threads=4;
        vision_params.warmup=false;vision_params.image_max_tokens=1024;
        vision_params.flash_attn_type=context_params.flash_attn_type;
        vision_params.progress_callback=ResidentCallbackOwner::progress;
        vision_params.progress_callback_user_data=&s.callbacks;
        phase.enter("vision_model_load");
        s.vision=mtmd_init_from_file(projector_fd.c_str(),s.model,vision_params);
        need(s.vision,"resident GPUOpenCL vision load failed");++s.counts.vision_loads;
        need(mtmd_support_vision(s.vision),"resident projector has no vision");r.check();
        memory("after_vision_weights_load_with_context");
    }
    per.vision=s.vision;
    output["vision_max_allocation_bytes"]=uint64_t(ggml_backend_buft_get_max_size(ggml_backend_dev_buffer_type(s.gpu)));
    phase.enter("original_image_decode");
    auto bitmap=mtmd_helper_bitmap_init_from_buf(per.vision,r.image->input.bytes,r.image->input.size,false,mtmd_helper_init_opt_default());
    per.bitmap=bitmap.bitmap;if(per.bitmap)++s.counts.bitmaps_created;
    if(bitmap.video_ctx){mtmd_helper_video_free(bitmap.video_ctx);throw std::runtime_error("video input forbidden");}
    need(per.bitmap&&!mtmd_bitmap_is_audio(per.bitmap)&&mtmd_bitmap_get_data(per.bitmap)
        && mtmd_bitmap_get_nx(per.bitmap)==uint32_t(r.width)&&mtmd_bitmap_get_ny(per.bitmap)==uint32_t(r.height),"original image decode geometry differs");
    mtmd_bitmap_set_id(per.bitmap,r.image->input.digest);mtmd_bitmap_set_mergeable(per.bitmap,false);
    resident_log_memory(r,"after_original_image_decode");
    phase.enter("chat_template");
    auto templates=common_chat_templates_init(per.model,"");need(bool(templates),"GGUF chat template initialization failed");
    // Keep the pinned SDK C++ runtime; obtain wall time through the Android C ABI.
    struct timespec wall_time{};
    need(clock_gettime(CLOCK_REALTIME,&wall_time)==0,"template wall clock unavailable");
    const auto template_now=std::chrono::system_clock::time_point(
        std::chrono::duration_cast<std::chrono::system_clock::duration>(
            std::chrono::seconds(wall_time.tv_sec)+std::chrono::nanoseconds(wall_time.tv_nsec)));
    common_chat_templates_inputs chat{
        {}, {}, {}, true, COMMON_CHAT_CONTINUATION_NONE, true,
        {}, COMMON_CHAT_TOOL_CHOICE_AUTO, false, COMMON_REASONING_FORMAT_NONE,
        false, template_now, {}, false, false, true};
    chat.enable_thinking=general_sico_thinking(r);chat.force_pure_content=true;chat.use_jinja=true;
    chat.add_generation_prompt=true;
    output["template_now_unix_ms"]=int64_t(std::chrono::duration_cast<std::chrono::milliseconds>(chat.now.time_since_epoch()).count());
    common_chat_msg system;system.role="system";system.content=r.system->str();
    common_chat_msg user;user.role="user";const auto user_text=r.prompt->str();
    const std::string marker=mtmd_default_marker();
    need(system.content.find(marker)==std::string::npos&&user_text.find(marker)==std::string::npos,"input contains reserved media marker");
    user.content_parts={{"media_marker",marker,""},{"text",user_text,""}};
    chat.messages={std::move(system),std::move(user)};
    const auto rendered=common_chat_templates_apply(templates.get(),chat);
    const auto formatted=rendered.prompt.str();need(!formatted.empty()&&formatted.size()<=1048576,"formatted prompt bound exceeded");
    output["formatted_prompt_sha256"]=digest(formatted);r.publish("formatted-prompt.txt",formatted);
    phase.enter("tokenize_and_admit");
    tokenize_resident(r,per,rendered.prompt);
    // BEGIN HEPTA_RESIDENT_CAPACITY_COUNT
    const size_t n_tokens=mtmd_helper_get_n_tokens(per.chunks);const llama_pos n_pos=mtmd_helper_get_n_pos(per.chunks);
    size_t images=0,image_tokens=0,sum_tokens=0;llama_pos sum_pos=0;
    common_json chunks=common_json::array();
    CapacityDiagnostics capacity{r.id,r.task,r.generation,r.context_tokens,unsigned(r.maximum),mtmd_input_chunks_size(per.chunks),n_tokens,n_pos};
    try{
    for(size_t i=0;i<mtmd_input_chunks_size(per.chunks);++i) {
        const auto *c=mtmd_input_chunks_get(per.chunks,i);auto kind=mtmd_input_chunk_get_type(c);
        const auto nt=mtmd_input_chunk_get_n_tokens(c);const auto np=mtmd_input_chunk_get_n_pos(c);
        capacity.next(i,int(kind),nt,np);
        need(np>=0&&nt<=r.context_tokens&&sum_tokens<=r.context_tokens-nt&&sum_pos<=int(r.context_tokens)-np,"chunk bound exceeded");
        common_json item={{"index",uint64_t(i)},{"type",int(kind)},{"tokens",uint64_t(nt)},{"positions",np}};
        if(kind==MTMD_INPUT_CHUNK_TYPE_IMAGE){++images;image_tokens+=nt;const char *id=mtmd_input_chunk_get_id(c);
            need(id&&std::string(id)==r.image->input.digest,"chunk image identity differs");item["image_sha256"]=id;}
        else if(kind==MTMD_INPUT_CHUNK_TYPE_TEXT){size_t count=0;const auto *tokens=mtmd_input_chunk_get_tokens_text(c,&count);
            need(count==nt&&(tokens||!count),"text chunk mismatch");item["token_ids_sha256_le32"]=digest(tokens,count*sizeof(llama_token));}
        else throw std::runtime_error("non-image media chunk forbidden");
        sum_tokens+=nt;sum_pos+=np;chunks.push_back(item);
        capacity.counted(i+1,sum_tokens,sum_pos,image_tokens);
    }
    }catch(...){capacity.log(false);throw;}
    capacity.log(true);
    need(images>0&&n_tokens==sum_tokens&&n_pos==sum_pos
        && hepta_vlm_model_only::admit(n_tokens,n_pos,image_tokens,unsigned(r.maximum),r.context_tokens,r.model_only_qualification),
        "full multimodal context admission failed");
    output["prompt_tokens"]=uint64_t(n_tokens);output["prompt_positions"]=n_pos;
    output["image_tokens"]=uint64_t(image_tokens);output["output_reserved_tokens"]=r.maximum;
    const auto chunk_json=chunks.dump();r.publish("chunks.json",chunk_json+"\n");output["chunks_sha256"]=digest(chunk_json+"\n");
    output["full_multimodal_admission_passed"]=true;r.check();
    // END HEPTA_RESIDENT_CAPACITY_COUNT
    // No re-tokenization, truncation, KV shifting, or second chunk object occurs
    // between admission and this exact evaluation call.
    llama_pos past=0;
    resident_log_memory(r,"before_multimodal_prefill");
    phase.enter("multimodal_prefill");
    const int eval_rc=mtmd_helper_eval_chunks(per.vision,per.context,per.chunks,0,0,kBatch,true,&past);
    output["prefill_return_code"]=eval_rc;output["prefill_positions"]=past;
    need(eval_rc==0&&past==n_pos,"same-chunk prefill failed or positions differ");r.check();
    resident_log_memory(r,"after_multimodal_prefill");
    output["same_chunks_counted_and_evaluated"]=true;
    phase.enter("constrained_decode");
    const auto *vocab=llama_model_get_vocab(per.model);need(vocab,"model vocabulary missing");
    per.sampler=llama_sampler_chain_init(llama_sampler_chain_default_params());need(per.sampler,"sampler allocation failed");++s.counts.samplers_created;
    auto grammar=llama_sampler_init_grammar(vocab,r.grammar->str().c_str(),"root");need(grammar,"current frame GBNF rejected");
    llama_sampler_chain_add(per.sampler,grammar);llama_sampler_chain_add(per.sampler,llama_sampler_init_greedy());
    per.decode_batch=llama_batch_ext_init(per.context);
    need(per.decode_batch,"decode batch allocation failed");
    int generated=0;bool eog=false;
    for(int i=0;i<r.maximum;++i) {
        r.check();const llama_token token=llama_sampler_sample(per.sampler,per.context,-1);
        need(token>=0,"sampling failed");++generated;
        if(llama_vocab_is_eog(vocab,token)){eog=true;break;}
        std::vector<char> piece(256);int32_t n=llama_token_to_piece(vocab,token,piece.data(),int32_t(piece.size()),0,true);
        if(n<0){need(n!=INT32_MIN&&size_t(-n)<=kRawLimit,"token piece bound exceeded");piece.resize(size_t(-n));n=llama_token_to_piece(vocab,token,piece.data(),int32_t(piece.size()),0,true);}
        need(n>=0&&raw.size()+size_t(n)<=kRawLimit,"raw output bound exceeded");raw.append(piece.data(),size_t(n));
        need(past<int(r.context_tokens),"decoder context capacity exhausted");
        llama_batch_ext_clear(per.decode_batch);
        const int32_t idx=llama_batch_ext_add_token(per.decode_batch,0,token);
        need(idx>=0,"decode token admission failed");
        llama_pos pos=past;
        need(llama_batch_ext_set_pos(per.decode_batch,idx,&pos),"decode position admission failed");
        need(llama_batch_ext_set_output_logits(per.decode_batch,idx,true),"decode logits admission failed");
        const int rc=llama_process(per.context,LLAMA_PROCESS_TYPE_DECODE,per.decode_batch);
        need(rc==0,"HTP0 decode failed");++past;
    }
    output["generated_tokens_including_eog"]=generated;output["eog_observed"]=eog;
    output["generation_completed"]=eog;output["final_position"]=past;
    need(hv_utf8(reinterpret_cast<const unsigned char *>(raw.data()),raw.size()),"raw output is not complete UTF-8");
    if(!eog)throw Failure(65,"token_limit");
    need(!raw.empty(),"empty model output");r.check();
    resident_log_memory(r,"after_constrained_decode");
    s.cycle.begin_retirement(hv_now());
    phase.enter("request_resource_teardown");
    per.synchronize();r.check();
    output["language_scheduler_synchronized"]=per.synchronized;
    output["vision_graph_synchronous_return"]=true;
}

common_json resident_result(Request &r,ResidentSession &s,const resident_v2_policy::Command &command){
    common_json output={{"schema","hepta.vlm.result.v2"},{"request_id",r.id},{"task_id",r.task},
        {"generation",r.generation},{"scope_token",std::getenv("HEPTA_WORKER_SCOPE_TOKEN")},
        {"profile",r.profile->id},{"request_sha256",r.manifest->input.digest},{"owner_sha256",r.owner->input.digest},
        {"image_sha256",r.image->input.digest},{"grammar_sha256",r.grammar->input.digest},
        {"prompt_sha256",r.prompt->input.digest},{"system_sha256",r.system->input.digest},
        {"generation_identity_sha256",r.generation_identity->input.digest},
        {"app_uid",uint64_t(r.uid)},{"app_pid",int64_t(r.parent)},{"worker_pid",int64_t(getpid())},
        {"expected_app_uid",uint64_t(r.uid)},{"expected_parent_pid",int64_t(r.parent)},
        {"app_start_ticks",decimal(std::getenv("HEPTA_WORKER_SCOPE_PARENT_START"),UINT64_MAX)},
        {"boot_id",std::getenv("HEPTA_WORKER_SCOPE_BOOT")},{"parent_death_signal",int(SIGKILL)},
        {"parent_verified_before",true},{"private_scope_verified_before",true},
        {"observed_parent_pid_before",int64_t(getppid())},
        {"model_sha256",r.profile->model.sha},{"projector_sha256",r.profile->projector.sha},
        {"model_filename",r.profile->model.name},{"model_bytes",r.profile->model.bytes},
        {"projector_filename",r.profile->projector.name},{"projector_bytes",r.profile->projector.bytes},
        {"model_files_full_sha_verified",false},{"runtime_files_full_sha_verified",false},
        {"image_width",r.width},{"image_height",r.height},{"current_frame",r.binding},
        {"context_tokens",r.context_tokens},{"max_output_tokens",r.maximum},{"image_max_tokens",1024},
        {"started_monotonic_ns",r.began},{"deadline_monotonic_ns",r.deadline},
        {"sampler","current-frame-gbnf-then-greedy"},{"grammar_root","root"},
        {"template_enable_thinking",general_sico_thinking(r)},{"native_tools_argument",false},
        {"automatic_device_fallback",false},{"zero_cpu_operations_proven",false},
        {"same_chunks_counted_and_evaluated",false},{"context_shift_used",false},
        {"input_image_transformed_by_worker",false},{"mtmd_internal_image_preprocessing",true},
        {"actions_dispatched",false},{"action_authorized",false},{"business_completion_verified",false},
        {"generation_completed",false},{"full_multimodal_admission_passed",false},
        {"process_exit_observed",false},{"cleanup_known",false}};
    output["task_generation"]=s.task_generation;output["request_sequence"]=command.sequence;
    output["request_nonce"]=command.nonce;output["lifecycle_mode"]="task-resident-v2";
    return output;
}
int execute_resident_request(ResidentSession &s,const resident_v2_policy::Command &command){
    Request r=parse_resident_request(s,command);
    s.cycle.start(command,r.deadline,hv_now());ResidentActiveRequest active(s.callbacks,r);
    common_json output=resident_result(r,s,command);
    std::string raw,error="none";int rc=0;
    uint64_t resources_destroyed=0,callback_detached=0,idle=0;
    try{
        infer_resident(r,s,output,raw);
        // infer_resident's local objects have really been destroyed before this timestamp.
        resources_destroyed=hv_now();r.check();s.check();
        active.retire();callback_detached=hv_now();r.check();
        need(s.callbacks.detached(),"resident callback owner remains active");
        resident_purge_idle_allocator(r);
        output["memory_samples"].push_back(resident_memory_sample("idle_after_context_free_weights_and_vision_retained"));
        r.check();s.check();
        s.cycle.retire(s.counts,s.callbacks.detached(),hv_now());idle=hv_now();r.check();
    }catch(const Failure &f){rc=f.code;error=f.what();}
    catch(const std::exception &e){rc=interrupted?130:(hv_now()>=r.deadline?124:74);error=e.what();}
    const bool parent_after=hv_parent(r.parent,r.uid);bool unchanged=true;
    try{r.check(false,false);s.check(false);}catch(...){unchanged=false;}
    if(interrupted&&!rc){rc=130;error="resident task cancelled";output["generation_completed"]=false;}
    if(!parent_after||!unchanged){if(!rc)rc=78;output["generation_completed"]=false;}
    output["parent_verified_after"]=parent_after;output["scope_unchanged_after"]=unchanged;
    output["observed_parent_pid_after"]=int64_t(getppid());
    output["native_return_code"]=rc;output["error"]=error;output["cancel_signal"]=int(interrupted);
    output["ended_monotonic_ns"]=hv_now();output["raw_sha256"]=digest(raw);output["raw_bytes"]=uint64_t(raw.size());
    output["resource_counts"]=resident_counts(s.counts);
    if(!parent_after||!unchanged){s.cycle.fail();return 78;}
    const std::string result=output.dump()+"\n";
    r.publish("raw.txt",raw);r.publish("native-result.json",result);
    if(rc){s.cycle.fail();return rc;}
    r.check();s.check();need(s.callbacks.detached(),"callback after resident result");
    common_json retired={{"schema","hepta.vlm.request-retired.v2"},{"lifecycle_mode","task-resident-v2"},
        {"task_id",s.task},{"task_generation",s.task_generation},{"generation",s.generation},
        {"request_id",r.id},{"request_sequence",command.sequence},{"request_nonce",command.nonce},
        {"profile",s.profile->id},{"worker_pid",int64_t(getpid())},
        {"scope_token",std::getenv("HEPTA_WORKER_SCOPE_TOKEN")},
        {"generation_identity_sha256",s.identity_file->input.digest},
        {"request_sha256",r.manifest->input.digest},{"owner_sha256",r.owner->input.digest},
        {"raw_sha256",digest(raw)},{"raw_bytes",uint64_t(raw.size())},{"native_result_sha256",digest(result)},
        {"original_deadline_monotonic_ns",r.deadline},{"resources_destroyed_monotonic_ns",resources_destroyed},
        {"callback_detached_monotonic_ns",callback_detached},{"retired_monotonic_ns",idle},
        {"request_resources_destroyed",true},{"language_context_synchronized",true},
        {"vision_graph_synchronous_return",true},{"callback_owner_detached",true},
        {"callback_attach_count",s.callbacks.attached},{"callback_detach_count",s.callbacks.detached_count},
        {"resource_counts",resident_counts(s.counts)},{"worker_idle",true},
        {"process_exit_observed",false},{"actual_exit_code",nullptr},{"generation_cleanup_known",false},
        {"model_slot_retained",true},{"automatic_retry",false},{"automatic_restart",false},
        {"kv_reused",false},{"image_embedding_reused",false},{"cross_task_reuse",false},
        {"actions_dispatched",false},{"action_authorized",false},{"business_completion_verified",false}};
    need(resources_destroyed>=r.began&&callback_detached>=resources_destroyed&&idle>=callback_detached
        &&idle<r.deadline&&s.cycle.phase()==resident_v2_policy::Cycle::Idle
        &&s.counts.retired(command.sequence),"resident retirement timeline differs");
    const std::string seal=retired.dump()+"\n";
    r.publish("native-request-retired.json",seal);r.check();s.check();
    need(s.callbacks.detached(),"callback after resident retirement publication");
    s.requests.push_back({{"request_id",r.id},{"request_sequence",command.sequence},{"request_nonce",command.nonce},
        {"request_sha256",r.manifest->input.digest},{"native_result_sha256",digest(result)},
        {"native_retired_sha256",digest(seal)},{"raw_sha256",digest(raw)},{"original_deadline_monotonic_ns",r.deadline}});
    r.check();
    resident_send_control("HEPTA_VLM_V2_RETIRED "+s.generation+" "+s.task+" "+r.id+" "
        +std::to_string(command.sequence)+" "+digest(seal));
    r.check(); // A blocked control write cannot extend the original request deadline.
    return 0;
}
int close_resident(ResidentSession &s,const resident_v2_policy::Command &command){
    s.cycle.begin_close(command,hv_now());s.check();need(s.callbacks.detached(),"resident CLOSE with callback activity");
    const auto before=resident_memory_sample("before_task_weights_release");
    need(hv_now()<command.close_deadline,"original resident close deadline expired before release");
    s.close_weights();
    const auto after=resident_memory_sample("after_task_weights_release");
    s.check();need(s.callbacks.detached(),"resident callback after task weights release");
    need(s.model==nullptr&&s.vision==nullptr&&s.vision_backend==nullptr&&!s.backend
        &&s.model_frees==s.counts.model_loads&&s.vision_frees==s.counts.vision_loads
        &&s.backend_frees==s.backend_inits
        &&s.requests.size()==s.cycle.sequence()
        &&(s.cycle.sequence()==0||s.counts.retired(s.cycle.sequence())),"resident task resources not retired");
    s.cycle.closed(hv_now());
    common_json result={{"schema","hepta.vlm.task-native.v2"},{"lifecycle_mode","task-resident-v2"},
        {"task_id",s.task},{"task_generation",s.task_generation},{"generation",s.generation},
        {"profile",s.profile->id},{"worker_pid",int64_t(getpid())},
        {"scope_token",std::getenv("HEPTA_WORKER_SCOPE_TOKEN")},{"generation_identity_sha256",s.identity_file->input.digest},
        {"close_requested",true},{"completed_requests",s.cycle.sequence()},{"requests",s.requests},
        {"resource_counts",resident_counts(s.counts)},{"model_frees",s.model_frees},{"vision_frees",s.vision_frees},
        {"backend_inits",s.backend_inits},{"backend_frees",s.backend_frees},
        {"callback_owner_detached",true},{"task_weights_destroyed",true},
        {"close_deadline_monotonic_ns",command.close_deadline},{"finished_monotonic_ns",hv_now()},
        {"memory_before_weights_release",before},{"memory_after_weights_release",after},
        {"native_return_code",0},{"process_exit_observed",false},{"cleanup_known",false},
        {"automatic_retry",false},{"automatic_restart",false},{"cross_task_reuse",false},
        {"kv_reused",false},{"image_embedding_reused",false},{"actions_dispatched",false},
        {"business_completion_verified",false}};
    const std::string bytes=result.dump()+"\n";
    need(hv_publish((s.directory+"/native-vlm-task-result.json").c_str(),s.generation.c_str(),bytes.data(),bytes.size()),
        "create-only resident task close publication failed");
    s.check();need(hv_now()<command.close_deadline,"original resident close deadline expired after publication");
    return 0; // Java must still observe this exact Process exit and full owned-generation cleanup.
}
int execute_resident(int argc,char **argv){
    ResidentSession session;configure_resident(session,argc,argv);
    resident_send_control("HEPTA_VLM_V2_READY "+session.generation+" "+session.task+" "+std::to_string(getpid()));
    while(true){
        const auto command=resident_v2_policy::parse(resident_read_control(session),session.generation,session.task);
        if(command.kind==resident_v2_policy::Command::Close)return close_resident(session,command);
        const int rc=execute_resident_request(session,command);
        if(rc)return rc; // No recovery, new request, restart or device fallback after any failed round.
    }
}
} // namespace

// The task/request functions finish their local RAII before returning here.
// Do not enter vendor DSO/global destructors after explicit SDK teardown.
static int hepta_vlm_run_main(int argc,char **argv) {
    struct sigaction action{};action.sa_handler=signal_handler;sigemptyset(&action.sa_mask);
    if(sigaction(SIGINT,&action,nullptr)||sigaction(SIGTERM,&action,nullptr))return 78;
    try {
        if(argc>1&&!std::strcmp(argv[1],"--serve-vlm-task-v2"))return execute_resident(argc,argv);
        return execute(argc,argv);
    }
    catch(const std::exception &e){std::fprintf(stderr,"HEPTA_VLM_REFUSED %s\n",e.what());return 78;}
    catch(...){std::fputs("HEPTA_VLM_REFUSED unknown native exception\n",stderr);return 78;}
}
int main(int argc,char **argv) {
    if(argc>1&&!std::strcmp(argv[1],"--hepta-owned-generation-cleanup-v1"))return hv_scope_cleanup(argc,argv);
    if(argc==2&&!std::strcmp(argv[1],"--help")){
        std::puts("Hepta current-frame VLM worker v1: explicit pinned model; HTP0 + GPUOpenCL; no dispatch. See PROTOCOL.md.");return 0;
    }
    const int result=hepta_vlm_run_main(argc,argv);
    const int flush_result=std::fflush(nullptr);
    _exit(result==0&&flush_result!=0?74:result);
}
