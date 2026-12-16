// Executes production v2 resource owners and pipe framing on typed host SDK doubles.
// It does not execute SDK kernels, load any model, or establish Android ownership.
#include "mtmd.h"
#include "mtmd-helper.h"
#include <algorithm>
#include <atomic>
#include <cerrno>
#include <condition_variable>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <mutex>
#include <poll.h>
#include <set>
#include <stdexcept>
#include <string>
#include <thread>
#include <unistd.h>
#include <vector>

static unsigned checks=0,cases=0;
static const char *name="init";
#define CHECK(v) do{++checks;if(!(v)){std::fprintf(stderr,"FAIL case=%s line=%d\n",name,__LINE__);std::exit(1);}}while(0)
static void need(bool value,const char *why){if(!value)throw std::runtime_error(why);}
template<class F> static void rejected(F f){bool failed=false;try{f();}catch(const std::exception&){failed=true;}CHECK(failed);}
struct State{
    unsigned sync=0,context_free=0,batch_free=0,sampler_free=0,chunks_free=0,bitmap_free=0;
    unsigned model_free=0,vision_free=0;
    bool synchronized=false,free_before_sync=false;
    std::vector<std::string> events;
};
static State state;
static unsigned char tags[8];
template<class T> static T *handle(unsigned n){return reinterpret_cast<T *>(&tags[n]);}
void llama_synchronize(llama_context *p){need(p==handle<llama_context>(0),"wrong context");++state.sync;state.synchronized=true;state.events.push_back("sync");}
static void free_event(const char *s){if(!state.synchronized)state.free_before_sync=true;state.events.push_back(s);}
void llama_free(llama_context *p){need(p==handle<llama_context>(0),"wrong context free");++state.context_free;free_event("context");}
void llama_batch_ext_free(llama_batch_ext *p){need(p==handle<llama_batch_ext>(1),"wrong batch free");++state.batch_free;free_event("batch");}
void llama_sampler_free(llama_sampler *p){need(p==handle<llama_sampler>(2),"wrong sampler free");++state.sampler_free;free_event("sampler");}
void mtmd_input_chunks_free(mtmd_input_chunks *p){need(p==handle<mtmd_input_chunks>(3),"wrong chunks free");++state.chunks_free;free_event("chunks");}
void mtmd_bitmap_free(mtmd_bitmap *p){need(p==handle<mtmd_bitmap>(4),"wrong bitmap free");++state.bitmap_free;free_event("bitmap");}
void llama_model_free(llama_model *){++state.model_free;}
void mtmd_free(mtmd_context *){++state.vision_free;}

struct Request{
    bool valid=true;
    unsigned calls=0;
    std::mutex *gate=nullptr;
    std::condition_variable *cv=nullptr;
    bool *entered=nullptr,*released=nullptr;
    static int progress(void *data)noexcept{
        auto &r=*static_cast<Request *>(data);++r.calls;
        if(r.gate){
            std::unique_lock<std::mutex> lock(*r.gate);
            *r.entered=true;r.cv->notify_all();
            r.cv->wait(lock,[&]{return *r.released;});
        }
        return r.valid?1:0;
    }
};
@POLICY@
@RESOURCES@
struct ResidentSession{
    ResidentCallbackOwner callbacks;unsigned checks=0,fail_at=0;
    void check(){++checks;need(!fail_at||checks<fail_at,"host ownership/cancel boundary");}
};
@CONTROL@

static void allocate(ResidentRequestResources &r,unsigned count){
    // Authored allocation seam; frees and callback fences are the unmodified production code.
    r.model=handle<llama_model>(5);r.vision=handle<mtmd_context>(6);
    if(count>=1){r.context=handle<llama_context>(0);++r.counts.contexts_created;}
    if(count>=2){r.bitmap=handle<mtmd_bitmap>(4);++r.counts.bitmaps_created;}
    if(count>=3){r.chunks=handle<mtmd_input_chunks>(3);++r.counts.chunks_created;}
    if(count>=4){r.sampler=handle<llama_sampler>(2);++r.counts.samplers_created;}
    if(count>=5)r.decode_batch=handle<llama_batch_ext>(1);
}
struct Input{
    int saved=-1;
    explicit Input(const std::string &bytes){
        int pair[2];need(pipe(pair)==0,"pipe");saved=dup(STDIN_FILENO);need(saved>=0,"save stdin");
        need(write(pair[1],bytes.data(),bytes.size())==ssize_t(bytes.size()),"write input");
        close(pair[1]);need(dup2(pair[0],STDIN_FILENO)>=0,"replace stdin");close(pair[0]);
    }
    ~Input(){if(saved>=0){dup2(saved,STDIN_FILENO);close(saved);}}
};
static std::string read_one(const std::string &bytes,unsigned fail_at=0){
    Input input(bytes);ResidentSession s;s.fail_at=fail_at;return resident_read_control(s);
}
static std::string write_one(const std::string &value){
    int pair[2];need(pipe(pair)==0,"pipe stdout");need(std::fflush(stdout)==0,"flush stdout");
    const int saved=dup(STDOUT_FILENO);need(saved>=0,"save stdout");need(dup2(pair[1],STDOUT_FILENO)>=0,"replace stdout");close(pair[1]);
    try{resident_send_control(value);}
    catch(...){dup2(saved,STDOUT_FILENO);close(saved);close(pair[0]);throw;}
    need(dup2(saved,STDOUT_FILENO)>=0,"restore stdout");close(saved);
    char bytes[512];const ssize_t n=read(pair[0],bytes,sizeof(bytes));close(pair[0]);need(n>=0,"read stdout");
    return {bytes,size_t(n)};
}
static void reset(const char *label){name=label;++cases;state=State{};}
int main(){
    using resident_v2_policy::Counts;
    reset("fresh-full-resources-synchronize-before-free");
    Counts full;
    {
        ResidentRequestResources r(full);allocate(r,5);r.synchronize();CHECK(r.synchronized);
    }
    CHECK((state.events==std::vector<std::string>{"sync","sync","batch","sampler","chunks","bitmap","context"}));
    CHECK(!state.free_before_sync&&state.context_free==1&&state.batch_free==1);
    CHECK(full.contexts_freed==1&&full.bitmaps_freed==1&&full.chunks_freed==1&&full.samplers_freed==1);
    CHECK(state.model_free==0&&state.vision_free==0);

    reset("failure-before-explicit-drain-still-drains-first");
    Counts failure;
    try{ResidentRequestResources r(failure);allocate(r,5);throw std::runtime_error("injected");}catch(const std::exception&){}
    CHECK((state.events==std::vector<std::string>{"sync","batch","sampler","chunks","bitmap","context"}));
    CHECK(!state.free_before_sync&&state.sync==1&&failure.contexts_freed==1);
    CHECK(state.model_free==0&&state.vision_free==0);

    for(unsigned n=0;n<=3;++n){
        reset(n==0?"empty-request-failure":n==1?"context-only-failure":n==2?"bitmap-only-partial-failure":"chunks-before-sampler-failure");
        Counts partial;
        try{ResidentRequestResources r(partial);allocate(r,n);throw std::runtime_error("partial");}catch(const std::exception&){}
        CHECK(partial.contexts_created==partial.contexts_freed);
        CHECK(partial.bitmaps_created==partial.bitmaps_freed);
        CHECK(partial.chunks_created==partial.chunks_freed);
        CHECK(partial.samplers_created==0&&partial.samplers_freed==0);
        CHECK(!partial.retired(1));CHECK(!state.free_before_sync);
        CHECK(state.sync==unsigned(n>0));CHECK(state.model_free==0&&state.vision_free==0);
    }

    reset("two-fresh-request-owners-reuse-no-context");
    Counts twice;twice.model_loads=1;twice.vision_loads=1;
    for(unsigned i=1;i<=2;++i){
        ++twice.model_hash_rounds;++twice.runtime_hash_rounds;
        {ResidentRequestResources r(twice);allocate(r,5);CHECK(!r.synchronized);}
        CHECK(twice.retired(i));
    }
    CHECK(twice.contexts_created==2&&twice.contexts_freed==2&&state.context_free==2);
    CHECK(state.model_free==0&&state.vision_free==0);

    reset("active-owner-explicit-retirement-once");
    ResidentCallbackOwner owner;Request request;
    {
        ResidentActiveRequest active(owner,request);
        CHECK(!owner.detached());CHECK(ResidentCallbackOwner::progress(0.5f,&owner));
        active.retire();CHECK(owner.detached());CHECK(owner.attached==1&&owner.detached_count==1);
        rejected([&]{active.retire();});
    }
    CHECK(owner.detached_count==1&&request.calls==1);

    reset("owner-raii-detaches-on-exception");
    ResidentCallbackOwner failed_owner;Request valid;
    try{ResidentActiveRequest active(failed_owner,valid);throw std::runtime_error("partial SDK");}catch(const std::exception&){}
    CHECK(failed_owner.detached()&&failed_owner.attached==1&&failed_owner.detached_count==1);

    reset("idle-callback-permanently-poisons-session");
    ResidentCallbackOwner idle;Request newer;
    CHECK(!ResidentCallbackOwner::progress(0.5f,&idle));CHECK(!idle.detached());
    rejected([&]{ResidentActiveRequest active(idle,newer);});
    CHECK(idle.attached==0&&idle.detached_count==0);

    reset("failed-progress-cannot-mint-idle");
    ResidentCallbackOwner deadline;Request expired;expired.valid=false;
    {ResidentActiveRequest active(deadline,expired);
        CHECK(ResidentCallbackOwner::abort(&deadline));rejected([&]{active.retire();});}
    CHECK(!deadline.detached()&&deadline.refused);
    CHECK(deadline.attached==1&&deadline.detached_count==1);

    reset("overlap-and-foreign-detach-rejected");
    ResidentCallbackOwner overlap;Request a,b;
    {ResidentActiveRequest active(overlap,a);
        rejected([&]{ResidentActiveRequest other(overlap,b);});
        CHECK(!overlap.detach(b));CHECK(!overlap.detached());}
    CHECK(overlap.refused&&overlap.attached==1&&overlap.detached_count==1);

    reset("callback-finish-precedes-detach-return");
    ResidentCallbackOwner concurrent;Request blocked;
    std::mutex gate;std::condition_variable cv;bool entered=false,released=false;
    blocked.gate=&gate;blocked.cv=&cv;blocked.entered=&entered;blocked.released=&released;
    ResidentActiveRequest live(concurrent,blocked);
    std::atomic<bool> attempted{false},returned{false};bool callback_result=false;
    std::thread callback([&]{callback_result=ResidentCallbackOwner::progress(0.5f,&concurrent);});
    {std::unique_lock<std::mutex> lock(gate);cv.wait(lock,[&]{return entered;});}
    std::thread detach([&]{attempted=true;live.retire();returned=true;});
    while(!attempted.load())std::this_thread::yield();
    CHECK(!returned.load());
    {std::lock_guard<std::mutex> lock(gate);released=true;cv.notify_all();}
    callback.join();detach.join();
    CHECK(callback_result&&returned&&concurrent.detached());
    CHECK(blocked.calls==1&&concurrent.detached_count==1);

    const std::string g(32,'a'),t(32,'b'),r(32,'c'),nonce(32,'d'),sha(64,'e');
    const std::string run="RUN_V2 "+g+" "+t+" "+r+" 1 "+nonce+" "+sha;
    reset("actual-control-reader-retains-next-frame");
    {
        Input input(run+"\nCLOSE_V2 "+g+" "+t+" 1 1000\n");ResidentSession s;
        const auto first=resident_read_control(s);
        CHECK(first==run);
        CHECK(resident_v2_policy::parse(first,g,t).sequence==1);
        CHECK(resident_v2_policy::parse(resident_read_control(s),g,t).kind==resident_v2_policy::Command::Close);
        rejected([&]{resident_read_control(s);});
    }

    reset("empty-control-frame-rejected");rejected([&]{read_one("\n");});
    reset("eof-before-newline-rejected");rejected([&]{read_one(run);});
    reset("non-ascii-control-rejected");rejected([&]{read_one(std::string("A")+char(0x80)+"\n");});
    reset("oversized-control-rejected");rejected([&]{read_one(std::string(257,'x')+"\n");});
    reset("scope-fails-while-reading-no-command-return");rejected([&]{read_one(run+"\n",4);});
    reset("callback-active-refused-before-control-read");
    {Input input(run+"\n");ResidentSession s;Request active_request;ResidentActiveRequest active(s.callbacks,active_request);
        rejected([&]{resident_read_control(s);});}
    reset("actual-control-writer-exact-frame");
    CHECK(write_one("HEPTA_VLM_V2_READY "+g+" "+t+" 123")=="HEPTA_VLM_V2_READY "+g+" "+t+" 123\n");
    rejected([&]{write_one("a\nb");});rejected([&]{write_one(std::string(257,'a'));});
    std::printf("{\"passed\":true,\"cases\":%u,\"checks\":%u,\"actual_production_resources_executed\":true,\"actual_production_control_io_executed\":true,\"sdk_kernels_executed\":false,\"android_ownership_executed\":false,\"phone_contacted\":false}\n",cases,checks);
}
